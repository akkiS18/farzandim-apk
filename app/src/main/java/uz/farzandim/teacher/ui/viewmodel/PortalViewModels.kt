package uz.farzandim.teacher.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import uz.farzandim.teacher.data.local.SessionManager
import uz.farzandim.teacher.data.local.entity.ClassEntity
import uz.farzandim.teacher.data.local.entity.SubjectEntity
import uz.farzandim.teacher.data.model.*
import uz.farzandim.teacher.data.repository.JournalRepository
import uz.farzandim.teacher.data.repository.TeacherPortalRepository
import java.text.SimpleDateFormat
import java.util.*

// ── 1. Unapproved Grades ViewModel (07-1 & Topbar Bell Badge) ──
class UnapprovedGradesViewModel(
    private val portalRepository: TeacherPortalRepository,
    private val journalRepository: JournalRepository
) : ViewModel() {

    private val _grades = MutableStateFlow<List<GradeResponse>>(emptyList())
    val grades: StateFlow<List<GradeResponse>> = _grades.asStateFlow()

    val classes: StateFlow<List<ClassEntity>> = journalRepository.getClassesFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val subjects: StateFlow<List<SubjectEntity>> = journalRepository.getSubjectsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isApproving = MutableStateFlow(false)
    val isApproving: StateFlow<Boolean> = _isApproving.asStateFlow()

    private val _toast = MutableSharedFlow<String>()
    val toast: SharedFlow<String> = _toast.asSharedFlow()

    val unapprovedCount: StateFlow<Int> = _grades.map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _isLoading.value = true
            portalRepository.getUnapprovedGrades().onSuccess { list ->
                _grades.value = list
            }
            _isLoading.value = false
        }
    }

    fun approveSelected(ids: List<Int>, onDone: () -> Unit) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            _isApproving.value = true
            val res = portalRepository.approveGradesByIds(ids)
            _isApproving.value = false
            res.fold(
                onSuccess = {
                    _toast.emit("${ids.size} ta baho tasdiqlandi ✓")
                    refresh()
                    onDone()
                },
                onFailure = { err ->
                    _toast.emit(err.message ?: "Tasdiqlashda xatolik")
                }
            )
        }
    }
}

// ── 2. Weekly Schedule Tab ViewModel (05-1..05-3) ──
class ScheduleTabViewModel(
    private val portalRepository: TeacherPortalRepository,
    private val journalRepository: JournalRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    val classes: StateFlow<List<ClassEntity>> = journalRepository.getClassesFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val subjects: StateFlow<List<SubjectEntity>> = journalRepository.getSubjectsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userRole: StateFlow<String> = sessionManager.userRoleFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "SUBJECT_TEACHER")

    private val _selectedClassId = MutableStateFlow<Int?>(null)
    val selectedClassId: StateFlow<Int?> = _selectedClassId.asStateFlow()

    private val _viewModePersonal = MutableStateFlow(true)
    val viewModePersonal: StateFlow<Boolean> = _viewModePersonal.asStateFlow()

    private val _selectedDayOfWeek = MutableStateFlow(currentDayOfWeek())
    val selectedDayOfWeek: StateFlow<Int> = _selectedDayOfWeek.asStateFlow()

    private val _weekAnchorDate = MutableStateFlow(sdf.format(Date()))
    val weekAnchorDate: StateFlow<String> = _weekAnchorDate.asStateFlow()

    private val _periods = MutableStateFlow<List<SchedulePeriodDto>>(emptyList())
    val periods: StateFlow<List<SchedulePeriodDto>> = _periods.asStateFlow()

    private val _selectedPeriod = MutableStateFlow<SchedulePeriodDto?>(null)
    val selectedPeriod: StateFlow<SchedulePeriodDto?> = _selectedPeriod.asStateFlow()

    private val _classScheduleItems = MutableStateFlow<List<ClassScheduleItemDto>>(emptyList())
    val classScheduleItems: StateFlow<List<ClassScheduleItemDto>> = _classScheduleItems.asStateFlow()

    private val _personalDayLessons = MutableStateFlow<List<TodayLessonItem>>(emptyList())
    val personalDayLessons: StateFlow<List<TodayLessonItem>> = _personalDayLessons.asStateFlow()

    private val _exceptions = MutableStateFlow<List<ScheduleExceptionDto>>(emptyList())
    val exceptions: StateFlow<List<ScheduleExceptionDto>> = _exceptions.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _bellTimes = MutableStateFlow<List<BellTimeItemDto>>(emptyList())
    val bellTimes: StateFlow<List<BellTimeItemDto>> = _bellTimes.asStateFlow()

    private val _teachers = MutableStateFlow<List<TenantUserDto>>(emptyList())
    val teachers: StateFlow<List<TenantUserDto>> = _teachers.asStateFlow()

    private val _scheduleConflicts = MutableStateFlow<List<ScheduleConflictItemDto>>(emptyList())
    val scheduleConflicts: StateFlow<List<ScheduleConflictItemDto>> = _scheduleConflicts.asStateFlow()

    private val _toast = MutableSharedFlow<String>()
    val toast: SharedFlow<String> = _toast.asSharedFlow()

    init {
        loadBellTimesAndTeachers()
        viewModelScope.launch {
            classes.collect { clsList ->
                if (_selectedClassId.value == null && clsList.isNotEmpty()) {
                    val mainCls = clsList.firstOrNull { it.isMainTeacher }
                    if (mainCls != null || userRole.value == "ADMIN") {
                        _viewModePersonal.value = false
                        selectClass((mainCls ?: clsList.first()).id)
                    } else {
                        _viewModePersonal.value = true
                        _selectedClassId.value = clsList.first().id
                        loadPersonalDayLessons()
                    }
                }
            }
        }
    }

    private fun currentDayOfWeek(): Int {
        val dow = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
        return when (dow) {
            Calendar.MONDAY -> 1
            Calendar.TUESDAY -> 2
            Calendar.WEDNESDAY -> 3
            Calendar.THURSDAY -> 4
            Calendar.FRIDAY -> 5
            Calendar.SATURDAY -> 6
            else -> 1
        }
    }

    fun getDateForDayOfWeek(dow: Int): String {
        val cal = Calendar.getInstance()
        val curDow = when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 1
            Calendar.TUESDAY -> 2
            Calendar.WEDNESDAY -> 3
            Calendar.THURSDAY -> 4
            Calendar.FRIDAY -> 5
            Calendar.SATURDAY -> 6
            Calendar.SUNDAY -> 7
            else -> 1
        }
        cal.add(Calendar.DAY_OF_YEAR, dow - curDow)
        return sdf.format(cal.time)
    }

    fun setPersonalMode(personal: Boolean) {
        _viewModePersonal.value = personal
        if (personal) {
            loadPersonalDayLessons()
        } else {
            val cid = _selectedClassId.value ?: classes.value.firstOrNull()?.id
            if (cid != null) selectClass(cid)
        }
    }

    fun selectDay(dow: Int) {
        _selectedDayOfWeek.value = dow
        if (_viewModePersonal.value) {
            loadPersonalDayLessons()
        } else {
            val cid = _selectedClassId.value ?: return
            loadClassDaySchedule(cid, getDateForDayOfWeek(dow))
        }
    }

    fun selectClass(classId: Int) {
        _selectedClassId.value = classId
        viewModelScope.launch {
            _isLoading.value = true
            portalRepository.getSchedulePeriods(classId).onSuccess { pList ->
                _periods.value = pList
                if (_selectedPeriod.value == null || pList.none { it.startDate == _selectedPeriod.value?.startDate }) {
                    _selectedPeriod.value = pList.firstOrNull()
                }
            }
            portalRepository.getScheduleExceptions(classId).onSuccess { ex ->
                _exceptions.value = ex
            }
            val date = getDateForDayOfWeek(_selectedDayOfWeek.value)
            portalRepository.getClassSchedule(classId, date = date).onSuccess { items ->
                _classScheduleItems.value = items
            }
            _isLoading.value = false
        }
    }

    fun selectPeriod(period: SchedulePeriodDto) {
        _selectedPeriod.value = period
        val cid = _selectedClassId.value ?: return
        viewModelScope.launch {
            _isLoading.value = true
            portalRepository.getClassSchedule(cid, startDate = period.startDate).onSuccess { items ->
                _classScheduleItems.value = items
            }
            _isLoading.value = false
        }
    }

    private fun loadClassDaySchedule(classId: Int, date: String) {
        viewModelScope.launch {
            _isLoading.value = true
            portalRepository.getClassSchedule(classId, date = date).onSuccess { items ->
                _classScheduleItems.value = items
            }
            portalRepository.getScheduleExceptions(classId).onSuccess { ex ->
                _exceptions.value = ex
            }
            _isLoading.value = false
        }
    }

    fun loadPersonalDayLessons() {
        val date = getDateForDayOfWeek(_selectedDayOfWeek.value)
        viewModelScope.launch {
            _isLoading.value = true
            portalRepository.getTodayLessons(date).onSuccess { res ->
                _personalDayLessons.value = res.lessons
            }
            _isLoading.value = false
        }
    }

    fun refreshCurrent() {
        if (_viewModePersonal.value) {
            loadPersonalDayLessons()
        } else {
            _selectedClassId.value?.let { selectClass(it) }
        }
    }

    suspend fun fetchRawPeriodSchedule(classId: Int, startDate: String?): List<ClassScheduleItemDto> {
        return portalRepository.getClassSchedule(classId, startDate = startDate).getOrDefault(emptyList())
    }

    fun saveFullSchedule(
        classId: Int,
        startDate: String,
        endDate: String,
        originalStartDate: String?,
        lessons: List<SaveScheduleLessonDto>,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = portalRepository.saveClassSchedule(
                classId,
                SaveScheduleRequest(
                    startDate = startDate,
                    endDate = endDate,
                    originalStartDate = originalStartDate,
                    lessons = lessons
                )
            )
            _isSaving.value = false
            res.fold(
                onSuccess = {
                    _toast.emit("Dars jadvali saqlandi ✓")
                    selectClass(classId)
                    onSuccess()
                },
                onFailure = { err ->
                    _toast.emit(err.message ?: "Jadvalni saqlashda xatolik")
                }
            )
        }
    }

    fun addException(
        classId: Int,
        date: String,
        lessonNumber: Int,
        subjectId: Int?,
        teacherId: Int? = null,
        reason: String = "",
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = portalRepository.saveScheduleException(
                classId,
                SaveScheduleExceptionRequest(date, lessonNumber, subjectId, teacherId, reason)
            )
            _isSaving.value = false
            res.fold(
                onSuccess = {
                    _toast.emit("Kunlik o'zgarish qo'shildi ✓")
                    selectClass(classId)
                    onSuccess()
                },
                onFailure = { err ->
                    _toast.emit(err.message ?: "Xatolik yuz berdi")
                }
            )
        }
    }

    fun loadBellTimesAndTeachers() {
        viewModelScope.launch {
            portalRepository.getBellTimes().onSuccess { _bellTimes.value = it }
            portalRepository.getTeachers().onSuccess { _teachers.value = it }
        }
    }

    fun saveBellTimes(items: List<BellTimeItemDto>, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = portalRepository.saveBellTimes(items)
            _isSaving.value = false
            res.fold(
                onSuccess = { updated ->
                    _bellTimes.value = updated
                    _toast.emit("Qo'ng'iroq vaqtlari saqlandi ✓")
                    refreshCurrent()
                    onDone()
                },
                onFailure = { err ->
                    _toast.emit(err.message ?: "Saqlashda xatolik")
                }
            )
        }
    }

    fun checkConflicts(classId: Int, startDate: String, endDate: String, lessons: List<SaveScheduleLessonDto>) {
        if (lessons.isEmpty() || startDate.isBlank() || endDate.isBlank()) {
            _scheduleConflicts.value = emptyList()
            return
        }
        viewModelScope.launch {
            portalRepository.checkScheduleConflicts(
                classId,
                CheckScheduleConflictsRequest(startDate, endDate, lessons)
            ).onSuccess { resp ->
                _scheduleConflicts.value = resp.conflicts
            }
        }
    }

    fun clearConflicts() {
        _scheduleConflicts.value = emptyList()
    }

    fun deleteException(classId: Int, exceptionId: Int) {
        viewModelScope.launch {
            portalRepository.deleteScheduleException(classId, exceptionId).fold(
                onSuccess = {
                    _toast.emit("O'zgarish o'chirildi")
                    selectClass(classId)
                },
                onFailure = { err ->
                    _toast.emit(err.message ?: "O'chirishda xatolik")
                }
            )
        }
    }
}

// ── 3. Lesson Plans ViewModel (06-1..06-3) ──
class LessonPlanViewModel(
    private val portalRepository: TeacherPortalRepository
) : ViewModel() {

    private val _classes = MutableStateFlow<List<ClassItem>>(emptyList())
    val classes: StateFlow<List<ClassItem>> = _classes.asStateFlow()

    private val _selectedClassId = MutableStateFlow<Int?>(null)
    val selectedClassId: StateFlow<Int?> = _selectedClassId.asStateFlow()

    private val _presets = MutableStateFlow<List<DateRangePresetDto>>(emptyList())
    val presets: StateFlow<List<DateRangePresetDto>> = _presets.asStateFlow()

    private val _selectedPreset = MutableStateFlow<DateRangePresetDto?>(null)
    val selectedPreset: StateFlow<DateRangePresetDto?> = _selectedPreset.asStateFlow()

    private val _classSubjects = MutableStateFlow<List<SubjectItem>>(emptyList())
    val classSubjects: StateFlow<List<SubjectItem>> = _classSubjects.asStateFlow()

    private val _selectedSubject = MutableStateFlow<SubjectItem?>(null)
    val selectedSubject: StateFlow<SubjectItem?> = _selectedSubject.asStateFlow()

    private val _slots = MutableStateFlow<List<LessonPlanSlotDto>>(emptyList())
    val slots: StateFlow<List<LessonPlanSlotDto>> = _slots.asStateFlow()

    private val _hasChanges = MutableStateFlow(false)
    val hasChanges: StateFlow<Boolean> = _hasChanges.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _toast = MutableSharedFlow<String>()
    val toast: SharedFlow<String> = _toast.asSharedFlow()

    init {
        loadMeta()
    }

    fun loadMeta() {
        viewModelScope.launch {
            _isLoading.value = true
            portalRepository.getLessonPlanMeta().onSuccess { meta ->
                _classes.value = meta.classes
                if (_selectedClassId.value == null && meta.classes.isNotEmpty()) {
                    selectClass(meta.classes.first().id)
                }
            }
            val loadedPresets = portalRepository.getDateRangePresets("schedule").getOrDefault(emptyList())
            val effectivePresets = loadedPresets.ifEmpty { defaultSchoolQuarters() }
            _presets.value = effectivePresets
            if (_selectedPreset.value == null) {
                _selectedPreset.value = effectivePresets.firstOrNull()
            }
            _isLoading.value = false
        }
    }

    private fun defaultSchoolQuarters(): List<DateRangePresetDto> {
        val cal = Calendar.getInstance()
        val year = cal.get(Calendar.YEAR)
        val acadStartYear = if (cal.get(Calendar.MONTH) >= Calendar.AUGUST) year else year - 1
        return listOf(
            DateRangePresetDto(1, "1-chorak", "$acadStartYear-09-02", "$acadStartYear-10-28"),
            DateRangePresetDto(2, "2-chorak", "$acadStartYear-11-04", "$acadStartYear-12-28"),
            DateRangePresetDto(3, "3-chorak", "${acadStartYear + 1}-01-11", "${acadStartYear + 1}-03-20"),
            DateRangePresetDto(4, "4-chorak", "${acadStartYear + 1}-03-30", "${acadStartYear + 1}-05-25")
        )
    }

    fun selectClass(classId: Int) {
        _selectedClassId.value = classId
        viewModelScope.launch {
            portalRepository.getLessonPlanClassSubjects(classId).onSuccess { res ->
                _classSubjects.value = res.subjects
            }
        }
    }

    fun selectPreset(preset: DateRangePresetDto) {
        _selectedPreset.value = preset
    }

    fun openSubject(subject: SubjectItem) {
        _selectedSubject.value = subject
        loadSlots()
    }

    fun closeSubject() {
        _selectedSubject.value = null
        _slots.value = emptyList()
        _hasChanges.value = false
    }

    fun loadSlots() {
        val cid = _selectedClassId.value ?: return
        val subj = _selectedSubject.value ?: return
        val preset = _selectedPreset.value ?: return
        viewModelScope.launch {
            _isLoading.value = true
            portalRepository.getLessonPlanSlots(
                cid, subj.id, preset.startDate.take(10), preset.endDate.take(10)
            ).fold(
                onSuccess = { res ->
                    _slots.value = res.slots
                    _hasChanges.value = false
                },
                onFailure = { err ->
                    _toast.emit(err.message ?: "Darslarni yuklab bo'lmadi")
                }
            )
            _isLoading.value = false
        }
    }

    fun updateSlotTopic(index: Int, topic: String) {
        val list = _slots.value.toMutableList()
        if (index in list.indices) {
            list[index] = list[index].copy(topicName = topic)
            _slots.value = list
            _hasChanges.value = true
        }
    }

    fun updateSlotHomework(index: Int, hw: String) {
        val list = _slots.value.toMutableList()
        if (index in list.indices) {
            list[index] = list[index].copy(homework = hw)
            _slots.value = list
            _hasChanges.value = true
        }
    }

    fun insertBlankAt(index: Int) {
        val list = _slots.value.toMutableList()
        if (index !in list.indices) return
        // Shift topics & homeworks down by 1 from bottom to index
        for (i in list.lastIndex downTo index + 1) {
            list[i] = list[i].copy(
                topicName = list[i - 1].topicName,
                homework = list[i - 1].homework
            )
        }
        list[index] = list[index].copy(topicName = "", homework = "")
        _slots.value = list
        _hasChanges.value = true
    }

    fun mergeWithNext(index: Int) {
        val list = _slots.value.toMutableList()
        if (index !in 0 until list.lastIndex) return
        val cur = list[index]
        val next = list[index + 1]
        val mergedTopic = listOf(cur.topicName.trim(), next.topicName.trim()).filter { it.isNotBlank() }.joinToString(" / ")
        val mergedHw = listOf(cur.homework.orEmpty().trim(), next.homework.orEmpty().trim()).filter { it.isNotBlank() }.joinToString(" / ")
        list[index] = cur.copy(topicName = mergedTopic, homework = mergedHw)
        for (i in index + 1 until list.lastIndex) {
            list[i] = list[i].copy(
                topicName = list[i + 1].topicName,
                homework = list[i + 1].homework
            )
        }
        list[list.lastIndex] = list[list.lastIndex].copy(topicName = "", homework = "")
        _slots.value = list
        _hasChanges.value = true
    }

    fun pasteLines(startIndex: Int, lines: List<String>, targetColumn: String) {
        val list = _slots.value.toMutableList()
        var idx = startIndex
        for (line in lines) {
            if (idx >= list.size) break
            list[idx] = if (targetColumn == "HOMEWORK") {
                list[idx].copy(homework = line.trim())
            } else {
                list[idx].copy(topicName = line.trim())
            }
            idx++
        }
        _slots.value = list
        _hasChanges.value = true
    }

    fun saveAll() {
        val cid = _selectedClassId.value ?: return
        val subj = _selectedSubject.value ?: return
        val preset = _selectedPreset.value ?: return
        val items = _slots.value.filter { it.topicName.isNotBlank() || !it.homework.isNullOrBlank() }.map {
            BatchLessonPlanItem(
                startDate = it.date.take(10),
                dayOfWeek = it.dayOfWeek,
                lessonNumber = it.lessonNumber,
                topicName = it.topicName.ifBlank { "Dars mashg'uloti" },
                notes = it.notes ?: "",
                homework = it.homework ?: ""
            )
        }
        viewModelScope.launch {
            _isSaving.value = true
            portalRepository.batchSaveLessonPlans(
                BatchLessonPlanRequest(
                    classId = cid,
                    subjectId = subj.id,
                    startDateFrom = preset.startDate.take(10),
                    startDateTo = preset.endDate.take(10),
                    overwrite = true,
                    items = items
                )
            ).fold(
                onSuccess = {
                    _hasChanges.value = false
                    _toast.emit("Ish reja saqlandi ✓")
                    loadSlots()
                },
                onFailure = { err ->
                    _toast.emit(err.message ?: "Saqlashda xatolik")
                }
            )
            _isSaving.value = false
        }
    }
}

// ── 4. Students & Parents ViewModel (08-1..09-2) ──
class StudentsParentsViewModel(
    private val portalRepository: TeacherPortalRepository,
    private val journalRepository: JournalRepository
) : ViewModel() {

    val classes: StateFlow<List<ClassEntity>> = journalRepository.getClassesFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedClassId = MutableStateFlow<Int?>(null)
    val selectedClassId: StateFlow<Int?> = _selectedClassId.asStateFlow()

    private val _students = MutableStateFlow<List<TenantUserDto>>(emptyList())
    val students: StateFlow<List<TenantUserDto>> = _students.asStateFlow()

    private val _archivedStudents = MutableStateFlow<List<TenantUserDto>>(emptyList())
    val archivedStudents: StateFlow<List<TenantUserDto>> = _archivedStudents.asStateFlow()

    private val _parents = MutableStateFlow<List<TenantUserDto>>(emptyList())
    val parents: StateFlow<List<TenantUserDto>> = _parents.asStateFlow()

    private val _selectedStudentParents = MutableStateFlow<List<StudentParentDto>>(emptyList())
    val selectedStudentParents: StateFlow<List<StudentParentDto>> = _selectedStudentParents.asStateFlow()

    private val _selectedStudentGrades = MutableStateFlow<List<GradeResponse>>(emptyList())
    val selectedStudentGrades: StateFlow<List<GradeResponse>> = _selectedStudentGrades.asStateFlow()

    private val _passportMatch = MutableStateFlow<PassportCheckMatch?>(null)
    val passportMatch: StateFlow<PassportCheckMatch?> = _passportMatch.asStateFlow()

    private val _accessCodeSheetState = MutableStateFlow<ParentAccessCodeResponse?>(null)
    val accessCodeSheetState: StateFlow<ParentAccessCodeResponse?> = _accessCodeSheetState.asStateFlow()

    private val _accessCodeLoading = MutableStateFlow(false)
    val accessCodeLoading: StateFlow<Boolean> = _accessCodeLoading.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _toast = MutableSharedFlow<String>()
    val toast: SharedFlow<String> = _toast.asSharedFlow()

    init {
        viewModelScope.launch {
            classes.collect { list ->
                if (_selectedClassId.value == null && list.isNotEmpty()) {
                    val target = list.firstOrNull { it.isMainTeacher } ?: list.first()
                    selectClass(target.id)
                }
            }
        }
    }

    fun selectClass(classId: Int) {
        _selectedClassId.value = classId
        refreshStudentsAndParents(classId)
    }

    fun refreshStudentsAndParents(classId: Int? = _selectedClassId.value) {
        val cid = classId ?: return
        viewModelScope.launch {
            _isLoading.value = true
            portalRepository.getTenantUsers("STUDENT", classId = cid, status = "active").onSuccess {
                _students.value = it
            }
            portalRepository.getTenantUsers("STUDENT", classId = cid, status = "archived").onSuccess {
                _archivedStudents.value = it
            }
            portalRepository.getTenantUsers("PARENT", classId = cid).onSuccess {
                _parents.value = it
            }
            _isLoading.value = false
        }
    }

    fun loadStudentProfile(studentId: Int) {
        viewModelScope.launch {
            portalRepository.getStudentParents(studentId).onSuccess {
                _selectedStudentParents.value = it
            }
            portalRepository.getGradesForStudent(studentId).onSuccess {
                _selectedStudentGrades.value = it
            }
        }
    }

    fun saveStudent(
        classId: Int,
        existingStudentId: Int?,
        req: CreateStudentRequest,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = if (existingStudentId != null) {
                portalRepository.updateStudent(
                    existingStudentId,
                    UpdateStudentRequest(
                        firstName = req.firstName,
                        lastName = req.lastName,
                        middleName = req.middleName,
                        birthdate = req.birthdate,
                        enrollmentDate = req.enrollmentDate,
                        ina = req.ina,
                        passport = req.passport,
                        address = req.address
                    )
                )
            } else {
                portalRepository.createStudent(classId, req)
            }
            _isSaving.value = false
            res.fold(
                onSuccess = {
                    _toast.emit(if (existingStudentId != null) "Ma'lumotlar yangilandi ✓" else "O'quvchi qo'shildi ✓")
                    refreshStudentsAndParents(classId)
                    onSuccess()
                },
                onFailure = { err -> _toast.emit(err.message ?: "Xatolik") }
            )
        }
    }

    fun leaveStudent(studentId: Int, date: String, onDone: () -> Unit) {
        viewModelScope.launch {
            portalRepository.setStudentLeavingDate(studentId, date).fold(
                onSuccess = {
                    _toast.emit("O'quvchi chiqarildi")
                    refreshStudentsAndParents()
                    onDone()
                },
                onFailure = { _toast.emit(it.message ?: "Xatolik") }
            )
        }
    }

    fun restoreStudent(studentId: Int, onDone: () -> Unit) {
        viewModelScope.launch {
            portalRepository.restoreStudent(studentId).fold(
                onSuccess = {
                    _toast.emit("O'quvchi tiklandi ✓")
                    refreshStudentsAndParents()
                    onDone()
                },
                onFailure = { _toast.emit(it.message ?: "Xatolik") }
            )
        }
    }

    fun transferStudent(targetClassId: Int, studentId: Int, onDone: () -> Unit) {
        viewModelScope.launch {
            portalRepository.transferStudents(targetClassId, listOf(studentId)).fold(
                onSuccess = {
                    _toast.emit("O'quvchi ko'chirildi ✓")
                    refreshStudentsAndParents()
                    onDone()
                },
                onFailure = { _toast.emit(it.message ?: "Xatolik") }
            )
        }
    }

    fun checkPassport(passport: String) {
        val norm = passport.trim().uppercase().replace(" ", "")
        if (norm.length < 7) {
            _passportMatch.value = null
            return
        }
        viewModelScope.launch {
            portalRepository.checkParentPassports(listOf(norm)).onSuccess { map ->
                _passportMatch.value = map[norm] ?: map.values.firstOrNull()
            }
        }
    }

    fun clearPassportMatch() {
        _passportMatch.value = null
    }

    fun addOrLinkParent(studentIds: List<Int>, req: CreateParentRequest, onSuccess: () -> Unit) {
        if (studentIds.isEmpty()) return
        viewModelScope.launch {
            _isSaving.value = true
            var lastErr: Throwable? = null
            var okCount = 0
            var createdCode: CreateParentResponse? = null
            for (sid in studentIds) {
                val res = portalRepository.createAndLinkParent(sid, req)
                if (res.isSuccess) {
                    okCount++
                    val body = res.getOrNull()
                    if (body != null && !body.accessCode.isNullOrBlank()) {
                        createdCode = body
                    }
                } else lastErr = res.exceptionOrNull()
            }
            _isSaving.value = false
            if (okCount > 0) {
                _toast.emit("Vasiy biriktirildi ✓")
                refreshStudentsAndParents()
                onSuccess()
                if (createdCode != null && !createdCode.accessCode.isNullOrBlank()) {
                    _accessCodeSheetState.value = ParentAccessCodeResponse(
                        parentId = createdCode.parentId,
                        parentName = "${req.lastName} ${req.firstName}".trim(),
                        phone = req.phone,
                        code = createdCode.accessCode,
                        expiresAt = createdCode.expiresAt,
                        active = true
                    )
                }
            } else {
                _toast.emit(lastErr?.message ?: "Vasiyni qo'shib bo'lmadi")
            }
        }
    }

    fun openParentAccessCode(parent: TenantUserDto) {
        viewModelScope.launch {
            _accessCodeLoading.value = true
            val existing = portalRepository.getParentAccessCode(parent.id).getOrNull()
            val resolved = if (existing != null && existing.active && !existing.code.isNullOrBlank()) {
                existing
            } else {
                portalRepository.generateParentAccessCode(parent.id).getOrElse { err ->
                    _accessCodeLoading.value = false
                    _toast.emit(err.message ?: "Kod yaratib bo'lmadi")
                    return@launch
                }
            }
            _accessCodeSheetState.value = resolved.copy(
                parentName = resolved.parentName ?: parent.fullName,
                phone = resolved.phone ?: parent.phone
            )
            _accessCodeLoading.value = false
            refreshStudentsAndParents()
        }
    }

    fun regenerateParentAccessCode(parentId: Int) {
        viewModelScope.launch {
            _accessCodeLoading.value = true
            portalRepository.generateParentAccessCode(parentId).fold(
                onSuccess = { codeRes ->
                    val current = _accessCodeSheetState.value
                    _accessCodeSheetState.value = codeRes.copy(
                        parentName = codeRes.parentName ?: current?.parentName,
                        phone = codeRes.phone ?: current?.phone
                    )
                    _toast.emit("Yangi kirish kodi yaratildi ✓")
                    refreshStudentsAndParents()
                },
                onFailure = { _toast.emit(it.message ?: "Kod yaratib bo'lmadi") }
            )
            _accessCodeLoading.value = false
        }
    }

    fun dismissAccessCodeSheet() {
        _accessCodeSheetState.value = null
    }

    fun updateParent(parentId: Int, req: UpdateParentRequest, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = portalRepository.updateParent(parentId, req)
            _isSaving.value = false
            res.fold(
                onSuccess = {
                    _toast.emit("Vasiy ma'lumotlari saqlandi ✓")
                    refreshStudentsAndParents()
                    onSuccess()
                },
                onFailure = { _toast.emit(it.message ?: "Saqlab bo'lmadi") }
            )
        }
    }

    fun unlinkParent(studentId: Int, parentId: Int, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            portalRepository.unlinkParent(studentId, parentId).fold(
                onSuccess = {
                    _toast.emit("Bog'lanish uzildi")
                    loadStudentProfile(studentId)
                    refreshStudentsAndParents()
                    onDone()
                },
                onFailure = { _toast.emit(it.message ?: "Xatolik") }
            )
        }
    }
}

// ── 5. Feedback & Menu Chat ViewModel (10-1..10-2) ──
class FeedbackViewModel(
    private val portalRepository: TeacherPortalRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _feed = MutableStateFlow<List<CommentFeedItemDto>>(emptyList())
    val feed: StateFlow<List<CommentFeedItemDto>> = _feed.asStateFlow()

    val readKeys: StateFlow<Set<String>> = sessionManager.readCommentKeysFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val currentUserId: StateFlow<Int> = sessionManager.userIdFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _menuComments = MutableStateFlow<List<MenuCommentDto>>(emptyList())
    val menuComments: StateFlow<List<MenuCommentDto>> = _menuComments.asStateFlow()

    private val _remoteGradeComments = MutableStateFlow<List<GradeCommentItem>>(emptyList())
    val remoteGradeComments: StateFlow<List<GradeCommentItem>> = _remoteGradeComments.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isSending = MutableStateFlow(false)
    val isSending: StateFlow<Boolean> = _isSending.asStateFlow()

    private val _toast = MutableSharedFlow<String>()
    val toast: SharedFlow<String> = _toast.asSharedFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _isLoading.value = true
            portalRepository.getCommentsFeed().onSuccess { _feed.value = it }
            _isLoading.value = false
        }
    }

    fun markThreadRead(key: String) {
        viewModelScope.launch { sessionManager.markCommentThreadRead(key) }
    }

    fun loadMenuComments(menuDate: String, parentId: Int) {
        viewModelScope.launch {
            _isLoading.value = true
            portalRepository.getMenuComments(menuDate, parentId).onSuccess {
                _menuComments.value = it
            }
            portalRepository.markMenuCommentsRead(menuDate, parentId).onSuccess {
                _feed.value = _feed.value.map { item ->
                    if (item.type == "MENU" && item.menuDate == menuDate && item.parentId == parentId) {
                        item.copy(isRead = true)
                    } else item
                }
            }
            _isLoading.value = false
        }
    }

    fun sendMenuComment(menuDate: String, parentId: Int, content: String, onDone: () -> Unit) {
        if (content.isBlank()) return
        viewModelScope.launch {
            _isSending.value = true
            portalRepository.createMenuComment(menuDate, parentId, content.trim()).fold(
                onSuccess = {
                    loadMenuComments(menuDate, parentId)
                    onDone()
                },
                onFailure = { _toast.emit(it.message ?: "Yuborib bo'lmadi") }
            )
            _isSending.value = false
        }
    }

    fun loadRemoteGradeComments(gradeId: Int) {
        viewModelScope.launch {
            _isLoading.value = true
            portalRepository.getGradeCommentsRemote(gradeId).onSuccess {
                _remoteGradeComments.value = it
            }
            portalRepository.markGradeCommentsRead(gradeId).onSuccess {
                _feed.value = _feed.value.map { item ->
                    if (item.type != "MENU" && item.gradeId == gradeId) {
                        item.copy(isRead = true)
                    } else item
                }
            }
            _isLoading.value = false
        }
    }

    fun sendRemoteGradeComment(gradeId: Int, content: String, onDone: () -> Unit) {
        if (content.isBlank()) return
        viewModelScope.launch {
            _isSending.value = true
            portalRepository.createGradeCommentRemote(gradeId, content.trim()).fold(
                onSuccess = {
                    loadRemoteGradeComments(gradeId)
                    onDone()
                },
                onFailure = { _toast.emit(it.message ?: "Yuborib bo'lmadi") }
            )
            _isSending.value = false
        }
    }
}

// ── 6. Announcements & Polls ViewModel (11-1..11-3) ──
class AnnouncementsViewModel(
    private val portalRepository: TeacherPortalRepository,
    private val journalRepository: JournalRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _announcements = MutableStateFlow<List<AnnouncementDto>>(emptyList())
    val announcements: StateFlow<List<AnnouncementDto>> = _announcements.asStateFlow()

    val classes: StateFlow<List<ClassEntity>> = journalRepository.getClassesFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentUserId: StateFlow<Int> = sessionManager.userIdFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _voters = MutableStateFlow<List<PollVoterDto>>(emptyList())
    val voters: StateFlow<List<PollVoterDto>> = _voters.asStateFlow()

    private val _nonVoters = MutableStateFlow<List<PollNonVoterDto>>(emptyList())
    val nonVoters: StateFlow<List<PollNonVoterDto>> = _nonVoters.asStateFlow()

    private val _isReminding = MutableStateFlow(false)
    val isReminding: StateFlow<Boolean> = _isReminding.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _toast = MutableSharedFlow<String>()
    val toast: SharedFlow<String> = _toast.asSharedFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _isLoading.value = true
            portalRepository.getAnnouncements().onSuccess { _announcements.value = it }
            _isLoading.value = false
        }
    }

    fun createAnnouncement(req: CreateAnnouncementRequest, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isSaving.value = true
            portalRepository.createAnnouncement(req).fold(
                onSuccess = {
                    _toast.emit(if (req.isDraft) "Qoralama saqlandi ✓" else "E'lon yuborildi ✓")
                    refresh()
                    onSuccess()
                },
                onFailure = { _toast.emit(it.message ?: "Yuborib bo'lmadi") }
            )
            _isSaving.value = false
        }
    }

    fun publishAnnouncement(announcementId: Int) {
        viewModelScope.launch {
            _isSaving.value = true
            portalRepository.publishAnnouncement(announcementId).fold(
                onSuccess = { updated ->
                    _announcements.value = _announcements.value.map {
                        if (it.id == announcementId) updated else it
                    }
                    _toast.emit("E'lon nashr qilindi ✓")
                },
                onFailure = { _toast.emit(it.message ?: "Nashr qilib bo'lmadi") }
            )
            _isSaving.value = false
        }
    }

    fun trackView(announcementId: Int) {
        viewModelScope.launch {
            portalRepository.trackAnnouncementView(announcementId)
        }
    }

    fun loadPollVoters(announcementId: Int) {
        viewModelScope.launch {
            _isLoading.value = true
            portalRepository.getPollVoters(announcementId).onSuccess { _voters.value = it }
            portalRepository.getPollNonVoters(announcementId).onSuccess { _nonVoters.value = it.nonVoters }
            _isLoading.value = false
        }
    }

    fun remindPollNonVoters(announcementId: Int) {
        viewModelScope.launch {
            _isReminding.value = true
            portalRepository.remindPollNonVoters(announcementId).fold(
                onSuccess = { res ->
                    _toast.emit("Telegram orqali ${res.telegramQueued}/${res.totalNonVoters} ta vasiyga eslatma yuborildi ✓")
                },
                onFailure = { _toast.emit(it.message ?: "Eslatma yuborib bo'lmadi") }
            )
            _isReminding.value = false
        }
    }
}

// ── 7. Clubs ViewModel (12-1..12-2) ──
class ClubsViewModel(
    private val portalRepository: TeacherPortalRepository,
    private val journalRepository: JournalRepository
) : ViewModel() {

    private val _clubs = MutableStateFlow<List<ClubDto>>(emptyList())
    val clubs: StateFlow<List<ClubDto>> = _clubs.asStateFlow()

    val subjects: StateFlow<List<SubjectEntity>> = journalRepository.getSubjectsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val classes: StateFlow<List<ClassEntity>> = journalRepository.getClassesFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _clubStudents = MutableStateFlow<List<ClubStudentDto>>(emptyList())
    val clubStudents: StateFlow<List<ClubStudentDto>> = _clubStudents.asStateFlow()

    private val _clubGrades = MutableStateFlow<List<ClubGradeDto>>(emptyList())
    val clubGrades: StateFlow<List<ClubGradeDto>> = _clubGrades.asStateFlow()

    private val _clubTopic = MutableStateFlow("")
    val clubTopic: StateFlow<String> = _clubTopic.asStateFlow()

    private val _classStudentsForPicker = MutableStateFlow<List<TenantUserDto>>(emptyList())
    val classStudentsForPicker: StateFlow<List<TenantUserDto>> = _classStudentsForPicker.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _toast = MutableSharedFlow<String>()
    val toast: SharedFlow<String> = _toast.asSharedFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _isLoading.value = true
            portalRepository.getClubs().onSuccess { _clubs.value = it }
            _isLoading.value = false
        }
    }

    fun createClub(name: String, subjectId: Int, room: String = "", levels: List<Int>, onDone: () -> Unit) {
        viewModelScope.launch {
            _isSaving.value = true
            portalRepository.createClub(CreateClubRequest(name = name, subjectId = subjectId, room = room, allowedClassLevels = levels)).fold(
                onSuccess = {
                    _toast.emit("To'garak yaratildi ✓")
                    refresh()
                    onDone()
                },
                onFailure = { _toast.emit(it.message ?: "Xatolik") }
            )
            _isSaving.value = false
        }
    }

    fun loadClubDetail(clubId: Int, date: String) {
        viewModelScope.launch {
            _isLoading.value = true
            portalRepository.getClubStudents(clubId).onSuccess { _clubStudents.value = it }
            portalRepository.getClubGrades(clubId, date).onSuccess { _clubGrades.value = it }
            portalRepository.getClubTopic(clubId, date).onSuccess { _clubTopic.value = it.topic }
            _isLoading.value = false
        }
    }

    fun loadClassStudents(classId: Int) {
        viewModelScope.launch {
            portalRepository.getTenantUsers("STUDENT", classId = classId, status = "active").onSuccess {
                _classStudentsForPicker.value = it
            }
        }
    }

    fun saveClubGrades(clubId: Int, date: String, topic: String = "", items: List<SaveClubGradeItem>) {
        viewModelScope.launch {
            _isSaving.value = true
            portalRepository.saveClubGrades(clubId, SaveClubGradesBatchRequest(lessonDate = date, topic = topic, grades = items)).fold(
                onSuccess = {
                    _toast.emit("To'garak baholari saqlandi ✓")
                    _clubTopic.value = topic
                    loadClubDetail(clubId, date)
                    refresh()
                },
                onFailure = { _toast.emit(it.message ?: "Saqlab bo'lmadi") }
            )
            _isSaving.value = false
        }
    }

    fun approveStudent(clubId: Int, studentId: Int, date: String) {
        viewModelScope.launch {
            portalRepository.approveClubStudent(clubId, studentId).onSuccess {
                _toast.emit("A'zo tasdiqlandi ✓")
                loadClubDetail(clubId, date)
            }
        }
    }

    fun addStudent(clubId: Int, studentId: Int, date: String) {
        viewModelScope.launch {
            portalRepository.addClubStudent(clubId, studentId).fold(
                onSuccess = {
                    _toast.emit("O'quvchi qo'shildi ✓")
                    loadClubDetail(clubId, date)
                },
                onFailure = { _toast.emit(it.message ?: "Qo'shib bo'lmadi") }
            )
        }
    }

    fun removeStudent(clubId: Int, studentId: Int, date: String) {
        viewModelScope.launch {
            portalRepository.removeClubStudent(clubId, studentId).onSuccess {
                _toast.emit("O'quvchi chiqarildi")
                loadClubDetail(clubId, date)
            }
        }
    }

    fun addSchedule(clubId: Int, dow: Int, startTime: String, endTime: String, onDone: () -> Unit) {
        viewModelScope.launch {
            portalRepository.createClubSchedule(clubId, CreateClubScheduleRequest(dow, startTime, endTime)).fold(
                onSuccess = {
                    _toast.emit("Jadval qo'shildi ✓")
                    refresh()
                    onDone()
                },
                onFailure = { _toast.emit(it.message ?: "Xatolik") }
            )
        }
    }

    fun deleteSchedule(scheduleId: Int) {
        viewModelScope.launch {
            portalRepository.deleteClubSchedule(scheduleId).onSuccess {
                _toast.emit("Jadval o'chirildi")
                refresh()
            }
        }
    }
}

// ── 8. Reading Assignments & Library ViewModel (13-1..13-3) ──
class ReadingViewModel(
    private val portalRepository: TeacherPortalRepository,
    private val journalRepository: JournalRepository
) : ViewModel() {

    private val _assignments = MutableStateFlow<List<ReadingAssignmentDto>>(emptyList())
    val assignments: StateFlow<List<ReadingAssignmentDto>> = _assignments.asStateFlow()

    private val _books = MutableStateFlow<List<BookDto>>(emptyList())
    val books: StateFlow<List<BookDto>> = _books.asStateFlow()

    private val _categories = MutableStateFlow<List<BookCategoryDto>>(emptyList())
    val categories: StateFlow<List<BookCategoryDto>> = _categories.asStateFlow()

    private val _presets = MutableStateFlow<List<TargetPresetDto>>(emptyList())
    val presets: StateFlow<List<TargetPresetDto>> = _presets.asStateFlow()

    val classes: StateFlow<List<ClassEntity>> = journalRepository.getClassesFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _detail = MutableStateFlow<ReadingAssignmentDetailDto?>(null)
    val detail: StateFlow<ReadingAssignmentDetailDto?> = _detail.asStateFlow()

    private val _classStudents = MutableStateFlow<List<TenantUserDto>>(emptyList())
    val classStudents: StateFlow<List<TenantUserDto>> = _classStudents.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _toast = MutableSharedFlow<String>()
    val toast: SharedFlow<String> = _toast.asSharedFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _isLoading.value = true
            portalRepository.getReadingAssignments().onSuccess { _assignments.value = it }
            portalRepository.getBooks().onSuccess { _books.value = it }
            portalRepository.getBookCategories().onSuccess { _categories.value = it }
            portalRepository.getTargetPresets().onSuccess { _presets.value = it }
            _isLoading.value = false
        }
    }

    fun loadClassStudents(classId: Int) {
        viewModelScope.launch {
            portalRepository.getTenantUsers("STUDENT", classId = classId, status = "active").onSuccess {
                _classStudents.value = it
            }
        }
    }

    suspend fun getStudentIdsForClass(classId: Int): List<Int> {
        return portalRepository.getTenantUsers("STUDENT", classId = classId, status = "active")
            .getOrDefault(emptyList())
            .map { it.realStudentId }
    }

    fun createAssignment(req: CreateReadingAssignmentRequest, onDone: () -> Unit) {
        viewModelScope.launch {
            _isSaving.value = true
            portalRepository.createReadingAssignment(req).fold(
                onSuccess = {
                    _toast.emit("Mutolaa topshirig'i yaratildi ✓")
                    refresh()
                    onDone()
                },
                onFailure = { _toast.emit(it.message ?: "Yaratib bo'lmadi") }
            )
            _isSaving.value = false
        }
    }

    fun loadDetail(assignmentId: Int) {
        viewModelScope.launch {
            _isLoading.value = true
            portalRepository.getReadingAssignmentDetails(assignmentId).onSuccess { _detail.value = it }
            _isLoading.value = false
        }
    }

    fun gradeCell(assignmentId: Int, bookId: Int, studentId: Int, status: String, gradeValue: String?, onDone: () -> Unit) {
        viewModelScope.launch {
            _isSaving.value = true
            portalRepository.gradeReadingBook(
                assignmentId,
                GradeReadingBookRequest(
                    assignmentId = assignmentId,
                    bookId = bookId,
                    studentId = studentId,
                    status = status,
                    gradeValue = gradeValue?.ifBlank { null }
                )
            ).fold(
                onSuccess = {
                    _toast.emit("Saqlandi ✓")
                    loadDetail(assignmentId)
                    onDone()
                },
                onFailure = { _toast.emit(it.message ?: "Saqlab bo'lmadi") }
            )
            _isSaving.value = false
        }
    }
}

// ── 9. Photo Roster ViewModel (16-1..16-3 Tabel rasm) ──
class PhotoRosterViewModel(
    private val portalRepository: TeacherPortalRepository,
    private val journalRepository: JournalRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    val classes: StateFlow<List<ClassEntity>> = journalRepository.getClassesFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val baseUrl: StateFlow<String> = sessionManager.baseUrlFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SessionManager.DEFAULT_BASE_URL)

    private val _selectedClassId = MutableStateFlow<Int?>(null)
    val selectedClassId: StateFlow<Int?> = _selectedClassId.asStateFlow()

    private val _students = MutableStateFlow<List<TenantUserDto>>(emptyList())
    val students: StateFlow<List<TenantUserDto>> = _students.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    init {
        viewModelScope.launch {
            classes.collect { list ->
                if (_selectedClassId.value == null && list.isNotEmpty()) {
                    val target = list.firstOrNull { it.isMainTeacher } ?: list.first()
                    selectClass(target.id)
                }
            }
        }
    }

    fun selectClass(classId: Int) {
        _selectedClassId.value = classId
        refresh(classId)
    }

    fun refresh(classId: Int? = _selectedClassId.value) {
        val cid = classId ?: return
        viewModelScope.launch {
            _isLoading.value = true
            portalRepository.getTenantUsers("STUDENT", classId = cid, status = "active").onSuccess {
                _students.value = it
            }
            _isLoading.value = false
        }
    }
}

// ── 10. Reports ViewModel (17-1..17-2 Hisobotlar) ──
data class DownloadedReportPayload(
    val fileName: String,
    val bytes: ByteArray
)

class ReportsViewModel(
    private val portalRepository: TeacherPortalRepository,
    private val journalRepository: JournalRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    val classes: StateFlow<List<ClassEntity>> = journalRepository.getClassesFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val subjects: StateFlow<List<SubjectEntity>> = journalRepository.getSubjectsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userRole: StateFlow<String?> = sessionManager.userRoleFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _classSubjects = MutableStateFlow<List<SubjectItem>>(emptyList())
    val classSubjects: StateFlow<List<SubjectItem>> = _classSubjects.asStateFlow()

    private val _selectedClassId = MutableStateFlow<Int?>(null)
    val selectedClassId: StateFlow<Int?> = _selectedClassId.asStateFlow()

    private val _isDownloadingJournal = MutableStateFlow(false)
    val isDownloadingJournal: StateFlow<Boolean> = _isDownloadingJournal.asStateFlow()

    private val _isDownloadingPassport = MutableStateFlow(false)
    val isDownloadingPassport: StateFlow<Boolean> = _isDownloadingPassport.asStateFlow()

    private val _toast = MutableSharedFlow<String>()
    val toast: SharedFlow<String> = _toast.asSharedFlow()

    init {
        viewModelScope.launch {
            classes.collect { list ->
                if (_selectedClassId.value == null && list.isNotEmpty()) {
                    val target = list.firstOrNull { it.isMainTeacher } ?: list.first()
                    selectClass(target.id)
                }
            }
        }
    }

    fun selectClass(classId: Int) {
        _selectedClassId.value = classId
        viewModelScope.launch {
            portalRepository.getLessonPlanClassSubjects(classId).onSuccess { res ->
                _classSubjects.value = res.subjects
            }
        }
    }

    fun exportJournal(
        classId: Int,
        className: String,
        subjectIds: List<Int>,
        startDate: String,
        endDate: String,
        onReady: (DownloadedReportPayload) -> Unit
    ) {
        if (subjectIds.isEmpty()) {
            viewModelScope.launch { _toast.emit("Kamida bitta fanni tanlang") }
            return
        }
        viewModelScope.launch {
            _isDownloadingJournal.value = true
            portalRepository.downloadJournalExcel(classId, subjectIds, startDate, endDate).fold(
                onSuccess = { bytes ->
                    val safeClass = className.replace(" ", "_")
                    val fileName = "Jurnal_${safeClass}_${startDate}_${endDate}.xlsx"
                    onReady(DownloadedReportPayload(fileName, bytes))
                },
                onFailure = { _toast.emit(it.message ?: "Hisobotni yuklab bo'lmadi") }
            )
            _isDownloadingJournal.value = false
        }
    }

    fun exportSocialPassport(
        classId: Int,
        className: String,
        onReady: (DownloadedReportPayload) -> Unit
    ) {
        viewModelScope.launch {
            _isDownloadingPassport.value = true
            portalRepository.downloadSocialPassportExcel(classId).fold(
                onSuccess = { bytes ->
                    val safeClass = className.replace(" ", "_")
                    val fileName = "Ijtimoiy_Pasport_${safeClass}.xlsx"
                    onReady(DownloadedReportPayload(fileName, bytes))
                },
                onFailure = { _toast.emit(it.message ?: "Ijtimoiy pasportni yuklab bo'lmadi") }
            )
            _isDownloadingPassport.value = false
        }
    }
}
