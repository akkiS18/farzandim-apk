package uz.farzandim.parent.data.local

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import uz.farzandim.parent.data.model.SavedAccount
import uz.farzandim.parent.util.SecurityHelper

private val Context.dataStore by preferencesDataStore(name = "farzandim_parent_prefs")

class SessionManager(private val context: Context) {

    companion object {
        val KEY_SCHOOL_ID = stringPreferencesKey("selected_school_id")
        val KEY_SCHOOL_NAME = stringPreferencesKey("selected_school_name")
        val KEY_TOKEN = stringPreferencesKey("auth_token")
        val KEY_REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        val KEY_USER_ID = intPreferencesKey("user_id")
        val KEY_USER_FIRST_NAME = stringPreferencesKey("user_first_name")
        val KEY_USER_LAST_NAME = stringPreferencesKey("user_last_name")
        val KEY_USER_PASSPORT = stringPreferencesKey("user_passport")
        val KEY_USER_ROLE = stringPreferencesKey("user_role")

        val KEY_SUBDOMAIN = stringPreferencesKey("custom_subdomain")
        val KEY_BASE_URL = stringPreferencesKey("custom_base_url")

        val KEY_PIN_HASH = stringPreferencesKey("user_pin_hash")
        val KEY_BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val KEY_LANGUAGE = stringPreferencesKey("app_language")
        val KEY_AUTO_LOCK_MINUTES = intPreferencesKey("auto_lock_minutes")
        val KEY_LAST_SYNC_TIME = longPreferencesKey("last_sync_time_ms")
        val KEY_PASSWORD_RESET_REQUIRED = booleanPreferencesKey("password_reset_required")
        val KEY_LAST_SEEN_ANNOUNCEMENT_ID = intPreferencesKey("last_seen_announcement_id")
        val KEY_READ_ANNOUNCEMENT_IDS = stringSetPreferencesKey("read_announcement_ids")
        val KEY_SAVED_ACCOUNTS_JSON = stringPreferencesKey("saved_accounts_json")
        val KEY_ACTIVE_ACCOUNT_KEY = stringPreferencesKey("active_account_key")

        // Global Google Parent Identity
        val KEY_GLOBAL_TOKEN = stringPreferencesKey("global_auth_token")
        val KEY_GLOBAL_REFRESH_TOKEN = stringPreferencesKey("global_refresh_token")
        val KEY_GLOBAL_USER_JSON = stringPreferencesKey("global_user_json")
        val KEY_ACTIVE_GLOBAL_CHILD_ID = stringPreferencesKey("active_global_child_id")

        const val DEFAULT_SUBDOMAIN = "test_school"
        val DEFAULT_BASE_URL: String = uz.farzandim.parent.BuildConfig.BASE_URL

        // Origin is only used by the backend to resolve the tenant from the first host label,
        // so the base domain is cosmetic; akademx.uz keeps working on the backend side.
        fun formatOrigin(subdomain: String): String {
            val clean = subdomain.trim().lowercase()
            return "https://$clean.farzandim-edu.uz"
        }

        /**
         * Custom base URLs saved by older builds that must not override the default any more:
         * the old per-school ":6560" URLs and the old default API host (api.akademx.uz).
         * They are ignored (not deleted), so reads fall back to DEFAULT_BASE_URL.
         */
        fun isLegacyBaseUrl(url: String): Boolean {
            val lower = url.trim().lowercase()
            if (lower.contains(".akademx.uz:6560") || lower.contains(".farzandim-edu.uz:6560")) return true
            val host = lower.toHttpUrlOrNull()?.host ?: return false
            return host == "akademx.uz" || host == "api.akademx.uz"
        }

        fun formatBaseUrl(subdomain: String = ""): String {
            return DEFAULT_BASE_URL
        }

        fun formatSubdomainToSchoolName(subdomain: String): String {
            val clean = subdomain.trim()
            if (clean.isBlank()) return "Maktab"
            if (clean.equals("test_school", ignoreCase = true) || clean.equals("test", ignoreCase = true)) {
                return "Test Maktab"
            }
            val parts = clean.split('_', '-').filter { it.isNotBlank() }
            val formattedParts = parts.map { part ->
                if (part.all { it.isDigit() }) part
                else part.replaceFirstChar { if (it.isLowerCase()) it.titlecase(java.util.Locale.ROOT) else it.toString() }
            }
            val combined = formattedParts.joinToString(" ")
            return if (!combined.contains("maktab", ignoreCase = true) &&
                !combined.contains("school", ignoreCase = true) &&
                !combined.contains("litsey", ignoreCase = true) &&
                !combined.contains("gimnaziya", ignoreCase = true)
            ) {
                "$combined Maktabi"
            } else {
                combined
            }
        }

        private const val BASE64_ALPHABET =
            "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"

        fun encodeUtf8ToBase64(text: String): String {
            val bytes = text.toByteArray(Charsets.UTF_8)
            if (bytes.isEmpty()) return ""
            val sb = StringBuilder(((bytes.size + 2) / 3) * 4)
            var i = 0
            while (i < bytes.size) {
                val b0 = bytes[i].toInt() and 0xFF
                val hasB1 = i + 1 < bytes.size
                val hasB2 = i + 2 < bytes.size
                val b1 = if (hasB1) bytes[i + 1].toInt() and 0xFF else 0
                val b2 = if (hasB2) bytes[i + 2].toInt() and 0xFF else 0

                sb.append(BASE64_ALPHABET[b0 ushr 2])
                sb.append(BASE64_ALPHABET[((b0 and 0x03) shl 4) or (b1 ushr 4)])
                sb.append(if (hasB1) BASE64_ALPHABET[((b1 and 0x0F) shl 2) or (b2 ushr 6)] else '=')
                sb.append(if (hasB2) BASE64_ALPHABET[b2 and 0x3F] else '=')
                i += 3
            }
            return sb.toString()
        }

        private fun decodeBase64UrlToUtf8(segment: String): String? {
            if (segment.isBlank()) return null
            val normalized = segment.trim()
                .replace('-', '+')
                .replace('_', '/')
            val paddedLength = ((normalized.length + 3) / 4) * 4
            val padded = normalized.padEnd(paddedLength, '=')

            val lookup = IntArray(128) { -1 }
            for (idx in BASE64_ALPHABET.indices) {
                lookup[BASE64_ALPHABET[idx].code] = idx
            }

            val out = java.io.ByteArrayOutputStream((padded.length / 4) * 3)
            var i = 0
            while (i < padded.length) {
                val c0 = padded[i]
                val c1 = padded[i + 1]
                val c2 = padded[i + 2]
                val c3 = padded[i + 3]
                val v0 = if (c0.code < 128) lookup[c0.code] else -1
                val v1 = if (c1.code < 128) lookup[c1.code] else -1
                if (v0 < 0 || v1 < 0) return null
                val v2 = if (c2 == '=') 0 else if (c2.code < 128) lookup[c2.code] else -1
                val v3 = if (c3 == '=') 0 else if (c3.code < 128) lookup[c3.code] else -1
                if (v2 < 0 || v3 < 0) return null

                out.write((v0 shl 2) or (v1 ushr 4))
                if (c2 != '=') out.write(((v1 and 0x0F) shl 4) or (v2 ushr 2))
                if (c3 != '=') out.write(((v2 and 0x03) shl 6) or v3)
                i += 4
            }
            return out.toByteArray().toString(Charsets.UTF_8)
        }

        fun extractSchoolIdFromJwt(token: String?): String? {
            if (token.isNullOrBlank()) return null
            val payloadSegment = token.split(".").getOrNull(1) ?: return null
            return try {
                val json = decodeBase64UrlToUtf8(payloadSegment) ?: return null
                val map = Gson().fromJson<Map<*, *>>(json, Map::class.java)
                val raw = map?.get("school_id")?.toString()?.trim()
                raw?.takeIf { it.isNotBlank() && it != "null" }
            } catch (_: Exception) {
                null
            }
        }
    }

    val schoolIdFlow: Flow<String?> = context.dataStore.data.map { it[KEY_SCHOOL_ID] }
    val schoolNameFlow: Flow<String?> = context.dataStore.data.map { it[KEY_SCHOOL_NAME] }
    val tokenFlow: Flow<String?> = context.dataStore.data.map { it[KEY_TOKEN] }
    val refreshTokenFlow: Flow<String?> = context.dataStore.data.map { it[KEY_REFRESH_TOKEN] }

    val subdomainFlow: Flow<String> = context.dataStore.data.map {
        it[KEY_SUBDOMAIN] ?: DEFAULT_SUBDOMAIN
    }

    val baseUrlFlow: Flow<String> = context.dataStore.data.map { prefs ->
        val customUrl = prefs[KEY_BASE_URL]
        if (!customUrl.isNullOrBlank() && !isLegacyBaseUrl(customUrl)) {
            customUrl
        } else {
            DEFAULT_BASE_URL
        }
    }

    val userFullNameFlow: Flow<String> = context.dataStore.data.map {
        val first = it[KEY_USER_FIRST_NAME] ?: ""
        val last = it[KEY_USER_LAST_NAME] ?: ""
        "$first $last".trim().ifEmpty { "Ota-ona" }
    }

    val userFirstNameFlow: Flow<String> = context.dataStore.data.map {
        it[KEY_USER_FIRST_NAME]?.trim()?.takeIf { name -> name.isNotEmpty() } ?: "Ota-ona"
    }

    val userPassportFlow: Flow<String?> = context.dataStore.data.map { it[KEY_USER_PASSPORT] }
    val userRoleFlow: Flow<String?> = context.dataStore.data.map { it[KEY_USER_ROLE] }

    val isPinSetFlow: Flow<Boolean> = context.dataStore.data.map {
        !it[KEY_PIN_HASH].isNullOrBlank()
    }

    val biometricEnabledFlow: Flow<Boolean> = context.dataStore.data.map {
        it[KEY_BIOMETRIC_ENABLED] ?: true
    }

    val languageFlow: Flow<String> = context.dataStore.data.map {
        it[KEY_LANGUAGE] ?: "uz"
    }

    val autoLockMinutesFlow: Flow<Int> = context.dataStore.data.map {
        it[KEY_AUTO_LOCK_MINUTES] ?: 5
    }

    val lastSyncTimeFlow: Flow<Long> = context.dataStore.data.map {
        it[KEY_LAST_SYNC_TIME] ?: 0L
    }

    val passwordResetRequiredFlow: Flow<Boolean> = context.dataStore.data.map {
        it[KEY_PASSWORD_RESET_REQUIRED] ?: false
    }

    val globalTokenFlow: Flow<String?> = context.dataStore.data.map { it[KEY_GLOBAL_TOKEN] }
    val activeGlobalChildIdFlow: Flow<String?> = context.dataStore.data.map { it[KEY_ACTIVE_GLOBAL_CHILD_ID] }
    val globalUserFlow: Flow<uz.farzandim.parent.data.model.GlobalUserDto?> = context.dataStore.data.map { prefs ->
        val raw = prefs[KEY_GLOBAL_USER_JSON]
        if (raw.isNullOrBlank()) null
        else try {
            accountsGson.fromJson(raw, uz.farzandim.parent.data.model.GlobalUserDto::class.java)
        } catch (_: Exception) {
            null
        }
    }

    private val accountsGson = Gson()
    private val savedAccountsListType = object : TypeToken<List<SavedAccount>>() {}.type

    private fun parseSavedAccounts(json: String?): List<SavedAccount> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            accountsGson.fromJson<List<SavedAccount>>(json, savedAccountsListType) ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun synthesizeActiveAccount(prefs: Preferences): SavedAccount? {
        val token = prefs[KEY_TOKEN]?.takeIf { it.isNotBlank() } ?: return null
        val userId = prefs[KEY_USER_ID] ?: return null
        val subdomain = prefs[KEY_SUBDOMAIN] ?: DEFAULT_SUBDOMAIN
        val schoolId = prefs[KEY_SCHOOL_ID]?.takeIf { it.isNotBlank() }
            ?: extractSchoolIdFromJwt(token)
            ?: ""
        val key = prefs[KEY_ACTIVE_ACCOUNT_KEY]?.takeIf { it.isNotBlank() }
            ?: SavedAccount.buildKey(subdomain, userId)
        return SavedAccount(
            accountKey = key,
            userId = userId,
            firstName = prefs[KEY_USER_FIRST_NAME] ?: "",
            lastName = prefs[KEY_USER_LAST_NAME] ?: "",
            role = prefs[KEY_USER_ROLE] ?: "PARENT",
            passport = prefs[KEY_USER_PASSPORT],
            schoolId = schoolId,
            schoolName = prefs[KEY_SCHOOL_NAME] ?: formatSubdomainToSchoolName(subdomain),
            subdomain = subdomain,
            token = token,
            refreshToken = prefs[KEY_REFRESH_TOKEN],
            lastSeenAnnouncementId = prefs[KEY_LAST_SEEN_ANNOUNCEMENT_ID] ?: 0
        )
    }

    private fun resolveActiveAccountKey(prefs: Preferences): String? {
        val token = prefs[KEY_TOKEN]
        val userId = prefs[KEY_USER_ID]
        if (token.isNullOrBlank() || userId == null) return null
        val explicitKey = prefs[KEY_ACTIVE_ACCOUNT_KEY]
        if (!explicitKey.isNullOrBlank()) return explicitKey
        val subdomain = prefs[KEY_SUBDOMAIN] ?: DEFAULT_SUBDOMAIN
        return SavedAccount.buildKey(subdomain, userId)
    }

    private fun writeAccountToPrefs(prefs: MutablePreferences, account: SavedAccount) {
        prefs[KEY_ACTIVE_ACCOUNT_KEY] = account.accountKey
        prefs[KEY_TOKEN] = account.token
        if (!account.refreshToken.isNullOrBlank()) {
            prefs[KEY_REFRESH_TOKEN] = account.refreshToken
        } else {
            prefs.remove(KEY_REFRESH_TOKEN)
        }
        prefs[KEY_USER_ID] = account.userId
        prefs[KEY_USER_FIRST_NAME] = account.firstName
        prefs[KEY_USER_LAST_NAME] = account.lastName
        prefs[KEY_USER_ROLE] = account.role
        prefs[KEY_SCHOOL_ID] = account.schoolId
        prefs[KEY_SCHOOL_NAME] = account.schoolName ?: formatSubdomainToSchoolName(account.subdomain)
        prefs[KEY_SUBDOMAIN] = account.subdomain
        if (!account.passport.isNullOrBlank()) {
            prefs[KEY_USER_PASSPORT] = account.passport
        } else {
            prefs.remove(KEY_USER_PASSPORT)
        }
        prefs[KEY_LAST_SEEN_ANNOUNCEMENT_ID] = account.lastSeenAnnouncementId
    }

    val activeAccountKeyFlow: Flow<String?> = context.dataStore.data.map { prefs ->
        resolveActiveAccountKey(prefs)
    }

    val savedAccountsFlow: Flow<List<SavedAccount>> = context.dataStore.data.map { prefs ->
        val stored = parseSavedAccounts(prefs[KEY_SAVED_ACCOUNTS_JSON])
        val active = synthesizeActiveAccount(prefs)
        if (active != null && stored.none { it.accountKey == active.accountKey }) {
            SavedAccount.upsert(stored, active)
        } else {
            stored
        }
    }

    val lastSeenAnnouncementIdFlow: Flow<Int> = context.dataStore.data.map {
        it[KEY_LAST_SEEN_ANNOUNCEMENT_ID] ?: 0
    }

    val readAnnouncementIdsFlow: Flow<Set<Int>> = context.dataStore.data.map { prefs ->
        val activeKey = resolveActiveAccountKey(prefs) ?: "default"
        val prefix = "$activeKey:"
        (prefs[KEY_READ_ANNOUNCEMENT_IDS] ?: emptySet())
            .mapNotNull { entry ->
                if (entry.startsWith(prefix)) entry.removePrefix(prefix).toIntOrNull() else null
            }
            .toSet()
    }

    suspend fun markAnnouncementRead(announcementId: Int) {
        if (announcementId <= 0) return
        context.dataStore.edit { prefs ->
            val activeKey = resolveActiveAccountKey(prefs) ?: "default"
            val current = prefs[KEY_READ_ANNOUNCEMENT_IDS] ?: emptySet()
            val token = "$activeKey:$announcementId"
            if (token !in current) {
                prefs[KEY_READ_ANNOUNCEMENT_IDS] = current + token
            }
        }
    }

    suspend fun setLastSeenAnnouncementId(id: Int) {
        context.dataStore.edit { prefs ->
            val current = prefs[KEY_LAST_SEEN_ANNOUNCEMENT_ID] ?: 0
            if (id > current) {
                prefs[KEY_LAST_SEEN_ANNOUNCEMENT_ID] = id
                val activeKey = resolveActiveAccountKey(prefs)
                if (activeKey != null) {
                    val accounts = parseSavedAccounts(prefs[KEY_SAVED_ACCOUNTS_JSON])
                    val existing = accounts.find { it.accountKey == activeKey }
                    if (existing != null) {
                        val updated = SavedAccount.upsert(accounts, existing.copy(lastSeenAnnouncementId = id))
                        prefs[KEY_SAVED_ACCOUNTS_JSON] = accountsGson.toJson(updated)
                    }
                }
            }
        }
    }

    suspend fun getUserId(): Int? = context.dataStore.data.first()[KEY_USER_ID]

    val userIdFlow: Flow<Int?> = context.dataStore.data.map { it[KEY_USER_ID] }

    suspend fun saveSelectedSchool(schoolId: String, schoolName: String) {
        context.dataStore.edit {
            it[KEY_SCHOOL_ID] = schoolId
            it[KEY_SCHOOL_NAME] = schoolName
        }
    }

    suspend fun saveSubdomain(subdomain: String) {
        val clean = subdomain.trim().lowercase()
        val currentSub = getSubdomain()
        val schoolName = formatSubdomainToSchoolName(clean)
        context.dataStore.edit {
            it[KEY_SUBDOMAIN] = clean
            it[KEY_SCHOOL_NAME] = schoolName
            // If subdomain changed, clear the cached school ID so the new login
            // resolves the correct tenant rather than reusing the old one
            if (clean != currentSub) {
                it.remove(KEY_SCHOOL_ID)
            }
        }
    }

    suspend fun saveBaseUrl(url: String) {
        context.dataStore.edit {
            it[KEY_BASE_URL] = url.trim()
        }
    }

    suspend fun saveTokens(token: String, refreshToken: String?) {
        context.dataStore.edit { prefs ->
            prefs[KEY_TOKEN] = token
            if (refreshToken != null) {
                prefs[KEY_REFRESH_TOKEN] = refreshToken
            }
            val activeKey = resolveActiveAccountKey(prefs)
            if (activeKey != null) {
                val accounts = parseSavedAccounts(prefs[KEY_SAVED_ACCOUNTS_JSON])
                val existing = accounts.find { it.accountKey == activeKey }
                if (existing != null) {
                    val updated = SavedAccount.upsert(
                        accounts,
                        existing.copy(
                            token = token,
                            refreshToken = refreshToken ?: existing.refreshToken
                        )
                    )
                    prefs[KEY_SAVED_ACCOUNTS_JSON] = accountsGson.toJson(updated)
                }
            }
        }
    }

    suspend fun saveAuthenticatedAccount(account: SavedAccount) {
        context.dataStore.edit { prefs ->
            var list = parseSavedAccounts(prefs[KEY_SAVED_ACCOUNTS_JSON])
            // Preserve current active account in list if user had logged in before multi-account upgrade
            val prevActive = synthesizeActiveAccount(prefs)
            if (prevActive != null && list.none { it.accountKey == prevActive.accountKey }) {
                list = SavedAccount.upsert(list, prevActive)
            }
            val existingSameKey = list.find { it.accountKey == account.accountKey }
            val mergedAccount = if (existingSameKey != null && account.lastSeenAnnouncementId == 0) {
                account.copy(lastSeenAnnouncementId = existingSameKey.lastSeenAnnouncementId)
            } else {
                account
            }
            list = SavedAccount.upsert(list, mergedAccount)
            prefs[KEY_SAVED_ACCOUNTS_JSON] = accountsGson.toJson(list)
            writeAccountToPrefs(prefs, mergedAccount)
        }
    }

    suspend fun switchToAccount(accountKey: String): SavedAccount? {
        var switched: SavedAccount? = null
        context.dataStore.edit { prefs ->
            var list = parseSavedAccounts(prefs[KEY_SAVED_ACCOUNTS_JSON])
            val currentActive = synthesizeActiveAccount(prefs)
            if (currentActive != null) {
                list = SavedAccount.upsert(list, currentActive)
            }
            val target = list.find { it.accountKey == accountKey }
            if (target != null) {
                prefs[KEY_SAVED_ACCOUNTS_JSON] = accountsGson.toJson(list)
                writeAccountToPrefs(prefs, target)
                switched = target
            }
        }
        return switched
    }

    suspend fun restoreActiveAccountTenant() {
        context.dataStore.edit { prefs ->
            val list = parseSavedAccounts(prefs[KEY_SAVED_ACCOUNTS_JSON])
            val activeKey = resolveActiveAccountKey(prefs) ?: return@edit
            val active = list.find { it.accountKey == activeKey } ?: return@edit
            prefs[KEY_SUBDOMAIN] = active.subdomain
            prefs[KEY_SCHOOL_ID] = active.schoolId
            prefs[KEY_SCHOOL_NAME] = active.schoolName ?: formatSubdomainToSchoolName(active.subdomain)
        }
    }

    suspend fun removeAccount(accountKey: String): SavedAccount? {
        var remainingActive: SavedAccount? = null
        var clearedAll = false
        context.dataStore.edit { prefs ->
            var list = parseSavedAccounts(prefs[KEY_SAVED_ACCOUNTS_JSON])
            val currentActive = synthesizeActiveAccount(prefs)
            if (currentActive != null && list.none { it.accountKey == currentActive.accountKey }) {
                list = SavedAccount.upsert(list, currentActive)
            }
            val updated = SavedAccount.remove(list, accountKey)
            val activeKey = resolveActiveAccountKey(prefs)
            if (updated.isEmpty()) {
                clearedAll = true
            } else {
                prefs[KEY_SAVED_ACCOUNTS_JSON] = accountsGson.toJson(updated)
                if (activeKey == accountKey) {
                    val next = updated.first()
                    writeAccountToPrefs(prefs, next)
                    remainingActive = next
                } else {
                    remainingActive = updated.find { it.accountKey == activeKey } ?: updated.first()
                }
            }
        }
        if (clearedAll) {
            clearSession()
            return null
        }
        return remainingActive
    }

    suspend fun saveUser(
        id: Int,
        firstName: String,
        lastName: String,
        role: String,
        schoolId: String,
        passport: String?
    ) {
        context.dataStore.edit {
            it[KEY_USER_ID] = id
            it[KEY_USER_FIRST_NAME] = firstName
            it[KEY_USER_LAST_NAME] = lastName
            it[KEY_USER_ROLE] = role
            it[KEY_SCHOOL_ID] = schoolId
            if (passport != null) {
                it[KEY_USER_PASSPORT] = passport
            }
        }
    }

    suspend fun setPin(pin: String) {
        val hash = SecurityHelper.hashPin(pin)
        context.dataStore.edit {
            it[KEY_PIN_HASH] = hash
        }
    }

    suspend fun verifyPin(enteredPin: String): Boolean {
        val hash = context.dataStore.data.first()[KEY_PIN_HASH] ?: return false
        return SecurityHelper.verifyPin(enteredPin, hash)
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.dataStore.edit {
            it[KEY_BIOMETRIC_ENABLED] = enabled
        }
    }

    suspend fun setLanguage(languageCode: String) {
        context.dataStore.edit {
            it[KEY_LANGUAGE] = languageCode
        }
    }

    suspend fun setAutoLockMinutes(minutes: Int) {
        context.dataStore.edit {
            it[KEY_AUTO_LOCK_MINUTES] = minutes
        }
    }

    suspend fun updateLastSyncTime(ts: Long = System.currentTimeMillis()) {
        context.dataStore.edit {
            it[KEY_LAST_SYNC_TIME] = ts
        }
    }

    suspend fun setPasswordResetRequired(required: Boolean) {
        context.dataStore.edit {
            it[KEY_PASSWORD_RESET_REQUIRED] = required
        }
    }

    suspend fun getToken(): String? = context.dataStore.data.first()[KEY_TOKEN]
    suspend fun getRefreshToken(): String? = context.dataStore.data.first()[KEY_REFRESH_TOKEN]
    suspend fun getGlobalToken(): String? = context.dataStore.data.first()[KEY_GLOBAL_TOKEN]
    suspend fun getGlobalRefreshToken(): String? = context.dataStore.data.first()[KEY_GLOBAL_REFRESH_TOKEN]
    suspend fun getActiveGlobalChildId(): String? = context.dataStore.data.first()[KEY_ACTIVE_GLOBAL_CHILD_ID]

    suspend fun saveGlobalSession(
        token: String,
        refreshToken: String?,
        user: uz.farzandim.parent.data.model.GlobalUserDto
    ) {
        context.dataStore.edit { prefs ->
            prefs[KEY_GLOBAL_TOKEN] = token
            if (!refreshToken.isNullOrBlank()) {
                prefs[KEY_GLOBAL_REFRESH_TOKEN] = refreshToken
            } else {
                prefs.remove(KEY_GLOBAL_REFRESH_TOKEN)
            }
            prefs[KEY_GLOBAL_USER_JSON] = accountsGson.toJson(user)
        }
    }

    suspend fun saveGlobalTokens(token: String, refreshToken: String?) {
        context.dataStore.edit { prefs ->
            prefs[KEY_GLOBAL_TOKEN] = token
            if (!refreshToken.isNullOrBlank()) {
                prefs[KEY_GLOBAL_REFRESH_TOKEN] = refreshToken
            }
        }
    }

    suspend fun saveGlobalUser(user: uz.farzandim.parent.data.model.GlobalUserDto) {
        context.dataStore.edit { prefs ->
            prefs[KEY_GLOBAL_USER_JSON] = accountsGson.toJson(user)
        }
    }

    suspend fun setActiveGlobalChildId(childId: String?) {
        context.dataStore.edit { prefs ->
            if (childId.isNullOrBlank()) {
                prefs.remove(KEY_ACTIVE_GLOBAL_CHILD_ID)
            } else {
                prefs[KEY_ACTIVE_GLOBAL_CHILD_ID] = childId
            }
        }
    }

    suspend fun clearGlobalSession() {
        context.dataStore.edit { prefs ->
            prefs.remove(KEY_GLOBAL_TOKEN)
            prefs.remove(KEY_GLOBAL_REFRESH_TOKEN)
            prefs.remove(KEY_GLOBAL_USER_JSON)
            prefs.remove(KEY_ACTIVE_GLOBAL_CHILD_ID)
        }
    }
    suspend fun getSchoolId(): String? = context.dataStore.data.first()[KEY_SCHOOL_ID]
    suspend fun getSchoolName(): String? = context.dataStore.data.first()[KEY_SCHOOL_NAME]
    suspend fun getActiveAccountKey(): String? = resolveActiveAccountKey(context.dataStore.data.first())
    suspend fun getSubdomain(): String = context.dataStore.data.first()[KEY_SUBDOMAIN] ?: DEFAULT_SUBDOMAIN
    suspend fun getBaseUrl(): String {
        val prefs = context.dataStore.data.first()
        val customUrl = prefs[KEY_BASE_URL]
        return if (!customUrl.isNullOrBlank() && !isLegacyBaseUrl(customUrl)) {
            customUrl
        } else {
            DEFAULT_BASE_URL
        }
    }

    suspend fun clearSession() {
        try {
            androidx.work.WorkManager.getInstance(context).cancelUniqueWork("FarzandimParentSyncWorker")
        } catch (_: Exception) {}

        context.dataStore.edit {
            it.remove(KEY_TOKEN)
            it.remove(KEY_REFRESH_TOKEN)
            it.remove(KEY_USER_ID)
            it.remove(KEY_USER_FIRST_NAME)
            it.remove(KEY_USER_LAST_NAME)
            it.remove(KEY_USER_PASSPORT)
            it.remove(KEY_USER_ROLE)
            it.remove(KEY_PIN_HASH)
            it.remove(KEY_BIOMETRIC_ENABLED)
            it.remove(KEY_PASSWORD_RESET_REQUIRED)
            it.remove(KEY_LAST_SEEN_ANNOUNCEMENT_ID)
            it.remove(KEY_READ_ANNOUNCEMENT_IDS)
            it.remove(KEY_SAVED_ACCOUNTS_JSON)
            it.remove(KEY_ACTIVE_ACCOUNT_KEY)
            it.remove(KEY_GLOBAL_TOKEN)
            it.remove(KEY_GLOBAL_REFRESH_TOKEN)
            it.remove(KEY_GLOBAL_USER_JSON)
            it.remove(KEY_ACTIVE_GLOBAL_CHILD_ID)
            // Clear school ID so it doesn't leak to next login on a different school
            it.remove(KEY_SCHOOL_ID)
            if (it[KEY_SUBDOMAIN].equals("public", ignoreCase = true)) {
                it.remove(KEY_SUBDOMAIN)
                it.remove(KEY_SCHOOL_NAME)
            }
            // Keep KEY_SUBDOMAIN and KEY_SCHOOL_NAME for login screen prefill when it was a real school
        }
    }
}
