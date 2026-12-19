package com.marfin.vip

import android.app.Activity
import android.os.Bundle
import android.provider.Settings
import android.graphics.Color
import android.view.Gravity
import android.widget.*
import android.text.InputType
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : Activity() {

    private val purple = Color.rgb(145, 85, 230)
    private val dark = Color.rgb(13, 10, 20)
    private val panel = Color.rgb(35, 25, 48)

    private val appId = "marfin-vip"
    private val server =
        "https://marfinvipgetkeyupload-1.vercel.app/api/verify"

    private lateinit var root: LinearLayout
    private lateinit var output: TextView
    private lateinit var keyInput: EditText
    private lateinit var scriptFile: File

    private var licenseValid = false

    private val deviceId: String
        get() = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ANDROID_ID
        ) ?: "UNKNOWN_DEVICE"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = dark
        window.navigationBarColor = dark

        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 25, 24, 24)
            setBackgroundColor(dark)
        }

        try {
            scriptFile = File(filesDir, "marfin_vip.sh")
            assets.open("marfin_vip.sh").use { input ->
                scriptFile.outputStream().use { input.copyTo(it) }
            }
            scriptFile.setExecutable(true)
        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Script tidak ditemukan: ${e.message}",
                Toast.LENGTH_LONG
            ).show()
        }

        setContentView(root)

        val savedKey = getPreferences(0)
            .getString("license_key", null)

        if (!savedKey.isNullOrBlank()) {
            verifyLicense(savedKey, true)
        } else {
            showActivation()
        }
    }

    private fun addTitle() {
        val title = TextView(this).apply {
            text = "✦ MARFIN VIP\nPREMIUM CONTROL CENTER"
            textSize = 25f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(205, 165, 255))
            setPadding(0, 20, 0, 25)
        }
        root.addView(title)
    }

    private fun showActivation() {
        licenseValid = false
        root.removeAllViews()
        addTitle()

        val subtitle = TextView(this).apply {
            text = "LICENSE ACTIVATION"
            textSize = 17f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setPadding(0, 10, 0, 20)
        }
        root.addView(subtitle)

        keyInput = EditText(this).apply {
            hint = "MASUKKAN LICENSE KEY"
            setHintTextColor(Color.LTGRAY)
            setTextColor(Color.WHITE)
            inputType = InputType.TYPE_CLASS_TEXT
            setSingleLine(true)
            setPadding(16, 14, 16, 14)
            setBackgroundColor(panel)
        }

        root.addView(
            keyInput,
            LinearLayout.LayoutParams(-1, -2)
        )

        root.addView(makeButton("AKTIFKAN LICENSE") {
            val key = keyInput.text.toString().trim()

            if (key.isEmpty()) {
                toast("Masukkan License Key terlebih dahulu")
            } else {
                verifyLicense(key, false)
            }
        })

        val info = TextView(this).apply {
            text = "APP ID: $appId\nDEVICE ID: $deviceId"
            textSize = 11f
            setTextColor(Color.LTGRAY)
            setPadding(5, 25, 5, 10)
        }
        root.addView(info)
    }

    private fun verifyLicense(key: String, automatic: Boolean) {
        root.removeAllViews()
        addTitle()

        val loading = TextView(this).apply {
            text = "MEMERIKSA LICENSE KEY..."
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            textSize = 15f
            setPadding(20, 30, 20, 30)
        }
        root.addView(loading)

        Thread {
            var valid = false
            var message = "Gagal terhubung ke server"

            try {
                val connection =
                    URL(server).openConnection() as HttpURLConnection

                connection.requestMethod = "POST"
                connection.connectTimeout = 15000
                connection.readTimeout = 15000
                connection.doOutput = true
                connection.setRequestProperty(
                    "Content-Type",
                    "application/json"
                )

                val request = JSONObject().apply {
                    put("key", key)
                    put("app_id", appId)
                    put("device_id", deviceId)
                }

                connection.outputStream.use {
                    it.write(request.toString().toByteArray(Charsets.UTF_8))
                }

                val code = connection.responseCode
                val stream = if (code in 200..299) {
                    connection.inputStream
                } else {
                    connection.errorStream
                }

                val response = stream?.bufferedReader()?.use {
                    it.readText()
                } ?: "{}"

                val json = JSONObject(response)
                valid = json.optBoolean("ok", false)
                message = json.optString(
                    "message",
                    json.optString("error", "Verifikasi gagal")
                )

                connection.disconnect()

            } catch (e: Exception) {
                message = "Koneksi gagal: ${e.message}"
            }

            runOnUiThread {
                if (valid) {
                    licenseValid = true

                    getPreferences(0).edit()
                        .putString("license_key", key)
                        .apply()

                    showDashboard()
                    toast("LICENSE VALID")
                } else {
                    licenseValid = false

                    getPreferences(0).edit()
                        .remove("license_key")
                        .apply()

                    showActivation()
                    toast(message)
                }
            }
        }.start()
    }

    private fun showDashboard() {
        licenseValid = true
        root.removeAllViews()
        addTitle()

        val status = TextView(this).apply {
            text = "✓ LICENSE VALID\nAPP ID: $appId\nDEVICE: $deviceId"
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(180, 255, 190))
            setPadding(12, 18, 12, 18)
            setBackgroundColor(panel)
        }
        root.addView(status)

        val warning = TextView(this).apply {
            text = "ROOT CONTROL CENTER\nPastikan memahami dampak pengaturan sebelum menggunakannya."
            textSize = 13f
            setTextColor(Color.LTGRAY)
            setPadding(4, 20, 4, 18)
        }
        root.addView(warning)

        output = TextView(this).apply {
            text = "Status: belum diperiksa\nTekan STATUS untuk memeriksa aturan."
            textSize = 14f
            setTextColor(Color.WHITE)
            setPadding(14, 18, 14, 18)
            setBackgroundColor(panel)
        }

        val scroll = ScrollView(this)
        scroll.addView(output)

        root.addView(
            scroll,
            LinearLayout.LayoutParams(-1, 0, 1f)
        )

        root.addView(makeButton("ON • AKTIFKAN BLOKIR") {
            runRoot("on")
        })

        root.addView(makeButton("OFF • HAPUS ATURAN MARFIN") {
            runRoot("off")
        })

        root.addView(makeButton("STATUS • PERIKSA") {
            runRoot("status")
        })

        root.addView(makeButton("CEK ULANG LICENSE") {
            val key = getPreferences(0)
                .getString("license_key", "") ?: ""

            if (key.isNotEmpty()) {
                verifyLicense(key, true)
            } else {
                showActivation()
            }
        })
    }

    private fun makeButton(
        label: String,
        action: () -> Unit
    ): Button {
        return Button(this).apply {
            text = label
            setTextColor(Color.WHITE)
            setBackgroundColor(purple)
            setOnClickListener {
                action()
            }
        }
    }

    private fun runRoot(command: String) {
        if (!licenseValid) {
            showActivation()
            return
        }

        output.text = "Meminta izin root..."

        Thread {
            try {
                val safePath = scriptFile.absolutePath
                    .replace("'", "'\\''")

                val process = ProcessBuilder(
                    "su",
                    "-c",
                    "sh '$safePath' $command
                ).redirectErrorStream(true).start()

                val result = process.inputStream
                    .bufferedReader()
                    .use { it.readText() }

                val code = process.waitFor()

                runOnUiThread {
                    output.text =
                        (if (code == 0) "BERHASIL\n"
                        else "GAGAL (exit $code)\n") + result
                }

            } catch (e: Exception) {
                runOnUiThread {
                    output.text =
                        "Root tidak tersedia atau izin ditolak.\n${e.message}"
                }
            }
        }.start()
    }

    private fun toast(message: String) {
        Toast.makeText(
            this,
            message,
            Toast.LENGTH_LONG
        ).show()
    }
}
