package com.minimallabs.vsync.feature.auth

import android.content.Context
import android.util.Base64
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.minimallabs.vsync.core.App
import com.minimallabs.vsync.core.Failures
import com.minimallabs.vsync.core.Semesters
import com.minimallabs.vsync.data.Credentials
import com.minimallabs.vsync.feature.calendar.CalendarRepo
import com.minimallabs.vsync.feature.mess.Mess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.security.KeyStore
import java.security.PrivateKey
import java.security.spec.MGF1ParameterSpec
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.OAEPParameterSpec
import javax.crypto.spec.PSource

/**
 * VSync 2.0 is installed over the Flutter app (same package), so the old app's private files are right here.
 * This carries over what a student would hate to lose: the saved VTOP login (and chosen semester), the Gmail
 * app password for automatic OTP, and the uploaded mess menu. Everything else is fetched again from VTOP.
 *
 * It only ever READS the old files, never changes them, and never throws: if anything is missing or cannot be
 * decrypted the student simply sees the normal sign-in.
 *
 * The old app kept secrets with `flutter_secure_storage` (10.x): an AES key wrapped by an RSA key in the Android
 * Keystore, values stored as Base64(iv + ciphertext). The Keystore key belongs to this package, so it still opens.
 */
object LegacyImport {
    private const val DATA_PREFS = "FlutterSecureStorage"
    private const val KEY_PREFS = "FlutterSecureKeyStorage"
    private const val PREFIX = "VGhpcyBpcyB0aGUgcHJlZml4IGZvciBhIHNlY3VyZSBzdG9yYWdlCg"
    private const val AES_KEY_CBC = "VGhpcyBpcyB0aGUga2V5IGZvciBhIHNlY3VyZSBzdG9yYWdlIEFFUyBLZXkK"
    private const val AES_KEY_GCM = "AES$AES_KEY_CBC"
    private const val ALG_KEY = "FlutterSecureSAlgorithmKey"
    private const val ALG_STORAGE = "FlutterSecureSAlgorithmStorage"

    // A file of its own, so signing out (which wipes the app's settings) never makes the old login come back.
    private const val MARK = "vsync_legacy_import"

    enum class Stage { Idle, Working, Failed }

    /** True while the "bringing your account over" screen should be shown instead of sign-in. */
    var active by mutableStateOf(false); private set
    var stage by mutableStateOf(Stage.Idle); private set
    var error by mutableStateOf<String?>(null); private set

    private class Old(val credentials: Credentials, val gmail: GmailOtpAccount?, val gmailEnabled: Boolean)

    private fun mark(context: Context) = context.getSharedPreferences(MARK, Context.MODE_PRIVATE)
    private fun finished(context: Context) = mark(context).getBoolean("done", false)
    private fun finish(context: Context) { mark(context).edit().putBoolean("done", true).apply() }

    /** Called once at startup: is there an old VSync login to bring over? */
    fun init(context: Context) {
        active = runCatching {
            !finished(context) && App.user == null && App.credentials == null &&
                File(context.applicationInfo.dataDir, "shared_prefs/$DATA_PREFS.xml").exists()
        }.getOrDefault(false)
    }

    /** The student chose to sign in by hand. */
    fun skip(context: Context) {
        finish(context); active = false; stage = Stage.Idle; error = null
    }

    /** Reads the old login, brings the Gmail app password and mess menu across, signs in and loads the data. */
    fun start(context: Context) {
        if (stage == Stage.Working) return
        stage = Stage.Working; error = null
        App.scope.launch {
            val old = withContext(Dispatchers.IO) { runCatching { read(context) }.getOrNull() }
            if (old == null) { skip(context); return@launch } // nothing readable: the normal sign-in
            withContext(Dispatchers.IO) {
                runCatching { bringGmail(old) }
                runCatching { bringMess(context) }
            }
            try {
                val c = old.credentials
                val user = AuthRepo.fetchAll(c.registrationNumber, c.password, c.semSubId)
                Semesters.select(c.semSubId)
                App.updatePrefs { it.copy(lastSync = System.currentTimeMillis(), setupSeen = true) }
                App.login(user, c)
                finish(context)
                active = false; stage = Stage.Idle
                App.scope.launch { runCatching { CalendarRepo.ensureLoaded() } }
            } catch (e: Throwable) {
                stage = Stage.Failed
                error = Failures.messageFor(e)
            }
        }
    }

    // ------------------------------------------------------------------ reading the old app's files

    private fun read(context: Context): Old? {
        val open = opener(context) ?: return null
        val json = open("stu_credentials") ?: return null
        val o = JSONObject(json)
        val reg = o.optString("registrationNumber").trim().uppercase()
        val pw = o.optString("password")
        if (reg.isEmpty() || pw.isEmpty()) return null
        val creds = Credentials(
            reg, pw, o.optString("semSubId"),
            o.optString("wifiUsername").takeIf { it.isNotEmpty() && !o.isNull("wifiUsername") },
            o.optString("wifiPassword").takeIf { it.isNotEmpty() && !o.isNull("wifiPassword") },
        )
        val email = open("gmail_otp_email_v1")
        val appPassword = open("gmail_otp_app_password_v1")
        val gmail = if (!email.isNullOrEmpty() && !appPassword.isNullOrEmpty()) GmailOtpAccount(email, appPassword) else null
        return Old(creds, gmail, open("gmail_otp_enabled_v1") != "false")
    }

    /** A function that decrypts one flutter_secure_storage value, or null when the old store cannot be opened. */
    private fun opener(context: Context): ((String) -> String?)? {
        val data = context.getSharedPreferences(DATA_PREFS, Context.MODE_PRIVATE)
        val keys = context.getSharedPreferences(KEY_PREFS, Context.MODE_PRIVATE)
        // An install that never stored the algorithms is from the first plugin versions: RSA PKCS1 + AES-CBC.
        val oaep = data.getString(ALG_KEY, null)?.contains("OAEP", ignoreCase = true) == true
        val gcm = data.getString(ALG_STORAGE, null)?.contains("GCM", ignoreCase = true) == true
        val wrapped = keys.getString(if (gcm) AES_KEY_GCM else AES_KEY_CBC, null) ?: return null
        val aes = unwrap(Base64.decode(wrapped, Base64.DEFAULT), context.packageName, oaep) ?: return null
        return { name ->
            data.getString("${PREFIX}_$name", null)?.let { raw ->
                runCatching { decrypt(Base64.decode(raw, Base64.DEFAULT), aes, gcm) }.getOrNull()
            }
        }
    }

    private fun unwrap(wrapped: ByteArray, pkg: String, oaep: Boolean): javax.crypto.SecretKey? = runCatching {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val alias = if (oaep) "$pkg.FlutterSecureStoragePluginKeyOAEP" else "$pkg.FlutterSecureStoragePluginKey"
        val priv = ks.getKey(alias, null) as? PrivateKey ?: return null
        val transform = if (oaep) "RSA/ECB/OAEPPadding" else "RSA/ECB/PKCS1Padding"
        fun cipher(): Cipher = runCatching { Cipher.getInstance(transform, "AndroidKeyStoreBCWorkaround") }.getOrElse { Cipher.getInstance(transform) }
        val c = cipher()
        if (oaep) c.init(Cipher.UNWRAP_MODE, priv, OAEPParameterSpec("SHA-256", "MGF1", MGF1ParameterSpec.SHA1, PSource.PSpecified.DEFAULT))
        else c.init(Cipher.UNWRAP_MODE, priv)
        c.unwrap(wrapped, "AES", Cipher.SECRET_KEY) as javax.crypto.SecretKey
    }.getOrNull()

    private fun decrypt(input: ByteArray, key: javax.crypto.SecretKey, gcm: Boolean): String {
        val ivSize = if (gcm) 12 else 16
        val iv = input.copyOfRange(0, ivSize)
        val body = input.copyOfRange(ivSize, input.size)
        val c = if (gcm) Cipher.getInstance("AES/GCM/NoPadding") else Cipher.getInstance("AES/CBC/PKCS7Padding")
        c.init(Cipher.DECRYPT_MODE, key, if (gcm) GCMParameterSpec(128, iv) else IvParameterSpec(iv))
        return String(c.doFinal(body), Charsets.UTF_8)
    }

    // ------------------------------------------------------------------ carrying it over

    /** The app password goes into this app's own encrypted store, so the very first OTP can already be read. */
    private fun bringGmail(old: Old) {
        val g = old.gmail ?: return
        if (GmailOtpStore.read() != null) return
        GmailOtpStore.save(g)
        GmailOtpStore.setEnabled(old.gmailEnabled)
    }

    /** The uploaded menu: the old app kept the original .xlsx, so it is simply read again. */
    private suspend fun bringMess(context: Context) {
        if (Mess.menu != null || Mess.source != null) return
        val prefs = context.getSharedPreferences("FlutterSharedPreferences", Context.MODE_PRIVATE)
        val src = prefs.getString("flutter.mess_menu_source_v1", null)?.let { runCatching { JSONObject(it) }.getOrNull() }
        val candidates = listOfNotNull(
            src?.optString("path")?.takeIf { it.isNotEmpty() }?.let { File(it) },
            File(context.applicationInfo.dataDir, "app_flutter/mess_menu_source.xlsx"),
        )
        val file = candidates.firstOrNull { it.isFile && it.length() > 0 } ?: return
        Mess.import(file.readBytes(), src?.optString("name")?.takeIf { it.isNotEmpty() } ?: "mess_menu.xlsx")
    }
}
