package uz.farzandim.teacher.data.repository

import org.json.JSONObject
import retrofit2.Response
import uz.farzandim.teacher.data.model.*
import uz.farzandim.teacher.data.remote.ApiService

class TeacherPortalRepository(
    private val apiService: ApiService
) {

    private fun <T> unwrap(res: Response<T>, defaultError: String): Result<T> {
        return if (res.isSuccessful && res.body() != null) {
            Result.success(res.body()!!)
        } else {
            val raw = res.errorBody()?.string() ?: ""
            val msg = try {
                JSONObject(raw).optString("error", defaultError).ifBlank { defaultError }
            } catch (_: Exception) {
                "$defaultError (HTTP ${res.code()})"
            }
            Result.failure(Exception(msg))
        }
    }

    private fun unwrapUnit(res: Response<Map<String, Any>>, defaultError: String): Result<Unit> {
        return if (res.isSuccessful) {
            Result.success(Unit)
        } else {
            val raw = res.errorBody()?.string() ?: ""
            val msg = try {
                JSONObject(raw).optString("error", defaultError).ifBlank { defaultError }
            } catch (_: Exception) {
                "$defaultError (HTTP ${res.code()})"
            }
            Result.failure(Exception(msg))
        }
    }

    // ── Holidays & Schedule ──
    suspend fun getHolidays(): Result<List<SchoolHolidayDto>> = try {
        unwrap(apiService.getHolidays(), "Bayram kunlarini yuklab bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun getClassSchedule(classId: Int, date: String? = null, startDate: String? = null): Result<List<ClassScheduleItemDto>> = try {
        unwrap(apiService.getClassSchedule(classId, date, startDate), "Jadvalni yuklab bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun getSchedulePeriods(classId: Int): Result<List<SchedulePeriodDto>> = try {
        unwrap(apiService.getSchedulePeriods(classId), "Jadval davrlarini yuklab bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun saveClassSchedule(classId: Int, request: SaveScheduleRequest): Result<Unit> = try {
        unwrapUnit(apiService.saveClassSchedule(classId, request), "Jadvalni saqlab bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun getScheduleExceptions(classId: Int): Result<List<ScheduleExceptionDto>> = try {
        unwrap(apiService.getScheduleExceptions(classId), "O'zgarishlarni yuklab bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun saveScheduleException(classId: Int, request: SaveScheduleExceptionRequest): Result<Unit> = try {
        unwrapUnit(apiService.saveScheduleException(classId, request), "Kunlik o'zgarishni qo'shib bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun deleteScheduleException(classId: Int, exceptionId: Int): Result<Unit> = try {
        unwrapUnit(apiService.deleteScheduleException(classId, exceptionId), "O'zgarishni o'chirib bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun getTodayLessons(date: String): Result<TodayLessonsResponse> = try {
        unwrap(apiService.getTeacherTodayLessons(date), "Darslarni yuklab bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    // ── Lesson Plans ──
    suspend fun getLessonPlanMeta(): Result<LessonPlanMetaResponse> = try {
        unwrap(apiService.getLessonPlanMeta(), "Ma'lumotlarni yuklab bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun getLessonPlanClassSubjects(classId: Int): Result<ClassSubjectsResponse> = try {
        unwrap(apiService.getLessonPlanClassSubjects(classId), "Fanlarni yuklab bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun getLessonPlanSlots(classId: Int, subjectId: Int, startDate: String, endDate: String): Result<LessonPlanSlotsResponse> = try {
        unwrap(apiService.getLessonPlanSlots(classId, subjectId, startDate, endDate), "Ish reja darslarini yuklab bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun batchSaveLessonPlans(request: BatchLessonPlanRequest): Result<BatchLessonPlanResponse> = try {
        unwrap(apiService.batchSaveLessonPlans(request), "Ish rejani saqlab bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun getDateRangePresets(category: String = "schedule"): Result<List<DateRangePresetDto>> = try {
        unwrap(apiService.getDateRangePresets(category), "Choraklarni yuklab bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    // ── Unapproved Grades & Student Grades ──
    suspend fun getUnapprovedGrades(): Result<List<GradeResponse>> = try {
        unwrap(apiService.getGrades(status = "marked"), "Tasdiqlanmagan baholarni yuklab bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun approveGradesByIds(ids: List<Int>): Result<Unit> = try {
        unwrapUnit(apiService.changeGradeStatus(ChangeGradeStatusRequest(ids, "approved")), "Baholarni tasdiqlab bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun getGradesForStudent(studentId: Int): Result<List<GradeResponse>> = try {
        unwrap(apiService.getGrades(studentId = studentId), "O'quvchi baholarini yuklab bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    // ── Students & Parents ──
    suspend fun getTenantUsers(role: String, classId: Int? = null, status: String? = null, search: String? = null): Result<List<TenantUserDto>> = try {
        unwrap(apiService.getTenantUsers(role, classId, status, search), "Ro'yxatni yuklab bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun createStudent(classId: Int, req: CreateStudentRequest): Result<TenantUserDto> = try {
        unwrap(apiService.createClassStudent(classId, req), "O'quvchini qo'shib bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun updateStudent(studentId: Int, req: UpdateStudentRequest): Result<TenantUserDto> = try {
        unwrap(apiService.updateStudent(studentId, req), "O'quvchini tahrirlab bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun setStudentLeavingDate(studentId: Int, leavingDate: String): Result<Unit> = try {
        unwrapUnit(apiService.setStudentLeavingDate(studentId, LeavingDateRequest(leavingDate)), "Chiqarish sanasini belgilab bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun restoreStudent(studentId: Int): Result<Unit> = try {
        unwrapUnit(apiService.restoreStudent(studentId), "O'quvchini tiklab bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun transferStudents(targetClassId: Int, studentIds: List<Int>): Result<Unit> = try {
        unwrapUnit(apiService.transferStudents(targetClassId, TransferStudentsRequest(studentIds)), "O'quvchini ko'chirib bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun getStudentParents(studentId: Int): Result<List<StudentParentDto>> = try {
        unwrap(apiService.getStudentParents(studentId), "Vasiylarni yuklab bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun createAndLinkParent(studentId: Int, req: CreateParentRequest): Result<CreateParentResponse> = try {
        unwrap(apiService.createAndLinkParent(studentId, req), "Vasiyni qo'shib bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun unlinkParent(studentId: Int, parentId: Int): Result<Unit> = try {
        unwrapUnit(apiService.unlinkParent(studentId, parentId), "Bog'lanishni uzib bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun updateParent(parentId: Int, req: UpdateParentRequest): Result<StudentParentDto> = try {
        unwrap(apiService.updateParent(parentId, req), "Vasiyni yangilab bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun checkParentPassports(passports: List<String>): Result<Map<String, PassportCheckMatch>> = try {
        unwrap(apiService.checkParentPassports(CheckPassportsRequest(passports)), "Pasportni tekshirib bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    // ── Feedback / Comments ──
    suspend fun getCommentsFeed(): Result<List<CommentFeedItemDto>> = try {
        unwrap(apiService.getCommentsFeed(), "Izohlarni yuklab bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun getGradeCommentsRemote(gradeId: Int): Result<List<GradeCommentItem>> = try {
        unwrap(apiService.getGradeComments(gradeId), "Izohlarni yuklab bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun createGradeCommentRemote(gradeId: Int, content: String): Result<GradeCommentItem> = try {
        unwrap(apiService.createGradeComment(gradeId, CreateCommentRequest(content)), "Izoh yuborib bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun getMenuComments(menuDate: String, parentId: Int): Result<List<MenuCommentDto>> = try {
        unwrap(apiService.getMenuComments(menuDate, parentId), "Taomnoma izohlarini yuklab bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun createMenuComment(menuDate: String, parentId: Int, content: String): Result<MenuCommentDto> = try {
        unwrap(apiService.createMenuComment(CreateMenuCommentRequest(menuDate, content, parentId)), "Javob yuborib bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    // ── Announcements & Polls ──
    suspend fun getAnnouncements(): Result<List<AnnouncementDto>> = try {
        unwrap(apiService.getAnnouncements(), "E'lonlarni yuklab bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun createAnnouncement(req: CreateAnnouncementRequest): Result<AnnouncementDto> = try {
        unwrap(apiService.createAnnouncement(req), "E'lonni yaratib bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun getPollVoters(announcementId: Int): Result<List<PollVoterDto>> = try {
        unwrap(apiService.getPollVoters(announcementId), "Ovoz berganlarni yuklab bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    // ── Clubs ──
    suspend fun getClubs(): Result<List<ClubDto>> = try {
        unwrap(apiService.getClubs(), "To'garaklarni yuklab bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun createClub(req: CreateClubRequest): Result<Unit> = try {
        unwrapUnit(apiService.createClub(req), "To'garak yaratib bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun getClubStudents(clubId: Int): Result<List<ClubStudentDto>> = try {
        unwrap(apiService.getClubStudents(clubId), "A'zolarni yuklab bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun approveClubStudent(clubId: Int, studentId: Int): Result<Unit> = try {
        unwrapUnit(apiService.approveClubStudent(clubId, ClubStudentActionRequest(studentId)), "O'quvchini tasdiqlab bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun addClubStudent(clubId: Int, studentId: Int): Result<Unit> = try {
        unwrapUnit(apiService.addClubStudent(clubId, ClubStudentActionRequest(studentId)), "O'quvchini qo'shib bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun removeClubStudent(clubId: Int, studentId: Int): Result<Unit> = try {
        unwrapUnit(apiService.removeClubStudent(clubId, ClubStudentActionRequest(studentId)), "O'quvchini chiqarib bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun createClubSchedule(clubId: Int, req: CreateClubScheduleRequest): Result<Unit> = try {
        unwrapUnit(apiService.createClubSchedule(clubId, req), "Jadval qo'shib bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun deleteClubSchedule(scheduleId: Int): Result<Unit> = try {
        unwrapUnit(apiService.deleteClubSchedule(scheduleId), "Jadvalni o'chirib bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun getClubGrades(clubId: Int, date: String): Result<List<ClubGradeDto>> = try {
        unwrap(apiService.getClubGrades(clubId, date), "To'garak jurnalini yuklab bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun saveClubGrades(clubId: Int, req: SaveClubGradesBatchRequest): Result<Unit> = try {
        unwrapUnit(apiService.saveClubGrades(clubId, req), "To'garak baholarini saqlab bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    // ── Library & Reading Assignments ──
    suspend fun getBookCategories(): Result<List<BookCategoryDto>> = try {
        unwrap(apiService.getBookCategories(), "Kategoriyalarni yuklab bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun getBooks(categoryId: Int? = null): Result<List<BookDto>> = try {
        unwrap(apiService.getBooks(categoryId), "Kitoblarni yuklab bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun getTargetPresets(): Result<List<TargetPresetDto>> = try {
        unwrap(apiService.getTargetPresets(), "To'plamlarni yuklab bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun getReadingAssignments(): Result<List<ReadingAssignmentDto>> = try {
        unwrap(apiService.getReadingAssignments(), "Topshiriqlarni yuklab bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun createReadingAssignment(req: CreateReadingAssignmentRequest): Result<Unit> = try {
        unwrapUnit(apiService.createReadingAssignment(req), "Topshiriqni yaratib bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun getReadingAssignmentDetails(id: Int): Result<ReadingAssignmentDetailDto> = try {
        unwrap(apiService.getReadingAssignmentDetails(id), "Topshiriq tafsilotini yuklab bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun gradeReadingBook(id: Int, req: GradeReadingBookRequest): Result<Unit> = try {
        unwrapUnit(apiService.gradeReadingBook(id, req), "Bahoni saqlab bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    // ── Schedule Bell Times, Conflicts & Teachers (v2) ──
    suspend fun getBellTimes(): Result<List<BellTimeItemDto>> = try {
        unwrap(apiService.getBellTimes(), "Qo'ng'iroq vaqtlarini yuklab bo'lmadi").map { it.bellTimes }
    } catch (e: Exception) { Result.failure(e) }

    suspend fun saveBellTimes(items: List<BellTimeItemDto>): Result<List<BellTimeItemDto>> = try {
        unwrap(apiService.saveBellTimes(SaveBellTimesRequest(items)), "Qo'ng'iroq vaqtlarini saqlab bo'lmadi").map { it.bellTimes }
    } catch (e: Exception) { Result.failure(e) }

    suspend fun checkScheduleConflicts(classId: Int, req: CheckScheduleConflictsRequest): Result<CheckScheduleConflictsResponse> = try {
        unwrap(apiService.checkScheduleConflicts(classId, req), "To'qnashuvlarni tekshirib bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun getTeachers(): Result<List<TenantUserDto>> = try {
        unwrap(apiService.getTeachers(), "O'qituvchilarni yuklab bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    // ── Phase 3 v2 Methods ──
    suspend fun generateParentAccessCode(parentId: Int): Result<ParentAccessCodeResponse> = try {
        unwrap(apiService.generateParentAccessCode(parentId), "Kirish kodini yaratib bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun getParentAccessCode(parentId: Int): Result<ParentAccessCodeResponse> = try {
        unwrap(apiService.getParentAccessCode(parentId), "Kirish kodini yuklab bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun markGradeCommentsRead(gradeId: Int): Result<Unit> = try {
        unwrapUnit(apiService.markGradeCommentsRead(gradeId), "Izoh holatini yangilab bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun markMenuCommentsRead(menuDate: String, parentId: Int): Result<Unit> = try {
        unwrapUnit(apiService.markMenuCommentsRead(MarkMenuCommentsReadRequest(menuDate, parentId)), "Izoh holatini yangilab bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun publishAnnouncement(announcementId: Int): Result<AnnouncementDto> = try {
        unwrap(apiService.publishAnnouncement(announcementId), "E'lonni nashr qilib bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun trackAnnouncementView(announcementId: Int): Result<Unit> = try {
        unwrapUnit(apiService.trackAnnouncementView(announcementId), "Ko'rishni qayd etib bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun getPollNonVoters(announcementId: Int): Result<PollNonVotersResponse> = try {
        unwrap(apiService.getPollNonVoters(announcementId), "Ovoz bermaganlarni yuklab bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun remindPollNonVoters(announcementId: Int): Result<PollRemindResponse> = try {
        unwrap(apiService.remindPollNonVoters(announcementId), "Eslatma yuborib bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun getClubTopic(clubId: Int, date: String): Result<ClubTopicResponse> = try {
        unwrap(apiService.getClubTopic(clubId, date), "To'garak mavzusini yuklab bo'lmadi")
    } catch (e: Exception) { Result.failure(e) }

    suspend fun downloadJournalExcel(
        classId: Int,
        subjectIds: List<Int>,
        startDate: String,
        endDate: String
    ): Result<ByteArray> = try {
        val res = apiService.downloadJournalExcel(
            classId = classId,
            subjectIds = subjectIds.joinToString(","),
            startDate = startDate,
            endDate = endDate
        )
        if (res.isSuccessful && res.body() != null) {
            Result.success(res.body()!!.bytes())
        } else {
            val raw = res.errorBody()?.string() ?: ""
            val msg = try {
                JSONObject(raw).optString("error", "Jurnal hisobotini yuklab bo'lmadi").ifBlank { "Jurnal hisobotini yuklab bo'lmadi" }
            } catch (_: Exception) {
                "Jurnal hisobotini yuklab bo'lmadi (HTTP ${res.code()})"
            }
            Result.failure(Exception(msg))
        }
    } catch (e: Exception) { Result.failure(e) }

    suspend fun downloadSocialPassportExcel(classId: Int): Result<ByteArray> = try {
        val res = apiService.downloadSocialPassportExcel(classId)
        if (res.isSuccessful && res.body() != null) {
            Result.success(res.body()!!.bytes())
        } else {
            val raw = res.errorBody()?.string() ?: ""
            val msg = try {
                JSONObject(raw).optString("error", "Ijtimoiy pasportni yuklab bo'lmadi").ifBlank { "Ijtimoiy pasportni yuklab bo'lmadi" }
            } catch (_: Exception) {
                "Ijtimoiy pasportni yuklab bo'lmadi (HTTP ${res.code()})"
            }
            Result.failure(Exception(msg))
        }
    } catch (e: Exception) { Result.failure(e) }
}
