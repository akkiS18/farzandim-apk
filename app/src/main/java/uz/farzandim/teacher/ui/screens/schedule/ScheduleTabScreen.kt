package uz.farzandim.teacher.ui.screens.schedule

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import uz.farzandim.teacher.data.model.BellTimeItemDto
import uz.farzandim.teacher.data.model.SaveScheduleLessonDto
import uz.farzandim.teacher.data.model.ScheduleConflictItemDto
import uz.farzandim.teacher.data.model.SchedulePeriodDto
import uz.farzandim.teacher.data.model.TenantUserDto
import uz.farzandim.teacher.ui.components.*
import uz.farzandim.teacher.ui.theme.*
import uz.farzandim.teacher.ui.viewmodel.ScheduleTabViewModel
import java.text.SimpleDateFormat
import java.util.*

private val DAY_LABELS = listOf(
    1 to "Du",
    2 to "Se",
    3 to "Ch",
    4 to "Pa",
    5 to "Ju",
    6 to "Sh"
)

private val FULL_DAY_NAMES = mapOf(
    1 to "Dushanba",
    2 to "Seshanba",
    3 to "Chorshanba",
    4 to "Payshanba",
    5 to "Juma",
    6 to "Shanba"
)

private fun dayAccentColor(dow: Int): Color = when (dow) {
    1 -> Color(0xFF2563EB)
    2 -> Color(0xFF059669)
    3 -> Color(0xFF9333EA)
    4 -> Color(0xFFD97706)
    5 -> Color(0xFF0D9488)
    6 -> Color(0xFFEA580C)
    else -> OxfordSlate
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleTabScreen(
    viewModel: ScheduleTabViewModel,
    onOpenLessonInJournal: (classId: Int, subjectId: Int, lessonNumber: Int, date: String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val classes by viewModel.classes.collectAsState()
    val subjects by viewModel.subjects.collectAsState()
    val userRole by viewModel.userRole.collectAsState()
    val selectedClassId by viewModel.selectedClassId.collectAsState()
    val viewModePersonal by viewModel.viewModePersonal.collectAsState()
    val selectedDow by viewModel.selectedDayOfWeek.collectAsState()
    val periods by viewModel.periods.collectAsState()
    val selectedPeriod by viewModel.selectedPeriod.collectAsState()
    val classScheduleItems by viewModel.classScheduleItems.collectAsState()
    val personalDayLessons by viewModel.personalDayLessons.collectAsState()
    val exceptions by viewModel.exceptions.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isSaving by viewModel.isSaving.collectAsState()
    val bellTimes by viewModel.bellTimes.collectAsState()
    val teachers by viewModel.teachers.collectAsState()
    val scheduleConflicts by viewModel.scheduleConflicts.collectAsState()

    val selectedClass = classes.find { it.id == selectedClassId }
    val canEditSelectedClass = !viewModePersonal && (userRole == "ADMIN" || selectedClass?.isMainTeacher == true)

    var showClassMenu by remember { mutableStateOf(false) }
    var showPeriodMenu by remember { mutableStateOf(false) }
    var showEditScheduleDialog by remember { mutableStateOf(false) }
    var showNewPeriodDialog by remember { mutableStateOf(false) }
    var showBellTimesSheet by remember { mutableStateOf(false) }
    var showExceptionSheet by remember { mutableStateOf(false) }
    var showExceptionsListSheet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.toast.collectLatest { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    val activeDayDate = remember(selectedDow) { viewModel.getDateForDayOfWeek(selectedDow) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
    ) {
        // 1. Controls bar (Class / Personal Mode / Period / Exceptions / Edit)
        Surface(
            color = CardBackground,
            border = BorderStroke(1.dp, BorderLight),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Personal schedule chip
                    Surface(
                        color = if (viewModePersonal) OxfordSlate else CardBackground,
                        border = BorderStroke(1.dp, if (viewModePersonal) OxfordSlate else BorderLight),
                        shape = ShapePill,
                        modifier = Modifier.height(36.dp).clip(ShapePill).clickable { viewModel.setPersonalMode(true) }
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = "Mening jadvalim",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (viewModePersonal) Color.White else TextSecondary
                            )
                        }
                    }

                    // Class schedule chip
                    Box {
                        Surface(
                            color = if (!viewModePersonal) OxfordSlate else CardBackground,
                            border = BorderStroke(1.dp, if (!viewModePersonal) OxfordSlate else BorderLight),
                            shape = ShapePill,
                            modifier = Modifier.height(36.dp).clip(ShapePill).clickable {
                                if (viewModePersonal) {
                                    viewModel.setPersonalMode(false)
                                } else {
                                    showClassMenu = true
                                }
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = selectedClass?.name ?: "Sinf",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (!viewModePersonal) Color.White else TextSecondary
                                )
                                Icon(
                                    Icons.Default.ArrowDropDown,
                                    contentDescription = null,
                                    tint = if (!viewModePersonal) Color.White else TextMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        DropdownMenu(expanded = showClassMenu, onDismissRequest = { showClassMenu = false }) {
                            classes.forEach { cls ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = if (cls.isMainTeacher) "${cls.name} ★" else cls.name,
                                            fontWeight = if (cls.id == selectedClassId) FontWeight.Bold else FontWeight.Normal,
                                            color = if (cls.id == selectedClassId) HarvardCrimson else TextPrimary
                                        )
                                    },
                                    onClick = {
                                        showClassMenu = false
                                        viewModel.selectClass(cls.id)
                                    }
                                )
                            }
                        }
                    }

                    if (!viewModePersonal && periods.isNotEmpty()) {
                        Box {
                            Surface(
                                color = CardBackground,
                                border = BorderStroke(1.dp, BorderLight),
                                shape = ShapePill,
                                modifier = Modifier.height(36.dp).clip(ShapePill).clickable { showPeriodMenu = true }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = selectedPeriod?.let { "${it.startDate.take(10)}..${it.endDate.take(10)}" } ?: "Davr",
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = TextSecondary
                                    )
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = TextMuted, modifier = Modifier.size(16.dp))
                                }
                            }
                            DropdownMenu(expanded = showPeriodMenu, onDismissRequest = { showPeriodMenu = false }) {
                                periods.forEach { p ->
                                    DropdownMenuItem(
                                        text = { Text("${p.startDate.take(10)} – ${p.endDate.take(10)}") },
                                        onClick = {
                                            showPeriodMenu = false
                                            viewModel.selectPeriod(p)
                                        }
                                    )
                                }
                            }
                        }
                    }

                    if (!viewModePersonal && exceptions.isNotEmpty()) {
                        Surface(
                            color = AmberBadgeBg,
                            border = BorderStroke(1.dp, AmberBadgeBorder),
                            shape = ShapePill,
                            modifier = Modifier.height(36.dp).clip(ShapePill).clickable { showExceptionsListSheet = true }
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = "O'zgarishlar (${exceptions.size})",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AmberBadge
                                )
                            }
                        }
                    }

                    if (canEditSelectedClass) {
                        Surface(
                            color = HarvardCrimsonLight,
                            border = BorderStroke(1.dp, CrimsonBorder),
                            shape = ShapePill,
                            modifier = Modifier.height(36.dp).clip(ShapePill).clickable { showEditScheduleDialog = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null, tint = HarvardCrimson, modifier = Modifier.size(14.dp))
                                Text("Tahrirlash", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = HarvardCrimson)
                            }
                        }
                        Surface(
                            color = BlueBadgeBg,
                            border = BorderStroke(1.dp, BlueBadgeBorder),
                            shape = ShapePill,
                            modifier = Modifier.height(36.dp).clip(ShapePill).clickable { showNewPeriodDialog = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, tint = BlueBadge, modifier = Modifier.size(14.dp))
                                Text("Yangi davr", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BlueBadge)
                            }
                        }
                    }
                }

                // Day strip (Du..Sh)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DAY_LABELS.forEach { (dow, shortLabel) ->
                        val isSel = dow == selectedDow
                        val accent = dayAccentColor(dow)
                        Surface(
                            color = if (isSel) accent else CardBackground,
                            border = BorderStroke(1.dp, if (isSel) accent else BorderLight),
                            shape = ShapeMd,
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(ShapeMd)
                                .clickable { viewModel.selectDay(dow) }
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = shortLabel,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSel) Color.White else TextPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Day Lessons List
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                isLoading -> SkeletonList(count = 4, modifier = Modifier.padding(16.dp))
                viewModePersonal -> {
                    if (personalDayLessons.isEmpty()) {
                        EmptyScheduleBox(
                            dayTitle = "${FULL_DAY_NAMES[selectedDow]} · $activeDayDate",
                            canEdit = false,
                            onEditClick = {}
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item {
                                Text(
                                    text = "${FULL_DAY_NAMES[selectedDow]?.uppercase()} · ${personalDayLessons.size} TA DARS",
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = dayAccentColor(selectedDow)
                                )
                            }
                            items(personalDayLessons) { l ->
                                Surface(
                                    color = CardBackground,
                                    border = BorderStroke(1.dp, BorderLight),
                                    shape = ShapeLg,
                                    modifier = Modifier.fillMaxWidth().clip(ShapeLg).clickable {
                                        onOpenLessonInJournal(l.classId, l.subjectId, l.lessonNumber, activeDayDate)
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier.size(38.dp).clip(ShapeSm).background(dayAccentColor(selectedDow)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text("${l.lessonNumber}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(l.subjectName, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = HarvardCrimson)
                                            val metaParts = listOfNotNull(
                                                "${l.className} sinfi",
                                                l.time?.takeIf { it.isNotBlank() },
                                                l.room?.takeIf { it.isNotBlank() }?.let { "$it-xona" }
                                            ).joinToString(" · ")
                                            Text(metaParts, fontSize = 12.sp, color = TextMuted)
                                        }
                                        EditorialTag(
                                            text = "${l.markedStudentsCount}/${l.totalStudentsCount}",
                                            fg = if (l.isFullyMarked) EmeraldBadge else TextSecondary,
                                            bg = if (l.isFullyMarked) EmeraldBadgeBg else OxfordSlateLight,
                                            border = if (l.isFullyMarked) EmeraldBadgeBorder else BorderLight
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    val daySlots = remember(classScheduleItems, selectedDow) {
                        classScheduleItems.filter { it.dayOfWeek == selectedDow }.sortedBy { it.lessonNumber }
                    }
                    if (daySlots.isEmpty()) {
                        EmptyScheduleBox(
                            dayTitle = "${FULL_DAY_NAMES[selectedDow]} · ${selectedClass?.name ?: ""}",
                            canEdit = canEditSelectedClass,
                            onEditClick = { showEditScheduleDialog = true }
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item {
                                Text(
                                    text = "${FULL_DAY_NAMES[selectedDow]?.uppercase()} · ${daySlots.size} TA DARS",
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = dayAccentColor(selectedDow)
                                )
                            }
                            items(daySlots) { slot ->
                                val isCancelled = slot.subjectId == 0
                                val dayException = exceptions.find {
                                    it.date.take(10) == activeDayDate && it.lessonNumber == slot.lessonNumber
                                }
                                val isDayException = dayException != null
                                val bellStart = slot.startTime?.takeIf { it.isNotBlank() }
                                    ?: bellTimes.find { it.lessonNumber == slot.lessonNumber }?.startTime
                                    ?: String.format("%02d:30", 7 + slot.lessonNumber)

                                Surface(
                                    color = if (isDayException) AmberBadgeBg else CardBackground,
                                    border = BorderStroke(1.dp, if (isDayException) AmberBadgeBorder else BorderLight),
                                    shape = ShapeLg,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(ShapeLg)
                                        .clickable(enabled = !isCancelled && selectedClassId != null && slot.subjectId > 0) {
                                            selectedClassId?.let { cid ->
                                                onOpenLessonInJournal(cid, slot.subjectId, slot.lessonNumber, activeDayDate)
                                            }
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.width(44.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Box(
                                                modifier = Modifier.size(34.dp).clip(ShapeSm).background(if (isCancelled) TextMuted else dayAccentColor(selectedDow)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text("${slot.lessonNumber}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                            }
                                            Spacer(Modifier.height(2.dp))
                                            Text(bellStart, fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = TextMuted)
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = slot.subjectName ?: "Fan",
                                                fontFamily = FontFamily.Serif,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 16.sp,
                                                color = if (isCancelled) RoseBadge else TextPrimary
                                            )
                                            val subLine = listOfNotNull(
                                                slot.teacherName?.takeIf { it.isNotBlank() },
                                                slot.room?.takeIf { it.isNotBlank() }?.let { if (it.contains("xona", true)) it else "$it-xona" }
                                            ).joinToString(" · ")
                                            if (subLine.isNotBlank()) {
                                                Text(subLine, fontSize = 12.sp, color = TextMuted)
                                            }
                                            if (dayException != null && (!dayException.teacherName.isNullOrBlank() || !dayException.reason.isNullOrBlank())) {
                                                val excDetail = listOfNotNull(
                                                    dayException.teacherName?.takeIf { it.isNotBlank() },
                                                    dayException.reason?.takeIf { it.isNotBlank() }
                                                ).joinToString(" · ")
                                                Text(excDetail, fontSize = 11.sp, color = Color(0xFF78350F))
                                            }
                                        }
                                        if (isDayException) {
                                            EditorialTag(
                                                text = "O'zgarish",
                                                fg = AmberBadge,
                                                bg = AmberBadgeBg,
                                                border = AmberBadgeBorder
                                            )
                                        } else if (!isCancelled) {
                                            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TextMuted)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom CTA for Main Teacher / Admin: Kunlik o'zgarish qo'shish (05-3)
        if (canEditSelectedClass && selectedClassId != null) {
            Surface(
                color = CardBackground,
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.padding(12.dp)) {
                    EditorialButton(
                        text = "Kunlik o'zgarish qo'shish",
                        style = EditorialButtonStyle.OUTLINE,
                        icon = Icons.Default.Add,
                        onClick = { showExceptionSheet = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    // 05-2: Edit Weekly Schedule Dialog
    if (showEditScheduleDialog && selectedClassId != null) {
        var initialLoaded by remember { mutableStateOf(false) }
        val gridState = remember { mutableStateMapOf<Pair<Int, Int>, Int>() } // (dow, lesson) -> subjectId
        val roomsGrid = remember { mutableStateMapOf<Pair<Int, Int>, String>() }
        val sdf = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
        var periodStart by remember(selectedPeriod) { mutableStateOf(selectedPeriod?.startDate?.take(10) ?: sdf.format(Date())) }
        var periodEnd by remember(selectedPeriod) {
            mutableStateOf(
                selectedPeriod?.endDate?.take(10) ?: run {
                    val cal = Calendar.getInstance().apply { add(Calendar.MONTH, 2) }
                    sdf.format(cal.time)
                }
            )
        }

        LaunchedEffect(showEditScheduleDialog, selectedClassId) {
            viewModel.clearConflicts()
            val raw = viewModel.fetchRawPeriodSchedule(selectedClassId!!, selectedPeriod?.startDate?.take(10))
            gridState.clear()
            roomsGrid.clear()
            raw.forEach { item ->
                if (item.subjectId > 0) {
                    gridState[item.dayOfWeek to item.lessonNumber] = item.subjectId
                    if (!item.room.isNullOrBlank()) {
                        roomsGrid[item.dayOfWeek to item.lessonNumber] = item.room
                    }
                }
            }
            initialLoaded = true
        }

        if (initialLoaded) {
            EditScheduleDialog(
                className = selectedClass?.name ?: "",
                subjects = subjects.map { it.id to it.name },
                grid = gridState,
                roomsGrid = roomsGrid,
                bellTimes = bellTimes,
                conflicts = scheduleConflicts,
                startDate = periodStart,
                endDate = periodEnd,
                isSaving = isSaving,
                onCheckConflicts = { sDate, eDate ->
                    val lessons = gridState.entries
                        .filter { it.value > 0 }
                        .map { SaveScheduleLessonDto(it.key.first, it.key.second, it.value, roomsGrid[it.key].orEmpty()) }
                    viewModel.checkConflicts(selectedClassId!!, sDate, eDate, lessons)
                },
                onOpenBellTimes = { showBellTimesSheet = true },
                onDismiss = {
                    viewModel.clearConflicts()
                    showEditScheduleDialog = false
                },
                onSave = { sDate, eDate ->
                    val lessons = gridState.entries
                        .filter { it.value > 0 }
                        .map { SaveScheduleLessonDto(it.key.first, it.key.second, it.value, roomsGrid[it.key].orEmpty()) }
                    viewModel.saveFullSchedule(
                        classId = selectedClassId!!,
                        startDate = sDate,
                        endDate = eDate,
                        originalStartDate = selectedPeriod?.startDate?.take(10),
                        lessons = lessons
                    ) {
                        viewModel.clearConflicts()
                        showEditScheduleDialog = false
                    }
                }
            )
        }
    }

    // 05-4: New Schedule Period & Copy from previous period
    if (showNewPeriodDialog && selectedClassId != null) {
        NewSchedulePeriodSheet(
            classId = selectedClassId!!,
            className = selectedClass?.name ?: "",
            subjects = subjects.map { it.id to it.name },
            periods = periods,
            isSaving = isSaving,
            onLoadPeriod = { srcStart -> viewModel.fetchRawPeriodSchedule(selectedClassId!!, srcStart) },
            onDismiss = { showNewPeriodDialog = false },
            onSave = { sDate, eDate, lessons ->
                viewModel.saveFullSchedule(
                    classId = selectedClassId!!,
                    startDate = sDate,
                    endDate = eDate,
                    originalStartDate = null,
                    lessons = lessons
                ) {
                    showNewPeriodDialog = false
                }
            }
        )
    }

    // 05-2: Bell Times Sheet
    if (showBellTimesSheet) {
        BellTimesSheet(
            bellTimes = bellTimes,
            isSaving = isSaving,
            onDismiss = { showBellTimesSheet = false },
            onSave = { items ->
                viewModel.saveBellTimes(items) {
                    showBellTimesSheet = false
                }
            }
        )
    }

    // 05-3: Add Daily Exception Sheet
    if (showExceptionSheet && selectedClassId != null) {
        val currentDaySlots = remember(classScheduleItems, selectedDow) {
            classScheduleItems.filter { it.dayOfWeek == selectedDow }
        }
        AddScheduleExceptionSheet(
            className = selectedClass?.name ?: "",
            initialDate = activeDayDate,
            subjects = subjects.map { it.id to it.name },
            teachers = teachers,
            currentDaySlots = currentDaySlots,
            isSaving = isSaving,
            onDismiss = { showExceptionSheet = false },
            onSubmit = { d, lessonNum, subjId, teacherId, reason ->
                viewModel.addException(selectedClassId!!, d, lessonNum, subjId, teacherId, reason) {
                    showExceptionSheet = false
                }
            }
        )
    }

    // Active Exceptions List Sheet
    if (showExceptionsListSheet && selectedClassId != null) {
        ModalBottomSheet(
            onDismissRequest = { showExceptionsListSheet = false },
            shape = ShapeSheet,
            containerColor = CardBackground
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp).navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Faol kunlik o'zgarishlar", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                exceptions.forEach { ex ->
                    Surface(
                        color = CardBackground,
                        border = BorderStroke(1.dp, BorderLight),
                        shape = ShapeMd,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${ex.date.take(10)} · ${ex.lessonNumber}-soat", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(ex.subjectName ?: "Bekor qilingan", fontSize = 12.sp, color = if (ex.subjectId == null) RoseBadge else EmeraldBadge)
                                val details = listOfNotNull(
                                    ex.teacherName?.takeIf { it.isNotBlank() },
                                    ex.reason?.takeIf { it.isNotBlank() }
                                ).joinToString(" · ")
                                if (details.isNotBlank()) {
                                    Text(details, fontSize = 11.sp, color = TextMuted)
                                }
                            }
                            if (canEditSelectedClass) {
                                IconButton(onClick = { viewModel.deleteException(selectedClassId!!, ex.id) }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "O'chirish", tint = RoseBadge)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyScheduleBox(
    dayTitle: String,
    canEdit: Boolean,
    onEditClick: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = CardBackground,
            border = BorderStroke(1.dp, BorderLight),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = OxfordSlate, modifier = Modifier.size(38.dp))
                Text(dayTitle, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = TextPrimary)
                Text("Bu kun uchun dars jadvali belgilanmagan.", fontSize = 13.sp, color = TextMuted)
                if (canEdit) {
                    EditorialButton(
                        text = "Jadvalni tahrirlash",
                        style = EditorialButtonStyle.CRIMSON,
                        compact = true,
                        onClick = onEditClick
                    )
                }
            }
        }
    }
}

@Composable
private fun EditScheduleDialog(
    className: String,
    subjects: List<Pair<Int, String>>,
    grid: androidx.compose.runtime.snapshots.SnapshotStateMap<Pair<Int, Int>, Int>,
    roomsGrid: androidx.compose.runtime.snapshots.SnapshotStateMap<Pair<Int, Int>, String>,
    bellTimes: List<BellTimeItemDto>,
    conflicts: List<ScheduleConflictItemDto>,
    startDate: String,
    endDate: String,
    isSaving: Boolean,
    onCheckConflicts: (String, String) -> Unit,
    onOpenBellTimes: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var editDow by remember { mutableIntStateOf(1) }
    var maxSlots by remember { mutableIntStateOf((grid.keys.maxOfOrNull { it.second } ?: 6).coerceAtLeast(6)) }
    var sDate by remember { mutableStateOf(startDate) }
    var eDate by remember { mutableStateOf(endDate) }
    var openPickerSlot by remember { mutableStateOf<Int?>(null) }
    var showCopyDayMenu by remember { mutableStateOf(false) }

    LaunchedEffect(grid.toMap(), roomsGrid.toMap(), sDate, eDate) {
        delay(350)
        onCheckConflicts(sDate, eDate)
    }

    val conflictDays = remember(conflicts) { conflicts.map { it.dayOfWeek }.toSet() }

    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = AppBackground,
            shape = ShapeSharp,
            modifier = Modifier.fillMaxSize()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                EditorialSubTopBar(
                    title = "Jadvalni tahrirlash",
                    subtitle = "$className sinfi",
                    onBack = onDismiss,
                    actions = {
                        IconButton(onClick = onOpenBellTimes) {
                            Icon(Icons.Default.Schedule, contentDescription = "Qo'ng'iroq vaqtlari", tint = OxfordSlate)
                        }
                    }
                )

                Column(
                    modifier = Modifier.weight(1f).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = sDate,
                            onValueChange = { sDate = it },
                            label = { Text("Boshlanish (YYYY-MM-DD)", fontSize = 11.sp) },
                            singleLine = true,
                            shape = ShapeMd,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = eDate,
                            onValueChange = { eDate = it },
                            label = { Text("Tugash (YYYY-MM-DD)", fontSize = 11.sp) },
                            singleLine = true,
                            shape = ShapeMd,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DAY_LABELS.forEach { (dow, short) ->
                            val sel = editDow == dow
                            val hasConflict = dow in conflictDays
                            Surface(
                                color = if (sel) OxfordSlate else CardBackground,
                                border = BorderStroke(1.dp, if (sel) OxfordSlate else BorderLight),
                                shape = ShapeSm,
                                modifier = Modifier.weight(1f).height(38.dp).clip(ShapeSm).clickable { editDow = dow }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(short, fontWeight = FontWeight.Bold, color = if (sel) Color.White else TextPrimary)
                                    if (hasConflict) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(4.dp)
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(RoseBadge)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${FULL_DAY_NAMES[editDow]?.uppercase()} · $maxSlots SOAT",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextMuted
                        )
                        Box {
                            Text(
                                text = "Boshqa kundan nusxa",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = HarvardCrimson,
                                modifier = Modifier.clickable { showCopyDayMenu = true }
                            )
                            DropdownMenu(expanded = showCopyDayMenu, onDismissRequest = { showCopyDayMenu = false }) {
                                DAY_LABELS.filter { it.first != editDow }.forEach { (srcDow, _) ->
                                    DropdownMenuItem(
                                        text = { Text("${FULL_DAY_NAMES[srcDow]}dan nusxalash") },
                                        onClick = {
                                            for (s in 1..10) {
                                                val sid = grid[srcDow to s]
                                                if (sid != null) grid[editDow to s] = sid else grid.remove(editDow to s)
                                                val rm = roomsGrid[srcDow to s]
                                                if (!rm.isNullOrBlank()) roomsGrid[editDow to s] = rm else roomsGrid.remove(editDow to s)
                                            }
                                            showCopyDayMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items((1..maxSlots).toList()) { slotNum ->
                            val subjId = grid[editDow to slotNum]
                            val subjName = subjects.find { it.first == subjId }?.second
                            val roomText = roomsGrid[editDow to slotNum] ?: ""
                            val slotConflict = conflicts.find { it.dayOfWeek == editDow && it.lessonNumber == slotNum }
                            val bellStart = bellTimes.find { it.lessonNumber == slotNum }?.startTime
                                ?: String.format("%02d:30", 7 + slotNum)

                            Surface(
                                color = CardBackground,
                                border = BorderStroke(
                                    if (slotConflict != null) 2.dp else 1.dp,
                                    if (slotConflict != null) RoseBadge else BorderLight
                                ),
                                shape = ShapeLg,
                                modifier = Modifier.fillMaxWidth().clip(ShapeLg).clickable { openPickerSlot = slotNum }
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .width(44.dp)
                                                .clip(ShapeSm)
                                                .background(if (slotConflict != null) RoseBadgeBg else OxfordSlateLight)
                                                .padding(vertical = 4.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text("$slotNum", fontWeight = FontWeight.Bold, color = if (slotConflict != null) RoseBadge else OxfordSlate)
                                            Text(bellStart, fontFamily = FontFamily.Monospace, fontSize = 9.sp, color = TextMuted)
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = subjName ?: "Fan tanlanmagan",
                                                fontWeight = if (subjName != null) FontWeight.Bold else FontWeight.Normal,
                                                color = if (subjName != null) TextPrimary else TextMuted
                                            )
                                            if (slotConflict != null) {
                                                Text(
                                                    text = "To'qnashuv: ${slotConflict.message}",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = RoseBadge
                                                )
                                            }
                                        }
                                        if (subjId != null) {
                                            OutlinedTextField(
                                                value = roomText,
                                                onValueChange = { roomsGrid[editDow to slotNum] = it.take(12) },
                                                placeholder = { Text("Xona", fontSize = 11.sp) },
                                                singleLine = true,
                                                shape = ShapeSm,
                                                textStyle = LocalTextStyle.current.copy(fontSize = 12.sp),
                                                modifier = Modifier.width(74.dp)
                                            )
                                            IconButton(
                                                onClick = {
                                                    grid.remove(editDow to slotNum)
                                                    roomsGrid.remove(editDow to slotNum)
                                                },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(Icons.Default.Close, contentDescription = "O'chirish", tint = TextMuted, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                EditorialButton(
                                    text = "+ Soat qo'shish",
                                    style = EditorialButtonStyle.OUTLINE,
                                    compact = true,
                                    onClick = { if (maxSlots < 10) maxSlots++ },
                                    modifier = Modifier.weight(1f)
                                )
                                EditorialButton(
                                    text = "Qo'ng'iroq vaqti",
                                    style = EditorialButtonStyle.GHOST,
                                    icon = Icons.Default.Schedule,
                                    compact = true,
                                    onClick = onOpenBellTimes,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                Surface(color = CardBackground, border = BorderStroke(1.dp, BorderLight)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (conflicts.isNotEmpty()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${conflicts.size} ta to'qnashuv", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = RoseBadge)
                                Text("Saqlashdan oldin tekshiring", fontSize = 11.sp, color = TextMuted)
                            }
                        } else {
                            Spacer(Modifier.weight(1f))
                        }
                        EditorialButton(
                            text = "Saqlash",
                            style = EditorialButtonStyle.CRIMSON,
                            isLoading = isSaving,
                            onClick = { onSave(sDate, eDate) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    if (openPickerSlot != null) {
        val slotTarget = openPickerSlot!!
        AlertDialog(
            onDismissRequest = { openPickerSlot = null },
            shape = ShapeDialog,
            containerColor = CardBackground,
            title = { Text("$slotTarget-soat fani", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold) },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                    item {
                        ListItem(
                            headlineContent = { Text("Bo'sh qoldirish", color = RoseBadge) },
                            modifier = Modifier.clickable {
                                grid.remove(editDow to slotTarget)
                                roomsGrid.remove(editDow to slotTarget)
                                openPickerSlot = null
                            }
                        )
                    }
                    items(subjects) { (id, name) ->
                        ListItem(
                            headlineContent = { Text(name, fontWeight = FontWeight.Medium) },
                            modifier = Modifier.clickable {
                                grid[editDow to slotTarget] = id
                                openPickerSlot = null
                            }
                        )
                    }
                }
            },
            confirmButton = {
                EditorialButton(text = "Yopish", style = EditorialButtonStyle.OUTLINE, compact = true, onClick = { openPickerSlot = null })
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddScheduleExceptionSheet(
    className: String,
    initialDate: String,
    subjects: List<Pair<Int, String>>,
    teachers: List<TenantUserDto>,
    currentDaySlots: List<uz.farzandim.teacher.data.model.ClassScheduleItemDto>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (date: String, lessonNumber: Int, subjectId: Int?, teacherId: Int?, reason: String) -> Unit
) {
    var date by remember { mutableStateOf(initialDate) }
    var typeIdx by remember { mutableIntStateOf(1) } // 0: Bekor, 1: Almashtirish, 2: Qo'shimcha
    var lessonNum by remember { mutableIntStateOf(1) }
    var selectedSubjId by remember { mutableStateOf(subjects.firstOrNull()?.first) }
    var selectedTeacherId by remember { mutableStateOf<Int?>(null) }
    var showTeacherMenu by remember { mutableStateOf(false) }
    var reason by remember { mutableStateOf("") }

    val matchingCurrentSlot = currentDaySlots.find { it.lessonNumber == lessonNum }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = ShapeSheet,
        containerColor = CardBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("$className · Kunlik o'zgarish", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 18.sp)

            OutlinedTextField(
                value = date,
                onValueChange = { date = it },
                label = { Text("Sana (YYYY-MM-DD)") },
                singleLine = true,
                shape = ShapeMd,
                modifier = Modifier.fillMaxWidth()
            )

            EditorialSegmentedControl(
                options = listOf("Bekor qilish", "Almashtirish", "Qo'shimcha"),
                selectedIndex = typeIdx,
                onSelect = { typeIdx = it }
            )

            Text("DARS SOATI", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (1..6).forEach { n ->
                    val sel = lessonNum == n
                    Surface(
                        color = if (sel) OxfordSlate else CardBackground,
                        border = BorderStroke(1.dp, if (sel) OxfordSlate else BorderLight),
                        shape = ShapeSm,
                        modifier = Modifier.weight(1f).height(38.dp).clip(ShapeSm).clickable { lessonNum = n }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("$n", fontWeight = FontWeight.Bold, color = if (sel) Color.White else TextPrimary)
                        }
                    }
                }
            }
            if (matchingCurrentSlot != null && matchingCurrentSlot.subjectId > 0) {
                val hintTeacher = matchingCurrentSlot.teacherName?.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""
                Text(
                    text = "Jadvalda: ${lessonNum}-soat — ${matchingCurrentSlot.subjectName ?: ""}$hintTeacher",
                    fontSize = 11.sp,
                    color = TextMuted
                )
            }

            if (typeIdx != 0) {
                Text("YANGI FAN", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                LazyColumn(modifier = Modifier.heightIn(max = 130.dp)) {
                    items(subjects) { (id, name) ->
                        val sel = selectedSubjId == id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (sel) OxfordSlateLight else CardBackground)
                                .clickable { selectedSubjId = id }
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(name, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal)
                            if (sel) Icon(Icons.Default.Check, contentDescription = null, tint = HarvardCrimson, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                if (teachers.isNotEmpty()) {
                    val teacherLabel = teachers.find { it.id == selectedTeacherId }?.let { "${it.lastName} ${it.firstName}" }
                        ?: "O'qituvchi tanlanmagan (ixtiyoriy)"
                    Box {
                        Surface(
                            color = AppBackground,
                            border = BorderStroke(1.dp, BorderMedium),
                            shape = ShapeMd,
                            modifier = Modifier.fillMaxWidth().height(42.dp).clip(ShapeMd).clickable { showTeacherMenu = true }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(teacherLabel, fontSize = 12.sp, color = if (selectedTeacherId != null) TextPrimary else TextMuted)
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = TextMuted)
                            }
                        }
                        DropdownMenu(expanded = showTeacherMenu, onDismissRequest = { showTeacherMenu = false }) {
                            DropdownMenuItem(text = { Text("Ko'rsatilmagan") }, onClick = { selectedTeacherId = null; showTeacherMenu = false })
                            teachers.forEach { t ->
                                DropdownMenuItem(
                                    text = { Text("${t.lastName} ${t.firstName}") },
                                    onClick = { selectedTeacherId = t.id; showTeacherMenu = false }
                                )
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = reason,
                onValueChange = { reason = it },
                label = { Text("Sabab (ixtiyoriy)") },
                placeholder = { Text("Masalan: O'qituvchi malaka oshirishda") },
                singleLine = true,
                shape = ShapeMd,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                EditorialButton(text = "Bekor", style = EditorialButtonStyle.OUTLINE, onClick = onDismiss, modifier = Modifier.weight(1f))
                EditorialButton(
                    text = "Qo'shish",
                    style = EditorialButtonStyle.CRIMSON,
                    isLoading = isSaving,
                    onClick = {
                        val sid = if (typeIdx == 0) null else selectedSubjId
                        onSubmit(date.take(10), lessonNum, sid, if (typeIdx == 0) null else selectedTeacherId, reason.trim())
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BellTimesSheet(
    bellTimes: List<BellTimeItemDto>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (List<BellTimeItemDto>) -> Unit
) {
    val items = remember(bellTimes) {
        val base = if (bellTimes.isNotEmpty()) bellTimes else (1..8).map { n ->
            BellTimeItemDto(n, String.format("%02d:30", 7 + n), String.format("%02d:15", 8 + n))
        }
        base.map { it.lessonNumber to (it.startTime to it.endTime) }.toMutableStateList()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = ShapeSheet,
        containerColor = CardBackground
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Qo'ng'iroq vaqtlari", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            LazyColumn(
                modifier = Modifier.heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(items.size) { idx ->
                    val (lNum, times) = items[idx]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(color = OxfordSlateLight, shape = ShapeSm, modifier = Modifier.size(36.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("$lNum", fontWeight = FontWeight.Bold, color = OxfordSlate)
                            }
                        }
                        OutlinedTextField(
                            value = times.first,
                            onValueChange = { v -> items[idx] = lNum to (v.take(5) to times.second) },
                            label = { Text("Boshlanish", fontSize = 10.sp) },
                            singleLine = true,
                            shape = ShapeMd,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = times.second,
                            onValueChange = { v -> items[idx] = lNum to (times.first to v.take(5)) },
                            label = { Text("Tugash", fontSize = 10.sp) },
                            singleLine = true,
                            shape = ShapeMd,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                EditorialButton(text = "Yopish", style = EditorialButtonStyle.OUTLINE, onClick = onDismiss, modifier = Modifier.weight(1f))
                EditorialButton(
                    text = "Saqlash",
                    style = EditorialButtonStyle.CRIMSON,
                    isLoading = isSaving,
                    onClick = { onSave(items.map { BellTimeItemDto(it.first, it.second.first, it.second.second) }) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun NewSchedulePeriodSheet(
    classId: Int,
    className: String,
    subjects: List<Pair<Int, String>>,
    periods: List<SchedulePeriodDto>,
    isSaving: Boolean,
    onLoadPeriod: suspend (String) -> List<uz.farzandim.teacher.data.model.ClassScheduleItemDto>,
    onDismiss: () -> Unit,
    onSave: (startDate: String, endDate: String, lessons: List<SaveScheduleLessonDto>) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sdf = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    var sDate by remember { mutableStateOf(sdf.format(Date())) }
    var eDate by remember {
        mutableStateOf(Calendar.getInstance().apply { add(Calendar.MONTH, 2) }.let { sdf.format(it.time) })
    }
    var selectedSourcePeriod by remember { mutableStateOf(periods.firstOrNull()) }
    var showSourceMenu by remember { mutableStateOf(false) }
    var editDow by remember { mutableIntStateOf(1) }
    val draftGrid = remember { mutableStateMapOf<Pair<Int, Int>, Int>() }
    val copiedSlots = remember { mutableStateMapOf<Pair<Int, Int>, Boolean>() }
    var previousSnapshot by remember { mutableStateOf<Map<Pair<Int, Int>, Int>>(emptyMap()) }
    var showUndo by remember { mutableStateOf(false) }

    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(color = AppBackground, shape = ShapeSharp, modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                EditorialSubTopBar(
                    title = "Yangi davr",
                    subtitle = "$className sinf · dars jadvali",
                    onBack = onDismiss
                )

                Column(
                    modifier = Modifier.weight(1f).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = sDate,
                            onValueChange = { sDate = it },
                            label = { Text("Boshlanish", fontSize = 11.sp) },
                            singleLine = true,
                            shape = ShapeMd,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = eDate,
                            onValueChange = { eDate = it },
                            label = { Text("Tugash", fontSize = 11.sp) },
                            singleLine = true,
                            shape = ShapeMd,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // 05-4 Copy from previous period card
                    Surface(
                        color = BlueBadgeBg,
                        border = BorderStroke(1.dp, BlueBadgeBorder),
                        shape = ShapeLg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(color = BlueBadge, shape = ShapeSm, modifier = Modifier.size(32.dp)) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text("Oldingi davr jadvalidan nusxa", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TextPrimary)
                                        Surface(color = Color.White, border = BorderStroke(1.dp, BlueBadgeBorder), shape = ShapePill) {
                                            Text("TEZKOR", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = BlueBadge, modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp))
                                        }
                                    }
                                    Text("Oldingi davr fanlarini bir bosishda ko'chiring.", fontSize = 11.sp, color = TextSecondary)
                                }
                            }

                            if (periods.isNotEmpty()) {
                                Box {
                                    Surface(
                                        color = CardBackground,
                                        border = BorderStroke(1.dp, BorderMedium),
                                        shape = ShapeMd,
                                        modifier = Modifier.fillMaxWidth().height(40.dp).clip(ShapeMd).clickable { showSourceMenu = true }
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                selectedSourcePeriod?.let { "${it.startDate.take(10)} – ${it.endDate.take(10)}" } ?: "Davrni tanlang",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = TextMuted)
                                        }
                                    }
                                    DropdownMenu(expanded = showSourceMenu, onDismissRequest = { showSourceMenu = false }) {
                                        periods.forEach { p ->
                                            DropdownMenuItem(
                                                text = { Text("${p.startDate.take(10)} – ${p.endDate.take(10)}") },
                                                onClick = { selectedSourcePeriod = p; showSourceMenu = false }
                                            )
                                        }
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                EditorialButton(
                                    text = "Fanlarni to'ldirish",
                                    style = EditorialButtonStyle.OXFORD,
                                    compact = true,
                                    enabled = selectedSourcePeriod != null,
                                    onClick = {
                                        val src = selectedSourcePeriod ?: return@EditorialButton
                                        scope.launch {
                                            previousSnapshot = draftGrid.toMap()
                                            val raw = onLoadPeriod(src.startDate.take(10))
                                            draftGrid.clear()
                                            copiedSlots.clear()
                                            raw.forEach { item ->
                                                if (item.subjectId > 0) {
                                                    val k = item.dayOfWeek to item.lessonNumber
                                                    draftGrid[k] = item.subjectId
                                                    copiedSlots[k] = true
                                                }
                                            }
                                            showUndo = raw.isNotEmpty()
                                            Toast.makeText(context, "${draftGrid.size} ta dars fani ko'chirildi", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    color = CardBackground,
                                    border = BorderStroke(1.dp, BorderMedium),
                                    shape = ShapeMd,
                                    modifier = Modifier.size(40.dp).clip(ShapeMd).clickable {
                                        draftGrid.clear()
                                        copiedSlots.clear()
                                        showUndo = false
                                    }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.DeleteSweep, contentDescription = "Kataklarni tozalash", tint = TextSecondary)
                                    }
                                }
                            }
                        }
                    }

                    if (showUndo) {
                        Surface(
                            color = OxfordSlate,
                            shape = ShapeMd,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${draftGrid.size} ta dars fani ko'chirildi", color = Color.White, fontSize = 12.sp)
                                Text(
                                    text = "Bekor",
                                    color = Color(0xFFFCA5A5),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    modifier = Modifier.clickable {
                                        draftGrid.clear()
                                        draftGrid.putAll(previousSnapshot)
                                        copiedSlots.clear()
                                        showUndo = false
                                    }
                                )
                            }
                        }
                    }

                    // 6-day pill strip
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DAY_LABELS.forEach { (dow, short) ->
                            val sel = editDow == dow
                            val hasCopied = copiedSlots.keys.any { it.first == dow }
                            Surface(
                                color = if (sel) OxfordSlate else CardBackground,
                                border = BorderStroke(1.dp, if (sel) OxfordSlate else BorderLight),
                                shape = ShapeSm,
                                modifier = Modifier.weight(1f).height(38.dp).clip(ShapeSm).clickable { editDow = dow }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(short, fontWeight = FontWeight.Bold, color = if (sel) Color.White else TextPrimary)
                                    if (hasCopied) {
                                        Box(modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 3.dp).size(4.dp).clip(CircleShape).background(BlueBadge))
                                    }
                                }
                            }
                        }
                    }

                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items((1..6).toList()) { slotNum ->
                            val sid = draftGrid[editDow to slotNum]
                            val sName = subjects.find { it.first == sid }?.second
                            val isCopied = copiedSlots[editDow to slotNum] == true
                            Surface(
                                color = CardBackground,
                                border = BorderStroke(1.dp, BorderLight),
                                shape = ShapeMd,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(modifier = Modifier.size(30.dp).clip(ShapeSm).background(OxfordSlateLight), contentAlignment = Alignment.Center) {
                                        Text("$slotNum", fontWeight = FontWeight.Bold, color = OxfordSlate)
                                    }
                                    Text(
                                        text = sName ?: "Bo'sh slot",
                                        color = if (sName != null) TextPrimary else TextMuted,
                                        fontWeight = if (sName != null) FontWeight.Bold else FontWeight.Normal,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (isCopied) {
                                        EditorialTag("KO'CHIRILDI", BlueBadge, BlueBadgeBg, BlueBadgeBorder)
                                    }
                                }
                            }
                        }
                    }
                }

                Surface(color = CardBackground, border = BorderStroke(1.dp, BorderLight)) {
                    Box(modifier = Modifier.padding(16.dp)) {
                        EditorialButton(
                            text = "Davrni saqlash",
                            style = EditorialButtonStyle.CRIMSON,
                            isLoading = isSaving,
                            enabled = draftGrid.isNotEmpty(),
                            onClick = {
                                val lessons = draftGrid.entries.map { SaveScheduleLessonDto(it.key.first, it.key.second, it.value) }
                                onSave(sDate, eDate, lessons)
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}
