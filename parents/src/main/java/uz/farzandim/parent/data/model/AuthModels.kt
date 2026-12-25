package uz.farzandim.parent.data.model

import com.google.gson.annotations.SerializedName

data class SchoolDto(
    @SerializedName("id") val id: String,
    @SerializedName("name") val name: String,
    @SerializedName("subdomain") val subdomain: String? = null,
    @SerializedName("db_connection_string") val dbConnectionString: String? = null
)

data class LoginRequest(
    @SerializedName("phone") val phone: String? = null,
    @SerializedName("document_no") val documentNo: String? = null,
    @SerializedName("password") val password: String
)

data class LoginResponse(
    @SerializedName("token") val token: String,
    @SerializedName("refresh_token") val refreshToken: String? = null,
    @SerializedName("user") val user: UserDto
)

data class UserDto(
    @SerializedName("id") val id: Int,
    @SerializedName("first_name") val firstName: String,
    @SerializedName("last_name") val lastName: String,
    @SerializedName("role") val role: String,
    @SerializedName("school_id") val schoolId: String,
    @SerializedName("school_name") val schoolName: String? = null,
    @SerializedName("school_subdomain") val schoolSubdomain: String? = null,
    @SerializedName("passport") val passport: String? = null,
    @SerializedName("phone") val phone: String? = null,
    @SerializedName("password_reset_required") val passwordResetRequired: Boolean = false
)

data class VerifyParentAccessCodeRequest(
    @SerializedName("code") val code: String
)

data class AccessCodeChildPreviewDto(
    @SerializedName("id") val id: Int,
    @SerializedName("full_name") val fullName: String,
    @SerializedName("class_name") val className: String = ""
)

data class VerifyParentAccessCodeResponse(
    @SerializedName("valid") val valid: Boolean = false,
    @SerializedName("parent_id") val parentId: Int = 0,
    @SerializedName("first_name") val firstName: String = "",
    @SerializedName("last_name") val lastName: String = "",
    @SerializedName("full_name") val fullName: String = "",
    @SerializedName("phone") val phone: String? = null,
    @SerializedName("passport") val passport: String? = null,
    @SerializedName("school_id") val schoolId: String = "",
    @SerializedName("school_name") val schoolName: String? = null,
    @SerializedName("school_subdomain") val schoolSubdomain: String? = null,
    @SerializedName("expires_at") val expiresAt: String? = null,
    @SerializedName("children") val children: List<AccessCodeChildPreviewDto> = emptyList()
)

data class RedeemParentAccessCodeRequest(
    @SerializedName("code") val code: String,
    @SerializedName("password") val password: String,
    @SerializedName("phone") val phone: String = ""
)

fun normalizeAccessCode(raw: String): String =
    raw.trim().uppercase().replace(Regex("\\s+"), "")

data class RefreshTokenRequest(
    @SerializedName("refresh_token") val refreshToken: String
)

data class RefreshTokenResponse(
    @SerializedName("token") val token: String,
    @SerializedName("refresh_token") val refreshToken: String? = null
)

data class ChangePasswordRequest(
    @SerializedName("old_password") val oldPassword: String,
    @SerializedName("new_password") val newPassword: String
)

data class SavedAccount(
    @SerializedName("account_key") val accountKey: String,
    @SerializedName("user_id") val userId: Int,
    @SerializedName("first_name") val firstName: String,
    @SerializedName("last_name") val lastName: String,
    @SerializedName("role") val role: String,
    @SerializedName("passport") val passport: String? = null,
    @SerializedName("username") val username: String? = null,
    @SerializedName("school_id") val schoolId: String,
    @SerializedName("school_name") val schoolName: String? = null,
    @SerializedName("subdomain") val subdomain: String,
    @SerializedName("token") val token: String,
    @SerializedName("refresh_token") val refreshToken: String? = null,
    @SerializedName("last_seen_announcement_id") val lastSeenAnnouncementId: Int = 0
) {
    val fullName: String
        get() = "$firstName $lastName".trim().ifEmpty { username?.takeIf { it.isNotBlank() } ?: "Ota-ona" }

    val isPublicGamesOnly: Boolean
        get() = isPublicGamesRole(role) || schoolId.equals(PUBLIC_SCHOOL_ID, ignoreCase = true)

    companion object {
        const val PUBLIC_GAME_ROLE = "PUBLIC_GAME"
        const val PUBLIC_SCHOOL_ID = "public"

        fun isPublicGamesRole(role: String?): Boolean =
            role.equals(PUBLIC_GAME_ROLE, ignoreCase = true)

        fun buildKey(subdomain: String, userId: Int): String =
            "${subdomain.trim().lowercase()}:$userId"

        fun upsert(list: List<SavedAccount>, account: SavedAccount): List<SavedAccount> {
            val idx = list.indexOfFirst { it.accountKey == account.accountKey }
            return if (idx >= 0) {
                list.toMutableList().apply { set(idx, account) }
            } else {
                list + account
            }
        }

        fun remove(list: List<SavedAccount>, accountKey: String): List<SavedAccount> =
            list.filterNot { it.accountKey == accountKey }
    }
}

data class CheckUsernameResponse(
    @SerializedName("username") val username: String = "",
    @SerializedName("valid") val valid: Boolean = false,
    @SerializedName("available") val available: Boolean = false,
    @SerializedName("message") val message: String = ""
)

data class PublicGameRegisterRequest(
    @SerializedName("first_name") val firstName: String,
    @SerializedName("last_name") val lastName: String,
    @SerializedName("username") val username: String,
    @SerializedName("pin") val pin: String
)

data class PublicGameLoginRequest(
    @SerializedName("username") val username: String,
    @SerializedName("pin") val pin: String
)

data class PublicGameUserDto(
    @SerializedName("id") val id: Int,
    @SerializedName("username") val username: String,
    @SerializedName("first_name") val firstName: String,
    @SerializedName("last_name") val lastName: String = "",
    @SerializedName("role") val role: String = SavedAccount.PUBLIC_GAME_ROLE,
    @SerializedName("school_id") val schoolId: String = SavedAccount.PUBLIC_SCHOOL_ID,
    @SerializedName("school_name") val schoolName: String? = "Farzandim Games",
    @SerializedName("school_subdomain") val schoolSubdomain: String? = SavedAccount.PUBLIC_SCHOOL_ID
)

data class PublicGameAuthResponse(
    @SerializedName("token") val token: String,
    @SerializedName("refresh_token") val refreshToken: String? = null,
    @SerializedName("user") val user: PublicGameUserDto
)

fun normalizePublicUsername(raw: String): String =
    raw.trim().lowercase().filter { it in 'a'..'z' || it in '0'..'9' || it == '.' || it == '_' || it == '-' }.take(32)
