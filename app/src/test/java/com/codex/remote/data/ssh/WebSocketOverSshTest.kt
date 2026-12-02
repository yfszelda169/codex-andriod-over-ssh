package com.codex.remote.data.ssh

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

class WebSocketOverSshTest {
    @Test
    fun computesRfcAcceptValue() {
        assertEquals(
            "s3pPLMBiTxaQ9kYGzzhZRbK+xOo=",
            WebSocketOverSshStreams.expectedAccept("dGhlIHNhbXBsZSBub25jZQ=="),
        )
    }

    @Test
    fun handshakeReadsTextAndAnswersPing() {
        val key = "dGhlIHNhbXBsZSBub25jZQ=="
        val serverBytes = handshakeResponse(key) +
            serverFrame("hello".toByteArray()) +
            serverFrame("ping".toByteArray(), opcode = 0x9) +
            serverFrame("world".toByteArray())
        val clientOutput = ByteArrayOutputStream()
        val streams = WebSocketOverSshStreams.connect(
            rawInput = ByteArrayInputStream(serverBytes),
            rawOutput = clientOutput,
            key = key,
        )

        val reader = streams.input.bufferedReader()
        assertEquals("hello", reader.readLine())
        assertEquals("world", reader.readLine())

        val handshakeEnd = clientOutput.toByteArray().indexAfterHeader()
        val pong = parseClientFrame(clientOutput.toByteArray(), handshakeEnd)
        assertEquals(0xA, pong.opcode)
        assertTrue(pong.masked)
        assertArrayEquals("ping".toByteArray(), pong.payload)
    }

    @Test
    fun writesMaskedFramesForEveryLengthEncoding() {
        listOf(125, 126, 65_535, 65_536).forEach { length ->
            val key = "dGhlIHNhbXBsZSBub25jZQ=="
            val output = ByteArrayOutputStream()
            val streams = WebSocketOverSshStreams.connect(
                rawInput = ByteArrayInputStream(handshakeResponse(key)),
                rawOutput = output,
                key = key,
            )
            val payload = ByteArray(length) { (it % 251).toByte() }

            streams.output.write(payload)
            streams.output.flush()

            val frame = parseClientFrame(output.toByteArray(), output.toByteArray().indexAfterHeader())
            assertEquals(0x1, frame.opcode)
            assertEquals(0x80, frame.firstByte and 0x80)
            assertTrue(frame.masked)
            assertArrayEquals(payload, frame.payload)
        }
    }

    @Test
    fun readsExtendedLengthsAndFragmentedMessages() {
        val key = "dGhlIHNhbXBsZSBub25jZQ=="
        val large125 = "a".repeat(125)
        val large126 = "b".repeat(126)
        val large65536 = "c".repeat(65_536)
        val fragmented = serverFrame("hel".toByteArray(), fin = false) +
            serverFrame("p".toByteArray(), opcode = 0x9) +
            serverFrame("lo".toByteArray(), opcode = 0x0)
        val input = ByteArrayInputStream(
            handshakeResponse(key) +
                serverFrame(large125.toByteArray()) +
                serverFrame(large126.toByteArray()) +
                serverFrame(large65536.toByteArray()) +
                fragmented,
        )
        val reader = WebSocketOverSshStreams.connect(
            rawInput = input,
            rawOutput = ByteArrayOutputStream(),
            key = key,
        ).input.bufferedReader()

        assertEquals(large125, reader.readLine())
        assertEquals(large126, reader.readLine())
        assertEquals(large65536, reader.readLine())
        assertEquals("hello", reader.readLine())
    }

    private fun handshakeResponse(key: String): ByteArray = buildString {
        append("HTTP/1.1 101 Switching Protocols\r\n")
        append("Upgrade: websocket\r\n")
        append("Connection: Upgrade\r\n")
        append("Sec-WebSocket-Accept: ")
        append(WebSocketOverSshStreams.expectedAccept(key))
        append("\r\n\r\n")
    }.toByteArray()

    private fun serverFrame(
        payload: ByteArray,
        opcode: Int = 0x1,
        fin: Boolean = true,
    ): ByteArray {
        val length = payload.size
        val header = ByteArrayOutputStream()
        header.write(if (fin) 0x80 or opcode else opcode)
        when {
            length < 126 -> header.write(length)
            length <= 0xFFFF -> {
                header.write(126)
                header.write(length ushr 8)
                header.write(length)
            }

            else -> {
                header.write(127)
                var remaining = length.toLong()
                repeat(8) {
                    val shift = (7 - it) * 8
                    header.write(((remaining ushr shift) and 0xFF).toInt())
                }
            }
        }
        return header.toByteArray() + payload
    }

    private fun parseClientFrame(bytes: ByteArray, offset: Int): ParsedFrame {
        var index = offset
        val first = bytes[index++].toInt() and 0xFF
        val second = bytes[index++].toInt() and 0xFF
        val masked = second and 0x80 != 0
        var length = second and 0x7F
        if (length == 126) {
            length = ((bytes[index].toInt() and 0xFF) shl 8) or (bytes[index + 1].toInt() and 0xFF)
            index += 2
        } else if (length == 127) {
            length = 0
            repeat(8) {
                length = (length shl 8) or (bytes[index++].toInt() and 0xFF)
            }
        }
        val mask = if (masked) bytes.copyOfRange(index, index + 4).also { index += 4 } else null
        val payload = bytes.copyOfRange(index, index + length)
        if (mask != null) {
            payload.indices.forEach { payloadIndex ->
                payload[payloadIndex] =
                    (payload[payloadIndex].toInt() xor mask[payloadIndex % 4].toInt()).toByte()
            }
        }
        return ParsedFrame(first, masked, payload)
    }

    private fun ByteArray.indexAfterHeader(): Int {
        val marker = "\r\n\r\n".toByteArray()
        for (index in 0..size - marker.size) {
            if (copyOfRange(index, index + marker.size).contentEquals(marker)) {
                return index + marker.size
            }
        }
        error("WebSocket 握手请求缺少结束标记")
    }

    private data class ParsedFrame(
        val firstByte: Int,
        val masked: Boolean,
        val payload: ByteArray,
    ) {
        val opcode: Int get() = firstByte and 0x0F
    }
}
