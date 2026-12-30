package com.tdvorak.nothingmodes.automation.lifecycle

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.CopyOnWriteArrayList

class LocalApiServerTest {
    private fun freePort(): Int = ServerSocket(0).use { it.localPort }

    private fun rawRequest(
        port: Int,
        request: String,
    ): String {
        var lastError: Exception? = null
        repeat(20) {
            try {
                Socket("127.0.0.1", port).use { socket ->
                    socket.soTimeout = 5_000
                    val out = socket.getOutputStream()
                    out.write(request.toByteArray())
                    out.flush()
                    return socket.getInputStream().bufferedReader().readText()
                }
            } catch (e: Exception) {
                lastError = e
                Thread.sleep(50)
            }
        }
        throw AssertionError("Could not connect to local API server", lastError)
    }

    @Test
    fun `local api rejects missing key and dispatches authenticated requests`() {
        val port = freePort()
        val received = CopyOnWriteArrayList<LocalApiRequest>()
        val server =
            LocalApiServer(port, "secret-token") { request ->
                received += request
                LocalApiResponse(200, """{"ok":true,"path":"/${request.path}"}""")
            }
        server.start()
        try {
            val unauthorized =
                rawRequest(
                    port,
                    "POST /hook HTTP/1.1\r\nHost: localhost\r\nContent-Length: 2\r\n\r\n{}",
                )
            assertTrue(unauthorized.startsWith("HTTP/1.1 401"))
            assertTrue(received.isEmpty())

            val payload = """{"event":"arrived"}"""
            val authorized =
                rawRequest(
                    port,
                    "POST /hook HTTP/1.1\r\nHost: localhost\r\nX-API-Key: secret-token\r\n" +
                        "Content-Length: ${payload.length}\r\n\r\n$payload",
                )
            assertTrue(authorized.startsWith("HTTP/1.1 200"))
            assertEquals(1, received.size)
            assertEquals("hook", received.single().path)
            assertEquals("POST", received.single().method)
            assertEquals(payload, received.single().body)

            val queryAuth =
                rawRequest(
                    port,
                    "GET /hook?key=secret-token HTTP/1.1\r\nHost: localhost\r\n\r\n",
                )
            assertTrue(queryAuth.startsWith("HTTP/1.1 200"))
            assertEquals(2, received.size)
            assertEquals("GET", received.last().method)
            assertEquals("secret-token", received.last().query["key"])
        } finally {
            server.stop()
        }
    }

    @Test
    fun `local api rejects oversized bodies`() {
        val port = freePort()
        val server =
            LocalApiServer(port, "secret-token") {
                error("should not dispatch")
            }
        server.start()
        try {
            val response =
                rawRequest(
                    port,
                    "POST /hook HTTP/1.1\r\nHost: localhost\r\nX-API-Key: secret-token\r\n" +
                        "Content-Length: 40960\r\n\r\n",
                )
            assertTrue(response.startsWith("HTTP/1.1 413"))
        } finally {
            server.stop()
        }
    }
}
