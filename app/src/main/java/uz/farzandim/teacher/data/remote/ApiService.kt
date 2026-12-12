package uz.farzandim.teacher.data.remote

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.*
import retrofit2.http.Streaming
import uz.farzandim.teacher.data.model.*

interface ApiService {

    // 1. Schools List & Auth
    @GET("api/public/schools")
    suspend fun getSchools(): Response<List<SchoolDto>>

    @POST("api/schools/login")
    suspend fun login(
        @Body request: LoginRequest
    ): Response<LoginResponse>

    @POST("api/schools/refresh")
    suspend fun refreshToken(
        @Body request: RefreshTokenRequest
    ): Response<RefreshTokenResponse>

    @POST("api/schools/change-password")
    suspend fun changePassword(
        @Body request: ChangePasswordRequest
    ): Response<Map<String, Any>>

    @PUT("api/schools/teachers/{id}")
    suspend fun updateTeacherProfile(
        @Path("id") teacherId: Int,
        @Body request: UpdateTeacherProfileRequest
    ): Response<TenantUserDto>

    // 2. Schedule & Holidays
    @GET("api/schools/teachers/today-lessons")
    suspend fun getTeacherTodayLessons(
        @Query("date") date: String
    ): Response<TodayLessonsResponse>

    @GET("api/schools/holidays")
    suspend fun getHolidays(): Response<List<SchoolHolidayDto>>

    @GET("api/schools/classes")
    suspend fun getClasses(): Response<List<ClassItem>>

    @GET("api/schools/classes/{id}/schedule")
    suspend fun getClassSchedule(
        @Path("id") classId: Int,
        @Query("date") date: String? = null,
        @Query("start_date") startDate: String? = null
    ): Response<List<ClassScheduleItemDto>>

    @GET("api/schools/classes/{id}/schedule-periods")
    suspend fun getSchedulePeriods(
        @Path("id") classId: Int
    ): Response<List<SchedulePeriodDto>>

    @POST("api/schools/classes/{id}/schedule")
    suspend fun saveClassSchedule(
        @Path("id") classId: Int,
        @Body request: SaveScheduleRequest
    ): Response<Map<String, Any>>

    @GET("api/schools/classes/{id}/schedule-exceptions")
    suspend fun getScheduleExceptions(
        @Path("id") classId: Int
    ): Response<List<ScheduleExceptionDto>>

    @POST("api/schools/classes/{id}/schedule-exceptions")
    suspend fun saveScheduleException(
        @Path("id") classId: Int,
        @Body request: SaveScheduleExceptionRequest
    ): Response<Map<String, Any>>

    @DELETE("api/schools/classes/{id}/schedule-exceptions/{exceptionId}")
    suspend fun deleteScheduleException(
        @Path("id") classId: Int,
        @Path("exceptionId") exceptionId: Int
    ): Response<Map<String, Any>>

    // 3. Lesson Plans ("Ish reja")
    @GET("api/schools/lesson-plans")
    suspend fun getLessonPlans(
        @Query("class_id") classId: Int,
        @Query("subject_id") subjectId: Int,
        @Query("start_date_from") startDateFrom: String,
        @Query("start_date_to") startDateTo: String
    ): Response<List<LessonPlanDto>>

    @GET("api/schools/lesson-plans/meta")
    suspend fun getLessonPlanMeta(): Response<LessonPlanMetaResponse>

    @GET("api/schools/lesson-plans/class-subjects")
    suspend fun getLessonPlanClassSubjects(
        @Query("class_id") classId: Int
    ): Response<ClassSubjectsResponse>

    @GET("api/schools/lesson-plans/slots")
    suspend fun getLessonPlanSlots(
        @Query("class_id") classId: Int,
        @Query("subject_id") subjectId: Int,
        @Query("start_date") startDate: String,
        @Query("end_date") endDate: String
    ): Response<LessonPlanSlotsResponse>

    @POST("api/schools/lesson-plans")
    suspend fun createLessonPlan(
        @Body request: SaveLessonPlanRequest
    ): Response<SaveLessonPlanResponse>

    @PUT("api/schools/lesson-plans/{id}")
    suspend fun updateLessonPlan(
        @Path("id") id: Int,
        @Body request: SaveLessonPlanRequest
    ): Response<SaveLessonPlanResponse>

    @POST("api/schools/lesson-plans/batch")
    suspend fun batchSaveLessonPlans(
        @Body request: BatchLessonPlanRequest
    ): Response<BatchLessonPlanResponse>

    @GET("api/schools/date-range-presets")
    suspend fun getDateRangePresets(
        @Query("category") category: String? = "schedule"
    ): Response<List<DateRangePresetDto>>

    @GET("api/schools/classes/{id}/journal-adjacent")
    suspend fun getJournalAdjacentLesson(
        @Path("id") classId: Int,
        @Query("subject_id") subjectId: Int,
        @Query("lesson_number") lessonNumber: Int,
        @Query("date") date: String,
        @Query("direction") direction: String
    ): Response<JournalAdjacentResponse>

    // 4. Students, Parents & Subjects
    @GET("api/schools/users")
    suspend fun getStudents(
        @Query("role") role: String = "STUDENT",
        @Query("class_id") classId: Int,
        @Query("date") date: String? = null
    ): Response<List<StudentItem>>

    @GET("api/schools/users")
    suspend fun getTenantUsers(
        @Query("role") role: String,
        @Query("class_id") classId: Int? = null,
        @Query("status") status: String? = null,
        @Query("search") search: String? = null
    ): Response<List<TenantUserDto>>

    @POST("api/schools/classes/{id}/students")
    suspend fun createClassStudent(
        @Path("id") classId: Int,
        @Body request: CreateStudentRequest
    ): Response<TenantUserDto>

    @PUT("api/schools/students/{id}")
    suspend fun updateStudent(
        @Path("id") studentId: Int,
        @Body request: UpdateStudentRequest
    ): Response<TenantUserDto>

    @PUT("api/schools/students/{id}/leaving-date")
    suspend fun setStudentLeavingDate(
        @Path("id") studentId: Int,
        @Body request: LeavingDateRequest
    ): Response<Map<String, Any>>

    @POST("api/schools/students/{id}/restore")
    suspend fun restoreStudent(
        @Path("id") studentId: Int
    ): Response<Map<String, Any>>

    @POST("api/schools/classes/{id}/transfer-students")
    suspend fun transferStudents(
        @Path("id") targetClassId: Int,
        @Body request: TransferStudentsRequest
    ): Response<Map<String, Any>>

    @GET("api/schools/students/{id}/parents")
    suspend fun getStudentParents(
        @Path("id") studentId: Int
    ): Response<List<StudentParentDto>>

    @POST("api/schools/students/{id}/parents")
    suspend fun createAndLinkParent(
        @Path("id") studentId: Int,
        @Body request: CreateParentRequest
    ): Response<CreateParentResponse>

    @DELETE("api/schools/students/{id}/parents/{parentId}")
    suspend fun unlinkParent(
        @Path("id") studentId: Int,
        @Path("parentId") parentId: Int
    ): Response<Map<String, Any>>

    @PUT("api/schools/parents/{parentId}")
    suspend fun updateParent(
        @Path("parentId") parentId: Int,
        @Body request: UpdateParentRequest
    ): Response<StudentParentDto>

    @POST("api/schools/parents/check-passports")
    suspend fun checkParentPassports(
        @Body request: CheckPassportsRequest
    ): Response<Map<String, PassportCheckMatch>>

    @GET("api/schools/subjects")
    suspend fun getSubjects(): Response<List<SubjectItem>>

    // 5. Grading Systems & Grades
    @GET("api/schools/grading-systems")
    suspend fun getGradingSystems(): Response<List<GradingSystemItem>>

    @GET("api/schools/grading-systems/active")
    suspend fun getActiveGradingSystem(): Response<GradingSystemItem>

    @GET("api/schools/grades")
    suspend fun getGrades(
        @Query("class_id") classId: Int? = null,
        @Query("subject_id") subjectId: Int? = null,
        @Query("student_id") studentId: Int? = null,
        @Query("status") status: String? = null,
        @Query("start_date") startDate: String? = null,
        @Query("end_date") endDate: String? = null
    ): Response<List<GradeResponse>>

    @POST("api/schools/grades/batch")
    suspend fun batchCreateGrades(
        @Body request: BatchCreateGradesRequest
    ): Response<List<GradeResponse>>

    @POST("api/schools/grades")
    suspend fun createGrade(
        @Body request: CreateGradeRequest
    ): Response<GradeResponse>

    @PUT("api/schools/grades/{id}")
    suspend fun updateGrade(
        @Path("id") gradeId: Int,
        @Body request: CreateGradeRequest
    ): Response<GradeResponse>

    @DELETE("api/schools/grades/{id}")
    suspend fun deleteGrade(
        @Path("id") gradeId: Int
    ): Response<Map<String, Any>>

    @POST("api/schools/grades/change-status")
    suspend fun changeGradeStatus(
        @Body request: ChangeGradeStatusRequest
    ): Response<Map<String, Any>>

    // 6. Comments & Feedback
    @GET("api/schools/comments/feed")
    suspend fun getCommentsFeed(): Response<List<CommentFeedItemDto>>

    @GET("api/schools/grades/{id}/comments")
    suspend fun getGradeComments(
        @Path("id") gradeId: Int
    ): Response<List<GradeCommentItem>>

    @POST("api/schools/grades/{id}/comments")
    suspend fun createGradeComment(
        @Path("id") gradeId: Int,
        @Body request: CreateCommentRequest
    ): Response<GradeCommentItem>

    @GET("api/schools/menu/comments")
    suspend fun getMenuComments(
        @Query("menu_date") menuDate: String,
        @Query("parent_id") parentId: Int
    ): Response<List<MenuCommentDto>>

    @POST("api/schools/menu/comments")
    suspend fun createMenuComment(
        @Body request: CreateMenuCommentRequest
    ): Response<MenuCommentDto>

    // 7. Announcements & Polls
    @GET("api/schools/announcements")
    suspend fun getAnnouncements(): Response<List<AnnouncementDto>>

    @POST("api/schools/announcements")
    suspend fun createAnnouncement(
        @Body request: CreateAnnouncementRequest
    ): Response<AnnouncementDto>

    @GET("api/schools/announcements/{id}/poll-voters")
    suspend fun getPollVoters(
        @Path("id") announcementId: Int
    ): Response<List<PollVoterDto>>

    // 8. Clubs ("To'garaklar")
    @GET("api/schools/clubs")
    suspend fun getClubs(): Response<List<ClubDto>>

    @POST("api/schools/clubs")
    suspend fun createClub(
        @Body request: CreateClubRequest
    ): Response<Map<String, Any>>

    @DELETE("api/schools/clubs/{id}")
    suspend fun deleteClub(
        @Path("id") clubId: Int
    ): Response<Map<String, Any>>

    @GET("api/schools/clubs/{id}/students")
    suspend fun getClubStudents(
        @Path("id") clubId: Int
    ): Response<List<ClubStudentDto>>

    @POST("api/schools/clubs/{id}/approve-student")
    suspend fun approveClubStudent(
        @Path("id") clubId: Int,
        @Body request: ClubStudentActionRequest
    ): Response<Map<String, Any>>

    @POST("api/schools/clubs/{id}/add-student")
    suspend fun addClubStudent(
        @Path("id") clubId: Int,
        @Body request: ClubStudentActionRequest
    ): Response<Map<String, Any>>

    @HTTP(method = "DELETE", path = "api/schools/clubs/{id}/remove-student", hasBody = true)
    suspend fun removeClubStudent(
        @Path("id") clubId: Int,
        @Body request: ClubStudentActionRequest
    ): Response<Map<String, Any>>

    @POST("api/schools/clubs/{id}/schedules")
    suspend fun createClubSchedule(
        @Path("id") clubId: Int,
        @Body request: CreateClubScheduleRequest
    ): Response<Map<String, Any>>

    @DELETE("api/schools/clubs/schedules/{scheduleId}")
    suspend fun deleteClubSchedule(
        @Path("scheduleId") scheduleId: Int
    ): Response<Map<String, Any>>

    @GET("api/schools/clubs/{id}/grades")
    suspend fun getClubGrades(
        @Path("id") clubId: Int,
        @Query("date") date: String
    ): Response<List<ClubGradeDto>>

    @POST("api/schools/clubs/{id}/grades")
    suspend fun saveClubGrades(
        @Path("id") clubId: Int,
        @Body request: SaveClubGradesBatchRequest
    ): Response<Map<String, Any>>

    // 9. Library & Reading Assignments
    @GET("api/schools/book-categories")
    suspend fun getBookCategories(): Response<List<BookCategoryDto>>

    @GET("api/schools/books")
    suspend fun getBooks(
        @Query("category_id") categoryId: Int? = null
    ): Response<List<BookDto>>

    @GET("api/schools/target-presets")
    suspend fun getTargetPresets(): Response<List<TargetPresetDto>>

    @GET("api/schools/reading-assignments")
    suspend fun getReadingAssignments(): Response<List<ReadingAssignmentDto>>

    @POST("api/schools/reading-assignments")
    suspend fun createReadingAssignment(
        @Body request: CreateReadingAssignmentRequest
    ): Response<Map<String, Any>>

    @GET("api/schools/reading-assignments/{id}")
    suspend fun getReadingAssignmentDetails(
        @Path("id") assignmentId: Int
    ): Response<ReadingAssignmentDetailDto>

    @POST("api/schools/reading-assignments/{id}/grade")
    suspend fun gradeReadingBook(
        @Path("id") assignmentId: Int,
        @Body request: GradeReadingBookRequest
    ): Response<Map<String, Any>>

    @DELETE("api/schools/reading-assignments/{id}")
    suspend fun deleteReadingAssignment(
        @Path("id") assignmentId: Int
    ): Response<Map<String, Any>>

    // 10. Teacher Mobile v2 Enhancements
    @GET("api/schools/teachers/month-summary")
    suspend fun getTeacherMonthSummary(
        @Query("year") year: Int,
        @Query("month") month: Int
    ): Response<TeacherMonthSummaryResponse>

    @GET("api/schools/qorovul/gate-attendance")
    suspend fun getClassGateAttendance(
        @Query("class_id") classId: Int,
        @Query("date") date: String
    ): Response<ClassGateAttendanceResponse>

    @POST("api/schools/classes/{id}/schedule/check-conflicts")
    suspend fun checkScheduleConflicts(
        @Path("id") classId: Int,
        @Body request: CheckScheduleConflictsRequest
    ): Response<CheckScheduleConflictsResponse>

    @GET("api/schools/bell-times")
    suspend fun getBellTimes(): Response<BellTimesResponse>

    @PUT("api/schools/bell-times")
    suspend fun saveBellTimes(
        @Body request: SaveBellTimesRequest
    ): Response<BellTimesResponse>

    @GET("api/schools/comments/unread-count")
    suspend fun getUnreadCommentsCount(): Response<UnreadCommentsCountResponse>

    @GET("api/schools/teachers")
    suspend fun getTeachers(): Response<List<TenantUserDto>>

    // 11. Teacher Mobile v2 Phase 3 Endpoints
    @POST("api/schools/parents/{parent_id}/access-code")
    suspend fun generateParentAccessCode(
        @Path("parent_id") parentId: Int
    ): Response<ParentAccessCodeResponse>

    @GET("api/schools/parents/{parent_id}/access-code")
    suspend fun getParentAccessCode(
        @Path("parent_id") parentId: Int
    ): Response<ParentAccessCodeResponse>

    @POST("api/schools/grades/{id}/comments/read")
    suspend fun markGradeCommentsRead(
        @Path("id") gradeId: Int
    ): Response<Map<String, Any>>

    @POST("api/schools/menu/comments/read")
    suspend fun markMenuCommentsRead(
        @Body request: MarkMenuCommentsReadRequest
    ): Response<Map<String, Any>>

    @PUT("api/schools/announcements/{id}/publish")
    suspend fun publishAnnouncement(
        @Path("id") announcementId: Int
    ): Response<AnnouncementDto>

    @POST("api/schools/announcements/{id}/view")
    suspend fun trackAnnouncementView(
        @Path("id") announcementId: Int
    ): Response<Map<String, Any>>

    @GET("api/schools/announcements/{id}/poll-non-voters")
    suspend fun getPollNonVoters(
        @Path("id") announcementId: Int
    ): Response<PollNonVotersResponse>

    @POST("api/schools/announcements/{id}/poll-remind")
    suspend fun remindPollNonVoters(
        @Path("id") announcementId: Int
    ): Response<PollRemindResponse>

    @GET("api/schools/clubs/{id}/topic")
    suspend fun getClubTopic(
        @Path("id") clubId: Int,
        @Query("date") date: String
    ): Response<ClubTopicResponse>

    @Streaming
    @GET("api/schools/reports/journal-export")
    suspend fun downloadJournalExcel(
        @Query("class_id") classId: Int,
        @Query("subject_ids") subjectIds: String,
        @Query("start_date") startDate: String,
        @Query("end_date") endDate: String
    ): Response<ResponseBody>

    @Streaming
    @GET("api/schools/reports/social-passport")
    suspend fun downloadSocialPassportExcel(
        @Query("class_id") classId: Int
    ): Response<ResponseBody>
}
