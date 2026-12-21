package com.example.data.remote

import android.content.Context
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.DeviceCapabilities
import com.example.DevicePerformance
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.Dispatcher
import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONObject
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import java.util.regex.Pattern

object PiFlixConfig {
    const val BASE_HOST = "piflixofficial.dpdns.org"
    const val BASE_URL = "https://piflixofficial.dpdns.org"
    const val BASE_URL_SLASH = "https://piflixofficial.dpdns.org/"
    const val COOKIE_SESSION_SENTINEL = "__cookie_session__"

    fun resolveUrl(path: String?): String? {
        if (path.isNullOrBlank()) return null
        return if (path.startsWith("http://") || path.startsWith("https://") || path.startsWith("file://")) {
            path
        } else if (path.startsWith("/")) {
            "$BASE_URL$path"
        } else {
            "$BASE_URL_SLASH$path"
        }
    }

    fun streamUrl(trackId: Int): String = "$BASE_URL/api/stream/$trackId"

    fun posterUrl(trackId: Int, width: Int = 360): String = "$BASE_URL/api/poster/$trackId?w=$width"
}

sealed interface CsrfLoginOutcome {
    data class BearerToken(val token: String, val username: String?, val role: String?) : CsrfLoginOutcome
    data class CookieSession(
        val cookies: List<Cookie>,
        val csrfToken: String?,
        val username: String?,
        val role: String?
    ) : CsrfLoginOutcome
    data class Failure(val httpCode: Int, val message: String?) : CsrfLoginOutcome
}

class NetworkModule(
    context: Context,
    private val capabilities: DeviceCapabilities = DevicePerformance.inspect(context)
) {

    private val tokenRef = AtomicReference<String?>(null)
    private val csrfTokenRef = AtomicReference<String?>(null)
    private val cookieSessionActive = AtomicBoolean(false)
    private val sessionCookies = ConcurrentHashMap<String, Cookie>()

    fun updateToken(token: String?) {
        val clean = token?.trim()?.takeIf { it.isNotBlank() }
        if (clean == PiFlixConfig.COOKIE_SESSION_SENTINEL) {
            tokenRef.set(null)
        } else {
            tokenRef.set(clean)
            if (clean != null) {
                cookieSessionActive.set(false)
                sessionCookies.clear()
                csrfTokenRef.set(null)
            }
        }
    }

    fun activateCookieSession(cookies: List<Cookie>, csrfToken: String?) {
        tokenRef.set(null)
        sessionCookies.clear()
        cookies.forEach { c ->
            sessionCookies["${c.domain}|${c.path}|${c.name}"] = c
        }
        csrfTokenRef.set(csrfToken?.trim()?.takeIf { it.isNotBlank() })
        cookieSessionActive.set(true)
    }

    fun activateCookieSessionFromJson(cookiesJson: String, csrfToken: String?) {
        val restored = deserializeCookies(cookiesJson)
        if (restored.isNotEmpty()) {
            activateCookieSession(restored, csrfToken)
        }
    }

    fun clearAuth() {
        tokenRef.set(null)
        cookieSessionActive.set(false)
        sessionCookies.clear()
        csrfTokenRef.set(null)
    }

    fun currentToken(): String? = tokenRef.get()

    private val controlledCookieJar = object : CookieJar {
        override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
            if (cookieSessionActive.get() && url.host.equals(PiFlixConfig.BASE_HOST, ignoreCase = true)) {
                cookies.forEach { c ->
                    sessionCookies["${c.domain}|${c.path}|${c.name}"] = c
                }
            }
        }

        override fun loadForRequest(url: HttpUrl): List<Cookie> {
            val isLoginCall = url.encodedPath == "/api/app/login"
            if (!cookieSessionActive.get() || isLoginCall || !url.host.equals(PiFlixConfig.BASE_HOST, ignoreCase = true)) {
                return emptyList()
            }
            val now = System.currentTimeMillis()
            return sessionCookies.values.filter { it.expiresAt >= now && it.matches(url) }
        }
    }

    private val authInterceptor = Interceptor { chain ->
        val original = chain.request()
        val isTargetHost = original.url.host.equals(PiFlixConfig.BASE_HOST, ignoreCase = true)
        val path = original.url.encodedPath
        val isLoginRequest = isTargetHost && (path == "/api/app/login" || path == "/login")

        val requestBuilder = original.newBuilder()
        if (isLoginRequest) {
            // Never send stale Bearer tokens or session cookies to /api/app/login
            requestBuilder.removeHeader("Authorization")
            requestBuilder.removeHeader("Cookie")
            requestBuilder.header("Accept", "application/json")
        } else if (isTargetHost) {
            val token = tokenRef.get()
            if (!token.isNullOrBlank()) {
                requestBuilder.header("Authorization", "Bearer $token")
            } else if (cookieSessionActive.get() && original.method in MUTATING_METHODS) {
                csrfTokenRef.get()?.let { csrf ->
                    requestBuilder.header("X-CSRF-Token", csrf)
                    requestBuilder.header("Origin", PiFlixConfig.BASE_URL)
                    requestBuilder.header("Referer", PiFlixConfig.BASE_URL_SLASH)
                }
            }
        }

        return@Interceptor chain.proceed(requestBuilder.build())
    }

    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .cookieJar(controlledCookieJar)
        .addInterceptor(authInterceptor)
        .dispatcher(
            Dispatcher().apply {
                maxRequests = if (capabilities.isLowSpec) 8 else 24
                maxRequestsPerHost = if (capabilities.isLowSpec) 3 else 6
            }
        )
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    /**
     * Fallback for deployments where /api/app/login goes through Flask CSRF validation
     * or only web form /login is enabled:
     * 1) Fetches "/" with a merging cookie jar to grab CSRF token + session cookie.
     * 2) Retries POST /api/app/login with X-CSRF-Token + csrf_token JSON field.
     * 3) If /api/app/login still fails with 400/404/405, submits web POST /login and verifies /api/app/me.
     */
    fun loginWithCsrfAndFormFallback(
        username: String,
        password: String,
        baseUrl: String = PiFlixConfig.BASE_URL
    ): CsrfLoginOutcome {
        val cleanBase = baseUrl.trimEnd('/')
        val jarCookies = ConcurrentHashMap<String, Cookie>()
        val tempJar = object : CookieJar {
            override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
                cookies.forEach { c ->
                    jarCookies["${c.domain}|${c.path}|${c.name}"] = c
                }
            }

            override fun loadForRequest(url: HttpUrl): List<Cookie> {
                val now = System.currentTimeMillis()
                return jarCookies.values.filter { it.expiresAt >= now && it.matches(url) }
            }
        }
        val csrfClient = OkHttpClient.Builder()
            .cookieJar(tempJar)
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()

        val homeHtml = csrfClient.newCall(
            Request.Builder().url("$cleanBase/").get().build()
        ).execute().use { it.body?.string().orEmpty() }

        var csrfToken = extractCsrfToken(homeHtml)

        val payload = JSONObject().apply {
            put("username", username)
            put("password", password)
            if (!csrfToken.isNullOrBlank()) {
                put("csrf_token", csrfToken)
            }
        }.toString()

        val apiReqBuilder = Request.Builder()
            .url("$cleanBase/api/app/login")
            .header("Accept", "application/json")
            .header("Referer", "$cleanBase/")
            .header("Origin", cleanBase)
        if (!csrfToken.isNullOrBlank()) {
            apiReqBuilder.header("X-CSRF-Token", csrfToken)
        }
        val apiReq = apiReqBuilder
            .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        var apiCode = 0
        var apiRaw = ""
        csrfClient.newCall(apiReq).execute().use { resp ->
            apiCode = resp.code
            apiRaw = resp.body?.string().orEmpty()
        }

        val parsedApi = runCatching { moshi.adapter(LoginResponse::class.java).fromJson(apiRaw) }.getOrNull()
        if (apiCode in 200..299 && parsedApi?.success == true && !parsedApi.token.isNullOrBlank()) {
            return CsrfLoginOutcome.BearerToken(
                token = parsedApi.token.trim(),
                username = parsedApi.username,
                role = parsedApi.role
            )
        }
        if (apiCode in setOf(401, 403, 429) && parsedApi?.error?.isNotBlank() == true) {
            return CsrfLoginOutcome.Failure(apiCode, parsedApi.error)
        }

        // Fall back to standard web form /login + /api/app/me verification
        if (apiCode in setOf(400, 403, 404, 405)) {
            val formBodyBuilder = okhttp3.FormBody.Builder()
                .add("username", username)
                .add("password", password)
                .add("remember", "on")
            if (!csrfToken.isNullOrBlank()) {
                formBodyBuilder.add("csrf_token", csrfToken)
            }
            val formReqBuilder = Request.Builder()
                .url("$cleanBase/login")
                .header("Referer", "$cleanBase/")
                .header("Origin", cleanBase)
            if (!csrfToken.isNullOrBlank()) {
                formReqBuilder.header("X-CSRF-Token", csrfToken)
            }
            val loginHtml = csrfClient.newCall(formReqBuilder.post(formBodyBuilder.build()).build()).execute().use {
                it.body?.string().orEmpty()
            }
            val flashedErr = extractFlashAlert(loginHtml)

            val meReq = Request.Builder()
                .url("$cleanBase/api/app/me")
                .header("Accept", "application/json")
                .get()
                .build()
            var meCode = 0
            var meRaw = ""
            csrfClient.newCall(meReq).execute().use { resp ->
                meCode = resp.code
                meRaw = resp.body?.string().orEmpty()
            }
            val meParsed = runCatching { moshi.adapter(MeResponse::class.java).fromJson(meRaw) }.getOrNull()
            if (meCode in 200..299 && meParsed?.success == true) {
                val refreshedHtml = csrfClient.newCall(
                    Request.Builder().url("$cleanBase/").get().build()
                ).execute().use { it.body?.string().orEmpty() }
                csrfToken = extractCsrfToken(refreshedHtml) ?: csrfToken
                return CsrfLoginOutcome.CookieSession(
                    cookies = jarCookies.values.toList(),
                    csrfToken = csrfToken,
                    username = meParsed.username,
                    role = meParsed.role
                )
            }
            if (!flashedErr.isNullOrBlank()) {
                return CsrfLoginOutcome.Failure(401, flashedErr)
            }
        }

        return CsrfLoginOutcome.Failure(
            apiCode,
            parsedApi?.error?.takeIf { it.isNotBlank() }
        )
    }

    fun registerUser(username: String, password: String, baseUrl: String = PiFlixConfig.BASE_URL): Pair<Boolean, String?> {
        val cleanBase = baseUrl.trimEnd('/')
        val jarCookies = ConcurrentHashMap<String, Cookie>()
        val tempJar = object : CookieJar {
            override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
                cookies.forEach { c -> jarCookies["${c.domain}|${c.path}|${c.name}"] = c }
            }
            override fun loadForRequest(url: HttpUrl): List<Cookie> {
                val now = System.currentTimeMillis()
                return jarCookies.values.filter { it.expiresAt >= now && it.matches(url) }
            }
        }
        val client = OkHttpClient.Builder().cookieJar(tempJar).connectTimeout(20, TimeUnit.SECONDS).build()
        val homeHtml = client.newCall(Request.Builder().url("$cleanBase/register").get().build()).execute().use { it.body?.string().orEmpty() }
        val csrfToken = extractCsrfToken(homeHtml)

        val formBuilder = okhttp3.FormBody.Builder()
            .add("username", username)
            .add("password", password)
        if (!csrfToken.isNullOrBlank()) {
            formBuilder.add("csrf_token", csrfToken)
        }
        val reqBuilder = Request.Builder()
            .url("$cleanBase/register")
            .header("Referer", "$cleanBase/register")
            .header("Origin", cleanBase)
        if (!csrfToken.isNullOrBlank()) {
            reqBuilder.header("X-CSRF-Token", csrfToken)
        }

        client.newCall(reqBuilder.post(formBuilder.build()).build()).execute().use { resp ->
            val code = resp.code
            val body = resp.body?.string().orEmpty()
            if (code in 200..399) {
                return true to null
            }
            // Extract flash error if present
            val err = extractFlashAlert(body) ?: (if (body.contains("taken", true)) "That username is already taken." else "Registration failed ($code).")
            return false to err
        }
    }

    fun requestPasswordReset(username: String, baseUrl: String = PiFlixConfig.BASE_URL): Pair<Boolean, String?> {
        val cleanBase = baseUrl.trimEnd('/')
        val jarCookies = ConcurrentHashMap<String, Cookie>()
        val tempJar = object : CookieJar {
            override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
                cookies.forEach { c -> jarCookies["${c.domain}|${c.path}|${c.name}"] = c }
            }
            override fun loadForRequest(url: HttpUrl): List<Cookie> {
                val now = System.currentTimeMillis()
                return jarCookies.values.filter { it.expiresAt >= now && it.matches(url) }
            }
        }
        val client = OkHttpClient.Builder().cookieJar(tempJar).connectTimeout(20, TimeUnit.SECONDS).build()
        val homeHtml = client.newCall(Request.Builder().url("$cleanBase/forgot-password").get().build()).execute().use { it.body?.string().orEmpty() }
        val csrfToken = extractCsrfToken(homeHtml)

        val formBuilder = okhttp3.FormBody.Builder()
            .add("username", username)
        if (!csrfToken.isNullOrBlank()) {
            formBuilder.add("csrf_token", csrfToken)
        }
        val reqBuilder = Request.Builder()
            .url("$cleanBase/forgot-password")
            .header("Referer", "$cleanBase/forgot-password")
            .header("Origin", cleanBase)
        if (!csrfToken.isNullOrBlank()) {
            reqBuilder.header("X-CSRF-Token", csrfToken)
        }

        client.newCall(reqBuilder.post(formBuilder.build()).build()).execute().use { resp ->
            val code = resp.code
            val body = resp.body?.string().orEmpty()
            if (code in 200..399) {
                return true to null
            }
            val err = extractFlashAlert(body) ?: "Password reset request failed ($code)."
            return false to err
        }
    }

    val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    val retrofit: Retrofit = Retrofit.Builder()
        .baseUrl(PiFlixConfig.BASE_URL_SLASH)
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()

    val api: PiFlixApi = retrofit.create(PiFlixApi::class.java)

    val imageLoader: ImageLoader = ImageLoader.Builder(context)
        .okHttpClient(okHttpClient)
        .bitmapConfig(android.graphics.Bitmap.Config.RGB_565)
        .allowRgb565(true)
        .respectCacheHeaders(false)
        .memoryCache {
            MemoryCache.Builder(context)
                .maxSizePercent(if (capabilities.isLowSpec) 0.10 else 0.15)
                .build()
        }
        .diskCache {
            DiskCache.Builder()
                .directory(context.cacheDir.resolve("poster_cache"))
                .maxSizeBytes(if (capabilities.isLowSpec) 32L * 1024 * 1024 else 64L * 1024 * 1024)
                .build()
        }
        .crossfade(false)
        .build()

    companion object {
        private val MUTATING_METHODS = setOf("POST", "PUT", "PATCH", "DELETE")

        private val CSRF_META_NAME_FIRST: Pattern = Pattern.compile(
            """<meta[^>]+name=["']csrf-token["'][^>]+content=["']([^"']+)["']""",
            Pattern.CASE_INSENSITIVE
        )
        private val CSRF_META_CONTENT_FIRST: Pattern = Pattern.compile(
            """<meta[^>]+content=["']([^"']+)["'][^>]+name=["']csrf-token["']""",
            Pattern.CASE_INSENSITIVE
        )
        private val CSRF_INPUT_NAME_FIRST: Pattern = Pattern.compile(
            """<input[^>]+name=["']csrf_token["'][^>]+value=["']([^"']+)["']""",
            Pattern.CASE_INSENSITIVE
        )
        private val CSRF_JS_VAR: Pattern = Pattern.compile(
            """CSRF_TOKEN\s*=\s*["']([^"']+)["']"""
        )
        private val FLASH_ALERT_PATTERN: Pattern = Pattern.compile(
            """<div[^>]+role=["']alert["'][^>]*>([^<]+)</div>""",
            Pattern.CASE_INSENSITIVE
        )

        fun extractCsrfToken(html: String): String? {
            if (html.isBlank()) return null
            for (pattern in listOf(CSRF_META_NAME_FIRST, CSRF_META_CONTENT_FIRST, CSRF_INPUT_NAME_FIRST, CSRF_JS_VAR)) {
                val matcher = pattern.matcher(html)
                if (matcher.find()) {
                    val found = matcher.group(1)?.trim()
                    if (!found.isNullOrBlank()) return found
                }
            }
            return null
        }

        fun extractFlashAlert(html: String): String? {
            if (html.isBlank()) return null
            val matcher = FLASH_ALERT_PATTERN.matcher(html)
            if (matcher.find()) {
                return matcher.group(1)?.trim()?.takeIf { it.isNotBlank() }
            }
            return null
        }

        private data class SerializedCookie(
            val name: String,
            val value: String,
            val domain: String,
            val path: String,
            val expiresAt: Long,
            val secure: Boolean,
            val httpOnly: Boolean,
            val hostOnly: Boolean
        )

        private val cookieListAdapter by lazy {
            val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
            val listType = Types.newParameterizedType(List::class.java, SerializedCookie::class.java)
            moshi.adapter<List<SerializedCookie>>(listType)
        }

        fun serializeCookies(cookies: List<Cookie>): String {
            val items = cookies.map { c ->
                SerializedCookie(
                    name = c.name,
                    value = c.value,
                    domain = c.domain,
                    path = c.path,
                    expiresAt = c.expiresAt,
                    secure = c.secure,
                    httpOnly = c.httpOnly,
                    hostOnly = c.hostOnly
                )
            }
            return cookieListAdapter.toJson(items)
        }

        fun deserializeCookies(raw: String): List<Cookie> {
            if (raw.isBlank()) return emptyList()
            return runCatching {
                val items = cookieListAdapter.fromJson(raw).orEmpty()
                items.mapNotNull { item ->
                    runCatching {
                        val builder = Cookie.Builder()
                            .name(item.name)
                            .value(item.value)
                            .path(item.path.ifBlank { "/" })
                            .expiresAt(item.expiresAt)
                        val domain = item.domain.ifBlank { PiFlixConfig.BASE_HOST }
                        if (item.hostOnly) builder.hostOnlyDomain(domain) else builder.domain(domain)
                        if (item.secure) builder.secure()
                        if (item.httpOnly) builder.httpOnly()
                        builder.build()
                    }.getOrNull()
                }
            }.getOrDefault(emptyList())
        }
    }
}
