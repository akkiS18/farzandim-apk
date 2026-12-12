package uz.farzandim.parent.ui.screens.ai

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import uz.farzandim.parent.data.model.AiWeeklyReportDto
import java.util.Locale

private data class StorySection(val title: String, val lines: List<String>)
private data class SlideTheme(val colors: List<Color>, val tag: String)

private val EmojiRegex = Regex("[\\u2600-\\u27BF]|[\\uD83C-\\uD83E][\\uDC00-\\uDFFF]")
private val LegacySplit = Regex("(?=\\*\\*(?:Haftalik|O'sish|Fanlar|Ota-onaga)[^*]+\\*\\*)")
private val SectionMarkerRegex = Regex("---SECTION:\\s*")

private val SlideThemes = listOf(
    SlideTheme(listOf(Color(0xFF0F172A), Color(0xFF1E1B4B), Color(0xFF311042)), "HAFTALIK HISOBOT"),
    SlideTheme(listOf(Color(0xFF064E3B), Color(0xFF047857), Color(0xFF065F46)), "01 / HAFTALIK XULOSA"),
    SlideTheme(listOf(Color(0xFF1E3A8A), Color(0xFF1D4ED8), Color(0xFF1E40AF)), "02 / DINAMIKA TAHLILI"),
    SlideTheme(listOf(Color(0xFF4C1D95), Color(0xFF6D28D9), Color(0xFF5B21B6)), "03 / FANLAR VA KITOBXONLIK"),
    SlideTheme(listOf(Color(0xFF7C2D12), Color(0xFFC2410C), Color(0xFF9A3412)), "04 / OTA-ONAGA TAVSIYALAR")
)

private fun formatSectionTitle(rawTitle: String): String {
    val clean = rawTitle
        .replace("---", "")
        .replace("**", "")
        .replace(Regex("^#+\\s*"), "")
        .replace(Regex("^[0-9]+\\.\\s*"), "")
        .trim()
    if (clean.isBlank()) return "Tahlil"
    val letters = clean.filter { it.isLetter() }
    val isAllCaps = letters.isNotEmpty() && letters.all { it.isUpperCase() }
    return if (isAllCaps) {
        clean.lowercase(Locale.getDefault())
            .replaceFirstChar { it.titlecase(Locale.getDefault()) }
    } else {
        clean
    }
}

private fun parseSections(raw: String): List<StorySection> {
    val text = raw.replace(EmojiRegex, "").trim()
    if (text.isBlank()) return emptyList()

    if (text.contains("---SECTION:")) {
        val rawParts = text.split(SectionMarkerRegex)
        val result = mutableListOf<StorySection>()

        val introText = rawParts.firstOrNull()?.trim().orEmpty()
        if (introText.isNotEmpty()) {
            val introLines = introText.lines()
                .map { it.replace("**", "").trim() }
                .filter { it.isNotEmpty() }
            if (introLines.isNotEmpty()) {
                result.add(StorySection("Haftalik kirish", introLines))
            }
        }

        rawParts.drop(1).forEachIndexed { idx, part ->
            val lines = part.lines().map { it.trim() }.filter { it.isNotEmpty() }
            if (lines.isNotEmpty()) {
                val firstLine = lines.first()
                // Support both "---SECTION: TITLE---\nBody" and "---SECTION: TITLE--- Body"
                val dashEnd = firstLine.indexOf("---")
                val title: String
                val bodyLines = mutableListOf<String>()
                if (dashEnd >= 0) {
                    title = formatSectionTitle(firstLine.substring(0, dashEnd))
                        .ifBlank { "Bo'lim ${idx + 1}" }
                    val inlineRemainder = firstLine.substring(dashEnd + 3).replace("**", "").trim()
                    if (inlineRemainder.isNotEmpty()) bodyLines.add(inlineRemainder)
                } else {
                    title = formatSectionTitle(firstLine).ifBlank { "Bo'lim ${idx + 1}" }
                }
                lines.drop(1).forEach { l ->
                    val cleanLine = l.replace("**", "").trim()
                    if (cleanLine.isNotEmpty()) bodyLines.add(cleanLine)
                }
                result.add(StorySection(title, bodyLines))
            }
        }
        if (result.isNotEmpty()) return result
    }

    val blocks = text.split(LegacySplit).filter { it.isNotBlank() }
    val legacySections = blocks.mapIndexedNotNull { idx, block ->
        val lines = block.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) return@mapIndexedNotNull null
        val title = formatSectionTitle(lines.first()).ifBlank { "Bo'lim ${idx + 1}" }
        StorySection(title, lines.drop(1).map { it.replace("**", "").trim() }.filter { it.isNotEmpty() })
    }
    return legacySections.ifEmpty {
        listOf(
            StorySection(
                "Haftalik xulosa",
                text.lines().map { it.replace("**", "").trim() }.filter { it.isNotEmpty() }
            )
        )
    }
}

private fun dateOnly(s: String?): String = s?.substringBefore('T')?.take(10).orEmpty()

/**
 * Webdagi (`school-frontend` AIReportSection) uslubidagi to'liq ekranli Story Reel slayd-shou:
 * Vertikal snap paging, gradient kartalar, glass ko'rsatkichlar va `---SECTION:---` ajratuvchi.
 */
@Composable
fun AiStoryPager(
    report: AiWeeklyReportDto,
    childFirstName: String?,
    overallAvg: Double? = null,
    gradeCount: Int = 0,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val sections = remember(report.reportText) { parseSections(report.reportText.orEmpty()) }
    val totalSlides = 1 + sections.size
    val pagerState = rememberPagerState(pageCount = { totalSlides })
    val scope = rememberCoroutineScope()
    val childName = childFirstName?.takeIf { it.isNotBlank() } ?: "O'quvchi"

    BackHandler(enabled = pagerState.currentPage > 0) {
        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0B0C10))
    ) {
        VerticalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val theme = SlideThemes[page.coerceAtMost(SlideThemes.lastIndex)]
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(theme.colors))
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                if (page == 0) {
                    CoverSlide(
                        report = report,
                        childName = childName,
                        overallAvg = overallAvg,
                        tag = theme.tag
                    )
                } else {
                    val sectionIdx = page - 1
                    val section = sections[sectionIdx]
                    val sectionTag = when {
                        sectionIdx < SlideThemes.size - 1 -> SlideThemes[sectionIdx + 1].tag
                        else -> "%02d / %s".format(sectionIdx + 1, section.title.uppercase(Locale.getDefault()))
                    }
                    SectionSlide(
                        section = section,
                        sectionIndex = sectionIdx,
                        totalSections = sections.size,
                        tag = sectionTag,
                        isLast = page == totalSlides - 1,
                        onNext = {
                            if (page < totalSlides - 1) {
                                scope.launch { pagerState.animateScrollToPage(page + 1) }
                            } else {
                                onClose()
                            }
                        }
                    )
                }
            }
        }

        // Top Story Progress Bars + Share & Close controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .align(Alignment.TopCenter),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                repeat(totalSlides) { idx ->
                    val alpha = when {
                        idx == pagerState.currentPage -> 1f
                        idx < pagerState.currentPage -> 0.55f
                        else -> 0.22f
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color.White.copy(alpha = alpha))
                            .clickable { scope.launch { pagerState.animateScrollToPage(idx) } }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.38f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .clickable {
                            val shareText = buildString {
                                appendLine("$childName — AI haftalik hisoboti")
                                appendLine()
                                sections.forEach { s ->
                                    appendLine(s.title)
                                    s.lines.forEach { appendLine(it) }
                                    appendLine()
                                }
                            }
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareText.trim())
                            }
                            context.startActivity(Intent.createChooser(intent, "Hisobotni ulashish"))
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = "Ulashish",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.38f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onClose)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Yopish",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TagChip(text: String) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color.White.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
    ) {
        Text(
            text = text,
            color = Color.White.copy(alpha = 0.92f),
            fontSize = 10.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 1.2.sp,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun GlassCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White.copy(alpha = 0.11f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
        modifier = modifier
    ) {
        Column(content = content)
    }
}

@Composable
private fun CoverSlide(
    report: AiWeeklyReportDto,
    childName: String,
    overallAvg: Double?,
    tag: String
) {
    val summary = report.summaryJson
    val avg = (summary?.get("average_grade") as? Number)?.toDouble()?.takeIf { it > 0 } ?: overallAvg
    val trend = (summary?.get("grade_trend") as? String)?.uppercase()
    val books = (summary?.get("books_read_count") as? Number)?.toInt()?.takeIf { it > 0 }
    val initials = childName.trim().split(" ").filter { it.isNotBlank() }
        .take(2).joinToString("") { it.first().uppercaseChar().toString() }
        .ifBlank { "O'" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
            .padding(top = 72.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        TagChip(tag)
        Spacer(Modifier.height(6.dp))
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color.White.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
            modifier = Modifier.size(56.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(initials, color = Color.White, fontWeight = FontWeight.Black, fontSize = 20.sp)
            }
        }
        Text(
            text = childName,
            color = Color.White,
            fontWeight = FontWeight.Black,
            fontSize = 30.sp,
            lineHeight = 36.sp
        )

        val period = when {
            dateOnly(report.startDate).isNotEmpty() && dateOnly(report.endDate).isNotEmpty() ->
                "${dateOnly(report.startDate)} — ${dateOnly(report.endDate)}"
            report.year != null && report.weekNumber != null -> "${report.year}-yil / ${report.weekNumber}-hafta"
            else -> "Haftalik tahlil"
        }
        Text(
            text = period,
            color = Color.White.copy(alpha = 0.72f),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )

        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard(
                label = "O'RTACHA",
                value = avg?.let { String.format(Locale.US, "%.1f", it) } ?: "Mavjud emas",
                valueColor = Color.White,
                modifier = Modifier.weight(1f)
            )
            MetricCard(
                label = "DINAMIKA",
                value = when (trend) {
                    "UP" -> "O'sdi"
                    "DOWN" -> "Pasaydi"
                    "STABLE" -> "Barqaror"
                    else -> "Barqaror"
                },
                valueColor = when (trend) {
                    "DOWN" -> Color(0xFFFCA5A5)
                    else -> Color(0xFF6EE7B7)
                },
                modifier = Modifier.weight(1f)
            )
            MetricCard(
                label = "KITOBLAR",
                value = books?.let { "$it ta" } ?: "Yo'q",
                valueColor = Color(0xFFFCD34D),
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.weight(1f))
        ScrollHint(Modifier.align(Alignment.CenterHorizontally))
    }
}

@Composable
private fun MetricCard(label: String, value: String, valueColor: Color, modifier: Modifier = Modifier) {
    GlassCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 68.dp)
                .padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 9.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.8.sp
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                color = valueColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ScrollHint(modifier: Modifier = Modifier) {
    val bounce by rememberInfiniteTransition(label = "hint").animateFloat(
        initialValue = 0f,
        targetValue = 8f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "hintOffset"
    )
    Column(
        modifier = modifier.offset(y = bounce.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "PASTGA SURING",
            color = Color.White.copy(alpha = 0.55f),
            fontSize = 10.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 1.5.sp
        )
        Spacer(Modifier.height(2.dp))
        Icon(
            imageVector = Icons.Default.KeyboardArrowDown,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.7f),
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun SectionSlide(
    section: StorySection,
    sectionIndex: Int,
    totalSections: Int,
    tag: String,
    isLast: Boolean,
    onNext: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
            .padding(top = 72.dp, bottom = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TagChip(tag)
            Text(
                text = section.title,
                color = Color.White,
                fontWeight = FontWeight.Black,
                fontSize = 24.sp,
                lineHeight = 30.sp
            )
            section.lines.forEach { rawLine ->
                val text = rawLine.trimStart('-', '*', '•', ' ').trim()
                if (text.isNotEmpty()) {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = text,
                            color = Color.White.copy(alpha = 0.95f),
                            fontSize = 14.5.sp,
                            lineHeight = 22.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        HorizontalDivider(color = Color.White.copy(alpha = 0.15f))
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${sectionIndex + 1} / $totalSections bo'lim",
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Surface(
                shape = CircleShape,
                color = Color.White,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onNext)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (isLast) "Tugatish" else "Keyingisi",
                        color = Color(0xFF0F172A),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black
                    )
                    if (!isLast) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = null,
                            tint = Color(0xFF0F172A),
                            modifier = Modifier
                                .size(16.dp)
                                .alpha(0.8f)
                        )
                    }
                }
            }
        }
    }
}
