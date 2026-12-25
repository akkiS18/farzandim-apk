package uz.farzandim.parent.data.repository

import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import uz.farzandim.parent.data.local.ParentDatabase
import uz.farzandim.parent.data.local.SessionManager
import uz.farzandim.parent.data.model.AttachSchoolStudentRequest
import uz.farzandim.parent.data.model.AttachSchoolStudentResponse
import uz.farzandim.parent.data.model.CheckUsernameResponse
import uz.farzandim.parent.data.model.CreateGlobalChildRequest
import uz.farzandim.parent.data.model.CreateGlobalChildResponse
import uz.farzandim.parent.data.model.GlobalAuthResponse
import uz.farzandim.parent.data.model.GlobalGamesSessionRequest
import uz.farzandim.parent.data.model.GlobalGamesSessionResponse
import uz.farzandim.parent.data.model.GlobalMeResponse
import uz.farzandim.parent.data.model.GlobalSchoolSessionResponse
import uz.farzandim.parent.data.model.GoogleAuthRequest
import uz.farzandim.parent.data.model.LinkByKeyRequest
import uz.farzandim.parent.data.model.LinkByKeyResponse
import uz.farzandim.parent.data.model.LinkSchoolByPassportRequest
import uz.farzandim.parent.data.model.LinkSchoolByPassportResponse
import uz.farzandim.parent.data.model.LoginRequest
import uz.farzandim.parent.data.model.LoginResponse
import uz.farzandim.parent.data.model.MergeChildRequest
import uz.farzandim.parent.data.model.MergeChildResponse
import uz.farzandim.parent.data.model.PublicGameAuthResponse
import uz.farzandim.parent.data.model.PublicGameLoginRequest
import uz.farzandim.parent.data.model.PublicGameRegisterRequest
import uz.farzandim.parent.data.model.RedeemParentAccessCodeRequest
import uz.farzandim.parent.data.model.RotateShareKeyResponse
import uz.farzandim.parent.data.model.SavedAccount
import uz.farzandim.parent.data.model.SchoolDto
import uz.farzandim.parent.data.model.VerifyParentAccessCodeRequest
import uz.farzandim.parent.data.model.VerifyParentAccessCodeResponse
import uz.farzandim.parent.data.model.normalizeAccessCode
import uz.farzandim.parent.data.model.normalizePublicUsername
import uz.farzandim.parent.data.remote.ApiService
import uz.farzandim.parent.data.remote.GamesApiService

class AuthRepository(
    private val apiService: ApiService,
    private val gamesApiService: GamesApiService,
    private val sessionManager: SessionManager,
    private val gson: Gson,
    private val parentDatabase: ParentDatabase
) {
    suspend fun getSchools(): Result<List<SchoolDto>> {
        return try {
            val response = apiService.getSchools()
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("Maktablar ro'yxatini yuklab bo'lmadi: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun loginWithPassport(passport: String, password: String): Result<LoginResponse> {
        return try {
            val cleanPassport = passport.trim().uppercase()
            val request = LoginRequest(
                documentNo = cleanPassport,
                password = password
            )
            // Do NOT pass X-School-ID — backend resolves tenant via Origin header
            val response = apiService.login(request)

            if (response.isSuccessful && response.body() != null) {
                val data = response.body()!!
                // Verify user is PARENT role
                if (!data.user.role.equals("PARENT", ignoreCase = true)) {
                    return Result.failure(Exception("Ushbu ilova faqat ota-onalar uchun mo'ljallangan. Sizning rolingiz: ${data.user.role}"))
                }

                persistAuthenticatedUser(
                    data = data,
                    fallbackPassport = cleanPassport
                )
                Result.success(data)
            } else {
                val errorMsg = parseErrorMessage(response.errorBody()?.string())
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun loginWithPhone(phone: String, password: String): Result<LoginResponse> {
        return try {
            val request = LoginRequest(
                phone = phone.trim(),
                password = password
            )
            // Do NOT pass X-School-ID — backend resolves tenant via Origin header
            val response = apiService.login(request)

            if (response.isSuccessful && response.body() != null) {
                val data = response.body()!!
                if (!data.user.role.equals("PARENT", ignoreCase = true)) {
                    return Result.failure(Exception("Ushbu ilova faqat ota-onalar uchun mo'ljallangan. Sizning rolingiz: ${data.user.role}"))
                }

                persistAuthenticatedUser(
                    data = data,
                    fallbackPassport = null
                )
                Result.success(data)
            } else {
                val errorMsg = parseErrorMessage(response.errorBody()?.string())
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parseErrorMessage(errorBody: String?): String {
        if (errorBody.isNullOrBlank()) return "Tizimga kirishda xatolik yuz berdi"
        return try {
            val json = JSONObject(errorBody)
            when {
                json.has("error") -> json.getString("error")
                json.has("message") -> json.getString("message")
                else -> errorBody
            }
        } catch (_: Exception) {
            errorBody
        }
    }

    suspend fun setPin(pin: String) = sessionManager.setPin(pin)
    suspend fun verifyPin(pin: String): Boolean = sessionManager.verifyPin(pin)
    suspend fun setBiometricEnabled(enabled: Boolean) = sessionManager.setBiometricEnabled(enabled)
    suspend fun setLanguage(language: String) = sessionManager.setLanguage(language)
    suspend fun setAutoLockMinutes(minutes: Int) = sessionManager.setAutoLockMinutes(minutes)
    suspend fun saveSubdomain(subdomain: String) = sessionManager.saveSubdomain(subdomain)
    suspend fun saveBaseUrl(url: String) = sessionManager.saveBaseUrl(url)

    suspend fun changePassword(oldPassword: String, newPassword: String): Result<Unit> {
        return try {
            val response = apiService.changePassword(
                uz.farzandim.parent.data.model.ChangePasswordRequest(
                    oldPassword = oldPassword,
                    newPassword = newPassword
                )
            )
            if (response.isSuccessful) {
                sessionManager.setPasswordResetRequired(false)
                Result.success(Unit)
            } else {
                val errorMsg = parseErrorMessage(response.errorBody()?.string())
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun persistAuthenticatedUser(
        data: LoginResponse,
        fallbackPassport: String?
    ) {
        val currentSubdomain = data.user.schoolSubdomain?.takeIf { it.isNotBlank() }
            ?: sessionManager.getSubdomain()
        val currentSchoolName = data.user.schoolName?.takeIf { it.isNotBlank() }
            ?: sessionManager.getSchoolName()
            ?: SessionManager.formatSubdomainToSchoolName(currentSubdomain)
        val resolvedSchoolId = data.user.schoolId
            .takeIf { !it.isNullOrBlank() }
            ?: sessionManager.getSchoolId()?.takeIf { it.isNotBlank() }
            ?: SessionManager.extractSchoolIdFromJwt(data.token)
            ?: ""
        val account = SavedAccount(
            accountKey = SavedAccount.buildKey(currentSubdomain, data.user.id),
            userId = data.user.id,
            firstName = data.user.firstName,
            lastName = data.user.lastName,
            role = data.user.role,
            passport = data.user.passport ?: fallbackPassport,
            schoolId = resolvedSchoolId,
            schoolName = currentSchoolName,
            subdomain = currentSubdomain,
            token = data.token,
            refreshToken = data.refreshToken
        )
        withContext(Dispatchers.IO) {
            uz.farzandim.parent.util.AppLogger.clear()
            try {
                parentDatabase.clearAllTables()
            } catch (e: Exception) {
                android.util.Log.e("AuthRepository", "Failed to clear parent database on login", e)
            }
        }
        sessionManager.saveAuthenticatedAccount(account)
        sessionManager.setPasswordResetRequired(data.user.passwordResetRequired)
    }

    suspend fun switchAccount(accountKey: String): Result<SavedAccount> = withContext(Dispatchers.IO) {
        try {
            uz.farzandim.parent.util.AppLogger.clear()
            try {
                parentDatabase.clearAllTables()
            } catch (e: Exception) {
                android.util.Log.e("AuthRepository", "Failed to clear parent database on switchAccount", e)
            }
            val switched = sessionManager.switchToAccount(accountKey)
            if (switched != null) {
                Result.success(switched)
            } else {
                Result.failure(Exception("Hisob topilmadi"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun removeAccount(accountKey: String): SavedAccount? = withContext(Dispatchers.IO) {
        val activeKey = sessionManager.getActiveAccountKey()
        if (activeKey == accountKey) {
            uz.farzandim.parent.util.AppLogger.clear()
            try {
                parentDatabase.clearAllTables()
            } catch (e: Exception) {
                android.util.Log.e("AuthRepository", "Failed to clear parent database on removeAccount", e)
            }
        }
        sessionManager.removeAccount(accountKey)
    }

    suspend fun restoreActiveAccountTenant() = sessionManager.restoreActiveAccountTenant()

    suspend fun selectSchool(school: SchoolDto) {
        sessionManager.saveSelectedSchool(school.id, school.name)
        val sub = school.subdomain ?: school.id
        sessionManager.saveSubdomain(sub)
    }

    suspend fun verifyParentAccessCode(code: String): Result<VerifyParentAccessCodeResponse> {
        return try {
            val clean = normalizeAccessCode(code)
            val response = apiService.verifyParentAccessCode(VerifyParentAccessCodeRequest(clean))
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                val errorMsg = parseErrorMessage(response.errorBody()?.string())
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun redeemParentAccessCode(
        code: String,
        password: String,
        phone: String = ""
    ): Result<LoginResponse> {
        return try {
            val clean = normalizeAccessCode(code)
            val response = apiService.redeemParentAccessCode(
                RedeemParentAccessCodeRequest(
                    code = clean,
                    password = password,
                    phone = phone.trim()
                )
            )
            if (response.isSuccessful && response.body() != null) {
                val data = response.body()!!
                val sub = data.user.schoolSubdomain?.takeIf { it.isNotBlank() }
                if (sub != null) {
                    sessionManager.saveSubdomain(sub)
                    sessionManager.saveSelectedSchool(
                        data.user.schoolId,
                        data.user.schoolName ?: SessionManager.formatSubdomainToSchoolName(sub)
                    )
                } else if (data.user.schoolId.isNotBlank()) {
                    sessionManager.saveSelectedSchool(
                        data.user.schoolId,
                        data.user.schoolName ?: sessionManager.getSchoolName() ?: "Maktab"
                    )
                }
                persistAuthenticatedUser(
                    data = data,
                    fallbackPassport = data.user.passport
                )
                Result.success(data)
            } else {
                val errorMsg = parseErrorMessage(response.errorBody()?.string())
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun checkPublicUsername(rawUsername: String): Result<CheckUsernameResponse> {
        return try {
            val clean = normalizePublicUsername(rawUsername)
            val response = gamesApiService.checkPublicUsername(clean)
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                val errorMsg = parseErrorMessage(response.errorBody()?.string())
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun registerPublicGameUser(
        firstName: String,
        lastName: String,
        username: String,
        pin: String
    ): Result<PublicGameAuthResponse> {
        return try {
            val cleanUsername = normalizePublicUsername(username)
            val response = gamesApiService.registerPublicPlayer(
                PublicGameRegisterRequest(
                    firstName = firstName.trim(),
                    lastName = lastName.trim(),
                    username = cleanUsername,
                    pin = pin.trim()
                )
            )
            if (response.isSuccessful && response.body() != null) {
                val data = response.body()!!
                persistPublicGameUser(data)
                Result.success(data)
            } else {
                val errorMsg = parseErrorMessage(response.errorBody()?.string())
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun loginPublicGameUser(
        username: String,
        pin: String
    ): Result<PublicGameAuthResponse> {
        return try {
            val cleanUsername = normalizePublicUsername(username)
            val response = gamesApiService.loginPublicPlayer(
                PublicGameLoginRequest(
                    username = cleanUsername,
                    pin = pin.trim()
                )
            )
            if (response.isSuccessful && response.body() != null) {
                val data = response.body()!!
                persistPublicGameUser(data)
                Result.success(data)
            } else {
                val errorMsg = parseErrorMessage(response.errorBody()?.string())
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun persistPublicGameUser(data: PublicGameAuthResponse) {
        val account = SavedAccount(
            accountKey = SavedAccount.buildKey(SavedAccount.PUBLIC_SCHOOL_ID, data.user.id),
            userId = data.user.id,
            firstName = data.user.firstName,
            lastName = data.user.lastName,
            role = SavedAccount.PUBLIC_GAME_ROLE,
            passport = null,
            username = data.user.username,
            schoolId = SavedAccount.PUBLIC_SCHOOL_ID,
            schoolName = data.user.schoolName?.takeIf { it.isNotBlank() } ?: "Farzandim Games",
            subdomain = SavedAccount.PUBLIC_SCHOOL_ID,
            token = data.token,
            refreshToken = data.refreshToken
        )
        withContext(Dispatchers.IO) {
            uz.farzandim.parent.util.AppLogger.clear()
            try {
                parentDatabase.clearAllTables()
            } catch (e: Exception) {
                android.util.Log.e("AuthRepository", "Failed to clear parent database on public games login", e)
            }
        }
        sessionManager.saveAuthenticatedAccount(account)
        sessionManager.setPasswordResetRequired(false)
    }

    // --- Unified Google Parent Account, Family Children & Multi-School Linking ---

    suspend fun loginWithGoogle(idToken: String): Result<GlobalAuthResponse> {
        return try {
            val response = apiService.authWithGoogle(GoogleAuthRequest(idToken = idToken))
            if (response.isSuccessful && response.body() != null) {
                val data = response.body()!!
                sessionManager.saveGlobalSession(
                    token = data.token,
                    refreshToken = data.refreshToken,
                    user = data.user
                )
                Result.success(data)
            } else {
                Result.failure(Exception(parseErrorMessage(response.errorBody()?.string())))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchGlobalMe(): Result<GlobalMeResponse> {
        return try {
            val response = apiService.getGlobalMe()
            if (response.isSuccessful && response.body() != null) {
                val data = response.body()!!
                sessionManager.saveGlobalUser(data.user)
                Result.success(data)
            } else {
                Result.failure(Exception(parseErrorMessage(response.errorBody()?.string())))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createGlobalChild(
        firstName: String,
        lastName: String,
        gradeLevel: Int
    ): Result<CreateGlobalChildResponse> {
        return try {
            val response = apiService.createGlobalChild(
                CreateGlobalChildRequest(
                    firstName = firstName.trim(),
                    lastName = lastName.trim(),
                    gradeLevel = gradeLevel.coerceIn(1, 11)
                )
            )
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception(parseErrorMessage(response.errorBody()?.string())))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun rotateGlobalChildShareKey(childId: String): Result<RotateShareKeyResponse> {
        return try {
            val response = apiService.rotateGlobalChildShareKey(childId)
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception(parseErrorMessage(response.errorBody()?.string())))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun linkByKey(rawKey: String): Result<LinkByKeyResponse> {
        return try {
            val clean = rawKey.trim().uppercase().replace(Regex("\\s+"), "")
            val response = apiService.linkByKey(LinkByKeyRequest(key = clean))
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception(parseErrorMessage(response.errorBody()?.string())))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun linkSchoolByPassport(
        schoolId: String,
        documentNo: String,
        phone: String,
        password: String
    ): Result<LinkSchoolByPassportResponse> {
        return try {
            val response = apiService.linkSchoolByPassport(
                LinkSchoolByPassportRequest(
                    schoolId = schoolId.trim(),
                    documentNo = documentNo.trim().uppercase().replace(" ", ""),
                    phone = phone.trim(),
                    password = password
                )
            )
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception(parseErrorMessage(response.errorBody()?.string())))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun mergeGlobalChild(
        globalChildId: String,
        schoolId: String,
        schoolStudentId: Int
    ): Result<MergeChildResponse> {
        return try {
            val response = apiService.mergeGlobalChild(
                MergeChildRequest(
                    globalChildId = globalChildId,
                    schoolId = schoolId,
                    schoolStudentId = schoolStudentId
                )
            )
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception(parseErrorMessage(response.errorBody()?.string())))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun attachSchoolStudentSeparate(
        schoolId: String,
        schoolStudentId: Int
    ): Result<AttachSchoolStudentResponse> {
        return try {
            val response = apiService.attachSchoolStudentSeparate(
                AttachSchoolStudentRequest(
                    schoolId = schoolId,
                    schoolStudentId = schoolStudentId
                )
            )
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception(parseErrorMessage(response.errorBody()?.string())))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun activateSchoolSession(schoolId: String): Result<SavedAccount> {
        return try {
            val response = apiService.createSchoolSession(schoolId)
            if (response.isSuccessful && response.body() != null) {
                val data: GlobalSchoolSessionResponse = response.body()!!
                val subdomain = data.user.schoolSubdomain?.takeIf { it.isNotBlank() } ?: schoolId
                val resolvedSchoolId = data.user.schoolId.ifBlank { schoolId }
                val targetAccountKey = SavedAccount.buildKey(subdomain, data.user.id)
                val previousKey = sessionManager.getActiveAccountKey()

                val account = SavedAccount(
                    accountKey = targetAccountKey,
                    userId = data.user.id,
                    firstName = data.user.firstName,
                    lastName = data.user.lastName,
                    role = data.user.role.ifBlank { "PARENT" },
                    passport = data.user.passport,
                    schoolId = resolvedSchoolId,
                    schoolName = data.user.schoolName?.takeIf { it.isNotBlank() }
                        ?: SessionManager.formatSubdomainToSchoolName(subdomain),
                    subdomain = subdomain,
                    token = data.token,
                    refreshToken = data.refreshToken
                )

                if (previousKey != targetAccountKey) {
                    withContext(Dispatchers.IO) {
                        uz.farzandim.parent.util.AppLogger.clear()
                        try {
                            parentDatabase.clearAllTables()
                        } catch (e: Exception) {
                            android.util.Log.e("AuthRepository", "Failed to clear parent database on school switch", e)
                        }
                    }
                }
                // Updates active tenant SavedAccount WITHOUT touching KEY_GLOBAL_*
                sessionManager.saveAuthenticatedAccount(account)
                sessionManager.setPasswordResetRequired(false)
                Result.success(account)
            } else {
                Result.failure(Exception(parseErrorMessage(response.errorBody()?.string())))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createGlobalGamesSession(globalChildId: String): Result<GlobalGamesSessionResponse> {
        return try {
            val response = apiService.createGlobalGamesSession(
                GlobalGamesSessionRequest(globalChildId = globalChildId)
            )
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception(parseErrorMessage(response.errorBody()?.string())))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun setActiveGlobalChildId(childId: String?) = sessionManager.setActiveGlobalChildId(childId)

    suspend fun logoutGlobal() = withContext(Dispatchers.IO) {
        uz.farzandim.parent.util.AppLogger.clear()
        try {
            parentDatabase.clearAllTables()
        } catch (e: Exception) {
            android.util.Log.e("AuthRepository", "Failed to clear parent database during global logout", e)
        }
        try {
            sessionManager.clearSession()
        } catch (e: Exception) {
            android.util.Log.e("AuthRepository", "Failed to clear session during global logout", e)
        }
    }

    suspend fun logout() = withContext(Dispatchers.IO) {
        uz.farzandim.parent.util.AppLogger.clear()
        try {
            parentDatabase.clearAllTables()
        } catch (e: Exception) {
            android.util.Log.e("AuthRepository", "Failed to clear parent database during logout", e)
        }
        try {
            val activeKey = sessionManager.getActiveAccountKey()
            if (activeKey != null) {
                sessionManager.removeAccount(activeKey)
            } else {
                sessionManager.clearSession()
            }
        } catch (e: Exception) {
            android.util.Log.e("AuthRepository", "Failed to clear session during logout", e)
        }
    }
}
