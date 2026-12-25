package uz.farzandim.parent.ui.screens.main

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.koin.androidx.compose.koinViewModel
import uz.farzandim.parent.R
import uz.farzandim.parent.data.local.entity.ChildEntity
import uz.farzandim.parent.ui.components.OfflineFloatingBar
import uz.farzandim.parent.ui.components.ParentBottomNavigationBar
import uz.farzandim.parent.ui.components.ParentBottomTab
import uz.farzandim.parent.ui.screens.ai.AiReportScreen
import uz.farzandim.parent.ui.screens.announcements.AnnouncementsScreen
import uz.farzandim.parent.ui.screens.balance.BalanceScreen
import uz.farzandim.parent.ui.screens.books.BooksScreen
import uz.farzandim.parent.ui.screens.clubs.ClubsScreen
import uz.farzandim.parent.ui.screens.comments.CommentsScreen
import uz.farzandim.parent.ui.screens.diary.DiaryScreen
import uz.farzandim.parent.ui.screens.dynamics.DynamicsScreen
import uz.farzandim.parent.ui.screens.games.GamesWebViewScreen
import uz.farzandim.parent.ui.screens.home.DashboardScreen
import uz.farzandim.parent.ui.screens.menu.MenuScreen
import uz.farzandim.parent.ui.screens.notifications.NotificationsScreen
import uz.farzandim.parent.ui.screens.settings.*
import uz.farzandim.parent.ui.theme.*
import uz.farzandim.parent.ui.viewmodel.AuthViewModel
import uz.farzandim.parent.ui.viewmodel.ParentViewModel
import uz.farzandim.parent.util.AppUpdateHelper
import uz.farzandim.parent.util.rememberIsOnline

enum class SubScreen(val titleRes: Int) {
    NONE(0),
    DYNAMICS(R.string.service_dynamics),
    BALANCE(R.string.service_balance),
    MENU(R.string.service_menu),
    ANNOUNCEMENTS(R.string.service_announcements),
    CLUBS(R.string.service_clubs),
    BOOKS(R.string.service_books),
    AI_REPORT(R.string.service_ai_report),
    GAMES(R.string.service_games),
    NOTIFICATIONS(0),
    UPDATES(0),
    CHILD_DETAIL(0),
    CHANGE_PIN(0),
    CHANGE_PASSWORD(0),
    HELP(0)
}

@Composable
fun MainContainerScreen(
    onLogout: () -> Unit,
    onAddAccount: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: ParentViewModel = koinViewModel(),
    authViewModel: AuthViewModel = koinViewModel()
) {
    val context = LocalContext.current
    var currentTab by remember { mutableStateOf(ParentBottomTab.HOME) }
    var currentSubScreen by remember { mutableStateOf(SubScreen.NONE) }
    var initialDynamicsSubject by remember { mutableStateOf<String?>(null) }
    var selectedChildForDetail by remember { mutableStateOf<ChildEntity?>(null) }
    var isUpdateAvailable by remember { mutableStateOf(false) }

    val unapprovedGradesCount by viewModel.unapprovedGradesCount.collectAsState()
    val unreadAnnouncementsCount by viewModel.unreadAnnouncementsCount.collectAsState()
    val selectedChildId by viewModel.selectedChildId.collectAsState()
    val children by viewModel.children.collectAsState()
    val lastSyncTimeMs by viewModel.lastSyncTimeMs.collectAsState()
    val savedAccounts by authViewModel.savedAccounts.collectAsState()
    val activeAccountKey by authViewModel.activeAccountKey.collectAsState()
    val availableSchools by authViewModel.availableSchools.collectAsState()
    val schoolName by authViewModel.schoolName.collectAsState()
    val passwordResetRequired by authViewModel.passwordResetRequired.collectAsState()
    val showPasswordChangePopup by authViewModel.showPasswordChangePopup.collectAsState()
    val lastLoginPassword by authViewModel.lastLoginPassword.collectAsState()
    val shouldShowPasswordPopup = showPasswordChangePopup &&
        passwordResetRequired &&
        currentSubScreen == SubScreen.NONE
    val passwordPopupProgress = remember { Animatable(1f) }
    val isOnline by rememberIsOnline()

    LaunchedEffect(shouldShowPasswordPopup) {
        if (shouldShowPasswordPopup) {
            passwordPopupProgress.snapTo(1f)
            passwordPopupProgress.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 7000, easing = LinearEasing)
            )
            authViewModel.dismissPasswordChangePopup()
        }
    }

    LaunchedEffect(Unit) {
        AppUpdateHelper.checkForUpdate(context) { state ->
            isUpdateAvailable = state.isUpdateAvailable
        }
    }

    val activeAccount = remember(savedAccounts, activeAccountKey) {
        savedAccounts.firstOrNull { it.accountKey == activeAccountKey } ?: savedAccounts.firstOrNull()
    }
    val fallbackSchoolId = remember(availableSchools, activeAccount) {
        availableSchools.firstOrNull {
            it.subdomain.equals(activeAccount?.subdomain, ignoreCase = true)
        }?.id
    }
    val showNormalSubScreen = currentSubScreen != SubScreen.NONE && currentSubScreen != SubScreen.GAMES

    BackHandler(enabled = showNormalSubScreen) {
        currentSubScreen = SubScreen.NONE
        initialDynamicsSubject = null
    }

    BackHandler(enabled = currentSubScreen == SubScreen.NONE && currentTab != ParentBottomTab.HOME) {
        currentTab = ParentBottomTab.HOME
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AppBackground)
    ) {
        Scaffold(
            contentWindowInsets = WindowInsets(0),
            modifier = Modifier
                .fillMaxSize()
                .background(AppBackground),
            bottomBar = {
                if (!showNormalSubScreen) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        AnimatedVisibility(visible = !isOnline) {
                            OfflineFloatingBar(
                                lastSyncTimeMs = lastSyncTimeMs,
                                onRetry = { viewModel.refreshInitialData() },
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                        }
                        ParentBottomNavigationBar(
                            currentTab = currentTab,
                            onTabSelected = { tab -> currentTab = tab },
                            unapprovedGradesCount = unapprovedGradesCount,
                            unreadCommentsCount = unreadAnnouncementsCount,
                            showProfileDot = isUpdateAvailable || passwordResetRequired
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showNormalSubScreen) {
                    when (currentSubScreen) {
                        SubScreen.DYNAMICS -> {
                            DynamicsScreen(
                                viewModel = viewModel,
                                initialSubject = initialDynamicsSubject,
                                onBack = {
                                    currentSubScreen = SubScreen.NONE
                                    initialDynamicsSubject = null
                                }
                            )
                        }
                        SubScreen.BALANCE -> {
                            BalanceScreen(
                                viewModel = viewModel,
                                onBack = { currentSubScreen = SubScreen.NONE }
                            )
                        }
                        SubScreen.MENU -> {
                            MenuScreen(
                                viewModel = viewModel,
                                onBack = { currentSubScreen = SubScreen.NONE }
                            )
                        }
                        SubScreen.ANNOUNCEMENTS -> {
                            AnnouncementsScreen(
                                viewModel = viewModel,
                                onBack = { currentSubScreen = SubScreen.NONE }
                            )
                        }
                        SubScreen.CLUBS -> {
                            ClubsScreen(
                                viewModel = viewModel,
                                onBack = { currentSubScreen = SubScreen.NONE }
                            )
                        }
                        SubScreen.BOOKS -> {
                            BooksScreen(
                                viewModel = viewModel,
                                onBack = { currentSubScreen = SubScreen.NONE }
                            )
                        }
                        SubScreen.AI_REPORT -> {
                            AiReportScreen(
                                viewModel = viewModel,
                                onBack = { currentSubScreen = SubScreen.NONE }
                            )
                        }
                        SubScreen.NOTIFICATIONS -> {
                            NotificationsScreen(
                                viewModel = viewModel,
                                onBack = { currentSubScreen = SubScreen.NONE },
                                onOpenDiary = {
                                    currentSubScreen = SubScreen.NONE
                                    currentTab = ParentBottomTab.DIARY
                                },
                                onOpenBalance = { currentSubScreen = SubScreen.BALANCE },
                                onOpenAnnouncements = { currentSubScreen = SubScreen.ANNOUNCEMENTS },
                                onOpenComments = {
                                    currentSubScreen = SubScreen.NONE
                                    currentTab = ParentBottomTab.COMMENTS
                                }
                            )
                        }
                        SubScreen.UPDATES -> {
                            UpdatesScreen(onBack = { currentSubScreen = SubScreen.NONE })
                        }
                        SubScreen.CHILD_DETAIL -> {
                            val targetChild = selectedChildForDetail ?: children.firstOrNull()
                            if (targetChild != null) {
                                ChildDetailScreen(
                                    child = targetChild,
                                    schoolName = schoolName,
                                    onBack = { currentSubScreen = SubScreen.NONE }
                                )
                            } else {
                                currentSubScreen = SubScreen.NONE
                            }
                        }
                        SubScreen.CHANGE_PIN -> {
                            ChangePinScreen(
                                authViewModel = authViewModel,
                                onBack = { currentSubScreen = SubScreen.NONE },
                                onSuccess = { currentSubScreen = SubScreen.NONE }
                            )
                        }
                        SubScreen.CHANGE_PASSWORD -> {
                            ChangePasswordScreen(
                                authViewModel = authViewModel,
                                onBack = { currentSubScreen = SubScreen.NONE },
                                initialOldPassword = lastLoginPassword.orEmpty()
                            )
                        }
                        SubScreen.HELP -> {
                            HelpScreen(
                                onBack = { currentSubScreen = SubScreen.NONE },
                                onOpenComments = {
                                    currentSubScreen = SubScreen.NONE
                                    currentTab = ParentBottomTab.COMMENTS
                                }
                            )
                        }
                        SubScreen.GAMES, SubScreen.NONE -> {}
                    }
                } else {
                    when (currentTab) {
                        ParentBottomTab.HOME -> {
                            DashboardScreen(
                                viewModel = viewModel,
                                onOpenDiary = { currentTab = ParentBottomTab.DIARY },
                                onOpenComments = { currentTab = ParentBottomTab.COMMENTS },
                                onOpenNotifications = { currentSubScreen = SubScreen.NOTIFICATIONS },
                                onOpenUpdates = { currentSubScreen = SubScreen.UPDATES },
                                onOpenDynamics = {
                                    initialDynamicsSubject = null
                                    currentSubScreen = SubScreen.DYNAMICS
                                },
                                onOpenSubjectDynamics = { subject ->
                                    initialDynamicsSubject = subject
                                    currentSubScreen = SubScreen.DYNAMICS
                                },
                                onOpenBalance = { currentSubScreen = SubScreen.BALANCE },
                                onOpenMenu = { currentSubScreen = SubScreen.MENU },
                                onOpenAnnouncements = { currentSubScreen = SubScreen.ANNOUNCEMENTS },
                                onOpenClubs = { currentSubScreen = SubScreen.CLUBS },
                                onOpenBooks = { currentSubScreen = SubScreen.BOOKS },
                                onOpenAiReport = { currentSubScreen = SubScreen.AI_REPORT },
                                onOpenGames = { currentSubScreen = SubScreen.GAMES },
                                onAddAccount = onAddAccount,
                                onLogout = onLogout,
                                authViewModel = authViewModel
                            )
                        }
                        ParentBottomTab.DIARY -> {
                            DiaryScreen(
                                viewModel = viewModel,
                                onOpenSubjectDynamics = { subject ->
                                    initialDynamicsSubject = subject
                                    currentSubScreen = SubScreen.DYNAMICS
                                },
                                onOpenBooks = { currentSubScreen = SubScreen.BOOKS },
                                onOpenDynamics = {
                                    initialDynamicsSubject = null
                                    currentSubScreen = SubScreen.DYNAMICS
                                },
                                onOpenComments = { currentTab = ParentBottomTab.COMMENTS }
                            )
                        }
                        ParentBottomTab.COMMENTS -> {
                            CommentsScreen(
                                viewModel = viewModel,
                                onOpenAnnouncements = { currentSubScreen = SubScreen.ANNOUNCEMENTS }
                            )
                        }
                        ParentBottomTab.SETTINGS -> {
                            SettingsScreen(
                                onLogout = onLogout,
                                onAddAccount = onAddAccount,
                                onOpenUpdates = { currentSubScreen = SubScreen.UPDATES },
                                onOpenChildDetail = { child ->
                                    selectedChildForDetail = child
                                    currentSubScreen = SubScreen.CHILD_DETAIL
                                },
                                onOpenChangePin = { currentSubScreen = SubScreen.CHANGE_PIN },
                                onOpenChangePassword = {
                                    authViewModel.dismissPasswordChangePopup()
                                    currentSubScreen = SubScreen.CHANGE_PASSWORD
                                },
                                onOpenHelp = { currentSubScreen = SubScreen.HELP },
                                authViewModel = authViewModel
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = shouldShowPasswordPopup,
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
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
                                authViewModel.dismissPasswordChangePopup()
                                currentSubScreen = SubScreen.CHANGE_PASSWORD
                            }
                            .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(modifier = Modifier.size(40.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(WarningOrangeBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Key,
                                    contentDescription = null,
                                    tint = WarningOrange,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 2.dp, y = (-2).dp)
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(BadgeRed)
                                    .border(1.5.dp, CardBackground, CircleShape)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Vaqtinchalik parolni almashtiring",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Profil → Parol bo'limida yangilashingiz mumkin",
                                fontSize = 12.5.sp,
                                color = TextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = IndigoContainer,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    authViewModel.dismissPasswordChangePopup()
                                    currentSubScreen = SubScreen.CHANGE_PASSWORD
                                }
                        ) {
                            Text(
                                text = "O'zgartirish",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = IndigoDark,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                        IconButton(
                            onClick = { authViewModel.dismissPasswordChangePopup() },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Yopish",
                                tint = TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(WarningOrangeBg)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(passwordPopupProgress.value)
                                .fillMaxHeight()
                                .background(WarningOrange)
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = currentSubScreen == SubScreen.GAMES,
            enter = slideInVertically(
                initialOffsetY = { it },
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
            ),
            exit = slideOutVertically(
                targetOffsetY = { it },
                animationSpec = tween(durationMillis = 240, easing = FastOutLinearInEasing)
            )
        ) {
            GamesWebViewScreen(
                activeAccount = activeAccount,
                selectedChildId = selectedChildId,
                fallbackSchoolId = fallbackSchoolId,
                onBack = { currentSubScreen = SubScreen.NONE }
            )
        }
    }
}
