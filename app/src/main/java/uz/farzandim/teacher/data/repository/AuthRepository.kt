package uz.farzandim.teacher.data.repository

import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import uz.farzandim.teacher.data.local.AppDatabase
import uz.farzandim.teacher.data.local.SessionManager
import uz.farzandim.teacher.data.local.dao.SchoolDao
import uz.farzandim.teacher.data.local.dao.SessionDao
import uz.farzandim.teacher.data.local.entity.SchoolEntity
import uz.farzandim.teacher.data.local.entity.UserSessionEntity
import uz.farzandim.teacher.data.model.ChangePasswordRequest
import uz.farzandim.teacher.data.model.LoginErrorResponse
import uz.farzandim.teacher.data.model.LoginRequest
import uz.farzandim.teacher.data.model.SchoolDto
import uz.farzandim.teacher.data.model.UpdateTeacherProfileRequest
import uz.farzandim.teacher.data.remote.ApiService

class LoginFailedException(
    message: String,
    val errorCode: String? = null,
    val remainingAttempts: Int? = null,
    val maxAttempts: Int? = null,
    val lockedUntilSeconds: Int? = null
) : Exception(message)

class AuthRepository(
    private val apiService: ApiService,
    private val schoolDao: SchoolDao,
    private val sessionDao: SessionDao,
    private val sessionManager: SessionManager,
    private val appDatabase: AppDatabase
) {

    fun getSchoolsFlow(): Flow<List<SchoolEntity>> = schoolDao.getAllSchoolsFlow()
    fun getSelectedSchoolFlow(): Flow<SchoolEntity?> = schoolDao.getSelectedSchoolFlow()
    val tokenFlow: Flow<String?> = sessionManager.tokenFlow
    val userFullNameFlow: Flow<String> = sessionManager.userFullNameFlow
    val userFirstNameFlow: Flow<String> = sessionManager.userFirstNameFlow
    val userIdFlow: Flow<Int> = sessionManager.userIdFlow
    val userRoleFlow: Flow<String> = sessionManager.userRoleFlow
    val userPhoneFlow: Flow<String?> = sessionManager.userPhoneFlow
    val passwordResetRequiredFlow: Flow<Boolean> = sessionManager.passwordResetRequiredFlow
    val recentSchoolIdsFlow: Flow<List<String>> = sessionManager.recentSchoolIdsFlow
    val baseUrlFlow: Flow<String> = sessionManager.baseUrlFlow
    val subdomainFlow: Flow<String> = sessionManager.subdomainFlow

    suspend fun setBaseUrl(url: String) = sessionManager.setBaseUrl(url)
    suspend fun saveSubdomain(subdomain: String) = sessionManager.saveSubdomain(subdomain)

    suspend fun fetchSchools(): Result<List<SchoolDto>> {
        return try {
            val response = apiService.getSchools()
            if (response.isSuccessful && response.body() != null) {
                val list = response.body()!!
                schoolDao.insertSchools(list.map { SchoolEntity(it.id, it.name) })
                Result.success(list)
            } else {
                Result.failure(Exception(response.errorBody()?.string() ?: "Maktablarni yuklab bo'lmadi"))
            }
        } catch (e: Exception) {
            val cached = schoolDao.getAllSchools()
            if (cached.isNotEmpty()) {
                Result.success(cached.map { SchoolDto(it.id, it.name) })
            } else {
                Result.failure(e)
            }
        }
    }

    suspend fun selectSchool(schoolId: String, schoolName: String, subdomain: String? = null) {
        schoolDao.clearSelectedSchool()
        schoolDao.setSelectedSchool(schoolId)
        sessionManager.saveSelectedSchool(schoolId, schoolName)
        if (!subdomain.isNullOrBlank()) {
            sessionManager.saveSubdomain(subdomain)
        }
    }

    suspend fun login(phone: String, password: String): Result<Boolean> {
        val inputClean = phone.trim()
        if (inputClean.isBlank()) {
            return Result.failure(Exception("Iltimos, telefon raqamingizni kiriting"))
        }

        val isPassport = inputClean.matches(Regex("^[A-Za-z]{2}\\s*\\d{7}$"))
        val request = if (isPassport) {
            LoginRequest(
                documentNo = inputClean.uppercase().replace(" ", ""),
                password = password
            )
        } else {
            val digitsOnly = inputClean.replace(Regex("[^0-9+]"), "")
            val formattedPhone = if (digitsOnly.startsWith("+")) {
                digitsOnly
            } else if (digitsOnly.startsWith("998") && digitsOnly.length == 12) {
                "+$digitsOnly"
            } else if (digitsOnly.length == 9) {
                "+998$digitsOnly"
            } else {
                digitsOnly
            }
            LoginRequest(
                phone = formattedPhone,
                password = password
            )
        }

        return try {
            val response = apiService.login(request)
            if (response.isSuccessful && response.body() != null) {
                val data = response.body()!!
                val user = data.user

                if (user.role != "MAIN_TEACHER" && user.role != "SUBJECT_TEACHER" && user.role != "ADMIN") {
                    return Result.failure(Exception("Ushbu ilova faqat o'qituvchilar uchun mo'ljallangan"))
                }

                if (!user.schoolSubdomain.isNullOrBlank()) {
                    sessionManager.saveSubdomain(user.schoolSubdomain)
                }

                val currentSub = sessionManager.getSubdomain()
                val fallbackSchoolName = SessionManager.formatSubdomainToSchoolName(currentSub)
                val resolvedSchoolId = user.schoolId ?: ""
                val schoolName = user.schoolName?.takeIf { it.isNotBlank() }
                    ?: schoolDao.getSelectedSchool()?.name?.takeIf { it.isNotBlank() && it != "Farzandim" && it != "Maktab" }
                    ?: sessionManager.getSchoolName()?.takeIf { it.isNotBlank() && it != "Farzandim" && it != "Maktab" }
                    ?: fallbackSchoolName

                val resolvedPhone = user.phone ?: request.phone

                sessionManager.saveAuth(
                    token = data.token,
                    refreshToken = data.refreshToken,
                    userId = user.id,
                    firstName = user.firstName,
                    lastName = user.lastName,
                    role = user.role,
                    schoolId = resolvedSchoolId,
                    phone = resolvedPhone,
                    passwordResetRequired = user.passwordResetRequired
                )

                if (resolvedSchoolId.isNotEmpty()) {
                    sessionManager.saveSelectedSchool(resolvedSchoolId, schoolName)
                    schoolDao.insertSchools(listOf(SchoolEntity(resolvedSchoolId, schoolName, isSelected = true)))
                }

                sessionDao.insertSession(
                    UserSessionEntity(
                        id = user.id,
                        firstName = user.firstName,
                        lastName = user.lastName,
                        middleName = user.middleName,
                        role = user.role,
                        phone = resolvedPhone,
                        documentNo = user.documentNo ?: user.passport ?: request.documentNo,
                        schoolId = resolvedSchoolId,
                        schoolName = schoolName,
                        token = "",
                        refreshToken = null
                    )
                )

                Result.success(user.passwordResetRequired)
            } else {
                val rawError = response.errorBody()?.string() ?: ""
                val parsedErr = try {
                    Gson().fromJson(rawError, LoginErrorResponse::class.java)
                } catch (_: Exception) {
                    null
                }
                val errorMsg = parsedErr?.error?.takeIf { it.isNotBlank() } ?: try {
                    JSONObject(rawError).optString("error", "Telefon raqam yoki parol noto'g'ri")
                } catch (_: Exception) {
                    "Telefon raqam yoki parol noto'g'ri"
                }
                Result.failure(
                    LoginFailedException(
                        message = errorMsg,
                        errorCode = parsedErr?.errorCode,
                        remainingAttempts = parsedErr?.remainingAttempts,
                        maxAttempts = parsedErr?.maxAttempts,
                        lockedUntilSeconds = parsedErr?.lockedUntilSeconds
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Serverga ulanib bo'lmadi"))
        }
    }

    suspend fun changePassword(oldPassword: String, newPassword: String): Result<Unit> {
        return try {
            val res = apiService.changePassword(ChangePasswordRequest(oldPassword, newPassword))
            if (res.isSuccessful) {
                sessionManager.clearPasswordResetRequired()
                Result.success(Unit)
            } else {
                val raw = res.errorBody()?.string() ?: ""
                val msg = try {
                    JSONObject(raw).optString("error", "Parolni o'zgartirib bo'lmadi")
                } catch (_: Exception) {
                    "Parolni o'zgartirib bo'lmadi"
                }
                Result.failure(Exception(msg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateProfile(teacherId: Int, firstName: String, lastName: String, phone: String?): Result<Unit> {
        return try {
            val res = apiService.updateTeacherProfile(
                teacherId,
                UpdateTeacherProfileRequest(
                    firstName = firstName.trim(),
                    lastName = lastName.trim(),
                    phone = phone?.trim()?.ifBlank { null }
                )
            )
            if (res.isSuccessful) {
                sessionManager.updateUserNameAndPhone(firstName.trim(), lastName.trim(), phone?.trim())
                val currentSession = sessionDao.getSession()
                if (currentSession != null) {
                    sessionDao.insertSession(
                        currentSession.copy(
                            firstName = firstName.trim(),
                            lastName = lastName.trim(),
                            phone = phone?.trim() ?: currentSession.phone
                        )
                    )
                }
                Result.success(Unit)
            } else {
                val raw = res.errorBody()?.string() ?: ""
                val msg = try {
                    JSONObject(raw).optString("error", "Profilni saqlab bo'lmadi")
                } catch (_: Exception) {
                    "Profilni saqlab bo'lmadi"
                }
                Result.failure(Exception(msg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun isOfflineSessionValid(): Boolean {
        val token = sessionManager.getToken()
        val session = sessionDao.getSession()
        return !token.isNullOrEmpty() && session != null
    }

    suspend fun logout() = withContext(Dispatchers.IO) {
        uz.farzandim.teacher.util.AppLogger.clear()
        try {
            sessionDao.clearSession()
        } catch (e: Exception) {
            android.util.Log.e("AuthRepository", "Failed to clear sessionDao during logout", e)
        }
        try {
            appDatabase.clearAllTables()
        } catch (e: Exception) {
            android.util.Log.e("AuthRepository", "Failed to clear Room database during logout", e)
        }
        try {
            sessionManager.clearAuth()
        } catch (e: Exception) {
            android.util.Log.e("AuthRepository", "Failed to clear session during logout", e)
        }
    }
}
