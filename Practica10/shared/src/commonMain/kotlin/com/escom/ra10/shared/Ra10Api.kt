package com.escom.ra10.shared

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import kotlin.coroutines.cancellation.CancellationException

enum class ErrorKind { Network, Unauthorized, Forbidden, NotFound, Stale, BadRequest, Server }

sealed interface ApiResult<out T> {
    data class Ok<T>(val value: T) : ApiResult<T>
    data class Err(val kind: ErrorKind, val message: String = "") : ApiResult<Nothing>
}

class Ra10Api(private val baseUrl: String) {
    var token: String? = null

    private val client = HttpClient {
        install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        install(HttpTimeout) {
            requestTimeoutMillis = 8_000
            connectTimeoutMillis = 5_000
        }
    }

    private suspend inline fun <reified T> call(block: () -> HttpResponse): ApiResult<T> = try {
        val r = block()
        when (r.status.value) {
            in 200..299 -> ApiResult.Ok(r.body<T>())
            400 -> ApiResult.Err(ErrorKind.BadRequest)
            401 -> ApiResult.Err(ErrorKind.Unauthorized)
            403 -> ApiResult.Err(ErrorKind.Forbidden)
            404 -> ApiResult.Err(ErrorKind.NotFound)
            409 -> ApiResult.Err(ErrorKind.Stale)
            else -> ApiResult.Err(ErrorKind.Server, "HTTP ${r.status.value}")
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        ApiResult.Err(ErrorKind.Network, e.message ?: "")
    }

    private fun io.ktor.client.request.HttpRequestBuilder.auth() {
        token?.let { header(HttpHeaders.Authorization, "Bearer $it") }
    }

    suspend fun login(user: String, pass: String): ApiResult<LoginResponse> =
        call<LoginResponse> {
            client.post("$baseUrl/auth/login") {
                contentType(ContentType.Application.Json)
                setBody(LoginRequest(user, pass))
            }
        }.also { if (it is ApiResult.Ok) token = it.value.token }

    suspend fun contents(): ApiResult<List<Content>> =
        call { client.get("$baseUrl/content") { auth() } }

    suspend fun content(id: String): ApiResult<Content> =
        call { client.get("$baseUrl/content/$id") { auth() } }

    suspend fun createSession(): ApiResult<SessionInfo> =
        call { client.post("$baseUrl/sessions") }

    suspend fun pair(sessionId: String, pairToken: String): ApiResult<Ack> =
        call {
            client.post("$baseUrl/sessions/$sessionId/pair") {
                auth(); contentType(ContentType.Application.Json); setBody(PairRequest(pairToken))
            }
        }

    suspend fun select(sessionId: String, contentId: String, seq: Long): ApiResult<Ack> =
        call {
            client.post("$baseUrl/sessions/$sessionId/select") {
                auth(); contentType(ContentType.Application.Json); setBody(SelectRequest(contentId, seq))
            }
        }

    suspend fun state(sessionId: String, tvToken: String): ApiResult<SessionState> =
        call { client.get("$baseUrl/sessions/$sessionId/state") { header("X-TV-Token", tvToken) } }
}
