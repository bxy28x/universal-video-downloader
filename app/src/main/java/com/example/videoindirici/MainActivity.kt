package com.example.videoindirici

import android.app.Activity
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.net.Uri
import android.webkit.CookieManager
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.view.Gravity
import android.view.View
import android.webkit.MimeTypeMap
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import java.io.File
import java.net.URLDecoder

class MainActivity : Activity() {
    private lateinit var input: EditText
    private lateinit var status: TextView
    private lateinit var bar: ProgressBar
    private lateinit var action: TextView
    private lateinit var chips: List<TextView>
    private val names = listOf("En iyi", "1080p", "720p", "480p", "MP3")
    private var q = 0
    private var busy = false
    private var cancelled = false
    private var procId = ""
    private var nextRef: String? = null
    private var nextUa: String? = null
    private var nextHdrs: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = BG
        window.navigationBarColor = BG

        fun label(t: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
            text = t; textSize = size; setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }
        fun lp(top: Int) = LinearLayout.LayoutParams(M, W).apply { topMargin = dp(top) }
        fun card(vararg v: View) = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = box(CARD, 20)
            setPadding(dp(16), dp(16), dp(16), dp(16))
            v.forEach { addView(it) }
        }
        fun outline(t: String, onClick: () -> Unit) = label(t, 14f, Color.WHITE).apply {
            gravity = Gravity.CENTER
            background = box(CARD, 14)
            setPadding(dp(8), dp(14), dp(8), dp(14))
            setOnClickListener { onClick() }
        }

        val head = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(ImageView(context).apply { setImageResource(R.drawable.ic_logo); background = grad(14) },
                LinearLayout.LayoutParams(dp(52), dp(52)))
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), 0, 0, 0)
                addView(label("Universal Video Downloader", 18f, Color.WHITE, true))
                addView(label("Link yapıştır, indir.", 13f, MUTED))
            })
        }

        input = EditText(this).apply {
            hint = "https://..."
            setHintTextColor(MUTED); setTextColor(Color.WHITE); textSize = 15f
            setSingleLine()
            background = box(FIELD, 14)
            setPadding(dp(14), dp(14), dp(14), dp(14))
        }
        val paste = label("Yapıştır", 14f, C2, true).apply {
            setOnClickListener {
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.let { input.setText(it) }
            }
        }
        val titleRow = LinearLayout(this).apply {
            addView(label("Video bağlantısı", 14f, MUTED), LinearLayout.LayoutParams(0, W, 1f))
            addView(paste)
        }
        val chipRow = LinearLayout(this)
        chips = names.mapIndexed { i, n ->
            label(n, 13f, MUTED, true).apply {
                gravity = Gravity.CENTER
                setOnClickListener { q = i; paintChips() }
            }
        }
        chips.forEach { chipRow.addView(it, LinearLayout.LayoutParams(0, dp(40), 1f).apply { setMargins(dp(3), 0, dp(3), 0) }) }
        paintChips()

        action = label("İndir", 17f, Color.WHITE, true).apply {
            gravity = Gravity.CENTER
            background = grad(16)
            setOnClickListener { if (busy) cancel() else begin() }
        }

        status = label("Hazır. Bir bağlantı yapıştır.", 14f, Color.WHITE)
        bar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100; visibility = View.GONE
            progressTintList = ColorStateList.valueOf(C2)
        }

        val tools = LinearLayout(this).apply {
            addView(outline("Tarayıcıyla bul") {
                startActivity(Intent(this@MainActivity, BrowserActivity::class.java)
                    .putExtra("url", findUrl(input.text.toString())))
            }, LinearLayout.LayoutParams(0, W, 1f).apply { rightMargin = dp(6) })
            addView(outline("Motoru güncelle") { updateEngine() }, LinearLayout.LayoutParams(0, W, 1f))
        }

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(28), dp(20), dp(20))
            addView(head)
            addView(card(titleRow, input.also { }, chipRow.also { }), lp(24))
            addView(action, LinearLayout.LayoutParams(M, dp(56)).apply { topMargin = dp(16) })
            addView(card(status, bar), lp(16))
            addView(tools, lp(16))
            addView(label("Yalnızca indirme hakkın olan içerikler için kullan.", 12f, MUTED).apply { gravity = Gravity.CENTER }, lp(24))
        }
        setContentView(ScrollView(this).apply { setBackgroundColor(BG); isFillViewport = true; addView(col) })

        handle(intent)
    }

    private fun paintChips() = chips.forEachIndexed { i, c ->
        c.background = if (i == q) grad(12) else box(FIELD, 12)
        c.setTextColor(if (i == q) Color.WHITE else MUTED)
    }

    private fun say(msg: String) = runOnUiThread { status.text = msg }

    private fun setBusy(b: Boolean) = runOnUiThread {
        busy = b
        action.text = if (b) "İptal" else "İndir"
        bar.visibility = if (b) View.VISIBLE else View.GONE
        bar.progress = 0
    }

    private fun cancel() {
        cancelled = true
        Thread { try { YoutubeDL.getInstance().destroyProcessById(procId) } catch (e: Exception) { } }.start()
    }

    private fun begin() {
        if (busy) { say("Başka bir indirme sürüyor."); return }
        val url = findUrl(input.text.toString())
        if (url == null) { say("Geçerli bir bağlantı yapıştır."); return }
        if (!App.finished) { say("Motor hazırlanıyor, birkaç saniye bekle..."); return }
        if (!App.ready) { say("Motor başlatılamadı: ${App.error}"); return }

        val id = "dl" + System.currentTimeMillis()
        val tmp = File(cacheDir, id).apply { mkdirs() }
        val req = YoutubeDLRequest(url)
        req.addOption("--no-playlist")
        req.addOption("--no-mtime")
        cookieFile(listOfNotNull(url, nextRef))?.let { req.addOption("--cookies", it.absolutePath) }
        nextUa?.let { req.addOption("--user-agent", it) }
        // Tarayıcının bu video isteğinde gönderdiği başlıkların aynısını yt-dlp'ye ver (403'ü önler)
        val hd = mutableMapOf<String, String>()
        nextHdrs?.lines()?.forEach { l ->
            if (l.contains(':')) hd[l.substringBefore(':').trim()] = l.substringAfter(':').trim()
        }
        val ref = nextRef
        if (ref != null && ref != url) {
            if (hd.keys.none { it.equals("referer", true) }) hd["Referer"] = ref
            val ru = Uri.parse(ref)
            if (hd.keys.none { it.equals("origin", true) } && ru.scheme != null && ru.host != null)
                hd["Origin"] = "${ru.scheme}://${ru.host}"
        }
        hd.forEach { (k, v) -> if (k.isNotEmpty()) req.addOption("--add-header", "$k:$v") }
        nextRef = null; nextUa = null; nextHdrs = null
        req.addOption("-o", tmp.absolutePath + "/%(title).80s.%(ext)s")
        val h = listOf(0, 1080, 720, 480)
        if (q == 4) {
            req.addOption("-x")
            req.addOption("--audio-format", "mp3")
            req.addOption("-f", "ba/b")
        } else {
            req.addOption("-f", if (q == 0) "bv*+ba/b" else "bv*[height<=${h[q]}]+ba/b[height<=${h[q]}]/b")
            req.addOption("-S", "vcodec:h264,res,acodec:aac")
            req.addOption("--merge-output-format", "mp4")
        }

        procId = id
        cancelled = false
        setBusy(true)
        say("Bağlanılıyor...")
        Thread {
            try {
                YoutubeDL.getInstance().execute(req, id) { p, eta, _ ->
                    runOnUiThread {
                        bar.progress = p.toInt().coerceIn(0, 100)
                        status.text = "İndiriliyor %${p.toInt()}  •  $eta sn kaldı"
                    }
                }
                val files = tmp.listFiles()?.filter { it.isFile && !it.name.endsWith(".part") && !it.name.endsWith(".ytdl") }
                    ?: emptyList()
                if (files.isEmpty()) throw Exception("Dosya oluşmadı")
                files.forEach { save(it) }
                say("✓ Kaydedildi: İndirilenler/UniversalVideoDownloader\n${files.first().name}")
            } catch (e: Exception) {
                val last = (e.message ?: "").lines().lastOrNull { it.isNotBlank() } ?: "bilinmeyen hata"
                say(if (cancelled) "İptal edildi." else "Hata: ${last.take(220)}\n\n" + (if (last.contains("403")) "403: Site isteği reddetti. Tarayıcı modunda videoyu yeniden oynatıp listeden hemen dokun; bağlantılar süreli olabilir." else "İpucu: Instagram/TikTok için önce \"Tarayıcıyla bul\" ile siteye giriş yap, sonra tekrar dene. Olmazsa \"Motoru güncelle\"ye dokun."))
            } finally {
                tmp.deleteRecursively()
                setBusy(false)
            }
        }.start()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handle(intent)
    }

    private fun handle(i: Intent?) {
        i?.getStringExtra(Intent.EXTRA_TEXT)?.let { input.setText(it) }
        i?.getStringExtra("media")?.let {
            input.setText(it)
            nextRef = i.getStringExtra("ref")
            nextUa = i.getStringExtra("ua")
            nextHdrs = i.getStringExtra("hdrs")
            i.removeExtra("media")
            begin()
        }
    }

    // Paylaşım metninden, TikTok'un snssdk1340:// bağlantısından veya düz metinden gerçek linki çıkar
    private fun findUrl(t: String): String? {
        var u = Regex("https?://\\S+").find(t)?.value
        if (u == null) {
            val d = try { URLDecoder.decode(t, "UTF-8") } catch (e: Exception) { t }
            u = Regex("https?://[^\\s&]+").find(d)?.value
        }
        if (u != null && u.contains("tiktok.com") && u.contains("/video/")) u = u.substringBefore('?')
        return u
    }

    // Tarayıcı oturumundaki çerezleri (video + sayfa adresi için) yt-dlp'ye ver
    private fun cookieFile(urls: List<String>): File? {
        return try {
            val exp = System.currentTimeMillis() / 1000 + 31536000
            val lines = mutableListOf<String>()
            for (u in urls.distinct()) {
                val ck = CookieManager.getInstance().getCookie(u) ?: continue
                val host = Uri.parse(u).host ?: continue
                val dom = "." + host.split('.').takeLast(2).joinToString(".")
                ck.split(";").map { it.trim() }.filter { it.contains('=') }.forEach {
                    lines += "$dom\tTRUE\t/\tTRUE\t$exp\t${it.substringBefore('=')}\t${it.substringAfter('=')}"
                }
            }
            if (lines.isEmpty()) null
            else File(cacheDir, "cookies.txt").also {
                it.writeText("# Netscape HTTP Cookie File\n" + lines.distinct().joinToString("\n") + "\n")
            }
        } catch (e: Exception) { null }
    }

    private fun save(f: File) {
        val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(f.extension.lowercase()) ?: "application/octet-stream"
        val v = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, f.name)
            put(MediaStore.Downloads.MIME_TYPE, mime)
            put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/UniversalVideoDownloader")
        }
        val uri = contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v) ?: throw Exception("Kaydedilemedi")
        contentResolver.openOutputStream(uri)!!.use { o -> f.inputStream().use { it.copyTo(o) } }
    }

    private fun updateEngine() {
        if (!App.ready) { say("Motor henüz hazır değil."); return }
        say("yt-dlp güncelleniyor...")
        Thread {
            try {
                YoutubeDL.getInstance().updateYoutubeDL(application, YoutubeDL.UpdateChannel.NIGHTLY)
                say("Motor güncellendi. Tekrar dene.")
            } catch (e: Exception) {
                say("Güncelleme hatası: ${e.message?.take(150)}")
            }
        }.start()
    }
}
