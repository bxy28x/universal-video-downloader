package com.example.videoindirici

import android.app.Activity
import android.app.DownloadManager
import android.content.ContentValues
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.text.InputType
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL

class BrowserActivity : Activity() {
    private lateinit var web: WebView
    private lateinit var status: TextView
    private lateinit var adapter: ArrayAdapter<String>
    private val found = mutableListOf<String>()
    private var pageUrl = ""
    private var ua = ""
    private val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
    private val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val input = EditText(this).apply {
            hint = "Sayfa bağlantısını yapıştır"
            setSingleLine()
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            imeOptions = EditorInfo.IME_ACTION_GO
        }
        val go = Button(this).apply { text = "Git" }

        web = WebView(this)
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.settings.mediaPlaybackRequiresUserGesture = false
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true)
        ua = web.settings.userAgentString

        // Chrome'daki Network sekmesinin karşılığı: sayfanın yaptığı her isteği burada görürüz.
        web.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(
                view: WebView,
                request: WebResourceRequest
            ): WebResourceResponse? {
                val u = request.url.toString()
                val p = request.url.path?.lowercase() ?: ""
                if (u.contains(".m3u8") || p.endsWith(".mp4") || p.endsWith(".webm")) {
                    runOnUiThread {
                        if (u !in found) {
                            found.add(u)
                            adapter.notifyDataSetChanged()
                            status.text = "${found.size} video bağlantısı bulundu. İndirmek için dokun."
                        }
                    }
                }
                return null
            }

            override fun onPageStarted(view: WebView, url: String, favicon: android.graphics.Bitmap?) {
                pageUrl = url
            }
        }

        status = TextView(this).apply {
            text = "Bağlantıyı gir, videoyu oynat; bulunanlar aşağıda listelenir."
            setPadding(16, 8, 16, 8)
        }
        adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, found)
        val list = ListView(this)
        list.adapter = adapter
        list.setOnItemClickListener { _, _, i, _ -> download(found[i]) }

        fun load() {
            var u = input.text.toString().trim()
            if (u.isEmpty()) return
            if (!u.startsWith("http")) u = "https://$u"
            found.clear()
            adapter.notifyDataSetChanged()
            web.loadUrl(u)
        }
        go.setOnClickListener { load() }
        input.setOnEditorActionListener { _, _, _ -> load(); true }

        val bar = LinearLayout(this).apply {
            addView(input, LinearLayout.LayoutParams(0, WRAP, 1f))
            addView(go)
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(bar)
            addView(web, LinearLayout.LayoutParams(MATCH, 0, 1f))
            addView(status)
            addView(list, LinearLayout.LayoutParams(MATCH, (160 * resources.displayMetrics.density).toInt()))
        }
        setContentView(root)
        intent.getStringExtra("url")?.let { input.setText(it); load() }
    }

    private fun say(msg: String) = runOnUiThread { status.text = msg }

    private fun download(url: String) {
        val ref = pageUrl
        val name = "video_" + System.currentTimeMillis()
        if (url.contains(".m3u8")) {
            say("HLS indirme başladı...")
            Thread {
                try { downloadHls(url, ref, name) } catch (e: Exception) { say("Hata: ${e.message}") }
            }.start()
        } else {
            val ext = if (url.substringBefore('?').endsWith(".webm")) "webm" else "mp4"
            val req = DownloadManager.Request(Uri.parse(url))
                .addRequestHeader("User-Agent", ua)
                .addRequestHeader("Referer", ref)
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "$name.$ext")
            CookieManager.getInstance().getCookie(url)?.let { req.addRequestHeader("Cookie", it) }
            (getSystemService(DOWNLOAD_SERVICE) as DownloadManager).enqueue(req)
            say("İndirme başladı: $name.$ext (İndirilenler klasörü)")
        }
    }

    private fun connect(url: String, ref: String): HttpURLConnection {
        val c = URL(url).openConnection() as HttpURLConnection
        c.setRequestProperty("User-Agent", ua)
        c.setRequestProperty("Referer", ref)
        CookieManager.getInstance().getCookie(url)?.let { c.setRequestProperty("Cookie", it) }
        c.connectTimeout = 15000
        c.readTimeout = 30000
        return c
    }

    private fun text(url: String, ref: String): String =
        connect(url, ref).inputStream.bufferedReader().use { it.readText() }

    private fun copy(url: String, ref: String, out: OutputStream) {
        connect(url, ref).inputStream.use { it.copyTo(out) }
    }

    private fun downloadHls(start: String, ref: String, name: String) {
        var base = start
        var lines = text(base, ref).lines().map { it.trim() }

        // Ana liste ise en yüksek kaliteli akışı seç
        if (lines.any { it.startsWith("#EXT-X-STREAM-INF") }) {
            var best = -1L
            var bestUrl = ""
            for (i in lines.indices) {
                if (!lines[i].startsWith("#EXT-X-STREAM-INF")) continue
                val bw = Regex("BANDWIDTH=(\\d+)").find(lines[i])?.groupValues?.get(1)?.toLong() ?: 0L
                val rel = lines.drop(i + 1).firstOrNull { it.isNotEmpty() && !it.startsWith("#") } ?: continue
                if (bw > best) { best = bw; bestUrl = URL(URL(base), rel).toString() }
            }
            base = bestUrl
            lines = text(base, ref).lines().map { it.trim() }
        }

        if (lines.any { it.startsWith("#EXT-X-KEY") && !it.contains("METHOD=NONE") }) {
            say("Şifreli (AES) HLS akışı desteklenmiyor.")
            return
        }
        val initUrl = lines.firstOrNull { it.startsWith("#EXT-X-MAP") }
            ?.let { Regex("URI=\"([^\"]+)\"").find(it)?.groupValues?.get(1) }
            ?.let { URL(URL(base), it).toString() }
        val segs = lines.filter { it.isNotEmpty() && !it.startsWith("#") }
            .map { URL(URL(base), it).toString() }
        if (segs.isEmpty()) { say("Video parçası bulunamadı."); return }

        val fmp4 = initUrl != null
        val fileName = name + if (fmp4) ".mp4" else ".ts"
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, fileName)
            put(MediaStore.Downloads.MIME_TYPE, if (fmp4) "video/mp4" else "video/mp2t")
            put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
        }
        val uri = contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: throw Exception("Dosya oluşturulamadı")
        contentResolver.openOutputStream(uri)!!.use { out ->
            initUrl?.let { copy(it, ref, out) }
            segs.forEachIndexed { i, s ->
                copy(s, ref, out)
                say("İndiriliyor ${i + 1}/${segs.size}")
            }
        }
        say("Bitti: İndirilenler/$fileName")
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (web.canGoBack()) web.goBack() else super.onBackPressed()
    }
}
