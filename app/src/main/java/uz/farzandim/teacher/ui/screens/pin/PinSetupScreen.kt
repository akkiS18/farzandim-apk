package uz.farzandim.teacher.ui.screens.pin

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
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
import kotlinx.coroutines.launch
import uz.farzandim.teacher.data.local.SessionManager
import uz.farzandim.teacher.ui.components.EditorialButton
import uz.farzandim.teacher.ui.components.EditorialButtonStyle
import uz.farzandim.teacher.ui.components.EditorialSubTopBar
import uz.farzandim.teacher.ui.components.PinDots
import uz.farzandim.teacher.ui.components.PinKeypad
import uz.farzandim.teacher.ui.theme.*
import uz.farzandim.teacher.util.BiometricHelper

@Composable
fun PinSetupScreen(
    sessionManager: SessionManager,
    onSetupComplete: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var step by remember { mutableIntStateOf(1) }
    var firstPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showBiometricDialog by remember { mutableStateOf(false) }

    val currentPin = if (step == 1) firstPin else confirmPin

    fun handleDigit(digit: String) {
        if (currentPin.length >= 4) return
        if (step == 1) {
            val newPin = firstPin + digit
            firstPin = newPin
            if (newPin.length == 4) step = 2
        } else {
            val newConfirm = confirmPin + digit
            confirmPin = newConfirm
            if (newConfirm.length == 4) {
                if (newConfirm == firstPin) {
                    coroutineScope.launch {
                        sessionManager.savePin(newConfirm)
                        if (BiometricHelper.isBiometricAvailable(context) && onBack == null) {
                            showBiometricDialog = true
                        } else {
                            onSetupComplete()
                        }
                    }
                } else {
                    isError = true
                    errorMessage = "PIN kodlar mos kelmadi. Qaytadan kiriting!"
                    firstPin = ""
                    confirmPin = ""
                    step = 1
                }
            }
        }
    }

    fun handleBackspace() {
        if (step == 1) {
            if (firstPin.isNotEmpty()) {
                firstPin = firstPin.dropLast(1)
                isError = false
                errorMessage = null
            }
        } else {
            if (confirmPin.isNotEmpty()) confirmPin = confirmPin.dropLast(1) else step = 1
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = AppBackground) {
        Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
            if (onBack != null) {
                EditorialSubTopBar(
                    title = "PIN kodni o'zgartirish",
                    onBack = onBack
                )
            } else {
                Spacer(modifier = Modifier.statusBarsPadding())
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(top = 24.dp)
                ) {
                    Box(
                        modifier = Modifier.size(56.dp).background(OxfordSlate),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
                    }

                    Text(
                        text = if (step == 1) "PIN kod o'rnating" else "PIN kodni tasdiqlang",
                        fontFamily = FontFamily.Serif,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )

                    Text(
                        text = if (step == 1)
                            "Ilovaga tezkor va xavfsiz kirish uchun 4 xonali shaxsiy kod kiriting"
                        else
                            "Tasdiqlash uchun xuddi shu kodni qayta kiriting",
                        fontSize = 13.sp,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(14.dp))

                    PinDots(pinLength = currentPin.length, isError = isError)

                    AnimatedVisibility(visible = errorMessage != null) {
                        Text(
                            text = errorMessage ?: "",
                            color = HarvardCrimson,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }

                PinKeypad(
                    onDigitClick = { handleDigit(it) },
                    onBackspaceClick = { handleBackspace() },
                    showBiometric = false,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
            }
        }
    }

    if (showBiometricDialog) {
        AlertDialog(
            onDismissRequest = {
                coroutineScope.launch {
                    sessionManager.setBiometricEnabled(false)
                    onSetupComplete()
                }
            },
            shape = RoundedCornerShape(0.dp),
            containerColor = CardBackground,
            icon = {
                Icon(Icons.Default.Fingerprint, contentDescription = null, tint = HarvardCrimson, modifier = Modifier.size(36.dp))
            },
            title = {
                Text("Biometrik kirish", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, color = TextPrimary)
            },
            text = {
                Text(
                    "Keyingi safar ilovaga tezroq kirish uchun barmoq izi yoki Face ID dan foydalanishni yoqasizmi?",
                    fontSize = 13.sp,
                    color = TextSecondary
                )
            },
            confirmButton = {
                EditorialButton(
                    text = "Yoqish",
                    style = EditorialButtonStyle.CRIMSON,
                    compact = true,
                    onClick = {
                        coroutineScope.launch {
                            sessionManager.setBiometricEnabled(true)
                            showBiometricDialog = false
                            onSetupComplete()
                        }
                    }
                )
            },
            dismissButton = {
                EditorialButton(
                    text = "Keyinroq",
                    style = EditorialButtonStyle.OUTLINE,
                    compact = true,
                    onClick = {
                        coroutineScope.launch {
                            sessionManager.setBiometricEnabled(false)
                            showBiometricDialog = false
                            onSetupComplete()
                        }
                    }
                )
            }
        )
    }
}
