package com.example

import com.example.data.remote.CsrfLoginOutcome
import com.example.data.remote.LoginRequest
import com.example.data.remote.LoginResponse
import com.example.data.remote.NetworkModule
import com.example.data.remote.PiFlixApi
import com.example.data.remote.PiFlixConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.runBlocking
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.net.InetSocketAddress
import java.net.URLDecoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class PiFlixAuthNetworkTest {

    @Test
    fun `moshi serializes LoginRequest and deserializes LoginResponse cleanly`() {
        val moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
        val reqJson = moshi.adapter(LoginRequest::class.java).toJson(LoginRequest("alice", "p@ss"))
        assertEquals("""{"username":"alice","password":"p@ss"}""", reqJson)

        val resp = moshi.adapter(LoginResponse::class.java)
            .fromJson("""{"success":true,"token":"tok123","username":"alice","role":"admin"}""")
        assertNotNull(resp)
        assertTrue(resp!!.success)
        assertEquals("tok123", resp.token)
    }

    @Test
    fun `csrf token extractor supports meta attribute orders, hidden inputs, and JS globals`() {
        assertEquals(
            "tok_meta_1",
            NetworkModule.extractCsrfToken("""<meta name="csrf-token" content="tok_meta_1">""")
        )
        assertEquals(
            "tok_meta_2",
            NetworkModule.extractCsrfToken("""<meta content="tok_meta_2" name="csrf-token">""")
        )
        assertEquals(
            "tok_input_3",
            NetworkModule.extractCsrfToken("""<input type="hidden" name="csrf_token" value="tok_input_3">""")
        )
        assertEquals(
            "tok_js_4",
            NetworkModule.extractCsrfToken("""<script>window.CSRF_TOKEN = "tok_js_4";</script>""")
        )
        assertEquals(
            "Invalid username or password.",
            NetworkModule.extractFlashAlert("""<div role="alert" class="err">Invalid username or password.</div>""")
        )
    }

    @Test
    fun `retrofit login sends clean JSON without cookies or auth header`() = runBlocking {
        var capturedAuth: String? = "UNSET"
        var capturedCookie: String? = "UNSET"
        var capturedContentType: String? = null
        var capturedBody = ""

        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/api/app/login") { exchange ->
            capturedAuth = exchange.requestHeaders.getFirst("Authorization")
            capturedCookie = exchange.requestHeaders.getFirst("Cookie")
            capturedContentType = exchange.requestHeaders.getFirst("Content-Type")
            capturedBody = exchange.requestBody.readBytes().toString(Charsets.UTF_8)
            val resp = """{"success":true,"token":"abc.def","username":"alice","role":"member"}""".toByteArray()
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(200, resp.size.toLong())
            exchange.responseBody.use { it.write(resp) }
        }
        server.start()
        try {
            val baseUrl = "http://127.0.0.1:${server.address.port}/"
            val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
            val client = OkHttpClient.Builder()
                .cookieJar(CookieJar.NO_COOKIES)
                .addInterceptor(Interceptor { chain ->
                    val req = chain.request().newBuilder()
                        .removeHeader("Authorization")
                        .removeHeader("Cookie")
                        .header("Accept", "application/json")
                        .build()
                    chain.proceed(req)
                })
                .build()
            val api = Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(PiFlixApi::class.java)

            val resp = api.login(LoginRequest("alice", "secret"))
            assertTrue(resp.isSuccessful)
            assertEquals("abc.def", resp.body()?.token)
            assertEquals(null, capturedAuth)
            assertEquals(null, capturedCookie)
            assertTrue(capturedContentType?.contains("application/json") == true)
            assertEquals("""{"username":"alice","password":"secret"}""", capturedBody)
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun `csrf fallback extracts token, preserves session cookie, and recovers via web form login`() {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val expectedCsrf = "csrf-xyz-789"
        server.createContext("/") { exchange ->
            val cookie = exchange.requestHeaders.getFirst("Cookie").orEmpty()
            val nextCsrf = if (cookie.contains("session=authed")) "csrf-authed-999" else expectedCsrf
            if (!cookie.contains("session=authed")) {
                exchange.responseHeaders.add("Set-Cookie", "session=anon; Path=/; HttpOnly")
            }
            val html = """<html><head><meta content="$nextCsrf" name="csrf-token"></head><body></body></html>""".toByteArray()
            exchange.responseHeaders.add("Content-Type", "text/html")
            exchange.sendResponseHeaders(200, html.size.toLong())
            exchange.responseBody.use { it.write(html) }
        }
        server.createContext("/api/app/login") { exchange ->
            val resp = """{"success":false,"error":"Security check failed"}""".toByteArray()
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(400, resp.size.toLong())
            exchange.responseBody.use { it.write(resp) }
        }
        server.createContext("/login") { exchange ->
            val cookie = exchange.requestHeaders.getFirst("Cookie").orEmpty()
            val headerCsrf = exchange.requestHeaders.getFirst("X-CSRF-Token")
            val bodyStr = exchange.requestBody.readBytes().toString(Charsets.UTF_8)
            val params = bodyStr.split("&").associate {
                val idx = it.indexOf('=')
                if (idx > 0) URLDecoder.decode(it.substring(0, idx), "UTF-8") to URLDecoder.decode(it.substring(idx + 1), "UTF-8")
                else it to ""
            }
            if (cookie.contains("session=anon") && headerCsrf == expectedCsrf && params["csrf_token"] == expectedCsrf && params["username"] == "alice") {
                exchange.responseHeaders.add("Set-Cookie", "session=authed; Path=/; HttpOnly")
                exchange.responseHeaders.add("Location", "/")
                exchange.sendResponseHeaders(302, -1)
            } else {
                val fail = """<div role="alert">CSRF mismatch</div>""".toByteArray()
                exchange.sendResponseHeaders(400, fail.size.toLong())
                exchange.responseBody.use { it.write(fail) }
            }
        }
        server.createContext("/api/app/me") { exchange ->
            val cookie = exchange.requestHeaders.getFirst("Cookie").orEmpty()
            if (cookie.contains("session=authed")) {
                val ok = """{"success":true,"username":"alice","role":"member","app":"piflix"}""".toByteArray()
                exchange.responseHeaders.add("Content-Type", "application/json")
                exchange.sendResponseHeaders(200, ok.size.toLong())
                exchange.responseBody.use { it.write(ok) }
            } else {
                val no = """{"success":false}""".toByteArray()
                exchange.sendResponseHeaders(401, no.size.toLong())
                exchange.responseBody.use { it.write(no) }
            }
        }
        server.start()
        try {
            val baseUrl = "http://127.0.0.1:${server.address.port}"
            val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
            val jarCookies = ConcurrentHashMap<String, Cookie>()
            val tempJar = object : CookieJar {
                override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
                    cookies.forEach { c -> jarCookies["${c.domain}|${c.path}|${c.name}"] = c }
                }
                override fun loadForRequest(url: HttpUrl): List<Cookie> =
                    jarCookies.values.filter { it.matches(url) }
            }
            val client = OkHttpClient.Builder().cookieJar(tempJar).build()
            val homeHtml = client.newCall(Request.Builder().url("$baseUrl/").get().build()).execute().use {
                it.body?.string().orEmpty()
            }
            val csrf = NetworkModule.extractCsrfToken(homeHtml)
            assertEquals(expectedCsrf, csrf)

            val formBody = okhttp3.FormBody.Builder()
                .add("username", "alice")
                .add("password", "secret")
                .add("remember", "on")
                .add("csrf_token", csrf!!)
                .build()
            client.newCall(
                Request.Builder().url("$baseUrl/login").header("X-CSRF-Token", csrf).post(formBody).build()
            ).execute().close()

            val meRaw = client.newCall(Request.Builder().url("$baseUrl/api/app/me").get().build()).execute().use {
                assertEquals(200, it.code)
                it.body?.string().orEmpty()
            }
            val me = moshi.adapter(com.example.data.remote.MeResponse::class.java).fromJson(meRaw)
            assertTrue(me?.success == true)
            assertEquals("alice", me?.username)
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun `live server api app login rejects probe cleanly with JSON 401 and no CSRF error`() {
        val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
        val client = OkHttpClient.Builder()
            .cookieJar(CookieJar.NO_COOKIES)
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
        val body = moshi.adapter(LoginRequest::class.java).toJson(LoginRequest("__diag__", "__diag__"))
        val req = Request.Builder()
            .url("${PiFlixConfig.BASE_URL}/api/app/login")
            .header("Accept", "application/json")
            .post(body.toRequestBody("application/json; charset=UTF-8".toMediaType()))
            .build()
        client.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            assertEquals(401, resp.code)
            assertTrue(raw.contains("Invalid username or password"))
        }
    }

    @Test
    fun `cookie serialization round trip preserves session cookie attributes`() {
        val original = listOf(
            Cookie.Builder()
                .name("session")
                .value("signed-flask-cookie-val")
                .hostOnlyDomain("piflixofficial.dpdns.org")
                .path("/")
                .expiresAt(1_900_000_000_000L)
                .secure()
                .httpOnly()
                .build(),
            Cookie.Builder()
                .name("remember_token")
                .value("rem-abc")
                .domain("piflixofficial.dpdns.org")
                .path("/api")
                .expiresAt(1_950_000_000_000L)
                .build()
        )
        val json = NetworkModule.serializeCookies(original)
        val restored = NetworkModule.deserializeCookies(json)
        assertEquals(2, restored.size)

        assertEquals("session", restored[0].name)
        assertEquals("signed-flask-cookie-val", restored[0].value)
        assertEquals("piflixofficial.dpdns.org", restored[0].domain)
        assertEquals("/", restored[0].path)
        assertEquals(1_900_000_000_000L, restored[0].expiresAt)
        assertTrue(restored[0].secure)
        assertTrue(restored[0].httpOnly)
        assertTrue(restored[0].hostOnly)

        assertEquals("remember_token", restored[1].name)
        assertEquals("rem-abc", restored[1].value)
        assertEquals("/api", restored[1].path)
        assertEquals(1_950_000_000_000L, restored[1].expiresAt)
        assertTrue(!restored[1].hostOnly)
    }
}
