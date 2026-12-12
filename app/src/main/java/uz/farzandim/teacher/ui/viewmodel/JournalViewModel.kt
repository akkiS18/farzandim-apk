package uz.farzandim.teacher.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import uz.farzandim.teacher.data.local.SessionManager
import uz.farzandim.teacher.data.local.entity.ClassEntity
import uz.farzandim.teacher.data.local.entity.GradeEntity
import uz.farzandim.teacher.data.local.entity.StudentEntity
import uz.farzandim.teacher.data.local.entity.SubjectEntity
import uz.farzandim.teacher.data.model.ClassGateAttendanceResponse
import uz.farzandim.teacher.data.model.DateRangePresetDto
import uz.farzandim.teacher.data.model.GradingSystemItem
import uz.farzandim.teacher.data.model.JournalLessonItem
import uz.farzandim.teacher.data.repository.JournalRepository
import uz.farzandim.teacher.data.sync.SyncManager
import uz.farzandim.teacher.data.sync.SyncState
import uz.farzandim.teacher.util.DEFAULT_FIVE_POINT_SYSTEM
import uz.farzandim.teacher.util.QuarterAverageCalculator
import uz.farzandim.teacher.util.StudentQuarterStats
import uz.farzandim.teacher.util.isMasteryGradingSystem
import uz.farzandim.teacher.util.validateGradeValue
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalCoroutinesApi::class)
class JournalViewModel(
    private val journalRepository: JournalRepository,
    private val syncManager: SyncManager,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    val classes: StateFlow<List<ClassEntity>> = journalRepository.getClassesFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val subjects: StateFlow<List<SubjectEntity>> = journalRepository.getSubjectsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedClassId = MutableStateFlow<Int?>(null)
    val selectedClassId: StateFlow<Int?> = _selectedClassId.asStateFlow()

    private val _selectedSubjectId = MutableStateFlow<Int?>(null)
    val selectedSubjectId: StateFlow<Int?> = _selectedSubjectId.asStateFlow()

    private val _selectedLessonNumber = MutableStateFlow(1)
    val selectedLessonNumber: StateFlow<Int> = _selectedLessonNumber.asStateFlow()

    private val _selectedGradeCategory = MutableStateFlow("DAILY")
    val selectedGradeCategory: StateFlow<String> = _selectedGradeCategory.asStateFlow()

    private val _selectedDate = MutableStateFlow(dateFormat.format(Date()))
    val selectedDate: StateFlow<String> = _selectedDate.asStateFlow()

    private val _journalLessonsToday = MutableStateFlow<List<JournalLessonItem>>(emptyList())
    val journalLessonsToday: StateFlow<List<JournalLessonItem>> = _journalLessonsToday.asStateFlow()

    private val _hasAnyClassSchedule = MutableStateFlow(true)
    val hasAnyClassSchedule: StateFlow<Boolean> = _hasAnyClassSchedule.asStateFlow()

    private val _isLoadingLessons = MutableStateFlow(false)
    val isLoadingLessons: StateFlow<Boolean> = _isLoadingLessons.asStateFlow()

    private val _currentTopic = MutableStateFlow<String?>(null)
    val currentTopic: StateFlow<String?> = _currentTopic.asStateFlow()

    private val _currentHomework = MutableStateFlow<String?>(null)
    val currentHomework: StateFlow<String?> = _currentHomework.asStateFlow()

    private val _currentPlanId = MutableStateFlow<Int?>(null)
    val currentPlanId: StateFlow<Int?> = _currentPlanId.asStateFlow()

    private val _isTopicLoading = MutableStateFlow(false)
    val isTopicLoading: StateFlow<Boolean> = _isTopicLoading.asStateFlow()

    private val _isNavigatingLesson = MutableStateFlow(false)
    val isNavigatingLesson: StateFlow<Boolean> = _isNavigatingLesson.asStateFlow()

    private val _isSavingTopic = MutableStateFlow(false)
    val isSavingTopic: StateFlow<Boolean> = _isSavingTopic.asStateFlow()

    val syncState: StateFlow<SyncState> = syncManager.syncState
    val lastSyncedAt: StateFlow<Long?> = syncManager.lastSyncedAt

    val pendingQueueGrades: StateFlow<List<GradeEntity>> = journalRepository.getPendingGradesFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val conflictGradesList: StateFlow<List<GradeEntity>> = journalRepository.getConflictGradesFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>()
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    private val _studentRecentGrades = MutableStateFlow<List<GradeEntity>>(emptyList())
    val studentRecentGrades: StateFlow<List<GradeEntity>> = _studentRecentGrades.asStateFlow()

    // ── Choraklik baho (04-6) & Qorovul Turniket (04-7) ──
    private val _quarterPresets = MutableStateFlow<List<DateRangePresetDto>>(emptyList())
    val quarterPresets: StateFlow<List<DateRangePresetDto>> = _quarterPresets.asStateFlow()

    private val _selectedQuarterPreset = MutableStateFlow<DateRangePresetDto?>(null)
    val selectedQuarterPreset: StateFlow<DateRangePresetDto?> = _selectedQuarterPreset.asStateFlow()

    private val _quarterStats = MutableStateFlow<Map<Int, StudentQuarterStats>>(emptyMap())
    val quarterStats: StateFlow<Map<Int, StudentQuarterStats>> = _quarterStats.asStateFlow()

    private val _isLoadingQuarterStats = MutableStateFlow(false)
    val isLoadingQuarterStats: StateFlow<Boolean> = _isLoadingQuarterStats.asStateFlow()

    private val _gateAttendance = MutableStateFlow<ClassGateAttendanceResponse?>(null)
    val gateAttendance: StateFlow<ClassGateAttendanceResponse?> = _gateAttendance.asStateFlow()

    private val _gradingSystems = MutableStateFlow<List<GradingSystemItem>>(listOf(DEFAULT_FIVE_POINT_SYSTEM))
    val gradingSystems: StateFlow<List<GradingSystemItem>> = _gradingSystems.asStateFlow()

    private val _selectedGradingSystem = MutableStateFlow<GradingSystemItem?>(DEFAULT_FIVE_POINT_SYSTEM)
    val selectedGradingSystem: StateFlow<GradingSystemItem?> = _selectedGradingSystem.asStateFlow()

    private val _lastTurniketFillCount = MutableStateFlow<Int?>(null)
    val lastTurniketFillCount: StateFlow<Int?> = _lastTurniketFillCount.asStateFlow()

    private val _turniketDoneForLesson = MutableStateFlow(false)
    val turniketDoneForLesson: StateFlow<Boolean> = _turniketDoneForLesson.asStateFlow()

    private var turniketUndoSnapshot: Map<Int, String?> = emptyMap()

    val students: StateFlow<List<StudentEntity>> = combine(
        _selectedClassId,
        _selectedDate
    ) { classId, date ->
        Pair(classId, date)
    }.flatMapLatest { (classId, date) ->
        if (classId != null) {
            journalRepository.getStudentsForClassAndDateFlow(classId, date)
        } else {
            flowOf(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val grades: StateFlow<List<GradeEntity>> = combine(
        _selectedSubjectId,
        _selectedLessonNumber,
        _selectedDate
    ) { subjId, lessonNum, date ->
        Triple(subjId, lessonNum, date)
    }.flatMapLatest { (subjId, lessonNum, date) ->
        if (subjId != null) {
            journalRepository.getGradesForLessonFlow(subjId, lessonNum, date)
        } else {
            flowOf(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isResolvingConflict = MutableStateFlow(false)
    val isResolvingConflict: StateFlow<Boolean> = _isResolvingConflict.asStateFlow()

    val conflicts: StateFlow<List<uz.farzandim.teacher.data.model.GradeConflictItem>> = combine(
        journalRepository.getConflictGradesFlow(),
        students,
        subjects
    ) { conflictEntities, studs, subjs ->
        val studentMap = studs.associateBy { it.id }
        val subjectMap = subjs.associateBy { it.id }

        conflictEntities.map { ce ->
            val student = studentMap[ce.studentId]
            val subject = subjectMap[ce.subjectId]
            val sName = if (student != null) "${student.lastName} ${student.firstName}" else "O'quvchi #${ce.studentId}"
            val subName = subject?.name ?: "Fan #${ce.subjectId}"

            uz.farzandim.teacher.data.model.GradeConflictItem(
                localId = ce.localId,
                studentId = ce.studentId,
                studentName = sName,
                subjectId = ce.subjectId,
                subjectName = subName,
                lessonNumber = ce.lessonNumber,
                gradeDate = ce.gradeDate,
                localValue = ce.value,
                remoteValue = ce.conflictRemoteValue ?: "-",
                remoteGradeId = ce.conflictRemoteId
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val lastGradeDaysAgoMap: StateFlow<Map<Int, Int>> = combine(
        students,
        _selectedSubjectId,
        _selectedDate
    ) { studs, subjId, date ->
        Triple(studs, subjId, date)
    }.flatMapLatest { (studs, subjId, date) ->
        if (subjId == null || studs.isEmpty()) {
            flowOf(emptyMap())
        } else {
            journalRepository.getLastGradeDatesBeforeFlow(subjId, date).map { list ->
                val dateMap = list.associate { it.studentId to it.maxDate }
                val result = mutableMapOf<Int, Int>()
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                val selectedDateObj = try { sdf.parse(date) } catch (_: Exception) { null }
                if (selectedDateObj != null) {
                    for (student in studs) {
                        val lastDateStr = dateMap[student.id]
                        if (lastDateStr != null) {
                            val lastDateObj = try { sdf.parse(lastDateStr) } catch (_: Exception) { null }
                            if (lastDateObj != null) {
                                val diffMs = selectedDateObj.time - lastDateObj.time
                                val diffDays = (diffMs / (1000 * 60 * 60 * 24)).toInt()
                                if (diffDays > 0) {
                                    result[student.id] = diffDays
                                }
                            }
                        }
                    }
                }
                result
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    init {
        viewModelScope.launch {
            journalRepository.refreshClasses()
            journalRepository.refreshSubjects()
            loadQuarterPresetsIfNeeded()
            loadGradingSystems()
        }
    }

    private suspend fun loadGradingSystems() {
        val list = journalRepository.fetchGradingSystems()
            .getOrDefault(emptyList())
            .filter { isMasteryGradingSystem(it) }
        val resolved = list.ifEmpty { listOf(DEFAULT_FIVE_POINT_SYSTEM) }
        _gradingSystems.value = resolved

        val cid = _selectedClassId.value
        val sid = _selectedSubjectId.value
        if (cid != null && sid != null) {
            resolveGradingSystemForLesson(cid, sid)
        } else {
            _selectedGradingSystem.value = resolved.firstOrNull { it.isActive } ?: resolved.first()
        }
    }

    private suspend fun resolveGradingSystemForLesson(classId: Int, subjectId: Int) {
        val list = _gradingSystems.value
        if (list.isEmpty()) return
        val savedId = sessionManager.getSavedGradingSystemId(classId, subjectId)
        val fromSaved = savedId?.let { id -> list.find { it.id == id } }
        val existingGradeGsId = grades.value
            .firstOrNull { (it.gradeType == "MASTERY" || it.gradeType == "DAILY") && it.gradingSystemId != null }
            ?.gradingSystemId
        val fromExisting = existingGradeGsId?.let { id -> list.find { it.id == id } }
        val fallback = list.firstOrNull { it.isActive } ?: list.first()
        _selectedGradingSystem.value = fromSaved ?: fromExisting ?: fallback
    }

    fun selectGradingSystem(system: GradingSystemItem) {
        _selectedGradingSystem.value = system
        val cid = _selectedClassId.value
        val sid = _selectedSubjectId.value
        viewModelScope.launch {
            if (cid != null && sid != null && system.id > 0) {
                sessionManager.saveGradingSystemId(cid, sid, system.id)
            }
            _toastMessage.emit("Baho tizimi: ${system.name}")
        }
    }

    private suspend fun loadQuarterPresetsIfNeeded() {
        if (_quarterPresets.value.isNotEmpty()) return
        journalRepository.getQuarterPresets().onSuccess { presets ->
            _quarterPresets.value = presets
            if (_selectedQuarterPreset.value == null && presets.isNotEmpty()) {
                val today = _selectedDate.value
                _selectedQuarterPreset.value = presets.firstOrNull { today >= it.startDate.take(10) && today <= it.endDate.take(10) }
                    ?: presets.first()
            }
        }
    }

    fun selectGradeCategory(category: String) {
        _selectedGradeCategory.value = category
        if (category == "QUARTERLY_EXAM") {
            refreshQuarterStats()
        }
    }

    fun selectQuarterPreset(preset: DateRangePresetDto) {
        _selectedQuarterPreset.value = preset
        if (_selectedGradeCategory.value == "QUARTERLY_EXAM") {
            refreshQuarterStats()
        }
    }

    fun refreshQuarterStats() {
        val classId = _selectedClassId.value ?: return
        val subjectId = _selectedSubjectId.value ?: return
        viewModelScope.launch {
            _isLoadingQuarterStats.value = true
            loadQuarterPresetsIfNeeded()
            val preset = _selectedQuarterPreset.value
            val endDate = preset?.endDate?.take(10) ?: _selectedDate.value
            val startDate = preset?.startDate?.take(10) ?: run {
                val cal = Calendar.getInstance()
                try { cal.time = dateFormat.parse(endDate) ?: Date() } catch (_: Exception) {}
                cal.add(Calendar.DAY_OF_YEAR, -90)
                dateFormat.format(cal.time)
            }
            val studList = students.value
            val studentIds = studList.map { it.id }
            journalRepository.getQuarterDailyGrades(classId, subjectId, startDate, endDate).onSuccess { remoteGrades ->
                _quarterStats.value = QuarterAverageCalculator.calculateQuarterStats(studentIds, remoteGrades, startDate, endDate)
            }
            _isLoadingQuarterStats.value = false
        }
    }

    fun applyQuarterAverageForStudent(studentId: Int) {
        val stats = _quarterStats.value[studentId] ?: return
        val gs = _selectedGradingSystem.value
        val is100Scale = (gs?.maxValue ?: 5.0) > 5.0 && gs?.type != "LETTER"
        if (!stats.hasGrades || (!is100Scale && stats.rounded5 !in 2..5)) return
        val valueToSave = if (is100Scale) {
            kotlin.math.round(stats.average100).toInt().coerceIn(0, (gs?.maxValue ?: 100.0).toInt()).toString()
        } else {
            stats.rounded5.toString()
        }
        val existingLocked = grades.value.any {
            it.studentId == studentId &&
                (it.gradeType == "MASTERY" || it.gradeType == "DAILY") &&
                it.gradeCategory.equals("QUARTERLY_EXAM", ignoreCase = true) &&
                it.status == "approved"
        }
        if (existingLocked) {
            viewModelScope.launch { _toastMessage.emit("Ushbu baho tasdiqlangan, tahrirlab bo'lmaydi") }
            return
        }
        onCellChanged(studentId, "MASTERY", valueToSave)
    }

    fun applyQuarterAverageForAll() {
        val subjectId = _selectedSubjectId.value ?: return
        val lessonNumber = _selectedLessonNumber.value
        val date = _selectedDate.value
        val statsMap = _quarterStats.value
        val currentGrades = grades.value
        val gs = _selectedGradingSystem.value
        val gsId = gs?.id?.takeIf { it > 0 }
        val is100Scale = (gs?.maxValue ?: 5.0) > 5.0 && gs?.type != "LETTER"

        viewModelScope.launch {
            var applied = 0
            for (st in students.value) {
                val stStats = statsMap[st.id] ?: continue
                if (!stStats.hasGrades || (!is100Scale && stStats.rounded5 !in 2..5)) continue
                val existing = currentGrades.find {
                    it.studentId == st.id &&
                        (it.gradeType == "MASTERY" || it.gradeType == "DAILY") &&
                        it.gradeCategory.equals("QUARTERLY_EXAM", ignoreCase = true)
                }
                if (existing?.status == "approved") continue
                val valueToSave = if (is100Scale) {
                    kotlin.math.round(stStats.average100).toInt().coerceIn(0, (gs?.maxValue ?: 100.0).toInt()).toString()
                } else {
                    stStats.rounded5.toString()
                }
                val res = journalRepository.saveGradeDraft(
                    studentId = st.id,
                    subjectId = subjectId,
                    lessonNumber = lessonNumber,
                    gradeDate = date,
                    gradeType = "MASTERY",
                    value = valueToSave,
                    gradeCategory = "QUARTERLY_EXAM",
                    gradingSystemId = gsId
                )
                if (res != null) applied++
            }
            syncManager.updateSyncStatus()
            if (applied > 0) {
                _toastMessage.emit("$applied ta o'quvchiga choraklik baho qo'yildi")
            } else {
                _toastMessage.emit("Qo'yish uchun o'rtacha baho topilmadi")
            }
        }
    }

    private fun refreshGateAttendance(classId: Int?, date: String) {
        _turniketDoneForLesson.value = false
        _lastTurniketFillCount.value = null
        turniketUndoSnapshot = emptyMap()
        if (classId == null) {
            _gateAttendance.value = null
            return
        }
        viewModelScope.launch {
            journalRepository.getClassGateAttendance(classId, date).onSuccess { resp ->
                _gateAttendance.value = resp
            }.onFailure {
                _gateAttendance.value = null
            }
        }
    }

    fun fillAttendanceFromTurniket() {
        val gate = _gateAttendance.value ?: return
        if (!gate.enabled) return
        val subjectId = _selectedSubjectId.value ?: return
        val lessonNumber = _selectedLessonNumber.value
        val date = _selectedDate.value
        val currentGrades = grades.value

        viewModelScope.launch {
            val snapshot = mutableMapOf<Int, String?>()
            var count = 0
            for (st in students.value) {
                val gateItem = gate.items[st.id.toString()] ?: continue
                if (!gateItem.mapped) continue
                val existingAtt = currentGrades.find {
                    it.studentId == st.id && it.gradeType == "ATTENDANCE"
                }
                if (existingAtt?.status == "approved") continue

                snapshot[st.id] = existingAtt?.value
                val newVal = if (!gateItem.incomingTime.isNullOrBlank()) "+" else "-"
                if (existingAtt?.value != newVal) {
                    journalRepository.saveGradeDraft(
                        studentId = st.id,
                        subjectId = subjectId,
                        lessonNumber = lessonNumber,
                        gradeDate = date,
                        gradeType = "ATTENDANCE",
                        value = newVal,
                        gradeCategory = "DAILY"
                    )
                    count++
                }
            }
            turniketUndoSnapshot = snapshot
            _turniketDoneForLesson.value = true
            _lastTurniketFillCount.value = count
            syncManager.updateSyncStatus()
        }
    }

    fun undoTurniketFill() {
        val subjectId = _selectedSubjectId.value ?: return
        val lessonNumber = _selectedLessonNumber.value
        val date = _selectedDate.value
        val snapshot = turniketUndoSnapshot
        _lastTurniketFillCount.value = null
        _turniketDoneForLesson.value = false
        turniketUndoSnapshot = emptyMap()
        if (snapshot.isEmpty()) return

        viewModelScope.launch {
            for ((sid, prevVal) in snapshot) {
                journalRepository.saveGradeDraft(
                    studentId = sid,
                    subjectId = subjectId,
                    lessonNumber = lessonNumber,
                    gradeDate = date,
                    gradeType = "ATTENDANCE",
                    value = prevVal.orEmpty(),
                    gradeCategory = "DAILY"
                )
            }
            syncManager.updateSyncStatus()
        }
    }

    fun dismissTurniketSnackbar() {
        _lastTurniketFillCount.value = null
    }

    fun clearSubject() {
        _selectedSubjectId.value = null
        _currentTopic.value = null
        _currentHomework.value = null
        _currentPlanId.value = null
        _selectedGradeCategory.value = "DAILY"
    }

    fun clearClass() {
        _selectedClassId.value = null
        _selectedSubjectId.value = null
        _currentTopic.value = null
        _currentHomework.value = null
        _currentPlanId.value = null
        _journalLessonsToday.value = emptyList()
        _hasAnyClassSchedule.value = true
        _selectedGradeCategory.value = "DAILY"
    }

    /**
     * Intentionally does NOT auto-select defaultSubjectId on class change (per AGENTS.md)
     * to prevent accidental grading in stale/unintended subjects.
     */
    fun selectClass(classId: Int?) {
        _selectedClassId.value = classId
        _selectedSubjectId.value = null
        _currentTopic.value = null
        _currentHomework.value = null
        _currentPlanId.value = null
        _selectedGradeCategory.value = "DAILY"

        if (classId != null) {
            refreshGateAttendance(classId, _selectedDate.value)
            viewModelScope.launch {
                _isLoadingLessons.value = true
                journalRepository.refreshStudents(classId)
                val hasSched = journalRepository.hasClassAnySchedule(classId)
                _hasAnyClassSchedule.value = hasSched
                val lessons = journalRepository.fetchClassScheduleToday(classId, _selectedDate.value)
                _journalLessonsToday.value = lessons
                _isLoadingLessons.value = false
            }
        } else {
            _gateAttendance.value = null
            _journalLessonsToday.value = emptyList()
            _hasAnyClassSchedule.value = true
        }
    }

    private suspend fun refreshLessonsForClass(classId: Int, date: String) {
        val lessons = journalRepository.fetchClassScheduleToday(classId, date)
        _journalLessonsToday.value = lessons
    }

    fun selectSubject(subjectId: Int, lessonNumber: Int = 1, category: String = "DAILY") {
        _selectedSubjectId.value = subjectId
        _selectedLessonNumber.value = lessonNumber
        _selectedGradeCategory.value = category
        _turniketDoneForLesson.value = false
        _lastTurniketFillCount.value = null

        val classId = _selectedClassId.value
        if (classId != null) {
            refreshGateAttendance(classId, _selectedDate.value)
            viewModelScope.launch {
                journalRepository.refreshStudents(classId)
                journalRepository.refreshGrades(classId, subjectId, _selectedDate.value)
                resolveGradingSystemForLesson(classId, subjectId)
                loadLessonTopicAndHomework(classId, subjectId, lessonNumber, _selectedDate.value)
                if (category == "QUARTERLY_EXAM") {
                    refreshQuarterStats()
                }
            }
        }
    }

    fun selectExtraSubject(subjectId: Int, lessonNumber: Int = 1, category: String = "DAILY") {
        selectSubject(subjectId, lessonNumber, category)
    }

    fun selectLesson(classId: Int, subjectId: Int, lessonNumber: Int, date: String) {
        _selectedDate.value = date
        _selectedClassId.value = classId
        _selectedSubjectId.value = subjectId
        _selectedLessonNumber.value = lessonNumber
        _selectedGradeCategory.value = "DAILY"
        _hasAnyClassSchedule.value = true
        refreshGateAttendance(classId, date)

        viewModelScope.launch {
            refreshLessonsForClass(classId, date)
            journalRepository.refreshStudents(classId)
            journalRepository.refreshGrades(classId, subjectId, date)
            resolveGradingSystemForLesson(classId, subjectId)
            loadLessonTopicAndHomework(classId, subjectId, lessonNumber, date)
        }
    }

    fun selectDate(date: String) {
        _selectedDate.value = date
        _selectedGradeCategory.value = "DAILY"
        val classId = _selectedClassId.value
        val subjectId = _selectedSubjectId.value
        val lessonNumber = _selectedLessonNumber.value
        refreshGateAttendance(classId, date)

        viewModelScope.launch {
            if (classId != null) {
                refreshLessonsForClass(classId, date)
                if (subjectId != null) {
                    journalRepository.refreshGrades(classId, subjectId, date)
                    loadLessonTopicAndHomework(classId, subjectId, lessonNumber, date)
                }
            }
        }
    }

    private suspend fun loadLessonTopicAndHomework(classId: Int, subjectId: Int, lessonNumber: Int, date: String) {
        _isTopicLoading.value = true
        val info = journalRepository.fetchLessonTopicAndHomework(classId, subjectId, lessonNumber, date)
        _currentTopic.value = info.topic
        _currentHomework.value = info.homework
        _currentPlanId.value = info.planId
        _isTopicLoading.value = false
    }

    fun loadStudentHistory(studentId: Int) {
        val subjId = _selectedSubjectId.value ?: return
        viewModelScope.launch {
            _studentRecentGrades.value = journalRepository.getRecentStudentGrades(studentId, subjId)
        }
    }

    fun addQuickStudentComment(studentId: Int, content: String, onDone: (Boolean) -> Unit) {
        val trimmed = content.trim()
        if (trimmed.isEmpty()) return
        val existingGrade = grades.value.find {
            it.studentId == studentId && (it.gradeType == "MASTERY" || it.gradeType == "DAILY") && it.value.isNotBlank()
        } ?: grades.value.find { it.studentId == studentId && it.value.isNotBlank() }

        if (existingGrade == null) {
            viewModelScope.launch {
                _toastMessage.emit("Izoh qoldirish uchun avval baho yoki davomat kiriting")
            }
            onDone(false)
            return
        }

        viewModelScope.launch {
            val teacherName = sessionManager.userFullNameFlow.first()
            val res = journalRepository.addComment(
                localGradeId = existingGrade.localId,
                authorId = 0,
                authorName = teacherName,
                content = trimmed
            )
            res.fold(
                onSuccess = {
                    _toastMessage.emit("Ota-onaga izoh yuborildi ✓")
                    syncManager.updateSyncStatus()
                    onDone(true)
                },
                onFailure = { err ->
                    _toastMessage.emit("Xatolik: ${err.message}")
                    onDone(false)
                }
            )
        }
    }

    fun navigateAdjacentLesson(direction: String) {
        val classId = _selectedClassId.value ?: return
        val subjectId = _selectedSubjectId.value ?: return
        val lessonNumber = _selectedLessonNumber.value
        val date = _selectedDate.value

        if (_isNavigatingLesson.value) return

        viewModelScope.launch {
            _isNavigatingLesson.value = true
            val result = journalRepository.fetchAdjacentLesson(classId, subjectId, lessonNumber, date, direction)
            _isNavigatingLesson.value = false

            result.fold(
                onSuccess = { adjacent ->
                    if (adjacent != null) {
                        selectLesson(classId, subjectId, adjacent.lessonNumber, adjacent.date)
                        val dirText = if (direction == "previous") "Oldingi" else "Keyingi"
                        _toastMessage.emit("$dirText darsga o'tildi: ${adjacent.date} (${adjacent.lessonNumber}-soat)")
                    } else {
                        _toastMessage.emit("Shu fan uchun bir yil oralig'ida boshqa dars topilmadi")
                    }
                },
                onFailure = { err ->
                    _toastMessage.emit("Darsni yuklab bo'lmadi: ${err.message}")
                }
            )
        }
    }

    fun saveTopicAndHomework(topic: String, homework: String) {
        val classId = _selectedClassId.value ?: return
        val subjectId = _selectedSubjectId.value ?: return
        val lessonNumber = _selectedLessonNumber.value
        val date = _selectedDate.value
        val existingPlanId = _currentPlanId.value

        viewModelScope.launch {
            _isSavingTopic.value = true
            val res = journalRepository.saveLessonTopicAndHomework(
                classId = classId,
                subjectId = subjectId,
                lessonNumber = lessonNumber,
                date = date,
                topic = topic,
                homework = homework,
                existingPlanId = existingPlanId
            )
            _isSavingTopic.value = false

            res.fold(
                onSuccess = { planId ->
                    _currentTopic.value = topic.ifBlank { null }
                    _currentHomework.value = homework.ifBlank { null }
                    if (planId != null) {
                        _currentPlanId.value = planId
                    }
                    _toastMessage.emit("Mavzu va vazifa saqlandi ✓")
                },
                onFailure = { err ->
                    _toastMessage.emit("Saqlashda xatolik: ${err.message}")
                }
            )
        }
    }

    fun refreshCurrentJournal() {
        val classId = _selectedClassId.value
        val subjectId = _selectedSubjectId.value
        val date = _selectedDate.value
        val lessonNumber = _selectedLessonNumber.value

        if (classId != null && subjectId != null) {
            viewModelScope.launch {
                _isRefreshing.value = true
                try {
                    journalRepository.refreshStudents(classId)
                    journalRepository.refreshGrades(classId, subjectId, date)
                    loadLessonTopicAndHomework(classId, subjectId, lessonNumber, date)
                } finally {
                    _isRefreshing.value = false
                }
            }
        }
    }

    fun onCellChanged(studentId: Int, gradeType: String, value: String) {
        val subjectId = _selectedSubjectId.value ?: return
        val lessonNumber = _selectedLessonNumber.value
        val date = _selectedDate.value
        val category = _selectedGradeCategory.value
        val normalizedType = if (gradeType.equals("DAILY", ignoreCase = true)) "MASTERY" else gradeType
        val activeGs = _selectedGradingSystem.value

        if (normalizedType == "MASTERY" && value.isNotBlank()) {
            val validationError = validateGradeValue(activeGs, value)
            if (validationError != null) {
                viewModelScope.launch { _toastMessage.emit(validationError) }
                return
            }
        }

        val gsId = if (normalizedType == "MASTERY") activeGs?.id?.takeIf { it > 0 } else null

        viewModelScope.launch {
            val entity = journalRepository.saveGradeDraft(
                studentId = studentId,
                subjectId = subjectId,
                lessonNumber = lessonNumber,
                gradeDate = date,
                gradeType = gradeType,
                value = value.trim(),
                gradeCategory = category,
                gradingSystemId = gsId
            )
            if (entity == null && value.isNotBlank()) {
                _toastMessage.emit("Ushbu baho tasdiqlangan, tahrirlab bo'lmaydi")
            }
            syncManager.updateSyncStatus()
        }
    }

    fun finalizeAndApprove() {
        val classId = _selectedClassId.value
        val subjectId = _selectedSubjectId.value ?: return
        val lessonNumber = _selectedLessonNumber.value
        val date = _selectedDate.value

        viewModelScope.launch {
            _isSaving.value = true
            val result = journalRepository.finalizeAndApproveGrades(subjectId, lessonNumber, date, classId)
            _isSaving.value = false

            result.fold(
                onSuccess = { count ->
                    if (count > 0) {
                        _toastMessage.emit("$count ta baho tasdiqlandi va saqlandi")
                    } else {
                        _toastMessage.emit("Yangi saqlanadigan baholar mavjud emas")
                    }
                    syncManager.updateSyncStatus()
                },
                onFailure = { error ->
                    _toastMessage.emit(error.message ?: "Saqlashda xatolik")
                    syncManager.triggerImmediateSync()
                    syncManager.updateSyncStatus()
                }
            )
        }
    }

    fun approveSelectedGrades(localIds: List<String>, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val res = journalRepository.approveSelectedGrades(localIds)
            _isSaving.value = false
            res.fold(
                onSuccess = { count ->
                    _toastMessage.emit("$count ta baho tasdiqlandi")
                    syncManager.updateSyncStatus()
                },
                onFailure = { err ->
                    _toastMessage.emit(err.message ?: "Tasdiqlashda xatolik")
                    syncManager.triggerImmediateSync()
                    syncManager.updateSyncStatus()
                }
            )
            onDone()
        }
    }

    fun triggerManualSync() {
        syncManager.triggerImmediateSync()
    }

    fun resolveConflictKeepLocal(conflict: uz.farzandim.teacher.data.model.GradeConflictItem) {
        viewModelScope.launch {
            _isResolvingConflict.value = true
            val res = journalRepository.resolveConflictKeepLocal(conflict.localId)
            _isResolvingConflict.value = false
            res.fold(
                onSuccess = {
                    _toastMessage.emit("Telefondagi baho saqlandi ✓")
                    syncManager.updateSyncStatus()
                },
                onFailure = { err ->
                    _toastMessage.emit("Xatolik yuz berdi: ${err.message}")
                }
            )
        }
    }

    fun resolveConflictAcceptRemote(conflict: uz.farzandim.teacher.data.model.GradeConflictItem) {
        viewModelScope.launch {
            _isResolvingConflict.value = true
            val res = journalRepository.resolveConflictAcceptRemote(conflict.localId)
            _isResolvingConflict.value = false
            res.fold(
                onSuccess = {
                    _toastMessage.emit("Serverdagi baho qabul qilindi ✓")
                    syncManager.updateSyncStatus()
                },
                onFailure = { err ->
                    _toastMessage.emit("Xatolik yuz berdi: ${err.message}")
                }
            )
        }
    }
}
