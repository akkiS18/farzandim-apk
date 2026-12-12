package uz.farzandim.parent.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.farzandim.parent.data.local.entity.ParentGradeEntity
import uz.farzandim.parent.data.model.CommentItemDto
import uz.farzandim.parent.ui.theme.*
import uz.farzandim.parent.util.DiaryDateHelper
import java.util.Calendar
import java.util.Locale

private fun gradeCategoryLabel(category: String?): String = when (category?.uppercase()) {
    "QUARTERLY_EXAM" -> "Choraklik nazorat"
    "TEST" -> "Nazorat ishi"
    "MIDTERM" -> "Oraliq nazorat"
    else -> "Kunlik baho"
}

private fun initialsFromName(name: String?): String {
    val parts = name.orEmpty().trim().split(" ").filter { it.isNotBlank() }
    return when {
        parts.size >= 2 -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
        parts.isNotEmpty() -> parts[0].take(2).uppercase()
        else -> "O'"
    }
}

/**
 * Maket 3.4 "Baho tafsiloti" (`K-Baho.dc.html`):
 * 64x64 baho, fan va mavzu, o'qituvchi izohi, 3 talik statistika (Xulq, Davomat, O'rtacha),
 * oxirgi baholar lentasi ("Hammasi" -> S-Fan), "Javob yozish" va "Ko'rdim" tugmalari.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GradeDetailBottomSheet(
    grade: ParentGradeEntity,
    topicName: String? = null,
    behaviorGrade: ParentGradeEntity? = null,
    attendanceGrade: ParentGradeEntity? = null,
    allGrades: List<ParentGradeEntity>,
    gradeComments: List<CommentItemDto>,
    currentUserId: Int? = null,
    onApproveGrade: (Int) -> Unit,
    onOpenChat: () -> Unit,
    onOpenSubjectDynamics: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val (bg, fg) = gradeColors(grade.value, grade.gradeType)
    val subjectGrades = remember(allGrades, grade.subjectName) {
        allGrades.filter {
            (it.gradeType == "MASTERY" || it.gradeType == "DAILY") &&
                it.subjectName.equals(grade.subjectName, ignoreCase = true)
        }.sortedBy { it.gradeDate }
    }
    val subjectAvg = remember(subjectGrades) {
        val nums = subjectGrades.mapNotNull { it.numericValue ?: it.value.toDoubleOrNull() }
            .filter { it in 1.0..5.0 }
        if (nums.isEmpty()) "—" else String.format(Locale.US, "%.1f", nums.average())
    }
    val recentFive = remember(subjectGrades) { subjectGrades.takeLast(5) }
    val latestComment = remember(gradeComments) {
        gradeComments.maxByOrNull { it.createdAt ?: "" }
    }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CardBackground,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(36.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(BorderMedium)
                    .align(Alignment.CenterHorizontally)
            )

            // Header: 64x64 grade square + Subject + Topic/Date + Close
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(bg),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = grade.value,
                        fontSize = if (grade.value.length > 1) 20.sp else 30.sp,
                        fontWeight = FontWeight.Bold,
                        color = fg
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = grade.subjectName,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitleLine = listOfNotNull(
                        topicName?.takeIf { it.isNotBlank() && it != "Dars mashg'uloti" },
                        grade.lessonNumber?.takeIf { it > 0 }?.let { "$it-dars" }
                    ).joinToString(" · ")
                    if (subtitleLine.isNotEmpty()) {
                        Text(
                            text = subtitleLine,
                            fontSize = 14.sp,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    val dateFormatted = DiaryDateHelper.formatDayLabel(DiaryDateHelper.parseIsoDate(grade.gradeDate))
                    Text(
                        text = "$dateFormatted · ${gradeCategoryLabel(grade.gradeCategory)}",
                        fontSize = 12.5.sp,
                        color = TextMuted
                    )
                }

                IconButton(onClick = onDismiss, modifier = Modifier.size(44.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Yopish", tint = TextSecondary)
                }
            }

            // Comment callout (when comments exist)
            if (latestComment != null) {
                val isParentComment = latestComment.isFromParent(currentUserId)
                val calloutBg = if (isParentComment) IndigoContainer else WarningOrangeBg
                val calloutAccent = if (isParentComment) IndigoDark else WarningOrange
                val calloutHeading = if (isParentComment) "Sizning izohingiz" else "O'qituvchi izohi"
                val defaultAuthor = if (isParentComment) "Siz" else grade.teacherName
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = calloutBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ChatBubbleOutline,
                                contentDescription = null,
                                tint = calloutAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = calloutHeading,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = calloutAccent
                            )
                        }
                        Text(
                            text = latestComment.content,
                            fontSize = 14.sp,
                            color = Color(0xFF374151)
                        )
                        val meta = listOfNotNull(
                            latestComment.authorName?.takeIf { it.isNotBlank() } ?: defaultAuthor,
                            latestComment.createdAt?.takeIf { it.length >= 16 }?.substring(11, 16)
                        ).joinToString(" · ")
                        if (meta.isNotEmpty()) {
                            Text(text = meta, fontSize = 12.5.sp, color = TextSecondary)
                        }
                    }
                }
            }

            // 3-column summary (Xulq | Davomat | O'rtacha)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val behaviorText = when (behaviorGrade?.value) {
                    "0" -> "0 · yomon"
                    "1" -> "1 · o'rtacha"
                    "2" -> "2 · yaxshi"
                    null -> "—"
                    else -> behaviorGrade.value
                }
                val (attText, attColor) = when (attendanceGrade?.value?.lowercase()) {
                    "+" -> "Keldi" to GradeMint
                    "k" -> "Kechikdi" to WarningOrange
                    "-" -> "Kelmadi" to DangerRed
                    "sb" -> "Sababli" to TextSecondary
                    else -> "Keldi" to GradeMint
                }
                StatMiniCard("Xulq", behaviorText, TextPrimary, Modifier.weight(1f))
                StatMiniCard("Davomat", attText, attColor, Modifier.weight(1f))
                StatMiniCard("O'rtacha", subjectAvg, GradeSky, Modifier.weight(1f))
            }

            // Last 5 grades in subject
            if (recentFive.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${grade.subjectName} — oxirgi baholar",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF374151)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        recentFive.forEach { g ->
                            val (gBg, gFg) = gradeColors(g.value, g.gradeType)
                            val isCurrent = g.id == grade.id
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .then(
                                        if (isCurrent) {
                                            Modifier
                                                .border(2.dp, IndigoPrimary, RoundedCornerShape(10.dp))
                                                .padding(2.dp)
                                        } else Modifier
                                    )
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(gBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = g.value,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = gFg
                                )
                            }
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        Text(
                            text = "Hammasi",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = IndigoPrimary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    onDismiss()
                                    onOpenSubjectDynamics(grade.subjectName)
                                }
                                .padding(horizontal = 6.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // Bottom Actions: Javob yozish + Ko'rdim
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenChat,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BorderMedium),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Javob yozish", fontSize = 15.sp, fontWeight = FontWeight.Medium)
                }

                if (!grade.approvedByParent) {
                    Button(
                        onClick = {
                            onApproveGrade(grade.id)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Ko'rdim", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Color.White)
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = GradeMintBg,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Check, null, tint = GradeMintText, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Ko'rildi", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = GradeMintText)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatMiniCard(label: String, value: String, valueColor: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = CardBackground,
        border = BorderStroke(1.dp, BorderLight),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(text = label, fontSize = 12.sp, color = TextMuted)
            Text(
                text = value,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Maket 3.5 "Dars tafsiloti" (`K-Dars.dc.html`):
 * Baho hali qo'yilmagan dars bosilganda ochiladi.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LessonDetailBottomSheet(
    row: DiaryRowData,
    room: String? = null,
    endTime: String? = null,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CardBackground,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(36.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(BorderMedium)
                    .align(Alignment.CenterHorizontally)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(IndigoContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.MenuBook, contentDescription = null, tint = IndigoPrimary, modifier = Modifier.size(26.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = row.subjectName,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    val timePart = listOfNotNull(
                        "${row.lessonNumber}-dars",
                        row.startTime?.take(5)?.takeIf { it.isNotBlank() }?.let { st ->
                            val et = endTime?.take(5)?.takeIf { it.isNotBlank() }
                            if (et != null) "$st–$et" else st
                        },
                        room?.takeIf { it.isNotBlank() }?.let { "$it-xona" }
                    ).joinToString(" · ")
                    Text(text = timePart, fontSize = 14.sp, color = TextSecondary)
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(44.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Yopish", tint = TextSecondary)
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CardBackground,
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    val topicText = row.topicName?.trim()?.takeIf { it.isNotEmpty() && it != "Dars mashg'uloti" }
                        ?: "Kiritilmagan"
                    val hwText = row.homework?.trim()?.takeIf { it.isNotEmpty() } ?: "Berilmagan"
                    val gradeText = row.masteryGrade?.value ?: "Hali qo'yilmagan"

                    KeyValueDetailRow("Mavzu", topicText, FontWeight.Medium)
                    HorizontalDivider(color = BorderLight)
                    KeyValueDetailRow("Uyga vazifa", hwText, FontWeight.Normal)
                    HorizontalDivider(color = BorderLight)
                    KeyValueDetailRow("Baho", gradeText, FontWeight.Normal, TextSecondary)
                }
            }

            if (!row.teacherName.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AppBackground,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(IndigoPill),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = initialsFromName(row.teacherName),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = IndigoDark
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = row.teacherName, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
                            Text(text = "Fan o'qituvchisi", fontSize = 12.5.sp, color = TextSecondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KeyValueDetailRow(
    label: String,
    value: String,
    valueWeight: FontWeight,
    valueColor: Color = TextPrimary
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            color = TextMuted,
            modifier = Modifier.width(96.dp)
        )
        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = valueWeight,
            color = valueColor,
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * Maket 3.6 "Hammasi ko'rildi · tasdiq" (`K-Tasdiq.dc.html`).
 */
@Composable
fun ApproveDayConfirmDialog(
    unapprovedGrades: List<ParentGradeEntity>,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardBackground,
        shape = RoundedCornerShape(24.dp),
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(IndigoContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.DoneAll, null, tint = IndigoPrimary, modifier = Modifier.size(24.dp))
            }
        },
        title = {
            Text(
                text = "${unapprovedGrades.size} ta bahoni tasdiqlaysizmi?",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "O'qituvchilar siz baholarni ko'rganingizni bilishadi.",
                    fontSize = 14.sp,
                    color = TextSecondary
                )
                unapprovedGrades.take(3).chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { g ->
                            val (gBg, gFg) = gradeColors(g.value, g.gradeType)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = CardBackground,
                                border = BorderStroke(1.dp, BorderLight),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(gBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(g.value, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = gFg)
                                    }
                                    Text(
                                        text = g.subjectName,
                                        fontSize = 13.sp,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Bekor qilish", color = Color(0xFF374151), fontWeight = FontWeight.Medium)
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary)
            ) {
                Text("Ha, ko'rdim", color = Color.White, fontWeight = FontWeight.Medium)
            }
        }
    )
}

/**
 * Maket 3.7 "Belgilar izohi" (`K-Legenda.dc.html`).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiaryLegendBottomSheet(onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CardBackground,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(36.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(BorderMedium)
                    .align(Alignment.CenterHorizontally)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Belgilar nimani bildiradi",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(44.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Yopish", tint = TextSecondary)
                }
            }

            Text("BAHOLAR", fontSize = 12.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.6.sp, color = TextMuted)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    LegendGradeItem("5", "A'lo", GradeMintBg, GradeMintText, Modifier.weight(1f))
                    LegendGradeItem("4", "Yaxshi", GradeSkyBg, GradeSkyText, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    LegendGradeItem("3", "Qoniqarli", GradeAmberBg, GradeAmberText, Modifier.weight(1f))
                    LegendGradeItem("2", "Qoniqarsiz", GradeCoralBg, GradeCoralText, Modifier.weight(1f))
                }
            }

            Text(
                text = "HOLATLAR",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.6.sp,
                color = TextMuted,
                modifier = Modifier.padding(top = 4.dp)
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GradeSquare(value = "4", isNew = true, isSeen = false, size = 34.dp)
                    Text("Yangi — siz hali ko'rmagansiz", fontSize = 14.sp, color = TextPrimary)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GradeSquare(value = "4", isNew = false, isSeen = true, size = 34.dp)
                    Text("Siz \"Ko'rdim\" bosgansiz", fontSize = 14.sp, color = TextPrimary)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LegendPill("Izoh bor", WarningOrangeBg, WarningOrange)
                    Text("O'qituvchi izoh qoldirgan", fontSize = 14.sp, color = TextPrimary)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LegendPill("Kechikdi", WarningOrangeBg, WarningOrange)
                    Text("Davomat: kechikdi · Kelmadi · Sababli", fontSize = 14.sp, color = TextPrimary)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LegendPill("Xulq: 0–2", ChipNeutralBg, Color(0xFF374151))
                    Text("0 — yomon, 1 — o'rtacha, 2 — yaxshi", fontSize = 14.sp, color = TextPrimary)
                }
            }
        }
    }
}

@Composable
private fun LegendGradeItem(num: String, label: String, bg: Color, fg: Color, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(bg),
            contentAlignment = Alignment.Center
        ) {
            Text(num, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = fg)
        }
        Text(label, fontSize = 14.sp, color = TextPrimary)
    }
}

@Composable
private fun LegendPill(text: String, bg: Color, fg: Color) {
    Text(
        text = text,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        color = fg,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    )
}

/**
 * Maket 3.3 "Sana tanlash" (`K-Kalendar.dc.html`):
 * Oylik kalendar + kunlik o'rtacha baho nuqtalari.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiaryCalendarBottomSheet(
    initialIsoDate: String,
    grades: List<ParentGradeEntity>,
    onSelectDate: (Calendar) -> Unit,
    onDismiss: () -> Unit
) {
    var displayedMonth by remember {
        mutableStateOf(
            DiaryDateHelper.parseIsoDate(initialIsoDate).apply {
                set(Calendar.DAY_OF_MONTH, 1)
            }
        )
    }
    var selectedCal by remember { mutableStateOf(DiaryDateHelper.parseIsoDate(initialIsoDate)) }
    val selectedIso = DiaryDateHelper.toIsoDateStr(selectedCal)

    // Group daily mastery averages by YYYY-MM-DD
    val dayAvgDotColors = remember(grades) {
        grades
            .filter {
                (it.gradeType == "MASTERY" || it.gradeType == "DAILY") &&
                    (it.numericValue != null || it.value.toDoubleOrNull() != null)
            }
            .groupBy { it.gradeDate.take(10) }
            .mapValues { (_, list) ->
                val nums = list.mapNotNull { it.numericValue ?: it.value.toDoubleOrNull() }
                val avg = if (nums.isEmpty()) 0.0 else nums.average()
                when {
                    avg >= 4.5 -> GradeMint
                    avg >= 3.5 -> GradeSky
                    avg > 0.0 -> GradeAmber
                    else -> Color.Transparent
                }
            }
    }

    val monthTitle = remember(displayedMonth) {
        val fmt = java.text.SimpleDateFormat("LLLL yyyy", Locale("uz"))
        fmt.format(displayedMonth.time).replaceFirstChar { it.uppercaseChar() }
    }

    val dayCells = remember(displayedMonth) {
        val firstDay = displayedMonth.clone() as Calendar
        firstDay.set(Calendar.DAY_OF_MONTH, 1)
        val firstDow = ((firstDay.get(Calendar.DAY_OF_WEEK) + 5) % 7) // 0=Du .. 6=Ya
        val daysInMonth = firstDay.getActualMaximum(Calendar.DAY_OF_MONTH)
        val totalCells = ((firstDow + daysInMonth + 6) / 7) * 7
        List(totalCells) { idx ->
            val dayNum = idx - firstDow + 1
            if (dayNum in 1..daysInMonth) {
                (firstDay.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, dayNum) }
            } else null
        }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CardBackground,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(36.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(BorderMedium)
                    .align(Alignment.CenterHorizontally)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = monthTitle,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        displayedMonth = (displayedMonth.clone() as Calendar).apply { add(Calendar.MONTH, -1) }
                    },
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Oldingi oy", tint = Color(0xFF374151))
                }
                IconButton(
                    onClick = {
                        displayedMonth = (displayedMonth.clone() as Calendar).apply { add(Calendar.MONTH, 1) }
                    },
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Keyingi oy", tint = Color(0xFF374151))
                }
            }

            // Weekday headers
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("Du", "Se", "Ch", "Pa", "Ju", "Sh", "Ya").forEach { d ->
                    Text(
                        text = d,
                        fontSize = 12.sp,
                        color = TextMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Calendar Grid
            dayCells.chunked(7).forEach { week ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    week.forEach { cal ->
                        if (cal == null) {
                            Spacer(modifier = Modifier.weight(1f).height(44.dp))
                        } else {
                            val iso = DiaryDateHelper.toIsoDateStr(cal)
                            val isSel = iso == selectedIso
                            val isSunday = cal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY
                            val dotColor = dayAvgDotColors[iso] ?: Color.Transparent

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSel) IndigoPrimary else Color.Transparent)
                                    .clickable { selectedCal = cal },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = cal.get(Calendar.DAY_OF_MONTH).toString(),
                                    fontSize = 14.sp,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                    color = when {
                                        isSel -> Color.White
                                        isSunday -> TextHint
                                        else -> TextPrimary
                                    }
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                isSel && dotColor != Color.Transparent -> Color.White
                                                else -> dotColor
                                            }
                                        )
                                )
                            }
                        }
                    }
                }
            }

            // Legend row
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                CalendarLegendDot(GradeMint, "O'rtacha 4.5+")
                CalendarLegendDot(GradeSky, "3.5–4.4")
                CalendarLegendDot(GradeAmber, "3.4 va past")
            }

            val selectedLabel = remember(selectedCal) {
                val fmt = java.text.SimpleDateFormat("d-MMMM", Locale("uz"))
                "${fmt.format(selectedCal.time)}ni ochish"
            }

            Button(
                onClick = {
                    onSelectDate(selectedCal)
                    onDismiss()
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(selectedLabel, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = Color.White)
            }
        }
    }
}

@Composable
private fun CalendarLegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(text = label, fontSize = 12.5.sp, color = TextSecondary)
    }
}
