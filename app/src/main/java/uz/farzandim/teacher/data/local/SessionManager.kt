package uz.farzandim.teacher.data.local

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import uz.farzandim.teacher.util.SecurityHelper

private val Context.dataStore by preferencesDataStore(name = "farzandim_teacher_prefs")

class SessionManager(private val context: Context) {

    companion object {
        val KEY_SCHOOL_ID = stringPreferencesKey("selected_school_id")
        val KEY_SCHOOL_NAME = stringPreferencesKey("selected_school_name")
        val KEY_TOKEN = stringPreferencesKey("auth_token")
        val KEY_REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        val KEY_USER_ID = intPreferencesKey("user_id")
        val KEY_USER_FIRST_NAME = stringPreferencesKey("user_first_name")
        val KEY_USER_LAST_NAME = stringPreferencesKey("user_last_name")
        val KEY_USER_ROLE = stringPreferencesKey("user_role")
        val KEY_USER_PHONE = stringPreferencesKey("user_phone")
        val KEY_PASSWORD_RESET_REQUIRED = booleanPreferencesKey("password_reset_required")
        val KEY_RECENT_SCHOOL_IDS = stringPreferencesKey("recent_school_ids")
        val KEY_DAILY_REMINDER_ENABLED = booleanPreferencesKey("daily_reminder_enabled")
        val KEY_WIFI_ONLY_IMAGES = booleanPreferencesKey("wifi_only_images")
        val KEY_READ_COMMENT_KEYS = stringSetPreferencesKey("read_comment_keys")

        val KEY_SUBDOMAIN = stringPreferencesKey("custom_subdomain")
        val KEY_BASE_URL = stringPreferencesKey("custom_base_url")

        val KEY_PIN_HASH = stringPreferencesKey("user_pin_hash")
        val KEY_BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val KEY_LAST_SYNCED_AT = longPreferencesKey("last_synced_at")

        const val DEFAULT_SUBDOMAIN = "test_school"
        val DEFAULT_BASE_URL: String = uz.farzandim.teacher.BuildConfig.BASE_URL

        fun formatOrigin(subdomain: String): String {
            val clean = subdomain.trim().lowercase()
            return "https://$clean.farzandim-edu.uz"
        }

        fun isLegacyBaseUrl(url: String): Boolean {
            val lower = url.trim().lowercase()
            if (lower.contains(".akademx.uz:6560") || lower.contains(".farzandim-edu.uz:6560")) return true
            val host = lower.toHttpUrlOrNull()?.host ?: return false
            return host == "akademx.uz" || host == "api.akademx.uz"
        }

        fun formatBaseUrl(subdomain: String = ""): String = DEFAULT_BASE_URL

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
    }

    val schoolIdFlow: Flow<String?> = context.dataStore.data.map { it[KEY_SCHOOL_ID] }
    val schoolNameFlow: Flow<String?> = context.dataStore.data.map { it[KEY_SCHOOL_NAME] }
    val tokenFlow: Flow<String?> = context.dataStore.data.map { it[KEY_TOKEN] }

    val subdomainFlow: Flow<String> = context.dataStore.data.map {
        it[KEY_SUBDOMAIN] ?: DEFAULT_SUBDOMAIN
    }

    val baseUrlFlow: Flow<String> = context.dataStore.data.map { prefs ->
        val customUrl = prefs[KEY_BASE_URL]
        if (!customUrl.isNullOrBlank() && !isLegacyBaseUrl(customUrl)) customUrl else DEFAULT_BASE_URL
    }

    val userFullNameFlow: Flow<String> = context.dataStore.data.map {
        val first = it[KEY_USER_FIRST_NAME] ?: ""
        val last = it[KEY_USER_LAST_NAME] ?: ""
        "$first $last".trim().ifEmpty { "O'qituvchi" }
    }

    val userFirstNameFlow: Flow<String> = context.dataStore.data.map {
        it[KEY_USER_FIRST_NAME]?.ifBlank { null } ?: "O'qituvchi"
    }

    val userLastNameFlow: Flow<String> = context.dataStore.data.map {
        it[KEY_USER_LAST_NAME] ?: ""
    }

    val userIdFlow: Flow<Int> = context.dataStore.data.map { it[KEY_USER_ID] ?: 0 }
    val userRoleFlow: Flow<String> = context.dataStore.data.map { it[KEY_USER_ROLE] ?: "SUBJECT_TEACHER" }
    val userPhoneFlow: Flow<String?> = context.dataStore.data.map { it[KEY_USER_PHONE] }
    val passwordResetRequiredFlow: Flow<Boolean> = context.dataStore.data.map { it[KEY_PASSWORD_RESET_REQUIRED] ?: false }

    val recentSchoolIdsFlow: Flow<List<String>> = context.dataStore.data.map { prefs ->
        prefs[KEY_RECENT_SCHOOL_IDS]?.split(',')?.filter { it.isNotBlank() } ?: emptyList()
    }

    val dailyReminderEnabledFlow: Flow<Boolean> = context.dataStore.data.map { it[KEY_DAILY_REMINDER_ENABLED] ?: true }
    val wifiOnlyImagesFlow: Flow<Boolean> = context.dataStore.data.map { it[KEY_WIFI_ONLY_IMAGES] ?: false }
    val readCommentKeysFlow: Flow<Set<String>> = context.dataStore.data.map { it[KEY_READ_COMMENT_KEYS] ?: emptySet() }

    val isPinSetFlow: Flow<Boolean> = context.dataStore.data.map {
        !it[KEY_PIN_HASH].isNullOrBlank()
    }

    val biometricEnabledFlow: Flow<Boolean> = context.dataStore.data.map {
        it[KEY_BIOMETRIC_ENABLED] ?: false
    }

    val lastSyncedAtFlow: Flow<Long?> = context.dataStore.data.map {
        it[KEY_LAST_SYNCED_AT]
    }

    suspend fun saveLastSyncedAt(timestamp: Long) {
        context.dataStore.edit { it[KEY_LAST_SYNCED_AT] = timestamp }
    }

    suspend fun getLastSyncedAt(): Long? = context.dataStore.data.first()[KEY_LAST_SYNCED_AT]

    suspend fun saveSelectedSchool(schoolId: String, schoolName: String) {
        context.dataStore.edit {
            it[KEY_SCHOOL_ID] = schoolId
            it[KEY_SCHOOL_NAME] = schoolName
        }
        recordRecentSchool(schoolId)
    }

    suspend fun recordRecentSchool(schoolId: String) {
        if (schoolId.isBlank()) return
        context.dataStore.edit { prefs ->
            val current = prefs[KEY_RECENT_SCHOOL_IDS]?.split(',')?.filter { it.isNotBlank() } ?: emptyList()
            val updated = (listOf(schoolId) + current.filterNot { it == schoolId }).take(3)
            prefs[KEY_RECENT_SCHOOL_IDS] = updated.joinToString(",")
        }
    }

    suspend fun saveSubdomain(subdomain: String) {
        val clean = subdomain.trim().lowercase()
        val currentSub = getSubdomain()
        context.dataStore.edit {
            it[KEY_SUBDOMAIN] = clean
            it[KEY_BASE_URL] = DEFAULT_BASE_URL
            it[KEY_SCHOOL_NAME] = formatSubdomainToSchoolName(clean)
            if (clean != currentSub) {
                it.remove(KEY_SCHOOL_ID)
            }
        }
    }

    suspend fun getSubdomain(): String = context.dataStore.data.first()[KEY_SUBDOMAIN] ?: DEFAULT_SUBDOMAIN
    suspend fun getSchoolName(): String? = context.dataStore.data.first()[KEY_SCHOOL_NAME]

    suspend fun saveAuth(
        token: String,
        refreshToken: String?,
        userId: Int,
        firstName: String,
        lastName: String,
        role: String,
        schoolId: String? = null,
        phone: String? = null,
        passwordResetRequired: Boolean = false
    ) {
        context.dataStore.edit {
            it[KEY_TOKEN] = token
            refreshToken?.let { rt -> it[KEY_REFRESH_TOKEN] = rt }
            it[KEY_USER_ID] = userId
            it[KEY_USER_FIRST_NAME] = firstName
            it[KEY_USER_LAST_NAME] = lastName
            it[KEY_USER_ROLE] = role
            if (!phone.isNullOrBlank()) it[KEY_USER_PHONE] = phone
            it[KEY_PASSWORD_RESET_REQUIRED] = passwordResetRequired
            schoolId?.let { sid -> it[KEY_SCHOOL_ID] = sid }
        }
    }

    suspend fun clearPasswordResetRequired() {
        context.dataStore.edit { it[KEY_PASSWORD_RESET_REQUIRED] = false }
    }

    suspend fun updateUserNameAndPhone(firstName: String, lastName: String, phone: String?) {
        context.dataStore.edit {
            it[KEY_USER_FIRST_NAME] = firstName
            it[KEY_USER_LAST_NAME] = lastName
            if (!phone.isNullOrBlank()) {
                it[KEY_USER_PHONE] = phone
            }
        }
    }

    suspend fun setDailyReminderEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_DAILY_REMINDER_ENABLED] = enabled }
    }

    suspend fun setWifiOnlyImages(enabled: Boolean) {
        context.dataStore.edit { it[KEY_WIFI_ONLY_IMAGES] = enabled }
    }

    suspend fun markCommentThreadRead(key: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[KEY_READ_COMMENT_KEYS] ?: emptySet()
            prefs[KEY_READ_COMMENT_KEYS] = current + key
        }
    }

    suspend fun clearAuth() {
        try {
            androidx.work.WorkManager.getInstance(context).cancelUniqueWork("GRADE_SYNC_WORK_IMMEDIATE")
            androidx.work.WorkManager.getInstance(context).cancelUniqueWork("GRADE_SYNC_WORK_PERIODIC")
        } catch (e: Exception) {
            android.util.Log.e("SessionManager", "Failed to cancel work manager jobs", e)
        }

        try {
            context.dataStore.edit {
                it.remove(KEY_TOKEN)
                it.remove(KEY_REFRESH_TOKEN)
                it.remove(KEY_USER_ID)
                it.remove(KEY_USER_FIRST_NAME)
                it.remove(KEY_USER_LAST_NAME)
                it.remove(KEY_USER_ROLE)
                it.remove(KEY_USER_PHONE)
                it.remove(KEY_PASSWORD_RESET_REQUIRED)
                it.remove(KEY_PIN_HASH)
                it.remove(KEY_BIOMETRIC_ENABLED)
                it.remove(KEY_SCHOOL_ID)
            }
        } catch (e: Exception) {
            android.util.Log.e("SessionManager", "Failed to clear dataStore prefs", e)
        }
    }

    suspend fun savePin(pin: String) {
        val hash = SecurityHelper.hashPin(pin)
        context.dataStore.edit { it[KEY_PIN_HASH] = hash }
    }

    suspend fun verifyPin(pin: String): Boolean {
        val storedHash = context.dataStore.data.first()[KEY_PIN_HASH]
        return SecurityHelper.verifyPin(pin, storedHash)
    }

    suspend fun isPinSet(): Boolean {
        val storedHash = context.dataStore.data.first()[KEY_PIN_HASH]
        return !storedHash.isNullOrBlank()
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun isBiometricEnabled(): Boolean =
        context.dataStore.data.first()[KEY_BIOMETRIC_ENABLED] ?: false

    suspend fun getSchoolId(): String? = context.dataStore.data.first()[KEY_SCHOOL_ID]
    suspend fun getToken(): String? = context.dataStore.data.first()[KEY_TOKEN]
    suspend fun getRefreshToken(): String? = context.dataStore.data.first()[KEY_REFRESH_TOKEN]

    suspend fun saveTokens(token: String, refreshToken: String?) {
        context.dataStore.edit {
            it[KEY_TOKEN] = token
            if (refreshToken != null) {
                it[KEY_REFRESH_TOKEN] = refreshToken
            }
        }
    }

    suspend fun getBaseUrl(): String {
        val prefs = context.dataStore.data.first()
        val customUrl = prefs[KEY_BASE_URL]
        if (!customUrl.isNullOrBlank() && !isLegacyBaseUrl(customUrl)) {
            return customUrl
        }
        return DEFAULT_BASE_URL
    }

    suspend fun setBaseUrl(url: String) {
        context.dataStore.edit { it[KEY_BASE_URL] = url }
    }

    suspend fun getSavedGradingSystemId(classId: Int, subjectId: Int): Int? {
        val key = intPreferencesKey("journal_gs_${classId}_${subjectId}")
        return context.dataStore.data.first()[key]
    }

    suspend fun saveGradingSystemId(classId: Int, subjectId: Int, gradingSystemId: Int) {
        val key = intPreferencesKey("journal_gs_${classId}_${subjectId}")
        context.dataStore.edit { it[key] = gradingSystemId }
    }
}
