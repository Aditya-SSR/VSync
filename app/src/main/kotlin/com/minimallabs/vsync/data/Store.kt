package com.minimallabs.vsync.data

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Same switches as the Flutter `UserPreferences` entity, same defaults. */
@Serializable
data class Prefs(
    val isTimetableNotificationsEnabled: Boolean = true,
    val isExamScheduleNotificationEnabled: Boolean = true,
    val timetableNotificationDelay: Int = 10,
    val examScheduleNotificationDelay: Int = 60,
    val isPrivacyEnabled: Boolean = true,
    val isDarkModeEnabled: Boolean = true,
    val hasUserChosenTheme: Boolean = false,
    val isAmoledEnabled: Boolean = false,
    /** Dark mode on pure black (OLED). A new key, so an old saved "amoled" value does not carry over: off by default. */
    val pureBlack: Boolean = false,
    val bypassWeekendOutingRestriction: Boolean = false,
    /** Palette key (see `AccentThemes`): "pixel" is Auto (Rose in light mode, Cobalt in dark). Old values fall back to it. */
    val appTheme: String = "pixel",
    /** Interface style: "pixel" (Material, default) or "dot" (monochrome, dot-matrix inspired). */
    val uiStyle: String = "pixel",
    /** The one-time "Choose your style" screen has been answered (false for everyone until they continue past it). */
    val styleAsked: Boolean = false,
    /** Body face of the Dot style: "roboto", "jetbrains" or "geist". */
    val dotFont: String = "geist",
    val fontScale: Double = 1.2,
    val lastSync: Long? = null,
    val attendanceLastSync: Long? = null,
    val marksLastSync: Long? = null,
    val examScheduleLastSync: Long? = null,
    val isFirstLaunch: Boolean = true,
    val hideGrades: Boolean = false,
    val hideDigitalAssignments: Boolean = false,
    val hideOuting: Boolean = false,
    val hideFacultyInfo: Boolean = false,
    val hideOpenVtop: Boolean = false,
    val hideAcademicCalendar: Boolean = false,
    val hideBiometric: Boolean = false,
    @Deprecated("The grid is the only Academics layout now; kept so saved settings still load.")
    val academicsListView: Boolean = false,
    val hideCalendarCountdowns: Boolean = false,
    val liquidGlassNavbar: Boolean = true,
    val classStackEnabled: Boolean = false,
    /** Liquid glass throughout the app (Appearance). */
    val liquidGlass: Boolean = true,
    val followSystemTheme: Boolean = false, // retired: the app is Dark or Light only
    val onboardingSeen: Boolean = false,
    /** The Pixel onboarding (look + feature switches) has been shown. */
    val setupSeen: Boolean = false,
    /** For You: a swipeable card for each of today's classes. */
    @Deprecated("Always shown now; kept so saved settings still load.")
    val classSlider: Boolean = true,
    /** For You: the countdown cards (off until asked for). */
    val showCountdowns: Boolean = false,
    /** For You: the mess menu. */
    @Deprecated("Always shown now; kept so saved settings still load.")
    val showMess: Boolean = true,
    val appIcon: String = "default",
    /** Technical: a lighter refresh (no grade history, no calendar, pages one by one, more patience on a weak link). */
    val lowData: Boolean = false,
    /** Technical: load attendance, timetable, exams and marks at the same time. */
    val parallelFetch: Boolean = true,
    /** Technical: extra tries for a read after a dropped connection or a gateway error (0-3). */
    val readRetries: Int = 1,
    /** Technical: how long one request may take before it is given up on, in seconds. */
    val requestTimeoutSecs: Int = 45,
)

@Serializable
private data class CacheRow(val payload: String, val updatedAt: Long)

/** One saved VTOP account: its registration number (the id, upper case) and the name last seen for it. */
@Serializable
data class ProfileMeta(val id: String, val name: String = "")

/** The "last synced" stamps that belong to ONE account (the rest of [Prefs] is shared by all). */
@Serializable
data class SyncStamps(
    val lastSync: Long? = null,
    val attendanceLastSync: Long? = null,
    val marksLastSync: Long? = null,
    val examScheduleLastSync: Long? = null,
)

/**
 * On-device storage. Plain JSON files replace ObjectBox:
 *   user.json        the student's saved data
 *   semesters.json   the semester list + which one is selected
 *   cache/<key>      keyed payloads with a timestamp (calendar, capstone, ...)
 * Preferences live in SharedPreferences; credentials are AES-GCM encrypted
 * with a key held in the Android Keystore.
 */
class Store(private val context: Context) {
    private val dir: File = context.filesDir
    val sp: SharedPreferences = context.getSharedPreferences("vsync", Context.MODE_PRIVATE)
    private val secure: SharedPreferences = context.getSharedPreferences("vsync_secure", Context.MODE_PRIVATE)

    // ---- profiles: where each account's data lives ----
    // Layout: files/profiles/<REGNO>/{user.json, semesters.json, sync.json, cache/}. Shared things
    // (preferences, the mess menu, the dock, countdowns) stay where they were. Until the one-time
    // migration has run ("legacy mode") everything still uses the old single-account paths.
    private val legacyMode: Boolean get() = !sp.contains(PROFILES_KEY)

    /** The account whose data every load/save below reads and writes (null: nobody is signed in). */
    var activeProfileId: String? = sp.getString(ACTIVE_KEY, null)
        private set

    private fun safe(id: String) = id.replace(Regex("[^A-Za-z0-9_-]"), "_")
    private fun profileRoot(id: String) = File(dir, "profiles/${safe(id)}")
    private fun scratchDir() = File(dir, "profiles/_none")
    private fun credKey(id: String) = "stu_credentials_${safe(id)}"

    private fun dataDir(): File = when {
        legacyMode -> dir
        activeProfileId != null -> profileRoot(activeProfileId!!).apply { mkdirs() }
        else -> scratchDir().apply { mkdirs() } // sign-in in progress: adopted by the new profile
    }

    private fun readAt(base: File, name: String): String? = File(base, name).takeIf { it.exists() }?.readText()
    private fun writeAt(base: File, name: String, text: String) {
        val tmp = File(base, "$name.tmp")
        tmp.writeText(text)
        val target = File(base, name)
        if (!tmp.renameTo(target)) { target.writeText(text); tmp.delete() }
    }

    fun loadProfileMetas(): List<ProfileMeta> =
        sp.getString(PROFILES_KEY, null)?.let { runCatching { AppJson.decodeFromString<List<ProfileMeta>>(it) }.getOrNull() } ?: emptyList()

    fun saveProfileMetas(list: List<ProfileMeta>) { sp.edit().putString(PROFILES_KEY, AppJson.encodeToString(list)).apply() }

    fun setActiveProfile(id: String?) {
        activeProfileId = id
        sp.edit().putString(ACTIVE_KEY, id).apply()
        if (id != null) profileRoot(id).mkdirs()
    }

    /** Moves the semesters saved while signing in (no profile existed yet) into [id]'s folder. */
    fun adoptScratch(id: String) {
        val scratch = scratchDir()
        if (!scratch.exists()) return
        runCatching {
            val target = profileRoot(id).apply { mkdirs() }
            val from = File(scratch, "semesters.json")
            if (from.exists() && !File(target, "semesters.json").exists()) from.renameTo(File(target, "semesters.json"))
            scratch.deleteRecursively()
        }
    }

    fun dropScratch() { runCatching { scratchDir().deleteRecursively() } }

    fun hasProfileData(id: String): Boolean = File(profileRoot(id), "user.json").exists() && loadCredentialsFor(id) != null

    /** Deletes an account's saved data and login from this phone. */
    fun deleteProfile(id: String) {
        runCatching { profileRoot(id).deleteRecursively() }
        secureWrite(credKey(id), null)
    }

    fun readSyncs(id: String): SyncStamps? =
        readAt(profileRoot(id), "sync.json")?.let { runCatching { AppJson.decodeFromString<SyncStamps>(it) }.getOrNull() }

    fun writeSyncs(id: String, s: SyncStamps) {
        runCatching { writeAt(profileRoot(id).apply { mkdirs() }, "sync.json", AppJson.encodeToString(s)) }
    }

    fun loadCredentialsFor(id: String): Credentials? =
        secureRead(credKey(id))?.let { runCatching { AppJson.decodeFromString<Credentials>(it) }.getOrNull() }

    /**
     * One time: the single account saved before profiles existed becomes the first profile. The
     * files are MOVED (not rewritten) and the old login is removed only after the new copy reads
     * back; if anything fails the app simply stays in legacy mode and works as before.
     */
    fun migrateLegacyIfNeeded() {
        if (!legacyMode) return
        runCatching {
            val legacyCredRaw = secureRead("stu_credentials")
            val legacyCred = legacyCredRaw?.let { runCatching { AppJson.decodeFromString<Credentials>(it) }.getOrNull() }
            val legacyUserFile = File(dir, "user.json")
            val legacyUser = readAt(dir, "user.json")?.let { runCatching { AppJson.decodeFromString<UserData>(it) }.getOrNull() }
            if (legacyCred == null && !legacyUserFile.exists()) {
                sp.edit().putString(PROFILES_KEY, "[]").apply()
                return
            }
            val id = (legacyCred?.registrationNumber ?: legacyUser?.profile?.registrationNumber ?: "ACCOUNT").trim().uppercase()
            val target = profileRoot(id).apply { mkdirs() }
            fun move(name: String): Boolean {
                val src = File(dir, name)
                if (!src.exists()) return true
                val dst = File(target, name)
                if (dst.exists()) return true
                if (src.renameTo(dst)) return true
                val copied = if (src.isDirectory) src.copyRecursively(dst, overwrite = false) else runCatching { src.copyTo(dst); true }.getOrDefault(false)
                if (copied) { src.deleteRecursively(); return true }
                return false
            }
            val moved = move("user.json") && move("semesters.json") && move("cache")
            if (!moved) return // stay in legacy mode: nothing was lost, nothing changes
            if (legacyCredRaw != null) {
                secureWrite(credKey(id), legacyCredRaw)
                if (secureRead(credKey(id)) == legacyCredRaw) secureWrite("stu_credentials", null)
            }
            val name = legacyUser?.profile?.studentName?.trim().orEmpty()
            sp.edit()
                .putString(PROFILES_KEY, AppJson.encodeToString(listOf(ProfileMeta(id, name))))
                .putString(ACTIVE_KEY, id)
                .apply()
            activeProfileId = id
        }
    }

    // ---- user ----
    fun loadUser(): UserData? = readAt(dataDir(), "user.json")?.let { runCatching { AppJson.decodeFromString<UserData>(it) }.getOrNull() }
    fun saveUser(user: UserData) = writeAt(dataDir(), "user.json", AppJson.encodeToString(user))
    fun clearUser() { File(dataDir(), "user.json").delete() }

    // ---- semesters ----
    fun loadSemesters(): List<SemesterCache> =
        readAt(dataDir(), "semesters.json")?.let { runCatching { AppJson.decodeFromString<List<SemesterCache>>(it) }.getOrNull() } ?: emptyList()
    fun saveSemesterRows(rows: List<SemesterCache>) = writeAt(dataDir(), "semesters.json", AppJson.encodeToString(rows))
    fun clearSemesters() { File(dataDir(), "semesters.json").delete() }

    // ---- keyed cache (per account) ----
    private fun cacheDir() = File(dataDir(), "cache").apply { mkdirs() }
    private fun cacheFile(key: String) = File(cacheDir(), key.replace(Regex("[^A-Za-z0-9_.-]"), "_") + ".json")
    fun cachePut(key: String, payload: String, now: Long = System.currentTimeMillis()) {
        cacheFile(key).writeText(AppJson.encodeToString(CacheRow(payload, now)))
    }
    fun cacheGet(key: String): Pair<String, Long>? = runCatching {
        val f = cacheFile(key)
        if (!f.exists()) null else AppJson.decodeFromString<CacheRow>(f.readText()).let { it.payload to it.updatedAt }
    }.getOrNull()
    fun cacheRemove(key: String) { cacheFile(key).delete() }
    fun cacheClear() { cacheDir().listFiles()?.forEach { it.delete() } }

    // ---- preferences ----
    fun loadPrefs(): Prefs = sp.getString("prefs", null)?.let { runCatching { AppJson.decodeFromString<Prefs>(it) }.getOrNull() } ?: Prefs()
    fun savePrefs(p: Prefs) = sp.edit().putString("prefs", AppJson.encodeToString(p)).apply()

    // ---- secure strings ----
    fun secureWrite(key: String, value: String?) {
        if (value == null) { secure.edit().remove(key).apply(); return }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val out = cipher.iv + cipher.doFinal(value.toByteArray())
        secure.edit().putString(key, Base64.encodeToString(out, Base64.NO_WRAP)).apply()
    }

    fun secureRead(key: String): String? = runCatching {
        val raw = Base64.decode(secure.getString(key, null) ?: return null, Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, raw, 0, 12))
        String(cipher.doFinal(raw, 12, raw.size - 12))
    }.getOrNull()

    private fun secretKey(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build()
        )
        return gen.generateKey()
    }

    private fun credKeyNow(): String? = if (legacyMode) "stu_credentials" else activeProfileId?.let { credKey(it) }
    fun loadCredentials(): Credentials? =
        credKeyNow()?.let { k -> secureRead(k)?.let { runCatching { AppJson.decodeFromString<Credentials>(it) }.getOrNull() } }
    fun saveCredentials(c: Credentials?) { credKeyNow()?.let { secureWrite(it, c?.let { v -> AppJson.encodeToString(v) }) } }

    // ---- files ----
    fun readFile(name: String): String? = File(dir, name).takeIf { it.exists() }?.readText()
    fun writeFile(name: String, text: String) {
        val tmp = File(dir, "$name.tmp")
        tmp.writeText(text)
        val target = File(dir, name)
        if (!tmp.renameTo(target)) { target.writeText(text); tmp.delete() }
    }
    fun deleteFile(name: String) { File(dir, name).delete() }
    fun file(name: String) = File(dir, name)

    private companion object {
        const val KEY_ALIAS = "vsync_secure_v1"
        const val PROFILES_KEY = "profiles_v1"
        const val ACTIVE_KEY = "active_profile_v1"
    }
}
