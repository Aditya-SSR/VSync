package com.minimallabs.vsync.core

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.minimallabs.vsync.bridge.VtopApi
import com.minimallabs.vsync.data.AppJson
import com.minimallabs.vsync.data.Credentials
import com.minimallabs.vsync.data.Prefs
import com.minimallabs.vsync.data.ProfileMeta
import com.minimallabs.vsync.data.SyncStamps
import com.minimallabs.vsync.data.SemesterCache
import com.minimallabs.vsync.data.SemesterInfo
import com.minimallabs.vsync.data.Store
import com.minimallabs.vsync.data.UserData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonObject

class VSyncApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        App.init(this)
    }
}

/** The demo account never contacts VTOP: everything is served from assets/demo. */
object DemoMode {
    const val REG_NO = "25VSYNC"
    const val PASSWORD = "dgklynx"
    const val SEMESTER = "DEMOSEM2526"

    @Volatile var isOn: Boolean = false
        private set
    private var cache: JsonObject? = null

    fun init() { isOn = App.store.sp.getBoolean("is_demo_mode", false) }

    fun set(value: Boolean) {
        isOn = value
        App.store.sp.edit().putBoolean("is_demo_mode", value).apply()
        if (!value) cache = null
    }

    fun isDemoCredentials(username: String, password: String) =
        username.trim().uppercase() == REG_NO && password.trim() == PASSWORD

    val credentials get() = Credentials(REG_NO, PASSWORD, SEMESTER)

    fun dataset(): JsonObject = cache ?: AppJson.parseToJsonElement(
        App.context.assets.open("demo/demo_dataset.json").bufferedReader().use { it.readText() }
    ).jsonObject.also { cache = it }

    fun sectionJson(key: String): JsonElement? = dataset()[key]

    inline fun <reified T> section(key: String): T = AppJson.decodeFromJsonElement(sectionJson(key)!!)

    fun user(): UserData = section("user")
}

/** A saved account as the switcher shows it. */
class ProfileSummary(val id: String, val name: String) {
    val display: String get() = name.ifBlank { id }
    val initials: String
        get() = display.trim().split(' ').filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }.ifEmpty { id.take(2) }
}

/** Process-wide state. Compose reads the `mutableStateOf` fields directly. */
object App {
    lateinit var context: Context
        private set
    lateinit var store: Store
        private set
    val session = VtopSession()
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    var user by mutableStateOf<UserData?>(null)
        private set
    var prefs by mutableStateOf(Prefs())
        private set
    var credentials by mutableStateOf<Credentials?>(null)
        private set

    /** Every account saved on this phone, and which one the whole app is showing. */
    var profiles by mutableStateOf<List<ProfileSummary>>(emptyList())
        private set
    var activeProfileId by mutableStateOf<String?>(null)
        private set

    /** One-line messages for the snackbar host in the shell. */
    val toasts = kotlinx.coroutines.flow.MutableSharedFlow<String>(extraBufferCapacity = 8)
    fun toast(message: String) { toasts.tryEmit(message) }

    fun init(app: Application) {
        context = app
        store = Store(app)
        DemoMode.init()
        store.migrateLegacyIfNeeded()
        prefs = store.loadPrefs()
        Tuning.apply(prefs)
        user = store.loadUser()
        credentials = runCatching { store.loadCredentials() }.getOrNull()
        Semesters.healSelection(credentials?.semSubId)
        syncProfiles()
        rememberName()
    }

    fun updatePrefs(change: (Prefs) -> Prefs) {
        val before = prefs
        prefs = change(prefs)
        store.savePrefs(prefs)
        if (before.lowData != prefs.lowData || before.parallelFetch != prefs.parallelFetch ||
            before.readRetries != prefs.readRetries || before.requestTimeoutSecs != prefs.requestTimeoutSecs
        ) Tuning.apply(prefs)
    }

    // ------------------------------------------------------------------ profiles

    /** Run after the app switched to (or replaced) another account: drop what was loaded for the old one. */
    val switchHooks = mutableListOf<() -> Unit>()

    /** Run after the last account was removed (a full sign-out). */
    val logoutHooks = mutableListOf<() -> Unit>()

    private fun nameOf(u: UserData?): String =
        u?.profile?.studentName.orEmpty().trim().split(' ').filter { it.isNotBlank() }
            .joinToString(" ") { w -> w.lowercase().replaceFirstChar { it.uppercase() } }

    private fun syncProfiles() {
        profiles = store.loadProfileMetas().map { ProfileSummary(it.id, it.name) }
        activeProfileId = store.activeProfileId
    }

    /** Keeps the switcher's name for the active account up to date. */
    private fun rememberName() {
        val id = activeProfileId ?: return
        val n = nameOf(user)
        if (n.isEmpty()) return
        val metas = store.loadProfileMetas()
        if (metas.none { it.id == id && it.name != n }) return
        store.saveProfileMetas(metas.map { if (it.id == id) it.copy(name = n) else it })
        syncProfiles()
    }

    private fun snapshotSyncs() {
        val id = activeProfileId ?: return
        store.writeSyncs(id, SyncStamps(prefs.lastSync, prefs.attendanceLastSync, prefs.marksLastSync, prefs.examScheduleLastSync))
    }

    private fun withStamps(s: SyncStamps?): Prefs = prefs.copy(
        lastSync = s?.lastSync, attendanceLastSync = s?.attendanceLastSync,
        marksLastSync = s?.marksLastSync, examScheduleLastSync = s?.examScheduleLastSync,
    )

    /**
     * Makes [id] the account the app shows, from what is saved on the phone. It never talks to
     * VTOP. False (and nothing changes) when that account has no saved data to show.
     */
    private fun load(id: String): Boolean {
        val previous = store.activeProfileId
        store.setActiveProfile(id)
        val u = store.loadUser()
        val c = runCatching { store.loadCredentials() }.getOrNull()
        if (u == null || c == null) {
            store.setActiveProfile(previous)
            return false
        }
        user = u
        credentials = c
        prefs = withStamps(store.readSyncs(id)).also { store.savePrefs(it) }
        DemoMode.set(id == DemoMode.REG_NO)
        Semesters.healSelection(c.semSubId)
        syncProfiles()
        return true
    }

    /** Switches to another saved account: its data, its login, its semester. Never calls VTOP. */
    fun switchProfile(id: String): Boolean {
        val target = id.trim().uppercase()
        if (target == activeProfileId) return true
        if (store.loadProfileMetas().none { it.id == target }) return false
        snapshotSyncs()
        val previous = store.activeProfileId
        if (!load(target)) {
            toast("That account has no saved data. Add it again to use it.")
            if (previous != null) store.setActiveProfile(previous)
            return false
        }
        session.resetClient() // the next VTOP call signs in as this account
        switchHooks.forEach { runCatching { it() } }
        return true
    }

    /**
     * Saves [newUser] and [newCredentials] as an account and makes it the active one (a new
     * account, or the same one signing in again). The VTOP session is left alone: the caller has
     * just signed in with exactly these credentials, and another login could mean another OTP.
     */
    fun addProfile(newUser: UserData, newCredentials: Credentials) {
        val id = newCredentials.registrationNumber.trim().uppercase()
        val previous = activeProfileId
        if (previous != null && previous != id) snapshotSyncs()
        store.migrateLegacyIfNeeded()
        store.setActiveProfile(id)
        if (previous == null) store.adoptScratch(id)
        val metas = store.loadProfileMetas()
        val meta = ProfileMeta(id, nameOf(newUser))
        store.saveProfileMetas(if (metas.any { it.id == id }) metas.map { if (it.id == id) meta else it } else metas + meta)
        user = newUser
        store.saveUser(newUser)
        credentials = newCredentials
        store.saveCredentials(newCredentials)
        if (previous != null && previous != id) prefs = withStamps(store.readSyncs(id)).also { store.savePrefs(it) }
        if (DemoMode.isOn && id != DemoMode.REG_NO) DemoMode.set(false)
        syncProfiles()
        if (previous != null && previous != id) switchHooks.forEach { runCatching { it() } }
    }

    /** First sign-in on this phone (and the demo account); the same as adding an account. */
    fun login(newUser: UserData, newCredentials: Credentials) = addProfile(newUser, newCredentials)

    /**
     * The active account changed registration number: its saved data and login are replaced by
     * the new account's (the caller has already fetched [newUser] with [newCredentials]).
     */
    fun replaceActiveProfile(newUser: UserData, newCredentials: Credentials) {
        val old = activeProfileId ?: return addProfile(newUser, newCredentials)
        val id = newCredentials.registrationNumber.trim().uppercase()
        if (id == old) {
            user = newUser; store.saveUser(newUser)
            credentials = newCredentials; store.saveCredentials(newCredentials)
            rememberName()
            return
        }
        val metas = store.loadProfileMetas()
        store.deleteProfile(old)
        store.setActiveProfile(id)
        val meta = ProfileMeta(id, nameOf(newUser))
        store.saveProfileMetas(metas.map { if (it.id == old) meta else it }.distinctBy { it.id })
        user = newUser; store.saveUser(newUser)
        credentials = newCredentials; store.saveCredentials(newCredentials)
        prefs = withStamps(null).also { store.savePrefs(it) }
        if (DemoMode.isOn && id != DemoMode.REG_NO) DemoMode.set(false)
        syncProfiles()
        switchHooks.forEach { runCatching { it() } }
    }

    /** Removes an account's saved data and login from this phone. The last one removed signs out. */
    fun removeProfile(id: String) {
        val target = id.trim().uppercase()
        val remaining = store.loadProfileMetas().filter { it.id != target }
        val wasActive = target == activeProfileId
        store.deleteProfile(target)
        store.saveProfileMetas(remaining)
        if (!wasActive) { syncProfiles(); return }
        // The active one is gone: show another saved account, or sign out.
        for (next in remaining) {
            if (load(next.id)) {
                session.resetClient()
                switchHooks.forEach { runCatching { it() } }
                return
            }
        }
        signOutAll()
    }

    private fun signOutAll() {
        user = null
        credentials = null
        store.setActiveProfile(null)
        store.dropScratch()
        DemoMode.set(false)
        session.resetClient()
        syncProfiles()
        logoutHooks.forEach { runCatching { it() } }
    }

    fun updateUser(updated: UserData) {
        user = updated
        store.saveUser(updated)
        rememberName()
    }

    fun updateCredentials(c: Credentials) {
        credentials = c
        store.saveCredentials(c)
    }

    /** Log out of the account being shown: only it is removed; with no other account left, this signs out. */
    fun logout() {
        val id = activeProfileId
        if (id == null) signOutAll() else removeProfile(id)
    }

    /** Runs a VTOP call with the saved login, re-logging in once on an expired session. */
    suspend fun <T> vtop(maxRetries: Int = 2, operation: suspend (VtopApi) -> T): T {
        if (DemoMode.isOn) throw DemoModeException()
        val c = credentials
            ?: throw UserMessage("Your saved login could not be read. Please log out and log in again.")
        return session.execute(c.registrationNumber, c.password, maxRetries, operation)
    }

    val semesterId: String get() = credentials?.semSubId ?: ""
}

/** The saved semester list and the selected one (port of `AuthLocalRepository`). */
object Semesters {
    fun all(): List<SemesterInfo> = App.store.loadSemesters().map { SemesterInfo(it.semesterId, it.semesterName) }

    fun rowsFor(semesters: List<SemesterInfo>, selectedId: String?, updatedAt: Long) =
        semesters.map { SemesterCache(it.id, it.name, it.id == selectedId, updatedAt) }

    /** A list refresh must carry the selection over (it used to be wiped). */
    fun save(semesters: List<SemesterInfo>) {
        val selectedId = App.store.loadSemesters().firstOrNull { it.isSelected }?.semesterId
        App.store.saveSemesterRows(rowsFor(semesters, selectedId, System.currentTimeMillis()))
    }

    fun select(semesterId: String) {
        App.store.saveSemesterRows(App.store.loadSemesters().map { it.copy(isSelected = it.semesterId == semesterId) })
    }

    fun selected(): SemesterInfo? =
        App.store.loadSemesters().firstOrNull { it.isSelected }?.let { SemesterInfo(it.semesterId, it.semesterName) }
            ?: healSelection(App.credentials?.semSubId)

    /** Restores a lost selection from the login's semester id. */
    fun healSelection(semesterId: String?): SemesterInfo? {
        val rows = App.store.loadSemesters()
        rows.firstOrNull { it.isSelected }?.let { return SemesterInfo(it.semesterId, it.semesterName) }
        if (semesterId.isNullOrEmpty()) return null
        val match = rows.firstOrNull { it.semesterId == semesterId } ?: return null
        App.store.saveSemesterRows(rows.map { it.copy(isSelected = it.semesterId == semesterId) })
        return SemesterInfo(match.semesterId, match.semesterName)
    }
}
