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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.withContext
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
import java.io.IOException
import java.net.URLDecoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference
import java.util.regex.Pattern

object PiFlixConfig {
    const val BASE_HOST = "piflix-one.vercel.app"
    const val BASE_URL = "https://piflix-one.vercel.app"
    const val BASE_URL_SLASH = "https://piflix-one.vercel.app/"
    const val COOKIE_SESSION_SENTINEL = "__cookie_session__"

    fun resolveUrl(path: String?): String? {
        val raw = path?.trim().orEmpty()
        if (raw.isEmpty()) return null
        return when {
            raw.startsWith("https://", ignoreCase = true) -> raw
            raw.startsWith("http://", ignoreCase = true) -> {
                val upgraded = "https://" + raw.removePrefix(raw.substring(0, 7))
                if (upgraded.startsWith("$BASE_URL/", ignoreCase = true) ||
                    upgraded.equals(BASE_URL, ignoreCase = true)
                ) upgraded else null
            }
            raw.startsWith("file://", ignoreCase = true) -> {
                if (raw.contains("..")) null else raw
            }
            raw.startsWith("/") -> "$BASE_URL$raw"
            raw.contains("://") -> null
            else -> "$BASE_URL_SLASH$raw"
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
    private val lastUnavailableEmitMs = AtomicLong(0L)
    private val lastReauthEmitMs = AtomicLong(0L)
    private val lastSuccessAtMs = AtomicLong(0L)
    private val lastLoginConfirmedAtMs = AtomicLong(0L)
    private val consecutiveFailures = AtomicInteger(0)

    private val _serverUnavailableEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 2)
    val serverUnavailableEvents: SharedFlow<Unit> = _serverUnavailableEvents.asSharedFlow()

    private val _reauthRequiredEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 2)
    val reauthRequiredEvents: SharedFlow<Unit> = _reauthRequiredEvents.asSharedFlow()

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
        cookieSessionActive.set(cookies.isNotEmpty())
    }

    fun activateCookieSessionFromJson(cookiesJson: String, csrfToken: String?) {
        val restored = deserializeCookies(cookiesJson)
        if (restored.isNotEmpty()) {
            activateCookieSession(restored, csrfToken)
        }
    }

    fun markOnlineConfirmed() {
        val now = System.currentTimeMillis()
        consecutiveFailures.set(0)
        lastSuccessAtMs.set(now)
        lastLoginConfirmedAtMs.set(now)
    }

    fun clearAuth() {
        tokenRef.set(null)
        cookieSessionActive.set(false)
        sessionCookies.clear()
        csrfTokenRef.set(null)
        consecutiveFailures.set(0)
        lastSuccessAtMs.set(0L)
        lastLoginConfirmedAtMs.set(0L)
    }

    fun currentToken(): String? = tokenRef.get()

    private fun recordCoreApiSuccess() {
        consecutiveFailures.set(0)
        lastSuccessAtMs.set(System.currentTimeMillis())
    }

    private fun recordCoreApiFailure() {
        val now = System.currentTimeMillis()
        val failures = consecutiveFailures.incrementAndGet()
        if (now - lastLoginConfirmedAtMs.get() < LOGIN_GRACE_MS) return
        if (now - lastSuccessAtMs.get() < RECENT_SUCCESS_SUPPRESS_MS) return
        if (failures < CONSECUTIVE_FAILURE_THRESHOLD) return

        val prev = lastUnavailableEmitMs.get()
        if (now - prev >= OFFLINE_DEBOUNCE_MS && lastUnavailableEmitMs.compareAndSet(prev, now)) {
            _serverUnavailableEvents.tryEmit(Unit)
        }
    }

    private fun emitReauthRequired() {
        val now = System.currentTimeMillis()
        val prev = lastReauthEmitMs.get()
        if (now - prev >= REAUTH_DEBOUNCE_MS && lastReauthEmitMs.compareAndSet(prev, now)) {
            _reauthRequiredEvents.tryEmit(Unit)
        }
    }

    private fun isAuthEndpointPath(path: String): Boolean {
        return path == "/api/app/login" ||
            path == "/login" ||
            path == "/register" ||
            path == "/forgot-password"
    }

    private fun isCoreApiPath(path: String): Boolean {
        if (!path.startsWith("/api/")) return false
        if (path.startsWith("/api/stream/") || path.startsWith("/api/poster/")) return false
        if (path.startsWith("/api/lyrics/") || path.startsWith("/api/loudness/")) return false
        if (path == "/api/music/status" ||
            path == "/api/music/analyze" ||
            path == "/api/stats" ||
            path == "/api/dashboard/resume" ||
            path == "/api/app/me"
        ) {
            return false
        }
        return true
    }

    private fun isCanceledIo(chain: Interceptor.Chain, e: IOException): Boolean {
        if (chain.call().isCanceled()) return true
        val msg = e.message.orEmpty()
        return msg.contains("Canceled", ignoreCase = true) ||
            msg.contains("Socket closed", ignoreCase = true)
    }

    private val controlledCookieJar = object : CookieJar {
        override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
            if (cookieSessionActive.get() &&
                url.isHttps &&
                url.host.equals(PiFlixConfig.BASE_HOST, ignoreCase = true)
            ) {
                val now = System.currentTimeMillis()
                cookies.forEach { c ->
                    val key = "${c.domain}|${c.path}|${c.name}"
                    if (c.expiresAt < now || c.value.isBlank()) {
                        sessionCookies.remove(key)
                    } else {
                        sessionCookies[key] = c
                        if (c.name.lowercase() in CSRF_COOKIE_NAMES) {
                            decodeCookieToken(c.value)?.let { csrfTokenRef.set(it) }
                        }
                    }
                }
            }
        }

        override fun loadForRequest(url: HttpUrl): List<Cookie> {
            val path = url.encodedPath
            if (!cookieSessionActive.get() ||
                !url.isHttps ||
                isAuthEndpointPath(path) ||
                !url.host.equals(PiFlixConfig.BASE_HOST, ignoreCase = true)
            ) {
                return emptyList()
            }
            val now = System.currentTimeMillis()
            return sessionCookies.values.filter { it.expiresAt >= now && it.matches(url) }
        }
    }

    private val authInterceptor = Interceptor { chain ->
        val original = chain.request()
        val isProbeRequest = original.header(PROBE_HEADER) != null
        val isTargetHost = original.url.isHttps &&
            original.url.host.equals(PiFlixConfig.BASE_HOST, ignoreCase = true)
        val path = original.url.encodedPath
        val isAuthRequest = isTargetHost && isAuthEndpointPath(path)
        val isMediaAssetPath = path.startsWith("/api/stream/") || path.startsWith("/api/poster/")
        val trackForOutage = isTargetHost && !isAuthRequest && !isProbeRequest && isCoreApiPath(path)

        val requestBuilder = original.newBuilder().removeHeader(PROBE_HEADER)
        if (isAuthRequest) {
            requestBuilder.removeHeader("Authorization")
            requestBuilder.removeHeader("Cookie")
            if (path.startsWith("/api/")) {
                requestBuilder.header("Accept", "application/json")
            }
        } else if (isTargetHost) {
            val token = tokenRef.get()
            if (!token.isNullOrBlank()) {
                requestBuilder.header("Authorization", "Bearer $token")
            } else if (cookieSessionActive.get() && original.method in MUTATING_METHODS) {
                requestBuilder.header("Origin", PiFlixConfig.BASE_URL)
                requestBuilder.header("Referer", PiFlixConfig.BASE_URL_SLASH)
                requestBuilder.header("X-Requested-With", "XMLHttpRequest")
                csrfTokenRef.get()?.let { csrf ->
                    requestBuilder.header("X-CSRF-Token", csrf)
                    requestBuilder.header("X-CSRFToken", csrf)
                }
            }
        }

        val response = try {
            chain.proceed(requestBuilder.build())
        } catch (e: IOException) {
            if (trackForOutage && !isCanceledIo(chain, e)) {
                recordCoreApiFailure()
            }
            throw e
        }

        if (isTargetHost && !isAuthRequest) {
            if (cookieSessionActive.get()) {
                extractCsrfFromHeaders(response)?.let { fresh ->
                    csrfTokenRef.set(fresh)
                }
            }
            if (response.code < 500) {
                recordCoreApiSuccess()
            }
            if (trackForOutage && response.code in GATEWAY_ERROR_CODES) {
                recordCoreApiFailure()
            } else if (
                !isProbeRequest &&
                response.code == 401 &&
                path.startsWith("/api/") &&
                path != "/api/app/me" &&
                !isMediaAssetPath
            ) {
                emitReauthRequired()
            }
        }
        return@Interceptor response
    }

    private val sharedDispatcher = Dispatcher().apply {
        maxRequests = if (capabilities.isLowSpec) 8 else 24
        maxRequestsPerHost = if (capabilities.isLowSpec) 3 else 6
    }

    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .cookieJar(controlledCookieJar)
        .addInterceptor(authInterceptor)
        .dispatcher(sharedDispatcher)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val baseAuthlessClient: OkHttpClient = OkHttpClient.Builder()
        .connectionPool(okHttpClient.connectionPool)
        .dispatcher(sharedDispatcher)
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val probeClient: OkHttpClient = okHttpClient.newBuilder()
        .connectTimeout(PROBE_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        .readTimeout(PROBE_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        .callTimeout(PROBE_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        .followRedirects(false)
        .build()

    suspend fun isServerReachable(): Boolean = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url("${PiFlixConfig.BASE_URL}/api/app/me")
            .header("Accept", "application/json")
            .header("Cache-Control", "no-cache")
            .header(PROBE_HEADER, "1")
            .get()
            .build()
        val reachable = runCatching {
            probeClient.newCall(req).execute().use { resp ->
                val code = resp.code
                val contentType = resp.header("Content-Type").orEmpty().lowercase()
                val isJson = contentType.contains("json") ||
                    (contentType.isNotBlank() && !contentType.contains("html"))
                val location = resp.header("Location").orEmpty()
                val isSameHostRedirect = code in 301..308 && (
                    location.startsWith("/") ||
                        location.contains(PiFlixConfig.BASE_HOST, ignoreCase = true)
                    )
                when {
                    isSameHostRedirect -> true
                    code == 401 || code == 403 -> true
                    code == 200 || code == 404 -> isJson
                    else -> false
                }
            }
        }.getOrDefault(false)
        if (reachable) {
            recordCoreApiSuccess()
        }
        reachable
    }

    private fun newTempCookieClient(): Pair<OkHttpClient, ConcurrentHashMap<String, Cookie>> {
        val jarCookies = ConcurrentHashMap<String, Cookie>()
        val tempJar = object : CookieJar {
            override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
                if (!url.isHttps || !url.host.equals(PiFlixConfig.BASE_HOST, ignoreCase = true)) return
                val now = System.currentTimeMillis()
                cookies.forEach { c ->
                    val key = "${c.domain}|${c.path}|${c.name}"
                    if (c.expiresAt < now || c.value.isBlank()) {
                        jarCookies.remove(key)
                    } else {
                        jarCookies[key] = c
                    }
                }
            }

            override fun loadForRequest(url: HttpUrl): List<Cookie> {
                if (!url.isHttps || !url.host.equals(PiFlixConfig.BASE_HOST, ignoreCase = true)) return emptyList()
                val now = System.currentTimeMillis()
                return jarCookies.values.filter { it.expiresAt >= now && it.matches(url) }
            }
        }
        val sameHostInterceptor = Interceptor { chain ->
            val req = chain.request()
            if (!req.url.isHttps || !req.url.host.equals(PiFlixConfig.BASE_HOST, ignoreCase = true)) {
                throw IOException("Blocked unexpected host redirect")
            }
            chain.proceed(req)
        }
        val client = baseAuthlessClient.newBuilder()
            .cookieJar(tempJar)
            .addNetworkInterceptor(sameHostInterceptor)
            .build()
        return client to jarCookies
    }

    private fun fetchCsrfPage(
        client: OkHttpClient,
        jarCookies: ConcurrentHashMap<String, Cookie>,
        url: String
    ): Pair<String?, String> {
        val req = Request.Builder()
            .url(url)
            .header("Accept", HTML_ACCEPT)
            .header("Cache-Control", "no-cache")
            .get()
            .build()
        return client.newCall(req).execute().use { resp ->
            val html = resp.body?.string().orEmpty()
            val token = extractCsrfToken(html)
                ?: extractCsrfFromHeaders(resp)
                ?: extractCsrfFromCookies(jarCookies.values)
            token to html
        }
    }

    private fun Request.Builder.withCsrfHeaders(csrfToken: String?, referer: String, origin: String): Request.Builder {
        header("Referer", referer)
        header("Origin", origin)
        if (!csrfToken.isNullOrBlank()) {
            header("X-CSRF-Token", csrfToken)
            header("X-CSRFToken", csrfToken)
        }
        return this
    }

    /**
     * Handles deployments where /api/app/login requires CSRF validation or only web form /login is enabled:
     * 1) Fetches /login (then / if needed) with an isolated cookie jar to grab CSRF token from HTML, headers, or cookies.
     * 2) Posts JSON to /api/app/login with X-CSRF-Token, X-CSRFToken, and csrf_token body field.
     * 3) Accepts either Bearer token or cookie-session success responses.
     * 4) Falls back to fresh GET /login -> POST /login (retrying once on CSRF rejection) and verifies /api/app/me.
     */
    fun loginWithCsrfAndFormFallback(
        username: String,
        password: String,
        baseUrl: String = PiFlixConfig.BASE_URL
    ): CsrfLoginOutcome {
        val cleanBase = PiFlixConfig.BASE_URL.takeIf {
            baseUrl.trimEnd('/').equals(PiFlixConfig.BASE_URL, ignoreCase = true)
        } ?: PiFlixConfig.BASE_URL
        val (csrfClient, jarCookies) = newTempCookieClient()

        return try {
            var csrfPageUrl = "$cleanBase/login"
            var csrfToken = runCatching { fetchCsrfPage(csrfClient, jarCookies, csrfPageUrl).first }.getOrNull()
            if (csrfToken.isNullOrBlank()) {
                csrfPageUrl = "$cleanBase/"
                csrfToken = runCatching { fetchCsrfPage(csrfClient, jarCookies, csrfPageUrl).first }.getOrNull()
            }

            fun executeApiLogin(token: String?, referer: String): Triple<Int, String, String?> {
                val payload = JSONObject().apply {
                    put("username", username)
                    put("password", password)
                    if (!token.isNullOrBlank()) {
                        put("csrf_token", token)
                    }
                }.toString()

                val apiReq = Request.Builder()
                    .url("$cleanBase/api/app/login")
                    .header("Accept", "application/json")
                    .header("X-Requested-With", "XMLHttpRequest")
                    .withCsrfHeaders(token, referer = referer, origin = cleanBase)
                    .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                    .build()

                return csrfClient.newCall(apiReq).execute().use { resp ->
                    val code = resp.code
                    val raw = resp.body?.string().orEmpty()
                    val headerToken = extractCsrfFromHeaders(resp) ?: extractCsrfFromCookies(jarCookies.values)
                    Triple(code, raw, headerToken)
                }
            }

            var (apiCode, apiRaw, headerToken) = executeApiLogin(csrfToken, referer = csrfPageUrl)
            if (!headerToken.isNullOrBlank()) csrfToken = headerToken

            // If API rejected specifically for CSRF, refresh token from /login and retry once
            var apiMentionsCsrf = apiRaw.contains("csrf", ignoreCase = true) || apiRaw.contains("xsrf", ignoreCase = true)
            if (apiCode in setOf(400, 403) && apiMentionsCsrf) {
                val refreshed = runCatching { fetchCsrfPage(csrfClient, jarCookies, "$cleanBase/login").first }.getOrNull()
                if (!refreshed.isNullOrBlank()) {
                    csrfToken = refreshed
                    val retry = executeApiLogin(csrfToken, referer = "$cleanBase/login")
                    apiCode = retry.first
                    apiRaw = retry.second
                    retry.third?.let { csrfToken = it }
                    apiMentionsCsrf = apiRaw.contains("csrf", ignoreCase = true) || apiRaw.contains("xsrf", ignoreCase = true)
                }
            }

            val parsedApi = runCatching { moshi.adapter(LoginResponse::class.java).fromJson(apiRaw) }.getOrNull()
            if (apiCode in 200..299 && parsedApi?.success == true) {
                if (!parsedApi.token.isNullOrBlank()) {
                    return CsrfLoginOutcome.BearerToken(
                        token = parsedApi.token.trim(),
                        username = parsedApi.username,
                        role = parsedApi.role
                    )
                }
                if (jarCookies.isNotEmpty()) {
                    val refreshedCsrf = runCatching { fetchCsrfPage(csrfClient, jarCookies, "$cleanBase/").first }.getOrNull()
                        ?: csrfToken
                    return CsrfLoginOutcome.CookieSession(
                        cookies = jarCookies.values.toList(),
                        csrfToken = refreshedCsrf,
                        username = parsedApi.username,
                        role = parsedApi.role
                    )
                }
            }

            val isNonCsrfAuthError = !apiMentionsCsrf && (
                apiCode == 429 ||
                    (apiCode in setOf(401, 403) && !parsedApi?.error.isNullOrBlank())
                )
            if (isNonCsrfAuthError) {
                return CsrfLoginOutcome.Failure(apiCode, parsedApi?.error)
            }

            // Fall back to standard web form /login + /api/app/me verification
            if (apiCode in setOf(400, 401, 403, 404, 405)) {
                var flashedErr: String? = null
                var formRejectedCsrf = false

                for (attempt in 0..1) {
                    val freshToken = runCatching { fetchCsrfPage(csrfClient, jarCookies, "$cleanBase/login").first }.getOrNull()
                        ?: csrfToken
                    if (!freshToken.isNullOrBlank()) {
                        csrfToken = freshToken
                    }

                    val formBodyBuilder = okhttp3.FormBody.Builder()
                        .add("username", username)
                        .add("password", password)
                        .add("remember", "on")
                    if (!csrfToken.isNullOrBlank()) {
                        formBodyBuilder.add("csrf_token", csrfToken)
                    }

                    val formReq = Request.Builder()
                        .url("$cleanBase/login")
                        .header("Accept", HTML_ACCEPT)
                        .withCsrfHeaders(csrfToken, referer = "$cleanBase/login", origin = cleanBase)
                        .post(formBodyBuilder.build())
                        .build()

                    var formCode = 0
                    val loginHtml = csrfClient.newCall(formReq).execute().use { resp ->
                        formCode = resp.code
                        extractCsrfFromHeaders(resp)?.let { csrfToken = it }
                        resp.body?.string().orEmpty()
                    }

                    formRejectedCsrf = formCode in setOf(400, 403) &&
                        (loginHtml.contains("csrf", ignoreCase = true) || loginHtml.contains("xsrf", ignoreCase = true))
                    if (formRejectedCsrf && attempt == 0) {
                        continue
                    }

                    flashedErr = extractFlashAlert(loginHtml)

                    val meReq = Request.Builder()
                        .url("$cleanBase/api/app/me")
                        .header("Accept", "application/json")
                        .header("X-Requested-With", "XMLHttpRequest")
                        .withCsrfHeaders(csrfToken, referer = "$cleanBase/", origin = cleanBase)
                        .get()
                        .build()
                    var meCode = 0
                    var meRaw = ""
                    csrfClient.newCall(meReq).execute().use { resp ->
                        meCode = resp.code
                        extractCsrfFromHeaders(resp)?.let { csrfToken = it }
                        meRaw = resp.body?.string().orEmpty()
                    }
                    val meParsed = runCatching { moshi.adapter(MeResponse::class.java).fromJson(meRaw) }.getOrNull()
                    if (meCode in 200..299 && meParsed?.success == true) {
                        csrfToken = runCatching { fetchCsrfPage(csrfClient, jarCookies, "$cleanBase/").first }.getOrNull()
                            ?: extractCsrfFromCookies(jarCookies.values)
                            ?: csrfToken
                        return CsrfLoginOutcome.CookieSession(
                            cookies = jarCookies.values.toList(),
                            csrfToken = csrfToken,
                            username = meParsed.username,
                            role = meParsed.role
                        )
                    }
                    break
                }

                if (!flashedErr.isNullOrBlank()) {
                    return CsrfLoginOutcome.Failure(401, flashedErr)
                }
                if (formRejectedCsrf) {
                    return CsrfLoginOutcome.Failure(403, "Security token rejected by server. Please try again.")
                }
            }

            CsrfLoginOutcome.Failure(
                apiCode,
                parsedApi?.error?.takeIf { it.isNotBlank() }
                    ?: if (apiMentionsCsrf) "Security token rejected by server. Please try again." else null
            )
        } catch (e: IOException) {
            CsrfLoginOutcome.Failure(0, "Unable to reach server. Check your connection and try again.")
        }
    }

    fun registerUser(username: String, password: String, baseUrl: String = PiFlixConfig.BASE_URL): Pair<Boolean, String?> {
        val cleanBase = PiFlixConfig.BASE_URL.takeIf {
            baseUrl.trimEnd('/').equals(PiFlixConfig.BASE_URL, ignoreCase = true)
        } ?: PiFlixConfig.BASE_URL
        val (client, jarCookies) = newTempCookieClient()

        return try {
            val csrfToken = runCatching { fetchCsrfPage(client, jarCookies, "$cleanBase/register").first }.getOrNull()
                ?: runCatching { fetchCsrfPage(client, jarCookies, "$cleanBase/").first }.getOrNull()

            val formBuilder = okhttp3.FormBody.Builder()
                .add("username", username)
                .add("password", password)
            if (!csrfToken.isNullOrBlank()) {
                formBuilder.add("csrf_token", csrfToken)
            }
            val req = Request.Builder()
                .url("$cleanBase/register")
                .header("Accept", HTML_ACCEPT)
                .withCsrfHeaders(csrfToken, referer = "$cleanBase/register", origin = cleanBase)
                .post(formBuilder.build())
                .build()

            client.newCall(req).execute().use { resp ->
                val code = resp.code
                val body = resp.body?.string().orEmpty()
                val flash = extractFlashAlert(body)
                val looksLikeError = body.contains("csrf", ignoreCase = true) ||
                    flash?.let {
                        it.contains("taken", true) ||
                            it.contains("invalid", true) ||
                            it.contains("error", true) ||
                            it.contains("fail", true) ||
                            it.contains("exists", true) ||
                            it.contains("csrf", true)
                    } == true

                if (code in 200..399 && !looksLikeError) {
                    return true to null
                }
                val err = flash ?: when {
                    body.contains("csrf", ignoreCase = true) -> "Security token rejected by server. Please try again."
                    body.contains("taken", true) -> "That username is already taken."
                    else -> "Registration failed ($code)."
                }
                false to err
            }
        } catch (e: IOException) {
            false to "Unable to reach server. Check your connection and try again."
        }
    }

    fun requestPasswordReset(username: String, baseUrl: String = PiFlixConfig.BASE_URL): Pair<Boolean, String?> {
        val cleanBase = PiFlixConfig.BASE_URL.takeIf {
            baseUrl.trimEnd('/').equals(PiFlixConfig.BASE_URL, ignoreCase = true)
        } ?: PiFlixConfig.BASE_URL
        val (client, jarCookies) = newTempCookieClient()

        return try {
            val csrfToken = runCatching { fetchCsrfPage(client, jarCookies, "$cleanBase/forgot-password").first }.getOrNull()
                ?: runCatching { fetchCsrfPage(client, jarCookies, "$cleanBase/").first }.getOrNull()

            val formBuilder = okhttp3.FormBody.Builder()
                .add("username", username)
            if (!csrfToken.isNullOrBlank()) {
                formBuilder.add("csrf_token", csrfToken)
            }
            val req = Request.Builder()
                .url("$cleanBase/forgot-password")
                .header("Accept", HTML_ACCEPT)
                .withCsrfHeaders(csrfToken, referer = "$cleanBase/forgot-password", origin = cleanBase)
                .post(formBuilder.build())
                .build()

            client.newCall(req).execute().use { resp ->
                val code = resp.code
                val body = resp.body?.string().orEmpty()
                val flash = extractFlashAlert(body)
                val looksLikeCsrfError = body.contains("csrf", ignoreCase = true)
                if (code in 200..399 && !looksLikeCsrfError) {
                    return true to null
                }
                val err = flash ?: if (looksLikeCsrfError) {
                    "Security token rejected by server. Please try again."
                } else {
                    "Password reset request failed ($code)."
                }
                false to err
            }
        } catch (e: IOException) {
            false to "Unable to reach server. Check your connection and try again."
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
        .allowHardware(true)
        .respectCacheHeaders(false)
        .memoryCache {
            MemoryCache.Builder(context)
                .maxSizePercent(if (capabilities.isLowSpec) 0.16 else 0.24)
                .build()
        }
        .diskCache {
            DiskCache.Builder()
                .directory(context.cacheDir.resolve("poster_cache"))
                .maxSizeBytes(if (capabilities.isLowSpec) 48L * 1024 * 1024 else 96L * 1024 * 1024)
                .build()
        }
        .crossfade(false)
        .build()

    companion object {
        private const val PROBE_TIMEOUT_MS = 7000L
        private const val PROBE_HEADER = "X-PiFlix-Probe"
        private const val OFFLINE_DEBOUNCE_MS = 8000L
        private const val LOGIN_GRACE_MS = 15000L
        private const val RECENT_SUCCESS_SUPPRESS_MS = 5000L
        private const val CONSECUTIVE_FAILURE_THRESHOLD = 2
        private const val REAUTH_DEBOUNCE_MS = 6000L
        private val GATEWAY_ERROR_CODES = setOf(502, 503, 504, 520, 521, 522, 523, 524)
        private val MUTATING_METHODS = setOf("POST", "PUT", "PATCH", "DELETE")
        private const val HTML_ACCEPT = "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8"
        private val CSRF_HEADER_NAMES = listOf("X-CSRF-Token", "X-CSRFToken", "X-XSRF-Token", "CSRF-Token")
        private val CSRF_COOKIE_NAMES = setOf("csrf_token", "csrftoken", "xsrf-token", "_csrf")

        private val CSRF_META_NAME_FIRST: Pattern = Pattern.compile(
            """<meta[^>]+name=["'](?:csrf-token|csrf_token|xsrf-token)["'][^>]+content=["']([^"']+)["']""",
            Pattern.CASE_INSENSITIVE
        )
        private val CSRF_META_CONTENT_FIRST: Pattern = Pattern.compile(
            """<meta[^>]+content=["']([^"']+)["'][^>]+name=["'](?:csrf-token|csrf_token|xsrf-token)["']""",
            Pattern.CASE_INSENSITIVE
        )
        private val CSRF_INPUT_NAME_FIRST: Pattern = Pattern.compile(
            """<input[^>]+name=["'](?:csrf_token|csrf-token|csrfmiddlewaretoken|_csrf|xsrf_token)["'][^>]+value=["']([^"']+)["']""",
            Pattern.CASE_INSENSITIVE
        )
        private val CSRF_INPUT_VALUE_FIRST: Pattern = Pattern.compile(
            """<input[^>]+value=["']([^"']+)["'][^>]+name=["'](?:csrf_token|csrf-token|csrfmiddlewaretoken|_csrf|xsrf_token)["']""",
            Pattern.CASE_INSENSITIVE
        )
        private val CSRF_JS_VAR: Pattern = Pattern.compile(
            """(?:CSRF_TOKEN|csrfToken|csrf_token)["']?\s*[:=]\s*["']([^"']+)["']"""
        )
        private val FLASH_ALERT_PATTERN: Pattern = Pattern.compile(
            """<div[^>]+role=["']alert["'][^>]*>(.*?)</div>""",
            Pattern.CASE_INSENSITIVE or Pattern.DOTALL
        )
        private val FLASH_CLASS_PATTERN: Pattern = Pattern.compile(
            """<div[^>]+class=["'][^"']*(?:alert|flash|error-msg)[^"']*["'][^>]*>(.*?)</div>""",
            Pattern.CASE_INSENSITIVE or Pattern.DOTALL
        )
        private val HTML_TAG_PATTERN: Pattern = Pattern.compile("""<[^>]+>""")

        fun extractCsrfToken(html: String): String? {
            if (html.isBlank()) return null
            for (
                pattern in listOf(
                    CSRF_META_NAME_FIRST,
                    CSRF_META_CONTENT_FIRST,
                    CSRF_INPUT_NAME_FIRST,
                    CSRF_INPUT_VALUE_FIRST,
                    CSRF_JS_VAR
                )
            ) {
                val matcher = pattern.matcher(html)
                if (matcher.find()) {
                    val found = matcher.group(1)?.trim()
                    if (!found.isNullOrBlank()) return found
                }
            }
            return null
        }

        private fun extractCsrfFromHeaders(response: Response): String? {
            for (name in CSRF_HEADER_NAMES) {
                val value = response.header(name)?.trim()
                if (!value.isNullOrBlank()) return value
            }
            return null
        }

        private fun extractCsrfFromCookies(cookies: Collection<Cookie>): String? {
            val now = System.currentTimeMillis()
            return cookies
                .firstOrNull { it.expiresAt >= now && it.name.lowercase() in CSRF_COOKIE_NAMES && it.value.isNotBlank() }
                ?.let { decodeCookieToken(it.value) }
        }

        private fun decodeCookieToken(raw: String): String? {
            val decoded = runCatching { URLDecoder.decode(raw, "UTF-8") }.getOrDefault(raw)
            return decoded.trim().takeIf { it.isNotBlank() }
        }

        fun extractFlashAlert(html: String): String? {
            if (html.isBlank()) return null
            for (pattern in listOf(FLASH_ALERT_PATTERN, FLASH_CLASS_PATTERN)) {
                val matcher = pattern.matcher(html)
                if (matcher.find()) {
                    val stripped = HTML_TAG_PATTERN.matcher(matcher.group(1).orEmpty())
                        .replaceAll(" ")
                        .replace("&amp;", "&")
                        .replace("&lt;", "<")
                        .replace("&gt;", ">")
                        .replace("&quot;", "\"")
                        .replace("&#39;", "'")
                        .replace(Regex("""\s+"""), " ")
                        .trim()
                    if (stripped.isNotBlank() && stripped.length <= 240) return stripped
                }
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

        fun deserializeCookies(
            raw: String,
            defaultHost: String = PiFlixConfig.BASE_HOST
        ): List<Cookie> {
            if (raw.isBlank()) return emptyList()
            val now = System.currentTimeMillis()
            val expectedHost = defaultHost.lowercase()
            return runCatching {
                val items = cookieListAdapter.fromJson(raw).orEmpty()
                items.mapNotNull { item ->
                    if (item.expiresAt < now || item.name.isBlank() || item.value.isBlank()) {
                        return@mapNotNull null
                    }
                    val domain = item.domain.ifBlank { defaultHost }.lowercase()
                    val isAllowedDomain = domain == expectedHost || domain.endsWith(".$expectedHost")
                    if (!isAllowedDomain) return@mapNotNull null
                    runCatching {
                        val builder = Cookie.Builder()
                            .name(item.name)
                            .value(item.value)
                            .path(item.path.ifBlank { "/" })
                            .expiresAt(item.expiresAt)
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
