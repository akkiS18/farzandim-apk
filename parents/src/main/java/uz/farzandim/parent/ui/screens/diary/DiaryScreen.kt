package uz.farzandim.parent.ui.screens.diary

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.farzandim.parent.data.local.entity.HolidayEntity
import uz.farzandim.parent.data.local.entity.ParentGradeEntity
import uz.farzandim.parent.data.local.entity.ParentScheduleEntity
import uz.farzandim.parent.ui.components.*
import uz.farzandim.parent.ui.theme.*
import uz.farzandim.parent.ui.viewmodel.ParentViewModel
import uz.farzandim.parent.util.DiaryDateHelper
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private val SHORT_WEEKDAYS = listOf("Du", "Se", "Ch", "Pa", "Ju", "Sh")

/**
 * Maket 3.1–3.8 (`Kundalik`, `K-Hafta`, `K-Kalendar`, `K-Baho`, `K-Dars`, `K-Tasdiq`, `K-Legenda`, `K-DamOlish`, `K-DarsYoq`).
 */
@Composable
fun DiaryScreen(
    viewModel: ParentViewModel,
    onOpenSubjectDynamics: (String) -> Unit = {},
    onOpenBooks: () -> Unit = {},
    onOpenDynamics: () -> Unit = {},
    onOpenComments: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val selectedChild by viewModel.selectedChild.collectAsState()
    val grades by viewModel.grades.collectAsState()
    val schedule by viewModel.schedule.collectAsState()
    val holidays by viewModel.holidays.collectAsState()
    val comments by viewModel.comments.collectAsState()
    val activeChatMessages by viewModel.activeChatMessages.collectAsState()
    val currentUserId by viewModel.currentUserId.collectAsState()

    var weekMonday by remember { mutableStateOf(DiaryDateHelper.getMondayOfDate(Calendar.getInstance())) }
    var selectedDateIso by remember {
        val today = Calendar.getInstance()
        val initial = if (today.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY) {
            (today.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, -1) }
        } else {
            today
        }
        mutableStateOf(DiaryDateHelper.toIsoDateStr(initial))
    }

    LaunchedEffect(weekMonday) {
        viewModel.setDiaryWeek(DiaryDateHelper.toIsoDateStr(weekMonday))
    }

    var isWeeklyMode by remember { mutableStateOf(false) }
    var showCalendarSheet by remember { mutableStateOf(false) }
    var showLegendSheet by remember { mutableStateOf(false) }
    var showApproveConfirm by remember { mutableStateOf(false) }
    var selectedGradeRow by remember { mutableStateOf<DiaryRowData?>(null) }
    var selectedEmptyLessonRow by remember { mutableStateOf<DiaryRowData?>(null) }
    var activeChatGrade by remember { mutableStateOf<ParentGradeEntity?>(null) }

    BackHandler(
        enabled = isWeeklyMode &&
            !showCalendarSheet &&
            !showLegendSheet &&
            !showApproveConfirm &&
            selectedGradeRow == null &&
            selectedEmptyLessonRow == null &&
            activeChatGrade == null
    ) {
        isWeeklyMode = false
    }

    val commentedGradeIds = remember(comments, currentUserId) {
        comments.filter { !it.isFromParent(currentUserId) }.mapNotNull { it.gradeId }.toSet()
    }
    val parentCommentedGradeIds = remember(comments, currentUserId, commentedGradeIds) {
        comments.filter { it.isFromParent(currentUserId) }.mapNotNull { it.gradeId }.toSet() - commentedGradeIds
    }

    val weekDays = remember(weekMonday) { DiaryDateHelper.getWeekDays(weekMonday) }
    val todayIso = remember { DiaryDateHelper.toIsoDateStr(Calendar.getInstance()) }
    val weekIsoSet = remember(weekDays) { weekDays.map { DiaryDateHelper.toIsoDateStr(it) }.toSet() }
    val weekGrades = remember(grades, weekIsoSet) {
        grades.filter { it.gradeDate.take(10) in weekIsoSet }
    }

    val childHolidays = remember(holidays, selectedChild) {
        holidays.filter { h ->
            holidayAppliesToChild(h.targetClassesJson, h.targetLevelsJson, selectedChild?.classId, selectedChild?.classLevel)
        }
    }

    val dayRowsByIso = remember(weekDays, schedule, grades) {
        weekDays.associate { dayCal ->
            val iso = DiaryDateHelper.toIsoDateStr(dayCal)
            val rows = buildDayRows(dayCal, iso, schedule, grades)
            iso to rows
        }
    }

    val selectedDayCal = remember(selectedDateIso) { DiaryDateHelper.parseIsoDate(selectedDateIso) }
    val selectedDayRows = dayRowsByIso[selectedDateIso] ?: buildDayRows(selectedDayCal, selectedDateIso, schedule, grades)
    val activeHoliday = remember(selectedDateIso, childHolidays) {
        childHolidays.firstOrNull { it.holidayDate.take(10) == selectedDateIso }
    }
    val selectedDayScheduleMap = remember(selectedDayCal, schedule) {
        val jsDay = selectedDayCal.get(Calendar.DAY_OF_WEEK) - 1
        schedule.filter { it.dayOfWeek == jsDay }.associateBy { it.lessonNumber }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppBackground)
    ) {
        if (!isWeeklyMode) {
            // Daily Header (Kundalik.dc.html)
            Surface(
                color = CardBackground,
                shadowElevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Kundalik",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { isWeeklyMode = true }, modifier = Modifier.size(44.dp)) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.FormatListBulleted,
                                contentDescription = "Haftalik ko'rinish",
                                tint = Color(0xFF374151)
                            )
                        }
                        IconButton(onClick = { showCalendarSheet = true }, modifier = Modifier.size(44.dp)) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarMonth,
                                contentDescription = "Sana tanlash",
                                tint = Color(0xFF374151)
                            )
                        }
                        IconButton(onClick = { showLegendSheet = true }, modifier = Modifier.size(44.dp)) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = "Belgilar ma'nosi",
                                tint = Color(0xFF374151)
                            )
                        }
                    }

                    // 6-column Mon-Sat day selector
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        weekDays.forEachIndexed { idx, cal ->
                            val iso = DiaryDateHelper.toIsoDateStr(cal)
                            val isSelected = iso == selectedDateIso
                            val isFuture = iso > todayIso
                            val dayNum = cal.get(Calendar.DAY_OF_MONTH).toString()

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(56.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) IndigoPrimary else Color.Transparent)
                                    .clickable { selectedDateIso = iso },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = SHORT_WEEKDAYS.getOrElse(idx) { "" },
                                    fontSize = 12.sp,
                                    color = if (isSelected) IndigoPill else TextSecondary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = dayNum,
                                    fontSize = 16.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = when {
                                        isSelected -> Color.White
                                        isFuture -> TextHint
                                        else -> TextPrimary
                                    }
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = BorderLight)
                }
            }

            // Daily Body
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when {
                    activeHoliday != null -> {
                        HolidayEmptyState(
                            holiday = activeHoliday,
                            className = selectedChild?.className,
                            subjectCount = grades.map { it.subjectName }.distinct().size,
                            overallAvg = remember(grades) {
                                val nums = grades.filter { it.gradeType == "MASTERY" || it.gradeType == "DAILY" }
                                    .mapNotNull { it.numericValue ?: it.value.toDoubleOrNull() }
                                    .filter { it in 1.0..5.0 }
                                if (nums.isEmpty()) null else String.format(Locale.US, "%.1f", nums.average())
                            },
                            onOpenBooks = onOpenBooks,
                            onOpenDynamics = onOpenDynamics
                        )
                    }

                    selectedDayRows.isEmpty() -> {
                        NoScheduleEmptyState(
                            className = selectedChild?.className,
                            onOpenComments = onOpenComments
                        )
                    }

                    else -> {
                        val dayTitle = remember(selectedDayCal, selectedDateIso, todayIso) {
                            val label = DiaryDateHelper.formatDayLabel(selectedDayCal)
                            if (selectedDateIso == todayIso) "$label · Bugun" else label
                        }
                        val unapprovedDayIds = remember(selectedDayRows) {
                            selectedDayRows.mapNotNull { it.masteryGrade }
                                .filter { !it.approvedByParent }
                                .map { it.id }
                        }

                        DiaryDayCard(
                            dayLabel = dayTitle,
                            isHoliday = false,
                            rows = selectedDayRows,
                            isApprovingAll = false,
                            onApproveAll = {
                                if (unapprovedDayIds.isNotEmpty()) {
                                    showApproveConfirm = true
                                }
                            },
                            onApproveGrade = { viewModel.approveGrade(it) },
                            onGradeClick = { row ->
                                selectedGradeRow = row
                                row.masteryGrade?.id?.let { viewModel.loadGradeChat(it) }
                            },
                            commentedGradeIds = commentedGradeIds,
                            parentCommentedGradeIds = parentCommentedGradeIds,
                            onLessonClick = { row ->
                                selectedEmptyLessonRow = row
                            }
                        )

                        // Legend hint footer (Kundalik.dc.html)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .border(2.dp, IndigoPrimary, RoundedCornerShape(4.dp))
                            )
                            Text(
                                text = "Ko'k halqa — yangi, hali ko'rilmagan baho",
                                fontSize = 12.5.sp,
                                color = TextSecondary
                            )
                        }

                        WeeklySignatureCard(weekGrades = weekGrades)
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        } else {
            // Weekly Overview Mode (K-Hafta.dc.html)
            val weekNum = weekMonday.get(Calendar.WEEK_OF_YEAR)
            val month = weekMonday.get(Calendar.MONTH) + 1
            val quarterText = when (month) {
                in 9..10 -> "1-chorak"
                in 11..12 -> "2-chorak"
                in 1..3 -> "3-chorak"
                else -> "4-chorak"
            }

            Surface(color = CardBackground, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { isWeeklyMode = false }, modifier = Modifier.size(44.dp)) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Kunlik ko'rinishga qaytish", tint = Color(0xFF374151))
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = DiaryDateHelper.formatWeekRange(weekMonday),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = "$weekNum-hafta · $quarterText",
                                fontSize = 12.sp,
                                color = TextMuted
                            )
                        }
                        IconButton(
                            onClick = {
                                weekMonday = (weekMonday.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, -7) }
                            },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Oldingi hafta", tint = Color(0xFF374151))
                        }
                        IconButton(
                            onClick = {
                                weekMonday = (weekMonday.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 7) }
                            },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Keyingi hafta", tint = Color(0xFF374151))
                        }
                    }
                    HorizontalDivider(color = BorderLight)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val hasAnyScheduleOrGrades = dayRowsByIso.values.any { it.isNotEmpty() }
                if (!hasAnyScheduleOrGrades && childHolidays.isEmpty()) {
                    NoScheduleEmptyState(
                        className = selectedChild?.className,
                        onOpenComments = onOpenComments
                    )
                } else {
                    weekDays.forEach { dayCal ->
                        val iso = DiaryDateHelper.toIsoDateStr(dayCal)
                        val rows = dayRowsByIso[iso].orEmpty()
                        val holiday = childHolidays.firstOrNull { it.holidayDate.take(10) == iso }
                        val isToday = iso == todayIso
                        val dayTitle = DiaryDateHelper.formatDayLabel(dayCal) + if (isToday) " · Bugun" else ""

                        WeeklySummaryDayCard(
                            dayTitle = dayTitle,
                            isToday = isToday,
                            holidayTitle = holiday?.name,
                            rows = rows,
                            commentedGradeIds = commentedGradeIds,
                            onClick = {
                                selectedDateIso = iso
                                isWeeklyMode = false
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(2.dp))
                    WeeklySignatureCard(weekGrades = weekGrades)
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Calendar Picker BottomSheet
    if (showCalendarSheet) {
        DiaryCalendarBottomSheet(
            initialIsoDate = selectedDateIso,
            grades = grades,
            onSelectDate = { pickedCal ->
                val target = if (pickedCal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY) {
                    (pickedCal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, -1) }
                } else pickedCal
                selectedDateIso = DiaryDateHelper.toIsoDateStr(target)
                weekMonday = DiaryDateHelper.getMondayOfDate(target)
                isWeeklyMode = false
            },
            onDismiss = { showCalendarSheet = false }
        )
    }

    // Legend BottomSheet
    if (showLegendSheet) {
        DiaryLegendBottomSheet(onDismiss = { showLegendSheet = false })
    }

    // Bulk Approve Confirm Dialog
    if (showApproveConfirm) {
        val unapprovedList = selectedDayRows.mapNotNull { it.masteryGrade }.filter { !it.approvedByParent }
        if (unapprovedList.isEmpty()) {
            showApproveConfirm = false
        } else {
            ApproveDayConfirmDialog(
                unapprovedGrades = unapprovedList,
                onConfirm = {
                    showApproveConfirm = false
                    viewModel.approveAllWeek(unapprovedList.map { it.id })
                },
                onDismiss = { showApproveConfirm = false }
            )
        }
    }

    // Grade Detail Sheet
    val currentGradeRow = selectedGradeRow
    if (currentGradeRow?.masteryGrade != null) {
        val grade = currentGradeRow.masteryGrade
        val localComments = remember(comments, activeChatMessages, grade.id) {
            val fromFeed = comments.filter { it.gradeId == grade.id }
            (activeChatMessages.ifEmpty { fromFeed }).filter { it.gradeId == grade.id }
        }
        GradeDetailBottomSheet(
            grade = grade,
            topicName = currentGradeRow.topicName,
            behaviorGrade = currentGradeRow.behaviorGrade,
            attendanceGrade = currentGradeRow.attendanceGrade,
            allGrades = grades,
            gradeComments = localComments,
            currentUserId = currentUserId,
            onApproveGrade = { viewModel.approveGrade(it) },
            onOpenChat = {
                selectedGradeRow = null
                viewModel.loadGradeChat(grade.id)
                activeChatGrade = grade
            },
            onOpenSubjectDynamics = { subject ->
                selectedGradeRow = null
                onOpenSubjectDynamics(subject)
            },
            onDismiss = { selectedGradeRow = null }
        )
    }

    // Lesson Detail Sheet (no grade yet)
    val currentLessonRow = selectedEmptyLessonRow
    if (currentLessonRow != null) {
        val sched = selectedDayScheduleMap[currentLessonRow.lessonNumber]
        LessonDetailBottomSheet(
            row = currentLessonRow,
            room = sched?.room,
            endTime = sched?.endTime,
            onDismiss = { selectedEmptyLessonRow = null }
        )
    }

    // Grade Comment Thread Sheet
    val chatGrade = activeChatGrade
    if (chatGrade != null) {
        GradeCommentBottomSheet(
            grade = chatGrade,
            comments = activeChatMessages,
            onSendComment = { text ->
                viewModel.createGradeComment(chatGrade.id, text)
            },
            onDismiss = {
                activeChatGrade = null
                viewModel.clearActiveChat()
            }
        )
    }
}

private fun buildDayRows(
    dayCal: Calendar,
    iso: String,
    schedule: List<ParentScheduleEntity>,
    grades: List<ParentGradeEntity>
): List<DiaryRowData> {
    val jsDayOfWeek = dayCal.get(Calendar.DAY_OF_WEEK) - 1
    val daySchedule = schedule
        .filter { it.dayOfWeek == jsDayOfWeek }
        .sortedBy { it.lessonNumber }
    val dayGrades = grades.filter { it.gradeDate.take(10) == iso }

    val rows = mutableListOf<DiaryRowData>()
    val usedGradeIds = mutableSetOf<Int>()

    daySchedule.forEach { sched ->
        val matchingGrades = dayGrades.filter { g ->
            g.id !in usedGradeIds && (
                (g.lessonNumber != null && g.lessonNumber == sched.lessonNumber) ||
                    g.subjectName.equals(sched.subjectName, ignoreCase = true)
                )
        }
        val mastery = matchingGrades.firstOrNull { it.gradeType == "MASTERY" || it.gradeType == "DAILY" }
        val behavior = matchingGrades.firstOrNull { it.gradeType == "BEHAVIOR" }
        val attendance = matchingGrades.firstOrNull { it.gradeType == "ATTENDANCE" }
        val anyMeta = mastery ?: behavior ?: attendance ?: matchingGrades.firstOrNull()

        matchingGrades.forEach { usedGradeIds.add(it.id) }
        rows.add(
            DiaryRowData(
                lessonNumber = sched.lessonNumber,
                subjectName = sched.subjectName,
                teacherName = sched.teacherName ?: anyMeta?.teacherName,
                homework = sched.homework,
                topicName = sched.topicName,
                masteryGrade = mastery,
                behaviorGrade = behavior,
                attendanceGrade = attendance,
                startTime = sched.startTime
            )
        )
    }

    dayGrades.filter { it.id !in usedGradeIds }
        .groupBy { it.subjectName }
        .forEach { (subj, gList) ->
            val mastery = gList.firstOrNull { it.gradeType == "MASTERY" || it.gradeType == "DAILY" }
            val behavior = gList.firstOrNull { it.gradeType == "BEHAVIOR" }
            val attendance = gList.firstOrNull { it.gradeType == "ATTENDANCE" }
            val first = gList.first()
            rows.add(
                DiaryRowData(
                    lessonNumber = first.lessonNumber ?: 0,
                    subjectName = subj,
                    teacherName = first.teacherName,
                    homework = null,
                    topicName = null,
                    masteryGrade = mastery,
                    behaviorGrade = behavior,
                    attendanceGrade = attendance
                )
            )
        }

    return rows.sortedBy { it.lessonNumber }
}

@Composable
private fun WeeklySummaryDayCard(
    dayTitle: String,
    isToday: Boolean,
    holidayTitle: String?,
    rows: List<DiaryRowData>,
    commentedGradeIds: Set<Int>,
    onClick: () -> Unit
) {
    val masteryGrades = rows.mapNotNull { it.masteryGrade }
    val unseenCount = masteryGrades.count { !it.approvedByParent }

    if (holidayTitle != null) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = GradeAmberBg,
            border = BorderStroke(1.dp, GradeAmber.copy(alpha = 0.25f)),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onClick)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(dayTitle, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = GradeAmberText)
                Text(holidayTitle, fontSize = 12.5.sp, color = GradeAmberText)
            }
        }
        return
    }

    if (masteryGrades.isEmpty()) {
        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(CardBackground)
                .drawBehind {
                    drawRoundRect(
                        color = BorderMedium,
                        cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                        style = Stroke(width = 1.dp.toPx(), pathEffect = dashEffect)
                    )
                }
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(dayTitle, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextMuted)
                Text(
                    text = if (rows.isEmpty()) "Dars yo'q" else "${rows.size} ta dars · hali baho yo'q",
                    fontSize = 12.5.sp,
                    color = TextMuted
                )
            }
        }
        return
    }

    val borderStroke = if (isToday) BorderStroke(2.dp, IndigoPrimary) else BorderStroke(1.dp, BorderLight)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CardBackground,
        border = borderStroke,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(dayTitle, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                if (unseenCount > 0) {
                    Text(
                        text = "$unseenCount ta yangi",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = IndigoDark
                    )
                } else {
                    Text(
                        text = "Hammasi ko'rildi",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = GradeMintText
                    )
                }
            }
            HorizontalDivider(color = BorderLight)

            rows.forEachIndexed { idx, row ->
                if (idx > 0) HorizontalDivider(color = DividerSoft)
                val mastery = row.masteryGrade
                val hasComment = mastery?.id != null && mastery.id in commentedGradeIds
                val attTag = when (row.attendanceGrade?.value?.lowercase()) {
                    "k" -> "kechikdi"
                    "-" -> "kelmadi"
                    else -> null
                }
                val suffixTag = when {
                    hasComment -> " · izoh"
                    attTag != null -> " · $attTag"
                    else -> null
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = row.subjectName,
                            fontSize = 14.sp,
                            color = if (mastery == null) TextMuted else TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (suffixTag != null) {
                            Text(
                                text = suffixTag,
                                fontSize = 12.sp,
                                color = WarningOrange
                            )
                        }
                    }
                    if (mastery != null) {
                        GradeSquare(
                            value = mastery.value,
                            gradeType = mastery.gradeType,
                            isNew = !mastery.approvedByParent,
                            isSeen = false,
                            size = 32.dp
                        )
                    } else {
                        Box(modifier = Modifier.width(32.dp), contentAlignment = Alignment.Center) {
                            Text("—", fontSize = 14.sp, color = TextHint)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HolidayEmptyState(
    holiday: HolidayEntity,
    className: String?,
    subjectCount: Int,
    overallAvg: String?,
    onOpenBooks: () -> Unit,
    onOpenDynamics: () -> Unit
) {
    val dateFormatted = remember(holiday) {
        val inFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val outFmt = SimpleDateFormat("d-MMMM, EEEE", Locale("uz"))
        try {
            inFmt.parse(holiday.holidayDate.take(10))?.let { outFmt.format(it) } ?: holiday.holidayDate.take(10)
        } catch (_: Exception) {
            holiday.holidayDate.take(10)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 48.dp, start = 8.dp, end = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(CircleShape)
                .background(GradeAmberBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.WbSunny,
                contentDescription = null,
                tint = GradeAmberText,
                modifier = Modifier.size(44.dp)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = holiday.name,
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            textAlign = TextAlign.Center
        )
        Text(
            text = dateFormatted,
            fontSize = 14.sp,
            color = TextSecondary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(10.dp))

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = CardBackground,
            border = BorderStroke(1.dp, BorderLight),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onOpenBooks)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(IndigoContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.MenuBook, null, tint = IndigoPrimary, modifier = Modifier.size(20.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Ta'tilda o'qish uchun", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
                    Text(
                        text = "${className ?: "Sinf"} uchun tavsiya etilgan kitoblar",
                        fontSize = 12.5.sp,
                        color = TextSecondary
                    )
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = TextHint, modifier = Modifier.size(18.dp))
            }
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = CardBackground,
            border = BorderStroke(1.dp, BorderLight),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onOpenDynamics)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(GradeMintBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.AutoGraph, null, tint = GradeMintText, modifier = Modifier.size(20.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("O'zlashtirish natijalari", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
                    val summary = listOfNotNull(
                        overallAvg?.let { "O'rtacha $it" },
                        subjectCount.takeIf { it > 0 }?.let { "$it ta fan" }
                    ).joinToString(" · ").ifEmpty { "Fanlar bo'yicha ko'rsatkichlar" }
                    Text(summary, fontSize = 12.5.sp, color = TextSecondary)
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = TextHint, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun NoScheduleEmptyState(
    className: String?,
    onOpenComments: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 60.dp, start = 16.dp, end = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(CircleShape)
                .background(ChipNeutralBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.EventBusy,
                contentDescription = null,
                tint = TextMuted,
                modifier = Modifier.size(44.dp)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Dars jadvali hali kiritilmagan",
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            textAlign = TextAlign.Center
        )
        Text(
            text = "${className ?: "Sinf"} uchun jadvalni maktab hali kiritmagan. Kiritilishi bilan sizga xabar beramiz.",
            fontSize = 14.sp,
            color = TextSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(14.dp))
        OutlinedButton(
            onClick = onOpenComments,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, BorderMedium),
            colors = ButtonDefaults.outlinedButtonColors(containerColor = CardBackground, contentColor = TextPrimary),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text("Xabarlar bo'limiga o'tish", fontSize = 15.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun WeeklySignatureCard(
    weekGrades: List<ParentGradeEntity>
) {
    val teacherSigned = weekGrades.isNotEmpty() && weekGrades.all {
        it.status.equals("approved", ignoreCase = true) || it.approvedByParent
    }
    val parentSigned = weekGrades.isNotEmpty() && weekGrades.all { it.approvedByParent }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CardBackground,
        border = BorderStroke(1.dp, BorderLight),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Haftalik kundalik nazorati",
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )

            HorizontalDivider(color = BorderLight)

            SignatureRow(
                label = "Sinf rahbari imzosi",
                signed = teacherSigned
            )

            SignatureRow(
                label = "Ota-ona imzosi",
                signed = parentSigned
            )
        }
    }
}

@Composable
private fun SignatureRow(
    label: String,
    signed: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium,
            color = TextSecondary
        )
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (signed) GradeMintBg else GradeCoralBg
        ) {
            Text(
                text = if (signed) "✓ Imzolangan" else "✗ Imzolanmagan",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (signed) GradeMintText else GradeCoralText,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

fun holidayAppliesToChild(
    targetClassesJson: String?,
    targetLevelsJson: String?,
    classId: Int?,
    classLevel: Int?
): Boolean {
    if (targetClassesJson.isNullOrBlank() && targetLevelsJson.isNullOrBlank()) return true
    if (!targetClassesJson.isNullOrBlank() && targetClassesJson != "[]" && targetClassesJson != "null") {
        val ids = targetClassesJson.trim('[', ']').split(",").mapNotNull { it.trim().toIntOrNull() }
        if (ids.isNotEmpty() && classId != null) return classId in ids
    }
    if (!targetLevelsJson.isNullOrBlank() && targetLevelsJson != "[]" && targetLevelsJson != "null") {
        val lvls = targetLevelsJson.trim('[', ']').split(",").mapNotNull { it.trim().toIntOrNull() }
        if (lvls.isNotEmpty() && classLevel != null) return classLevel in lvls
    }
    return true
}
