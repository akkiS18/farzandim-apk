package uz.farzandim.parent.ui.screens.family

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.koin.androidx.compose.koinViewModel
import uz.farzandim.parent.data.model.GlobalChildDto
import uz.farzandim.parent.data.model.SavedAccount
import uz.farzandim.parent.ui.screens.games.GamesWebViewScreen
import uz.farzandim.parent.ui.screens.main.MainContainerScreen
import uz.farzandim.parent.ui.theme.*
import uz.farzandim.parent.ui.viewmodel.AuthViewModel
import uz.farzandim.parent.ui.viewmodel.ParentViewModel

@Composable
fun GlobalFamilyHostScreen(
    authViewModel: AuthViewModel,
    onLogout: () -> Unit,
    parentViewModel: ParentViewModel = koinViewModel()
) {
    val globalUser by authViewModel.globalUser.collectAsState()
    val children by authViewModel.globalChildren.collectAsState()
    val activeChildId by authViewModel.activeGlobalChildId.collectAsState()
    val availableSchools by authViewModel.availableSchools.collectAsState()
    val isLoadingSchools by authViewModel.isLoadingSchools.collectAsState()
    val isActionLoading by authViewModel.globalActionLoading.collectAsState()
    val isSwitchingChild by authViewModel.isSwitchingChild.collectAsState()
    val actionError by authViewModel.globalActionError.collectAsState()
    val pendingSuggestions by authViewModel.pendingMergeSuggestions.collectAsState()
    val unattachedStudents by authViewModel.unattachedSchoolStudents.collectAsState()
    val activeGamesAccount by authViewModel.activeGlobalGamesAccount.collectAsState()
    val tenantChildren by parentViewModel.children.collectAsState()
    val isSchoolSessionReady by authViewModel.isAuthenticated.collectAsState()

    var showAddSheet by rememberSaveable { mutableStateOf(false) }
    var addSheetTab by remember { mutableStateOf(AddChildSheetTab.KEY) }
    var showMergeDialog by rememberSaveable { mutableStateOf(false) }
    var shareKeyChildId by remember { mutableStateOf<String?>(null) }
    var showLogoutConfirm by remember { mutableStateOf(false) }

    val activeChild = remember(children, activeChildId) {
        children.firstOrNull { it.id == activeChildId } ?: children.firstOrNull()
    }
    val hasPendingSchoolMatches = pendingSuggestions.isNotEmpty() || unattachedStudents.isNotEmpty()

    LaunchedEffect(Unit) {
        authViewModel.refreshGlobalMe()
    }

    LaunchedEffect(pendingSuggestions.size, unattachedStudents.size) {
        if (pendingSuggestions.isNotEmpty()) {
            showMergeDialog = true
        }
    }

    LaunchedEffect(activeChild?.id, activeChild?.schoolStudentId, tenantChildren.size, isSchoolSessionReady) {
        val targetSchoolStudentId = activeChild?.schoolStudentId
        if (activeChild?.isSchoolLinked == true && targetSchoolStudentId != null && isSchoolSessionReady == true) {
            if (tenantChildren.any { it.id == targetSchoolStudentId }) {
                parentViewModel.selectChild(targetSchoolStudentId)
            }
        }
    }

    val shareKeyChild = remember(children, shareKeyChildId) {
        children.firstOrNull { it.id == shareKeyChildId }
    }

    val needsFamilyTopBar = activeChild == null ||
        !activeChild.isSchoolLinked ||
        children.size > 1 ||
        hasPendingSchoolMatches

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
    ) {
        if (needsFamilyTopBar) {
            FamilyTopBar(
                children = children,
                activeChild = activeChild,
                pendingMatchCount = pendingSuggestions.size + unattachedStudents.size,
                onSelectChild = { authViewModel.selectGlobalChild(it.id) },
                onAddChildOrSchool = {
                    authViewModel.clearGlobalError()
                    addSheetTab = AddChildSheetTab.KEY
                    showAddSheet = true
                },
                onOpenMergeDialog = { showMergeDialog = true },
                onShareKey = { ch -> shareKeyChildId = ch.id },
                onLogout = { showLogoutConfirm = true }
            )
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                activeChild == null && isActionLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = IndigoPrimary)
                    }
                }
                activeChild == null -> {
                    EmptyFamilyOnboarding(
                        parentName = globalUser?.fullName ?: "Ota-ona",
                        parentEmail = globalUser?.email.orEmpty(),
                        pendingCount = pendingSuggestions.size + unattachedStudents.size,
                        onOpenTab = { tab ->
                            authViewModel.clearGlobalError()
                            addSheetTab = tab
                            showAddSheet = true
                        },
                        onOpenMergeDialog = { showMergeDialog = true }
                    )
                }
                isSwitchingChild -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = IndigoPrimary)
                    }
                }
                !activeChild.isSchoolLinked -> {
                    val gamesAccount = activeGamesAccount
                    if (gamesAccount == null) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(24.dp)
                            ) {
                                CircularProgressIndicator(color = SkyBluePrimary)
                                Text(
                                    text = "${activeChild.displayName} o'yin profili yuklanmoqda...",
                                    fontSize = 14.sp,
                                    color = TextSecondary
                                )
                                if (!actionError.isNullOrBlank()) {
                                    Text(actionError ?: "", color = DangerRed, fontSize = 13.sp)
                                    Button(
                                        onClick = { authViewModel.selectGlobalChild(activeChild.id) },
                                        colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary)
                                    ) {
                                        Text("Qayta urinish")
                                    }
                                }
                            }
                        }
                    } else {
                        key(activeChild.id, gamesAccount.token) {
                            GamesWebViewScreen(
                                onBack = {},
                                activeAccount = gamesAccount,
                                selectedChildId = gamesAccount.userId,
                                fallbackSchoolId = SavedAccount.PUBLIC_SCHOOL_ID,
                                isPublicStandalone = true,
                                embeddedInFamilyHost = true,
                                onLogout = { showLogoutConfirm = true }
                            )
                        }
                    }
                }
                else -> {
                    if (isSchoolSessionReady == true) {
                        MainContainerScreen(
                            onLogout = { showLogoutConfirm = true },
                            onAddAccount = {
                                authViewModel.clearGlobalError()
                                addSheetTab = AddChildSheetTab.KEY
                                showAddSheet = true
                            },
                            authViewModel = authViewModel,
                            viewModel = parentViewModel
                        )
                    } else {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = IndigoPrimary)
                        }
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        AddChildOrLinkSchoolSheet(
            initialTab = addSheetTab,
            schools = availableSchools,
            isLoadingSchools = isLoadingSchools,
            isSubmitting = isActionLoading,
            errorMessage = actionError,
            onRefreshSchools = { authViewModel.loadSchools() },
            onLinkByKey = { key ->
                authViewModel.linkByKey(key) { _, hasSuggestionsOrStudents ->
                    showAddSheet = false
                    if (hasSuggestionsOrStudents) {
                        showMergeDialog = true
                    }
                }
            },
            onLinkSchoolByPassport = { schoolId, doc, phone, password ->
                authViewModel.linkSchoolByPassport(schoolId, doc, phone, password) { hasSuggestionsOrStudents ->
                    showAddSheet = false
                    if (hasSuggestionsOrStudents) {
                        showMergeDialog = true
                    }
                }
            },
            onCreateChild = { first, last, grade ->
                authViewModel.createGlobalChild(first, last, grade) { res ->
                    if (res.isSuccess) {
                        showAddSheet = false
                    }
                }
            },
            onClearError = { authViewModel.clearGlobalError() },
            onDismiss = {
                authViewModel.clearGlobalError()
                showAddSheet = false
            }
        )
    }

    if (showMergeDialog && hasPendingSchoolMatches) {
        MergeSuggestionsDialog(
            suggestions = pendingSuggestions,
            unattachedSchoolStudents = unattachedStudents,
            isBusy = isActionLoading,
            errorMessage = actionError,
            onAcceptMerge = { s ->
                authViewModel.mergeGlobalChild(s.globalChildId, s.schoolId, s.schoolStudentId)
            },
            onRejectAndKeepSeparate = { schoolId, schoolStudentId ->
                authViewModel.attachSchoolStudentSeparate(schoolId, schoolStudentId)
            },
            onAttachStudentSeparate = { st ->
                authViewModel.attachSchoolStudentSeparate(st.schoolId, st.schoolStudentId)
            },
            onDismiss = { showMergeDialog = false }
        )
    }

    if (shareKeyChild != null) {
        ShareChildKeyDialog(
            child = shareKeyChild,
            isRotating = isActionLoading,
            onRotateKey = {
                authViewModel.rotateChildShareKey(shareKeyChild.id) {}
            },
            onDismiss = { shareKeyChildId = null }
        )
    }

    if (showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirm = false },
            containerColor = CardBackground,
            title = { Text("Hisobdan chiqish", fontWeight = FontWeight.Bold) },
            text = { Text("Google hisobingizdan chiqishni xohlaysizmi?") },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutConfirm = false
                        onLogout()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
                ) {
                    Text("Chiqish", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutConfirm = false }) {
                    Text("Bekor qilish", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun FamilyTopBar(
    children: List<GlobalChildDto>,
    activeChild: GlobalChildDto?,
    pendingMatchCount: Int,
    onSelectChild: (GlobalChildDto) -> Unit,
    onAddChildOrSchool: () -> Unit,
    onOpenMergeDialog: () -> Unit,
    onShareKey: (GlobalChildDto) -> Unit,
    onLogout: () -> Unit
) {
    Surface(
        color = CardBackground,
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                children.forEach { child ->
                    val isSelected = activeChild?.id == child.id
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isSelected) {
                            if (child.isSchoolLinked) IndigoPrimary else SkyBluePrimary
                        } else {
                            AppBackground
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) Color.Transparent else BorderLight
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onSelectChild(child) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (child.isSchoolLinked) Icons.Outlined.School else Icons.Default.SportsEsports,
                                contentDescription = null,
                                tint = if (isSelected) Color.White else TextMuted,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = child.firstName.ifBlank { child.displayName },
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) Color.White else TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (pendingMatchCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFFFFFBEB),
                        border = BorderStroke(1.dp, Color(0xFFF59E0B)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(onClick = onOpenMergeDialog)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.MergeType, contentDescription = null, tint = Color(0xFFB45309), modifier = Modifier.size(14.dp))
                            Text(
                                text = "$pendingMatchCount moslik",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFB45309)
                            )
                        }
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = IndigoContainer,
                    border = BorderStroke(1.dp, IndigoBorder),
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onAddChildOrSchool)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Add, contentDescription = "Qo'shish", tint = IndigoPrimary, modifier = Modifier.size(17.dp))
                    }
                }
            }

            if (activeChild != null && !activeChild.isSchoolLinked && !activeChild.shareKey.isNullOrBlank()) {
                IconButton(
                    onClick = { onShareKey(activeChild) },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Key,
                        contentDescription = "Kalitni ulashish",
                        tint = IndigoPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            IconButton(
                onClick = onLogout,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                    contentDescription = "Chiqish",
                    tint = DangerRed,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun EmptyFamilyOnboarding(
    parentName: String,
    parentEmail: String,
    pendingCount: Int,
    onOpenTab: (AddChildSheetTab) -> Unit,
    onOpenMergeDialog: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Xush kelibsiz, $parentName!",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            if (parentEmail.isNotBlank()) {
                Text(text = parentEmail, fontSize = 13.sp, color = TextMuted)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Boshlash uchun farzandingizni qo'shing yoki maktab hisobingizni bog'lang.",
                fontSize = 14.sp,
                color = TextSecondary
            )
        }

        if (pendingCount > 0) {
            OnboardingCard(
                icon = Icons.Default.MergeType,
                iconBg = Color(0xFFFFFBEB),
                iconTint = Color(0xFFB45309),
                title = "$pendingCount ta o'quvchi topildi",
                subtitle = "Maktabingizdan kelgan o'quvchilarni profilingizga qo'shish uchun tasdiqlang.",
                onClick = onOpenMergeDialog
            )
        }

        OnboardingCard(
            icon = Icons.Default.SportsEsports,
            iconBg = SkyBluePrimary.copy(alpha = 0.12f),
            iconTint = SkyBluePrimary,
            title = "Yangi farzand qo'shish",
            subtitle = "Maktab ulanguncha faqat ta'limiy o'yinlardan foydalanish uchun profil yarating.",
            onClick = { onOpenTab(AddChildSheetTab.NEW_CHILD) }
        )

        OnboardingCard(
            icon = Icons.Outlined.Key,
            iconBg = IndigoContainer,
            iconTint = IndigoPrimary,
            title = "Kalit bilan qo'shish",
            subtitle = "O'qituvchi bergan 8 belgili o'quvchi kaliti, 6 belgili kod yoki oila kalitini kiriting.",
            onClick = { onOpenTab(AddChildSheetTab.KEY) }
        )

        OnboardingCard(
            icon = Icons.Outlined.School,
            iconBg = Color(0xFFECFDF5),
            iconTint = Color(0xFF059669),
            title = "Maktabni ulash",
            subtitle = "Pasport va maktab paroli orqali ulangan maktab hisobingizni biriktiring.",
            onClick = { onOpenTab(AddChildSheetTab.SCHOOL) }
        )
    }
}

@Composable
private fun OnboardingCard(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CardBackground,
        border = BorderStroke(1.dp, BorderLight),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(24.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(text = title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Text(text = subtitle, fontSize = 13.sp, color = TextSecondary)
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TextMuted)
        }
    }
}
