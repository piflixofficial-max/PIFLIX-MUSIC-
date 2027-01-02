package com.example.player

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.util.BitmapLoader
import androidx.media3.common.util.UnstableApi
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * Loads cookie-authenticated remote poster artwork via Pflix's [OkHttpClient]
 * and decodes local offline poster files safely downsampled for Android Auto IPC limits.
 */
@OptIn(UnstableApi::class)
class AuthenticatedBitmapLoader(
    private val context: Context,
    private val okHttpClient: OkHttpClient
) : BitmapLoader {

    private val executor: ExecutorService = Executors.newFixedThreadPool(2)

    override fun supportsMimeType(mimeType: String): Boolean {
        return mimeType.startsWith("image/")
    }

    override fun decodeBitmap(data: ByteArray): ListenableFuture<Bitmap> {
        val future = SettableFuture.create<Bitmap>()
        executor.execute {
            try {
                val bitmap = decodeDownsampled(data, MAX_ART_PX)
                if (bitmap != null) {
                    future.set(bitmap)
                } else {
                    future.setException(IllegalArgumentException("Could not decode artwork bytes"))
                }
            } catch (t: Throwable) {
                future.setException(t)
            }
        }
        return future
    }

    override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> {
        val future = SettableFuture.create<Bitmap>()
        executor.execute {
            try {
                val bitmap = when (uri.scheme?.lowercase()) {
                    "file" -> {
                        val path = uri.path ?: throw IllegalArgumentException("Empty file URI")
                        val file = File(path)
                        if (!file.exists()) throw IllegalStateException("Artwork file not found")
                        file.inputStream().use { stream ->
                            decodeDownsampled(readBytesCapped(stream, MAX_ART_BYTES), MAX_ART_PX)
                        }
                    }
                    "content" -> {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            decodeDownsampled(readBytesCapped(stream, MAX_ART_BYTES), MAX_ART_PX)
                        }
                    }
                    "android.resource" -> {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            decodeDownsampled(readBytesCapped(stream, MAX_ART_BYTES), MAX_ART_PX)
                        }
                    }
                    "http", "https" -> {
                        val req = Request.Builder().url(uri.toString()).get().build()
                        okHttpClient.newCall(req).execute().use { resp ->
                            if (!resp.isSuccessful) {
                                throw IllegalStateException("Artwork HTTP ${resp.code}")
                            }
                            val body = resp.body ?: throw IllegalStateException("Empty artwork response")
                            if (body.contentLength() > MAX_ART_BYTES) {
                                throw IllegalStateException("Artwork exceeds maximum size")
                            }
                            body.byteStream().use { stream ->
                                decodeDownsampled(readBytesCapped(stream, MAX_ART_BYTES), MAX_ART_PX)
                            }
                        }
                    }
                    else -> throw IllegalArgumentException("Unsupported artwork URI scheme: ${uri.scheme}")
                }
                if (bitmap != null) {
                    future.set(bitmap)
                } else {
                    future.setException(IllegalStateException("Decoded bitmap was null"))
                }
            } catch (t: Throwable) {
                future.setException(t)
            }
        }
        return future
    }

    private fun decodeDownsampled(bytes: ByteArray, maxDim: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val srcW = bounds.outWidth
        val srcH = bounds.outHeight
        if (srcW <= 0 || srcH <= 0) return null

        var sample = 1
        while ((srcW / (sample * 2)) >= maxDim || (srcH / (sample * 2)) >= maxDim) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }

    private fun readBytesCapped(input: java.io.InputStream, maxBytes: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(16 * 1024)
        var total = 0
        while (true) {
            val read = input.read(buf)
            if (read <= 0) break
            total += read
            if (total > maxBytes) {
                throw IllegalStateException("Artwork exceeds maximum size")
            }
            out.write(buf, 0, read)
        }
        return out.toByteArray()
    }

    fun release() {
        executor.shutdown()
    }

    companion object {
        private const val MAX_ART_PX = 512
        private const val MAX_ART_BYTES = 8 * 1024 * 1024
    }
}
