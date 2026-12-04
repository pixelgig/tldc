package com.tldc.owner.data

import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody

class ApiException(val status: Int, message: String, val code: String = "") : Exception(message)
class NotAuthenticatedException(message: String = "Sign in required") : Exception(message)

class ApiClient {
    private val json = kotlinx.serialization.json.Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        encodeDefaults = true
    }
    private val client = okhttp3.OkHttpClient.Builder()
        .connectTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
        .readTimeout(20, java.util.concurrent.TimeUnit.SECONDS)
        .writeTimeout(20, java.util.concurrent.TimeUnit.SECONDS)
        .callTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
        .build()

    private fun url(base: String, path: String, params: Map<String, String> = emptyMap()): okhttp3.HttpUrl {
        val b = (base.trimEnd('/') + path).toHttpUrl().newBuilder()
        params.forEach { (k, v) -> b.addQueryParameter(k, v) }
        return b.build()
    }
    private fun request(
        base: String,
        path: String,
        method: String = "GET",
        token: String? = null,
        body: String? = null,
        params: Map<String, String> = emptyMap(),
        allowAuthChallenge: Boolean = true
    ): String {
        val builder = okhttp3.Request.Builder()
            .url(url(base, path, params))
            .header("Accept", "application/json")
            .header("User-Agent", "TLDC-Owner-Android/1.0")
        if (token != null) builder.header("Authorization", "Bearer $token")
        if (body != null) {
            builder.header("Content-Type", "application/json")
            builder.header("Origin", base.trimEnd('/'))
            builder.method(method, body.toRequestBody("application/json".toMediaType()))
        } else {
            builder.method(method, null)
        }
        client.newCall(builder.build()).execute().use { response ->
            val text = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val parsed = runCatching { json.decodeFromString<ApiErrorResponse>(text) }.getOrNull()
                if (allowAuthChallenge && (response.code == 401 || response.code == 403)) throw NotAuthenticatedException()
                val fallback = if (response.code == 401) "Invalid username or password" else "Server unavailable"
                throw ApiException(response.code, parsed?.message?.takeIf { it.isNotBlank() } ?: fallback, parsed?.error.orEmpty())
            }
            return text
        }
    }

    suspend fun login(base: String, username: String, password: String): MobileLoginResponse = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        json.decodeFromString(
            request(
                base,
                "/api/mobile/login",
                "POST",
                body = json.encodeToString(LoginRequest(username, password)),
                allowAuthChallenge = false
            )
        )
    }

    suspend fun logout(base: String, token: String) = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        runCatching { request(base, "/api/logout", "POST", token, "{}") }
        Unit
    }

    suspend fun session(base: String, token: String): SessionResponse = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        json.decodeFromString(request(base, "/api/mobile/session", token = token))
    }

    suspend fun bootstrap(base: String, token: String): BootstrapResponse = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        json.decodeFromString(request(base, "/api/mobile/bootstrap", token = token))
    }

    suspend fun changes(base: String, token: String, since: Long, after: Long): ChangesResponse = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        json.decodeFromString(request(base, "/api/mobile/changes", token = token, params = mapOf("since" to since.toString(), "after" to after.toString(), "limit" to "300")))
    }

    suspend fun page(base: String, token: String, table: String, after: String = ""): PageResponse = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        json.decodeFromString(request(base, "/api/mobile/page", token = token, params = mapOf("table" to table, "after" to after, "limit" to "500")))
    }

    suspend fun customer(base: String, token: String, id: String): CustomerHistoryResponse = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        json.decodeFromString(request(base, "/api/mobile/customer", token = token, params = mapOf("id" to id)))
    }

    suspend fun searchCustomers(base: String, token: String, query: String): CustomersResponse = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        json.decodeFromString(request(base, "/api/mobile/customers", token = token, params = mapOf("q" to query, "limit" to "20")))
    }

    suspend fun order(base: String, token: String, id: String): OrderResponse = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        json.decodeFromString(request(base, "/api/mobile/order", token = token, params = mapOf("id" to id)))
    }

    suspend fun mutate(base: String, token: String, operation: Operation): MutationAck = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        json.decodeFromString(request(base, "/api/mutations", "POST", token, json.encodeToString(operation)))
    }

    fun <T> decodeRow(row: kotlinx.serialization.json.JsonObject, serializer: kotlinx.serialization.DeserializationStrategy<T>): T =
        json.decodeFromJsonElement(serializer, row)

    fun <T> toJsonObject(serializer: kotlinx.serialization.SerializationStrategy<T>, value: T): kotlinx.serialization.json.JsonObject =
        json.encodeToJsonElement(serializer, value) as kotlinx.serialization.json.JsonObject
}
