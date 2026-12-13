package com.gamepulse.data.remote.wuwa

import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class WuwaHttpResponse(val statusCode: Int, val body: String)

interface WuwaHttpTransport {
    suspend fun post(url: String, jsonBody: String, headers: Map<String, String>): WuwaHttpResponse
}

class HttpUrlConnectionWuwaTransport(
    private val connectTimeoutMs: Int = 15_000,
    private val readTimeoutMs: Int = 15_000
) : WuwaHttpTransport {

    override suspend fun post(
        url: String,
        jsonBody: String,
        headers: Map<String, String>
    ): WuwaHttpResponse = withContext(Dispatchers.IO) {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = connectTimeoutMs
            readTimeout = readTimeoutMs
            headers.forEach { (name, value) -> setRequestProperty(name, value) }
        }
        try {
            connection.outputStream.use { it.write(jsonBody.toByteArray(Charsets.UTF_8)) }
            val statusCode = connection.responseCode
            val stream = if (statusCode in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            WuwaHttpResponse(statusCode = statusCode, body = body)
        } finally {
            connection.disconnect()
        }
    }
}
