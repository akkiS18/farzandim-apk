package uz.farzandim.parent.data.model

import com.google.gson.annotations.SerializedName

data class GoogleAuthRequest(
    @SerializedName("id_token") val idToken: String
)

data class GlobalUserDto(
    @SerializedName("id") val id: String,
    @SerializedName("email") val email: String = "",
    @SerializedName("first_name") val firstName: String = "",
    @SerializedName("last_name") val lastName: String = "",
    @SerializedName("avatar_url") val avatarUrl: String = ""
) {
    val fullName: String
        get() = "$firstName $lastName".trim().ifEmpty { email.substringBefore("@").ifEmpty { "Ota-ona" } }
}

data class GlobalChildDto(
    @SerializedName("id") val id: String,
    @SerializedName("first_name") val firstName: String = "",
    @SerializedName("last_name") val lastName: String = "",
    @SerializedName("full_name") val fullName: String = "",
    @SerializedName("grade_level") val gradeLevel: Int = 1,
    @SerializedName("source") val source: String = "PUBLIC_GAMES",
    @SerializedName("public_games_student_id") val publicGamesStudentId: Long = 0L,
    @SerializedName("school_id") val schoolId: String? = null,
    @SerializedName("school_name") val schoolName: String = "Farzandim Games",
    @SerializedName("school_subdomain") val schoolSubdomain: String = "public",
    @SerializedName("school_student_id") val schoolStudentId: Int? = null,
    @SerializedName("school_class_name") val schoolClassName: String = "",
    @SerializedName("role") val role: String = "OWNER",
    @SerializedName("share_key") val shareKey: String? = null
) {
    val isSchoolLinked: Boolean
        get() = source.equals("SCHOOL", ignoreCase = true) &&
            !schoolId.isNullOrBlank() &&
            schoolStudentId != null &&
            schoolStudentId > 0

    val displayName: String
        get() = fullName.ifBlank { "$firstName $lastName".trim() }.ifBlank { "Farzand" }
}

data class LinkedSchoolDto(
    @SerializedName("school_id") val schoolId: String,
    @SerializedName("school_name") val schoolName: String = "",
    @SerializedName("subdomain") val subdomain: String = "",
    @SerializedName("tenant_parent_id") val tenantParentId: Int = 0
)

data class SchoolStudentCandidateDto(
    @SerializedName("school_id") val schoolId: String,
    @SerializedName("school_name") val schoolName: String = "",
    @SerializedName("school_student_id") val schoolStudentId: Int,
    @SerializedName("first_name") val firstName: String = "",
    @SerializedName("last_name") val lastName: String = "",
    @SerializedName("full_name") val fullName: String = "",
    @SerializedName("class_name") val className: String = ""
) {
    val displayName: String
        get() = fullName.ifBlank { "$firstName $lastName".trim() }
}

data class MergeSuggestionDto(
    @SerializedName("global_child_id") val globalChildId: String,
    @SerializedName("public_games_student_id") val publicGamesStudentId: Long = 0L,
    @SerializedName("child_full_name") val childFullName: String = "",
    @SerializedName("child_grade_level") val childGradeLevel: Int = 1,
    @SerializedName("child_xp") val childXp: Int = 0,
    @SerializedName("child_level") val childLevel: Int = 1,
    @SerializedName("school_id") val schoolId: String,
    @SerializedName("school_name") val schoolName: String = "",
    @SerializedName("school_student_id") val schoolStudentId: Int,
    @SerializedName("school_student_name") val schoolStudentName: String = "",
    @SerializedName("school_class_name") val schoolClassName: String = "",
    @SerializedName("similarity") val similarity: Double = 0.0
)

data class GlobalAuthResponse(
    @SerializedName("token") val token: String,
    @SerializedName("refresh_token") val refreshToken: String? = null,
    @SerializedName("user") val user: GlobalUserDto,
    @SerializedName("children") val children: List<GlobalChildDto> = emptyList(),
    @SerializedName("linked_schools") val linkedSchools: List<LinkedSchoolDto> = emptyList(),
    @SerializedName("unattached_school_students") val unattachedSchoolStudents: List<SchoolStudentCandidateDto> = emptyList(),
    @SerializedName("pending_merge_suggestions") val pendingMergeSuggestions: List<MergeSuggestionDto> = emptyList()
)

data class GlobalMeResponse(
    @SerializedName("user") val user: GlobalUserDto,
    @SerializedName("children") val children: List<GlobalChildDto> = emptyList(),
    @SerializedName("linked_schools") val linkedSchools: List<LinkedSchoolDto> = emptyList(),
    @SerializedName("unattached_school_students") val unattachedSchoolStudents: List<SchoolStudentCandidateDto> = emptyList(),
    @SerializedName("pending_merge_suggestions") val pendingMergeSuggestions: List<MergeSuggestionDto> = emptyList()
)

data class CreateGlobalChildRequest(
    @SerializedName("first_name") val firstName: String,
    @SerializedName("last_name") val lastName: String = "",
    @SerializedName("grade_level") val gradeLevel: Int = 1
)

data class CreateGlobalChildResponse(
    @SerializedName("child") val child: GlobalChildDto,
    @SerializedName("share_key") val shareKey: String? = null,
    @SerializedName("children") val children: List<GlobalChildDto> = emptyList()
)

data class RotateShareKeyResponse(
    @SerializedName("key_code") val keyCode: String,
    @SerializedName("expires_at") val expiresAt: String? = null
)

data class LinkByKeyRequest(
    @SerializedName("key") val key: String
)

data class LinkByKeyResponse(
    @SerializedName("type") val type: String = "",
    @SerializedName("child") val child: GlobalChildDto? = null,
    @SerializedName("school") val school: LinkedSchoolDto? = null,
    @SerializedName("school_students") val schoolStudents: List<SchoolStudentCandidateDto> = emptyList(),
    @SerializedName("merge_suggestions") val mergeSuggestions: List<MergeSuggestionDto> = emptyList(),
    @SerializedName("children") val children: List<GlobalChildDto> = emptyList()
)

data class LinkSchoolByPassportRequest(
    @SerializedName("school_id") val schoolId: String = "",
    @SerializedName("document_no") val documentNo: String = "",
    @SerializedName("phone") val phone: String = "",
    @SerializedName("password") val password: String
)

data class LinkSchoolByPassportResponse(
    @SerializedName("school") val school: LinkedSchoolDto? = null,
    @SerializedName("school_students") val schoolStudents: List<SchoolStudentCandidateDto> = emptyList(),
    @SerializedName("merge_suggestions") val mergeSuggestions: List<MergeSuggestionDto> = emptyList(),
    @SerializedName("children") val children: List<GlobalChildDto> = emptyList()
)

data class MergeChildRequest(
    @SerializedName("global_child_id") val globalChildId: String,
    @SerializedName("school_id") val schoolId: String,
    @SerializedName("school_student_id") val schoolStudentId: Int
)

data class MergeChildResponse(
    @SerializedName("merged") val merged: Boolean = false,
    @SerializedName("merge_stats") val mergeStats: Map<String, Any>? = null,
    @SerializedName("children") val children: List<GlobalChildDto> = emptyList()
)

data class AttachSchoolStudentRequest(
    @SerializedName("school_id") val schoolId: String,
    @SerializedName("school_student_id") val schoolStudentId: Int
)

data class AttachSchoolStudentResponse(
    @SerializedName("child_id") val childId: String = "",
    @SerializedName("children") val children: List<GlobalChildDto> = emptyList()
)

data class GlobalSchoolSessionResponse(
    @SerializedName("token") val token: String,
    @SerializedName("refresh_token") val refreshToken: String? = null,
    @SerializedName("user") val user: UserDto
)

data class GlobalGamesSessionRequest(
    @SerializedName("global_child_id") val globalChildId: String
)

data class GlobalGamesSessionResponse(
    @SerializedName("token") val token: String,
    @SerializedName("school_id") val schoolId: String,
    @SerializedName("student_id") val studentId: Long,
    @SerializedName("role") val role: String,
    @SerializedName("child") val child: GlobalChildDto? = null
)
