package com.gamepulse.data.remote.hoyolab

import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class HoYoLabHttpResponse(val statusCode: Int, val body: String)

interface HoYoLabHttpTransport {
    suspend fun get(url: String, headers: Map<String, String>): HoYoLabHttpResponse
}

class HttpUrlConnectionTransport(
    private val connectTimeoutMs: Int = 15_000,
    private val readTimeoutMs: Int = 15_000
) : HoYoLabHttpTransport {

    override suspend fun get(url: String, headers: Map<String, String>): HoYoLabHttpResponse =
        withContext(Dispatchers.IO) {
            val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = connectTimeoutMs
                readTimeout = readTimeoutMs
                headers.forEach { (name, value) -> setRequestProperty(name, value) }
            }
            try {
                val statusCode = connection.responseCode
                val stream = if (statusCode in 200..299) connection.inputStream else connection.errorStream
                val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                HoYoLabHttpResponse(statusCode = statusCode, body = body)
            } finally {
                connection.disconnect()
            }
        }
}
