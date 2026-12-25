package uz.farzandim.parent.ui.screens.auth

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.launch
import uz.farzandim.parent.util.GoogleSignInHelper
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.farzandim.parent.R
import uz.farzandim.parent.data.local.SessionManager
import uz.farzandim.parent.ui.components.SchoolPickerDialog
import uz.farzandim.parent.ui.theme.*
import uz.farzandim.parent.ui.viewmodel.AccessCodeState
import uz.farzandim.parent.ui.viewmodel.AuthUiState
import uz.farzandim.parent.ui.viewmodel.AuthViewModel
import uz.farzandim.parent.util.PassportVisualTransformation

/**
 * Maket 1.2 "Kirish · pasport" (`A-Kirish.dc.html`), 1.3 "Kirish · xato" (`A-KirishXato.dc.html`),
 * va 1.6 "Parolni unutdim" (`A-ParolUnut.dc.html`).
 */
@Composable
fun LoginScreen(
    viewModel: AuthViewModel,
    onLoginSuccess: () -> Unit,
    isAddingAccount: Boolean = false,
    onCancelAddAccount: (() -> Unit)? = null,
    onOpenPublicGamesAuth: (() -> Unit)? = null
) {
    val uiState by viewModel.uiState.collectAsState()
    val currentSubdomain by viewModel.subdomain.collectAsState()
    val schoolName by viewModel.schoolName.collectAsState()
    val availableSchools by viewModel.availableSchools.collectAsState()
    val isLoadingSchools by viewModel.isLoadingSchools.collectAsState()

    var passportInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var showSchoolPickerDialog by remember { mutableStateOf(false) }
    var showForgotPasswordSheet by remember { mutableStateOf(false) }
    var showAccessCodeSheet by remember { mutableStateOf(false) }
    val accessCodeState by viewModel.accessCodeState.collectAsState()
    val globalAuthLoading by viewModel.globalAuthLoading.collectAsState()
    val globalAuthError by viewModel.globalAuthError.collectAsState()
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var isLaunchingGoogle by remember { mutableStateOf(false) }
    var readyForAuth by remember(isAddingAccount) { mutableStateOf(!isAddingAccount) }

    LaunchedEffect(isAddingAccount) {
        if (isAddingAccount) {
            viewModel.resetState()
            readyForAuth = true
        }
    }

    LaunchedEffect(uiState, readyForAuth) {
        if (readyForAuth && uiState is AuthUiState.Authenticated) {
            onLoginSuccess()
        }
    }

    if (isAddingAccount && onCancelAddAccount != null) {
        BackHandler { onCancelAddAccount() }
    }

    val isError = uiState is AuthUiState.Error
    val resolvedSchoolName = schoolName ?: SessionManager.formatSubdomainToSchoolName(currentSubdomain)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (isAddingAccount && onCancelAddAccount != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onCancelAddAccount, modifier = Modifier.size(44.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Orqaga",
                        tint = TextPrimary
                    )
                }
                Text(
                    text = stringResource(id = R.string.add_account_btn),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }
        } else {
            Spacer(modifier = Modifier.height(12.dp))
        }

        // Brand Logo + Title + Subtitle (A-Kirish.dc.html)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CardBackground,
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.size(60.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_logo),
                        contentDescription = "Farzandim logotipi",
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Text(
                text = "Xush kelibsiz",
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                letterSpacing = (-0.25).sp
            )
            Text(
                text = "Farzandingiz baholari, davomati va o'qituvchi izohlari bir joyda",
                fontSize = 14.sp,
                color = TextSecondary
            )
        }

        // Primary Unified Login: Google Sign-In
        if (!isAddingAccount) {
            val isGoogleBusy = isLaunchingGoogle || globalAuthLoading
            OutlinedButton(
                onClick = {
                    if (isGoogleBusy) return@OutlinedButton
                    viewModel.clearGlobalError()
                    isLaunchingGoogle = true
                    coroutineScope.launch {
                        val tokenResult = GoogleSignInHelper.signIn(context)
                        isLaunchingGoogle = false
                        tokenResult.onSuccess { idToken ->
                            viewModel.loginWithGoogle(idToken)
                        }.onFailure { err ->
                            // Surface error through UI state
                            viewModel.clearGlobalError()
                            android.widget.Toast.makeText(
                                context,
                                err.message ?: "Google bilan kirishda xatolik",
                                android.widget.Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                },
                enabled = !isGoogleBusy && uiState !is AuthUiState.Loading,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.25.dp, BorderMedium),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = CardBackground,
                    contentColor = TextPrimary
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                if (isGoogleBusy) {
                    CircularProgressIndicator(
                        color = IndigoPrimary,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Tekshirilmoqda...",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                } else {
                    Surface(
                        shape = CircleShape,
                        color = IndigoContainer,
                        modifier = Modifier.size(26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "G",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = IndigoPrimary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Google bilan kirish",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                }
            }

            if (!globalAuthError.isNullOrBlank()) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ErrorOutline,
                        contentDescription = null,
                        tint = DangerRed,
                        modifier = Modifier.padding(top = 1.dp).size(16.dp)
                    )
                    Text(
                        text = globalAuthError ?: "",
                        color = DangerRed,
                        fontSize = 13.sp
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HorizontalDivider(modifier = Modifier.weight(1f), color = BorderLight)
                Text(
                    text = "yoki maktab hisobi bilan",
                    fontSize = 12.sp,
                    color = TextMuted
                )
                HorizontalDivider(modifier = Modifier.weight(1f), color = BorderLight)
            }
        }

        // Maktab selector card (minHeight 60dp, #FFFFFF, 1dp #D1D5DB, radius 12dp)
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = CardBackground,
            border = BorderStroke(1.dp, BorderMedium),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp)
                .heightIn(min = 60.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable { showSchoolPickerDialog = true }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.School,
                    contentDescription = null,
                    tint = IndigoPrimary,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "Maktab", fontSize = 12.sp, color = TextMuted)
                    Text(text = resolvedSchoolName, fontSize = 15.sp, color = TextPrimary)
                }
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = TextMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Pasport seriyasi va raqami
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Pasport seriyasi va raqami",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF374151)
            )
            OutlinedTextField(
                value = passportInput,
                onValueChange = { input ->
                    val clean = input.filter { it.isLetterOrDigit() }.take(9).uppercase()
                    passportInput = clean
                    if (isError) viewModel.resetState()
                },
                placeholder = { Text(stringResource(id = R.string.passport_hint), color = TextHint) },
                visualTransformation = PassportVisualTransformation(),
                singleLine = true,
                isError = isError,
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    keyboardType = KeyboardType.Text
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = IndigoPrimary,
                    unfocusedBorderColor = BorderMedium,
                    errorBorderColor = DangerRed,
                    focusedContainerColor = CardBackground,
                    unfocusedContainerColor = CardBackground,
                    errorContainerColor = CardBackground
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Parol
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Parol",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF374151)
            )
            OutlinedTextField(
                value = passwordInput,
                onValueChange = {
                    passwordInput = it
                    if (isError) viewModel.resetState()
                },
                placeholder = { Text(stringResource(id = R.string.password_hint), color = TextHint) },
                singleLine = true,
                isError = isError,
                shape = RoundedCornerShape(12.dp),
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            contentDescription = "Parolni ko'rsatish",
                            tint = TextMuted
                        )
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = IndigoPrimary,
                    unfocusedBorderColor = BorderMedium,
                    errorBorderColor = DangerRed,
                    focusedContainerColor = CardBackground,
                    unfocusedContainerColor = CardBackground,
                    errorContainerColor = CardBackground
                ),
                modifier = Modifier.fillMaxWidth()
            )

            if (isError) {
                Row(
                    modifier = Modifier.padding(top = 2.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ErrorOutline,
                        contentDescription = null,
                        tint = DangerRed,
                        modifier = Modifier
                            .padding(top = 1.dp)
                            .size(16.dp)
                    )
                    Text(
                        text = (uiState as AuthUiState.Error).message,
                        color = DangerRed,
                        fontSize = 13.sp
                    )
                }
            }
        }

        // Parolni unutdingizmi?
        Text(
            text = "Parolni unutdingizmi?",
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = IndigoPrimary,
            modifier = Modifier
                .align(Alignment.End)
                .clip(RoundedCornerShape(8.dp))
                .clickable { showForgotPasswordSheet = true }
                .padding(vertical = 6.dp, horizontal = 4.dp)
        )

        // Primary Kirish button (52dp)
        Button(
            onClick = { viewModel.loginWithPassport(passportInput, passwordInput) },
            enabled = uiState !is AuthUiState.Loading,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            if (uiState is AuthUiState.Loading) {
                CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp, modifier = Modifier.size(22.dp))
            } else {
                Text(text = "Kirish", fontSize = 16.sp, fontWeight = FontWeight.Medium, color = Color.White)
            }
        }

        // Kirish kodi bilan kirish (taklif kodi)
        OutlinedButton(
            onClick = {
                viewModel.resetAccessCodeState()
                showAccessCodeSheet = true
            },
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, IndigoBorder),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = IndigoContainer.copy(alpha = 0.5f),
                contentColor = IndigoPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Icon(
                imageVector = Icons.Default.VpnKey,
                contentDescription = null,
                tint = IndigoPrimary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Kirish kodi bilan kirish",
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = IndigoPrimary
            )
        }

        Spacer(modifier = Modifier.weight(1f, fill = true))

        // Info card (A-Kirish.dc.html)
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = CardBackground,
            border = BorderStroke(1.dp, BorderLight),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = IndigoPrimary,
                    modifier = Modifier
                        .padding(top = 1.dp)
                        .size(18.dp)
                )
                Text(
                    text = "Login va parolni sinf rahbaringiz beradi. Kirganingizdan so'ng Profil → Parol bo'limida parolingizni yangilashingiz mumkin.",
                    fontSize = 13.sp,
                    color = TextSecondary
                )
            }
        }
    }

    if (showSchoolPickerDialog) {
        SchoolPickerDialog(
            schools = availableSchools,
            isLoading = isLoadingSchools,
            currentSubdomain = currentSubdomain,
            onDismiss = { showSchoolPickerDialog = false },
            onSelectSchool = { school -> viewModel.selectSchool(school) },
            onRefresh = { viewModel.loadSchools() },
            onManualSubdomain = { newSubdomain -> viewModel.saveSubdomain(newSubdomain) },
            onSelectOtherForGames = if (!isAddingAccount && onOpenPublicGamesAuth != null) {
                {
                    showSchoolPickerDialog = false
                    onOpenPublicGamesAuth()
                }
            } else null
        )
    }

    if (showForgotPasswordSheet) {
        ForgotPasswordBottomSheet(
            schoolName = resolvedSchoolName,
            onDismiss = { showForgotPasswordSheet = false }
        )
    }

    if (showAccessCodeSheet) {
        AccessCodeLoginSheet(
            state = accessCodeState,
            onVerifyCode = { viewModel.verifyAccessCode(it) },
            onRedeemCode = { code, pass, confirmPass, phone, preview ->
                viewModel.redeemAccessCode(code, pass, confirmPass, phone, preview)
            },
            onResetToCodeStep = { viewModel.resetAccessCodeState() },
            onDismiss = {
                viewModel.resetAccessCodeState()
                showAccessCodeSheet = false
            }
        )
    }
}

/**
 * Maket 1.6 "Parolni unutdim" (`A-ParolUnut.dc.html`).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ForgotPasswordBottomSheet(
    schoolName: String,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = CardBackground,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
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

            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(IndigoContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.Lock, contentDescription = null, tint = IndigoPrimary, modifier = Modifier.size(26.dp))
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Parolni tiklash",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = "Parolni maktab beradi. Sinf rahbaringizga yoki \"$schoolName\" ma'muriyatiga murojaat qiling: ular sizga yangi vaqtinchalik parol beradi.",
                    fontSize = 14.sp,
                    color = TextSecondary
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = AppBackground,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier
                            .padding(top = 1.dp)
                            .size(18.dp)
                    )
                    Text(
                        text = "Hech kimga parolingizni SMS yoki Telegram orqali yubormang. Maktab xodimlari uni so'ramaydi.",
                        fontSize = 13.sp,
                        color = TextSecondary
                    )
                }
            }

            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text("Tushunarli", fontSize = 16.sp, fontWeight = FontWeight.Medium, color = Color.White)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccessCodeLoginSheet(
    state: AccessCodeState,
    onVerifyCode: (String) -> Unit,
    onRedeemCode: (String, String, String, String, uz.farzandim.parent.data.model.VerifyParentAccessCodeResponse?) -> Unit,
    onResetToCodeStep: () -> Unit,
    onDismiss: () -> Unit
) {
    var codeInput by remember { mutableStateOf("") }
    var phoneInput by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    var lastPreview by remember { mutableStateOf<uz.farzandim.parent.data.model.VerifyParentAccessCodeResponse?>(null) }
    var lastVerifiedCode by remember { mutableStateOf("") }

    LaunchedEffect(state) {
        when (state) {
            is AccessCodeState.Verified -> {
                lastPreview = state.preview
                lastVerifiedCode = state.code
            }
            is AccessCodeState.Error -> {
                if (state.preview != null) {
                    lastPreview = state.preview
                    if (state.code.isNotBlank()) lastVerifiedCode = state.code
                } else if (state.preview == null && state !is AccessCodeState.Redeeming) {
                    // Keep lastPreview only if we were already on step 2
                }
            }
            is AccessCodeState.Idle -> {
                lastPreview = null
                lastVerifiedCode = ""
            }
            else -> {}
        }
    }

    val activePreview = when (state) {
        is AccessCodeState.Verified -> state.preview
        is AccessCodeState.Error -> state.preview
        is AccessCodeState.Redeeming -> lastPreview
        else -> null
    }
    val errorMsg = (state as? AccessCodeState.Error)?.message

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = CardBackground,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 10.dp, bottom = 28.dp),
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

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(IndigoContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.VpnKey, contentDescription = null, tint = IndigoPrimary, modifier = Modifier.size(22.dp))
                }
                Column {
                    Text(
                        text = if (activePreview == null) "Kod bilan kirish" else "Hisobni faollashtirish",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = if (activePreview == null)
                            "Sinf rahbari bergan 6 belgili taklif kodini kiriting"
                        else
                            "Yangi parol o'rnating va ilovaga kiring",
                        fontSize = 13.sp,
                        color = TextSecondary
                    )
                }
            }

            if (activePreview == null) {
                OutlinedTextField(
                    value = codeInput,
                    onValueChange = { raw ->
                        codeInput = raw.filter { it.isLetterOrDigit() }.take(6).uppercase()
                    },
                    label = { Text("6 belgili kirish kodi") },
                    placeholder = { Text("Masalan: K7P9M2") },
                    singleLine = true,
                    isError = errorMsg != null,
                    textStyle = LocalTextStyle.current.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        letterSpacing = 4.sp
                    ),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        keyboardType = KeyboardType.Text
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMsg != null) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = DangerRed, modifier = Modifier.size(16.dp))
                        Text(text = errorMsg, color = DangerRed, fontSize = 13.sp)
                    }
                }

                Button(
                    onClick = { onVerifyCode(codeInput) },
                    enabled = state !is AccessCodeState.Verifying && codeInput.length == 6,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    if (state is AccessCodeState.Verifying) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp, modifier = Modifier.size(20.dp))
                    } else {
                        Text("Kodni tekshirish", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Color.White)
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = IndigoContainer,
                    border = BorderStroke(1.dp, IndigoBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (!activePreview.schoolName.isNullOrBlank()) {
                            Text(
                                text = activePreview.schoolName,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = IndigoPrimary
                            )
                        }
                        Text(
                            text = activePreview.fullName.ifBlank { "${activePreview.lastName} ${activePreview.firstName}".trim() },
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        if (!activePreview.passport.isNullOrBlank()) {
                            Text("Pasport: ${activePreview.passport}", fontSize = 12.sp, color = TextSecondary)
                        }
                        if (activePreview.children.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                activePreview.children.forEach { child ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = CardBackground,
                                        border = BorderStroke(1.dp, IndigoBorder)
                                    ) {
                                        Text(
                                            text = if (child.className.isNotBlank()) "${child.fullName} · ${child.className}" else child.fullName,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = TextPrimary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (activePreview.phone.isNullOrBlank()) {
                    OutlinedTextField(
                        value = phoneInput,
                        onValueChange = { phoneInput = it },
                        label = { Text("Telefon raqami (ixtiyoriy)") },
                        placeholder = { Text("+998 90 123 45 67") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it },
                    label = { Text("Yangi parol (kamida 4 belgi)") },
                    singleLine = true,
                    isError = errorMsg != null,
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = null,
                                tint = TextMuted
                            )
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    label = { Text("Parolni tasdiqlang") },
                    singleLine = true,
                    isError = errorMsg != null,
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMsg != null) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = DangerRed, modifier = Modifier.size(16.dp))
                        Text(text = errorMsg, color = DangerRed, fontSize = 13.sp)
                    }
                }

                Button(
                    onClick = {
                        val effectiveCode = lastVerifiedCode.ifBlank { codeInput }
                        onRedeemCode(effectiveCode, newPassword, confirmPassword, phoneInput, activePreview)
                    },
                    enabled = state !is AccessCodeState.Redeeming,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    if (state is AccessCodeState.Redeeming) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp, modifier = Modifier.size(20.dp))
                    } else {
                        Text("Parol o'rnatish va kirish", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Color.White)
                    }
                }

                TextButton(
                    onClick = {
                        newPassword = ""
                        confirmPassword = ""
                        onResetToCodeStep()
                    },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text("Boshqa kod kiritish", color = IndigoPrimary, fontSize = 13.sp)
                }
            }
        }
    }
}
