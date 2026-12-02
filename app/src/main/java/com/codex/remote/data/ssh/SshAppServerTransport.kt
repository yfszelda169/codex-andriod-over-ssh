package com.codex.remote.data.ssh

import android.content.Context
import com.codex.remote.parseCodexVersion
import com.codex.remote.domain.AuthType
import com.codex.remote.domain.ConnectionSecrets
import com.codex.remote.domain.RemotePlatform
import com.codex.remote.domain.SavedConnection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import net.schmizz.sshj.SSHClient
import net.schmizz.sshj.DefaultSecurityProviderConfig
import net.schmizz.sshj.common.Buffer
import net.schmizz.sshj.connection.channel.direct.Session
import net.schmizz.sshj.transport.compression.DelayedZlibCompression
import net.schmizz.sshj.transport.compression.NoneCompression
import net.schmizz.sshj.transport.compression.ZlibCompression
import net.schmizz.sshj.transport.verification.HostKeyVerifier
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.Closeable
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStream
import java.io.OutputStreamWriter
import java.security.MessageDigest
import java.security.PublicKey
import java.util.Base64
import java.util.concurrent.TimeUnit

class HostKeyChangedException(
    expected: String,
    actual: String,
) : SecurityException("SSH 主机密钥已变更。已保存 $expected，当前为 $actual")

class UnknownHostKeyException(val fingerprint: String) :
    SecurityException("首次连接需要确认 SSH 主机指纹：$fingerprint")

class RemoteCodexUnavailableException(message: String) : IllegalStateException(message)

class RemoteFileTooLargeException(maxBytes: Long) :
    IllegalStateException("远端文件超过 ${maxBytes / (1024 * 1024)} MB 上限")

class LocalFileTooLargeException(maxBytes: Long) :
    IllegalStateException("上传文件超过 ${maxBytes / (1024 * 1024)} MB 上限")

class RemotePathAlreadyExistsException(path: String) :
    IllegalStateException("远端文件夹已存在：$path")

class ActiveSshTransport internal constructor(
    private val ssh: SSHClient,
    private val session: Session,
    private val command: Session.Command,
    val fingerprint: String,
    val remotePlatform: RemotePlatform,
    val codexVersion: String,
    val continuesAfterDisconnect: Boolean,
    readerInput: InputStream,
    writerOutput: OutputStream,
) : Closeable {
    private val fileTransferMutex = Mutex()
    val reader: BufferedReader = BufferedReader(InputStreamReader(readerInput, Charsets.UTF_8))
    val writer: BufferedWriter = BufferedWriter(OutputStreamWriter(writerOutput, Charsets.UTF_8))
    val errorReader: BufferedReader = BufferedReader(InputStreamReader(command.errorStream, Charsets.UTF_8))

    suspend fun createDirectory(path: String) = withContext(Dispatchers.IO) {
        fileTransferMutex.withLock {
            val sftp = ssh.newSFTPClient()
            try {
                if (sftp.statExistence(path) != null) throw RemotePathAlreadyExistsException(path)
                sftp.mkdir(path)
            } finally {
                runCatching { sftp.close() }
            }
        }
    }

    suspend fun downloadFile(path: String, destination: File, maxBytes: Long) = withContext(Dispatchers.IO) {
        fileTransferMutex.withLock {
            destination.parentFile?.mkdirs()
            val temporary = File(destination.parentFile, "${destination.name}.part")
            val sftp = ssh.newSFTPClient()
            try {
                sftp.open(path).use { remoteFile ->
                    val size = remoteFile.length()
                    if (size > maxBytes) throw RemoteFileTooLargeException(maxBytes)
                    FileOutputStream(temporary).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        var offset = 0L
                        while (true) {
                            val read = remoteFile.read(offset, buffer, 0, buffer.size)
                            if (read < 0) break
                            if (read == 0) continue
                            offset += read
                            if (offset > maxBytes) throw RemoteFileTooLargeException(maxBytes)
                            output.write(buffer, 0, read)
                        }
                    }
                }
                if (temporary.exists()) {
                    if (destination.exists()) destination.delete()
                    if (!temporary.renameTo(destination)) {
                        temporary.copyTo(destination, overwrite = true)
                        temporary.delete()
                    }
                }
            } catch (error: Throwable) {
                temporary.delete()
                throw error
            } finally {
                runCatching { sftp.close() }
            }
        }
    }

    suspend fun uploadFile(
        localFile: File,
        remoteDirectory: String,
        remoteName: String,
        maxBytes: Long,
    ): String = withContext(Dispatchers.IO) {
        if (!localFile.isFile) throw IllegalArgumentException("上传文件不存在：${localFile.name}")
        if (localFile.length() > maxBytes) throw LocalFileTooLargeException(maxBytes)
        fileTransferMutex.withLock {
            val sftp = ssh.newSFTPClient()
            try {
                sftp.mkdirs(remoteDirectory)
                val remotePath = "${remoteDirectory.trimEnd('/')}/$remoteName"
                sftp.put(localFile.absolutePath, remotePath)
                remotePath
            } finally {
                runCatching { sftp.close() }
            }
        }
    }

    suspend fun cleanupRemoteUploads(
        codexHome: String,
        retentionDays: Int,
    ) = withContext(Dispatchers.IO) {
        if (codexHome.isBlank()) return@withContext
        val uploads = "${codexHome.trimEnd('/', '\\')}/remote-uploads"
        val commandLine = when (remotePlatform) {
            RemotePlatform.POSIX -> {
                val quoted = shellQuote(uploads)
                "find $quoted -mindepth 1 -maxdepth 1 -type d -mtime +$retentionDays -exec rm -rf -- {} + 2>/dev/null || true"
            }
            RemotePlatform.WINDOWS -> {
                val quoted = uploads.replace("'", "''")
                "powershell.exe -NoLogo -NonInteractive -Command " +
                    "\"Get-ChildItem -LiteralPath '$quoted' -Directory -ErrorAction SilentlyContinue | " +
                    "Where-Object { \$_.LastWriteTime -lt (Get-Date).AddDays(-$retentionDays) } | " +
                    "Remove-Item -Recurse -Force -ErrorAction SilentlyContinue\""
            }
            RemotePlatform.AUTO -> return@withContext
        }
        val cleanupSession = ssh.startSession()
        try {
            val cleanup = cleanupSession.exec(commandLine)
            try {
                cleanup.join(30, TimeUnit.SECONDS)
            } finally {
                runCatching { cleanup.close() }
            }
        } finally {
            runCatching { cleanupSession.close() }
        }
    }

    override fun close() {
        runCatching { writer.close() }
        runCatching { command.close() }
        runCatching { session.close() }
        runCatching { ssh.disconnect() }
        runCatching { ssh.close() }
    }

    private fun shellQuote(value: String): String = "'" + value.replace("'", "'\"'\"'") + "'"
}

class SshAppServerTransportFactory(private val context: Context) {
    suspend fun probe(
        connection: SavedConnection,
        secrets: ConnectionSecrets,
    ) = withContext(Dispatchers.IO) {
        val ssh = authenticatedClient(
            connection = connection,
            secrets = secrets,
            onFingerprint = {},
            connectTimeoutMillis = 4_000,
            readTimeoutMillis = 5_000,
        )
        try {
        } finally {
            runCatching { ssh.disconnect() }
            runCatching { ssh.close() }
        }
    }

    suspend fun open(
        connection: SavedConnection,
        secrets: ConnectionSecrets,
        keepAliveIntervalSeconds: Int = 30,
    ): ActiveSshTransport = withContext(Dispatchers.IO) {
        var observedFingerprint = ""
        val ssh = authenticatedClient(
            connection = connection,
            secrets = secrets,
            keepAliveIntervalSeconds = keepAliveIntervalSeconds.coerceIn(15, 120),
        ) { observedFingerprint = it }
        try {
            val remotePlatform = resolvePlatform(ssh, connection.platform)
            val codexVersion = readCodexVersion(ssh, remotePlatform)
            val daemonTransport = if (remotePlatform == RemotePlatform.POSIX) {
                runCatching {
                    if (daemonAvailable(ssh)) {
                        openDaemonTransport(
                            ssh = ssh,
                            fingerprint = observedFingerprint,
                            remotePlatform = remotePlatform,
                            codexVersion = codexVersion,
                        )
                    } else {
                        null
                    }
                }.getOrNull()
            } else {
                null
            }
            if (daemonTransport != null) {
                ssh.timeout = 0
                return@withContext daemonTransport
            }
            ssh.timeout = 0
            val session = ssh.startSession()
            try {
                val command = session.exec(appServerCommand(remotePlatform))
                ActiveSshTransport(
                    ssh = ssh,
                    session = session,
                    command = command,
                    fingerprint = observedFingerprint,
                    remotePlatform = remotePlatform,
                    codexVersion = codexVersion,
                    continuesAfterDisconnect = false,
                    readerInput = command.inputStream,
                    writerOutput = command.outputStream,
                )
            } catch (error: Throwable) {
                runCatching { session.close() }
                throw error
            }
        } catch (error: Throwable) {
            runCatching { ssh.disconnect() }
            runCatching { ssh.close() }
            throw error
        }
    }

    private fun openDaemonTransport(
        ssh: SSHClient,
        fingerprint: String,
        remotePlatform: RemotePlatform,
        codexVersion: String,
    ): ActiveSshTransport {
        val session = ssh.startSession()
        try {
            ssh.timeout = WEBSOCKET_HANDSHAKE_TIMEOUT_MILLIS
            val command = session.exec(daemonAppServerCommand())
            try {
                val streams = WebSocketOverSshStreams.connect(
                    rawInput = command.inputStream,
                    rawOutput = command.outputStream,
                )
                return ActiveSshTransport(
                    ssh = ssh,
                    session = session,
                    command = command,
                    fingerprint = fingerprint,
                    remotePlatform = remotePlatform,
                    codexVersion = codexVersion,
                    continuesAfterDisconnect = true,
                    readerInput = streams.input,
                    writerOutput = streams.output,
                )
            } catch (error: Throwable) {
                runCatching { command.close() }
                throw error
            }
        } catch (error: Throwable) {
            runCatching { session.close() }
            throw error
        }
    }

    private fun daemonAvailable(ssh: SSHClient): Boolean {
        val probe = runCommand(ssh, daemonSupportCommand())
        return probe.exitStatus == 0 && probe.stdout.contains(DAEMON_READY_MARKER)
    }

    private fun authenticatedClient(
        connection: SavedConnection,
        secrets: ConnectionSecrets,
        connectTimeoutMillis: Int = 15_000,
        readTimeoutMillis: Int = 30_000,
        keepAliveIntervalSeconds: Int = 15,
        onFingerprint: (String) -> Unit,
    ): SSHClient {
        val ssh = SSHClient(androidCompatibleSshConfig())
        var unknownFingerprint: String? = null
        var changedFingerprint: String? = null
        ssh.connectTimeout = connectTimeoutMillis
        ssh.timeout = readTimeoutMillis
        ssh.connection.keepAlive.keepAliveInterval = keepAliveIntervalSeconds
        ssh.addHostKeyVerifier(object : HostKeyVerifier {
            override fun verify(hostname: String, port: Int, key: PublicKey): Boolean {
                val actual = sha256Fingerprint(key)
                onFingerprint(actual)
                val expected = connection.hostKeyFingerprint
                if (expected.isBlank()) {
                    unknownFingerprint = actual
                    return false
                }
                if (expected != actual) {
                    changedFingerprint = actual
                    return false
                }
                return true
            }

            override fun findExistingAlgorithms(hostname: String, port: Int): List<String> = emptyList()
        })

        try {
            ssh.connect(connection.host, connection.port)
            when (connection.authType) {
                AuthType.PASSWORD -> ssh.authPassword(connection.username, secrets.password)
                AuthType.PRIVATE_KEY -> authenticatePrivateKey(ssh, connection.username, secrets)
            }
            return ssh
        } catch (error: Throwable) {
            runCatching { ssh.disconnect() }
            runCatching { ssh.close() }
            unknownFingerprint?.let { throw UnknownHostKeyException(it) }
            changedFingerprint?.let { throw HostKeyChangedException(connection.hostKeyFingerprint, it) }
            throw error
        }
    }

    private fun authenticatePrivateKey(
        ssh: SSHClient,
        username: String,
        secrets: ConnectionSecrets,
    ) {
        val keyFile = File.createTempFile("codex_remote_", ".key", context.cacheDir)
        try {
            keyFile.writeText(secrets.privateKey, Charsets.UTF_8)
            val provider = if (secrets.passphrase.isBlank()) {
                ssh.loadKeys(keyFile.absolutePath)
            } else {
                ssh.loadKeys(keyFile.absolutePath, secrets.passphrase.toCharArray())
            }
            ssh.authPublickey(username, provider)
        } finally {
            keyFile.writeText("")
            keyFile.delete()
        }
    }

    private fun sha256Fingerprint(key: PublicKey): String {
        val wireKey = Buffer.PlainBuffer().putPublicKey(key).compactData
        val digest = MessageDigest.getInstance("SHA-256").digest(wireKey)
        return "SHA256:" + Base64.getEncoder().withoutPadding().encodeToString(digest)
    }

    private fun resolvePlatform(ssh: SSHClient, configured: RemotePlatform): RemotePlatform {
        if (configured != RemotePlatform.AUTO) return configured
        val probe = runCommand(ssh, "printf '__CODEX_POSIX__'")
        return if (probe.exitStatus == 0 && probe.stdout.contains("__CODEX_POSIX__")) {
            RemotePlatform.POSIX
        } else {
            RemotePlatform.WINDOWS
        }
    }

    private fun readCodexVersion(ssh: SSHClient, platform: RemotePlatform): String {
        val probe = runCommand(ssh, codexVersionCommand(platform))
        val version = parseCodexVersion(probe.stdout)
            ?: parseCodexVersion(probe.stderr)
        if (probe.exitStatus != 0 && version == null) {
            throw RemoteCodexUnavailableException(
                "无法执行 codex --version，请确认 Codex 已安装并在登录 shell 中可用。",
            )
        }
        return version.orEmpty()
    }

    private fun runCommand(ssh: SSHClient, commandLine: String): ProbeResult {
        val session = ssh.startSession()
        return try {
            val command = session.exec(commandLine)
            try {
                command.join(PROBE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                if (command.isOpen) {
                    throw RemoteCodexUnavailableException("远端 Codex 预检超时")
                }
                ProbeResult(
                    exitStatus = command.exitStatus ?: -1,
                    stdout = command.inputStream.bufferedReader(Charsets.UTF_8).readText(),
                    stderr = command.errorStream.bufferedReader(Charsets.UTF_8).readText(),
                )
            } finally {
                runCatching { command.close() }
            }
        } finally {
            runCatching { session.close() }
        }
    }

    private data class ProbeResult(
        val exitStatus: Int,
        val stdout: String,
        val stderr: String,
    )

    companion object {
        private const val PROBE_TIMEOUT_SECONDS = 15L
        private const val WEBSOCKET_HANDSHAKE_TIMEOUT_MILLIS = 8_000
        private const val DAEMON_READY_MARKER = "__CODEX_DAEMON_READY__"
    }
}

internal fun codexVersionCommand(platform: RemotePlatform): String = when (platform) {
    RemotePlatform.AUTO -> error("AUTO platform must be resolved before building a Codex command")
    RemotePlatform.POSIX -> "exec \"\${SHELL:-/bin/sh}\" -lc 'codex --version'"
    RemotePlatform.WINDOWS ->
        "powershell.exe -NoLogo -NonInteractive -Command \"& { codex --version }\""
}

internal fun appServerCommand(platform: RemotePlatform): String = when (platform) {
    RemotePlatform.AUTO -> error("AUTO platform must be resolved before building a Codex command")
    RemotePlatform.POSIX ->
        "exec \"\${SHELL:-/bin/sh}\" -lc 'exec codex app-server --listen stdio://'"
    RemotePlatform.WINDOWS ->
        "powershell.exe -NoLogo -NonInteractive -Command \"& { codex app-server --listen stdio:// }\""
}

internal fun daemonSupportCommand(): String =
    "exec \"\${SHELL:-/bin/sh}\" -lc '" +
        "[ -S \"\$HOME/.codex/app-server-control/app-server-control.sock\" ] && " +
        "command -v nc >/dev/null 2>&1 && " +
        "nc -h 2>&1 | grep -q -- \"-U\" && " +
        "printf \"__CODEX_DAEMON_READY__\"'"

internal fun daemonAppServerCommand(): String =
    "exec \"\${SHELL:-/bin/sh}\" -lc '" +
        "exec nc -U \"\$HOME/.codex/app-server-control/app-server-control.sock\"'"

internal fun androidCompatibleSshConfig() = DefaultSecurityProviderConfig().apply {
    keyExchangeFactories = keyExchangeFactories.filterNot {
        it.name.contains("curve25519", ignoreCase = true)
    }
    compressionFactories = listOf(
        DelayedZlibCompression.Factory(),
        ZlibCompression.Factory(),
        NoneCompression.Factory(),
    )
}
