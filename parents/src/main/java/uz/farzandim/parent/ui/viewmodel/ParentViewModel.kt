package uz.farzandim.parent.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import uz.farzandim.parent.data.local.SessionManager
import uz.farzandim.parent.data.local.entity.*
import uz.farzandim.parent.data.model.*
import uz.farzandim.parent.data.repository.ParentRepository
import uz.farzandim.parent.data.sync.SyncManager
import uz.farzandim.parent.util.DiaryDateHelper
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalCoroutinesApi::class)
class ParentViewModel(
    private val repository: ParentRepository,
    private val sessionManager: SessionManager,
    private val syncManager: SyncManager
) : ViewModel() {

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _networkChildren = MutableStateFlow<List<ChildEntity>>(emptyList())

    val children: StateFlow<List<ChildEntity>> = combine(
        repository.childrenFlow.catch { e ->
            android.util.Log.e("ParentViewModel", "Error in childrenFlow", e)
            emit(emptyList())
        },
        _networkChildren
    ) { dbList, netList ->
        if (dbList.isNotEmpty()) dbList else netList
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _selectedChildId = MutableStateFlow<Int?>(null)
    val selectedChildId: StateFlow<Int?> = _selectedChildId.asStateFlow()

    val selectedChild: StateFlow<ChildEntity?> = combine(children, _selectedChildId) { list, id ->
        if (id != null) list.find { it.id == id } else list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    // Auto-select first child if none selected, and reload cleanly on account switch
    init {
        viewModelScope.launch {
            try {
                children.collect { list ->
                    if (_selectedChildId.value == null && list.isNotEmpty()) {
                        _selectedChildId.value = list.first().id
                    }
                }
            } catch (t: Throwable) {
                android.util.Log.e("ParentViewModel", "Error in children collect", t)
            }
        }
        viewModelScope.launch {
            try {
                sessionManager.activeAccountKeyFlow
                    .distinctUntilChanged()
                    .drop(1)
                    .collect { newKey ->
                        clearInMemoryState()
                        if (!newKey.isNullOrBlank()) {
                            refreshInitialData()
                        }
                    }
            } catch (t: Throwable) {
                android.util.Log.e("ParentViewModel", "Error observing activeAccountKeyFlow", t)
            }
        }
        refreshInitialData()
        try {
            syncManager.schedulePeriodicSync()
        } catch (t: Throwable) {
            android.util.Log.e("ParentViewModel", "Failed to schedule sync", t)
        }
    }

    private fun clearInMemoryState() {
        selectChildJob?.cancel()
        fetchScheduleJob?.cancel()
        chatJob?.cancel()
        _selectedChildId.value = null
        _networkChildren.value = emptyList()
        _networkGrades.value = emptyList()
        _comments.value = emptyList()
        _activeChatMessages.value = emptyList()
        _isChatLoading.value = false
        _nextCharge.value = null
        _balanceHistory.value = emptyList()
        _dailyMenu.value = null
        _clubGrades.value = emptyList()
        _readingAssignments.value = emptyList()
        _aiReport.value = null
        _gateAttendance.value = null
    }

    private val _networkGrades = MutableStateFlow<List<ParentGradeEntity>>(emptyList())
    private var selectChildJob: kotlinx.coroutines.Job? = null

    val grades: StateFlow<List<ParentGradeEntity>> = _selectedChildId
        .filterNotNull()
        .flatMapLatest { studentId ->
            combine(
                repository.getGradesFlow(studentId).catch { emit(emptyList()) },
                _networkGrades
            ) { dbList, netList ->
                val scopedNet = netList.filter { it.studentId == studentId }
                if (dbList.isNotEmpty()) dbList else scopedNet
            }
        }
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val unapprovedGradesCount: StateFlow<Int> = grades.map { list ->
        list.count { !it.approvedByParent }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    val todayDateStr: String
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    val todayGrades: StateFlow<List<ParentGradeEntity>> = grades.map { list ->
        val today = todayDateStr
        list.filter { it.gradeDate == today }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // Monday (YYYY-MM-DD) of the week shown in the diary. The schedule is loaded per week,
    // exactly like the web parents panel, so lessons of different schedule periods never mix.
    private val _diaryWeekStart = MutableStateFlow(
        DiaryDateHelper.toIsoDateStr(DiaryDateHelper.getMondayOfDate(Calendar.getInstance()))
    )
    private var fetchScheduleJob: kotlinx.coroutines.Job? = null

    val schedule: StateFlow<List<ParentScheduleEntity>> = combine(
        selectedChild.filterNotNull(),
        _diaryWeekStart
    ) { child, weekStart -> (child.classId ?: 0) to weekStart }
        .distinctUntilChanged()
        .flatMapLatest { (cId, weekStart) ->
            repository.getScheduleFlow(cId, weekStart).catch { emit(emptyList()) }
        }
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Called by the diary when the visible week changes. [weekStartIso] is that week's Monday. */
    fun setDiaryWeek(weekStartIso: String) {
        _diaryWeekStart.value = weekStartIso
        fetchScheduleForCurrentWeek()
    }

    private fun fetchScheduleForCurrentWeek(classId: Int? = selectedChild.value?.classId) {
        if (classId == null) return
        val weekStart = _diaryWeekStart.value
        fetchScheduleJob?.cancel()
        fetchScheduleJob = viewModelScope.launch {
            try {
                repository.fetchSchedule(classId, weekStart)
            } catch (c: kotlinx.coroutines.CancellationException) {
                throw c
            } catch (t: Throwable) {
                android.util.Log.e("ParentViewModel", "Error fetching schedule", t)
            }
        }
    }

    val holidays: StateFlow<List<HolidayEntity>> = repository.holidaysFlow
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val announcements: StateFlow<List<AnnouncementEntity>> = repository.announcementsFlow
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val currentUserId: StateFlow<Int?> = sessionManager.userIdFlow
        .catch { emit(null) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val lastSyncTimeMs: StateFlow<Long> = sessionManager.lastSyncTimeFlow
        .catch { emit(0L) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0L)

    val readAnnouncementIds: StateFlow<Set<Int>> = combine(
        announcements,
        sessionManager.lastSeenAnnouncementIdFlow.catch { emit(0) },
        sessionManager.readAnnouncementIdsFlow.catch { emit(emptySet()) }
    ) { list, lastSeenId, explicitReadIds ->
        list.filter { it.id <= lastSeenId || it.id in explicitReadIds }.map { it.id }.toSet()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val unreadAnnouncementsCount: StateFlow<Int> = combine(
        announcements,
        readAnnouncementIds
    ) { list, readIds ->
        list.count { it.id !in readIds }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    fun markAnnouncementRead(announcementId: Int) {
        viewModelScope.launch {
            sessionManager.markAnnouncementRead(announcementId)
        }
    }

    fun markAnnouncementsSeen() {
        viewModelScope.launch {
            val maxId = announcements.value.maxOfOrNull { it.id } ?: 0
            if (maxId > 0) {
                sessionManager.setLastSeenAnnouncementId(maxId)
            }
        }
    }

    private val _comments = MutableStateFlow<List<CommentItemDto>>(emptyList())
    val comments: StateFlow<List<CommentItemDto>> = _comments.asStateFlow()

    private val _activeChatMessages = MutableStateFlow<List<CommentItemDto>>(emptyList())
    val activeChatMessages: StateFlow<List<CommentItemDto>> = _activeChatMessages.asStateFlow()

    private val _isChatLoading = MutableStateFlow(false)
    val isChatLoading: StateFlow<Boolean> = _isChatLoading.asStateFlow()

    private var chatJob: kotlinx.coroutines.Job? = null

    private val _nextCharge = MutableStateFlow<NextChargeDto?>(null)
    val nextCharge: StateFlow<NextChargeDto?> = _nextCharge.asStateFlow()

    private val _balanceHistory = MutableStateFlow<List<TransactionDto>>(emptyList())
    val balanceHistory: StateFlow<List<TransactionDto>> = _balanceHistory.asStateFlow()

    private val _dailyMenu = MutableStateFlow<DailyMenuResponse?>(null)
    val dailyMenu: StateFlow<DailyMenuResponse?> = _dailyMenu.asStateFlow()

    private val _selectedMenuDate = MutableStateFlow(todayDateStr)
    val selectedMenuDate: StateFlow<String> = _selectedMenuDate.asStateFlow()

    private val _isMenuLoading = MutableStateFlow(false)
    val isMenuLoading: StateFlow<Boolean> = _isMenuLoading.asStateFlow()

    val menuSections: StateFlow<List<MealSectionDto>> = _selectedMenuDate
        .flatMapLatest { date ->
            combine(
                repository.getMenuFlow(date).catch { emit(null) },
                _dailyMenu
            ) { entity, netMenu ->
                if (entity != null && entity.menuDate == date) {
                    repository.parseMenuSectionsJson(entity.mealsJson)
                } else if (netMenu != null && (netMenu.menuDate ?: netMenu.date)?.take(10) == date) {
                    repository.mapDailyMenuToSections(netMenu)
                } else {
                    emptyList()
                }
            }
        }
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val menuNotes: StateFlow<String?> = _selectedMenuDate
        .flatMapLatest { date ->
            combine(
                repository.getMenuFlow(date).catch { emit(null) },
                _dailyMenu
            ) { entity, netMenu ->
                if (entity != null && entity.menuDate == date) {
                    entity.notes
                } else if (netMenu != null && (netMenu.menuDate ?: netMenu.date)?.take(10) == date) {
                    netMenu.notes
                } else {
                    null
                }
            }
        }
        .catch { emit(null) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val clubs: StateFlow<List<ClubEntity>> = _selectedChildId
        .filterNotNull()
        .flatMapLatest { studentId ->
            repository.getClubsFlow(studentId).catch { emit(emptyList()) }
        }
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _clubGrades = MutableStateFlow<List<ClubGradeDto>>(emptyList())
    val clubGrades: StateFlow<List<ClubGradeDto>> = _clubGrades.asStateFlow()

    val books: StateFlow<List<BookEntity>> = repository.booksFlow
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _readingAssignments = MutableStateFlow<List<ReadingAssignmentDto>>(emptyList())
    val readingAssignments: StateFlow<List<ReadingAssignmentDto>> = _readingAssignments.asStateFlow()

    private val _aiReport = MutableStateFlow<AiWeeklyReportDto?>(null)
    val aiReport: StateFlow<AiWeeklyReportDto?> = _aiReport.asStateFlow()

    private val _isAiReportLoading = MutableStateFlow(false)
    val isAiReportLoading: StateFlow<Boolean> = _isAiReportLoading.asStateFlow()

    private val _gateAttendance = MutableStateFlow<ParentGateAttendanceResponse?>(null)
    val gateAttendance: StateFlow<ParentGateAttendanceResponse?> = _gateAttendance.asStateFlow()

    fun selectChild(studentId: Int) {
        selectChildJob?.cancel()
        _selectedChildId.value = studentId
        _networkGrades.value = emptyList()
        _nextCharge.value = null
        _balanceHistory.value = emptyList()
        _clubGrades.value = emptyList()
        _readingAssignments.value = emptyList()
        _aiReport.value = null
        _gateAttendance.value = null

        selectChildJob = viewModelScope.launch {
            try {
                repository.fetchGrades(studentId).onSuccess { list ->
                    if (_selectedChildId.value == studentId) {
                        _networkGrades.value = list.filter { it.studentId == studentId }
                    }
                }
                repository.getNextCharge(studentId).onSuccess {
                    if (_selectedChildId.value == studentId) {
                        _nextCharge.value = it
                    }
                }
                repository.getParentGateAttendance(studentId).onSuccess {
                    if (_selectedChildId.value == studentId) {
                        _gateAttendance.value = it
                    }
                }
                val child = children.value.find { it.id == studentId }
                fetchScheduleForCurrentWeek(child?.classId)
            } catch (c: kotlinx.coroutines.CancellationException) {
                throw c
            } catch (t: Throwable) {
                android.util.Log.e("ParentViewModel", "Error in selectChild", t)
            }
        }
    }

    fun fetchComments() {
        viewModelScope.launch {
            try {
                repository.getCommentsFeed().onSuccess { list ->
                    _comments.value = list
                }
            } catch (t: Throwable) {
                android.util.Log.e("ParentViewModel", "Error in fetchComments", t)
            }
        }
    }

    fun refreshInitialData() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                repository.fetchChildren().onSuccess { list ->
                    _networkChildren.value = list
                    if (list.isNotEmpty()) {
                        val currentId = _selectedChildId.value
                        val activeId = if (currentId != null && list.any { it.id == currentId }) {
                            currentId
                        } else {
                            list.first().id
                        }
                        _selectedChildId.value = activeId
                        repository.fetchGrades(activeId).onSuccess { gList ->
                            if (_selectedChildId.value == activeId) {
                                _networkGrades.value = gList.filter { it.studentId == activeId }
                            }
                        }
                        val activeChild = list.find { it.id == activeId }
                        fetchScheduleForCurrentWeek(activeChild?.classId)
                        repository.getNextCharge(activeId).onSuccess {
                            if (_selectedChildId.value == activeId) {
                                _nextCharge.value = it
                            }
                        }
                        repository.getParentGateAttendance(activeId).onSuccess {
                            if (_selectedChildId.value == activeId) {
                                _gateAttendance.value = it
                            }
                        }
                    } else {
                        _selectedChildId.value = null
                        _networkGrades.value = emptyList()
                    }
                    sessionManager.updateLastSyncTime()
                }
                repository.fetchHolidays()
                repository.fetchAnnouncements()
                fetchComments()
                syncManager.flushSyncQueue()
            } catch (t: Throwable) {
                android.util.Log.e("ParentViewModel", "Error in refreshInitialData", t)
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun approveGrade(gradeId: Int) {
        viewModelScope.launch {
            repository.approveGrade(gradeId)
        }
    }

    fun approveAllWeek(gradeIds: List<Int>) {
        viewModelScope.launch {
            repository.approveAllWeek(gradeIds)
        }
    }

    fun votePoll(announcementId: Int, optionId: Int) {
        viewModelScope.launch {
            repository.votePoll(announcementId, optionId)
        }
    }

    fun clearActiveChat() {
        chatJob?.cancel()
        _activeChatMessages.value = emptyList()
        _isChatLoading.value = false
    }

    fun loadGradeChat(gradeId: Int) {
        chatJob?.cancel()
        chatJob = viewModelScope.launch {
            _isChatLoading.value = true
            _activeChatMessages.value = _comments.value
                .filter { it.gradeId == gradeId }
                .sortedBy { it.createdAt ?: "" }
            try {
                repository.getGradeComments(gradeId).onSuccess { list ->
                    _activeChatMessages.value = list.sortedBy { it.createdAt ?: "" }
                }
            } finally {
                _isChatLoading.value = false
            }
        }
    }

    fun loadMenuChat(menuDate: String, parentId: Int? = null) {
        val cleanDate = menuDate.take(10)
        chatJob?.cancel()
        chatJob = viewModelScope.launch {
            _isChatLoading.value = true
            val targetParentId = parentId?.takeIf { it > 0 } ?: sessionManager.getUserId()
            _activeChatMessages.value = _comments.value
                .filter {
                    it.type == "MENU" &&
                        (it.menuDate ?: it.createdAt ?: "").take(10) == cleanDate &&
                        (targetParentId == null || it.parentId == null || it.parentId == targetParentId)
                }
                .sortedBy { it.createdAt ?: "" }
            if (targetParentId == null || targetParentId <= 0) {
                _isChatLoading.value = false
                return@launch
            }
            try {
                repository.getMenuComments(cleanDate, targetParentId).onSuccess { list ->
                    _activeChatMessages.value = list.sortedBy { it.createdAt ?: "" }
                }
            } finally {
                _isChatLoading.value = false
            }
        }
    }

    fun createGradeComment(gradeId: Int, content: String, onComplete: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val result = repository.createGradeComment(gradeId, content)
            if (result.isSuccess) {
                fetchComments()
                repository.getGradeComments(gradeId).onSuccess { list ->
                    _activeChatMessages.value = list.sortedBy { it.createdAt ?: "" }
                }
            }
            onComplete(result.isSuccess)
        }
    }

    fun createMenuComment(
        menuDate: String,
        content: String,
        parentId: Int? = null,
        onComplete: (Boolean) -> Unit = {}
    ) {
        val cleanDate = menuDate.take(10)
        viewModelScope.launch {
            val result = repository.createMenuComment(cleanDate, content)
            if (result.isSuccess) {
                fetchComments()
                val targetParentId = parentId?.takeIf { it > 0 } ?: sessionManager.getUserId()
                if (targetParentId != null && targetParentId > 0) {
                    repository.getMenuComments(cleanDate, targetParentId).onSuccess { list ->
                        _activeChatMessages.value = list.sortedBy { it.createdAt ?: "" }
                    }
                }
            }
            onComplete(result.isSuccess)
        }
    }

    fun fetchBalanceHistory(studentId: Int) {
        viewModelScope.launch {
            repository.getBalanceHistory(studentId).onSuccess {
                if (_selectedChildId.value == studentId) {
                    _balanceHistory.value = it
                }
            }
        }
    }

    fun selectMenuDate(dateStr: String) {
        val cleanDate = dateStr.take(10)
        _selectedMenuDate.value = cleanDate
        fetchDailyMenu(cleanDate)
    }

    fun fetchDailyMenu(dateStr: String = _selectedMenuDate.value) {
        val cleanDate = dateStr.take(10)
        viewModelScope.launch {
            _isMenuLoading.value = true
            try {
                repository.fetchMenu(cleanDate).onSuccess {
                    _dailyMenu.value = it
                }
            } finally {
                _isMenuLoading.value = false
            }
        }
    }

    fun fetchClubs(studentId: Int) {
        viewModelScope.launch {
            repository.fetchClubs(studentId)
        }
    }

    fun fetchClubGrades(studentId: Int? = null) {
        val targetId = studentId ?: _selectedChildId.value ?: return
        viewModelScope.launch {
            repository.getClubGrades(targetId).onSuccess { list ->
                if (_selectedChildId.value == targetId) {
                    _clubGrades.value = list.filter { it.studentId == targetId }
                }
            }
        }
    }

    fun requestJoinClub(clubId: Int, studentId: Int) {
        viewModelScope.launch {
            repository.requestJoinClub(clubId, studentId)
        }
    }

    fun cancelClubRequest(clubId: Int, studentId: Int) {
        viewModelScope.launch {
            repository.cancelClubRequest(clubId, studentId)
        }
    }

    fun fetchBooks(level: Int? = null) {
        viewModelScope.launch {
            repository.fetchBooks(level)
        }
    }

    fun fetchReadingAssignments(studentId: Int? = null) {
        val targetId = studentId ?: _selectedChildId.value ?: return
        viewModelScope.launch {
            repository.getReadingAssignments(targetId).onSuccess { list ->
                if (_selectedChildId.value == targetId) {
                    _readingAssignments.value = list.filter { it.studentId == targetId }
                }
            }
        }
    }

    fun fetchAiReport(studentId: Int? = null) {
        val targetId = studentId ?: _selectedChildId.value ?: return
        viewModelScope.launch {
            _isAiReportLoading.value = true
            try {
                repository.getLatestAiReport(targetId).onSuccess {
                    if (_selectedChildId.value == targetId) {
                        _aiReport.value = it
                    }
                }
            } catch (_: Exception) {
            } finally {
                _isAiReportLoading.value = false
            }
        }
    }
}
