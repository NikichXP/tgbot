package com.nikichxp.tgbot.dashboard.config

import com.sun.net.httpserver.HttpServer
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.URI
import java.util.zip.GZIPOutputStream

class TelegramJwkSetFetchTest {

    private val server = HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0).apply { start() }

    @AfterEach
    fun stop() = server.stop(0)

    private fun fetch(body: ByteArray, status: Int = 200, encoding: String? = null): String {
        server.createContext("/jwks") { exchange ->
            encoding?.let { exchange.responseHeaders.add("Content-Encoding", it) }
            exchange.sendResponseHeaders(status, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        val url = URI("http://${server.address.address.hostAddress}:${server.address.port}/jwks").toURL()
        return TelegramOidcConfig.fetchJwkSet(url).content
    }

    private fun gzip(text: String) = ByteArrayOutputStream().also { out ->
        GZIPOutputStream(out).use { it.write(text.toByteArray()) }
    }.toByteArray()

    @Test
    fun `unpacks gzip that telegram sends unasked`() {
        assertThat(fetch(gzip("""{"keys":[]}"""), encoding = "gzip")).isEqualTo("""{"keys":[]}""")
    }

    @Test
    fun `reads plain response`() {
        assertThat(fetch("""{"keys":[]}""".toByteArray())).isEqualTo("""{"keys":[]}""")
    }

    @Test
    fun `fails on error status and on oversized unpacked body`() {
        assertThrows<IOException> { fetch(ByteArray(0), status = 500) }
        server.removeContext("/jwks")
        assertThrows<IOException> { fetch(gzip("x".repeat(100_000)), encoding = "gzip") }
    }
}
