package uz.farzandim.parent.ui.screens.dynamics

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.farzandim.parent.data.local.entity.ParentGradeEntity
import uz.farzandim.parent.ui.components.GradeCommentBottomSheet
import uz.farzandim.parent.ui.components.GradeDetailBottomSheet
import uz.farzandim.parent.ui.components.gradeColors
import uz.farzandim.parent.ui.theme.*
import uz.farzandim.parent.ui.viewmodel.ParentViewModel
import uz.farzandim.parent.util.DiaryDateHelper
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

enum class QuarterFilter(val label: String) {
    ALL("Umumiy"),
    Q1("1-chorak"),
    Q2("2-chorak"),
    Q3("3-chorak"),
    Q4("4-chorak")
}

private data class SubjectDynamicsSummary(
    val subjectName: String,
    val average: Double,
    val gradeCount: Int,
    val teacherName: String?,
    val grades: List<ParentGradeEntity>
)

/**
 * Maket `S-Ozlash.dc.html` & `S-Fan.dc.html`:
 * O'zlashtirish overview (84x84 circular progress ring, chorak taqqoslash, pastdan yuqoriga fanlar ro'yxati)
 * hamda Fan tafsiloti (`O'rtacha`, `Baholar`, `Oxirgi 2 hafta` KPI, Canvas chiziqli grafik, bosiladigan baholar ro'yxati).
 */
@Composable
fun DynamicsScreen(
    viewModel: ParentViewModel,
    onBack: () -> Unit,
    initialSubject: String? = null,
    modifier: Modifier = Modifier
) {
    val grades by viewModel.grades.collectAsState()
    val activeChatMessages by viewModel.activeChatMessages.collectAsState()
    val commentsFeed by viewModel.comments.collectAsState()
    val currentUserId by viewModel.currentUserId.collectAsState()

    var selectedQuarter by remember { mutableStateOf(QuarterFilter.ALL) }
    var selectedSubject by remember(initialSubject) { mutableStateOf(initialSubject) }
    var detailGrade by remember { mutableStateOf<ParentGradeEntity?>(null) }
    var chatGrade by remember { mutableStateOf<ParentGradeEntity?>(null) }

    val commentedGradeIds = remember(commentsFeed) {
        commentsFeed.mapNotNull { it.gradeId }.toSet()
    }

    val masteryGrades = remember(grades) {
        grades.filter { g ->
            (g.gradeType == "MASTERY" || g.gradeType == "DAILY") &&
                ((g.numericValue ?: g.value.toDoubleOrNull())?.let { it in 1.0..5.0 } == true)
        }
    }

    val quarterGrades = remember(masteryGrades, selectedQuarter) {
        masteryGrades.filter { matchesQuarterDate(it.gradeDate, selectedQuarter) }
    }

    val previousQuarterAvg = remember(masteryGrades, selectedQuarter) {
        val prev = when (selectedQuarter) {
            QuarterFilter.Q2 -> QuarterFilter.Q1
            QuarterFilter.Q3 -> QuarterFilter.Q2
            QuarterFilter.Q4 -> QuarterFilter.Q3
            else -> null
        } ?: return@remember null
        val prevList = masteryGrades.filter { matchesQuarterDate(it.gradeDate, prev) }
        val nums = prevList.mapNotNull { it.numericValue ?: it.value.toDoubleOrNull() }
        if (nums.isEmpty()) null else prev.label to nums.average()
    }

    // Sorted ascending ("pastdan yuqoriga") so lowest subjects stand out at the top
    val subjectSummaries = remember(quarterGrades) {
        quarterGrades
            .groupBy { it.subjectName }
            .map { (subject, list) ->
                val nums = list.mapNotNull { it.numericValue ?: it.value.toDoubleOrNull() }
                SubjectDynamicsSummary(
                    subjectName = subject,
                    average = if (nums.isEmpty()) 0.0 else nums.average(),
                    gradeCount = nums.size,
                    teacherName = list.firstNotNullOfOrNull { it.teacherName },
                    grades = list.sortedBy { it.gradeDate }
                )
            }
            .sortedBy { it.average }
    }

    val overallAvg = remember(quarterGrades) {
        val nums = quarterGrades.mapNotNull { it.numericValue ?: it.value.toDoubleOrNull() }
        if (nums.isEmpty()) 0.0 else nums.average()
    }

    if (selectedSubject != null) {
        val navigateBackFromSubject = {
            if (initialSubject != null && selectedSubject == initialSubject) {
                onBack()
            } else {
                selectedSubject = null
            }
        }
        BackHandler(enabled = detailGrade == null && chatGrade == null) {
            navigateBackFromSubject()
        }
        val subjectGrades = remember(quarterGrades, selectedSubject, masteryGrades) {
            val inQuarter = quarterGrades.filter { it.subjectName.equals(selectedSubject, ignoreCase = true) }
            (inQuarter.ifEmpty {
                masteryGrades.filter { it.subjectName.equals(selectedSubject, ignoreCase = true) }
            }).sortedBy { it.gradeDate }
        }
        SubjectDetailView(
            subjectName = selectedSubject!!,
            quarterLabel = selectedQuarter.label,
            grades = subjectGrades,
            commentedGradeIds = commentedGradeIds,
            onBack = navigateBackFromSubject,
            onGradeClick = { grade ->
                detailGrade = grade
                viewModel.loadGradeChat(grade.id)
            },
            modifier = modifier
        )
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(AppBackground)
        ) {
            // Header + Segmented Quarter Selector (S-Ozlash.dc.html)
            Surface(color = CardBackground, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Orqaga", tint = Color(0xFF374151))
                        }
                        Text(
                            text = "O'zlashtirish",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Segmented tab row
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ChipNeutralBg,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            QuarterFilter.entries.forEach { q ->
                                val isSel = selectedQuarter == q
                                val hasData = q == QuarterFilter.ALL ||
                                    masteryGrades.any { matchesQuarterDate(it.gradeDate, q) }
                                val shortLabel = when (q) {
                                    QuarterFilter.ALL -> "Yil"
                                    QuarterFilter.Q1 -> "1-ch"
                                    QuarterFilter.Q2 -> "2-ch"
                                    QuarterFilter.Q3 -> "3-ch"
                                    QuarterFilter.Q4 -> "4-ch"
                                }
                                Surface(
                                    shape = RoundedCornerShape(9.dp),
                                    color = if (isSel) CardBackground else Color.Transparent,
                                    shadowElevation = if (isSel) 1.dp else 0.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(36.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .clickable { selectedQuarter = q }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = shortLabel,
                                            fontSize = 13.sp,
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                            color = when {
                                                isSel -> TextPrimary
                                                !hasData -> TextHint
                                                else -> TextSecondary
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = BorderLight)

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (subjectSummaries.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = CardBackground,
                            border = BorderStroke(1.dp, BorderLight),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Outlined.AutoGraph, null, tint = TextHint, modifier = Modifier.size(40.dp))
                                Text(
                                    text = "${selectedQuarter.label} uchun baholar hali yo'q",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = TextPrimary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    // Circular Score Ring Card
                    item {
                        OverallProgressRingCard(
                            average = overallAvg,
                            totalGrades = quarterGrades.size,
                            previousQuarterComparison = previousQuarterAvg
                        )
                    }

                    // Section Title
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Fanlar bo'yicha",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = "pastdan yuqoriga",
                                fontSize = 12.5.sp,
                                color = TextMuted
                            )
                        }
                    }

                    // Subjects Progress List
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = CardBackground,
                            border = BorderStroke(1.dp, BorderLight),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                subjectSummaries.forEachIndexed { idx, summary ->
                                    if (idx > 0) HorizontalDivider(color = BorderLight)
                                    SubjectProgressRow(
                                        summary = summary,
                                        onClick = { selectedSubject = summary.subjectName }
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = "Eng past fanlar tepada: e'tibor qayerga kerakligini birinchi ko'rasiz.",
                            fontSize = 12.5.sp,
                            color = TextSecondary
                        )
                    }
                }
                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }

    // Grade Detail Sheet from Subject Detail list
    val currentGrade = detailGrade
    if (currentGrade != null) {
        val gradeComments = remember(activeChatMessages, commentsFeed, currentGrade.id) {
            activeChatMessages.ifEmpty { commentsFeed.filter { it.gradeId == currentGrade.id } }
                .filter { it.gradeId == currentGrade.id }
        }
        GradeDetailBottomSheet(
            grade = currentGrade,
            topicName = null,
            allGrades = grades,
            gradeComments = gradeComments,
            currentUserId = currentUserId,
            onApproveGrade = { viewModel.approveGrade(it) },
            onOpenChat = {
                detailGrade = null
                viewModel.loadGradeChat(currentGrade.id)
                chatGrade = currentGrade
            },
            onOpenSubjectDynamics = { subj ->
                detailGrade = null
                selectedSubject = subj
            },
            onDismiss = {
                detailGrade = null
                viewModel.clearActiveChat()
            }
        )
    }

    val currentChat = chatGrade
    if (currentChat != null) {
        GradeCommentBottomSheet(
            grade = currentChat,
            comments = activeChatMessages,
            onSendComment = { text -> viewModel.createGradeComment(currentChat.id, text) },
            onDismiss = {
                chatGrade = null
                viewModel.clearActiveChat()
            }
        )
    }
}

@Composable
private fun OverallProgressRingCard(
    average: Double,
    totalGrades: Int,
    previousQuarterComparison: Pair<String, Double>?
) {
    val (trackColor, strokeColor, verdict) = when {
        average >= 4.5 -> Triple(GradeMintBg, GradeMintText, "A'lo")
        average >= 3.5 -> Triple(GradeSkyBg, GradeSkyText, "Yaxshi")
        average >= 2.5 -> Triple(GradeAmberBg, GradeAmberText, "Qoniqarli")
        else -> Triple(GradeCoralBg, GradeCoralText, "E'tibor kerak")
    }
    val avgFormatted = String.format(Locale.US, "%.1f", average)
    val sweepAngle = ((average / 5.0).coerceIn(0.0, 1.0) * 360.0).toFloat()

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CardBackground,
        border = BorderStroke(1.dp, BorderLight),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier.size(84.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokePx = 10.dp.toPx()
                    val inset = strokePx / 2f
                    val arcSize = Size(size.width - strokePx, size.height - strokePx)
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokePx)
                    )
                    drawArc(
                        color = strokeColor,
                        startAngle = -90f,
                        sweepAngle = sweepAngle,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }
                Text(
                    text = avgFormatted,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = verdict,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                if (previousQuarterComparison != null) {
                    val delta = average - previousQuarterComparison.second
                    val sign = if (delta >= 0) "+" else ""
                    val deltaStr = "$sign${String.format(Locale.US, "%.1f", delta)}"
                    val word = if (delta >= 0) "yuqori" else "past"
                    Text(
                        text = "${previousQuarterComparison.first}dan $deltaStr $word · $totalGrades ta baho",
                        fontSize = 13.sp,
                        color = TextSecondary
                    )
                } else {
                    Text(
                        text = "$totalGrades ta baho asosida hisoblangan",
                        fontSize = 13.sp,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun SubjectProgressRow(
    summary: SubjectDynamicsSummary,
    onClick: () -> Unit
) {
    val avgStr = String.format(Locale.US, "%.1f", summary.average)
    val (bg, fg) = gradeColors(avgStr, "MASTERY")
    val fraction = (summary.average / 5.0).toFloat().coerceIn(0f, 1f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = summary.subjectName,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(108.dp)
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(DividerSoft)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraction)
                    .clip(RoundedCornerShape(4.dp))
                    .background(fg)
            )
        }

        Box(
            modifier = Modifier
                .width(40.dp)
                .height(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(bg),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = avgStr,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = fg
            )
        }
    }
}

@Composable
private fun SubjectDetailView(
    subjectName: String,
    quarterLabel: String,
    grades: List<ParentGradeEntity>,
    commentedGradeIds: Set<Int>,
    onBack: () -> Unit,
    onGradeClick: (ParentGradeEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val teacherName = remember(grades) {
        grades.firstNotNullOfOrNull { it.teacherName }
    }
    val numericValues = remember(grades) {
        grades.mapNotNull { it.numericValue ?: it.value.toDoubleOrNull() }.filter { it in 1.0..5.0 }
    }
    val avg = if (numericValues.isEmpty()) 0.0 else numericValues.average()
    val avgStr = String.format(Locale.US, "%.1f", avg)
    val (_, avgColor) = gradeColors(avgStr, "MASTERY")

    // Last 2 weeks delta vs overall earlier grades
    val twoWeekDelta = remember(grades) {
        if (grades.size < 2) return@remember null
        val cutoff = Calendar.getInstance().apply { add(Calendar.DAY_OF_MONTH, -14) }
        val cutoffIso = DiaryDateHelper.toIsoDateStr(cutoff)
        val recent = grades.filter { it.gradeDate.take(10) >= cutoffIso }
            .mapNotNull { it.numericValue ?: it.value.toDoubleOrNull() }
        val earlier = grades.filter { it.gradeDate.take(10) < cutoffIso }
            .mapNotNull { it.numericValue ?: it.value.toDoubleOrNull() }
        if (recent.isNotEmpty() && earlier.isNotEmpty()) {
            recent.average() - earlier.average()
        } else null
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppBackground)
    ) {
        // Header (S-Fan.dc.html)
        Surface(color = CardBackground, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Orqaga", tint = Color(0xFF374151))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = subjectName,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val subLine = listOfNotNull(
                            teacherName?.takeIf { it.isNotBlank() },
                            quarterLabel
                        ).joinToString(" · ")
                        Text(text = subLine, fontSize = 12.sp, color = TextMuted)
                    }
                }
                HorizontalDivider(color = BorderLight)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 3 KPI Cards
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SubjectKpiCard(
                        value = if (numericValues.isEmpty()) "—" else avgStr,
                        label = "O'rtacha",
                        valueColor = avgColor,
                        modifier = Modifier.weight(1f)
                    )
                    SubjectKpiCard(
                        value = numericValues.size.toString(),
                        label = "Baholar",
                        valueColor = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    val deltaText = when {
                        twoWeekDelta == null -> "—"
                        twoWeekDelta >= 0 -> "+${String.format(Locale.US, "%.1f", twoWeekDelta)}"
                        else -> String.format(Locale.US, "%.1f", twoWeekDelta)
                    }
                    val deltaColor = when {
                        twoWeekDelta == null -> TextMuted
                        twoWeekDelta >= 0 -> GradeMintText
                        else -> WarningOrange
                    }
                    SubjectKpiCard(
                        value = deltaText,
                        label = "Oxirgi 2 hafta",
                        valueColor = deltaColor,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Line Chart Card
            if (grades.isNotEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CardBackground,
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Dinamika",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            SubjectLineChart(
                                grades = grades,
                                average = avg
                            )
                        }
                    }
                }
            }

            // Tappable Grade History List
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CardBackground,
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        val newestFirst = grades.sortedByDescending { it.gradeDate }
                        newestFirst.forEachIndexed { idx, g ->
                            if (idx > 0) HorizontalDivider(color = BorderLight)
                            val (gBg, gFg) = gradeColors(g.value, g.gradeType)
                            val hasComment = g.id in commentedGradeIds
                            val meta = listOfNotNull(
                                g.gradeDate.take(10),
                                if (hasComment) "izoh bor" else null,
                                when (g.gradeCategory?.uppercase()) {
                                    "QUARTERLY_EXAM" -> "choraklik"
                                    "TEST" -> "nazorat"
                                    else -> null
                                }
                            ).joinToString(" · ")

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onGradeClick(g) }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    val rowTitle = when (g.gradeCategory.uppercase()) {
                                        "QUARTERLY_EXAM" -> "Choraklik nazorat"
                                        "TEST" -> "Nazorat ishi"
                                        "MIDTERM" -> "Oraliq nazorat"
                                        else -> subjectName
                                    }
                                    Text(
                                        text = rowTitle,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = meta,
                                        fontSize = 12.5.sp,
                                        color = TextMuted
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(gBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = g.value,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = gFg
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun SubjectKpiCard(
    value: String,
    label: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CardBackground,
        border = BorderStroke(1.dp, BorderLight),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(text = value, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = valueColor)
            Text(text = label, fontSize = 12.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun SubjectLineChart(
    grades: List<ParentGradeEntity>,
    average: Double
) {
    val pts = remember(grades) {
        grades.mapNotNull { g ->
            val v = g.numericValue ?: g.value.toDoubleOrNull()
            if (v != null && v in 1.0..5.0) g.gradeDate.take(10) to v else null
        }.takeLast(14)
    }
    if (pts.isEmpty()) return

    val shortDateFmt = remember { SimpleDateFormat("d-MMM", Locale("uz")) }
    val isoFmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val formatShortDate: (String) -> String = { iso ->
        try {
            isoFmt.parse(iso)?.let { shortDateFmt.format(it) } ?: iso
        } catch (_: Exception) {
            iso
        }
    }

    val firstDateLabel = formatShortDate(pts.first().first)
    val midDateLabel = if (pts.size >= 3) formatShortDate(pts[pts.size / 2].first) else ""
    val lastDateLabel = if (pts.size >= 2) formatShortDate(pts.last().first) else ""

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(150.dp)
    ) {
        val leftPad = 24.dp.toPx()
        val rightPad = 12.dp.toPx()
        val topPad = 14.dp.toPx()
        val bottomPad = 32.dp.toPx()
        val plotW = size.width - leftPad - rightPad
        val plotH = size.height - topPad - bottomPad

        val yForGrade: (Double) -> Float = { g ->
            val norm = ((g - 2.0) / 3.0).coerceIn(0.0, 1.0).toFloat()
            topPad + plotH * (1f - norm)
        }

        val labelPaint = android.graphics.Paint().apply {
            color = android.graphics.Color.parseColor("#6B7280")
            textSize = 11.sp.toPx()
            isAntiAlias = true
            textAlign = android.graphics.Paint.Align.RIGHT
        }

        // Horizontal gridlines & Y labels (5, 4, 3, 2)
        listOf(5.0, 4.0, 3.0, 2.0).forEach { level ->
            val y = yForGrade(level)
            drawLine(
                color = DividerSoft,
                start = Offset(leftPad, y),
                end = Offset(size.width - rightPad, y),
                strokeWidth = 1.dp.toPx()
            )
            drawContext.canvas.nativeCanvas.drawText(
                level.toInt().toString(),
                leftPad - 8.dp.toPx(),
                y + 4.dp.toPx(),
                labelPaint
            )
        }

        // Dashed average reference line
        val avgY = yForGrade(average)
        drawLine(
            color = TextHint,
            start = Offset(leftPad, avgY),
            end = Offset(size.width - rightPad, avgY),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
        )
        val avgPaint = android.graphics.Paint().apply {
            color = android.graphics.Color.parseColor("#4B5563")
            textSize = 10.5.sp.toPx()
            isAntiAlias = true
            textAlign = android.graphics.Paint.Align.RIGHT
        }
        drawContext.canvas.nativeCanvas.drawText(
            "o'rtacha ${String.format(Locale.US, "%.1f", average)}",
            size.width - rightPad,
            (avgY + 14.dp.toPx()).coerceAtMost(topPad + plotH - 2.dp.toPx()),
            avgPaint
        )

        // Points & polyline
        val coords = pts.mapIndexed { idx, (_, value) ->
            val x = if (pts.size == 1) leftPad + plotW / 2f
            else leftPad + 8.dp.toPx() + (plotW - 16.dp.toPx()) * (idx.toFloat() / (pts.size - 1))
            Offset(x, yForGrade(value))
        }

        if (coords.size >= 2) {
            val path = Path().apply {
                moveTo(coords.first().x, coords.first().y)
                for (i in 1 until coords.size) lineTo(coords[i].x, coords[i].y)
            }
            drawPath(
                path = path,
                color = IndigoPrimary,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        coords.forEachIndexed { idx, pt ->
            val isLast = idx == coords.lastIndex
            if (isLast) {
                drawCircle(color = IndigoPrimary, radius = 5.dp.toPx(), center = pt)
            } else {
                drawCircle(color = CardBackground, radius = 4.dp.toPx(), center = pt)
                drawCircle(
                    color = IndigoPrimary,
                    radius = 4.dp.toPx(),
                    center = pt,
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }

        // X-axis date labels
        val xPaint = android.graphics.Paint().apply {
            color = android.graphics.Color.parseColor("#6B7280")
            textSize = 10.5.sp.toPx()
            isAntiAlias = true
            textAlign = android.graphics.Paint.Align.CENTER
        }
        val labelY = size.height - 6.dp.toPx()
        if (coords.isNotEmpty()) {
            drawContext.canvas.nativeCanvas.drawText(firstDateLabel, coords.first().x.coerceAtLeast(leftPad + 16.dp.toPx()), labelY, xPaint)
        }
        if (midDateLabel.isNotEmpty() && coords.size >= 3) {
            drawContext.canvas.nativeCanvas.drawText(midDateLabel, coords[coords.size / 2].x, labelY, xPaint)
        }
        if (lastDateLabel.isNotEmpty() && coords.size >= 2) {
            drawContext.canvas.nativeCanvas.drawText(lastDateLabel, coords.last().x.coerceAtMost(size.width - rightPad - 16.dp.toPx()), labelY, xPaint)
        }
    }
}

fun matchesQuarterDate(gradeDate: String?, quarter: QuarterFilter): Boolean {
    if (quarter == QuarterFilter.ALL) return true
    if (gradeDate.isNullOrBlank() || gradeDate.length < 10) return false
    val mmdd = gradeDate.substring(5, 10)
    return when (quarter) {
        QuarterFilter.Q1 -> mmdd in "09-01".."11-04"
        QuarterFilter.Q2 -> mmdd in "11-05".."12-31"
        QuarterFilter.Q3 -> mmdd in "01-01".."03-20"
        QuarterFilter.Q4 -> mmdd in "03-21".."06-30"
        QuarterFilter.ALL -> true
    }
}
