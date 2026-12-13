package com.example.videoindirici

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.inputmethod.EditorInfo
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView

class BrowserActivity : Activity() {
    private lateinit var web: WebView
    private lateinit var input: EditText
    private lateinit var status: TextView
    private lateinit var adapter: ArrayAdapter<String>
    private val found = mutableListOf<String>()
    private val hdrs = java.util.concurrent.ConcurrentHashMap<String, String>()
    private var pageUrl = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = BG
        window.navigationBarColor = BG

        fun btn(t: String, filled: Boolean) = TextView(this).apply {
            text = t; textSize = 14f; gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = if (filled) grad(12) else box(CARD, 12)
            setPadding(dp(16), dp(12), dp(16), dp(12))
        }

        input = EditText(this).apply {
            hint = "Adres (instagram.com, tiktok.com...)"
            setHintTextColor(MUTED); setTextColor(Color.WHITE); textSize = 14f
            setSingleLine(); background = box(FIELD, 12)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            imeOptions = EditorInfo.IME_ACTION_GO
        }
        val go = btn("Git", true)

        web = WebView(this)
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.settings.mediaPlaybackRequiresUserGesture = false
        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true)

        // Chrome'daki Network sekmesinin karşılığı
        web.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                val u = request.url.toString()
                val p = request.url.path?.lowercase() ?: ""
                val media = u.contains(".m3u8") ||
                    listOf(".mp4", ".webm", ".mov", ".m4v", ".mpd").any { p.endsWith(it) }
                if (media) hdrs[u] = headerLine(request)
                if (media) runOnUiThread {
                    if (u !in found) {
                        found.add(u); adapter.notifyDataSetChanged()
                        status.text = "${found.size} video bulundu. İndirmek için listeden dokun."
                    }
                }
                return null
            }

            // snssdk1340:// gibi uygulama bağlantıları "ERR_UNKNOWN_URL_SCHEME" hatası veriyordu: engelle
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val u = request.url.toString()
                if (u.startsWith("http://") || u.startsWith("https://")) return false
                if (u.startsWith("intent:")) {
                    try {
                        Intent.parseUri(u, Intent.URI_INTENT_SCHEME)
                            .getStringExtra("browser_fallback_url")?.let { view.loadUrl(it) }
                    } catch (e: Exception) { }
                }
                return true
            }

            override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                pageUrl = url
                input.setText(url)
            }

            override fun onPageFinished(view: WebView, url: String) {
                CookieManager.getInstance().flush()
            }
        }

        status = TextView(this).apply {
            text = "Giriş gerekiyorsa burada giriş yap. Video oynayınca listelenir; olmazsa \"Bu sayfayı indir\"e dokun."
            setTextColor(MUTED); textSize = 13f
            setPadding(dp(12), dp(8), dp(12), dp(8))
        }
        adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, found)
        val list = ListView(this)
        list.adapter = adapter
        list.setOnItemClickListener { _, _, i, _ -> send(found[i]) }

        fun load() {
            var u = input.text.toString().trim()
            if (u.isEmpty()) return
            if (!u.startsWith("http")) u = "https://$u"
            found.clear(); adapter.notifyDataSetChanged()
            web.loadUrl(u)
        }
        go.setOnClickListener { load() }
        input.setOnEditorActionListener { _, _, _ -> load(); true }
        val page = btn("Bu sayfayı indir", false).apply { setOnClickListener { if (pageUrl.isNotEmpty()) send(pageUrl) } }

        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(BG)
            setPadding(dp(8), dp(8), dp(8), dp(8))
            addView(LinearLayout(context).apply {
                addView(input, LinearLayout.LayoutParams(0, W, 1f))
                addView(go, LinearLayout.LayoutParams(W, W).apply { leftMargin = dp(8) })
            })
            addView(web, LinearLayout.LayoutParams(M, 0, 1f).apply { topMargin = dp(8) })
            addView(page, LinearLayout.LayoutParams(M, W).apply { topMargin = dp(8) })
            addView(status)
            addView(list, LinearLayout.LayoutParams(M, dp(130)))
        })

        intent.getStringExtra("url")?.let { input.setText(it); load() }
    }

    // WebView'in bu istekte gönderdiği başlıklar (Referer, Origin, User-Agent...)
    private fun headerLine(r: WebResourceRequest): String {
        val skip = setOf("cookie", "range", "host", "accept-encoding", "connection", "content-length",
            "x-requested-with", "if-none-match", "if-modified-since", "cache-control", "pragma")
        return r.requestHeaders.filter { it.key.lowercase() !in skip }
            .entries.joinToString("\n") { "${it.key}:${it.value}" }
    }

    // İndirmeyi ana ekrandaki yt-dlp motoruna devret (HLS/şifreli akış, çerez, Referer dahil)
    private fun send(url: String) {
        startActivity(
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra("media", url)
                .putExtra("ref", pageUrl)
                .putExtra("ua", web.settings.userAgentString)
                .putExtra("hdrs", hdrs[url] ?: "")
        )
        finish()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (web.canGoBack()) web.goBack() else super.onBackPressed()
    }
}
