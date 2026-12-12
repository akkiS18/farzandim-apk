package uz.farzandim.parent.ui.screens.pin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import uz.farzandim.parent.R
import uz.farzandim.parent.ui.components.PinDots
import uz.farzandim.parent.ui.components.PinKeypad
import uz.farzandim.parent.ui.theme.*
import uz.farzandim.parent.ui.viewmodel.AuthViewModel
import uz.farzandim.parent.util.BiometricAvailability
import uz.farzandim.parent.util.BiometricHelper
import uz.farzandim.parent.util.SecurityHelper

enum class PinScreenMode {
    ENTER,
    CREATE,
    CONFIRM,
    BIOMETRIC_ONBOARD
}

private fun initialsOf(fullName: String): String {
    val parts = fullName.trim().split(" ").filter { it.isNotBlank() }
    return when {
        parts.size >= 2 -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
        parts.isNotEmpty() -> parts[0].take(2).uppercase()
        else -> "O"
    }
}

private fun formatCountdown(seconds: Long): String {
    val mins = seconds / 60
    val secs = seconds % 60
    return String.format(java.util.Locale.US, "%02d:%02d", mins, secs)
}

/**
 * Maket 1.8–1.13: PIN o'rnatish, tasdiqlash, barmoq izini yoqish, PIN kiritish, bloklash va unutish.
 */
@Composable
fun PinScreen(
    viewModel: AuthViewModel,
    mode: PinScreenMode = PinScreenMode.ENTER,
    showStepLabel: Boolean = false,
    onForgotPin: () -> Unit = {},
    onSuccess: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val biometricEnabled by viewModel.biometricEnabled.collectAsState()
    val userFullName by viewModel.userFullName.collectAsState()
    val userFirstName by viewModel.userFirstName.collectAsState()

    var biometricAvailability by remember(context) {
        mutableStateOf(BiometricHelper.checkAvailability(context))
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                biometricAvailability = BiometricHelper.checkAvailability(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var currentMode by remember { mutableStateOf(mode) }
    var enteredPin by remember { mutableStateOf("") }
    var firstPin by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isProcessingPin by remember { mutableStateOf(false) }
    var showForgotDialog by remember { mutableStateOf(false) }

    var lockoutSeconds by remember { mutableLongStateOf(SecurityHelper.getRemainingLockoutSeconds()) }
    val isLockedOut = currentMode == PinScreenMode.ENTER && lockoutSeconds > 0L

    LaunchedEffect(isLockedOut) {
        while (lockoutSeconds > 0L) {
            delay(1000)
            lockoutSeconds = SecurityHelper.getRemainingLockoutSeconds()
        }
    }

    val canUseBiometric = currentMode == PinScreenMode.ENTER &&
        !isLockedOut &&
        biometricEnabled &&
        biometricAvailability == BiometricAvailability.AVAILABLE

    fun showBiometricPrompt(onAuthenticated: () -> Unit = {
        SecurityHelper.resetAttempts()
        onSuccess()
    }) {
        if (isProcessingPin) return
        BiometricHelper.authenticate(
            context = context,
            title = context.getString(R.string.biometric_prompt_title),
            subtitle = context.getString(R.string.biometric_prompt_desc),
            cancelText = context.getString(R.string.cancel_btn),
            onSuccess = onAuthenticated,
            onError = { msg -> errorMessage = msg }
        )
    }

    LaunchedEffect(currentMode, biometricEnabled, biometricAvailability, isLockedOut) {
        if (canUseBiometric) {
            showBiometricPrompt()
        }
    }

    fun handleDigit(digit: Int) {
        if (isProcessingPin || isLockedOut) return

        if (enteredPin.length < 4) {
            enteredPin += digit
            isError = false
            errorMessage = null

            if (enteredPin.length == 4) {
                val completedPin = enteredPin
                isProcessingPin = true
                scope.launch {
                    delay(220)
                    when (currentMode) {
                        PinScreenMode.ENTER -> {
                            val isValid = viewModel.verifyPin(completedPin)
                            if (isValid) {
                                SecurityHelper.resetAttempts()
                                onSuccess()
                            } else {
                                val lockedNow = SecurityHelper.recordFailedAttempt()
                                isError = true
                                if (lockedNow) {
                                    lockoutSeconds = SecurityHelper.getRemainingLockoutSeconds()
                                    errorMessage = null
                                } else {
                                    errorMessage = context.getString(R.string.pin_wrong)
                                }
                                delay(450)
                                enteredPin = ""
                                isProcessingPin = false
                            }
                        }
                        PinScreenMode.CREATE -> {
                            firstPin = completedPin
                            enteredPin = ""
                            currentMode = PinScreenMode.CONFIRM
                            isProcessingPin = false
                        }
                        PinScreenMode.CONFIRM -> {
                            if (completedPin == firstPin) {
                                viewModel.setPin(completedPin) {
                                    isProcessingPin = false
                                    if (biometricAvailability == BiometricAvailability.AVAILABLE) {
                                        currentMode = PinScreenMode.BIOMETRIC_ONBOARD
                                    } else {
                                        onSuccess()
                                    }
                                }
                            } else {
                                isError = true
                                errorMessage = "Kodlar mos kelmadi. Qaytadan kiriting."
                                delay(450)
                                enteredPin = ""
                                isProcessingPin = false
                            }
                        }
                        PinScreenMode.BIOMETRIC_ONBOARD -> {
                            isProcessingPin = false
                        }
                    }
                }
            }
        }
    }

    fun handleBackspace() {
        if (!isProcessingPin && enteredPin.isNotEmpty()) {
            enteredPin = enteredPin.dropLast(1)
            isError = false
            errorMessage = null
        }
    }

    // 1.10 Barmoq izini yoqish (onboarding)
    if (currentMode == PinScreenMode.BIOMETRIC_ONBOARD) {
        BiometricOnboardView(
            onEnable = {
                showBiometricPrompt {
                    viewModel.setBiometricEnabled(true)
                    onSuccess()
                }
            },
            onSkip = {
                viewModel.setBiometricEnabled(false)
                onSuccess()
            }
        )
        return
    }

    // 1.12 PIN vaqtincha bloklangan
    if (isLockedOut) {
        PinLockoutView(
            remainingSeconds = lockoutSeconds,
            onPasswordRelogin = { showForgotDialog = true }
        )
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(AppBackground)
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top header bar (back button on CONFIRM, optional step label on CREATE/CONFIRM)
            if (currentMode == PinScreenMode.CONFIRM || (currentMode == PinScreenMode.CREATE && showStepLabel)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (currentMode == PinScreenMode.CONFIRM) {
                        IconButton(
                            onClick = {
                                enteredPin = ""
                                firstPin = ""
                                isError = false
                                errorMessage = null
                                currentMode = PinScreenMode.CREATE
                            },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Orqaga",
                                tint = Color(0xFF374151)
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.width(12.dp))
                    }
                    if (showStepLabel) {
                        Text(
                            text = "2-qadam / 2",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = IndigoPrimary
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(52.dp))
            }

            // Icon / Avatar + Title + Desc
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp)
                    .padding(top = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (currentMode == PinScreenMode.ENTER) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(IndigoPrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initialsOf(userFullName),
                            color = Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Xush kelibsiz, $userFirstName",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = errorMessage ?: "PIN kodni kiriting",
                        fontSize = 14.sp,
                        fontWeight = if (errorMessage != null) FontWeight.Medium else FontWeight.Normal,
                        color = if (errorMessage != null) DangerRed else TextSecondary,
                        textAlign = TextAlign.Center
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .clip(CircleShape)
                            .background(if (isError) GradeCoralBg else IndigoContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = if (isError) DangerRed else IndigoPrimary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Text(
                        text = if (currentMode == PinScreenMode.CREATE) {
                            "PIN kod o'rnating"
                        } else {
                            "PIN kodni takrorlang"
                        },
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        textAlign = TextAlign.Center
                    )
                    if (currentMode == PinScreenMode.CREATE) {
                        Text(
                            text = "Ilovani har ochganingizda shu 4 xonali kod so'raladi. Tug'ilgan yil kabi oson kodni tanlamang.",
                            fontSize = 14.sp,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    } else if (errorMessage != null) {
                        Text(
                            text = errorMessage!!,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = DangerRed,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(30.dp))

            PinDots(
                pinLength = enteredPin.length,
                isError = isError
            )

            if (currentMode == PinScreenMode.ENTER) {
                TextButton(
                    onClick = { showForgotDialog = true },
                    modifier = Modifier.padding(top = 18.dp)
                ) {
                    Text(
                        text = "PIN kodni unutdingizmi?",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = IndigoPrimary
                    )
                }
            } else if (currentMode == PinScreenMode.CONFIRM && isError) {
                TextButton(
                    onClick = {
                        enteredPin = ""
                        firstPin = ""
                        isError = false
                        errorMessage = null
                        currentMode = PinScreenMode.CREATE
                    },
                    modifier = Modifier.padding(top = 16.dp)
                ) {
                    Text(
                        text = "Boshqa kod tanlash",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = IndigoPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            PinKeypad(
                onDigitClick = { handleDigit(it) },
                onBackspaceClick = { handleBackspace() },
                onBiometricClick = if (canUseBiometric) {
                    { showBiometricPrompt() }
                } else null,
                modifier = Modifier.padding(bottom = 28.dp)
            )
        }
    }

    // 1.13 PIN unutildi (tasdiq dialog)
    if (showForgotDialog) {
        AlertDialog(
            onDismissRequest = { showForgotDialog = false },
            containerColor = CardBackground,
            shape = RoundedCornerShape(24.dp),
            icon = {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(WarningOrangeBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.WarningAmber,
                        contentDescription = null,
                        tint = WarningOrange,
                        modifier = Modifier.size(24.dp)
                    )
                }
            },
            title = {
                Text(
                    text = "PIN kodni tiklash",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            },
            text = {
                Text(
                    text = "Hisobdan chiqasiz va maktab bergan parol bilan qayta kirasiz. Keyin yangi PIN o'rnatasiz. Baholar va xabarlar o'chmaydi.",
                    fontSize = 14.sp,
                    color = TextSecondary
                )
            },
            dismissButton = {
                TextButton(onClick = { showForgotDialog = false }) {
                    Text("Bekor qilish", color = Color(0xFF374151), fontWeight = FontWeight.Medium)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showForgotDialog = false
                        SecurityHelper.resetAttempts()
                        onForgotPin()
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary)
                ) {
                    Text("Parol bilan kirish", color = Color.White, fontWeight = FontWeight.Medium)
                }
            }
        )
    }
}

@Composable
private fun PinLockoutView(
    remainingSeconds: Long,
    onPasswordRelogin: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(84.dp))

        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(GradeCoralBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Lock, null, tint = DangerRed, modifier = Modifier.size(30.dp))
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "Kirish vaqtincha to'xtatildi",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "PIN kod 5 marta noto'g'ri kiritildi. Xavfsizlik uchun biroz kuting.",
            fontSize = 14.sp,
            color = TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 300.dp)
        )

        Spacer(modifier = Modifier.height(28.dp))

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = CardBackground,
            border = BorderStroke(1.dp, BorderLight)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 32.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = formatCountdown(remainingSeconds),
                    fontSize = 40.sp,
                    fontWeight = FontWeight.Bold,
                    color = DangerRed
                )
                Text(
                    text = "qayta urinishgacha",
                    fontSize = 12.5.sp,
                    color = TextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        PinDots(
            pinLength = 0,
            isError = false,
            modifier = Modifier.alpha(0.4f)
        )

        Spacer(modifier = Modifier.weight(1f))

        OutlinedButton(
            onClick = onPasswordRelogin,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, BorderMedium),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = CardBackground,
                contentColor = TextPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text("Parol bilan qayta kirish", fontSize = 16.sp, fontWeight = FontWeight.Medium)
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Muammo bo'lsa, parol bilan qayta kirib yangi PIN o'rnatishingiz mumkin.",
            fontSize = 12.5.sp,
            color = TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = 28.dp)
        )
    }
}

@Composable
private fun BiometricOnboardView(
    onEnable: () -> Unit,
    onSkip: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Spacer(modifier = Modifier.height(60.dp))

        Box(
            modifier = Modifier
                .size(112.dp)
                .clip(CircleShape)
                .background(IndigoContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Fingerprint,
                contentDescription = null,
                tint = IndigoPrimary,
                modifier = Modifier.size(56.dp)
            )
        }

        Text(
            text = "Barmoq izi bilan kirasizmi?",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            textAlign = TextAlign.Center
        )

        Text(
            text = "Har safar PIN yozish shart emas. Barmoq izi faqat shu telefonda saqlanadi, maktabga yuborilmaydi.",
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
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BiometricBenefitRow("1 soniyada ochiladi")
                BiometricBenefitRow("PIN kod zaxira sifatida qoladi")
                BiometricBenefitRow("Profil → Xavfsizlik bo'limida o'chirish mumkin")
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        Button(
            onClick = onEnable,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text("Yoqish", fontSize = 16.sp, fontWeight = FontWeight.Medium, color = Color.White)
        }

        TextButton(
            onClick = onSkip,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text("Hozir emas", fontSize = 16.sp, fontWeight = FontWeight.Medium, color = Color(0xFF374151))
        }
    }
}

@Composable
private fun BiometricBenefitRow(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(Icons.Default.Check, null, tint = GradeMint, modifier = Modifier.size(20.dp))
        Text(text = text, fontSize = 14.sp, color = TextPrimary)
    }
}
