package uz.farzandim.teacher.data.model

import com.google.gson.annotations.SerializedName

// ── Schedule & Holidays ──
data class SchedulePeriodDto(
    @SerializedName("start_date") val startDate: String,
    @SerializedName("end_date") val endDate: String
)

data class SaveScheduleLessonDto(
    @SerializedName("day_of_week") val dayOfWeek: Int,
    @SerializedName("lesson_number") val lessonNumber: Int,
    @SerializedName("subject_id") val subjectId: Int,
    @SerializedName("room") val room: String = ""
)

data class SaveScheduleRequest(
    @SerializedName("start_date") val startDate: String,
    @SerializedName("end_date") val endDate: String,
    @SerializedName("original_start_date") val originalStartDate: String? = null,
    @SerializedName("lessons") val lessons: List<SaveScheduleLessonDto>
)

data class ScheduleExceptionDto(
    @SerializedName("id") val id: Int,
    @SerializedName("class_id") val classId: Int,
    @SerializedName("date") val date: String,
    @SerializedName("lesson_number") val lessonNumber: Int,
    @SerializedName("subject_id") val subjectId: Int? = null,
    @SerializedName("subject_name") val subjectName: String? = null,
    @SerializedName("teacher_id") val teacherId: Int? = null,
    @SerializedName("teacher_name") val teacherName: String? = null,
    @SerializedName("reason") val reason: String? = null,
    @SerializedName("is_deleted") val isDeleted: Boolean = false,
    @SerializedName("created_at") val createdAt: String? = null
)

data class SaveScheduleExceptionRequest(
    @SerializedName("date") val date: String,
    @SerializedName("lesson_number") val lessonNumber: Int,
    @SerializedName("subject_id") val subjectId: Int? = null,
    @SerializedName("teacher_id") val teacherId: Int? = null,
    @SerializedName("reason") val reason: String = ""
)

data class SchoolHolidayDto(
    @SerializedName("id") val id: Int,
    // Backend (models.SchoolHoliday) "holiday_date" qaytaradi; Gson null qo'yishi mumkin — nullable.
    @SerializedName(value = "holiday_date", alternate = ["date"]) val date: String?,
    @SerializedName("name") val name: String?
)

// ── Lesson Plans ("Ish reja") ──
data class LessonPlanMetaResponse(
    @SerializedName("classes") val classes: List<ClassItem> = emptyList(),
    @SerializedName("subjects") val subjects: List<SubjectItem> = emptyList()
)

data class ClassSubjectsResponse(
    @SerializedName("class_id") val classId: Int,
    @SerializedName("is_main_teacher") val isMainTeacher: Boolean = false,
    @SerializedName("subjects") val subjects: List<SubjectItem> = emptyList()
)

data class LessonPlanSlotDto(
    @SerializedName("id") val id: String,
    @SerializedName("date") val date: String,
    @SerializedName("display_date") val displayDate: String = "",
    @SerializedName("day_letter") val dayLetter: String = "",
    @SerializedName("day_of_week") val dayOfWeek: Int = 1,
    @SerializedName("lesson_number") val lessonNumber: Int = 1,
    @SerializedName("topic_name") val topicName: String = "",
    @SerializedName("notes") val notes: String? = null,
    @SerializedName("homework") val homework: String? = null,
    @SerializedName("plan_id") val planId: Int? = null,
    @SerializedName("is_exception") val isException: Boolean = false
)

data class LessonPlanSlotsResponse(
    @SerializedName("class_id") val classId: Int,
    @SerializedName("subject_id") val subjectId: Int,
    @SerializedName("start_date") val startDate: String,
    @SerializedName("end_date") val endDate: String,
    @SerializedName("total_slots") val totalSlots: Int = 0,
    @SerializedName("slots") val slots: List<LessonPlanSlotDto> = emptyList()
)

data class BatchLessonPlanItem(
    @SerializedName("start_date") val startDate: String,
    @SerializedName("day_of_week") val dayOfWeek: Int? = null,
    @SerializedName("lesson_number") val lessonNumber: Int? = null,
    @SerializedName("topic_name") val topicName: String,
    @SerializedName("notes") val notes: String = "",
    @SerializedName("homework") val homework: String = ""
)

data class BatchLessonPlanRequest(
    @SerializedName("class_id") val classId: Int,
    @SerializedName("subject_id") val subjectId: Int,
    @SerializedName("start_date_from") val startDateFrom: String,
    @SerializedName("start_date_to") val startDateTo: String,
    @SerializedName("overwrite") val overwrite: Boolean = true,
    @SerializedName("items") val items: List<BatchLessonPlanItem>
)

data class BatchLessonPlanResponse(
    @SerializedName("success") val success: Boolean = true,
    @SerializedName("message") val message: String? = null,
    @SerializedName("saved_count") val savedCount: Int = 0
)

data class DateRangePresetDto(
    @SerializedName("id") val id: Int,
    @SerializedName("name") val name: String,
    @SerializedName("start_date") val startDate: String,
    @SerializedName("end_date") val endDate: String,
    @SerializedName("category") val category: String? = null
)

// ── Students & Parents ──
data class TenantUserDto(
    @SerializedName("id") val id: Int,
    @SerializedName("student_id") val studentId: Int? = null,
    @SerializedName("first_name") val firstName: String,
    @SerializedName("last_name") val lastName: String,
    @SerializedName("middle_name") val middleName: String? = null,
    @SerializedName("email") val email: String? = null,
    @SerializedName("phone") val phone: String? = null,
    @SerializedName("passport") val passport: String? = null,
    @SerializedName("role_name") val roleName: String? = null,
    @SerializedName("class_id") val classId: Int? = null,
    @SerializedName("class_name") val className: String? = null,
    @SerializedName("student_name") val studentName: String? = null,
    @SerializedName("address") val address: String? = null,
    @SerializedName("birthdate") val birthdate: String? = null,
    @SerializedName("enrollment_date") val enrollmentDate: String? = null,
    @SerializedName("ina") val ina: String? = null,
    @SerializedName("photo_url") val photoUrl: String? = null,
    @SerializedName("relation_type") val relationType: String? = null,
    @SerializedName("app_status") val appStatus: String? = null,
    @SerializedName("active_access_code") val activeAccessCode: String? = null,
    @SerializedName("active_code_expires_at") val activeCodeExpiresAt: String? = null,
    @SerializedName("parents_count") val parentsCount: Int? = null,
    @SerializedName("avg_grade") val avgGrade: Double? = null,
    @SerializedName("is_deleted") val isDeleted: Boolean = false,
    @SerializedName("deleted_at") val deletedAt: String? = null
) {
    val realStudentId: Int get() = studentId ?: id
    val fullName: String get() = "$lastName $firstName".trim()
}

data class CreateStudentRequest(
    @SerializedName("first_name") val firstName: String,
    @SerializedName("last_name") val lastName: String,
    @SerializedName("middle_name") val middleName: String? = null,
    @SerializedName("birthdate") val birthdate: String? = null,
    @SerializedName("enrollment_date") val enrollmentDate: String? = null,
    @SerializedName("ina") val ina: String? = null,
    @SerializedName("passport") val passport: String? = null,
    @SerializedName("address") val address: String? = null
)

data class UpdateStudentRequest(
    @SerializedName("first_name") val firstName: String,
    @SerializedName("last_name") val lastName: String,
    @SerializedName("middle_name") val middleName: String? = null,
    @SerializedName("birthdate") val birthdate: String? = null,
    @SerializedName("enrollment_date") val enrollmentDate: String? = null,
    @SerializedName("ina") val ina: String? = null,
    @SerializedName("passport") val passport: String? = null,
    @SerializedName("address") val address: String? = null
)

data class LeavingDateRequest(
    @SerializedName("leaving_date") val leavingDate: String
)

data class TransferStudentsRequest(
    @SerializedName("student_ids") val studentIds: List<Int>
)

data class StudentParentDto(
    @SerializedName("id") val id: Int,
    @SerializedName("first_name") val firstName: String,
    @SerializedName("last_name") val lastName: String,
    @SerializedName("middle_name") val middleName: String? = null,
    @SerializedName("phone") val phone: String? = null,
    @SerializedName("passport") val passport: String? = null,
    @SerializedName("email") val email: String? = null,
    @SerializedName("relation_type") val relationType: String? = null,
    @SerializedName("created_at") val createdAt: String? = null
) {
    val fullName: String get() = "$lastName $firstName".trim()
}

data class CreateParentRequest(
    @SerializedName("first_name") val firstName: String,
    @SerializedName("last_name") val lastName: String,
    @SerializedName("middle_name") val middleName: String? = null,
    @SerializedName("passport") val passport: String,
    @SerializedName("phone") val phone: String? = null,
    @SerializedName("password") val password: String = "",
    @SerializedName("relation_type") val relationType: String? = null
)

data class CreateParentResponse(
    @SerializedName("message") val message: String? = null,
    @SerializedName("parent_id") val parentId: Int = 0,
    @SerializedName("is_new_user") val isNewUser: Boolean = false,
    @SerializedName("access_code") val accessCode: String? = null,
    @SerializedName("expires_at") val expiresAt: String? = null
)

data class ParentAccessCodeResponse(
    @SerializedName("parent_id") val parentId: Int = 0,
    @SerializedName("parent_name") val parentName: String? = null,
    @SerializedName("phone") val phone: String? = null,
    @SerializedName("code") val code: String? = null,
    @SerializedName("expires_at") val expiresAt: String? = null,
    @SerializedName("active") val active: Boolean = false
)

data class UpdateParentRequest(
    @SerializedName("first_name") val firstName: String? = null,
    @SerializedName("last_name") val lastName: String? = null,
    @SerializedName("middle_name") val middleName: String? = null,
    @SerializedName("passport") val passport: String? = null,
    @SerializedName("phone") val phone: String? = null,
    @SerializedName("password") val password: String? = null
)

data class CheckPassportsRequest(
    @SerializedName("passports") val passports: List<String>
)

data class PassportChildInfo(
    @SerializedName("student_id") val studentId: Int,
    @SerializedName("full_name") val fullName: String,
    @SerializedName("class_name") val className: String? = null
)

data class PassportCheckMatch(
    @SerializedName("parent_id") val parentId: Int,
    @SerializedName("first_name") val firstName: String,
    @SerializedName("last_name") val lastName: String,
    @SerializedName("middle_name") val middleName: String? = null,
    @SerializedName("phone") val phone: String? = null,
    @SerializedName("passport") val passport: String? = null,
    @SerializedName("children") val children: List<PassportChildInfo> = emptyList()
)

// ── Comments Feed & Menu Comments ──
data class CommentFeedItemDto(
    @SerializedName("id") val id: Int,
    @SerializedName("type") val type: String, // "GRADE" | "MENU"
    @SerializedName("grade_id") val gradeId: Int? = null,
    @SerializedName("parent_id") val parentId: Int? = null,
    @SerializedName("author_id") val authorId: Int,
    @SerializedName("content") val content: String,
    @SerializedName("is_read") val isRead: Boolean = true,
    @SerializedName("read_at") val readAt: String? = null,
    @SerializedName("created_at") val createdAt: String,
    @SerializedName("author_name") val authorName: String? = null,
    @SerializedName("subject_name") val subjectName: String? = null,
    @SerializedName("grade_value") val gradeValue: String? = null,
    @SerializedName("student_name") val studentName: String? = null,
    @SerializedName("class_name") val className: String? = null,
    @SerializedName("menu_date") val menuDate: String? = null
)

data class MenuCommentDto(
    @SerializedName("id") val id: Int,
    @SerializedName("author_id") val authorId: Int,
    @SerializedName("author_name") val authorName: String? = null,
    @SerializedName("role") val role: String? = null,
    @SerializedName("content") val content: String,
    @SerializedName("is_read") val isRead: Boolean = true,
    @SerializedName("read_at") val readAt: String? = null,
    @SerializedName("created_at") val createdAt: String
)

data class CreateMenuCommentRequest(
    @SerializedName("menu_date") val menuDate: String,
    @SerializedName("content") val content: String,
    @SerializedName("parent_id") val parentId: Int
)

data class MarkMenuCommentsReadRequest(
    @SerializedName("menu_date") val menuDate: String,
    @SerializedName("parent_id") val parentId: Int
)

// ── Announcements & Polls ──
data class PollOptionDto(
    @SerializedName("id") val id: Int,
    @SerializedName("option_text") val optionText: String,
    @SerializedName("vote_count") val voteCount: Int = 0,
    @SerializedName("user_voted") val userVoted: Boolean = false
)

data class AnnouncementDto(
    @SerializedName("id") val id: Int,
    @SerializedName("title") val title: String,
    @SerializedName("content") val content: String,
    @SerializedName("author_id") val authorId: Int,
    @SerializedName("author_name") val authorName: String? = null,
    @SerializedName("is_poll") val isPoll: Boolean = false,
    @SerializedName("is_draft") val isDraft: Boolean = false,
    @SerializedName("send_web") val sendWeb: Boolean = true,
    @SerializedName("send_telegram") val sendTelegram: Boolean = true,
    @SerializedName("views_count") val viewsCount: Int = 0,
    @SerializedName("poll_options") val pollOptions: List<PollOptionDto>? = null,
    @SerializedName("image_urls") val imageUrls: List<String>? = null,
    @SerializedName("class_ids") val classIds: List<Int>? = null,
    @SerializedName("level_ids") val levelIds: List<Int>? = null,
    @SerializedName("student_ids") val studentIds: List<Int>? = null,
    @SerializedName("created_at") val createdAt: String
)

data class CreateAnnouncementRequest(
    @SerializedName("title") val title: String,
    @SerializedName("content") val content: String,
    @SerializedName("class_ids") val classIds: List<Int>? = null,
    @SerializedName("level_ids") val levelIds: List<Int>? = null,
    @SerializedName("student_ids") val studentIds: List<Int>? = null,
    @SerializedName("is_poll") val isPoll: Boolean = false,
    @SerializedName("options") val options: List<String>? = null,
    @SerializedName("is_draft") val isDraft: Boolean = false,
    @SerializedName("send_web") val sendWeb: Boolean = true,
    @SerializedName("send_telegram") val sendTelegram: Boolean = true
)

data class PollVoterDto(
    @SerializedName("vote_id") val voteId: Int,
    @SerializedName("option_id") val optionId: Int,
    @SerializedName("option_text") val optionText: String,
    @SerializedName("user_id") val userId: Int,
    @SerializedName("full_name") val fullName: String,
    @SerializedName("phone") val phone: String? = null,
    @SerializedName("children_info") val childrenInfo: String? = null,
    @SerializedName("student_class_name") val studentClassName: String? = null,
    @SerializedName("created_at") val createdAt: String? = null
)

data class PollNonVoterDto(
    @SerializedName("user_id") val userId: Int,
    @SerializedName("full_name") val fullName: String,
    @SerializedName("phone") val phone: String = "",
    @SerializedName("telegram_id") val telegramId: String? = null,
    @SerializedName("has_telegram") val hasTelegram: Boolean = false,
    @SerializedName("children_info") val childrenInfo: String = ""
)

data class PollNonVotersResponse(
    @SerializedName("announcement_id") val announcementId: Int = 0,
    @SerializedName("non_voters") val nonVoters: List<PollNonVoterDto> = emptyList(),
    @SerializedName("count") val count: Int = 0
)

data class PollRemindResponse(
    @SerializedName("announcement_id") val announcementId: Int = 0,
    @SerializedName("total_non_voters") val totalNonVoters: Int = 0,
    @SerializedName("telegram_queued") val telegramQueued: Int = 0
)

// ── Clubs ("To'garaklar") ──
data class ClubScheduleDto(
    @SerializedName("id") val id: Int,
    @SerializedName("day_of_week") val dayOfWeek: Int,
    @SerializedName("start_time") val startTime: String,
    @SerializedName("end_time") val endTime: String
)

data class ClubDto(
    @SerializedName("id") val id: Int,
    @SerializedName("name") val name: String,
    @SerializedName("subject_id") val subjectId: Int,
    @SerializedName("subject_name") val subjectName: String? = null,
    @SerializedName("teacher_id") val teacherId: Int,
    @SerializedName("teacher_name") val teacherName: String? = null,
    @SerializedName("room") val room: String? = null,
    @SerializedName("students_count") val studentsCount: Int = 0,
    @SerializedName("graded_today") val gradedToday: Boolean = false,
    @SerializedName("allowed_class_levels") val allowedClassLevels: List<Int>? = null,
    @SerializedName("schedules") val schedules: List<ClubScheduleDto>? = null
)

data class CreateClubRequest(
    @SerializedName("name") val name: String,
    @SerializedName("subject_id") val subjectId: Int,
    @SerializedName("room") val room: String = "",
    @SerializedName("allowed_class_levels") val allowedClassLevels: List<Int>
)

data class ClubStudentDto(
    @SerializedName("id") val id: Int,
    @SerializedName("club_id") val clubId: Int,
    @SerializedName("student_id") val studentId: Int,
    @SerializedName("student_name") val studentName: String,
    @SerializedName("class_name") val className: String? = null,
    @SerializedName("status") val status: String // "PENDING" | "APPROVED"
)

data class ClubStudentActionRequest(
    @SerializedName("student_id") val studentId: Int
)

data class CreateClubScheduleRequest(
    @SerializedName("day_of_week") val dayOfWeek: Int,
    @SerializedName("start_time") val startTime: String,
    @SerializedName("end_time") val endTime: String
)

data class ClubGradeDto(
    @SerializedName("id") val id: Int? = null,
    @SerializedName("club_id") val clubId: Int? = null,
    @SerializedName("student_id") val studentId: Int,
    @SerializedName("student_name") val studentName: String? = null,
    @SerializedName("class_name") val className: String? = null,
    @SerializedName("lesson_date") val lessonDate: String? = null,
    @SerializedName("attendance") val attendance: String? = null, // "PRESENT" | "ABSENT" | "EXCUSED"
    @SerializedName("score_value") val scoreValue: String? = null,
    @SerializedName("feedback") val feedback: String? = null
)

data class SaveClubGradeItem(
    @SerializedName("student_id") val studentId: Int,
    @SerializedName("attendance") val attendance: String = "PRESENT",
    @SerializedName("score_value") val scoreValue: String = "",
    @SerializedName("feedback") val feedback: String = ""
)

data class SaveClubGradesBatchRequest(
    @SerializedName("lesson_date") val lessonDate: String,
    @SerializedName("topic") val topic: String = "",
    @SerializedName("grades") val grades: List<SaveClubGradeItem>
)

data class ClubTopicResponse(
    @SerializedName("club_id") val clubId: Int = 0,
    @SerializedName("lesson_date") val lessonDate: String = "",
    @SerializedName("topic") val topic: String = ""
)

// ── Library & Reading Assignments ──
data class BookCategoryDto(
    @SerializedName("id") val id: Int,
    @SerializedName("name") val name: String,
    @SerializedName("description") val description: String? = null
)

data class BookDto(
    @SerializedName("id") val id: Int,
    @SerializedName("title") val title: String,
    @SerializedName("author") val author: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("category_id") val categoryId: Int? = null,
    @SerializedName("category_name") val categoryName: String? = null,
    @SerializedName("location_in_school") val locationInSchool: String? = null,
    @SerializedName("file_url") val fileUrl: String? = null,
    @SerializedName("download_link") val downloadLink: String? = null
)

data class TargetPresetDto(
    @SerializedName("id") val id: Int,
    @SerializedName("name") val name: String,
    @SerializedName("target_levels") val targetLevels: List<Int>? = null,
    @SerializedName("target_classes") val targetClasses: List<Int>? = null,
    @SerializedName("target_students") val targetStudents: List<Int>? = null
)

data class ReadingAssignmentDto(
    @SerializedName("id") val id: Int,
    @SerializedName("title") val title: String,
    @SerializedName("teacher_id") val teacherId: Int,
    @SerializedName("teacher_name") val teacherName: String? = null,
    @SerializedName("start_date") val startDate: String,
    @SerializedName("end_date") val endDate: String,
    @SerializedName("description") val description: String? = null,
    @SerializedName("books") val books: List<BookDto>? = null,
    @SerializedName("total_students") val totalStudents: Int = 0,
    @SerializedName("completed_count") val completedCount: Int = 0,
    @SerializedName("avg_grade") val avgGrade: Double? = null,
    @SerializedName("class_names") val classNames: List<String>? = null
)

data class CreateReadingAssignmentRequest(
    @SerializedName("title") val title: String,
    @SerializedName("start_date") val startDate: String,
    @SerializedName("end_date") val endDate: String,
    @SerializedName("description") val description: String? = null,
    @SerializedName("book_ids") val bookIds: List<Int>,
    @SerializedName("student_ids") val studentIds: List<Int>
)

data class ReadingStudentBookDto(
    @SerializedName("id") val id: Int? = null,
    @SerializedName("assignment_id") val assignmentId: Int,
    @SerializedName("book_id") val bookId: Int,
    @SerializedName("student_id") val studentId: Int,
    @SerializedName("student_name") val studentName: String,
    @SerializedName("class_name") val className: String? = null,
    @SerializedName("status") val status: String? = null, // assigned | reading | completed | graded
    @SerializedName("grade_value") val gradeValue: String? = null,
    @SerializedName("teacher_feedback") val teacherFeedback: String? = null
)

data class ReadingAssignmentDetailDto(
    @SerializedName("id") val id: Int,
    @SerializedName("title") val title: String,
    @SerializedName("start_date") val startDate: String,
    @SerializedName("end_date") val endDate: String,
    @SerializedName("description") val description: String? = null,
    @SerializedName("books") val books: List<BookDto>? = null,
    @SerializedName("students") val students: List<ReadingStudentBookDto>? = null
)

data class GradeReadingBookRequest(
    @SerializedName("assignment_id") val assignmentId: Int,
    @SerializedName("book_id") val bookId: Int,
    @SerializedName("student_id") val studentId: Int,
    @SerializedName("status") val status: String,
    @SerializedName("grade_value") val gradeValue: String? = null,
    @SerializedName("teacher_feedback") val teacherFeedback: String? = null
)

// ── Teacher Profile ──
data class UpdateTeacherProfileRequest(
    @SerializedName("first_name") val firstName: String,
    @SerializedName("last_name") val lastName: String,
    @SerializedName("middle_name") val middleName: String? = null,
    @SerializedName("phone") val phone: String? = null
)

// ── Schedule Bell Times, Conflicts & Comment Unread Count ──
data class BellTimeItemDto(
    @SerializedName("lesson_number") val lessonNumber: Int,
    @SerializedName("start_time") val startTime: String,
    @SerializedName("end_time") val endTime: String
)

data class BellTimesResponse(
    @SerializedName("bell_times") val bellTimes: List<BellTimeItemDto> = emptyList()
)

data class SaveBellTimesRequest(
    @SerializedName("bell_times") val bellTimes: List<BellTimeItemDto>
)

data class CheckScheduleConflictsRequest(
    @SerializedName("start_date") val startDate: String,
    @SerializedName("end_date") val endDate: String,
    @SerializedName("lessons") val lessons: List<SaveScheduleLessonDto>
)

data class ScheduleConflictItemDto(
    @SerializedName("type") val type: String = "",
    @SerializedName("day_of_week") val dayOfWeek: Int = 0,
    @SerializedName("lesson_number") val lessonNumber: Int = 0,
    @SerializedName("conflict_class_name") val conflictClassName: String = "",
    @SerializedName("subject_name") val subjectName: String = "",
    @SerializedName("teacher_name") val teacherName: String? = null,
    @SerializedName("room") val room: String? = null,
    @SerializedName("message") val message: String = ""
)

data class CheckScheduleConflictsResponse(
    @SerializedName("conflicts") val conflicts: List<ScheduleConflictItemDto> = emptyList(),
    @SerializedName("has_conflicts") val hasConflicts: Boolean = false
)

data class UnreadCommentsCountResponse(
    @SerializedName("grade_unread") val gradeUnread: Int = 0,
    @SerializedName("menu_unread") val menuUnread: Int = 0,
    @SerializedName("total_unread") val totalUnread: Int = 0
)
