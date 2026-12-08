package com.example.browser

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.webkit.CookieManager
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import com.example.model.PrivacySecurityConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONTokener
import kotlin.coroutines.resume

class WebViewController {
    private var webViewRef: WebView? = null

    fun attach(webView: WebView) {
        webViewRef = webView
    }

    fun detach(webView: WebView) {
        if (webViewRef === webView) {
            webViewRef = null
        }
    }

    fun isAttached(): Boolean = webViewRef != null

    fun clearCacheAndReload() {
        webViewRef?.let { wv ->
            wv.clearCache(false)
            wv.reload()
        }
    }

    fun applySecurityAndPerformanceSettings(
        privacy: PrivacySecurityConfig,
        aggressiveOverdrive: Boolean
    ) {
        val wv = webViewRef ?: return
        wv.settings.apply {
            mixedContentMode = if (privacy.httpsOnlyUpgrade) {
                WebSettings.MIXED_CONTENT_NEVER_ALLOW
            } else {
                WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            }
            @Suppress("DEPRECATION")
            saveFormData = !privacy.zeroFootprintSandbox
            cacheMode = if (aggressiveOverdrive) {
                WebSettings.LOAD_DEFAULT
            } else {
                WebSettings.LOAD_DEFAULT
            }
        }
        runCatching {
            CookieManager.getInstance().setAcceptThirdPartyCookies(wv, !privacy.zeroFootprintSandbox)
        }
        wv.setLayerType(
            if (aggressiveOverdrive) View.LAYER_TYPE_HARDWARE else View.LAYER_TYPE_NONE,
            null
        )
    }

    fun wipeAllBrowserData() {
        runCatching {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
        }
        runCatching {
            WebStorage.getInstance().deleteAllData()
        }
        webViewRef?.let { wv ->
            wv.clearCache(true)
            wv.clearFormData()
            wv.clearHistory()
        }
    }

    fun loadUrl(url: String) {
        webViewRef?.loadUrl(url)
    }

    fun reload() {
        webViewRef?.reload()
    }

    fun goBack() {
        val wv = webViewRef ?: return
        if (wv.canGoBack()) wv.goBack()
    }

    fun goForward() {
        val wv = webViewRef ?: return
        if (wv.canGoForward()) wv.goForward()
    }

    suspend fun captureScaledBitmap(maxWidth: Int = 540): Bitmap? = withContext(Dispatchers.Main) {
        val wv = webViewRef ?: return@withContext null
        val width = wv.width
        val height = wv.height
        if (width <= 0 || height <= 0) return@withContext null

        val scale = if (width > maxWidth) maxWidth.toFloat() / width.toFloat() else 1f
        val targetW = (width * scale).toInt().coerceAtLeast(1)
        val targetH = (height * scale).toInt().coerceAtLeast(1)

        runCatching {
            val bitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.scale(scale, scale)
            wv.draw(canvas)
            bitmap
        }.getOrNull()
    }

    suspend fun evaluateJsonProbe(script: String): String = withContext(Dispatchers.Main) {
        val wv = webViewRef ?: return@withContext "{}"
        suspendCancellableCoroutine { cont ->
            wv.evaluateJavascript(script) { rawResult ->
                if (!cont.isActive) return@evaluateJavascript
                val decoded = decodeEvaluateJavascriptResult(rawResult)
                cont.resume(decoded)
            }
        }
    }

    suspend fun dispatchTap(
        normX: Float,
        normY: Float,
        aggressiveOverdrive: Boolean = false
    ) = withContext(Dispatchers.Main) {
        val wv = webViewRef ?: return@withContext
        if (wv.width <= 0 || wv.height <= 0) return@withContext
        val px = normX.coerceIn(0.02f, 0.98f) * wv.width
        val py = normY.coerceIn(0.02f, 0.98f) * wv.height
        val downTime = SystemClock.uptimeMillis()

        val downEvent = MotionEvent.obtain(downTime, downTime, MotionEvent.ACTION_DOWN, px, py, 0)
        wv.dispatchTouchEvent(downEvent)
        downEvent.recycle()

        delay(if (aggressiveOverdrive) 20L else 45L)

        val upTime = SystemClock.uptimeMillis()
        val upEvent = MotionEvent.obtain(downTime, upTime, MotionEvent.ACTION_UP, px, py, 0)
        wv.dispatchTouchEvent(upEvent)
        upEvent.recycle()
    }

    suspend fun dispatchSwipe(
        startNormX: Float,
        startNormY: Float,
        endNormX: Float,
        endNormY: Float,
        aggressiveOverdrive: Boolean = false
    ) = withContext(Dispatchers.Main) {
        val wv = webViewRef ?: return@withContext
        if (wv.width <= 0 || wv.height <= 0) return@withContext
        val sx = startNormX.coerceIn(0.05f, 0.95f) * wv.width
        val sy = startNormY.coerceIn(0.05f, 0.95f) * wv.height
        val ex = endNormX.coerceIn(0.05f, 0.95f) * wv.width
        val ey = endNormY.coerceIn(0.05f, 0.95f) * wv.height

        val downTime = SystemClock.uptimeMillis()
        val down = MotionEvent.obtain(downTime, downTime, MotionEvent.ACTION_DOWN, sx, sy, 0)
        wv.dispatchTouchEvent(down)
        down.recycle()

        val steps = if (aggressiveOverdrive) 4 else 6
        val stepDelay = if (aggressiveOverdrive) 8L else 18L
        for (i in 1..steps) {
            delay(stepDelay)
            val t = i.toFloat() / steps
            val mx = sx + (ex - sx) * t
            val my = sy + (ey - sy) * t
            val move = MotionEvent.obtain(downTime, SystemClock.uptimeMillis(), MotionEvent.ACTION_MOVE, mx, my, 0)
            wv.dispatchTouchEvent(move)
            move.recycle()
        }

        delay(stepDelay)
        val up = MotionEvent.obtain(downTime, SystemClock.uptimeMillis(), MotionEvent.ACTION_UP, ex, ey, 0)
        wv.dispatchTouchEvent(up)
        up.recycle()
    }

    suspend fun dispatchKeyPress(keyCode: String) = withContext(Dispatchers.Main) {
        val wv = webViewRef ?: return@withContext
        wv.evaluateJavascript(WebBrowserScripts.dispatchKeyEventJs(keyCode), null)
    }

    private fun decodeEvaluateJavascriptResult(raw: String?): String {
        if (raw.isNullOrBlank() || raw == "null") return "{}"
        return try {
            val parsed = JSONTokener(raw).nextValue()
            parsed?.toString() ?: "{}"
        } catch (_: Exception) {
            raw
        }
    }
}
