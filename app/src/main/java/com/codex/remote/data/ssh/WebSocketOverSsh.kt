package com.codex.remote.data.ssh

import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.Closeable
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

internal class WebSocketHandshakeException(message: String) : IOException(message)

internal class WebSocketOverSshStreams private constructor(
    val input: InputStream,
    val output: OutputStream,
) {
    companion object {
        fun connect(
            rawInput: InputStream,
            rawOutput: OutputStream,
            key: String = generateKey(),
        ): WebSocketOverSshStreams {
            val request = buildString {
                append("GET /rpc HTTP/1.1\r\n")
                append("Host: localhost\r\n")
                append("Upgrade: websocket\r\n")
                append("Connection: Upgrade\r\n")
                append("Sec-WebSocket-Key: ")
                append(key)
                append("\r\n")
                append("Sec-WebSocket-Version: 13\r\n")
                append("\r\n")
            }
            rawOutput.write(request.toByteArray(Charsets.US_ASCII))
            rawOutput.flush()

            val headers = readHttpHeaders(rawInput)
            val status = headers.statusLine
            val statusCode = status.split(' ').getOrNull(1)
            if (statusCode != "101") {
                throw WebSocketHandshakeException("远端后台服务没有接受连接：$status")
            }
            val accept = headers.values["sec-websocket-accept"]
            val expected = expectedAccept(key)
            if (accept != expected) {
                throw WebSocketHandshakeException("远端后台服务握手校验失败")
            }

            val writer = WebSocketFrameWriter(rawOutput)
            return WebSocketOverSshStreams(
                input = WebSocketInputStream(BufferedInputStream(rawInput), writer),
                output = WebSocketOutputStream(writer),
            )
        }

        internal fun expectedAccept(key: String): String {
            val digest = MessageDigest.getInstance("SHA-1")
                .digest((key + WEB_SOCKET_GUID).toByteArray(Charsets.US_ASCII))
            return Base64.getEncoder().encodeToString(digest)
        }

        internal fun generateKey(random: SecureRandom = SecureRandom()): String {
            val nonce = ByteArray(16)
            random.nextBytes(nonce)
            return Base64.getEncoder().encodeToString(nonce)
        }

        private fun readHttpHeaders(input: InputStream): HttpHeaders {
            val bytes = ByteArrayOutputStream()
            var matched = 0
            val terminator = byteArrayOf('\r'.code.toByte(), '\n'.code.toByte(), '\r'.code.toByte(), '\n'.code.toByte())
            while (bytes.size() < MAX_HANDSHAKE_BYTES) {
                val value = input.read()
                if (value == -1) throw WebSocketHandshakeException("远端后台服务提前关闭了连接")
                bytes.write(value)
                if (value.toByte() == terminator[matched]) {
                    matched++
                    if (matched == terminator.size) break
                } else {
                    matched = if (value.toByte() == terminator[0]) 1 else 0
                }
            }
            if (bytes.size() >= MAX_HANDSHAKE_BYTES) {
                throw WebSocketHandshakeException("远端后台服务握手响应过长")
            }
            val lines = bytes.toString(Charsets.ISO_8859_1.name()).split("\r\n")
            if (lines.isEmpty() || lines.first().isBlank()) {
                throw WebSocketHandshakeException("远端后台服务返回了空响应")
            }
            val values = buildMap {
                lines.drop(1).forEach { line ->
                    val separator = line.indexOf(':')
                    if (separator > 0) {
                        put(line.substring(0, separator).trim().lowercase(), line.substring(separator + 1).trim())
                    }
                }
            }
            return HttpHeaders(lines.first(), values)
        }

        private const val WEB_SOCKET_GUID = "258EAFA5-E914-47DA-95CA-C5AB0DC85B11"
        private const val MAX_HANDSHAKE_BYTES = 32 * 1024
    }

    private data class HttpHeaders(
        val statusLine: String,
        val values: Map<String, String>,
    )
}

private class WebSocketOutputStream(
    private val writer: WebSocketFrameWriter,
) : OutputStream() {
    private val pending = ByteArrayOutputStream()
    private var closed = false

    override fun write(value: Int) {
        synchronized(this) {
            check(!closed) { "WebSocket 输出已关闭" }
            pending.write(value)
        }
    }

    override fun write(buffer: ByteArray, offset: Int, length: Int) {
        if (length == 0) return
        synchronized(this) {
            check(!closed) { "WebSocket 输出已关闭" }
            pending.write(buffer, offset, length)
        }
    }

    override fun flush() {
        val payload = synchronized(this) {
            if (pending.size() == 0) return
            pending.toByteArray().also { pending.reset() }
        }
        writer.send(payload, OPCODE_TEXT)
    }

    override fun close() {
        val payload = synchronized(this) {
            if (closed) return
            closed = true
            pending.toByteArray().also { pending.reset() }
        }
        if (payload.isNotEmpty()) writer.send(payload, OPCODE_TEXT)
        writer.close()
    }
}

private class WebSocketInputStream(
    private val input: InputStream,
    private val writer: WebSocketFrameWriter,
) : InputStream() {
    private var current = ByteArray(0)
    private var currentOffset = 0
    private var fragmented = false
    private var fragmentedOpcode = 0
    private val fragments = ByteArrayOutputStream()

    override fun read(): Int {
        if (!ensureAvailable()) return -1
        return current[currentOffset++].toInt() and 0xFF
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        if (!ensureAvailable()) return -1
        val count = minOf(length, current.size - currentOffset)
        current.copyInto(buffer, offset, currentOffset, currentOffset + count)
        currentOffset += count
        return count
    }

    private fun ensureAvailable(): Boolean {
        if (currentOffset < current.size) return true
        while (true) {
            val message = readMessage() ?: return false
            current = if (message.lastOrNull() == '\n'.code.toByte()) {
                message
            } else {
                message + '\n'.code.toByte()
            }
            currentOffset = 0
            if (current.isNotEmpty()) return true
        }
    }

    private fun readMessage(): ByteArray? {
        while (true) {
            val frame = readFrame() ?: return null
            when (frame.opcode) {
                OPCODE_TEXT, OPCODE_BINARY -> {
                    if (frame.fin) {
                        if (fragmented) throw IOException("WebSocket 分片顺序无效")
                        return frame.payload
                    }
                    if (fragmented) throw IOException("WebSocket 分片起点重复")
                    fragmented = true
                    fragmentedOpcode = frame.opcode
                    fragments.reset()
                    fragments.write(frame.payload)
                }

                OPCODE_CONTINUATION -> {
                    if (!fragmented || fragmentedOpcode == 0) {
                        throw IOException("WebSocket 收到意外的分片")
                    }
                    fragments.write(frame.payload)
                    if (frame.fin) {
                        val message = fragments.toByteArray()
                        fragments.reset()
                        fragmented = false
                        fragmentedOpcode = 0
                        return message
                    }
                }

                OPCODE_CLOSE -> {
                    runCatching { writer.send(frame.payload.take(125).toByteArray(), OPCODE_CLOSE) }
                    return null
                }

                OPCODE_PING -> writer.send(frame.payload, OPCODE_PONG)
                OPCODE_PONG -> Unit
                else -> throw IOException("WebSocket 收到不支持的操作码：${frame.opcode}")
            }
        }
    }

    private fun readFrame(): Frame? {
        val first = input.read()
        if (first == -1) return null
        val second = input.read()
        if (second == -1) return null

        val fin = (first and 0x80) != 0
        if ((first and 0x70) != 0) throw IOException("WebSocket 收到不支持的扩展帧")
        val opcode = first and 0x0F
        val masked = (second and 0x80) != 0
        var length = (second and 0x7F).toLong()
        if (length == 126L) {
            length = input.readUnsignedShort()
        } else if (length == 127L) {
            length = input.readLong()
            if (length < 0) throw IOException("WebSocket 帧长度无效")
        }
        if (length > MAX_MESSAGE_BYTES) {
            throw IOException("WebSocket 帧超过大小限制")
        }
        val mask = if (masked) input.readExactly(4) else null
        val payload = input.readExactly(length.toInt())
        if (mask != null) {
            payload.indices.forEach { index ->
                payload[index] = (payload[index].toInt() xor mask[index % 4].toInt()).toByte()
            }
        }
        if (!fin && (opcode == OPCODE_TEXT || opcode == OPCODE_BINARY)) {
            if (fragments.size().toLong() + payload.size > MAX_MESSAGE_BYTES) {
                throw IOException("WebSocket 分片消息超过大小限制")
            }
        }
        if (!fin && opcode == OPCODE_CONTINUATION &&
            fragments.size().toLong() + payload.size > MAX_MESSAGE_BYTES
        ) {
            throw IOException("WebSocket 分片消息超过大小限制")
        }
        return Frame(fin, opcode, payload)
    }

    private fun InputStream.readUnsignedShort(): Long {
        val high = read()
        val low = read()
        if (high == -1 || low == -1) throw IOException("WebSocket 帧头不完整")
        return ((high shl 8) or low).toLong()
    }

    private fun InputStream.readLong(): Long {
        var value = 0L
        repeat(8) {
            val next = read()
            if (next == -1) throw IOException("WebSocket 帧头不完整")
            value = (value shl 8) or next.toLong()
        }
        return value
    }

    private fun InputStream.readExactly(length: Int): ByteArray {
        val result = ByteArray(length)
        var offset = 0
        while (offset < length) {
            val read = read(result, offset, length - offset)
            if (read == -1) throw IOException("WebSocket 帧数据不完整")
            offset += read
        }
        return result
    }

    private data class Frame(
        val fin: Boolean,
        val opcode: Int,
        val payload: ByteArray,
    )
}

private class WebSocketFrameWriter(
    private val output: OutputStream,
) : Closeable {
    private val lock = Any()
    private val random = SecureRandom()
    private var closed = false

    fun send(payload: ByteArray, opcode: Int) {
        synchronized(lock) {
            if (closed) return
            output.write(encodeClientFrame(payload, opcode, random))
            output.flush()
        }
    }

    override fun close() {
        val closePayload = ByteArray(2).apply {
            this[0] = 0x03
            this[1] = 0xE8.toByte()
        }
        runCatching { send(closePayload, OPCODE_CLOSE) }
        synchronized(lock) {
            closed = true
        }
    }

    companion object {
        internal fun encodeClientFrame(
            payload: ByteArray,
            opcode: Int,
            random: SecureRandom = SecureRandom(),
        ): ByteArray {
            require(payload.size <= MAX_MESSAGE_BYTES) { "WebSocket 消息过大" }
            val length = payload.size
            val headerSize = when {
                length < 126 -> 2
                length <= 0xFFFF -> 4
                else -> 10
            }
            val frame = ByteArray(headerSize + 4 + length)
            frame[0] = (0x80 or opcode).toByte()
            when {
                length < 126 -> frame[1] = (0x80 or length).toByte()
                length <= 0xFFFF -> {
                    frame[1] = (0x80 or 126).toByte()
                    frame[2] = (length ushr 8).toByte()
                    frame[3] = length.toByte()
                }

                else -> {
                    frame[1] = (0x80 or 127).toByte()
                    var remaining = length.toLong()
                    for (index in 9 downTo 2) {
                        frame[index] = (remaining and 0xFF).toByte()
                        remaining = remaining ushr 8
                    }
                }
            }
            val maskKey = ByteArray(4)
            random.nextBytes(maskKey)
            maskKey.copyInto(frame, headerSize)
            payload.indices.forEach { index ->
                frame[headerSize + 4 + index] =
                    (payload[index].toInt() xor maskKey[index % 4].toInt()).toByte()
            }
            return frame
        }
    }
}

private const val OPCODE_CONTINUATION = 0x0
private const val OPCODE_TEXT = 0x1
private const val OPCODE_BINARY = 0x2
private const val OPCODE_CLOSE = 0x8
private const val OPCODE_PING = 0x9
private const val OPCODE_PONG = 0xA
private const val MAX_MESSAGE_BYTES = 64 * 1024 * 1024
