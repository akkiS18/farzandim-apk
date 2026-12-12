package uz.farzandim.teacher.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.farzandim.teacher.BuildConfig
import uz.farzandim.teacher.data.local.entity.GradeEntity
import uz.farzandim.teacher.data.model.DaySummaryDto
import uz.farzandim.teacher.data.model.GradingSystemItem
import uz.farzandim.teacher.data.sync.SyncState
import uz.farzandim.teacher.ui.theme.*
import uz.farzandim.teacher.util.GradeColorBucket
import uz.farzandim.teacher.util.resolveGradeColorBucket
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun EditorialTopBar(
    title: String,
    subtitle: String,
    teacherName: String,
    syncState: SyncState,
    unapprovedCount: Int,
    profileBadgeCount: Int = 0,
    currentBaseUrl: String = BuildConfig.BASE_URL,
    onMenuClick: () -> Unit,
    onSyncClick: () -> Unit,
    onBellClick: () -> Unit,
    onAvatarClick: () -> Unit
) {
    var showDevLogDialog by remember { mutableStateOf(false) }
    var clickCount by remember { mutableIntStateOf(0) }
    var lastClickTime by remember { mutableLongStateOf(0L) }

    fun onTitleClick() {
        if (!BuildConfig.DEBUG) return
        val now = System.currentTimeMillis()
        if (now - lastClickTime < 1500) {
            clickCount++
            if (clickCount >= 3) {
                showDevLogDialog = true
                clickCount = 0
            }
        } else {
            clickCount = 1
        }
        lastClickTime = now
    }

    val initials = remember(teacherName) {
        teacherName.split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .joinToString("")
            .ifEmpty { "O'" }
    }

    Surface(
        color = CardBackground,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onMenuClick,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Menu,
                        contentDescription = "Menyu",
                        tint = TextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(enabled = BuildConfig.DEBUG) { onTitleClick() }
                        .padding(horizontal = 4.dp)
                ) {
                    Text(
                        text = title,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle.ifBlank { "Farzandim" },
                        fontSize = 11.sp,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                SyncStatusPill(
                    syncState = syncState,
                    onClick = onSyncClick
                )

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clickable { onBellClick() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationsNone,
                        contentDescription = "Tasdiqlanmagan baholar",
                        tint = TextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                    if (unapprovedCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 6.dp, end = 6.dp)
                                .defaultMinSize(minWidth = 18.dp, minHeight = 18.dp)
                                .clip(CircleShape)
                                .background(HarvardCrimson)
                                .border(1.5.dp, CardBackground, CircleShape)
                                .padding(horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (unapprovedCount > 99) "99+" else "$unapprovedCount",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }

                Box(modifier = Modifier.padding(end = 8.dp)) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(OxfordSlate)
                            .clickable { onAvatarClick() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initials,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                    if (profileBadgeCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 4.dp, y = (-4).dp)
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(HarvardCrimson)
                                .border(1.5.dp, CardBackground, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("$profileBadgeCount", fontSize = 10.sp, lineHeight = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }
            HorizontalDivider(thickness = 1.dp, color = BorderLight)
        }
    }

    if (showDevLogDialog) {
        DevLogDialog(
            currentBaseUrl = currentBaseUrl.ifEmpty { BuildConfig.BASE_URL },
            onDismiss = { showDevLogDialog = false }
        )
    }
}

@Composable
fun SyncStatusPill(
    syncState: SyncState,
    onClick: () -> Unit
) {
    val (bg, border, fg, label, icon) = when (syncState) {
        is SyncState.Synced -> listOf(EmeraldBadgeBg, EmeraldBadgeBorder, EmeraldBadge, "Sinxron", Icons.Default.Check)
        is SyncState.Syncing -> listOf(BlueBadgeBg, BlueBadgeBorder, BlueBadge, "Sinxron...", Icons.Default.Sync)
        is SyncState.Pending -> listOf(AmberBadgeBg, AmberBadgeBorder, AmberBadge, "Navbat · ${syncState.count}", Icons.Default.Schedule)
        is SyncState.Offline -> listOf(AmberBadgeBg, AmberBadgeBorder, AmberBadge, "Offline", Icons.Default.WifiOff)
    }
    @Suppress("UNCHECKED_CAST")
    val bgC = bg as Color
    val bdC = border as Color
    val fgC = fg as Color
    val text = label as String
    val ico = icon as ImageVector

    Surface(
        color = bgC,
        border = BorderStroke(1.dp, bdC),
        shape = ShapePill,
        modifier = Modifier
            .padding(end = 2.dp)
            .height(28.dp)
            .clip(ShapePill)
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(imageVector = ico, contentDescription = null, tint = fgC, modifier = Modifier.size(13.dp))
            Text(
                text = text,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = fgC,
                maxLines = 1
            )
        }
    }
}

@Composable
fun EditorialSubTopBar(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Surface(color = CardBackground, shadowElevation = 0.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Orqaga",
                        tint = TextSecondary
                    )
                }
                Column(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
                    Text(
                        text = title,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            fontSize = 11.sp,
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                actions()
            }
            HorizontalDivider(thickness = 1.dp, color = BorderLight)
        }
    }
}

@Composable
fun GradeCircleBadge(
    value: String,
    size: Dp = 38.dp,
    isLocked: Boolean = false,
    isParentSeen: Boolean = false,
    isSelected: Boolean = false,
    gradingSystem: GradingSystemItem? = null,
    modifier: Modifier = Modifier
) {
    val clean = value.trim()
    val (bg, fg, ring) = when (resolveGradeColorBucket(clean, gradingSystem)) {
        GradeColorBucket.EMPTY -> Triple(CardBackground, TextMuted, BorderMedium)
        GradeColorBucket.EMERALD -> Triple(EmeraldBadgeBg, EmeraldBadge, EmeraldBadgeRing)
        GradeColorBucket.BLUE -> Triple(BlueBadgeBg, BlueBadge, BlueBadgeRing)
        GradeColorBucket.AMBER -> Triple(AmberBadgeBg, AmberBadge, AmberBadgeRing)
        GradeColorBucket.ROSE -> Triple(RoseBadgeBg, RoseBadge, RoseBadgeRing)
    }
    val textSize = when {
        clean.length >= 3 -> 11.sp
        clean.length == 2 -> 13.sp
        size <= 32.dp -> 13.sp
        else -> 16.sp
    }

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(bg)
                .border(
                    width = if (isSelected) 2.5.dp else 1.5.dp,
                    color = if (isSelected) HarvardCrimson else ring,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = clean.ifEmpty { "—" },
                fontWeight = FontWeight.Bold,
                fontSize = textSize,
                maxLines = 1,
                color = fg
            )
        }

        if (isLocked) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 3.dp, y = 3.dp)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(OxfordSlate)
                    .border(1.5.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "Tasdiqlangan",
                    tint = Color.White,
                    modifier = Modifier.size(9.dp)
                )
            }
        }

        if (isParentSeen) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 3.dp, y = (-3).dp)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(EmeraldBadge)
                    .border(1.5.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Ota-ona ko'rdi",
                    tint = Color.White,
                    modifier = Modifier.size(9.dp)
                )
            }
        }
    }
}

@Composable
fun EditorialTag(
    text: String,
    fg: Color,
    bg: Color,
    border: Color,
    leadingDot: Boolean = false,
    leadingIcon: ImageVector? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        color = bg,
        border = BorderStroke(1.dp, border),
        shape = ShapePill,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (leadingDot) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(fg)
                )
            }
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = text.uppercase(),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                color = fg,
                maxLines = 1
            )
        }
    }
}

enum class EditorialButtonStyle { CRIMSON, OXFORD, OUTLINE, GHOST, DANGER }

@Composable
fun EditorialButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: EditorialButtonStyle = EditorialButtonStyle.CRIMSON,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    compact: Boolean = false
) {
    val bgColor = when (style) {
        EditorialButtonStyle.CRIMSON -> HarvardCrimson
        EditorialButtonStyle.OXFORD -> OxfordSlate
        EditorialButtonStyle.OUTLINE -> CardBackground
        EditorialButtonStyle.GHOST -> AppBackground
        EditorialButtonStyle.DANGER -> RoseBadgeBg
    }
    val fgColor = when (style) {
        EditorialButtonStyle.CRIMSON, EditorialButtonStyle.OXFORD -> Color.White
        EditorialButtonStyle.OUTLINE, EditorialButtonStyle.GHOST -> TextPrimary
        EditorialButtonStyle.DANGER -> RoseBadge
    }
    val border = when (style) {
        EditorialButtonStyle.OUTLINE -> BorderStroke(1.dp, BorderMedium)
        EditorialButtonStyle.GHOST -> BorderStroke(1.dp, BorderLight)
        EditorialButtonStyle.DANGER -> BorderStroke(1.dp, RoseBadgeBorder)
        else -> null
    }

    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        shape = if (compact) RoundedCornerShape(10.dp) else ShapeMd,
        colors = ButtonDefaults.buttonColors(
            containerColor = bgColor,
            contentColor = fgColor,
            disabledContainerColor = BorderLight,
            disabledContentColor = TextMuted
        ),
        border = border,
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
        contentPadding = PaddingValues(horizontal = if (compact) 14.dp else 18.dp, vertical = 0.dp),
        modifier = modifier.height(if (compact) 40.dp else 48.dp)
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                strokeWidth = 2.dp,
                color = fgColor,
                modifier = Modifier.size(16.dp)
            )
        } else {
            val effectiveFg = if (enabled && !isLoading) fgColor else TextMuted
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = effectiveFg,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text.uppercase(),
                color = effectiveFg,
                fontSize = if (compact) 12.sp else 13.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun EditorialSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    activeColor: Color = OxfordSlate
) {
    Surface(
        border = BorderStroke(1.dp, BorderMedium),
        shape = ShapeMd,
        color = AppBackground,
        modifier = modifier.fillMaxWidth().height(42.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            options.forEachIndexed { idx, label ->
                val isSelected = idx == selectedIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (isSelected) activeColor else Color.Transparent)
                        .clickable { onSelect(idx) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (isSelected) Color.White else TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun SkeletonList(count: Int = 4, modifier: Modifier = Modifier) {
    val infinite = rememberInfiniteTransition(label = "skeleton")
    val alpha by infinite.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
        label = "skeletonAlpha"
    )
    val barColor = Color(0xFFE5E7EB).copy(alpha = alpha)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        repeat(count) {
            Surface(
                color = CardBackground,
                border = BorderStroke(1.dp, BorderLight),
                shape = ShapeLg,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(modifier = Modifier.fillMaxWidth(0.35f).height(10.dp).clip(RoundedCornerShape(6.dp)).background(barColor))
                    Box(modifier = Modifier.fillMaxWidth(0.7f).height(16.dp).clip(RoundedCornerShape(6.dp)).background(barColor))
                    Box(modifier = Modifier.fillMaxWidth(0.5f).height(12.dp).clip(RoundedCornerShape(6.dp)).background(barColor))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorialDatePickerSheet(
    initialDate: String,
    holidays: Set<String> = emptySet(),
    monthSummary: Map<String, DaySummaryDto> = emptyMap(),
    onMonthChanged: (year: Int, month: Int) -> Unit = { _, _ -> },
    onDismiss: () -> Unit,
    onSelectDate: (String) -> Unit
) {
    val sdf = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val parsedInit = remember(initialDate) {
        try { sdf.parse(initialDate) ?: Date() } catch (_: Exception) { Date() }
    }
    var tempDateStr by remember(initialDate) { mutableStateOf(initialDate) }
    val initCal = remember(parsedInit) { Calendar.getInstance().apply { time = parsedInit } }
    var viewYear by remember { mutableIntStateOf(initCal.get(Calendar.YEAR)) }
    var viewMonth by remember { mutableIntStateOf(initCal.get(Calendar.MONTH)) }

    LaunchedEffect(viewYear, viewMonth) {
        onMonthChanged(viewYear, viewMonth + 1)
    }

    val monthNames = remember {
        listOf("Yanvar", "Fevral", "Mart", "Aprel", "May", "Iyun", "Iyul", "Avgust", "Sentabr", "Oktabr", "Noyabr", "Dekabr")
    }
    val weekdayNames = remember {
        listOf("Yakshanba", "Dushanba", "Seshanba", "Chorshanba", "Payshanba", "Juma", "Shanba")
    }
    val todayStr = remember { sdf.format(Date()) }
    val yesterdayStr = remember {
        val c = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        sdf.format(c.time)
    }
    val prevSchoolDayStr = remember {
        val c = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -1)
            while (get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY) {
                add(Calendar.DAY_OF_YEAR, -1)
            }
        }
        sdf.format(c.time)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = ShapeSheet,
        containerColor = CardBackground,
        dragHandle = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 12.dp, bottom = 4.dp)
                        .size(width = 40.dp, height = 4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(BorderMedium)
                )
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "SANANI TANLANG",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 0.8.sp,
                        color = TextMuted
                    )
                    Text(
                        text = "${monthNames[viewMonth]} $viewYear",
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = TextPrimary
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        border = BorderStroke(1.dp, BorderLight),
                        color = CardBackground,
                        modifier = Modifier.size(40.dp).clip(CircleShape).clickable {
                            if (viewMonth == 0) {
                                viewMonth = 11
                                viewYear--
                            } else viewMonth--
                        }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.ChevronLeft, contentDescription = "Oldingi oy", tint = TextSecondary)
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        border = BorderStroke(1.dp, BorderLight),
                        color = CardBackground,
                        modifier = Modifier.size(40.dp).clip(CircleShape).clickable {
                            if (viewMonth == 11) {
                                viewMonth = 0
                                viewYear++
                            } else viewMonth++
                        }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.ChevronRight, contentDescription = "Keyingi oy", tint = TextSecondary)
                        }
                    }
                }
            }

            // Quick date chips
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Bugun" to todayStr, "Kecha" to yesterdayStr, "Oldingi dars kuni" to prevSchoolDayStr).forEach { (lbl, dStr) ->
                    val on = tempDateStr == dStr
                    Surface(
                        color = if (on) OxfordSlate else CardBackground,
                        border = BorderStroke(1.dp, if (on) OxfordSlate else BorderLight),
                        shape = ShapePill,
                        modifier = Modifier
                            .height(32.dp)
                            .clip(ShapePill)
                            .clickable {
                                tempDateStr = dStr
                                try {
                                    val c = Calendar.getInstance().apply { time = sdf.parse(dStr) ?: Date() }
                                    viewYear = c.get(Calendar.YEAR)
                                    viewMonth = c.get(Calendar.MONTH)
                                } catch (_: Exception) {}
                            }
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = lbl,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (on) Color.White else TextSecondary
                            )
                        }
                    }
                }
            }

            // Weekday headers (Du..Ya)
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("Du", "Se", "Ch", "Pa", "Ju", "Sh", "Ya").forEachIndexed { idx, w ->
                    Text(
                        text = w,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (idx == 6) Color(0xFFE11D48) else TextMuted
                    )
                }
            }

            // Calendar grid
            val monthCal = remember(viewYear, viewMonth) {
                Calendar.getInstance().apply { set(viewYear, viewMonth, 1) }
            }
            val firstDow = remember(viewYear, viewMonth) {
                when (monthCal.get(Calendar.DAY_OF_WEEK)) {
                    Calendar.MONDAY -> 0
                    Calendar.TUESDAY -> 1
                    Calendar.WEDNESDAY -> 2
                    Calendar.THURSDAY -> 3
                    Calendar.FRIDAY -> 4
                    Calendar.SATURDAY -> 5
                    Calendar.SUNDAY -> 6
                    else -> 0
                }
            }
            val daysInMonth = monthCal.getActualMaximum(Calendar.DAY_OF_MONTH)
            val totalCells = ((firstDow + daysInMonth + 6) / 7) * 7

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (row in 0 until (totalCells / 7)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (col in 0 until 7) {
                            val cellIdx = row * 7 + col
                            val dayNum = cellIdx - firstDow + 1
                            if (dayNum in 1..daysInMonth) {
                                val cellCal = Calendar.getInstance().apply { set(viewYear, viewMonth, dayNum) }
                                val cellDateStr = sdf.format(cellCal.time)
                                val summary = monthSummary[cellDateStr]
                                val isSunday = col == 6
                                val isHoliday = holidays.contains(cellDateStr) || (summary?.isHoliday == true)
                                val isSelected = tempDateStr == cellDateStr
                                val isToday = cellDateStr == todayStr

                                val dotColor: Color? = when {
                                    summary != null && summary.lessonsCount > summary.markedCount -> RoseBadge
                                    summary != null && summary.lessonsCount > 0 && summary.markedCount >= summary.lessonsCount -> EmeraldBadge
                                    isHoliday -> AmberBadge
                                    else -> null
                                }

                                Surface(
                                    color = when {
                                        isSelected -> Color(0xFFD97706)
                                        isSunday || isHoliday -> AppBackground
                                        else -> CardBackground
                                    },
                                    border = when {
                                        isSelected -> BorderStroke(1.5.dp, Color(0xFFD97706))
                                        isToday -> BorderStroke(1.5.dp, OxfordSlate)
                                        else -> BorderStroke(1.dp, BorderLight)
                                    },
                                    shape = ShapeSm,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clip(ShapeSm)
                                        .clickable(enabled = !isSunday) {
                                            tempDateStr = cellDateStr
                                        }
                                ) {
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        Text(
                                            text = "$dayNum",
                                            fontSize = 13.sp,
                                            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                            color = when {
                                                isSelected -> Color.White
                                                isSunday -> Color(0xFF94A3B8)
                                                isHoliday -> TextMuted
                                                else -> TextPrimary
                                            },
                                            modifier = Modifier.align(Alignment.Center).padding(bottom = if (dotColor != null) 4.dp else 0.dp)
                                        )
                                        if (dotColor != null && !isSelected) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.BottomCenter)
                                                    .padding(bottom = 5.dp)
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(dotColor)
                                            )
                                        }
                                    }
                                }
                            } else {
                                Spacer(modifier = Modifier.weight(1f).height(44.dp))
                            }
                        }
                    }
                }
            }

            // Legend
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(RoseBadge))
                    Text("Baho kiritilmagan dars bor", fontSize = 11.sp, color = TextMuted)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(modifier = Modifier.size(10.dp).border(1.5.dp, OxfordSlate, RoundedCornerShape(3.dp)))
                    Text("Bugun", fontSize = 11.sp, color = TextMuted)
                }
            }

            // Selected day preview
            val selSummary = monthSummary[tempDateStr]
            val selCal = remember(tempDateStr) {
                Calendar.getInstance().apply {
                    try { time = sdf.parse(tempDateStr) ?: Date() } catch (_: Exception) {}
                }
            }
            val dowLabel = weekdayNames[(selCal.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)]
            val dayOfM = selCal.get(Calendar.DAY_OF_MONTH)
            val mName = monthNames[selCal.get(Calendar.MONTH)]
            val infoText = when {
                selSummary?.isHoliday == true -> selSummary.holidayName ?: "Dam olish kuni"
                selSummary != null && selSummary.lessonsCount > 0 -> "$dayOfM-$mName · ${selSummary.lessonsCount} ta dars"
                else -> "$dayOfM-$mName"
            }

            Surface(
                color = Color(0xFFFFFBEB),
                border = BorderStroke(1.dp, Color(0xFFFDE68A)),
                shape = ShapeMd,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = Color(0xFFFEF3C7),
                        shape = ShapeXs
                    ) {
                        Text(
                            text = dowLabel.uppercase(),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF92400E),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = infoText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF78350F)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                EditorialButton(
                    text = "Bekor qilish",
                    style = EditorialButtonStyle.OUTLINE,
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                )
                EditorialButton(
                    text = "Tanlash",
                    style = EditorialButtonStyle.OXFORD,
                    onClick = { onSelectDate(tempDateStr) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OfflineQueueSheet(
    pendingGrades: List<GradeEntity>,
    conflictGrades: List<GradeEntity>,
    lastSyncedAt: Long?,
    subjectNames: Map<Int, String> = emptyMap(),
    studentNames: Map<Int, String> = emptyMap(),
    onDismiss: () -> Unit,
    onRetrySync: () -> Unit,
    onResolveConflict: (GradeEntity) -> Unit
) {
    val totalQueue = pendingGrades.size + conflictGrades.size
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = ShapeSheet,
        containerColor = CardBackground,
        dragHandle = {
            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .padding(top = 12.dp, bottom = 4.dp)
                        .size(width = 40.dp, height = 4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(BorderMedium)
                )
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Yuborish navbati",
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = TextPrimary
                    )
                    val syncTime = lastSyncedAt?.let {
                        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(it))
                    } ?: "—"
                    Text(
                        text = "Oxirgi muvaffaqiyatli sinxron: $syncTime",
                        fontSize = 12.sp,
                        color = TextMuted
                    )
                }
                EditorialTag(
                    text = "$totalQueue ta",
                    fg = if (totalQueue > 0) AmberBadge else EmeraldBadge,
                    bg = if (totalQueue > 0) AmberBadgeBg else EmeraldBadgeBg,
                    border = if (totalQueue > 0) AmberBadgeBorder else EmeraldBadgeBorder
                )
            }

            if (totalQueue == 0) {
                Surface(
                    color = EmeraldBadgeBg,
                    border = BorderStroke(1.dp, EmeraldBadgeBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldBadge)
                        Text(
                            text = "Barcha baho va izohlar server bilan sinxronlangan.",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = EmeraldBadge
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(conflictGrades, key = { "c_${it.localId}" }) { g ->
                        val sName = studentNames[g.studentId] ?: "O'quvchi #${g.studentId}"
                        val subName = subjectNames[g.subjectId] ?: "Fan #${g.subjectId}"
                        Surface(
                            color = RoseBadgeBg,
                            border = BorderStroke(1.dp, RoseBadgeBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                GradeCircleBadge(value = g.value, size = 32.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(sName, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TextPrimary)
                                    Text("$subName · ${g.gradeDate} (Konflikt)", fontSize = 11.sp, color = RoseBadge)
                                }
                                TextButton(onClick = { onResolveConflict(g) }) {
                                    Text("Hal qilish", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = HarvardCrimson)
                                }
                            }
                        }
                    }

                    items(pendingGrades, key = { "p_${it.localId}" }) { g ->
                        val sName = studentNames[g.studentId] ?: "O'quvchi #${g.studentId}"
                        val subName = subjectNames[g.subjectId] ?: "Fan #${g.subjectId}"
                        Surface(
                            color = CardBackground,
                            border = BorderStroke(1.dp, BorderLight),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                GradeCircleBadge(value = g.value.ifBlank { "×" }, size = 32.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(sName, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TextPrimary)
                                    Text("$subName · ${g.lessonNumber}-soat · ${g.gradeDate}", fontSize = 11.sp, color = TextMuted)
                                }
                                EditorialTag(
                                    text = if (g.syncStatus == "PENDING_DELETE") "O'chirish" else "Navbatda",
                                    fg = AmberBadge,
                                    bg = AmberBadgeBg,
                                    border = AmberBadgeBorder
                                )
                            }
                        }
                    }
                }
            }

            Text(
                text = "Ilovani yopsangiz ham baholar yo'qolmaydi. Akkauntdan chiqishdan oldin navbat bo'shashini kuting.",
                fontSize = 12.sp,
                color = TextMuted
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                EditorialButton(
                    text = "Yopish",
                    style = EditorialButtonStyle.OUTLINE,
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                )
                EditorialButton(
                    text = "Qayta urinish",
                    style = EditorialButtonStyle.CRIMSON,
                    onClick = {
                        onRetrySync()
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun EditorialPlaceholderScreen(
    title: String,
    subtitle: String,
    onBack: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().background(AppBackground)) {
        EditorialSubTopBar(title = title, subtitle = subtitle, onBack = onBack)
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Surface(
                color = CardBackground,
                border = BorderStroke(1.dp, BorderLight),
                shape = ShapeLg,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Construction, contentDescription = null, tint = OxfordSlate, modifier = Modifier.size(36.dp))
                    Text(title, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = TextPrimary)
                    Text(subtitle, fontSize = 13.sp, color = TextMuted, textAlign = TextAlign.Center)
                }
            }
        }
    }
}
