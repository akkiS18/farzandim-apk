package uz.farzandim.teacher.ui.screens.pin

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import uz.farzandim.teacher.data.local.SessionManager
import uz.farzandim.teacher.ui.components.EditorialButton
import uz.farzandim.teacher.ui.components.EditorialButtonStyle
import uz.farzandim.teacher.ui.components.PinDots
import uz.farzandim.teacher.ui.components.PinKeypad
import uz.farzandim.teacher.ui.theme.*
import uz.farzandim.teacher.ui.viewmodel.AuthViewModel
import uz.farzandim.teacher.util.BiometricHelper
import uz.farzandim.teacher.util.SecurityHelper

@Composable
fun PinLockScreen(
    sessionManager: SessionManager,
    authViewModel: AuthViewModel,
    onUnlockSuccess: () -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val userFullName by authViewModel.userFullName.collectAsState()
    val currentSchoolName by authViewModel.currentSchoolName.collectAsState()

    val initials = remember(userFullName) {
        userFullName.split(" ").filter { it.isNotBlank() }.take(2)
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }.joinToString("").ifEmpty { "O'" }
    }

    var enteredPin by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isBiometricSupported by remember { mutableStateOf(false) }
    var isBiometricEnabled by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var forgotPinMode by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val available = BiometricHelper.isBiometricAvailable(context)
        val enabled = sessionManager.isBiometricEnabled()
        isBiometricSupported = available
        isBiometricEnabled = enabled

        if (available && enabled && context is FragmentActivity) {
            BiometricHelper.showBiometricPrompt(
                activity = context,
                onSuccess = { onUnlockSuccess() },
                onError = {}
            )
        }
    }

    fun promptBiometric() {
        if (isBiometricSupported && context is FragmentActivity) {
            BiometricHelper.showBiometricPrompt(
                activity = context,
                onSuccess = { onUnlockSuccess() },
                onError = {}
            )
        }
    }

    fun handleDigit(digit: String) {
        if (SecurityHelper.isLockedOut()) {
            val secs = SecurityHelper.getRemainingLockoutSeconds()
            isError = true
            errorMessage = "Juda ko'p urinish. $secs soniyadan so'ng urinib ko'ring"
            return
        }
        if (enteredPin.length >= 4) return

        val newPin = enteredPin + digit
        enteredPin = newPin
        isError = false
        errorMessage = null

        if (newPin.length == 4) {
            coroutineScope.launch {
                val isValid = sessionManager.verifyPin(newPin)
                if (isValid) {
                    SecurityHelper.resetAttempts()
                    onUnlockSuccess()
                } else {
                    val lockedNow = SecurityHelper.recordFailedAttempt()
                    isError = true
                    errorMessage = if (lockedNow) {
                        val secs = SecurityHelper.getRemainingLockoutSeconds()
                        "5 marta xato! $secs soniyaga bloklandi"
                    } else {
                        "PIN kod noto'g'ri. Qaytadan urinib ko'ring!"
                    }
                    delay(300)
                    enteredPin = ""
                }
            }
        }
    }

    fun handleBackspace() {
        if (enteredPin.isNotEmpty()) {
            enteredPin = enteredPin.dropLast(1)
            isError = false
            errorMessage = null
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = AppBackground) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 28.dp)
            ) {
                Box(
                    modifier = Modifier.size(64.dp).background(OxfordSlate),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initials,
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(Modifier.height(4.dp))

                Text(
                    text = currentSchoolName,
                    fontSize = 12.sp,
                    color = TextMuted,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = userFullName,
                    fontFamily = FontFamily.Serif,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "PIN kodni kiriting",
                    fontSize = 13.sp,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(14.dp))

                PinDots(pinLength = enteredPin.length, isError = isError)

                AnimatedVisibility(visible = errorMessage != null) {
                    Text(
                        text = errorMessage ?: "",
                        color = HarvardCrimson,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier.padding(bottom = 10.dp)
            ) {
                PinKeypad(
                    onDigitClick = { handleDigit(it) },
                    onBackspaceClick = { handleBackspace() },
                    showBiometric = isBiometricSupported && isBiometricEnabled,
                    onBiometricClick = { promptBiometric() }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Text(
                        text = "PIN'ni unutdim",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = HarvardCrimson,
                        modifier = Modifier
                            .clickable {
                                forgotPinMode = true
                                showLogoutDialog = true
                            }
                            .padding(8.dp)
                    )
                    Text(
                        text = "Boshqa akkaunt",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextSecondary,
                        modifier = Modifier
                            .clickable {
                                forgotPinMode = false
                                showLogoutDialog = true
                            }
                            .padding(8.dp)
                    )
                }
            }
        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            shape = RoundedCornerShape(0.dp),
            containerColor = CardBackground,
            title = {
                Text(
                    text = if (forgotPinMode) "PIN kodni tiklash" else "Hisobdan chiqish",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            },
            text = {
                Text(
                    text = if (forgotPinMode)
                        "Yangi PIN o'rnatish uchun hisobdan chiqib, telefon raqami va parol bilan qayta kiring."
                    else
                        "Boshqa akkauntga kirish uchun hozirgi hisobdan chiqasiz. Yuborilmagan oflayn baholar o'chib ketishi mumkin.",
                    fontSize = 13.sp,
                    color = TextSecondary
                )
            },
            confirmButton = {
                EditorialButton(
                    text = "Chiqish",
                    style = EditorialButtonStyle.CRIMSON,
                    compact = true,
                    onClick = {
                        showLogoutDialog = false
                        authViewModel.logout(onLogout)
                    }
                )
            },
            dismissButton = {
                EditorialButton(
                    text = "Bekor",
                    style = EditorialButtonStyle.OUTLINE,
                    compact = true,
                    onClick = { showLogoutDialog = false }
                )
            }
        )
    }
}
