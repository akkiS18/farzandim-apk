package uz.farzandim.teacher.ui.screens.main

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import uz.farzandim.teacher.BuildConfig
import uz.farzandim.teacher.ui.components.*
import uz.farzandim.teacher.ui.navigation.Screen
import uz.farzandim.teacher.ui.screens.home.HomeScreen
import uz.farzandim.teacher.ui.screens.journal.JournalScreen
import uz.farzandim.teacher.ui.screens.schedule.ScheduleTabScreen
import uz.farzandim.teacher.ui.theme.*
import uz.farzandim.teacher.ui.viewmodel.*
import uz.farzandim.teacher.util.AppUpdateHelper
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun MainScreen(
    authViewModel: AuthViewModel = koinViewModel(),
    homeViewModel: HomeViewModel = koinViewModel(),
    journalViewModel: JournalViewModel = koinViewModel(),
    scheduleTabViewModel: ScheduleTabViewModel = koinViewModel(),
    unapprovedGradesViewModel: UnapprovedGradesViewModel = koinViewModel(),
    onNavigateDrawerRoute: (String) -> Unit,
    onOpenComment: (gradeId: String, studentName: String, className: String, subjectName: String, date: String) -> Unit,
    onLogout: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Bosh sahifa, 1: Jurnal, 2: Jadval
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var showOfflineQueueSheet by remember { mutableStateOf(false) }
    val context = LocalContext.current
    var isUpdateAvailable by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        AppUpdateHelper.checkForUpdate(context) { state ->
            isUpdateAvailable = state.isUpdateAvailable
        }
    }

    val teacherName by authViewModel.userFullName.collectAsState()
    val teacherFirstName by authViewModel.userFirstName.collectAsState()
    val userRole by authViewModel.userRole.collectAsState()
    val schoolName by authViewModel.currentSchoolName.collectAsState()
    val currentBaseUrl by authViewModel.baseUrl.collectAsState()
    val syncState by journalViewModel.syncState.collectAsState()
    val lastSyncedAt by journalViewModel.lastSyncedAt.collectAsState()
    val pendingQueueGrades by journalViewModel.pendingQueueGrades.collectAsState()
    val conflictGradesList by journalViewModel.conflictGradesList.collectAsState()
    val unapprovedCount by unapprovedGradesViewModel.unapprovedCount.collectAsState()
    val unreadCommentsCount by homeViewModel.unreadCommentsCount.collectAsState()

    val classes by journalViewModel.classes.collectAsState()
    val subjects by journalViewModel.subjects.collectAsState()
    val students by journalViewModel.students.collectAsState()
    val selectedClassId by journalViewModel.selectedClassId.collectAsState()
    val selectedSubjectId by journalViewModel.selectedSubjectId.collectAsState()

    val hasMainClass = remember(classes, userRole) {
        userRole == "ADMIN" || userRole == "MAIN_TEACHER" || classes.any { it.isMainTeacher }
    }

    val roleSubtitle = remember(classes, userRole) {
        val mainCls = classes.firstOrNull { it.isMainTeacher }
        when {
            mainCls != null -> "O'qituvchi · ${mainCls.name} sinf rahbari"
            userRole == "ADMIN" -> "Maktab ma'muri"
            else -> "Fan o'qituvchisi"
        }
    }

    BackHandler(enabled = drawerState.isOpen || selectedTab != 0 || selectedClassId != null || selectedSubjectId != null) {
        when {
            drawerState.isOpen -> scope.launch { drawerState.close() }
            selectedTab == 1 && selectedSubjectId != null -> journalViewModel.clearSubject()
            selectedTab == 1 && selectedClassId != null -> journalViewModel.clearClass()
            selectedTab != 0 -> selectedTab = 0
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerShape = RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp),
                drawerContainerColor = CardBackground,
                modifier = Modifier.width(328.dp)
            ) {
                TeacherDrawerContent(
                    teacherName = teacherName,
                    roleSubtitle = roleSubtitle,
                    schoolName = schoolName,
                    lastSyncedAt = lastSyncedAt,
                    hasMainClass = hasMainClass,
                    unapprovedCount = unapprovedCount,
                    unreadCommentsCount = unreadCommentsCount,
                    isUpdateAvailable = isUpdateAvailable,
                    selectedTab = selectedTab,
                    onSelectBottomTab = { tab ->
                        scope.launch { drawerState.close() }
                        selectedTab = tab
                    },
                    onNavigateRoute = { route ->
                        scope.launch { drawerState.close() }
                        onNavigateDrawerRoute(route)
                    },
                    onLogout = {
                        scope.launch { drawerState.close() }
                        authViewModel.logout(onLogout)
                    }
                )
            }
        }
    ) {
        Scaffold(
            topBar = {
                val title = when (selectedTab) {
                    1 -> "Sinf jurnali"
                    2 -> "Dars jadvali"
                    else -> "Bosh sahifa"
                }
                EditorialTopBar(
                    title = title,
                    subtitle = schoolName,
                    teacherName = teacherName,
                    syncState = syncState,
                    unapprovedCount = unapprovedCount,
                    profileBadgeCount = if (isUpdateAvailable) 1 else 0,
                    currentBaseUrl = currentBaseUrl,
                    onMenuClick = { scope.launch { drawerState.open() } },
                    onSyncClick = { showOfflineQueueSheet = true },
                    onBellClick = { onNavigateDrawerRoute(Screen.UnapprovedGrades.route) },
                    onAvatarClick = { onNavigateDrawerRoute(Screen.Settings.route) }
                )
            },
            bottomBar = {
                EditorialBottomNav(
                    selectedTab = selectedTab,
                    onSelectTab = { selectedTab = it }
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (selectedTab) {
                    0 -> HomeScreen(
                        teacherFirstName = teacherFirstName,
                        viewModel = homeViewModel,
                        onLessonClick = { classId, subjectId, lessonNumber, date ->
                            journalViewModel.selectLesson(classId, subjectId, lessonNumber, date)
                            selectedTab = 1
                        },
                        onOpenClassJournal = { classId ->
                            journalViewModel.selectClass(classId)
                            selectedTab = 1
                        },
                        onOpenJournalTab = { selectedTab = 1 },
                        onOpenScheduleTab = { selectedTab = 2 }
                    )
                    1 -> JournalScreen(
                        viewModel = journalViewModel,
                        onOpenComment = onOpenComment,
                        onOpenLessonPlans = { onNavigateDrawerRoute(Screen.LessonPlans.route) },
                        onOpenScheduleTab = { selectedTab = 2 }
                    )
                    else -> ScheduleTabScreen(
                        viewModel = scheduleTabViewModel,
                        onOpenLessonInJournal = { classId, subjectId, lessonNumber, date ->
                            journalViewModel.selectLesson(classId, subjectId, lessonNumber, date)
                            selectedTab = 1
                        }
                    )
                }

                // Yangi versiya xabari - parents ilovasidagi kabi faqat bosh sahifada
                if (selectedTab == 0) {
                    AppUpdateToast(
                        isUpdateAvailable = isUpdateAvailable,
                        onOpenUpdates = { onNavigateDrawerRoute(Screen.Updates.route) },
                        modifier = Modifier.align(Alignment.TopCenter)
                    )
                }
            }
        }
    }

    if (showOfflineQueueSheet) {
        val subjMap = remember(subjects) { subjects.associate { it.id to it.name } }
        val studMap = remember(students) { students.associate { it.id to "${it.lastName} ${it.firstName}" } }
        OfflineQueueSheet(
            pendingGrades = pendingQueueGrades,
            conflictGrades = conflictGradesList,
            lastSyncedAt = lastSyncedAt,
            subjectNames = subjMap,
            studentNames = studMap,
            onDismiss = { showOfflineQueueSheet = false },
            onRetrySync = { journalViewModel.triggerManualSync() },
            onResolveConflict = {
                showOfflineQueueSheet = false
                selectedTab = 1
            }
        )
    }
}

@Composable
private fun EditorialBottomNav(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit
) {
    val items = listOf(
        Triple(0, "Bosh sahifa", Icons.Default.Home),
        Triple(1, "Jurnal", Icons.Default.MenuBook),
        Triple(2, "Jadval", Icons.Default.CalendarMonth)
    )

    Surface(color = CardBackground) {
        Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding()) {
            HorizontalDivider(thickness = 1.dp, color = BorderLight)
            Row(modifier = Modifier.fillMaxWidth().height(72.dp)) {
                items.forEach { (idx, label, icon) ->
                    val on = selectedTab == idx
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(if (on) OxfordSlate else CardBackground)
                            .clickable { onSelectTab(idx) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = if (on) Color.White else TextMuted,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = label,
                            fontSize = 12.sp,
                            fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                            color = if (on) Color.White else TextMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TeacherDrawerContent(
    teacherName: String,
    roleSubtitle: String,
    schoolName: String,
    lastSyncedAt: Long?,
    hasMainClass: Boolean,
    unapprovedCount: Int,
    unreadCommentsCount: Int,
    isUpdateAvailable: Boolean,
    selectedTab: Int,
    onSelectBottomTab: (Int) -> Unit,
    onNavigateRoute: (String) -> Unit,
    onLogout: () -> Unit
) {
    val initials = remember(teacherName) {
        teacherName.split(" ").filter { it.isNotBlank() }.take(2)
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }.joinToString("").ifEmpty { "O'" }
    }
    val syncStr = remember(lastSyncedAt) {
        lastSyncedAt?.let { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(it)) } ?: "—"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
    ) {
        // Dark Oxford Header (v2)
        Surface(color = OxfordSlate, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(HarvardCrimson),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(initials, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            teacherName,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            roleSubtitle,
                            fontSize = 11.sp,
                            color = Color(0xFFCBD5E1),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                        shape = ShapeMd,
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.School, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                            Text(
                                schoolName.ifBlank { "Maktab" },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Surface(
                        color = Color.White.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, Color(0xFFA7F3D0).copy(alpha = 0.4f)),
                        shape = ShapePill
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = Color(0xFFA7F3D0), modifier = Modifier.size(12.dp))
                            Text(syncStr, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFA7F3D0))
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        DrawerRow(Icons.Default.Dashboard, "Dashboard", isActive = selectedTab == 0) { onSelectBottomTab(0) }

        DrawerSectionLabel("O'QUV JARAYONI")
        DrawerRow(Icons.Default.MenuBook, "Sinf jurnali", isActive = selectedTab == 1) { onSelectBottomTab(1) }
        DrawerRow(Icons.Default.CalendarMonth, "Dars jadvali", isActive = selectedTab == 2) { onSelectBottomTab(2) }
        DrawerRow(Icons.Default.PlaylistAddCheck, "Ish rejasi") { onNavigateRoute(Screen.LessonPlans.route) }
        DrawerRow(
            icon = Icons.Default.PendingActions,
            label = "Tasdiqlanmagan",
            badgeCount = unapprovedCount
        ) { onNavigateRoute(Screen.UnapprovedGrades.route) }

        DrawerSectionLabel("O'QUVCHILAR & VASIYLAR")
        if (hasMainClass) {
            DrawerRow(Icons.Default.Groups, "O'quvchilar") { onNavigateRoute(Screen.Students.route) }
            DrawerRow(Icons.Default.FamilyRestroom, "Ota-onalar") { onNavigateRoute(Screen.Parents.route) }
        }
        DrawerRow(Icons.Default.PhotoLibrary, "Tabel rasm", isNew = true) { onNavigateRoute(Screen.PhotoRoster.route) }

        DrawerSectionLabel("MULOQOT & E'LONLAR")
        DrawerRow(Icons.Default.Forum, "Izoh va fikrlar", badgeCount = unreadCommentsCount) { onNavigateRoute(Screen.Feedback.route) }
        DrawerRow(Icons.Default.Campaign, "E'lonlar") { onNavigateRoute(Screen.Announcements.route) }

        DrawerSectionLabel("TO'GARAK, MUTOLAA, HISOBOT")
        DrawerRow(Icons.Default.AutoAwesome, "To'garaklar") { onNavigateRoute(Screen.Clubs.route) }
        DrawerRow(Icons.Default.AutoStories, "Kitobxonlik") { onNavigateRoute(Screen.Reading.route) }
        DrawerRow(Icons.Default.Assessment, "Hisobotlar", isNew = true) { onNavigateRoute(Screen.Reports.route) }

        HorizontalDivider(color = BorderLight, modifier = Modifier.padding(top = 10.dp, bottom = 6.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = ShapePill,
                color = Color.Transparent,
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(ShapePill)
                    .clickable { onNavigateRoute(Screen.Settings.route) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.Settings, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(19.dp))
                    Text("Sozlamalar", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                    if (isUpdateAvailable) {
                        Box(
                            modifier = Modifier.size(18.dp).clip(CircleShape).background(HarvardCrimson),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("1", color = Color.White, fontSize = 10.sp, lineHeight = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            Surface(
                shape = ShapePill,
                color = RoseBadgeBg,
                border = BorderStroke(1.dp, RoseBadgeBorder),
                modifier = Modifier
                    .height(42.dp)
                    .clip(ShapePill)
                    .clickable { onLogout() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.ExitToApp, contentDescription = null, tint = RoseBadge, modifier = Modifier.size(18.dp))
                    Text("Chiqish", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = RoseBadge)
                }
            }
        }

        Text(
            text = "v${BuildConfig.VERSION_NAME} · build ${BuildConfig.VERSION_CODE}",
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            color = TextMuted,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
        )
    }
}

@Composable
private fun DrawerSectionLabel(text: String) {
    Text(
        text = text,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp,
        letterSpacing = 0.9.sp,
        color = TextMuted,
        modifier = Modifier.padding(start = 20.dp, end = 16.dp, top = 14.dp, bottom = 4.dp)
    )
}

@Composable
private fun DrawerRow(
    icon: ImageVector,
    label: String,
    badgeCount: Int = 0,
    isNew: Boolean = false,
    isActive: Boolean = false,
    tint: Color = TextPrimary,
    onClick: () -> Unit
) {
    val activeTint = if (isActive) HarvardCrimson else tint
    Surface(
        color = if (isActive) HarvardCrimsonLight else Color.Transparent,
        shape = ShapePill,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 1.dp)
            .height(42.dp)
            .clip(ShapePill)
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = activeTint, modifier = Modifier.size(19.dp))
            Text(
                label,
                fontSize = 13.sp,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                color = activeTint,
                modifier = Modifier.weight(1f)
            )
            if (isNew) {
                Surface(
                    color = BlueBadgeBg,
                    border = BorderStroke(1.dp, BlueBadgeBorder),
                    shape = ShapePill
                ) {
                    Text(
                        text = "YANGI",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = BlueBadge,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
            if (badgeCount > 0) {
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 22.dp, minHeight = 20.dp)
                        .clip(CircleShape)
                        .background(HarvardCrimson)
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("$badgeCount", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
