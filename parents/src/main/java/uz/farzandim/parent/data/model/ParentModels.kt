package uz.farzandim.parent.data.model

import com.google.gson.annotations.SerializedName

data class StudentChildDto(
    @SerializedName("id") val id: Int,
    @SerializedName("student_id") val studentId: Int? = null,
    @SerializedName("user_id") val userId: Int? = null,
    @SerializedName("first_name") val firstName: String? = null,
    @SerializedName("last_name") val lastName: String? = null,
    @SerializedName("middle_name") val middleName: String? = null,
    @SerializedName("class_id") val classId: Int? = null,
    @SerializedName("class_name") val className: String? = null,
    @SerializedName("class_level") val classLevel: Int? = null,
    @SerializedName("level") val level: Int? = null,
    @SerializedName("address") val address: String? = null,
    @SerializedName("birthdate") val birthdate: String? = null,
    @SerializedName("ina") val ina: String? = null,
    @SerializedName("balance") val balance: Double? = null
)

data class GradeItemDto(
    @SerializedName("id") val id: Int,
    @SerializedName("student_id") val studentId: Int,
    @SerializedName("student_name") val studentName: String? = null,
    @SerializedName("class_name") val className: String? = null,
    @SerializedName("subject_id") val subjectId: Int? = null,
    @SerializedName("subject_name") val subjectName: String? = null,
    @SerializedName("teacher_id") val teacherId: Int? = null,
    @SerializedName("teacher_name") val teacherName: String? = null,
    @SerializedName("value") val value: String? = null,
    @SerializedName("numeric_value") val numericValue: Double? = null,
    @SerializedName("grade_date") val gradeDate: String? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("approved_by_parent") val approvedByParent: Boolean = false,
    @SerializedName("grade_type") val gradeType: String? = "MASTERY",
    @SerializedName("grade_category") val gradeCategory: String? = "DAILY",
    @SerializedName("lesson_number") val lessonNumber: Int? = null,
    @SerializedName("created_at") val createdAt: String? = null
)

data class ClassScheduleItemDto(
    @SerializedName("id") val id: Int,
    @SerializedName("class_id") val classId: Int,
    @SerializedName("day_of_week") val dayOfWeek: Int,
    @SerializedName("lesson_number") val lessonNumber: Int,
    @SerializedName("subject_id") val subjectId: Int,
    @SerializedName("subject_name") val subjectName: String,
    @SerializedName("teacher_id") val teacherId: Int? = null,
    @SerializedName("teacher_name") val teacherName: String? = null,
    @SerializedName("room") val room: String? = null,
    @SerializedName("start_time") val startTime: String? = null,
    @SerializedName("end_time") val endTime: String? = null,
    @SerializedName("topic_name") val topicName: String? = null,
    @SerializedName("homework") val homework: String? = null
)

data class HolidayDto(
    @SerializedName("id") val id: Int,
    @SerializedName("name") val name: String? = null,
    @SerializedName("holiday_date") val holidayDate: String? = null,
    @SerializedName("target_classes") val targetClasses: List<Int>? = null,
    @SerializedName("target_levels") val targetLevels: List<Int>? = null
)

data class PollOptionDto(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("option_text") val optionText: String? = null,
    @SerializedName("text") val textFallback: String? = null,
    @SerializedName("vote_count") val voteCount: Int? = null,
    @SerializedName("votes_count") val votesCountFallback: Int? = null,
    @SerializedName("percentage") val percentage: Double? = null,
    @SerializedName("user_voted") val userVoted: Boolean? = null
) {
    val text: String
        get() = optionText ?: textFallback ?: ""
    val votesCount: Int
        get() = voteCount ?: votesCountFallback ?: 0
}

data class AnnouncementDto(
    @SerializedName("id") val id: Int,
    @SerializedName("title") val title: String? = null,
    @SerializedName("content") val content: String? = null,
    @SerializedName("author_name") val authorName: String? = null,
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("is_poll") val isPoll: Boolean = false,
    @SerializedName("poll_options") val pollOptions: List<PollOptionDto>? = null,
    @SerializedName("user_voted_option_id") val userVotedOptionId: Int? = null,
    @SerializedName("image_urls") val imageUrls: List<String>? = null
)

data class VotePollRequest(
    @SerializedName("option_id") val optionId: Int
)

data class MenuIntervalDto(
    @SerializedName("name") val name: String,
    @SerializedName("start_time") val startTime: String? = null,
    @SerializedName("end_time") val endTime: String? = null
)

data class MenuDishDto(
    @SerializedName("name") val name: String,
    @SerializedName("composition") val composition: String? = null,
    @SerializedName("calories") val calories: Int? = null,
    @SerializedName("weight") val weight: String? = null
)

data class MealSectionDto(
    @SerializedName("interval_name") val intervalName: String,
    @SerializedName("dishes") val dishes: List<MenuDishDto> = emptyList()
)

data class DailyMenuResponse(
    @SerializedName("date") val date: String? = null,
    @SerializedName("menu_date") val menuDate: String? = null,
    @SerializedName("source") val source: String? = null,
    @SerializedName("meals") val meals: Map<String, String?>? = null,
    @SerializedName("notes") val notes: String? = null
)

data class CreateMenuCommentRequest(
    @SerializedName("menu_date") val menuDate: String,
    @SerializedName("content") val content: String
)

data class CreateGradeCommentRequest(
    @SerializedName("content") val content: String
)

data class CommentItemDto(
    @SerializedName("id") val id: Int,
    @SerializedName("grade_id") val gradeId: Int? = null,
    @SerializedName("parent_id") val parentId: Int? = null,
    @SerializedName("author_id") val authorId: Int? = null,
    @SerializedName("author_name") val authorName: String? = null,
    @SerializedName("author_role") val authorRole: String? = null,
    @SerializedName("role") val role: String? = null,
    @SerializedName("content") val content: String,
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("type") val type: String? = null, // "GRADE" or "MENU"
    @SerializedName("subject_name") val subjectName: String? = null,
    @SerializedName("grade_value") val gradeValue: String? = null,
    @SerializedName("student_name") val studentName: String? = null,
    @SerializedName("class_name") val className: String? = null,
    @SerializedName("menu_date") val menuDate: String? = null
) {
    val resolvedRole: String?
        get() = role ?: authorRole

    fun isFromParent(currentUserId: Int? = null): Boolean {
        val r = resolvedRole?.uppercase()
        if (r == "PARENT") return true
        if (r == "TEACHER" || r == "ADMIN" || r == "MAIN_TEACHER" || r == "SUBJECT_TEACHER") return false
        if (currentUserId != null && authorId != null && authorId == currentUserId) return true
        return false
    }
}

data class ClubScheduleItemDto(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("day_of_week") val dayOfWeek: Int = 1,
    @SerializedName("start_time") val startTime: String = "",
    @SerializedName("end_time") val endTime: String = ""
)

data class ClubStudentItemDto(
    @SerializedName("student_id") val studentId: Int = 0,
    @SerializedName("status") val status: String = "NONE"
)

data class ClubDto(
    @SerializedName("id") val id: Int,
    @SerializedName("name") val name: String,
    @SerializedName("description") val description: String? = null,
    @SerializedName("subject_name") val subjectName: String? = null,
    @SerializedName("teacher_name") val teacherName: String? = null,
    @SerializedName("status") val status: String? = null, // "APPROVED", "PENDING", "NONE"
    @SerializedName("schedule_text") val scheduleText: String? = null,
    @SerializedName("schedules") val schedules: List<ClubScheduleItemDto>? = null,
    @SerializedName("students") val students: List<ClubStudentItemDto>? = null
)

data class ClubGradeDto(
    @SerializedName("id") val id: Int,
    @SerializedName("club_id") val clubId: Int,
    @SerializedName("club_name") val clubName: String? = null,
    @SerializedName("student_id") val studentId: Int,
    @SerializedName("student_name") val studentName: String? = null,
    @SerializedName("class_name") val className: String? = null,
    @SerializedName("lesson_date") val lessonDate: String = "",
    @SerializedName("attendance") val attendance: String = "PRESENT",
    @SerializedName("score_value") val scoreValue: String? = null,
    @SerializedName("feedback") val feedback: String? = null
)

data class BookDto(
    @SerializedName("id") val id: Int,
    @SerializedName("title") val title: String,
    @SerializedName("author") val author: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("cover_url") val coverUrl: String? = null,
    @SerializedName("file_url") val fileUrl: String? = null,
    @SerializedName("download_link") val downloadLink: String? = null,
    @SerializedName("pdf_url") val pdfUrl: String? = null,
    @SerializedName("level") val level: Int? = null,
    @SerializedName("target_levels") val targetLevels: List<Int>? = null,
    @SerializedName("category") val category: String? = null,
    @SerializedName("category_name") val categoryName: String? = null,
    @SerializedName("location") val location: String? = null,
    @SerializedName("location_in_school") val locationInSchool: String? = null
)

data class ReadingAssignmentDto(
    @SerializedName("id") val id: Int,
    @SerializedName("assignment_id") val assignmentId: Int,
    @SerializedName("assignment_title") val assignmentTitle: String,
    @SerializedName("start_date") val startDate: String,
    @SerializedName("end_date") val endDate: String,
    @SerializedName("book_id") val bookId: Int,
    @SerializedName("book_title") val bookTitle: String? = null,
    @SerializedName("book_author") val bookAuthor: String? = null,
    @SerializedName("book_description") val bookDescription: String? = null,
    @SerializedName("cover_url") val coverUrl: String? = null,
    @SerializedName("download_link") val downloadLink: String? = null,
    @SerializedName("location_in_school") val locationInSchool: String? = null,
    @SerializedName("category_name") val categoryName: String? = null,
    @SerializedName("student_id") val studentId: Int,
    @SerializedName("student_name") val studentName: String? = null,
    @SerializedName("status") val status: String = "assigned",
    @SerializedName("grade_value") val gradeValue: String? = null,
    @SerializedName("numeric_value") val numericValue: Double? = null,
    @SerializedName("teacher_feedback") val teacherFeedback: String? = null,
    @SerializedName("graded_at") val gradedAt: String? = null
)

data class NextChargeDto(
    @SerializedName("amount") val amount: Double? = null,
    @SerializedName("charge_date") val chargeDate: String? = null
)

data class TransactionDto(
    @SerializedName("id") val id: Int,
    @SerializedName("amount") val amount: Double? = 0.0,
    @SerializedName("type") val type: String? = null, // "DEPOSIT", "FEE"
    @SerializedName("description") val description: String? = null,
    @SerializedName("created_at") val createdAt: String? = null
)

data class AiReportResponse(
    @SerializedName("report") val report: AiWeeklyReportDto? = null
)

data class AiWeeklyReportDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("student_id") val studentId: Int,
    @SerializedName("year") val year: Int? = null,
    @SerializedName("week_number") val weekNumber: Int? = null,
    @SerializedName("start_date") val startDate: String? = null,
    @SerializedName("end_date") val endDate: String? = null,
    @SerializedName("report_text") val reportText: String? = null,
    @SerializedName("summary_json") val summaryJson: Map<String, Any>? = null,
    @SerializedName("created_at") val createdAt: String? = null
)

data class ParentGateDayDto(
    @SerializedName("date") val date: String,
    @SerializedName("incoming_time") val incomingTime: String? = null,
    @SerializedName("outgoing_time") val outgoingTime: String? = null,
    @SerializedName("late_minutes") val lateMinutes: Int = 0,
    @SerializedName("is_inside") val isInside: Boolean = false
)

data class ParentGateAttendanceResponse(
    @SerializedName("enabled") val enabled: Boolean = false,
    @SerializedName("mapped") val mapped: Boolean = false,
    @SerializedName("today") val today: ParentGateDayDto? = null,
    @SerializedName("history") val history: List<ParentGateDayDto> = emptyList()
)
