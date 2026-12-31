package com.alvin.terminal

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.widget.*
import java.io.*
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

class MainActivity : Activity() {
    private lateinit var output: TextView
    private lateinit var scroll: ScrollView
    private lateinit var input: EditText
    private var shellIn: BufferedWriter? = null
    private val riwayat = mutableListOf<String>()
    private var riwayatIdx = -1
    private lateinit var panelFile: LinearLayout
    private lateinit var editor: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.rgb(30,30,30)) }
        scroll = ScrollView(this)
        output = TextView(this).apply {
            setTextColor(Color.rgb(204,204,204)); typeface = Typeface.MONOSPACE
            textSize = 10f; setPadding(24,24,24,24)
        }
        scroll.addView(output)
        input = EditText(this).apply {
            hint = "ketik perintah, atau: ai <pertanyaan>"
            setHintTextColor(Color.GRAY); setTextColor(Color.WHITE)
            typeface = Typeface.MONOSPACE; imeOptions = EditorInfo.IME_ACTION_SEND
            setSingleLine(true)
        }
        val barisUtama = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val barAktivitas = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(51,51,51)); setPadding(6,12,6,12)
        }
        fun tombolSamping(ikon: String, aksi: () -> Unit) {
            val b = Button(this).apply {
                text = ikon; textSize = 15f
                setTextColor(Color.rgb(180,180,180)); setBackgroundColor(Color.TRANSPARENT)
                setPadding(0,10,0,10); minWidth = 0; minimumWidth = 0
                setOnClickListener { aksi() }
            }
            val lebar = (46 * resources.displayMetrics.density).toInt()
            barAktivitas.addView(b, LinearLayout.LayoutParams(lebar, -2))
        }
        fun jalanin(cmd: String) {
            print("$ " + cmd + "\n")
            thread { try { shellIn?.write(cmd + "\n"); shellIn?.flush() } catch (e: Exception) {} }
        }
        tombolSamping("\u2630") { output.text = "" }
        tombolSamping("\u25a4") {
            if (panelFile.visibility == android.view.View.VISIBLE) {
                panelFile.visibility = android.view.View.GONE
            } else {
                panelFile.visibility = android.view.View.VISIBLE
                panelFile.removeAllViews()
                panelFile.addView(TextView(this).apply {
                    text = "PENJELAJAH\n/root"; textSize = 8f
                    setTextColor(Color.rgb(160,160,160)); setPadding(14,12,8,8)
                })
                val folder = java.io.File(filesDir, "alpine/root")
                val isi = folder.listFiles()?.sortedBy { !it.isDirectory } ?: emptyList()
                if (isi.isEmpty()) panelFile.addView(TextView(this).apply {
                    text = "  (kosong)"; textSize = 8.5f
                    setTextColor(Color.rgb(133,133,133)); setPadding(14,4,8,4)
                })
                for (f in isi) panelFile.addView(TextView(this).apply {
                    text = (if (f.isDirectory) "\u25b8 " else "  ") + f.name
                    textSize = 8.5f; setTextColor(Color.rgb(204,204,204))
                    setPadding(14,7,8,7)
                    setOnClickListener {
                        if (f.isFile) {
                            editor.text = f.name + "\n" + "-".repeat(30) + "\n" +
                                try { f.readText().take(8000) } catch (e: Exception) { "(nggak bisa dibaca)" }
                            editor.visibility = android.view.View.VISIBLE
                        }
                    }
                })
            }
        }
        tombolSamping("\u2315") { input.setText("find . -name "); input.setSelection(input.text.length) }
        tombolSamping("\u2387") { jalanin("git status") }
        tombolSamping("\u25b7") { jalanin("node -v; php -v; git --version") }
        tombolSamping("\u2699") { print("\nPerintah bawaan: help, ai <tanya>, ai-key, js, py, clear\n$ ") }
        barisUtama.addView(barAktivitas, LinearLayout.LayoutParams(-2,-1))
        panelFile = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(37,37,38))
            visibility = android.view.View.GONE
        }
        val lebarPanel = (150 * resources.displayMetrics.density).toInt()
        barisUtama.addView(panelFile, LinearLayout.LayoutParams(lebarPanel,-1))
        val kolomKanan = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        editor = TextView(this).apply {
            textSize = 8.5f; typeface = android.graphics.Typeface.MONOSPACE
            setTextColor(Color.rgb(212,212,212)); setBackgroundColor(Color.rgb(30,30,30))
            setPadding(16,10,16,10); visibility = android.view.View.GONE
            setOnClickListener { visibility = android.view.View.GONE }
        }
        kolomKanan.addView(editor, LinearLayout.LayoutParams(-1,0,1f))
        kolomKanan.addView(scroll, LinearLayout.LayoutParams(-1,0,1f))
        barisUtama.addView(kolomKanan, LinearLayout.LayoutParams(0,-1,1f))
        val barMenu = TextView(this).apply {
            text = "  File   Edit   Pilihan   Tampilan   Jalankan   Terminal   Bantuan"
            textSize = 9f; setTextColor(Color.rgb(204,204,204))
            setBackgroundColor(Color.rgb(60,60,60)); setPadding(10,7,10,7)
        }
        root.addView(barMenu)
        val barTab = TextView(this).apply {
            text = "  \u25cf Terminal \u00d7    README.md \u00d7    package.json \u00d7"
            textSize = 9f; setTextColor(Color.rgb(220,220,220))
            setBackgroundColor(Color.rgb(37,37,38)); setPadding(10,7,10,7)
        }
        root.addView(barTab)
        root.addView(barisUtama, LinearLayout.LayoutParams(-1,0,1f))
        val barisTombol = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        fun tombolEkstra(label: String, aksi: () -> Unit) {
            val b = Button(this).apply {
                text = label; textSize = 10f
                setTextColor(Color.rgb(204,204,204)); setBackgroundColor(Color.rgb(30,30,30))
                setPadding(8,4,8,4)
                setOnClickListener { aksi() }
            }
            barisTombol.addView(b, LinearLayout.LayoutParams(0,-2,1f))
        }
        fun kirimMentah(t: String) { thread { try { shellIn?.write(t); shellIn?.flush() } catch (e: Exception) {} } }
        tombolEkstra("ESC") { input.setText("") }
        tombolEkstra("TAB") {
            val kata = input.text.toString().substringAfterLast(' ')
            val perintah = listOf("apk","cat","cd","clear","cp","curl","echo","exit","git","grep","help","ls","mkdir","mv","nano","node","npm","php","ping","pwd","rm","touch","uname","wget","whoami","ai","js","py")
            val cocok = perintah.filter { it.startsWith(kata) && kata.isNotEmpty() }
            if (cocok.size == 1) {
                val awal = input.text.toString().dropLast(kata.length)
                input.setText(awal + cocok[0] + " "); input.setSelection(input.text.length)
            } else if (cocok.size > 1) print("\n" + cocok.joinToString("  ") + "\n$ ")
        }
        tombolEkstra("\u2191") {
            if (riwayat.isNotEmpty() && riwayatIdx > 0) {
                riwayatIdx--; input.setText(riwayat[riwayatIdx]); input.setSelection(input.text.length)
            }
        }
        tombolEkstra("\u2193") {
            if (riwayatIdx < riwayat.size - 1) {
                riwayatIdx++; input.setText(riwayat[riwayatIdx]); input.setSelection(input.text.length)
            } else { riwayatIdx = riwayat.size; input.setText("") }
        }
        tombolEkstra("HOME") { input.setSelection(0) }
        tombolEkstra("END") { input.setSelection(input.text.length) }
        tombolEkstra("CTRL+C") { kirimMentah("\u0003"); print("^C\n") }
        tombolEkstra("CTRL+L") { output.text = "" }
        root.addView(barisTombol)
        root.addView(input)
        val statusBar = TextView(this).apply {
            text = "  \u2387 main   Alpine 3.25   Node 26   PHP 8.5   UTF-8   LF"
            textSize = 8f; setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(0,122,204)); setPadding(12,6,12,6)
        }
        root.addView(statusBar)
        setContentView(root)

        print("ALVIN TERMINAL v1\nTerminal bikinan sendiri.\n")
        print("Perintah bawaan: help, ai, ai-key, js, py, clear\n\n$ ")
        startShell()

        input.setOnEditorActionListener { _, action, event ->
            if (action == EditorInfo.IME_ACTION_SEND ||
                (event != null && event.keyCode == KeyEvent.KEYCODE_ENTER)) {
                val cmd = input.text.toString().trim()
                input.setText("")
                handle(cmd)
                true
            } else false
        }
    }

    private fun print(s: String) {
        runOnUiThread {
            output.append(s)
            scroll.post { scroll.fullScroll(ScrollView.FOCUS_DOWN) }
        }
    }

    private fun startShell() {
        thread {
            try {
                val rootfs = java.io.File(filesDir, "alpine")
                if (!java.io.File(rootfs, "bin/busybox").exists()) {
                    print("Menyiapkan Linux Alpine, sekali saja...\n")
                    rootfs.mkdirs()
                    val tar = java.io.File(cacheDir, "alpine.tar")
                    assets.open("alpine.tar").use { input ->
                        tar.outputStream().use { input.copyTo(it) }
                    }
                    val ex = ProcessBuilder("/system/bin/tar", "-xf", tar.absolutePath, "-C", rootfs.absolutePath)
                        .redirectErrorStream(true).start()
                    val log = ex.inputStream.bufferedReader().readText()
                    ex.waitFor()
                    if (!java.io.File(rootfs, "bin/busybox").exists()) {
                        print("Ekstrak Linux gagal: " + log + "\n")
                        return@thread
                    }
                    java.io.File(rootfs, "etc/resolv.conf").writeText("nameserver 8.8.8.8\nnameserver 1.1.1.1\n")
                    java.io.File(rootfs, "etc/apk/repositories").writeText(
                        "https://dl-cdn.alpinelinux.org/alpine/v3.25/main\n" +
                        "https://dl-cdn.alpinelinux.org/alpine/v3.25/community\n")
                    print("Linux siap.\n")
                }
                val nativeDir = applicationInfo.nativeLibraryDir
                val pb = ProcessBuilder(
                    nativeDir + "/libproot.so", "--link2symlink", "-0",
                    "-r", rootfs.absolutePath,
                    "-b", "/dev", "-b", "/proc", "-b", "/sys",
                    "-b", "/sdcard:/sdcard",
                    "-w", "/root", "/bin/sh", "-l")
                pb.environment()["PROOT_LOADER"] = nativeDir + "/libproot-loader.so"
                pb.environment()["PROOT_TMP_DIR"] = cacheDir.absolutePath
                pb.environment()["LD_LIBRARY_PATH"] = nativeDir
                pb.environment()["HOME"] = "/root"
                pb.environment()["TERM"] = "xterm-256color"
                pb.environment()["PATH"] = "/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin"
                val proc = pb.redirectErrorStream(true).start()
                shellIn = java.io.BufferedWriter(java.io.OutputStreamWriter(proc.outputStream))
                val reader = java.io.BufferedReader(java.io.InputStreamReader(proc.inputStream))
                val buf = CharArray(4096)
                while (true) {
                    val n = reader.read(buf)
                    if (n < 0) break
                    print(String(buf, 0, n))
                }
                print("\n[shell Linux berhenti]\n")
            } catch (e: Exception) { print("\nshell error: " + e.message + "\n") }
        }
    }


    private var jsMode = false
    private var pyMode = false
    private var jsView: android.webkit.WebView? = null

    private fun handle(cmd: String) {
        print(cmd + "\n")
        if (pyMode) {
            if (cmd == "keluar") { pyMode = false; print("Keluar mode Python.\n\n$ ") }
            else runPy(cmd)
            return
        }
        if (jsMode) {
            if (cmd == "keluar") { jsMode = false; print("Keluar mode JS.\n\n$ ") }
            else runJs(cmd)
            return
        }
        when {
            cmd.isEmpty() -> print("$ ")
            cmd == "clear" -> runOnUiThread { output.text = "$ " }
            cmd == "help" -> print("help        daftar ini\nai <teks>   tanya AI\nai-key <k>  simpan API key Gemini\nclear       bersihin layar\nPerintah lain diteruskan ke shell Android: ls, cd, cat, ping, dll\n\n$ ")
            cmd.startsWith("ai-key ") -> {
                getSharedPreferences("alvin", MODE_PRIVATE).edit()
                    .putString("gemini_key", cmd.removePrefix("ai-key ").trim()).apply()
                print("API key tersimpan.\n\n$ ")
            }
            cmd == "py" -> { pyMode = true; print("Mode Python. Contoh: print(2+3)\nKetik keluar buat balik.\npy> ") }
            cmd == "js" -> { jsMode = true; print("Mode JavaScript. Contoh: console.log(2+3)\nKetik keluar buat balik.\njs> ") }
            cmd.startsWith("ai ") -> askAI(cmd.removePrefix("ai "))
            else -> thread {
                try { shellIn?.apply { write(cmd + "\n"); flush() } }
                catch (e: Exception) { print("error: ${e.message}\n") }
                Thread.sleep(300); print("\n$ ")
            }
        }
    }

    
    private fun runJs(code: String) {
        if (jsView == null) {
            jsView = android.webkit.WebView(this)
            jsView!!.settings.javaScriptEnabled = true
        }
        val wrapped = "(function(){var out=[];var console={log:function(){out.push(Array.prototype.join.call(arguments,' '))}};" +
            "try{var r=eval(" + org.json.JSONObject.quote(code) + ");if(r!==undefined)out.push(String(r));}" +
            "catch(e){out.push('Error: '+e.message)}return out.join('\\n');})()"
        jsView!!.evaluateJavascript(wrapped) { value ->
            val hasil = try {
                if (value == null || value == "null") "" else org.json.JSONArray("[" + value + "]").getString(0)
            } catch (e: Exception) { "" }
            if (hasil.isNotEmpty()) print(hasil + "\n")
            print("js> ")
        }
    }


    private fun runPy(code: String) {
        Thread {
            try {
                if (!com.chaquo.python.Python.isStarted()) {
                    com.chaquo.python.Python.start(com.chaquo.python.android.AndroidPlatform(this))
                }
                val hasil = com.chaquo.python.Python.getInstance()
                    .getModule("runner").callAttr("run", code).toString()
                runOnUiThread {
                    if (hasil.isNotEmpty()) print(hasil)
                    print("py> ")
                }
            } catch (e: Exception) {
                runOnUiThread { print("Error Python: " + e.message + "\npy> ") }
            }
        }.start()
    }

    private fun askAI(question: String) {
        val key = getSharedPreferences("alvin", MODE_PRIVATE).getString("gemini_key", null)
        if (key.isNullOrEmpty()) {
            print("Belum ada API key. Ambil gratis di aistudio.google.com/apikey\nterus ketik: ai-key <key-kamu>\n\n$ ")
            return
        }
        print("AI mikir...\n")
        thread {
            try {
                val url = URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.8-flash:generateContent?key=$key")
                val conn = url.openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.setRequestProperty("Content-Type", "application/json")
                conn.setRequestProperty("x-goog-api-key", key)
                conn.doOutput = true
                val body = """{"contents":[{"parts":[{"text":${org.json.JSONObject.quote(question)}}]}]}"""
                conn.outputStream.write(body.toByteArray())
                val resp = (if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream)
                    .bufferedReader().readText()
                if (!resp.contains("candidates")) { print("\nGoogle bilang: $resp\n\n$ "); return@thread }
                val text = org.json.JSONObject(resp)
                    .getJSONArray("candidates").getJSONObject(0)
                    .getJSONObject("content").getJSONArray("parts")
                    .getJSONObject(0).getString("text")
                print("\n$text\n\n$ ")
            } catch (e: Exception) { print("\nAI error: ${e.message}\n\n$ ") }
        }
    }
}
