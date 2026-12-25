package uz.farzandim.parent.ui.screens.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PersonAddAlt1
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.koin.androidx.compose.koinViewModel
import uz.farzandim.parent.R
import uz.farzandim.parent.data.local.entity.ParentGradeEntity
import uz.farzandim.parent.ui.components.*
import uz.farzandim.parent.ui.screens.diary.holidayAppliesToChild
import uz.farzandim.parent.ui.theme.*
import uz.farzandim.parent.ui.viewmodel.AuthViewModel
import uz.farzandim.parent.ui.viewmodel.ParentViewModel
import uz.farzandim.parent.util.AppUpdateHelper
import uz.farzandim.parent.util.AppUpdateState
import uz.farzandim.parent.util.DiaryDateHelper
import java.util.Calendar
import kotlin.math.abs

private fun formatSom(amount: Double): String {
    val sign = if (amount < 0) "−" else ""
    val digits = abs(amount).toLong().toString().reversed().chunked(3).joinToString(" ").reversed()
    return "$sign$digits"
}

private data class TodayLesson(
    val number: Int,
    val subject: String,
    val topic: String?,
    val homework: String?,
    val teacherName: String?,
    val room: String?,
    val startTime: String?,
    val endTime: String?,
    val grade: ParentGradeEntity?,
    val behaviorGrade: ParentGradeEntity?,
    val attendanceGrade: ParentGradeEntity?,
    val hasTeacherComment: Boolean,
    val hasParentCommentOnly: Boolean = false
)

/**
 * Maket 2.1–2.9:
 * Asosiy sahifa, farzand tanlagich (2.2), hisoblar (2.3), bildirishnoma qo'ng'irog'i (2.4),
 * tepada 5s avto-yopiluvchi yangilanish xabari (2.5), skelet yuklanish (2.6),
 * dam olish kuni (2.8), va farzand biriktirilmagan holat (2.9).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: ParentViewModel,
    onOpenDiary: () -> Unit,
    onOpenComments: () -> Unit,
    onOpenNotifications: () -> Unit = {},
    onOpenUpdates: () -> Unit = {},
    onOpenDynamics: () -> Unit,
    onOpenSubjectDynamics: (String) -> Unit = { onOpenDynamics() },
    onOpenBalance: () -> Unit,
    onOpenMenu: () -> Unit,
    onOpenAnnouncements: () -> Unit,
    onOpenClubs: () -> Unit,
    onOpenBooks: () -> Unit,
    onOpenAiReport: () -> Unit,
    onOpenGames: () -> Unit = {},
    onAddAccount: () -> Unit = {},
    onLogout: () -> Unit = {},
    authViewModel: AuthViewModel = koinViewModel(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    val children by viewModel.children.collectAsState()
    val selectedChildId by viewModel.selectedChildId.collectAsState()
    val selectedChild by viewModel.selectedChild.collectAsState()
    val unreadAnnouncementsCount by viewModel.unreadAnnouncementsCount.collectAsState()
    val unapprovedGradesCount by viewModel.unapprovedGradesCount.collectAsState()
    val allGrades by viewModel.grades.collectAsState()
    val schedule by viewModel.schedule.collectAsState()
    val holidays by viewModel.holidays.collectAsState()
    val comments by viewModel.comments.collectAsState()
    val activeChatMessages by viewModel.activeChatMessages.collectAsState()
    val isChatLoading by viewModel.isChatLoading.collectAsState()
    val currentUserId by viewModel.currentUserId.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val gateAttendance by viewModel.gateAttendance.collectAsState()

    val savedAccounts by authViewModel.savedAccounts.collectAsState()
    val activeAccountKey by authViewModel.activeAccountKey.collectAsState()
    val schoolName by authViewModel.schoolName.collectAsState()
    val userPassport by authViewModel.userPassport.collectAsState()
    val showPasswordChangePopup by authViewModel.showPasswordChangePopup.collectAsState()
    val passwordResetRequired by authViewModel.passwordResetRequired.collectAsState()
    val isPasswordPopupBlockingToast = showPasswordChangePopup && passwordResetRequired

    var showAccountSheet by remember { mutableStateOf(false) }
    var showChildSheet by remember { mutableStateOf(false) }
    var showGateHistorySheet by remember { mutableStateOf(false) }
    var updateState by remember { mutableStateOf(AppUpdateState()) }
    var showUpdateToast by remember { mutableStateOf(false) }
    val toastProgress = remember { Animatable(1f) }

    var selectedGradeForDetail by remember { mutableStateOf<TodayLesson?>(null) }
    var selectedLessonForDetail by remember { mutableStateOf<TodayLesson?>(null) }
    var selectedGradeForChat by remember { mutableStateOf<ParentGradeEntity?>(null) }
    var copiedPassport by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        AppUpdateHelper.checkForUpdate(context) { state ->
            updateState = state
            if (state.isUpdateAvailable && !AppUpdateHelper.hasDismissedUpdateModalInSession) {
                showUpdateToast = true
            }
        }
    }

    // 2.5: Tepada 5 soniyada yo'qoluvchi yangilanish xabari
    LaunchedEffect(showUpdateToast, isPasswordPopupBlockingToast) {
        if (showUpdateToast && !isPasswordPopupBlockingToast) {
            toastProgress.snapTo(1f)
            toastProgress.animateTo(0f, animationSpec = tween(durationMillis = 5000, easing = LinearEasing))
            AppUpdateHelper.hasDismissedUpdateModalInSession = true
            showUpdateToast = false
        }
    }

    val today = remember { Calendar.getInstance() }
    val todayIso = remember { DiaryDateHelper.toIsoDateStr(today) }
    val todayDow = ((today.get(Calendar.DAY_OF_WEEK) + 5) % 7) + 1 // 1..7 (Du..Yak)
    val todayHoliday = remember(holidays, todayIso, selectedChild) {
        holidays.firstOrNull {
            it.holidayDate == todayIso && holidayAppliesToChild(
                targetClassesJson = it.targetClassesJson,
                targetLevelsJson = it.targetLevelsJson,
                classId = selectedChild?.classId,
                classLevel = selectedChild?.classLevel
            )
        }
    }

    val teacherCommentedGradeIds = remember(comments, currentUserId) {
        comments.filter { !it.isFromParent(currentUserId) }.mapNotNull { it.gradeId }.toSet()
    }
    val parentOnlyCommentedGradeIds = remember(comments, currentUserId, teacherCommentedGradeIds) {
        comments.filter { it.isFromParent(currentUserId) }.mapNotNull { it.gradeId }.toSet() - teacherCommentedGradeIds
    }

    val todayRows = remember(schedule, allGrades, todayIso, todayDow, teacherCommentedGradeIds, parentOnlyCommentedGradeIds) {
        val dayGrades = allGrades.filter { it.gradeDate == todayIso }
        schedule.filter { it.dayOfWeek == todayDow }
            .sortedBy { it.lessonNumber }
            .map { sched ->
                val isSubject = { g: ParentGradeEntity ->
                    (g.subjectId != null && g.subjectId == sched.subjectId) ||
                        g.subjectName.trim().equals(sched.subjectName.trim(), ignoreCase = true)
                }
                val isLesson = { g: ParentGradeEntity ->
                    g.lessonNumber == null || g.lessonNumber == 0 || g.lessonNumber == sched.lessonNumber
                }
                val mastery = dayGrades.firstOrNull {
                    (it.gradeType == "MASTERY" || it.gradeType == "DAILY") && isSubject(it) && isLesson(it)
                } ?: dayGrades.firstOrNull {
                    (it.gradeType == "MASTERY" || it.gradeType == "DAILY") && isSubject(it)
                }
                val behavior = dayGrades.firstOrNull { it.gradeType == "BEHAVIOR" && isSubject(it) && isLesson(it) }
                val attendance = dayGrades.firstOrNull { it.gradeType == "ATTENDANCE" && isSubject(it) && isLesson(it) }
                TodayLesson(
                    number = sched.lessonNumber,
                    subject = sched.subjectName,
                    topic = sched.topicName?.takeIf { it.isNotBlank() && it != "Dars mashg'uloti" },
                    homework = sched.homework,
                    teacherName = sched.teacherName,
                    room = sched.room,
                    startTime = sched.startTime?.take(5),
                    endTime = sched.endTime?.take(5),
                    grade = mastery,
                    behaviorGrade = behavior,
                    attendanceGrade = attendance,
                    hasTeacherComment = mastery != null && mastery.id in teacherCommentedGradeIds,
                    hasParentCommentOnly = mastery != null && mastery.id in parentOnlyCommentedGradeIds
                )
            }
    }

    val nextLessonLabel = remember(schedule, todayDow) {
        if (schedule.isEmpty()) null
        else {
            val dayNames = mapOf(1 to "Dushanba", 2 to "Seshanba", 3 to "Chorshanba", 4 to "Payshanba", 5 to "Juma", 6 to "Shanba")
            val next = (1..6).firstNotNullOfOrNull { offset ->
                val targetDow = ((todayDow - 1 + offset) % 7) + 1
                schedule.filter { it.dayOfWeek == targetDow }.minByOrNull { it.lessonNumber }
            }
            next?.let {
                val day = dayNames[it.dayOfWeek] ?: ""
                val time = it.startTime?.take(5)?.let { t -> ", $t" }.orEmpty()
                "Keyingi dars: $day$time · ${it.subjectName}"
            }
        }
    }

    val gradeAverage = remember(allGrades) {
        val nums = allGrades.filter {
            (it.gradeType == "MASTERY" || it.gradeType == "DAILY") && (it.numericValue ?: 0.0) in 1.0..5.0
        }.mapNotNull { it.numericValue }
        if (nums.isEmpty()) "" else String.format(java.util.Locale.US, "%.1f", nums.average())
    }
    val balance = selectedChild?.balance ?: 0.0

    Box(modifier = modifier.fillMaxSize().background(AppBackground).statusBarsPadding()) {
        when {
            // 2.6 Skelet yuklanish
            isLoading && children.isEmpty() -> {
                DashboardSkeletonScreen()
            }
            // 2.9 Farzand biriktirilmagan
            !isLoading && children.isEmpty() -> {
                NoChildLinkedScreen(
                    passport = userPassport,
                    copied = copiedPassport,
                    onCopy = { text ->
                        clipboard.setText(AnnotatedString(text))
                        copiedPassport = true
                    },
                    onRetry = { viewModel.refreshInitialData() },
                    onSwitchAccount = {
                        if (savedAccounts.size > 1) showAccountSheet = true else onLogout()
                    }
                )
            }
            else -> {
                PullToRefreshBox(
                    isRefreshing = isLoading,
                    onRefresh = { viewModel.refreshInitialData() },
                    modifier = Modifier.fillMaxSize()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(AppBackground)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp)
                            .padding(top = 12.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Top bar: Child switcher pill + Notification bell
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = CardBackground,
                                border = BorderStroke(1.dp, BorderLight),
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(24.dp))
                                    .clickable {
                                        if (children.size > 1) showChildSheet = true else showAccountSheet = true
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 6.dp, end = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(IndigoPrimary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = selectedChild?.firstName?.firstOrNull()?.uppercase() ?: "F",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = selectedChild?.firstName ?: stringResource(id = R.string.app_name),
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = TextPrimary
                                        )
                                        selectedChild?.className?.takeIf { it.isNotBlank() && it != "Sinf" }?.let {
                                            Text(text = "$it sinf", fontSize = 12.sp, color = TextMuted)
                                        }
                                    }
                                    Icon(
                                        imageVector = Icons.Default.UnfoldMore,
                                        contentDescription = stringResource(id = R.string.switch_account_title),
                                        tint = TextMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.weight(1f))

                            val hasNotifications = unreadAnnouncementsCount > 0 || unapprovedGradesCount > 0
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(CardBackground)
                                    .border(1.dp, BorderLight, CircleShape)
                                    .clickable { onOpenNotifications() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.NotificationsNone,
                                    contentDescription = "Bildirishnomalar",
                                    tint = TextPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                                if (hasNotifications) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(top = 10.dp, end = 11.dp)
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(WarningOrange)
                                            .border(2.dp, CardBackground, CircleShape)
                                    )
                                }
                            }
                        }

                        val gate = gateAttendance
                        if (gate != null && gate.enabled && gate.mapped) {
                            ParentGateCard(
                                gate = gate,
                                childName = selectedChild?.firstName ?: "O'quvchi",
                                onOpenHistory = { showGateHistorySheet = true }
                            )
                        }

                        val isDayOff = todayHoliday != null || todayDow == 7

                        // Sana va sarlavha
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = DiaryDateHelper.formatDayLabel(today),
                                    fontSize = 13.sp,
                                    color = TextMuted
                                )
                                Text(
                                    text = if (isDayOff) "Bugun dars yo'q" else "Bugungi darslar",
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                            }
                            if (!isDayOff) {
                                Text(
                                    text = stringResource(id = R.string.nav_diary),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = IndigoPrimary,
                                    modifier = Modifier
                                        .heightIn(min = 36.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onOpenDiary() }
                                        .padding(horizontal = 6.dp)
                                        .wrapContentHeight(Alignment.CenterVertically)
                                )
                            }
                        }

                        // 2.8 Bugun dam olish kuni yoki 2.1 Bugungi darslar kartasi
                        if (isDayOff) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = CardBackground,
                                border = BorderStroke(1.dp, BorderLight),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 18.dp, vertical = 22.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(CircleShape)
                                            .background(GradeAmberBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.WbSunny,
                                            contentDescription = null,
                                            tint = GradeAmber,
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }
                                    Text(
                                        text = todayHoliday?.name ?: "Dam olish kuni",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = nextLessonLabel ?: stringResource(id = R.string.holiday_banner),
                                        fontSize = 14.sp,
                                        color = TextSecondary,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = CardBackground,
                                border = BorderStroke(1.dp, BorderLight),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column {
                                    if (todayRows.isEmpty()) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(24.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = stringResource(id = R.string.no_lessons),
                                                fontSize = 14.sp,
                                                color = TextMuted,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    } else {
                                        todayRows.forEachIndexed { index, lesson ->
                                            if (index > 0) HorizontalDivider(color = BorderLight)
                                            TodayLessonRow(
                                                lesson = lesson,
                                                onClick = {
                                                    if (lesson.grade != null) {
                                                        selectedGradeForDetail = lesson
                                                        viewModel.loadGradeChat(lesson.grade.id)
                                                    } else {
                                                        selectedLessonForDetail = lesson
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Xizmatlar bloki
                        QuickActionGrid(
                            onOpenDynamics = onOpenDynamics,
                            onOpenBalance = onOpenBalance,
                            onOpenMenu = onOpenMenu,
                            onOpenAnnouncements = onOpenAnnouncements,
                            onOpenClubs = onOpenClubs,
                            onOpenBooks = onOpenBooks,
                            onOpenAiReport = onOpenAiReport,
                            onOpenGames = onOpenGames,
                            dynamicsSub = gradeAverage,
                            balanceSub = if (balance != 0.0) formatSom(balance) else "",
                            balanceNegative = balance < 0,
                            announcementsSub = if (unreadAnnouncementsCount > 0) "$unreadAnnouncementsCount yangi" else ""
                        )
                    }
                }
            }
        }

        // 2.5 Yangilanish xabari — tepada, 5 soniyada yo'qoladi
        AnimatedVisibility(
            visible = showUpdateToast && updateState.isUpdateAvailable && !isPasswordPopupBlockingToast,
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CardBackground,
                border = BorderStroke(1.dp, BorderLight),
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showUpdateToast = false
                                AppUpdateHelper.hasDismissedUpdateModalInSession = true
                                onOpenUpdates()
                            }
                            .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CardBackground,
                            border = BorderStroke(1.dp, BorderLight),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_logo),
                                contentDescription = null,
                                modifier = Modifier.padding(4.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(id = R.string.update_available_title),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = "Yangilash uchun bosing",
                                fontSize = 12.5.sp,
                                color = TextSecondary
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = IndigoContainer,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    showUpdateToast = false
                                    AppUpdateHelper.hasDismissedUpdateModalInSession = true
                                    onOpenUpdates()
                                }
                        ) {
                            Text(
                                text = "Ko'rish",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = IndigoDark,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                AppUpdateHelper.hasDismissedUpdateModalInSession = true
                                showUpdateToast = false
                            },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Yopish", tint = TextMuted, modifier = Modifier.size(18.dp))
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(IndigoContainer)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(toastProgress.value)
                                .fillMaxHeight()
                                .background(IndigoPrimary)
                        )
                    }
                }
            }
        }
    }

    // Turniket tarixi modal
    val activeGate = gateAttendance
    if (showGateHistorySheet && activeGate != null) {
        GateHistoryBottomSheet(
            childName = selectedChild?.firstName ?: "O'quvchi",
            history = activeGate.history,
            onDismiss = { showGateHistorySheet = false }
        )
    }

    // 2.2 Farzandni almashtirish (Kimni ko'ramiz?)
    if (showChildSheet) {
        val childAvatarStyles = listOf(
            IndigoPrimary to Color.White,
            PinkTileBg to PinkTileFg,
            GradeMintBg to GradeMintText,
            GradeAmberBg to GradeAmberText
        )
        ModalBottomSheet(
            onDismissRequest = { showChildSheet = false },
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
                Text(
                    text = "Kimni ko'ramiz?",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    children.forEachIndexed { idx, child ->
                        val selected = child.id == selectedChildId
                        val (avatarBg, avatarFg) = childAvatarStyles[idx % childAvatarStyles.size]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) IndigoContainer else Color.Transparent)
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) IndigoPrimary else BorderLight,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    viewModel.selectChild(child.id)
                                    showChildSheet = false
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(avatarBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = child.firstName.firstOrNull()?.uppercase() ?: "O",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = avatarFg
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${child.firstName} ${child.lastName}".trim(),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                val sub = listOfNotNull(
                                    child.className?.takeIf { it.isNotBlank() }?.let { "$it sinf" },
                                    schoolName?.takeIf { it.isNotBlank() }
                                ).joinToString(" · ")
                                if (sub.isNotEmpty()) {
                                    Text(text = sub, fontSize = 12.5.sp, color = TextSecondary)
                                }
                            }
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Tanlangan",
                                    tint = IndigoPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = BorderLight)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            showChildSheet = false
                            showAccountSheet = true
                        }
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(ChipNeutralBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.SwapHoriz, null, tint = Color(0xFF374151), modifier = Modifier.size(20.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Boshqa maktab hisobi", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
                        Text("Farzandingiz boshqa maktabda o'qisa", fontSize = 12.5.sp, color = TextSecondary)
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = TextHint, modifier = Modifier.size(20.dp))
                }
            }
        }
    }

    if (showAccountSheet) {
        AccountSwitcherBottomSheet(
            accounts = savedAccounts,
            activeAccountKey = activeAccountKey,
            onSelectAccount = { accountKey ->
                showAccountSheet = false
                authViewModel.switchAccount(accountKey)
            },
            onAddAccount = {
                showAccountSheet = false
                onAddAccount()
            },
            onRemoveAccount = { accountKey -> authViewModel.removeAccount(accountKey) },
            onDismiss = { showAccountSheet = false },
            onBack = if (children.size > 1) {
                {
                    showAccountSheet = false
                    showChildSheet = true
                }
            } else null
        )
    }

    // K-Baho tafsilot oynasi (bugungi darsdan bosilganda)
    selectedGradeForDetail?.let { lesson ->
        val grade = lesson.grade ?: return@let
        GradeDetailBottomSheet(
            grade = grade,
            topicName = lesson.topic,
            behaviorGrade = lesson.behaviorGrade,
            attendanceGrade = lesson.attendanceGrade,
            allGrades = allGrades,
            gradeComments = activeChatMessages,
            currentUserId = currentUserId,
            onApproveGrade = { viewModel.approveGrade(it) },
            onOpenChat = {
                selectedGradeForDetail = null
                selectedGradeForChat = grade
                viewModel.loadGradeChat(grade.id)
            },
            onOpenSubjectDynamics = { subj ->
                selectedGradeForDetail = null
                onOpenSubjectDynamics(subj)
            },
            onDismiss = {
                selectedGradeForDetail = null
                viewModel.clearActiveChat()
            }
        )
    }

    // K-Dars tafsilot oynasi (baholanmagan dars bosilganda)
    selectedLessonForDetail?.let { lesson ->
        LessonDetailBottomSheet(
            row = DiaryRowData(
                lessonNumber = lesson.number,
                subjectName = lesson.subject,
                teacherName = lesson.teacherName,
                homework = lesson.homework,
                topicName = lesson.topic,
                masteryGrade = lesson.grade,
                behaviorGrade = lesson.behaviorGrade,
                attendanceGrade = lesson.attendanceGrade,
                startTime = lesson.startTime
            ),
            room = lesson.room,
            endTime = lesson.endTime,
            onDismiss = { selectedLessonForDetail = null }
        )
    }

    // Chat Bottom Sheet from GradeDetail
    selectedGradeForChat?.let { grade ->
        GradeCommentBottomSheet(
            grade = grade,
            messages = activeChatMessages,
            isLoading = isChatLoading,
            currentUserId = currentUserId,
            onDismiss = {
                selectedGradeForChat = null
                viewModel.clearActiveChat()
            },
            onSendComment = { gradeId, content -> viewModel.createGradeComment(gradeId, content) },
            onSendWithResult = { gradeId, content, onDone ->
                viewModel.createGradeComment(gradeId, content, onDone)
            }
        )
    }
}

@Composable
private fun TodayLessonRow(lesson: TodayLesson, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(ChipNeutralBg),
            contentAlignment = Alignment.Center
        ) {
            Text(lesson.number.toString(), fontSize = 12.sp, fontWeight = FontWeight.Medium, color = TextSecondary)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = lesson.subject,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (lesson.hasTeacherComment) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = null,
                        tint = WarningOrange,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "O'qituvchi izohi bor",
                        fontSize = 12.5.sp,
                        color = WarningOrange,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else if (lesson.hasParentCommentOnly) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = null,
                        tint = IndigoPrimary,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Sizning izohingiz bor",
                        fontSize = 12.5.sp,
                        color = IndigoPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                val sub = lesson.topic ?: lesson.startTime?.let { "$it da boshlanadi" }
                if (sub != null) {
                    Text(
                        text = sub,
                        fontSize = 12.5.sp,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        val g = lesson.grade
        if (g != null) {
            GradeSquare(value = g.value, isNew = !g.approvedByParent, isSeen = g.approvedByParent)
        } else {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(AppBackground),
                contentAlignment = Alignment.Center
            ) {
                Text("—", fontSize = 15.sp, color = TextMuted)
            }
        }
    }
}

/**
 * Maket 2.6 "Yuklanmoqda" (`B-Yuklanish.dc.html`): Skelet ekran.
 */
@Composable
private fun DashboardSkeletonScreen() {
    val barBg = BorderLight
    val rowPlaceholderBg = Color(0xFFEEF0F4)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.width(150.dp).height(48.dp).clip(RoundedCornerShape(24.dp)).background(barBg))
            Box(modifier = Modifier.size(48.dp).clip(CircleShape).background(barBg))
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(modifier = Modifier.width(130.dp).height(12.dp).clip(RoundedCornerShape(6.dp)).background(barBg))
            Box(modifier = Modifier.width(200.dp).height(22.dp).clip(RoundedCornerShape(8.dp)).background(barBg))
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = CardBackground,
            border = BorderStroke(1.dp, BorderLight),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                repeat(4) { idx ->
                    if (idx > 0) HorizontalDivider(color = DividerSoft)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(modifier = Modifier.size(24.dp).clip(CircleShape).background(rowPlaceholderBg))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(modifier = Modifier.fillMaxWidth(0.45f).height(12.dp).clip(RoundedCornerShape(6.dp)).background(rowPlaceholderBg))
                            Box(modifier = Modifier.fillMaxWidth(0.6f).height(10.dp).clip(RoundedCornerShape(5.dp)).background(rowPlaceholderBg))
                        }
                        Box(modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(rowPlaceholderBg))
                    }
                }
            }
        }

        Box(modifier = Modifier.width(90.dp).height(16.dp).clip(RoundedCornerShape(6.dp)).background(barBg))

        repeat(3) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                repeat(3) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CardBackground,
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier.weight(1f).aspectRatio(1f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Box(modifier = Modifier.size(44.dp).clip(RoundedCornerShape(13.dp)).background(rowPlaceholderBg))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Maket 2.9 "Farzand biriktirilmagan" (`B-FarzandYoq.dc.html`).
 */
@Composable
private fun NoChildLinkedScreen(
    passport: String?,
    copied: Boolean,
    onCopy: (String) -> Unit,
    onRetry: () -> Unit,
    onSwitchAccount: () -> Unit
) {
    val masked = remember(passport) {
        val clean = passport?.trim().orEmpty()
        if (clean.length >= 6) "${clean.take(2)} ***${clean.takeLast(4)}" else clean.ifBlank { "Kiritilmagan" }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Spacer(modifier = Modifier.height(64.dp))

        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(CircleShape)
                .background(IndigoContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.PersonAddAlt1, contentDescription = null, tint = IndigoPrimary, modifier = Modifier.size(44.dp))
        }

        Text(
            text = "Farzand hali bog'lanmagan",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Hisobingiz ochildi, lekin unga o'quvchi biriktirilmagan. Buni sinf rahbari bir daqiqada qiladi.",
            fontSize = 14.sp,
            color = TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 310.dp)
        )

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = CardBackground,
            border = BorderStroke(1.dp, BorderLight),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Sinf rahbariga ayting:", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(AppBackground)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Pasport: $masked", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF374151))
                        Text("Farzand: ism-familiyasi va sinfi", fontSize = 13.sp, color = Color(0xFF374151))
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CardBackground,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onCopy("Pasport: ${passport ?: masked}") }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (copied) Icons.Default.Check else Icons.Default.ContentCopy,
                                contentDescription = "Nusxalash",
                                tint = if (copied) GradeMint else TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        Button(
            onClick = onRetry,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text("Qayta tekshirish", fontSize = 16.sp, fontWeight = FontWeight.Medium, color = Color.White)
        }

        TextButton(
            onClick = onSwitchAccount,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text("Boshqa hisob bilan kirish", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Color(0xFF374151))
        }
    }
}
