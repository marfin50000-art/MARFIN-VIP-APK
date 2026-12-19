package com.marfin.vip

import android.app.Activity
import android.os.Bundle
import android.provider.Settings
import android.graphics.Color
import android.view.Gravity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.*
import android.text.InputType
import android.app.AlertDialog
import android.util.Base64
import org.json.JSONArray
import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

class MainActivity : Activity() {

    private val purple = Color.rgb(145, 85, 230)
    private val dark = Color.rgb(13, 10, 20)
    private val panel = Color.rgb(35, 25, 48)

    private val adminPassword = "MARFINADMIN2026"

    // Semua APK harus memakai secret yang sama.
    private val signingSecret =
        "MARFIN_VIP_OFFLINE_SECRET_2026_CHANGE_THIS"

    private lateinit var root: LinearLayout
    private lateinit var output: TextView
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

        setContentView(root)

        try {
            scriptFile = File(filesDir, "marfin_vip.sh")
            assets.open("marfin_vip.sh").use { input ->
                scriptFile.outputStream().use { out ->
                    input.copyTo(out)
                }
            }
            scriptFile.setExecutable(true)
        } catch (e: Exception) {
            toast("Gagal memuat script: ${e.message}")
            return
        }

        val savedKey = getPreferences(0)
            .getString("license_key", null)

        if (!savedKey.isNullOrBlank() &&
            validateOfflineKey(savedKey).first
        ) {
            licenseValid = true
            showDashboard()
        } else {
            getPreferences(0).edit()
                .remove("license_key")
                .apply()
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

    private fun makeButton(
        label: String,
        action: () -> Unit
    ): Button {
        return Button(this).apply {
            text = label
            setTextColor(Color.WHITE)
            setBackgroundColor(purple)
            isAllCaps = false
            setOnClickListener { action() }
        }
    }

    // =========================
    // KEY SIGNATURE OFFLINE
    // =========================

    private fun sign(payload: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        val secret = SecretKeySpec(
            signingSecret.toByteArray(Charsets.UTF_8),
            "HmacSHA256"
        )
        mac.init(secret)

        val bytes = mac.doFinal(
            payload.toByteArray(Charsets.UTF_8)
        )

        return bytes.joinToString("") {
            "%02x".format(it)
        }
    }

    private fun createOfflineKey(days: Int): String {
        val expiry = System.currentTimeMillis() +
            days.toLong() * 24L * 60L * 60L * 1000L

        val random = ByteArray(12)
        SecureRandom().nextBytes(random)

        val nonce = random.joinToString("") {
            "%02x".format(it)
        }

        val payload = "$expiry|$nonce"

        val encoded = Base64.encodeToString(
            payload.toByteArray(Charsets.UTF_8),
            Base64.URL_SAFE or
                Base64.NO_WRAP or
                Base64.NO_PADDING
        )

        return "MARFIN.$encoded.${sign(payload)}"
    }

    private fun validateOfflineKey(
        key: String
    ): Pair<Boolean, String> {
        try {
            val parts = key.trim().split(".")

            if (parts.size != 3 || parts[0] != "MARFIN") {
                return Pair(false, "Format key tidak valid.")
            }

            val decoded = Base64.decode(
                parts[1],
                Base64.URL_SAFE or Base64.NO_WRAP
            )

            val payload = String(
                decoded,
                Charsets.UTF_8
            )

            val expectedSignature = sign(payload)

            if (!MessageDigest.isEqual(
                    expectedSignature.toByteArray(),
                    parts[2].toByteArray()
                )
            ) {
                return Pair(false, "Key tidak valid.")
            }

            val data = payload.split("|")

            if (data.size != 2) {
                return Pair(false, "Format key rusak.")
            }

            val expiry = data[0].toLongOrNull()
                ?: return Pair(false, "Tanggal key tidak valid.")

            if (System.currentTimeMillis() >= expiry) {
                return Pair(false, "Key sudah kedaluwarsa.")
            }

            return Pair(true, "LICENSE VALID")

        } catch (e: Exception) {
            return Pair(false, "Key tidak valid.")
        }
    }

    // =========================
    // AKTIVASI
    // =========================

    private fun showActivation() {
        licenseValid = false
        root.removeAllViews()
        addTitle()

        val subtitle = TextView(this).apply {
            text = "LICENSE ACTIVATION • OFFLINE"
            textSize = 17f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setPadding(0, 10, 0, 20)
        }
        root.addView(subtitle)

        val keyInput = EditText(this).apply {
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

        root.addView(
            makeButton("AKTIFKAN LICENSE") {
                val key = keyInput.text.toString().trim()

                if (key.isEmpty()) {
                    toast("Masukkan key terlebih dahulu")
                } else {
                    val result = validateOfflineKey(key)

                    if (result.first) {
                        getPreferences(0).edit()
                            .putString("license_key", key)
                            .apply()

                        licenseValid = true
                        showDashboard()
                        toast("LICENSE BERHASIL DIAKTIFKAN")
                    } else {
                        toast(result.second)
                    }
                }
            }
        )

        val info = TextView(this).apply {
            text = "DEVICE ID: $deviceId\nVERIFICATION: OFFLINE"
            textSize = 11f
            setTextColor(Color.LTGRAY)
            setPadding(5, 25, 5, 10)
        }
        root.addView(info)

        root.addView(
            makeButton("ADMIN KEY") {
                askAdminPassword()
            }
        )
    }

    // =========================
    // ADMIN
    // =========================

    private fun askAdminPassword() {
        val input = EditText(this).apply {
            hint = "Password Admin"
            inputType =
                InputType.TYPE_CLASS_TEXT or
                InputType.TYPE_TEXT_VARIATION_PASSWORD
        }

        AlertDialog.Builder(this)
            .setTitle("MARFIN VIP ADMIN")
            .setView(input)
            .setPositiveButton("MASUK") { _, _ ->
                if (input.text.toString() == adminPassword) {
                    showAdmin()
                } else {
                    toast("Password admin salah")
                }
            }
            .setNegativeButton("BATAL", null)
            .show()
    }

    private fun showAdmin() {
        root.removeAllViews()
        addTitle()

        val heading = TextView(this).apply {
            text = "ADMIN KEY MANAGEMENT"
            textSize = 17f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setPadding(0, 10, 0, 20)
        }
        root.addView(heading)

        root.addView(
            makeButton("GENERATE KEY") {
                chooseDuration()
            }
        )

        root.addView(
            makeButton("DAFTAR KEY") {
                showKeyList()
            }
        )

        root.addView(
            makeButton("KEMBALI") {
                if (licenseValid) showDashboard()
                else showActivation()
            }
        )

        root.addView(
            makeButton("KELUAR ADMIN") {
                showActivation()
            }
        )
    }

    private fun chooseDuration() {
        val durations = arrayOf(
            "1 Hari",
            "7 Hari",
            "30 Hari"
        )

        val values = arrayOf(1, 7, 30)

        AlertDialog.Builder(this)
            .setTitle("PILIH MASA AKTIF")
            .setItems(durations) { _, which ->
                val key = createOfflineKey(values[which])
                saveGeneratedKey(key, values[which])
                showGeneratedKey(key, values[which])
            }
            .setNegativeButton("BATAL", null)
            .show()
    }

    private fun saveGeneratedKey(key: String, days: Int) {
        val prefs = getPreferences(0)
        val old = prefs.getString("generated_keys", "[]")

        val list = try {
            JSONArray(old)
        } catch (e: Exception) {
            JSONArray()
        }

        val item = org.json.JSONObject().apply {
            put("key", key)
            put("days", days)
            put("created", System.currentTimeMillis())
        }

        list.put(item)

        prefs.edit()
            .putString("generated_keys", list.toString())
            .apply()
    }

    private fun showGeneratedKey(key: String, days: Int) {
        AlertDialog.Builder(this)
            .setTitle("KEY BERHASIL DIBUAT")
            .setMessage(
                "MASA AKTIF: $days HARI\n\n$key\n\n" +
                "Salin key dan berikan kepada pengguna."
            )
            .setPositiveButton("SALIN KEY") { _, _ ->
                val clipboard =
                    getSystemService(Context.CLIPBOARD_SERVICE)
                        as ClipboardManager

                clipboard.setPrimaryClip(
                    ClipData.newPlainText("MARFIN KEY", key)
                )

                toast("Key berhasil disalin")
            }
            .setNegativeButton("TUTUP", null)
            .show()
    }

    private fun showKeyList() {
        val prefs = getPreferences(0)
        val raw = prefs.getString("generated_keys", "[]")

        val list = try {
            JSONArray(raw)
        } catch (e: Exception) {
            JSONArray()
        }

        if (list.length() == 0) {
            toast("Belum ada key")
            return
        }

        val items = ArrayList<String>()

        for (i in 0 until list.length()) {
            val item = list.getJSONObject(i)
            items.add(
                "${i + 1}. ${item.optString("key")}\n" +
                "Durasi: ${item.optInt("days")} hari"
            )
        }

        AlertDialog.Builder(this)
            .setTitle("DAFTAR KEY")
            .setItems(items.toTypedArray()) { _, index ->
                val item = list.getJSONObject(index)
                val key = item.optString("key")

                AlertDialog.Builder(this)
                    .setTitle("DETAIL KEY")
                    .setMessage(key)
                    .setPositiveButton("SALIN") { _, _ ->
                        val clipboard =
                            getSystemService(
                                Context.CLIPBOARD_SERVICE
                            ) as ClipboardManager

                        clipboard.setPrimaryClip(
                            ClipData.newPlainText(
                                "MARFIN KEY",
                                key
                            )
                        )
                        toast("Key disalin")
                    }
                    .setNegativeButton("TUTUP", null)
                    .show()
            }
            .setPositiveButton("TUTUP", null)
            .show()
    }

    // =========================
    // DASHBOARD
    // =========================

    private fun showDashboard() {
        licenseValid = true
        root.removeAllViews()
        addTitle()

        val savedKey = getPreferences(0)
            .getString("license_key", "") ?: ""

        val status = TextView(this).apply {
            text = "✓ LICENSE VALID\nDEVICE: $deviceId"
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(180, 255, 190))
            setPadding(12, 18, 12, 18)
            setBackgroundColor(panel)
        }
        root.addView(status)

        val warning = TextView(this).apply {
            text = "MARFIN VIP CONTROL CENTER\nMode verifikasi offline."
            textSize = 13f
            setTextColor(Color.LTGRAY)
            setPadding(4, 20, 4, 18)
        }
        root.addView(warning)

        output = TextView(this).apply {
            text = "Status: belum diperiksa\nTekan STATUS untuk memeriksa."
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

        root.addView(
            makeButton("ON • AKTIFKAN BLOKIR") {
                runRoot("on")
            }
        )

        root.addView(
            makeButton("OFF • HAPUS ATURAN MARFIN") {
                runRoot("off")
            }
        )

        root.addView(
            makeButton("STATUS • PERIKSA") {
                runRoot("status")
            }
        )

        root.addView(
            makeButton("ADMIN KEY") {
                askAdminPassword()
            }
        )

        root.addView(
            makeButton("LOGOUT LICENSE") {
                getPreferences(0).edit()
                    .remove("license_key")
                    .apply()

                licenseValid = false
                showActivation()
            }
        )
    }

    // =========================
    // ROOT SCRIPT
    // =========================

    private fun runRoot(command: String) {
        if (!licenseValid) {
            showActivation()
            return
        }

        if (!validateOfflineKey(
                getPreferences(0)
                    .getString("license_key", "") ?: ""
            ).first
        ) {
            licenseValid = false
            showActivation()
            toast("License sudah tidak valid")
            return
        }

        if (command !in setOf("on", "off", "status")) {
            toast("Perintah tidak dikenal")
            return
        }

        output.text =
            "Menjalankan $command...\nMeminta izin root..."

        Thread {
            try {
                val safePath = scriptFile.absolutePath
                    .replace("'", "'\\''")

                val shellCommand = "sh '$safePath' $command"

                val process = ProcessBuilder(
                    "su",
                    "-c",
                    shellCommand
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
