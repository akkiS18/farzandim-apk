package uz.farzandim.teacher.ui.navigation

import android.net.Uri
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import org.koin.androidx.compose.koinViewModel
import uz.farzandim.teacher.ui.screens.auth.ForcePasswordChangeScreen
import uz.farzandim.teacher.ui.screens.auth.LoginScreen
import uz.farzandim.teacher.ui.screens.auth.SchoolPickerScreen
import uz.farzandim.teacher.ui.screens.comments.CommentScreen
import uz.farzandim.teacher.ui.screens.comments.MenuCommentScreen
import uz.farzandim.teacher.ui.screens.comments.RemoteGradeChatScreen
import uz.farzandim.teacher.ui.screens.main.MainScreen
import uz.farzandim.teacher.ui.screens.pin.PinLockScreen
import uz.farzandim.teacher.ui.screens.pin.PinSetupScreen
import uz.farzandim.teacher.ui.screens.portal.*
import uz.farzandim.teacher.ui.viewmodel.*

private const val RELOCK_TIMEOUT_MS = 5 * 60 * 1000L

@Composable
fun AppNavigation(
    authViewModel: AuthViewModel = koinViewModel()
) {
    val sessionManager = authViewModel.sessionManager
    val isSessionChecked by authViewModel.isSessionChecked.collectAsState()
    val uiState by authViewModel.uiState.collectAsState()
    val passwordResetRequired by authViewModel.passwordResetRequired.collectAsState()
    val isPinSet by sessionManager.isPinSetFlow.collectAsState(initial = null)
    val savedSchoolId by sessionManager.schoolIdFlow.collectAsState(initial = null)
    val availableSchools by authViewModel.availableSchools.collectAsState()
    val recentSchoolIds by authViewModel.recentSchoolIds.collectAsState()
    val currentSubdomain by authViewModel.subdomain.collectAsState()
    val isLoadingSchools by authViewModel.isLoadingSchools.collectAsState()

    var showSchoolPickerStep by rememberSaveable { mutableStateOf(false) }
    var initializedSchoolStep by rememberSaveable { mutableStateOf(false) }
    var isUnlocked by rememberSaveable { mutableStateOf(false) }
    var backgroundedAt by rememberSaveable { mutableLongStateOf(0L) }
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(isSessionChecked, savedSchoolId) {
        if (isSessionChecked && !initializedSchoolStep) {
            initializedSchoolStep = true
            if (uiState !is AuthUiState.Authenticated && savedSchoolId.isNullOrBlank()) {
                showSchoolPickerStep = true
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> backgroundedAt = System.currentTimeMillis()
                Lifecycle.Event.ON_START -> {
                    if (backgroundedAt > 0L && System.currentTimeMillis() - backgroundedAt > RELOCK_TIMEOUT_MS) {
                        isUnlocked = false
                    }
                    backgroundedAt = 0L
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    if (!isSessionChecked || isPinSet == null) {
        return
    }

    if (uiState !is AuthUiState.Authenticated) {
        if (showSchoolPickerStep) {
            SchoolPickerScreen(
                schools = availableSchools,
                recentSchoolIds = recentSchoolIds,
                selectedSchoolId = savedSchoolId,
                currentSubdomain = currentSubdomain,
                isLoading = isLoadingSchools,
                onRefresh = { authViewModel.loadSchools() },
                onSelectSchool = { authViewModel.selectSchool(it) },
                onManualSubdomain = { authViewModel.saveSubdomain(it) },
                onContinue = { showSchoolPickerStep = false }
            )
        } else {
            LoginScreen(
                viewModel = authViewModel,
                onChangeSchool = { showSchoolPickerStep = true },
                onLoginSuccess = { isUnlocked = true }
            )
        }
    } else if (passwordResetRequired) {
        ForcePasswordChangeScreen(
            authViewModel = authViewModel,
            isForced = true,
            onCompleted = {},
            onLogout = {
                isUnlocked = false
                showSchoolPickerStep = false
            }
        )
    } else if (isPinSet == false) {
        PinSetupScreen(
            sessionManager = sessionManager,
            onSetupComplete = { isUnlocked = true }
        )
    } else if (!isUnlocked) {
        PinLockScreen(
            sessionManager = sessionManager,
            authViewModel = authViewModel,
            onUnlockSuccess = { isUnlocked = true },
            onLogout = {
                isUnlocked = false
                showSchoolPickerStep = false
            }
        )
    } else {
        val navController = rememberNavController()
        NavHost(
            navController = navController,
            startDestination = Screen.Main.route
        ) {
            composable(Screen.Main.route) {
                MainScreen(
                    authViewModel = authViewModel,
                    onNavigateDrawerRoute = { route ->
                        navController.navigate(route)
                    },
                    onOpenComment = { gradeId, studentName, className, subjectName, date ->
                        navController.navigate(
                            Screen.Comment.createRoute(gradeId, studentName, className, subjectName, date)
                        )
                    },
                    onLogout = {
                        isUnlocked = false
                        showSchoolPickerStep = false
                    }
                )
            }

            composable(Screen.LessonPlans.route) {
                val vm: LessonPlanViewModel = koinViewModel()
                LessonPlansScreen(viewModel = vm, onBack = { navController.popBackStack() })
            }

            composable(Screen.UnapprovedGrades.route) {
                val vm: UnapprovedGradesViewModel = koinViewModel()
                UnapprovedGradesScreen(viewModel = vm, onBack = { navController.popBackStack() })
            }

            composable(Screen.Students.route) {
                val vm: StudentsParentsViewModel = koinViewModel()
                StudentsScreen(
                    viewModel = vm,
                    onOpenParentsForStudent = { navController.navigate(Screen.Parents.route) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Screen.Parents.route) {
                val vm: StudentsParentsViewModel = koinViewModel()
                ParentsScreen(viewModel = vm, onBack = { navController.popBackStack() })
            }

            composable(Screen.Feedback.route) {
                val vm: FeedbackViewModel = koinViewModel()
                FeedbackScreen(
                    viewModel = vm,
                    onOpenRemoteGradeChat = { gradeId, stName, clsName, subjName, gVal, dt ->
                        navController.navigate(
                            Screen.RemoteGradeChat.createRoute(gradeId, stName, clsName, subjName, gVal, dt)
                        )
                    },
                    onOpenMenuChat = { mDate, pId, pName ->
                        navController.navigate(Screen.MenuComment.createRoute(mDate, pId, pName))
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Screen.Announcements.route) {
                val vm: AnnouncementsViewModel = koinViewModel()
                AnnouncementsScreen(viewModel = vm, onBack = { navController.popBackStack() })
            }

            composable(Screen.Clubs.route) {
                val vm: ClubsViewModel = koinViewModel()
                ClubsScreen(viewModel = vm, onBack = { navController.popBackStack() })
            }

            composable(Screen.Reading.route) {
                val vm: ReadingViewModel = koinViewModel()
                ReadingScreen(viewModel = vm, onBack = { navController.popBackStack() })
            }

            composable(Screen.PhotoRoster.route) {
                val vm: PhotoRosterViewModel = koinViewModel()
                PhotoRosterScreen(viewModel = vm, onBack = { navController.popBackStack() })
            }

            composable(Screen.Reports.route) {
                val vm: ReportsViewModel = koinViewModel()
                ReportsScreen(viewModel = vm, onBack = { navController.popBackStack() })
            }

            composable(Screen.Settings.route) {
                val journalVm: JournalViewModel = koinViewModel()
                SettingsScreen(
                    authViewModel = authViewModel,
                    journalViewModel = journalVm,
                    onChangePassword = { navController.navigate(Screen.ChangePassword.route) },
                    onChangePin = { navController.navigate(Screen.ChangePin.route) },
                    onOpenUpdates = { navController.navigate(Screen.Updates.route) },
                    onSwitchSchool = {
                        isUnlocked = false
                        showSchoolPickerStep = true
                    },
                    onLogout = {
                        isUnlocked = false
                        showSchoolPickerStep = false
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Screen.Updates.route) {
                UpdatesScreen(onBack = { navController.popBackStack() })
            }

            composable(Screen.ChangePassword.route) {
                ForcePasswordChangeScreen(
                    authViewModel = authViewModel,
                    isForced = false,
                    onCompleted = { navController.popBackStack() },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Screen.ChangePin.route) {
                PinSetupScreen(
                    sessionManager = sessionManager,
                    onSetupComplete = { navController.popBackStack() },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = Screen.Comment.route,
                arguments = listOf(
                    navArgument("gradeId") { type = NavType.StringType },
                    navArgument("studentName") { type = NavType.StringType },
                    navArgument("className") { type = NavType.StringType },
                    navArgument("subjectName") { type = NavType.StringType },
                    navArgument("date") { type = NavType.StringType }
                )
            ) { backStackEntry ->
                val gradeId = backStackEntry.arguments?.getString("gradeId") ?: ""
                val studentName = Uri.decode(backStackEntry.arguments?.getString("studentName") ?: "")
                val className = Uri.decode(backStackEntry.arguments?.getString("className") ?: "")
                val subjectName = Uri.decode(backStackEntry.arguments?.getString("subjectName") ?: "")
                val date = backStackEntry.arguments?.getString("date") ?: ""
                val commentViewModel: CommentViewModel = koinViewModel()
                CommentScreen(
                    gradeId = gradeId,
                    studentName = studentName,
                    className = className,
                    subjectName = subjectName,
                    date = date,
                    viewModel = commentViewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = Screen.RemoteGradeChat.route,
                arguments = listOf(
                    navArgument("remoteGradeId") { type = NavType.IntType },
                    navArgument("studentName") { type = NavType.StringType },
                    navArgument("className") { type = NavType.StringType },
                    navArgument("subjectName") { type = NavType.StringType },
                    navArgument("gradeValue") { type = NavType.StringType },
                    navArgument("date") { type = NavType.StringType }
                )
            ) { backStackEntry ->
                val remoteGradeId = backStackEntry.arguments?.getInt("remoteGradeId") ?: 0
                val studentName = Uri.decode(backStackEntry.arguments?.getString("studentName") ?: "")
                val className = Uri.decode(backStackEntry.arguments?.getString("className") ?: "")
                val subjectName = Uri.decode(backStackEntry.arguments?.getString("subjectName") ?: "")
                val gradeValue = Uri.decode(backStackEntry.arguments?.getString("gradeValue") ?: "")
                val date = Uri.decode(backStackEntry.arguments?.getString("date") ?: "")
                val feedbackVm: FeedbackViewModel = koinViewModel()
                RemoteGradeChatScreen(
                    remoteGradeId = remoteGradeId,
                    studentName = studentName,
                    className = className,
                    subjectName = subjectName,
                    gradeValue = gradeValue,
                    date = date,
                    viewModel = feedbackVm,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = Screen.MenuComment.route,
                arguments = listOf(
                    navArgument("menuDate") { type = NavType.StringType },
                    navArgument("parentId") { type = NavType.IntType },
                    navArgument("parentName") { type = NavType.StringType }
                )
            ) { backStackEntry ->
                val menuDate = Uri.decode(backStackEntry.arguments?.getString("menuDate") ?: "")
                val parentId = backStackEntry.arguments?.getInt("parentId") ?: 0
                val parentName = Uri.decode(backStackEntry.arguments?.getString("parentName") ?: "")
                val feedbackVm: FeedbackViewModel = koinViewModel()
                MenuCommentScreen(
                    menuDate = menuDate,
                    parentId = parentId,
                    parentName = parentName,
                    viewModel = feedbackVm,
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}
