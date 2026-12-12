package uz.farzandim.teacher.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import uz.farzandim.teacher.data.local.entity.ClassEntity
import uz.farzandim.teacher.data.local.entity.TodayLessonEntity
import uz.farzandim.teacher.data.model.DaySummaryDto
import uz.farzandim.teacher.data.remote.ApiService
import uz.farzandim.teacher.data.repository.JournalRepository
import uz.farzandim.teacher.data.repository.ScheduleRepository
import uz.farzandim.teacher.data.repository.TeacherPortalRepository
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    private val scheduleRepository: ScheduleRepository,
    private val journalRepository: JournalRepository,
    private val portalRepository: TeacherPortalRepository,
    private val apiService: ApiService
) : ViewModel() {

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private val _selectedDate = MutableStateFlow(dateFormat.format(Date()))
    val selectedDate: StateFlow<String> = _selectedDate.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _holidayDates = MutableStateFlow<Set<String>>(emptySet())
    val holidayDates: StateFlow<Set<String>> = _holidayDates.asStateFlow()

    private val _monthSummary = MutableStateFlow<Map<String, DaySummaryDto>>(emptyMap())
    val monthSummary: StateFlow<Map<String, DaySummaryDto>> = _monthSummary.asStateFlow()

    private val _unreadCommentsCount = MutableStateFlow(0)
    val unreadCommentsCount: StateFlow<Int> = _unreadCommentsCount.asStateFlow()

    private val loadedMonths = mutableSetOf<String>()

    val managedClasses: StateFlow<List<ClassEntity>> = journalRepository.getClassesFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val scheduleMeta = scheduleRepository.scheduleMeta

    val todayLessons: StateFlow<List<TodayLessonEntity>> = _selectedDate
        .flatMapLatest { date -> scheduleRepository.getTodayLessonsFlow(date) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch { journalRepository.cleanupStaleGrades() }
        refresh()
        viewModelScope.launch { journalRepository.refreshClasses() }
        viewModelScope.launch {
            portalRepository.getHolidays().onSuccess { list ->
                _holidayDates.value = list.mapNotNull { it.date?.take(10)?.takeIf { d -> d.isNotBlank() } }.toSet()
            }
        }
        val cal = Calendar.getInstance()
        loadMonthSummary(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
        refreshUnreadCommentsCount()
    }

    fun refreshUnreadCommentsCount() {
        viewModelScope.launch {
            try {
                val res = apiService.getUnreadCommentsCount()
                if (res.isSuccessful) {
                    _unreadCommentsCount.value = res.body()?.totalUnread ?: 0
                }
            } catch (_: Exception) {}
        }
    }

    fun loadMonthSummary(year: Int, month: Int, force: Boolean = false) {
        val key = "$year-$month"
        if (!force && loadedMonths.contains(key)) return
        viewModelScope.launch {
            scheduleRepository.getTeacherMonthSummary(year, month).onSuccess { resp ->
                loadedMonths.add(key)
                val updated = _monthSummary.value.toMutableMap()
                resp.days.forEach { d ->
                    updated[d.date] = d
                }
                _monthSummary.value = updated
            }
        }
    }

    fun selectDate(date: String) {
        _selectedDate.value = date
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _isLoading.value = true
            scheduleRepository.refreshTodayLessons(_selectedDate.value)
            _isLoading.value = false
        }
        refreshUnreadCommentsCount()
    }
}
