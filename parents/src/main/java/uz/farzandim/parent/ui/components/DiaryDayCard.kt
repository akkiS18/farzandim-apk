package uz.farzandim.parent.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.farzandim.parent.data.local.entity.ParentGradeEntity
import uz.farzandim.parent.ui.theme.*

data class DiaryRowData(
    val lessonNumber: Int,
    val subjectName: String,
    val teacherName: String?,
    val homework: String? = null,
    val topicName: String? = null,
    val masteryGrade: ParentGradeEntity? = null,
    val behaviorGrade: ParentGradeEntity? = null,
    val attendanceGrade: ParentGradeEntity? = null,
    val startTime: String? = null
)

/**
 * Maket `Kundalik.dc.html` ga mos kundalik darslar kartasi:
 * tepasida sana va "Hammasini ko'rdim" pill, ichida chiziq bilan ajratilgan dars qatorlari,
 * izohli qatorda iliq `#FFFBF5` fon, yangi baholarda ko'k halqa va ko'rilganida yashil belgi.
 */
@Composable
fun DiaryDayCard(
    dayLabel: String,
    isHoliday: Boolean = false,
    holidayTitle: String? = null,
    rows: List<DiaryRowData>,
    isApprovingAll: Boolean = false,
    onApproveAll: () -> Unit = {},
    onApproveGrade: (Int) -> Unit = {},
    onGradeClick: (DiaryRowData) -> Unit = {},
    commentedGradeIds: Set<Int> = emptySet(),
    parentCommentedGradeIds: Set<Int> = emptySet(),
    onLessonClick: ((DiaryRowData) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val unapprovedGrades = rows.mapNotNull { it.masteryGrade }.filter { !it.approvedByParent }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Section Header: Sana + "Hammasini ko'rdim"
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = dayLabel,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (unapprovedGrades.isNotEmpty() && !isHoliday) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = IndigoContainer,
                    modifier = Modifier
                        .heightIn(min = 36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = !isApprovingAll, onClick = onApproveAll)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isApprovingAll) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = IndigoDark
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.DoneAll,
                                contentDescription = null,
                                tint = IndigoDark,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = "Hammasini ko'rdim",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = IndigoDark
                        )
                    }
                }
            }
        }

        if (isHoliday) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = GradeAmberBg,
                border = BorderStroke(1.dp, GradeAmber.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = holidayTitle ?: "Dam olish kuni",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = GradeAmberText
                    )
                }
            }
        } else if (rows.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CardBackground,
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    rows.forEachIndexed { index, row ->
                        if (index > 0) {
                            HorizontalDivider(color = BorderLight, thickness = 1.dp)
                        }
                        val mastery = row.masteryGrade
                        val hasTeacherComment = mastery?.id != null && mastery.id in commentedGradeIds
                        val hasParentComment = mastery?.id != null && mastery.id in parentCommentedGradeIds
                        DiaryLessonItem(
                            row = row,
                            hasComment = hasTeacherComment,
                            hasParentComment = hasParentComment,
                            onClick = {
                                if (mastery != null) {
                                    onGradeClick(row)
                                } else {
                                    onLessonClick?.invoke(row)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DiaryLessonItem(
    row: DiaryRowData,
    hasComment: Boolean,
    hasParentComment: Boolean = false,
    onClick: () -> Unit
) {
    val rowBg = if (hasComment) Color(0xFFFFFBF5) else Color.Transparent
    val mastery = row.masteryGrade
    val attendanceTag = when (row.attendanceGrade?.value?.lowercase()) {
        "k" -> "Kechikdi" to (WarningOrangeBg to WarningOrange)
        "-" -> "Kelmadi" to (Color(0xFFFFEAE9) to DangerRed)
        "sb" -> "Sababli" to (ChipNeutralBg to Color(0xFF374151))
        else -> null
    }
    val behaviorValue = row.behaviorGrade?.value?.takeIf { it.isNotBlank() && it != "2" }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(rowBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        // Lesson number + start time
        Column(
            modifier = Modifier.width(44.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = row.lessonNumber.toString(),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF374151)
            )
            val timeStr = row.startTime?.take(5)?.takeIf { it.isNotBlank() }
            if (timeStr != null) {
                Text(
                    text = timeStr,
                    fontSize = 12.sp,
                    color = TextMuted
                )
            }
        }

        // Subject, topic, homework, status pills
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = row.subjectName,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            val cleanTopic = row.topicName?.trim()?.takeIf { it.isNotBlank() && it != "Dars mashg'uloti" }
            if (cleanTopic != null) {
                Text(
                    text = cleanTopic,
                    fontSize = 13.sp,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!row.homework.isNullOrBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Description,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Uyga: ${row.homework}",
                        fontSize = 12.5.sp,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (hasComment || hasParentComment || attendanceTag != null || behaviorValue != null) {
                Row(
                    modifier = Modifier.padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (hasComment) {
                        StatusChip(text = "O'qituvchi izohi", bg = WarningOrangeBg, fg = WarningOrange)
                    } else if (hasParentComment) {
                        StatusChip(text = "Sizning izohingiz", bg = IndigoContainer, fg = IndigoDark)
                    }
                    if (attendanceTag != null) {
                        StatusChip(
                            text = attendanceTag.first,
                            bg = attendanceTag.second.first,
                            fg = attendanceTag.second.second
                        )
                    }
                    if (behaviorValue != null) {
                        StatusChip(
                            text = "Xulq: $behaviorValue",
                            bg = ChipNeutralBg,
                            fg = Color(0xFF374151)
                        )
                    }
                }
            }
        }

        // Right Grade Square
        if (mastery != null) {
            GradeSquare(
                value = mastery.value,
                gradeType = mastery.gradeType,
                isNew = !mastery.approvedByParent,
                isSeen = mastery.approvedByParent,
                size = 40.dp
            )
        } else {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(AppBackground),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "—",
                    fontSize = 15.sp,
                    color = TextHint
                )
            }
        }
    }
}

@Composable
private fun StatusChip(text: String, bg: Color, fg: Color) {
    Text(
        text = text,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        color = fg,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    )
}

/**
 * Maketdagi 40x40 (yoki 32x32 / 34x34) baho kvadrati.
 * [isNew] = true bo'lganda ko'k halqa bilan o'raladi; [isSeen] = true bo'lganda burchagida yashil "✓" doirachasi chiqadi.
 */
@Composable
fun GradeSquare(
    value: String,
    gradeType: String = "MASTERY",
    isNew: Boolean = false,
    isSeen: Boolean = false,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier
) {
    val (bg, fg) = gradeColors(value, gradeType)
    val cornerRadius = if (size <= 34.dp) 10.dp else 12.dp
    val fontSize = when {
        value.length > 2 -> 12.sp
        size <= 34.dp -> 15.sp
        else -> 18.sp
    }

    Box(modifier = modifier.size(size)) {
        val innerModifier = if (isNew) {
            Modifier
                .fillMaxSize()
                .border(2.dp, IndigoPrimary, RoundedCornerShape(cornerRadius))
                .padding(3.dp)
                .clip(RoundedCornerShape((cornerRadius - 2.dp).coerceAtLeast(6.dp)))
                .background(bg)
        } else {
            Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(cornerRadius))
                .background(bg)
        }

        Box(
            modifier = innerModifier,
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = value,
                fontSize = fontSize,
                fontWeight = FontWeight.Bold,
                color = fg
            )
        }

        if (isSeen && !isNew) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 4.dp, y = 4.dp)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(GradeMintText)
                    .border(2.dp, CardBackground, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Ko'rildi",
                    tint = Color.White,
                    modifier = Modifier.size(10.dp)
                )
            }
        }
    }
}

fun gradeColors(value: String, gradeType: String?): Pair<Color, Color> {
    if (gradeType == "ATTENDANCE") {
        return when (value.lowercase()) {
            "+" -> GradeMintBg to GradeMintText
            "k" -> GradeAmberBg to GradeAmberText
            "-" -> GradeCoralBg to GradeCoralText
            else -> ChipNeutralBg to TextSecondary
        }
    }
    if (gradeType == "BEHAVIOR") {
        return when (value) {
            "2" -> GradeMintBg to GradeMintText
            "1" -> GradeAmberBg to GradeAmberText
            "0" -> GradeCoralBg to GradeCoralText
            else -> ChipNeutralBg to TextSecondary
        }
    }
    val num = value.toDoubleOrNull()
    return when {
        num != null && num >= 4.5 -> GradeMintBg to GradeMintText
        num != null && num >= 3.5 -> GradeSkyBg to GradeSkyText
        num != null && num >= 2.5 -> GradeAmberBg to GradeAmberText
        num != null -> GradeCoralBg to GradeCoralText
        else -> IndigoContainer to IndigoPrimary
    }
}
