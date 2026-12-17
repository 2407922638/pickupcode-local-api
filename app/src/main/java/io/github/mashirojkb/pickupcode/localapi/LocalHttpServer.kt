package io.github.mashirojkb.pickupcode.localapi

import kotlinx.coroutines.runBlocking
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.URLDecoder
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.ThreadFactory
import java.util.concurrent.atomic.AtomicInteger

class LocalHttpServer(
    private val bindAddress: InetAddress,
    private val port: Int,
    private val handler: suspend (LocalApiRequest) -> LocalApiResponse
) {
    @Volatile
    private var running = false
    private var serverSocket: ServerSocket? = null
    private var executor: ExecutorService? = null
    private var acceptThread: Thread? = null

    val isRunning: Boolean
        get() = running

    val localPort: Int
        get() = serverSocket?.localPort ?: port

    fun start() {
        synchronized(this) {
            if (running) return
            val socket = ServerSocket()
            try {
                socket.reuseAddress = true
                socket.bind(InetSocketAddress(bindAddress, port), 16)
            } catch (error: Throwable) {
                socket.close()
                throw error
            }
            serverSocket = socket
            val counter = AtomicInteger(0)
            val factory = ThreadFactory { runnable ->
                Thread(runnable, "pickup-local-api-${counter.incrementAndGet()}").apply {
                    isDaemon = true
                }
            }
            executor = Executors.newFixedThreadPool(4, factory)
            running = true
            acceptThread = Thread({ acceptLoop(socket) }, "pickup-local-api-accept").apply {
                isDaemon = true
                start()
            }
        }
    }

    fun stop() {
        synchronized(this) {
            if (!running && serverSocket == null) return
            running = false
            try {
                serverSocket?.close()
            } catch (_: IOException) {
            }
            serverSocket = null
            executor?.shutdownNow()
            executor = null
            acceptThread = null
        }
    }

    private fun acceptLoop(socket: ServerSocket) {
        while (running && !socket.isClosed) {
            try {
                val client = socket.accept()
                val currentExecutor = executor
                if (currentExecutor == null || currentExecutor.isShutdown) {
                    client.close()
                } else {
                    try {
                        currentExecutor.execute { handleClient(client) }
                    } catch (_: Throwable) {
                        client.close()
                    }
                }
            } catch (_: IOException) {
                if (!running || socket.isClosed) break
            }
        }
    }

    private fun handleClient(socket: java.net.Socket) {
        try {
            socket.use { client ->
                client.soTimeout = 5000
                val input = BufferedInputStream(client.getInputStream())
                val output = BufferedOutputStream(client.getOutputStream())
                val response = try {
                    val request = readRequest(input, output)
                    runBlocking { handler(request) }
                } catch (error: HttpParseException) {
                    LocalApiResponse(
                        status = error.status,
                        body = "{\"ok\":false,\"error\":${quoteJson(error.message)}}"
                    )
                } catch (error: Throwable) {
                    LocalApiResponse(
                        status = 500,
                        body = "{\"ok\":false,\"error\":${quoteJson(error.message ?: "internal error")}}"
                    )
                }
                writeResponse(output, response)
                output.flush()
            }
        } catch (_: IOException) {
        }
    }

    private fun readRequest(
        input: BufferedInputStream,
        output: BufferedOutputStream
    ): LocalApiRequest {
        val requestLine = readLine(input, MAX_REQUEST_LINE_BYTES)
            ?: throw HttpParseException(400, "empty request")
        val parts = requestLine.split(' ').filter { it.isNotEmpty() }
        if (parts.size < 3) throw HttpParseException(400, "malformed request line")
        val method = parts[0].uppercase()
        if (method != "GET" && method != "POST") {
            throw HttpParseException(405, "method not allowed")
        }
        val target = parts[1]
        if (target.length > MAX_REQUEST_TARGET_BYTES) {
            throw HttpParseException(414, "request target is too long")
        }

        val headers = linkedMapOf<String, String>()
        var headerBytes = 0
        while (true) {
            val line = readLine(input, MAX_HEADER_LINE_BYTES)
                ?: throw HttpParseException(400, "unexpected end of headers")
            if (line.isEmpty()) break
            headerBytes += line.length
            if (headers.size >= MAX_HEADER_COUNT || headerBytes > MAX_HEADER_TOTAL_BYTES) {
                throw HttpParseException(431, "request headers are too large")
            }
            val separator = line.indexOf(':')
            if (separator <= 0) throw HttpParseException(400, "malformed header")
            val name = line.substring(0, separator).trim().lowercase()
            val value = line.substring(separator + 1).trim()
            headers[name] = if (headers.containsKey(name)) "${headers[name]}, $value" else value
        }

        if (headers.containsKey("transfer-encoding")) {
            throw HttpParseException(400, "Transfer-Encoding is not supported")
        }
        if (headers["expect"]?.equals("100-continue", ignoreCase = true) == true) {
            output.write("HTTP/1.1 100 Continue\r\n\r\n".toByteArray(Charsets.US_ASCII))
            output.flush()
        }
        val contentLength = headers["content-length"]?.let { raw ->
            raw.toLongOrNull()?.takeIf { it >= 0 }
                ?: throw HttpParseException(400, "invalid Content-Length")
        } ?: 0L
        if (contentLength > LOCAL_API_MAX_BODY_BYTES) {
            throw HttpParseException(413, "request body is too large")
        }
        val bodyBytes = ByteArray(contentLength.toInt())
        var offset = 0
        while (offset < bodyBytes.size) {
            val read = input.read(bodyBytes, offset, bodyBytes.size - offset)
            if (read < 0) throw HttpParseException(400, "incomplete request body")
            offset += read
        }

        val queryIndex = target.indexOf('?')
        val rawPath = if (queryIndex >= 0) target.substring(0, queryIndex) else target
        val rawQuery = if (queryIndex >= 0) target.substring(queryIndex + 1) else ""
        val path = decodeComponent(rawPath)
        val query = linkedMapOf<String, String>()
        if (rawQuery.isNotEmpty()) {
            rawQuery.split('&').filter { it.isNotEmpty() }.forEach { pair ->
                val separator = pair.indexOf('=')
                val key = decodeComponent(if (separator >= 0) pair.substring(0, separator) else pair)
                val value = decodeComponent(if (separator >= 0) pair.substring(separator + 1) else "")
                query[key] = value
            }
        }
        return LocalApiRequest(
            method = method,
            path = path,
            query = query,
            headers = headers,
            body = if (bodyBytes.isEmpty()) "" else String(bodyBytes, Charsets.UTF_8)
        )
    }

    private fun writeResponse(output: BufferedOutputStream, response: LocalApiResponse) {
        val bodyBytes = response.body.toByteArray(Charsets.UTF_8)
        val reason = STATUS_REASONS[response.status] ?: "OK"
        val head = buildString {
            append("HTTP/1.1 ")
            append(response.status)
            append(' ')
            append(reason)
            append("\r\n")
            if (bodyBytes.isNotEmpty()) {
                append("Content-Type: ")
                append(response.contentType)
                append("\r\n")
            }
            append("Content-Length: ")
            append(bodyBytes.size)
            append("\r\n")
            append("Cache-Control: no-store\r\n")
            append("X-Content-Type-Options: nosniff\r\n")
            append("Connection: close\r\n\r\n")
        }.toByteArray(Charsets.US_ASCII)
        output.write(head)
        if (bodyBytes.isNotEmpty()) output.write(bodyBytes)
    }

    private fun readLine(input: BufferedInputStream, maxBytes: Int): String? {
        val buffer = ByteArrayOutputStream()
        while (true) {
            val value = input.read()
            if (value == -1) {
                if (buffer.size() == 0) return null
                break
            }
            if (value == '\n'.code) break
            if (buffer.size() >= maxBytes) throw HttpParseException(431, "line is too long")
            buffer.write(value)
        }
        val bytes = buffer.toByteArray()
        val length = if (bytes.isNotEmpty() && bytes.last() == '\r'.code.toByte()) {
            bytes.size - 1
        } else {
            bytes.size
        }
        return String(bytes, 0, length, Charsets.ISO_8859_1)
    }

    private fun decodeComponent(raw: String): String {
        return try {
            URLDecoder.decode(raw, "UTF-8")
        } catch (_: IllegalArgumentException) {
            raw
        }
    }

    private fun quoteJson(value: String): String {
        return buildString {
            append('"')
            value.forEach { ch ->
                when (ch) {
                    '"' -> append("\\\"")
                    '\\' -> append("\\\\")
                    '\n' -> append("\\n")
                    '\r' -> append("\\r")
                    '\t' -> append("\\t")
                    else -> if (ch.code < 0x20) append("\\u%04x".format(ch.code)) else append(ch)
                }
            }
            append('"')
        }
    }

    private class HttpParseException(val status: Int, override val message: String) : RuntimeException(message)

    companion object {
        private const val MAX_REQUEST_LINE_BYTES = 8 * 1024
        private const val MAX_REQUEST_TARGET_BYTES = 4096
        private const val MAX_HEADER_LINE_BYTES = 16 * 1024
        private const val MAX_HEADER_COUNT = 64
        private const val MAX_HEADER_TOTAL_BYTES = 32 * 1024

        private val STATUS_REASONS = mapOf(
            200 to "OK",
            202 to "Accepted",
            400 to "Bad Request",
            403 to "Forbidden",
            404 to "Not Found",
            405 to "Method Not Allowed",
            409 to "Conflict",
            413 to "Payload Too Large",
            414 to "URI Too Long",
            415 to "Unsupported Media Type",
            431 to "Request Header Fields Too Large",
            500 to "Internal Server Error"
        )
    }
}
