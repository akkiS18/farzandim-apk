package uz.farzandim.teacher.ui.screens.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.farzandim.teacher.data.local.entity.TodayLessonEntity
import uz.farzandim.teacher.ui.components.EditorialButton
import uz.farzandim.teacher.ui.components.EditorialButtonStyle
import uz.farzandim.teacher.ui.components.EditorialDatePickerSheet
import uz.farzandim.teacher.ui.components.EditorialTag
import uz.farzandim.teacher.ui.components.SkeletonList
import uz.farzandim.teacher.ui.theme.*
import uz.farzandim.teacher.ui.viewmodel.HomeViewModel
import java.text.SimpleDateFormat
import java.util.*

fun formatUzbekDate(dateStr: String): String {
    return try {
        val d = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateStr) ?: return dateStr
        val cal = Calendar.getInstance().apply { time = d }
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val monthNames = listOf("Yanvar", "Fevral", "Mart", "Aprel", "May", "Iyun", "Iyul", "Avgust", "Sentabr", "Oktabr", "Noyabr", "Dekabr")
        val weekDays = listOf("Yakshanba", "Dushanba", "Seshanba", "Chorshanba", "Payshanba", "Juma", "Shanba")
        val month = monthNames[cal.get(Calendar.MONTH)]
        val weekDay = weekDays[cal.get(Calendar.DAY_OF_WEEK) - 1]
        "$day-$month, $weekDay"
    } catch (_: Exception) {
        dateStr
    }
}

fun formatShortDayMonth(dateStr: String): String {
    return try {
        val d = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateStr) ?: return dateStr
        val cal = Calendar.getInstance().apply { time = d }
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val monthNames = listOf("Yanvar", "Fevral", "Mart", "Aprel", "May", "Iyun", "Iyul", "Avgust", "Sentabr", "Oktabr", "Noyabr", "Dekabr")
        "$day-${monthNames[cal.get(Calendar.MONTH)]}"
    } catch (_: Exception) {
        dateStr
    }
}

@Composable
fun HomeScreen(
    teacherFirstName: String,
    viewModel: HomeViewModel,
    onLessonClick: (classId: Int, subjectId: Int, lessonNumber: Int, date: String) -> Unit,
    onOpenClassJournal: (classId: Int) -> Unit,
    onOpenJournalTab: () -> Unit,
    onOpenScheduleTab: () -> Unit
) {
    val selectedDate by viewModel.selectedDate.collectAsState()
    val todayLessons by viewModel.todayLessons.collectAsState()
    val managedClasses by viewModel.managedClasses.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val scheduleMeta by viewModel.scheduleMeta.collectAsState()
    val holidayDates by viewModel.holidayDates.collectAsState()
    val monthSummary by viewModel.monthSummary.collectAsState()

    var showDatePicker by remember { mutableStateOf(false) }

    val todayStr = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val pendingCount = remember(todayLessons) { todayLessons.count { !it.isFullyMarked } }
    val completedCount = remember(todayLessons) { todayLessons.count { it.isFullyMarked } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(top = 14.dp, bottom = 28.dp)
    ) {
        // 1. Editorial Greeting & Action Strip (03-1)
        item {
            Surface(
                color = CardBackground,
                border = BorderStroke(1.dp, BorderLight),
                shape = ShapeLg,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "O'QITUVCHI BOSHQARUV PANELI",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 1.sp,
                        color = TextMuted
                    )
                    Text(
                        text = "Xush kelibsiz, $teacherFirstName!",
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = TextPrimary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = AppBackground,
                            border = BorderStroke(1.dp, BorderMedium),
                            shape = ShapeMd,
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(ShapeMd)
                                .clickable { showDatePicker = true }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.CalendarToday, contentDescription = null, tint = OxfordSlate, modifier = Modifier.size(15.dp))
                                Text(
                                    text = "Sana: ${formatShortDayMonth(selectedDate)}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        EditorialButton(
                            text = "Jurnalga o'tish",
                            style = EditorialButtonStyle.OXFORD,
                            compact = true,
                            icon = Icons.Default.MenuBook,
                            onClick = onOpenJournalTab,
                            modifier = Modifier.weight(1f).height(42.dp)
                        )
                    }
                    if (selectedDate != todayStr) {
                        Text(
                            text = "← Bugungi kunga qaytish (${formatShortDayMonth(todayStr)})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = HarvardCrimson,
                            modifier = Modifier.clickable { viewModel.selectDate(todayStr) }
                        )
                    }
                }
            }
        }

        // 2. Section Header + Weekly link + Pending/Done Tags
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "BUGUNGI DARSLAR (${todayLessons.size} TA)",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 0.8.sp,
                        color = OxfordSlate
                    )
                    Text(
                        text = "HAFTALIK REJA →",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp,
                        color = HarvardCrimson,
                        modifier = Modifier.clickable { onOpenScheduleTab() }
                    )
                }

                if (todayLessons.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EditorialTag(
                            text = "$pendingCount ta kutilmoqda",
                            fg = HarvardCrimson,
                            bg = HarvardCrimsonLight,
                            border = CrimsonBorder
                        )
                        EditorialTag(
                            text = "$completedCount ta bajarildi",
                            fg = EmeraldBadge,
                            bg = EmeraldBadgeBg,
                            border = EmeraldBadgeBorder
                        )
                    }
                }
            }
        }

        // 3. Lessons List / Skeleton / Empty Holiday State
        if (isLoading && todayLessons.isEmpty()) {
            item {
                SkeletonList(count = 3)
            }
        } else if (todayLessons.isEmpty()) {
            item {
                val isWeekend = scheduleMeta?.isWeekend == true
                val isHoliday = scheduleMeta?.isHoliday == true
                val holidayName = scheduleMeta?.holidayName ?: "Maktab Ta'tili"
                Surface(
                    shape = ShapeLg,
                    color = CardBackground,
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.EventBusy,
                            contentDescription = null,
                            tint = HarvardCrimson,
                            modifier = Modifier.size(38.dp)
                        )
                        Text(
                            text = when {
                                isHoliday -> "$holidayName — Dam olish kuni"
                                isWeekend -> "Dam olish kuni"
                                else -> "Bugun darslar yo'q"
                            },
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = TextPrimary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Tanlangan sana (${formatUzbekDate(selectedDate)}) uchun dars jadvalingizda dars topilmadi.",
                            fontSize = 12.sp,
                            color = TextMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(todayLessons, key = { it.id }) { lesson ->
                LessonCard(
                    lesson = lesson,
                    onClick = { onLessonClick(lesson.classId, lesson.subjectId, lesson.lessonNumber, lesson.date) }
                )
            }
        }

        // 4. Managed Classes
        if (managedClasses.isNotEmpty()) {
            item {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "BOSHQARAYOTGAN SINFLARIM (${managedClasses.size} TA)",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 0.8.sp,
                    color = OxfordSlate
                )
            }
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(managedClasses, key = { it.id }) { cls ->
                        Surface(
                            shape = ShapeLg,
                            color = CardBackground,
                            border = BorderStroke(1.dp, BorderLight),
                            modifier = Modifier
                                .width(156.dp)
                                .clip(ShapeLg)
                                .clickable { onOpenClassJournal(cls.id) }
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "MAKTAB SINFI",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextMuted
                                    )
                                    if (cls.isMainTeacher) {
                                        EditorialTag(
                                            text = "Rahbar",
                                            fg = androidx.compose.ui.graphics.Color.White,
                                            bg = OxfordSlate,
                                            border = OxfordSlate
                                        )
                                    }
                                }
                                Text(
                                    text = "${cls.name} sinfi",
                                    fontFamily = FontFamily.Serif,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = HarvardCrimson
                                )
                                Text(
                                    text = cls.defaultSubjectName ?: "Sinf jurnali →",
                                    fontSize = 12.sp,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        EditorialDatePickerSheet(
            initialDate = selectedDate,
            holidays = holidayDates,
            monthSummary = monthSummary,
            onMonthChanged = { y, m -> viewModel.loadMonthSummary(y, m) },
            onDismiss = { showDatePicker = false },
            onSelectDate = { d ->
                showDatePicker = false
                viewModel.selectDate(d)
            }
        )
    }
}

@Composable
fun LessonCard(
    lesson: TodayLessonEntity,
    onClick: () -> Unit
) {
    Surface(
        shape = ShapeLg,
        color = CardBackground,
        border = BorderStroke(1.dp, BorderLight),
        modifier = Modifier
            .fillMaxWidth()
            .clip(ShapeLg)
            .clickable { onClick() }
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Schedule, contentDescription = null, tint = TextMuted, modifier = Modifier.size(14.dp))
                    Text(
                        text = "${lesson.lessonNumber}-SOAT DARSI",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextSecondary
                    )
                }
                EditorialTag(
                    text = "${lesson.className} sinfi",
                    fg = OxfordSlate,
                    bg = OxfordSlateLight,
                    border = BorderLight
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = lesson.subjectName,
                        fontFamily = FontFamily.Serif,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = HarvardCrimson
                    )
                    if (!lesson.time.isNullOrBlank()) {
                        Text(
                            text = lesson.time,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = TextMuted
                        )
                    }
                }
                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TextMuted)
            }

            HorizontalDivider(color = BorderSubtle)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                when {
                    lesson.isFullyMarked -> EditorialTag(
                        text = "Bajarildi (${lesson.markedStudentsCount}/${lesson.totalStudentsCount})",
                        fg = EmeraldBadge,
                        bg = EmeraldBadgeBg,
                        border = EmeraldBadgeBorder,
                        leadingIcon = Icons.Default.Check
                    )
                    lesson.isMarked -> EditorialTag(
                        text = "Qisman (${lesson.markedStudentsCount}/${lesson.totalStudentsCount})",
                        fg = AmberBadge,
                        bg = AmberBadgeBg,
                        border = AmberBadgeBorder
                    )
                    else -> EditorialTag(
                        text = "Kiritilmagan (${lesson.markedStudentsCount}/${lesson.totalStudentsCount})",
                        fg = RoseBadge,
                        bg = RoseBadgeBg,
                        border = RoseBadgeBorder,
                        leadingDot = true
                    )
                }
                Text(
                    text = "JURNAL →",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp,
                    color = OxfordSlate
                )
            }
        }
    }
}
