package uz.farzandim.teacher.ui.screens.journal

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import kotlinx.coroutines.flow.collectLatest
import uz.farzandim.teacher.data.local.entity.ClassEntity
import uz.farzandim.teacher.data.local.entity.GradeEntity
import uz.farzandim.teacher.data.local.entity.StudentEntity
import uz.farzandim.teacher.data.local.entity.SubjectEntity
import uz.farzandim.teacher.data.model.GateAttendanceItemDto
import uz.farzandim.teacher.data.model.GradingSystemItem
import uz.farzandim.teacher.data.model.JournalLessonItem
import uz.farzandim.teacher.ui.components.*
import uz.farzandim.teacher.ui.theme.*
import uz.farzandim.teacher.ui.viewmodel.JournalViewModel
import uz.farzandim.teacher.util.*
import java.text.SimpleDateFormat
import java.util.*

fun formatShortUzbekDate(dateStr: String): String {
    return try {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val d = sdf.parse(dateStr) ?: Date()
        val cal = Calendar.getInstance().apply { time = d }
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val monthShort = arrayOf("Yan", "Fev", "Mar", "Apr", "May", "Iyun", "Iyul", "Avg", "Sen", "Okt", "Noy", "Dek")
        "$day-${monthShort[cal.get(Calendar.MONTH)]}"
    } catch (_: Exception) {
        dateStr
    }
}

data class WeekdayTheme(
    val day: Int,
    val name: String,
    val shortName: String,
    val badgeBg: Color,
    val badgeText: Color,
    val border: Color,
    val bg: Color,
    val textColor: Color
)

fun getWeekdayTheme(dateStr: String): WeekdayTheme {
    val dayOfWeek = try {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val d = sdf.parse(dateStr) ?: Date()
        val cal = Calendar.getInstance().apply { time = d }
        cal.get(Calendar.DAY_OF_WEEK) - 1
    } catch (_: Exception) {
        1
    }
    return when (dayOfWeek) {
        0 -> WeekdayTheme(0, "Yakshanba", "Yak", Color(0xFFE11D48), Color.White, Color(0xFFFDA4AF), Color(0xFFFFF1F2), Color(0xFF881337))
        1 -> WeekdayTheme(1, "Dushanba", "Dush", Color(0xFF2563EB), Color.White, Color(0xFF93C5FD), Color(0xFFEFF6FF), Color(0xFF1E3A8A))
        2 -> WeekdayTheme(2, "Seshanba", "Sesh", Color(0xFF059669), Color.White, Color(0xFF6EE7B7), Color(0xFFECFDF5), Color(0xFF064E3B))
        3 -> WeekdayTheme(3, "Chorshanba", "Chor", Color(0xFF9333EA), Color.White, Color(0xFFD8B4FE), Color(0xFFFAF5FF), Color(0xFF581C87))
        4 -> WeekdayTheme(4, "Payshanba", "Pay", Color(0xFFD97706), Color.White, Color(0xFFFCD34D), Color(0xFFFFFBEB), Color(0xFF78350F))
        5 -> WeekdayTheme(5, "Juma", "Jum", Color(0xFF0D9488), Color.White, Color(0xFF5EEAD4), Color(0xFFF0FDFA), Color(0xFF134E4A))
        6 -> WeekdayTheme(6, "Shanba", "Shan", Color(0xFFEA580C), Color.White, Color(0xFFFDBA74), Color(0xFFFFF7ED), Color(0xFF7C2D12))
        else -> WeekdayTheme(1, "Dushanba", "Dush", Color(0xFF2563EB), Color.White, Color(0xFF93C5FD), Color(0xFFEFF6FF), Color(0xFF1E3A8A))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JournalScreen(
    viewModel: JournalViewModel,
    onOpenComment: (localGradeId: String, studentName: String, className: String, subjectName: String, date: String) -> Unit,
    onOpenLessonPlans: () -> Unit = {},
    onOpenScheduleTab: () -> Unit = {}
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    val classes by viewModel.classes.collectAsState()
    val subjects by viewModel.subjects.collectAsState()
    val selectedClassId by viewModel.selectedClassId.collectAsState()
    val selectedSubjectId by viewModel.selectedSubjectId.collectAsState()
    val selectedLessonNumber by viewModel.selectedLessonNumber.collectAsState()
    val selectedDate by viewModel.selectedDate.collectAsState()
    val journalLessonsToday by viewModel.journalLessonsToday.collectAsState()
    val hasAnyClassSchedule by viewModel.hasAnyClassSchedule.collectAsState()
    val isLoadingLessons by viewModel.isLoadingLessons.collectAsState()
    val currentTopic by viewModel.currentTopic.collectAsState()
    val currentHomework by viewModel.currentHomework.collectAsState()
    val isTopicLoading by viewModel.isTopicLoading.collectAsState()
    val isNavigatingLesson by viewModel.isNavigatingLesson.collectAsState()
    val isSavingTopic by viewModel.isSavingTopic.collectAsState()
    val students by viewModel.students.collectAsState()
    val grades by viewModel.grades.collectAsState()
    val isSaving by viewModel.isSaving.collectAsState()
    val selectedGradeCategory by viewModel.selectedGradeCategory.collectAsState()
    val lastGradeDaysAgoMap by viewModel.lastGradeDaysAgoMap.collectAsState()
    val conflicts by viewModel.conflicts.collectAsState()
    val isResolvingConflict by viewModel.isResolvingConflict.collectAsState()
    val studentRecentGrades by viewModel.studentRecentGrades.collectAsState()
    val quarterPresets by viewModel.quarterPresets.collectAsState()
    val selectedQuarterPreset by viewModel.selectedQuarterPreset.collectAsState()
    val quarterStats by viewModel.quarterStats.collectAsState()
    val isLoadingQuarterStats by viewModel.isLoadingQuarterStats.collectAsState()
    val gateAttendance by viewModel.gateAttendance.collectAsState()
    val lastTurniketFillCount by viewModel.lastTurniketFillCount.collectAsState()
    val turniketDoneForLesson by viewModel.turniketDoneForLesson.collectAsState()
    val gradingSystems by viewModel.gradingSystems.collectAsState()
    val selectedGradingSystem by viewModel.selectedGradingSystem.collectAsState()

    val currentDayTheme = remember(selectedDate) { getWeekdayTheme(selectedDate) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(lastTurniketFillCount) {
        val cnt = lastTurniketFillCount
        if (cnt != null) {
            val res = snackbarHostState.showSnackbar(
                message = "Turniket bo'yicha $cnt ta davomat belgilandi. Tasdiqlangan kataklar o'zgarmadi.",
                actionLabel = "Bekor",
                duration = SnackbarDuration.Long
            )
            if (res == SnackbarResult.ActionPerformed) {
                viewModel.undoTurniketFill()
            } else {
                viewModel.dismissTurniketSnackbar()
            }
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshCurrentJournal()
    }

    var showLessonPickerSheet by remember { mutableStateOf(false) }
    var showDatePickerSheet by remember { mutableStateOf(false) }
    var showTopicSheet by remember { mutableStateOf(false) }
    var showGradingSystemSheet by remember { mutableStateOf(false) }
    var numericInputTarget by remember { mutableStateOf<Pair<StudentEntity, String>?>(null) }
    var activeStudentIndex by remember { mutableStateOf<Int?>(null) }

    // 04-5 Multi-select approval mode
    var selectionMode by remember { mutableStateOf(false) }
    val selectedGradeIds = remember { mutableStateListOf<String>() }

    LaunchedEffect(selectedClassId, selectedSubjectId, selectedDate, selectedLessonNumber) {
        selectionMode = false
        selectedGradeIds.clear()
    }

    LaunchedEffect(Unit) {
        viewModel.toastMessage.collectLatest { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    val curClassName = classes.find { it.id == selectedClassId }?.name
    val curSubjectName = subjects.find { it.id == selectedSubjectId }?.name
        ?: journalLessonsToday.find { it.subjectId == selectedSubjectId }?.subjectName

    Box(modifier = Modifier.fillMaxSize().background(AppBackground)) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
    ) {
        // ── 1. MULTI-SELECT BAR (04-5) OR TOP PICKER STRIP (04-2) ──
        if (selectionMode) {
            Surface(
                color = OxfordSlate,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconButton(
                            onClick = {
                                selectionMode = false
                                selectedGradeIds.clear()
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Bekor", tint = Color.White)
                        }
                        Text(
                            text = "${selectedGradeIds.size} ta baho tanlandi",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                    TextButton(onClick = {
                        val allLockable = grades.filter {
                            (it.gradeType == "MASTERY" || it.gradeType == "DAILY" || it.gradeType == "ATTENDANCE") &&
                                it.value.isNotBlank() && it.status != "approved"
                        }.map { it.localId }
                        selectedGradeIds.clear()
                        selectedGradeIds.addAll(allLockable)
                    }) {
                        Text("HAMMASI", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        } else {
            Surface(
                color = CardBackground,
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Class pill -> opens 04-1 Sheet
                        Surface(
                            color = AppBackground,
                            border = BorderStroke(1.dp, BorderMedium),
                            shape = ShapeMd,
                            modifier = Modifier
                                .weight(0.9f)
                                .height(40.dp)
                                .clip(ShapeMd)
                                .clickable { showLessonPickerSheet = true }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = curClassName ?: "Sinf tanlang",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (curClassName != null) TextPrimary else TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = TextMuted, modifier = Modifier.size(18.dp))
                            }
                        }

                        // Subject pill -> opens 04-1 Sheet
                        Surface(
                            color = AppBackground,
                            border = BorderStroke(1.dp, BorderMedium),
                            shape = ShapeMd,
                            modifier = Modifier
                                .weight(1.4f)
                                .height(40.dp)
                                .clip(ShapeMd)
                                .clickable { showLessonPickerSheet = true }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (curSubjectName != null) "${selectedLessonNumber}-soat: $curSubjectName" else "Fan tanlanmagan",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (curSubjectName != null) TextPrimary else TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = TextMuted, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    // 3-way Category Segmented Control (Kundalik / Choraklik / Imtihon)
                    if (selectedClassId != null && selectedSubjectId != null) {
                        val categories = listOf("DAILY", "QUARTERLY_EXAM", "SEMESTER_EXAM")
                        val catIdx = categories.indexOf(selectedGradeCategory).coerceAtLeast(0)
                        EditorialSegmentedControl(
                            options = listOf("Kundalik", "Choraklik", "Imtihon"),
                            selectedIndex = catIdx,
                            onSelect = { idx -> viewModel.selectGradeCategory(categories[idx]) },
                            activeColor = if (selectedGradeCategory == "QUARTERLY_EXAM") HarvardCrimson else OxfordSlate
                        )

                        // Grading System Selector Row ("Baho tizimi")
                        val activeGs = selectedGradingSystem ?: DEFAULT_FIVE_POINT_SYSTEM
                        Surface(
                            color = OxfordSlateLight,
                            border = BorderStroke(1.dp, BorderLight),
                            shape = ShapeMd,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp)
                                .clip(ShapeMd)
                                .clickable { showGradingSystemSheet = true }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Tune, contentDescription = null, tint = OxfordSlate, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "Baho tizimi:",
                                        fontSize = 11.sp,
                                        color = TextMuted,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = activeGs.name,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = OxfordSlate,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    EditorialTag(
                                        text = formatGradingSystemRange(activeGs),
                                        fg = OxfordSlate,
                                        bg = CardBackground,
                                        border = BorderLight
                                    )
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = OxfordSlate, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    // Weekday-themed Date Navigator
                    Surface(
                        color = currentDayTheme.bg,
                        border = BorderStroke(1.dp, currentDayTheme.border),
                        shape = ShapeMd,
                        modifier = Modifier.fillMaxWidth().height(42.dp).clip(ShapeMd)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(44.dp)
                                    .fillMaxHeight()
                                    .clickable(enabled = selectedClassId != null && selectedSubjectId != null && !isNavigatingLesson) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.navigateAdjacentLesson("previous")
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (isNavigatingLesson) {
                                    CircularProgressIndicator(strokeWidth = 2.dp, color = currentDayTheme.textColor, modifier = Modifier.size(14.dp))
                                } else {
                                    Icon(Icons.Default.ChevronLeft, contentDescription = "Oldingi dars", tint = currentDayTheme.textColor)
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clickable { showDatePickerSheet = true },
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(color = currentDayTheme.badgeBg) {
                                    Text(
                                        text = currentDayTheme.name.uppercase(),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = currentDayTheme.badgeText,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "${formatShortUzbekDate(selectedDate)} · ${selectedGradeCategoryLabel(selectedGradeCategory)}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = currentDayTheme.textColor
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .width(44.dp)
                                    .fillMaxHeight()
                                    .clickable(enabled = selectedClassId != null && selectedSubjectId != null && !isNavigatingLesson) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.navigateAdjacentLesson("next")
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.ChevronRight, contentDescription = "Keyingi dars", tint = currentDayTheme.textColor)
                            }
                        }
                    }
                }
            }
        }

        // ── 2. TOPIC & HOMEWORK BAR (04-2 + 04-4) OR CHORAKLIK FORMULA BANNER (04-6) OR TURNIKET STRIP (04-7) ──
        if (selectedClassId != null && selectedSubjectId != null) {
            if (selectedGradeCategory == "QUARTERLY_EXAM") {
                val eligibleCount = quarterStats.values.count { it.hasGrades }
                val appliedCount = students.count { st ->
                    val stStats = quarterStats[st.id]
                    val qGrade = grades.find {
                        it.studentId == st.id &&
                            (it.gradeType == "MASTERY" || it.gradeType == "DAILY") &&
                            it.gradeCategory.equals("QUARTERLY_EXAM", ignoreCase = true) &&
                            it.value.isNotBlank()
                    }
                    stStats?.hasGrades == true && qGrade?.value == stStats.rounded5.toString()
                }
                val allApplied = eligibleCount > 0 && appliedCount >= eligibleCount
                var showQuarterMenu by remember { mutableStateOf(false) }

                Surface(
                    color = Color(0xFFFFFBEB),
                    border = BorderStroke(1.dp, Color(0xFFFDE68A)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFF59E0B).copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Calculate, contentDescription = null, tint = AmberBadge, modifier = Modifier.size(18.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Choraklik rejim · ${selectedQuarterPreset?.name ?: "Joriy chorak"}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF451A03),
                                        modifier = Modifier.clickable(enabled = quarterPresets.isNotEmpty()) { showQuarterMenu = true }
                                    )
                                    Surface(color = Color(0xFFFEF3C7), border = BorderStroke(1.dp, Color(0xFFFCD34D)), shape = ShapePill) {
                                        Text("5 BALLIK TIZIM", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = AmberBadge, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                    }
                                }
                                DropdownMenu(expanded = showQuarterMenu, onDismissRequest = { showQuarterMenu = false }) {
                                    quarterPresets.forEach { pr ->
                                        DropdownMenuItem(
                                            text = { Text("${pr.name} (${pr.startDate.take(10)} – ${pr.endDate.take(10)})") },
                                            onClick = {
                                                viewModel.selectQuarterPreset(pr)
                                                showQuarterMenu = false
                                            }
                                        )
                                    }
                                }
                                Text(
                                    text = "Kundalik baholar 20 ga ko'paytirilib, chorakdagi barcha ballarning aniq o'rtachasi hisoblandi. O'rtachani bossangiz — baho katagiga tushadi.",
                                    fontSize = 11.sp,
                                    color = Color(0xFF92400E),
                                    lineHeight = 14.sp
                                )
                            }
                        }
                        EditorialButton(
                            text = if (isLoadingQuarterStats) "Hisoblanmoqda..." else if (allApplied) "Hammasiga qo'yildi ($appliedCount)" else "Barchaga o'rtachani to'ldirish",
                            style = EditorialButtonStyle.CRIMSON,
                            compact = true,
                            icon = Icons.Default.Bolt,
                            enabled = !isLoadingQuarterStats && eligibleCount > 0,
                            onClick = { viewModel.applyQuarterAverageForAll() },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            } else {
                Surface(
                    color = CardBackground,
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showTopicSheet = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (isTopicLoading) "Mavzu yuklanmoqda..." else "Mavzu: ${currentTopic ?: "Kiritilmagan"}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (currentTopic.isNullOrBlank()) TextMuted else TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Uyga vazifa: ${currentHomework ?: "+ Qo'shish"}",
                                fontSize = 11.sp,
                                fontStyle = if (currentHomework.isNullOrBlank()) FontStyle.Italic else FontStyle.Normal,
                                color = if (currentHomework.isNullOrBlank()) HarvardCrimson else TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(Icons.Default.Edit, contentDescription = "Mavzuni tahrirlash", tint = HarvardCrimson, modifier = Modifier.size(16.dp))
                    }
                }

                // 04-7 Qorovul Turniket Gate Strip
                val gate = gateAttendance
                if (selectedGradeCategory == "DAILY" && gate != null && gate.enabled) {
                    val mappedCount = students.count { gate.items[it.id.toString()]?.mapped == true }
                    val arrivedCount = students.count { !gate.items[it.id.toString()]?.incomingTime.isNullOrBlank() }
                    Surface(
                        color = Color(0xFFEEF2FF),
                        border = BorderStroke(1.dp, Color(0xFFC7D2FE)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF10B981)))
                            Text(
                                text = "Turniket: $arrivedCount/$mappedCount kelgan",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF1E1B4B),
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                color = if (turniketDoneForLesson) EmeraldBadge else OxfordSlate,
                                shape = ShapeSm,
                                modifier = Modifier
                                    .height(32.dp)
                                    .clip(ShapeSm)
                                    .clickable { viewModel.fillAttendanceFromTurniket() }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (turniketDoneForLesson) Icons.Default.Check else Icons.Default.Bolt,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (turniketDoneForLesson) "To'ldirildi" else "Turniketdan to'ldirish",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // ── 3. STAGE CONTENT ──
        when {
            selectedClassId == null -> {
                // Step 1: Select Class (04-1 inline fallback)
                Column(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "1-BOSQICH · SINFNI TANLANG",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 0.8.sp,
                        color = TextMuted
                    )
                    Text(
                        text = "Sinfni tanlang",
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = TextPrimary
                    )
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(classes, key = { it.id }) { cls ->
                            Surface(
                                color = CardBackground,
                                border = BorderStroke(1.dp, BorderLight),
                                modifier = Modifier.fillMaxWidth().clickable { viewModel.selectClass(cls.id) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("${cls.name} sinfi", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = HarvardCrimson)
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            if (cls.isMainTeacher) {
                                                EditorialTag("Sinf rahbari", Color.White, OxfordSlate, OxfordSlate)
                                            }
                                            if (!cls.defaultSubjectName.isNullOrBlank()) {
                                                EditorialTag(cls.defaultSubjectName, BlueBadge, BlueBadgeBg, BlueBadgeBorder)
                                            }
                                        }
                                    }
                                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TextMuted)
                                }
                            }
                        }
                    }
                }
            }

            selectedSubjectId == null && !hasAnyClassSchedule && !isLoadingLessons -> {
                // 15-4: Empty state — class has NO schedule configured yet
                Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                    Surface(
                        color = CardBackground,
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            EditorialTag("1-qadam kerak", AmberBadge, AmberBadgeBg, AmberBadgeBorder)
                            Text(
                                text = "Dars jadvali hali tuzilmagan",
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Bold,
                                fontSize = 19.sp,
                                color = TextPrimary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "${curClassName ?: "Sinf"} sinfi uchun dars jadvali belgilanmagan. Jurnalda fan tanlash uchun avval haftalik jadvalni tuzing.",
                                fontSize = 13.sp,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                            EditorialButton(
                                text = "Jadval tuzish",
                                style = EditorialButtonStyle.CRIMSON,
                                onClick = onOpenScheduleTab,
                                modifier = Modifier.fillMaxWidth()
                            )
                            EditorialButton(
                                text = "Boshqa sinfni tanlash",
                                style = EditorialButtonStyle.OUTLINE,
                                onClick = { viewModel.clearClass() },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "Siz sinf rahbari bo'lmasangiz, sinf rahbari yoki adminga murojaat qiling.",
                                fontSize = 11.sp,
                                color = TextMuted,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            selectedSubjectId == null -> {
                // Step 2: Choose Today's Lesson or Extra Subject (04-1)
                Column(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "2-BOSQICH · ${curClassName ?: ""} · DARSNI TANLANG",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 0.8.sp,
                        color = TextMuted
                    )
                    if (isLoadingLessons) {
                        SkeletonList(count = 3)
                    } else if (journalLessonsToday.isEmpty()) {
                        Surface(
                            color = CardBackground,
                            border = BorderStroke(1.dp, BorderLight),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Default.Weekend, contentDescription = null, tint = HarvardCrimson, modifier = Modifier.size(38.dp))
                                Text("Bu kunda dars belgilanmagan", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                                Text("Boshqa sanani tanlang yoki jadvaldan tashqari qo'shimcha fan oching.", fontSize = 12.sp, color = TextMuted, textAlign = TextAlign.Center)
                                EditorialButton(
                                    text = "Sinf va fanni tanlash",
                                    style = EditorialButtonStyle.OXFORD,
                                    compact = true,
                                    onClick = { showLessonPickerSheet = true }
                                )
                            }
                        }
                    } else {
                        val curCls = classes.find { it.id == selectedClassId }
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(journalLessonsToday) { lesson ->
                                val isOwn = curCls?.defaultSubjectId == lesson.subjectId
                                Surface(
                                    color = if (isOwn) BlueBadgeBg.copy(alpha = 0.45f) else CardBackground,
                                    border = BorderStroke(1.dp, if (isOwn) BlueBadgeBorder else BorderLight),
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        viewModel.selectSubject(lesson.subjectId, lesson.lessonNumber, selectedGradeCategory)
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Text("${lesson.lessonNumber}-SOAT", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                                                if (isOwn) EditorialTag("Asosiy faningiz", BlueBadge, BlueBadgeBg, BlueBadgeBorder)
                                            }
                                            Text(lesson.subjectName, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = HarvardCrimson)
                                        }
                                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TextMuted)
                                    }
                                }
                            }
                            item {
                                Surface(
                                    color = AppBackground,
                                    border = BorderStroke(1.dp, BorderMedium),
                                    modifier = Modifier.fillMaxWidth().clickable { showLessonPickerSheet = true }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text("Jadvaldan tashqari fan", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = OxfordSlate)
                                            Text("Qo'shimcha dars yoki almashtirish uchun", fontSize = 12.sp, color = TextMuted)
                                        }
                                        Icon(Icons.Default.Add, contentDescription = null, tint = HarvardCrimson)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                // ── STEP 3: 412dp-FIT GRADING MATRIX (04-2 / 04-6 / 04-7) ──
                val isQuarterMode = selectedGradeCategory == "QUARTERLY_EXAM"
                val gradesByStudent = remember(grades) { grades.groupBy { it.studentId } }
                fun matchesActiveCategory(g: GradeEntity): Boolean {
                    val cat = g.gradeCategory.uppercase()
                    return when (selectedGradeCategory) {
                        "QUARTERLY_EXAM" -> cat == "QUARTERLY_EXAM"
                        "SEMESTER_EXAM" -> cat == "SEMESTER_EXAM"
                        else -> cat == "DAILY" || cat == "REGULAR"
                    }
                }
                val enteredCount = grades.count {
                    (it.gradeType == "MASTERY" || it.gradeType == "DAILY") && matchesActiveCategory(it) && it.value.isNotBlank()
                }
                val gateItems = gateAttendance?.takeIf { it.enabled }?.items ?: emptyMap()

                Column(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    // Header row (no horizontal scroll — fits 360dp-412dp cleanly)
                    Surface(
                        color = AppBackground,
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("№", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted, modifier = Modifier.width(26.dp), textAlign = TextAlign.Center)
                            Text(
                                text = if (gateItems.isNotEmpty() && !isQuarterMode) "O'QUVCHI · TURNIKET" else "O'QUVCHI ISMI",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextMuted,
                                modifier = Modifier.weight(1f).padding(horizontal = 4.dp)
                            )
                            if (isQuarterMode) {
                                Text("O'RTACHA", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = AmberBadge, modifier = Modifier.width(86.dp), textAlign = TextAlign.Center)
                                Text("BAHO", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted, modifier = Modifier.width(52.dp), textAlign = TextAlign.Center)
                                Text("DAV", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted, modifier = Modifier.width(48.dp), textAlign = TextAlign.Center)
                            } else {
                                Text("DAV", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted, modifier = Modifier.width(48.dp), textAlign = TextAlign.Center)
                                Text("XULQ", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted, modifier = Modifier.width(44.dp), textAlign = TextAlign.Center)
                                Text("BAHO", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted, modifier = Modifier.width(48.dp), textAlign = TextAlign.Center)
                                Text("IZOH", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted, modifier = Modifier.width(34.dp), textAlign = TextAlign.Center)
                            }
                        }
                    }

                    if (students.isEmpty()) {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text("Ushbu sinfda faol o'quvchilar topilmadi", fontSize = 13.sp, color = TextMuted)
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth().background(CardBackground),
                            contentPadding = PaddingValues(bottom = 12.dp)
                        ) {
                            itemsIndexed(students, key = { _, s -> s.id }) { idx, student ->
                                val allStGrades = remember(gradesByStudent, student.id) { gradesByStudent[student.id] ?: emptyList() }
                                val stGrades = remember(allStGrades, selectedGradeCategory) {
                                    allStGrades.filter {
                                        if (it.gradeType == "MASTERY" || it.gradeType == "DAILY") matchesActiveCategory(it)
                                        else true
                                    }
                                }
                                val daily = stGrades.find { it.gradeType == "MASTERY" || it.gradeType == "DAILY" }
                                val isSel = daily != null && daily.localId in selectedGradeIds
                                val stQuarterStats = quarterStats[student.id]
                                val stGateItem = if (!isQuarterMode && gateAttendance?.enabled == true) {
                                    gateItems[student.id.toString()] ?: GateAttendanceItemDto(mapped = false)
                                } else null

                                CompactStudentGradeRow(
                                    index = idx + 1,
                                    student = student,
                                    grades = stGrades,
                                    daysSinceLastGrade = lastGradeDaysAgoMap[student.id],
                                    gradingSystem = selectedGradingSystem,
                                    isQuarterMode = isQuarterMode,
                                    quarterStats = stQuarterStats,
                                    gateItem = stGateItem,
                                    selectionMode = selectionMode,
                                    isSelectedForApproval = isSel,
                                    onStudentTap = {
                                        activeStudentIndex = idx
                                        viewModel.loadStudentHistory(student.id)
                                    },
                                    onApplyQuarterAverage = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.applyQuarterAverageForStudent(student.id)
                                    },
                                    onOpenNumericInput = { curVal ->
                                        numericInputTarget = student to curVal
                                    },
                                    onCellChange = { gradeType, value ->
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.onCellChanged(student.id, gradeType, value)
                                    },
                                    onGradeLongPress = {
                                        if (daily != null && daily.value.isNotBlank() && daily.status != "approved") {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            selectionMode = true
                                            if (daily.localId in selectedGradeIds) selectedGradeIds.remove(daily.localId)
                                            else selectedGradeIds.add(daily.localId)
                                        }
                                    },
                                    onToggleSelect = {
                                        if (daily != null && daily.status != "approved") {
                                            if (daily.localId in selectedGradeIds) selectedGradeIds.remove(daily.localId)
                                            else selectedGradeIds.add(daily.localId)
                                        }
                                    },
                                    onCommentClick = { localGradeId ->
                                        onOpenComment(
                                            localGradeId,
                                            "${student.lastName} ${student.firstName}",
                                            curClassName ?: "Sinf",
                                            curSubjectName ?: "Fan",
                                            selectedDate
                                        )
                                    }
                                )
                                HorizontalDivider(color = BorderSubtle)
                            }
                        }
                    }

                    // ── BOTTOM ACTION BAR (04-2 / 04-5 / 04-6 / 04-7) ──
                    Surface(
                        color = CardBackground,
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "O'quvchilar: ${students.size} ta · Kiritildi: $enteredCount",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Text(
                                    text = when {
                                        selectionMode -> "Tanlangan: ${selectedGradeIds.size} ta"
                                        isQuarterMode -> "Choraklik baho: grade_category = QUARTERLY_EXAM"
                                        gateAttendance?.enabled == true -> "Turniket faqat davomatni to'ldiradi, baho qo'ymaydi"
                                        else -> "Saqlash tasdiqlanmagan baholarni yuboradi"
                                    },
                                    fontSize = 11.sp,
                                    color = TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (selectionMode) {
                                EditorialButton(
                                    text = "Tasdiqlash (${selectedGradeIds.size})",
                                    style = EditorialButtonStyle.CRIMSON,
                                    compact = true,
                                    isLoading = isSaving,
                                    enabled = selectedGradeIds.isNotEmpty(),
                                    onClick = {
                                        viewModel.approveSelectedGrades(selectedGradeIds.toList()) {
                                            selectionMode = false
                                            selectedGradeIds.clear()
                                        }
                                    }
                                )
                            } else {
                                EditorialButton(
                                    text = "Saqlash",
                                    style = EditorialButtonStyle.CRIMSON,
                                    compact = true,
                                    icon = Icons.Default.Check,
                                    isLoading = isSaving,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        viewModel.finalizeAndApprove()
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    SnackbarHost(
        hostState = snackbarHostState,
        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 72.dp, start = 12.dp, end = 12.dp)
    )
    }

    // ── SHEETS & DIALOGS ──
    if (showLessonPickerSheet) {
        LessonPickerSheet(
            classes = classes,
            subjects = subjects,
            selectedClassId = selectedClassId,
            lessonsToday = journalLessonsToday,
            selectedSubjectId = selectedSubjectId,
            selectedLessonNumber = selectedLessonNumber,
            selectedCategory = selectedGradeCategory,
            onSelectClass = { viewModel.selectClass(it) },
            onSelectLesson = { subjId, lessonNum, cat ->
                showLessonPickerSheet = false
                viewModel.selectSubject(subjId, lessonNum, cat)
            },
            onDismiss = { showLessonPickerSheet = false }
        )
    }

    if (showDatePickerSheet) {
        EditorialDatePickerSheet(
            initialDate = selectedDate,
            onDismiss = { showDatePickerSheet = false },
            onSelectDate = { d ->
                showDatePickerSheet = false
                viewModel.selectDate(d)
            }
        )
    }

    if (showTopicSheet && selectedClassId != null && selectedSubjectId != null) {
        TopicAndHomeworkSheet(
            className = curClassName ?: "",
            subjectName = curSubjectName ?: "",
            lessonNumber = selectedLessonNumber,
            initialTopic = currentTopic ?: "",
            initialHomework = currentHomework ?: "",
            isSaving = isSavingTopic,
            onDismiss = { showTopicSheet = false },
            onOpenLessonPlans = {
                showTopicSheet = false
                onOpenLessonPlans()
            },
            onSave = { t, h ->
                viewModel.saveTopicAndHomework(t, h)
                showTopicSheet = false
            }
        )
    }

    val curStudentIdx = activeStudentIndex
    if (curStudentIdx != null && curStudentIdx in students.indices && selectedSubjectId != null) {
        val st = students[curStudentIdx]
        val stGrades = grades.filter { it.studentId == st.id }
        StudentGradingSheet(
            student = st,
            className = curClassName ?: "",
            subjectName = curSubjectName ?: "",
            dateLabel = "${formatShortUzbekDate(selectedDate)}, ${selectedLessonNumber}-soat",
            grades = stGrades,
            recentGrades = studentRecentGrades,
            gradingSystem = selectedGradingSystem,
            hasPrev = curStudentIdx > 0,
            hasNext = curStudentIdx < students.lastIndex,
            onDismiss = { activeStudentIndex = null },
            onCellChange = { gt, v -> viewModel.onCellChanged(st.id, gt, v) },
            onSendComment = { text, cb -> viewModel.addQuickStudentComment(st.id, text, cb) },
            onPrevStudent = {
                val nextIdx = (curStudentIdx - 1).coerceAtLeast(0)
                activeStudentIndex = nextIdx
                viewModel.loadStudentHistory(students[nextIdx].id)
            },
            onNextStudent = {
                val nextIdx = (curStudentIdx + 1).coerceAtMost(students.lastIndex)
                activeStudentIndex = nextIdx
                viewModel.loadStudentHistory(students[nextIdx].id)
            }
        )
    }

    if (showGradingSystemSheet) {
        GradingSystemPickerSheet(
            systems = gradingSystems,
            selectedSystem = selectedGradingSystem,
            onSelect = { gs ->
                showGradingSystemSheet = false
                viewModel.selectGradingSystem(gs)
            },
            onDismiss = { showGradingSystemSheet = false }
        )
    }

    val numericTarget = numericInputTarget
    if (numericTarget != null) {
        NumericGradeInputDialog(
            student = numericTarget.first,
            initialValue = numericTarget.second,
            gradingSystem = selectedGradingSystem ?: DEFAULT_FIVE_POINT_SYSTEM,
            onConfirm = { newVal ->
                numericInputTarget = null
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                viewModel.onCellChanged(numericTarget.first.id, "MASTERY", newVal)
            },
            onDismiss = { numericInputTarget = null }
        )
    }

    val activeConflict = conflicts.firstOrNull()
    if (activeConflict != null) {
        GradeConflictDialog(
            conflict = activeConflict,
            isResolving = isResolvingConflict,
            onKeepLocal = { viewModel.resolveConflictKeepLocal(activeConflict) },
            onAcceptRemote = { viewModel.resolveConflictAcceptRemote(activeConflict) }
        )
    }
}

private fun selectedGradeCategoryLabel(cat: String): String = when (cat) {
    "QUARTERLY_EXAM" -> "Choraklik"
    "SEMESTER_EXAM" -> "Imtihon"
    else -> "Kundalik"
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CompactStudentGradeRow(
    index: Int,
    student: StudentEntity,
    grades: List<GradeEntity>,
    daysSinceLastGrade: Int?,
    gradingSystem: GradingSystemItem? = null,
    isQuarterMode: Boolean = false,
    quarterStats: StudentQuarterStats? = null,
    gateItem: GateAttendanceItemDto? = null,
    selectionMode: Boolean,
    isSelectedForApproval: Boolean,
    onStudentTap: () -> Unit,
    onApplyQuarterAverage: () -> Unit = {},
    onOpenNumericInput: (currentValue: String) -> Unit = {},
    onCellChange: (gradeType: String, value: String) -> Unit,
    onGradeLongPress: () -> Unit,
    onToggleSelect: () -> Unit,
    onCommentClick: (localGradeId: String) -> Unit
) {
    val attendanceGrade = grades.find { it.gradeType == "ATTENDANCE" }
    val dailyGrade = grades.find { it.gradeType == "MASTERY" || it.gradeType == "DAILY" }
    val behaviorGrade = grades.find { it.gradeType == "BEHAVIOR" }

    val isLocked = dailyGrade?.status == "approved"
    val isParentApproved = dailyGrade?.approvedByParent == true

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isSelectedForApproval) HarvardCrimsonLight else CardBackground)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "$index",
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = TextMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(26.dp)
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .clickable { onStudentTap() }
                .padding(horizontal = 4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "${student.lastName} ${student.firstName}",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (isQuarterMode) {
                val sub = if (quarterStats?.hasGrades == true) {
                    "${quarterStats.count} ta baho · ${quarterStats.average5}"
                } else {
                    "Chorakda baho yo'q"
                }
                Text(text = sub, fontSize = 10.sp, color = TextMuted)
            } else if (gateItem != null) {
                val (gBg, gFg, gBd, gLabel) = when {
                    !gateItem.mapped -> listOf(AppBackground, TextMuted, BorderLight, "Turniketga ulanmagan")
                    !gateItem.incomingTime.isNullOrBlank() && gateItem.lateMinutes > 0 ->
                        listOf(AmberBadgeBg, AmberBadge, AmberBadgeBorder, "● ${gateItem.incomingTime} · +${gateItem.lateMinutes} daq")
                    !gateItem.incomingTime.isNullOrBlank() ->
                        listOf(EmeraldBadgeBg, EmeraldBadge, EmeraldBadgeBorder, "● ${gateItem.incomingTime}")
                    else -> listOf(RoseBadgeBg, RoseBadge, RoseBadgeBorder, "● Yo'q")
                }
                Surface(
                    color = gBg as Color,
                    border = BorderStroke(1.dp, gBd as Color),
                    shape = ShapePill
                ) {
                    Text(
                        text = gLabel as String,
                        fontFamily = if (gateItem.mapped) FontFamily.Monospace else FontFamily.SansSerif,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = gFg as Color,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
            } else {
                Text(
                    text = if (daysSinceLastGrade != null) "$daysSinceLastGrade kun oldin" else "baho yo'q",
                    fontSize = 10.sp,
                    color = TextMuted
                )
            }
        }

        val inputKind = classifyGradingSystem(gradingSystem)
        val discreteOpts = remember(gradingSystem) { discreteValuesFor(gradingSystem) }

        if (isQuarterMode) {
            val is100Scale = (gradingSystem?.maxValue ?: 5.0) > 5.0 && gradingSystem?.type != "LETTER"
            val qTargetStr = quarterStats?.takeIf { it.hasGrades }?.let { stats ->
                if (is100Scale) kotlin.math.round(stats.average100).toInt().coerceIn(0, (gradingSystem?.maxValue ?: 100.0).toInt()).toString()
                else stats.rounded5.toString()
            } ?: ""

            // Tappable Quarter Average Pill (04-6)
            Box(
                modifier = Modifier
                    .width(86.dp)
                    .background(Color(0xFFFFFBEB))
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                if (quarterStats != null && quarterStats.hasGrades) {
                    val isMatched = dailyGrade?.value == qTargetStr
                    Surface(
                        color = if (isMatched) EmeraldBadgeBg else CardBackground,
                        border = BorderStroke(1.dp, if (isMatched) Color(0xFF6EE7B7) else Color(0xFFFCD34D)),
                        shape = ShapeSm,
                        modifier = Modifier
                            .height(34.dp)
                            .fillMaxWidth()
                            .clip(ShapeSm)
                            .clickable(enabled = !isLocked) { onApplyQuarterAverage() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = if (isMatched) "$qTargetStr (${quarterStats.count}) ✓" else "$qTargetStr (${quarterStats.count}) ➔",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isMatched) EmeraldBadge else Color(0xFF78350F)
                            )
                        }
                    }
                } else {
                    Text(
                        text = "baho yo'q",
                        fontSize = 10.sp,
                        fontStyle = FontStyle.Italic,
                        color = TextMuted
                    )
                }
            }

            // Quarter Grade Badge
            Box(modifier = Modifier.width(52.dp), contentAlignment = Alignment.Center) {
                var showGradeMenu by remember { mutableStateOf(false) }
                val gradeVal = dailyGrade?.value ?: ""
                val displayVal = gradeVal.ifBlank { qTargetStr }
                val isGhost = gradeVal.isBlank() && displayVal.isNotBlank()

                Box(
                    modifier = Modifier.combinedClickable(
                        enabled = !isLocked,
                        onClick = {
                            if (selectionMode) onToggleSelect()
                            else if (inputKind == GradingInputKind.LARGE_NUMERIC) onOpenNumericInput(gradeVal)
                            else showGradeMenu = true
                        },
                        onLongClick = onGradeLongPress
                    )
                ) {
                    if (isGhost) {
                        Surface(
                            color = CardBackground,
                            border = BorderStroke(1.dp, BorderMedium),
                            shape = CircleShape,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(displayVal, fontSize = if (displayVal.length >= 3) 11.sp else 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFFCBD5E1))
                            }
                        }
                    } else {
                        GradeCircleBadge(
                            value = gradeVal,
                            size = 36.dp,
                            isLocked = isLocked,
                            isParentSeen = isParentApproved,
                            isSelected = isSelectedForApproval,
                            gradingSystem = gradingSystem
                        )
                    }
                }
                DropdownMenu(expanded = showGradeMenu, onDismissRequest = { showGradeMenu = false }) {
                    discreteOpts.forEach { optVal ->
                        val optColor = when (resolveGradeColorBucket(optVal, gradingSystem)) {
                            GradeColorBucket.EMERALD -> EmeraldBadge
                            GradeColorBucket.BLUE -> BlueBadge
                            GradeColorBucket.AMBER -> AmberBadge
                            GradeColorBucket.ROSE -> RoseBadge
                            GradeColorBucket.EMPTY -> TextPrimary
                        }
                        DropdownMenuItem(
                            text = { Text(gradeOptionLabel(optVal, inputKind), color = optColor, fontWeight = FontWeight.Bold) },
                            onClick = { onCellChange("MASTERY", optVal); showGradeMenu = false }
                        )
                    }
                    DropdownMenuItem(text = { Text("O'chirish (—)", color = TextMuted) }, onClick = { onCellChange("MASTERY", ""); showGradeMenu = false })
                }
            }

            // Attendance in Quarter mode
            Box(modifier = Modifier.width(48.dp), contentAlignment = Alignment.Center) {
                val attVal = attendanceGrade?.value ?: "+"
                var showAtt by remember { mutableStateOf(false) }
                val (bg, fg, bd) = when (attVal) {
                    "+" -> Triple(EmeraldBadgeBg, EmeraldBadge, EmeraldBadgeBorder)
                    "-" -> Triple(RoseBadgeBg, RoseBadge, RoseBadgeBorder)
                    else -> Triple(AmberBadgeBg, AmberBadge, AmberBadgeBorder)
                }
                Surface(
                    color = bg,
                    border = BorderStroke(1.dp, bd),
                    shape = ShapeSm,
                    modifier = Modifier
                        .size(width = 40.dp, height = 32.dp)
                        .clip(ShapeSm)
                        .clickable(enabled = !isLocked) { showAtt = true }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(attVal, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = fg)
                    }
                }
                DropdownMenu(expanded = showAtt, onDismissRequest = { showAtt = false }) {
                    DropdownMenuItem(text = { Text("+ · Keldi", color = EmeraldBadge, fontWeight = FontWeight.Bold) }, onClick = { onCellChange("ATTENDANCE", "+"); showAtt = false })
                    DropdownMenuItem(text = { Text("− · Yo'q", color = RoseBadge, fontWeight = FontWeight.Bold) }, onClick = { onCellChange("ATTENDANCE", "-"); showAtt = false })
                    DropdownMenuItem(text = { Text("k · Sababli / Kech", color = AmberBadge, fontWeight = FontWeight.Bold) }, onClick = { onCellChange("ATTENDANCE", "k"); showAtt = false })
                }
            }
            return
        }

        // Attendance (+ / - / k — exact backend accepted values)
        Box(modifier = Modifier.width(48.dp), contentAlignment = Alignment.Center) {
            val attVal = attendanceGrade?.value ?: "+"
            var showAtt by remember { mutableStateOf(false) }
            val (bg, fg, bd) = when (attVal) {
                "+" -> Triple(EmeraldBadgeBg, EmeraldBadge, EmeraldBadgeBorder)
                "-" -> Triple(RoseBadgeBg, RoseBadge, RoseBadgeBorder)
                else -> Triple(AmberBadgeBg, AmberBadge, AmberBadgeBorder)
            }
            Surface(
                color = bg,
                border = BorderStroke(1.dp, bd),
                shape = ShapeSm,
                modifier = Modifier
                    .size(width = 40.dp, height = 32.dp)
                    .clip(ShapeSm)
                    .clickable(enabled = !isLocked) { showAtt = true }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(attVal, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = fg)
                }
            }
            DropdownMenu(expanded = showAtt, onDismissRequest = { showAtt = false }) {
                DropdownMenuItem(text = { Text("+ · Keldi", color = EmeraldBadge, fontWeight = FontWeight.Bold) }, onClick = { onCellChange("ATTENDANCE", "+"); showAtt = false })
                DropdownMenuItem(text = { Text("− · Yo'q", color = RoseBadge, fontWeight = FontWeight.Bold) }, onClick = { onCellChange("ATTENDANCE", "-"); showAtt = false })
                DropdownMenuItem(text = { Text("k · Sababli / Kech", color = AmberBadge, fontWeight = FontWeight.Bold) }, onClick = { onCellChange("ATTENDANCE", "k"); showAtt = false })
            }
        }

        // Behavior (0/1/2)
        Box(modifier = Modifier.width(44.dp), contentAlignment = Alignment.Center) {
            val behVal = behaviorGrade?.value ?: ""
            var showBeh by remember { mutableStateOf(false) }
            Surface(
                color = CardBackground,
                border = BorderStroke(1.dp, BorderLight),
                shape = ShapeSm,
                modifier = Modifier
                    .size(width = 36.dp, height = 32.dp)
                    .clip(ShapeSm)
                    .clickable(enabled = !isLocked) { showBeh = true }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = behVal.ifBlank { "—" },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (behVal.isBlank()) TextMuted else TextPrimary
                    )
                }
            }
            DropdownMenu(expanded = showBeh, onDismissRequest = { showBeh = false }) {
                DropdownMenuItem(text = { Text("2 · Yaxshi", fontWeight = FontWeight.Bold, color = EmeraldBadge) }, onClick = { onCellChange("BEHAVIOR", "2"); showBeh = false })
                DropdownMenuItem(text = { Text("1 · Qoniqarli", fontWeight = FontWeight.Bold, color = AmberBadge) }, onClick = { onCellChange("BEHAVIOR", "1"); showBeh = false })
                DropdownMenuItem(text = { Text("0 · Yomon", fontWeight = FontWeight.Bold, color = RoseBadge) }, onClick = { onCellChange("BEHAVIOR", "0"); showBeh = false })
                DropdownMenuItem(text = { Text("Tozalash (—)", color = TextMuted) }, onClick = { onCellChange("BEHAVIOR", ""); showBeh = false })
            }
        }

        // Circular Grade Badge (00.1 / 04-2 / Adaptive Grading System)
        Box(modifier = Modifier.width(48.dp), contentAlignment = Alignment.Center) {
            var showGradeMenu by remember { mutableStateOf(false) }
            val gradeVal = dailyGrade?.value ?: ""

            Box(
                modifier = Modifier.combinedClickable(
                    enabled = !isLocked,
                    onClick = {
                        if (selectionMode) onToggleSelect()
                        else if (inputKind == GradingInputKind.LARGE_NUMERIC) onOpenNumericInput(gradeVal)
                        else showGradeMenu = true
                    },
                    onLongClick = onGradeLongPress
                )
            ) {
                GradeCircleBadge(
                    value = gradeVal,
                    size = 36.dp,
                    isLocked = isLocked,
                    isParentSeen = isParentApproved,
                    isSelected = isSelectedForApproval,
                    gradingSystem = gradingSystem
                )
            }

            DropdownMenu(expanded = showGradeMenu, onDismissRequest = { showGradeMenu = false }) {
                discreteOpts.forEach { optVal ->
                    val optColor = when (resolveGradeColorBucket(optVal, gradingSystem)) {
                        GradeColorBucket.EMERALD -> EmeraldBadge
                        GradeColorBucket.BLUE -> BlueBadge
                        GradeColorBucket.AMBER -> AmberBadge
                        GradeColorBucket.ROSE -> RoseBadge
                        GradeColorBucket.EMPTY -> TextPrimary
                    }
                    DropdownMenuItem(
                        text = { Text(gradeOptionLabel(optVal, inputKind), color = optColor, fontWeight = FontWeight.Bold) },
                        onClick = { onCellChange("MASTERY", optVal); showGradeMenu = false }
                    )
                }
                DropdownMenuItem(text = { Text("O'chirish (—)", color = TextMuted) }, onClick = { onCellChange("MASTERY", ""); showGradeMenu = false })
            }
        }

        // Comment icon
        val targetGrade = dailyGrade ?: attendanceGrade
        val hasGrade = targetGrade != null && targetGrade.value.isNotBlank()
        Box(modifier = Modifier.width(34.dp), contentAlignment = Alignment.Center) {
            IconButton(
                onClick = { targetGrade?.let { onCommentClick(it.localId) } },
                enabled = hasGrade,
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ChatBubbleOutline,
                    contentDescription = "Izoh",
                    tint = if (hasGrade) OxfordSlate else BorderMedium,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LessonPickerSheet(
    classes: List<ClassEntity>,
    subjects: List<SubjectEntity>,
    selectedClassId: Int?,
    lessonsToday: List<JournalLessonItem>,
    selectedSubjectId: Int?,
    selectedLessonNumber: Int,
    selectedCategory: String,
    onSelectClass: (Int) -> Unit,
    onSelectLesson: (subjectId: Int, lessonNumber: Int, category: String) -> Unit,
    onDismiss: () -> Unit
) {
    var tempSubjectId by remember(selectedSubjectId) { mutableStateOf(selectedSubjectId ?: lessonsToday.firstOrNull()?.subjectId) }
    var tempLessonNum by remember(selectedLessonNumber) { mutableIntStateOf(selectedLessonNumber) }
    var catIndex by remember(selectedCategory) {
        mutableIntStateOf(
            when (selectedCategory) {
                "QUARTERLY_EXAM" -> 1
                "SEMESTER_EXAM" -> 2
                else -> 0
            }
        )
    }
    var showExtraSubjects by remember { mutableStateOf(false) }

    LaunchedEffect(lessonsToday) {
        if (tempSubjectId == null && lessonsToday.isNotEmpty()) {
            tempSubjectId = lessonsToday.first().subjectId
            tempLessonNum = lessonsToday.first().lessonNumber
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(0.dp),
        containerColor = CardBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Sinf va darsni tanlang", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 18.sp)

            Text("1 · SINF (${classes.size} TA)", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(classes) { cls ->
                    val on = cls.id == selectedClassId
                    Surface(
                        color = if (on) OxfordSlate else CardBackground,
                        border = BorderStroke(1.dp, if (on) OxfordSlate else BorderLight),
                        modifier = Modifier.height(36.dp).clickable {
                            tempSubjectId = null
                            onSelectClass(cls.id)
                        }
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                            Text(cls.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = if (on) Color.White else TextPrimary)
                        }
                    }
                }
            }

            Text("2 · DARS", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted)
            LazyColumn(
                modifier = Modifier.heightIn(max = 200.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(lessonsToday) { l ->
                    val on = tempSubjectId == l.subjectId && tempLessonNum == l.lessonNumber
                    Surface(
                        color = if (on) HarvardCrimsonLight else CardBackground,
                        border = BorderStroke(1.dp, if (on) HarvardCrimson else BorderLight),
                        modifier = Modifier.fillMaxWidth().clickable {
                            tempSubjectId = l.subjectId
                            tempLessonNum = l.lessonNumber
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("${l.lessonNumber}-SOAT", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                            Text(l.subjectName, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = if (on) HarvardCrimson else TextPrimary, modifier = Modifier.weight(1f))
                            if (on) Icon(Icons.Default.Check, contentDescription = null, tint = HarvardCrimson, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                item {
                    Surface(
                        color = AppBackground,
                        border = BorderStroke(1.dp, BorderMedium),
                        modifier = Modifier.fillMaxWidth().clickable { showExtraSubjects = !showExtraSubjects }
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Jadvaldan tashqari fan (qo'shimcha / almashtirish)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = OxfordSlate)
                            Icon(if (showExtraSubjects) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null, tint = TextMuted)
                        }
                    }
                }

                if (showExtraSubjects) {
                    items(subjects) { subj ->
                        val on = tempSubjectId == subj.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (on) OxfordSlateLight else CardBackground)
                                .clickable {
                                    tempSubjectId = subj.id
                                    tempLessonNum = 1
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(subj.name, fontSize = 13.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal)
                            if (on) Icon(Icons.Default.Check, contentDescription = null, tint = HarvardCrimson, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            Text("3 · BAHO TURI", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted)
            EditorialSegmentedControl(
                options = listOf("Kundalik", "Choraklik", "Imtihon"),
                selectedIndex = catIndex,
                onSelect = { catIndex = it }
            )

            val catValue = when (catIndex) {
                1 -> "QUARTERLY_EXAM"
                2 -> "SEMESTER_EXAM"
                else -> "DAILY"
            }
            EditorialButton(
                text = "Jurnalni ochish",
                style = EditorialButtonStyle.CRIMSON,
                enabled = tempSubjectId != null,
                onClick = { tempSubjectId?.let { onSelectLesson(it, tempLessonNum, catValue) } },
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StudentGradingSheet(
    student: StudentEntity,
    className: String,
    subjectName: String,
    dateLabel: String,
    grades: List<GradeEntity>,
    recentGrades: List<GradeEntity>,
    gradingSystem: GradingSystemItem? = null,
    hasPrev: Boolean,
    hasNext: Boolean,
    onDismiss: () -> Unit,
    onCellChange: (gradeType: String, value: String) -> Unit,
    onSendComment: (String, (Boolean) -> Unit) -> Unit,
    onPrevStudent: () -> Unit,
    onNextStudent: () -> Unit
) {
    val attVal = grades.find { it.gradeType == "ATTENDANCE" }?.value ?: "+"
    val dailyGrade = grades.find { it.gradeType == "MASTERY" || it.gradeType == "DAILY" }
    val behVal = grades.find { it.gradeType == "BEHAVIOR" }?.value ?: ""
    val isLocked = dailyGrade?.status == "approved"
    val resolvedGs = gradingSystem ?: DEFAULT_FIVE_POINT_SYSTEM
    val inputKind = classifyGradingSystem(resolvedGs)
    val discreteOpts = remember(resolvedGs) { discreteValuesFor(resolvedGs) }

    var numericText by remember(student.id, dailyGrade?.value) { mutableStateOf(dailyGrade?.value ?: "") }
    var commentText by remember(student.id) { mutableStateOf("") }
    var sendingComment by remember { mutableStateOf(false) }

    val initials = "${student.lastName.firstOrNull() ?: ""}${student.firstName.firstOrNull() ?: ""}".uppercase()
    val numericAvg = recentGrades.mapNotNull { it.value.toDoubleOrNull() }.takeIf { it.isNotEmpty() }?.average()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = ShapeSheet,
        containerColor = CardBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(modifier = Modifier.size(44.dp).background(OxfordSlate), contentAlignment = Alignment.Center) {
                    Text(initials, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("${student.lastName} ${student.firstName}", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Text("$className · $subjectName · $dateLabel", fontSize = 12.sp, color = TextMuted)
                }
                if (isLocked) EditorialTag("Tasdiqlangan", OxfordSlate, OxfordSlateLight, BorderLight)
            }

            // Attendance
            Text("DAVOMAT", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("+" to "+ Keldi", "-" to "− Yo'q", "k" to "k Sababli").forEach { (code, lbl) ->
                    val sel = attVal == code
                    Surface(
                        color = if (sel) OxfordSlate else CardBackground,
                        border = BorderStroke(1.dp, if (sel) OxfordSlate else BorderLight),
                        modifier = Modifier.weight(1f).height(38.dp).clickable(enabled = !isLocked) { onCellChange("ATTENDANCE", code) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(lbl, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (sel) Color.White else TextPrimary)
                        }
                    }
                }
            }

            // Grade (Adaptive to active grading system)
            Text(
                text = "O'ZLASHTIRISH · ${resolvedGs.name.uppercase()}",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = TextMuted
            )
            if (inputKind == GradingInputKind.LARGE_NUMERIC) {
                val rangeErr = validateGradeValue(resolvedGs, numericText)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = numericText,
                        onValueChange = { if (it.length <= 6) numericText = it },
                        placeholder = { Text(formatGradingSystemRange(resolvedGs), fontSize = 13.sp) },
                        singleLine = true,
                        enabled = !isLocked,
                        isError = numericText.isNotBlank() && rangeErr != null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = ShapeMd,
                        modifier = Modifier.weight(1f)
                    )
                    EditorialButton(
                        text = "Qo'yish",
                        style = EditorialButtonStyle.CRIMSON,
                        compact = true,
                        enabled = !isLocked && (numericText.isBlank() || rangeErr == null),
                        onClick = { onCellChange("MASTERY", numericText.trim()) }
                    )
                }
                if (numericText.isNotBlank() && rangeErr != null) {
                    Text(rangeErr, fontSize = 11.sp, color = RoseBadge)
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    discreteOpts.forEach { presetVal ->
                        val sel = dailyGrade?.value == presetVal
                        Surface(
                            shape = ShapePill,
                            color = if (sel) OxfordSlate else AppBackground,
                            border = BorderStroke(1.dp, if (sel) OxfordSlate else BorderLight),
                            modifier = Modifier.clickable(enabled = !isLocked) {
                                val next = if (sel) "" else presetVal
                                numericText = next
                                onCellChange("MASTERY", next)
                            }
                        ) {
                            Text(
                                text = presetVal,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = if (sel) Color.White else OxfordSlate,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    discreteOpts.forEach { v ->
                        val sel = dailyGrade?.value == v
                        Box(modifier = Modifier.clickable(enabled = !isLocked) {
                            onCellChange("MASTERY", if (sel) "" else v)
                        }) {
                            GradeCircleBadge(
                                value = v,
                                size = 44.dp,
                                isSelected = sel,
                                gradingSystem = resolvedGs
                            )
                        }
                    }
                }
            }

            // Behavior
            Text("XULQ", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("0" to "0 · Yomon", "1" to "1 · Qoniqarli", "2" to "2 · Yaxshi").forEach { (code, lbl) ->
                    val sel = behVal == code
                    Surface(
                        color = if (sel) OxfordSlate else CardBackground,
                        border = BorderStroke(1.dp, if (sel) OxfordSlate else BorderLight),
                        modifier = Modifier.weight(1f).height(36.dp).clickable(enabled = !isLocked) {
                            onCellChange("BEHAVIOR", if (sel) "" else code)
                        }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(lbl, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (sel) Color.White else TextPrimary)
                        }
                    }
                }
            }

            // Quick Parent Comment
            Text("OTA-ONAGA IZOH", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = commentText,
                    onValueChange = { if (it.length <= 300) commentText = it },
                    placeholder = { Text("Izoh yozing...", fontSize = 13.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(0.dp),
                    modifier = Modifier.weight(1f)
                )
                EditorialButton(
                    text = "Yuborish",
                    style = EditorialButtonStyle.OXFORD,
                    compact = true,
                    isLoading = sendingComment,
                    enabled = commentText.isNotBlank(),
                    onClick = {
                        sendingComment = true
                        onSendComment(commentText) { ok ->
                            sendingComment = false
                            if (ok) commentText = ""
                        }
                    }
                )
            }

            // Recent grades & average
            if (recentGrades.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        recentGrades.take(5).forEach { g ->
                            GradeCircleBadge(value = g.value, size = 28.dp, gradingSystem = resolvedGs)
                        }
                    }
                    numericAvg?.let {
                        Text(
                            text = "O'rtacha: ${String.format(Locale.US, "%.2f", it)}",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = OxfordSlate
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                EditorialButton(
                    text = "← Oldingi",
                    style = EditorialButtonStyle.OUTLINE,
                    compact = true,
                    enabled = hasPrev,
                    onClick = onPrevStudent,
                    modifier = Modifier.weight(1f)
                )
                EditorialButton(
                    text = "Keyingi o'quvchi →",
                    style = EditorialButtonStyle.CRIMSON,
                    compact = true,
                    enabled = hasNext,
                    onClick = onNextStudent,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TopicAndHomeworkSheet(
    className: String,
    subjectName: String,
    lessonNumber: Int,
    initialTopic: String,
    initialHomework: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onOpenLessonPlans: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var topic by remember(initialTopic) { mutableStateOf(initialTopic) }
    var homework by remember(initialHomework) { mutableStateOf(initialHomework) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(0.dp),
        containerColor = CardBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("$className · $subjectName · $lessonNumber-soat", fontSize = 12.sp, color = TextMuted)
                    Text("Mavzu va uyga vazifa", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
                TextButton(onClick = onOpenLessonPlans) {
                    Text("ISH REJA →", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = HarvardCrimson)
                }
            }

            Text("DARS MAVZUSI", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted)
            OutlinedTextField(
                value = topic,
                onValueChange = { topic = it },
                placeholder = { Text("Dars mavzusini kiriting...") },
                minLines = 2,
                maxLines = 3,
                shape = RoundedCornerShape(0.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Text("UYGA VAZIFA", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted)
            OutlinedTextField(
                value = homework,
                onValueChange = { homework = it },
                placeholder = { Text("Masalan: 12-mashq, 45-bet") },
                minLines = 2,
                maxLines = 3,
                shape = RoundedCornerShape(0.dp),
                modifier = Modifier.fillMaxWidth()
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(listOf("+ Mashq №" to "mashq", "+ Bet" to "-bet", "Takrorlash" to "Mavzuni takrorlash", "Vazifa yo'q" to "Vazifa berilmadi")) { (chip, insert) ->
                    Surface(
                        color = AppBackground,
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier.clickable {
                            homework = if (chip == "Vazifa yo'q") insert else if (homework.isBlank()) insert else "$homework $insert"
                        }
                    ) {
                        Text(chip, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = OxfordSlate, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                EditorialButton(text = "Bekor qilish", style = EditorialButtonStyle.OUTLINE, onClick = onDismiss, modifier = Modifier.weight(1f))
                EditorialButton(text = "Saqlash", style = EditorialButtonStyle.CRIMSON, isLoading = isSaving, onClick = { onSave(topic, homework) }, modifier = Modifier.weight(1f))
            }
        }
    }
}

private fun gradeOptionLabel(value: String, kind: GradingInputKind): String =
    if (kind == GradingInputKind.FIVE_POINT) {
        when (value) {
            "5" -> "5 — A'lo"
            "4" -> "4 — Yaxshi"
            "3" -> "3 — Qoniqarli"
            "2" -> "2 — Yomon"
            else -> value
        }
    } else value

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GradingSystemPickerSheet(
    systems: List<GradingSystemItem>,
    selectedSystem: GradingSystemItem?,
    onSelect: (GradingSystemItem) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = ShapeSheet,
        containerColor = CardBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "BAHOLASH TIZIMINI TANLANG",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = TextMuted
            )
            Text(
                text = "Ushbu sinf va fan uchun qaysi baho shkalasidan foydalaniladi?",
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = TextPrimary
            )

            systems.forEach { gs ->
                val isSelected = selectedSystem?.id == gs.id
                Surface(
                    shape = ShapeLg,
                    color = if (isSelected) OxfordSlateLight else CardBackground,
                    border = BorderStroke(1.dp, if (isSelected) HarvardCrimson else BorderLight),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(ShapeLg)
                        .clickable { onSelect(gs) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (isSelected) HarvardCrimson else TextMuted,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = gs.name,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = TextPrimary
                                )
                                if (gs.isActive) {
                                    EditorialTag("Maktab asosiy", EmeraldBadge, EmeraldBadgeBg, EmeraldBadgeBorder)
                                }
                            }
                            Text(
                                text = "Shkala: ${formatGradingSystemRange(gs)}",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = TextMuted
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun NumericGradeInputDialog(
    student: StudentEntity,
    initialValue: String,
    gradingSystem: GradingSystemItem,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var input by remember(student.id, initialValue) { mutableStateOf(initialValue) }
    val presets = remember(gradingSystem) { numericPresetsFor(gradingSystem) }
    val errorText = remember(input, gradingSystem) { validateGradeValue(gradingSystem, input) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = ShapeDialog,
        containerColor = CardBackground,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${student.lastName} ${student.firstName}",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = TextPrimary
                )
                Text(
                    text = "${gradingSystem.name} (${formatGradingSystemRange(gradingSystem)})",
                    fontSize = 12.sp,
                    color = TextMuted
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { if (it.length <= 6) input = it },
                    label = { Text("Baho kiriting (${formatGradingSystemRange(gradingSystem)})") },
                    singleLine = true,
                    isError = input.isNotBlank() && errorText != null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = ShapeMd,
                    modifier = Modifier.fillMaxWidth()
                )
                if (input.isNotBlank() && errorText != null) {
                    Text(errorText, fontSize = 12.sp, color = RoseBadge)
                }

                Text(
                    text = "TEZKOR QIYMATLAR",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextMuted
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.forEach { p ->
                        val sel = input == p
                        Surface(
                            shape = ShapePill,
                            color = if (sel) OxfordSlate else OxfordSlateLight,
                            border = BorderStroke(1.dp, if (sel) OxfordSlate else BorderLight),
                            modifier = Modifier
                                .clip(ShapePill)
                                .clickable { onConfirm(p) }
                        ) {
                            Text(
                                text = p,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = if (sel) Color.White else OxfordSlate,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            EditorialButton(
                text = "Qo'yish",
                style = EditorialButtonStyle.CRIMSON,
                compact = true,
                enabled = input.isBlank() || errorText == null,
                onClick = { onConfirm(input.trim()) }
            )
        },
        dismissButton = {
            EditorialButton(
                text = if (initialValue.isNotBlank()) "Tozalash" else "Bekor",
                style = EditorialButtonStyle.OUTLINE,
                compact = true,
                onClick = {
                    if (initialValue.isNotBlank()) onConfirm("") else onDismiss()
                }
            )
        }
    )
}
