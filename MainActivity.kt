package com.marfin.vip

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.File

class MainActivity : Activity() {
    private lateinit var output: TextView
    private lateinit var scriptFile: File

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(16, 8, 32)
        window.navigationBarColor = Color.rgb(16, 8, 32)

        scriptFile = File(filesDir, "marfin_vip.sh")
        assets.open("marfin_vip.sh").use { input -> scriptFile.outputStream().use { input.copyTo(it) } }
        scriptFile.setExecutable(true)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 32, 24, 24)
            setBackgroundColor(Color.rgb(16, 8, 32))
        }
        val title = TextView(this).apply {
            text = "✦ MARFIN VIP\nROOT CONTROL CENTER"
            textSize = 25f; gravity = Gravity.CENTER
            setTextColor(Color.rgb(190, 145, 255))
            setPadding(0, 12, 0, 28)
        }
        root.addView(title)
        val warning = TextView(this).apply {
            text = "PERLU ROOT • ON memblokir trafik tertentu. Pastikan kamu memahami dampaknya."
            textSize = 13f; setTextColor(Color.LTGRAY); setPadding(4, 0, 4, 18)
        }
        root.addView(warning)
        output = TextView(this).apply {
            text = "Status: belum diperiksa\nTekan STATUS untuk memeriksa aturan."
            textSize = 14f; setTextColor(Color.WHITE); setPadding(14, 18, 14, 18)
            setBackgroundColor(Color.rgb(35, 23, 55))
        }
        val scroll = ScrollView(this)
        scroll.addView(output)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        root.addView(makeButton("ON  •  AKTIFKAN BLOKIR") { runRoot("on") })
        root.addView(makeButton("OFF  •  HAPUS ATURAN MARFIN") { runRoot("off") })
        root.addView(makeButton("STATUS  •  PERIKSA") { runRoot("status") })
        setContentView(root)
    }

    private fun makeButton(label: String, action: () -> Unit): Button =
        Button(this).apply {
            text = label
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(105, 55, 170))
            setOnClickListener { action() }
        }

    private fun runRoot(command: String) {
        output.text = "Meminta izin root..."
        Thread {
            try {
                val safePath = scriptFile.absolutePath.replace("'", "'\\''")
                val process = ProcessBuilder("su", "-c", "sh '$safePath' $command")
                    .redirectErrorStream(true).start()
                val result = process.inputStream.bufferedReader().use { it.readText() }
                val code = process.waitFor()
                runOnUiThread {
                    output.text = (if (code == 0) "BERHASIL\n" else "GAGAL (exit $code)\n") + result
                }
            } catch (e: Exception) {
                runOnUiThread { output.text = "Root tidak tersedia atau izin ditolak.\n${e.message}" }
            }
        }.start()
    }
}
