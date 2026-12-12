package uz.farzandim.parent.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.farzandim.parent.ui.theme.*
import uz.farzandim.parent.ui.viewmodel.AuthViewModel

private data class PasswordValidation(
    val hasMinLength: Boolean,
    val hasLetterAndDigit: Boolean,
    val differsFromPassport: Boolean,
    val differsFromOld: Boolean,
    val matchesConfirm: Boolean
) {
    val passedCount: Int
        get() = listOf(hasMinLength, hasLetterAndDigit, differsFromPassport, differsFromOld).count { it }
    val allStrong: Boolean
        get() = hasMinLength && hasLetterAndDigit && differsFromPassport && differsFromOld && matchesConfirm
}

private fun evaluatePassword(
    newPwd: String,
    confirmPwd: String,
    oldPwd: String,
    passport: String?
): PasswordValidation {
    val cleanPassport = passport?.filter { it.isLetterOrDigit() }?.lowercase().orEmpty()
    val lowerNew = newPwd.lowercase()
    return PasswordValidation(
        hasMinLength = newPwd.length >= 8,
        hasLetterAndDigit = newPwd.any { it.isLetter() } && newPwd.any { it.isDigit() },
        differsFromPassport = newPwd.isNotEmpty() && (cleanPassport.isBlank() || !lowerNew.contains(cleanPassport)),
        differsFromOld = newPwd.isNotEmpty() && newPwd != oldPwd,
        matchesConfirm = newPwd.isNotEmpty() && newPwd == confirmPwd
    )
}

/**
 * Maket 1.7 "Birinchi kirish · yangi parol" (`A-YangiParol.dc.html`):
 * Majburiy birinchi kirish parolini almashtirish ekrani.
 */
@Composable
fun FirstLoginPasswordScreen(
    authViewModel: AuthViewModel,
    initialOldPassword: String,
    passport: String?,
    onSuccess: () -> Unit,
    onSkip: () -> Unit = {}
) {
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showNew by remember { mutableStateOf(false) }
    var showConfirm by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val validation = remember(newPassword, confirmPassword, initialOldPassword, passport) {
        evaluatePassword(newPassword, confirmPassword, initialOldPassword, passport)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "1-qadam / 2",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = IndigoPrimary
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Yangi parol o'rnating",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Text(
                text = "Maktab bergan vaqtinchalik parolni faqat siz biladigan parolga almashtiring.",
                fontSize = 14.sp,
                color = TextSecondary
            )
        }

        LabeledPasswordBox(
            label = "Yangi parol",
            value = newPassword,
            onValueChange = {
                newPassword = it
                errorMessage = null
            },
            visible = showNew,
            onToggleVisible = { showNew = !showNew },
            isError = errorMessage != null
        )

        // 4-segment strength indicator
        if (newPassword.isNotEmpty()) {
            val activeSegments = validation.passedCount
            val (barColor, labelText) = when {
                activeSegments <= 1 -> GradeCoral to "Juda zaif"
                activeSegments == 2 -> GradeAmber to "O'rtacha"
                activeSegments == 3 -> GradeMint to "Yaxshi parol"
                else -> GradeMint to "Kuchli parol"
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    repeat(4) { idx ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (idx < activeSegments) barColor else BorderLight)
                        )
                    }
                }
                Text(
                    text = labelText,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = barColor
                )
            }
        }

        // Checklist card
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = CardBackground,
            border = BorderStroke(1.dp, BorderLight),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PasswordRequirementRow("Kamida 8 ta belgi", validation.hasMinLength)
                PasswordRequirementRow("Harf va raqam bor", validation.hasLetterAndDigit)
                PasswordRequirementRow("Pasport raqamingizdan farq qiladi", validation.differsFromPassport)
                PasswordRequirementRow("Vaqtinchalik paroldan farq qiladi", validation.differsFromOld)
            }
        }

        LabeledPasswordBox(
            label = "Parolni takrorlang",
            value = confirmPassword,
            onValueChange = {
                confirmPassword = it
                errorMessage = null
            },
            visible = showConfirm,
            onToggleVisible = { showConfirm = !showConfirm },
            isError = confirmPassword.isNotEmpty() && !validation.matchesConfirm
        )

        if (confirmPassword.isNotEmpty() && !validation.matchesConfirm) {
            InlinePasswordError("Parollar mos kelmadi")
        }

        errorMessage?.let { err ->
            InlinePasswordError(err)
        }

        Spacer(modifier = Modifier.weight(1f, fill = true))

        Button(
            onClick = {
                if (validation.allStrong && !isSaving) {
                    isSaving = true
                    errorMessage = null
                    authViewModel.changePassword(initialOldPassword, newPassword) { res ->
                        isSaving = false
                        res.onSuccess { onSuccess() }
                            .onFailure { errorMessage = it.message ?: "Parolni saqlab bo'lmadi" }
                    }
                }
            },
            enabled = validation.allStrong && !isSaving,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = IndigoPrimary,
                disabledContainerColor = BorderLight,
                disabledContentColor = TextMuted
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            if (isSaving) {
                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
            } else {
                Text("Saqlash va davom etish", fontSize = 16.sp, fontWeight = FontWeight.Medium)
            }
        }

        OutlinedButton(
            onClick = onSkip,
            enabled = !isSaving,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, BorderMedium),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = CardBackground,
                contentColor = TextPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Text("Eski parolda qolish", fontSize = 15.sp, fontWeight = FontWeight.Medium)
        }

        Text(
            text = "Keyinroq Profil → Parol bo'limidan yangi parol o'rnatishingiz mumkin.",
            fontSize = 12.5.sp,
            color = TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * Maket 6.6 "Parolni o'zgartirish" (`P-Parol.dc.html`):
 * Profil sozlamalaridan joriy parolni o'zgartirish ekrani.
 */
@Composable
fun ChangePasswordScreen(
    authViewModel: AuthViewModel,
    onBack: () -> Unit
) {
    val passport by authViewModel.userPassport.collectAsState()
    var oldPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showOld by remember { mutableStateOf(false) }
    var showNew by remember { mutableStateOf(false) }
    var showConfirm by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }

    val validation = remember(newPassword, confirmPassword, oldPassword, passport) {
        evaluatePassword(newPassword, confirmPassword, oldPassword, passport)
    }
    val onlyDigitsError = newPassword.length >= 8 && newPassword.all { it.isDigit() }
    val canSubmit = oldPassword.isNotEmpty() && validation.allStrong && !isSaving

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
    ) {
        // White top bar
        Surface(color = CardBackground, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Orqaga",
                            tint = Color(0xFF374151)
                        )
                    }
                    Text(
                        text = "Parolni o'zgartirish",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
                HorizontalDivider(color = BorderLight)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            LabeledPasswordBox(
                label = "Hozirgi parol",
                value = oldPassword,
                onValueChange = {
                    oldPassword = it
                    errorMessage = null
                },
                visible = showOld,
                onToggleVisible = { showOld = !showOld }
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LabeledPasswordBox(
                    label = "Yangi parol",
                    value = newPassword,
                    onValueChange = {
                        newPassword = it
                        errorMessage = null
                    },
                    visible = showNew,
                    onToggleVisible = { showNew = !showNew },
                    isError = onlyDigitsError
                )
                if (onlyDigitsError) {
                    InlinePasswordError("Faqat raqamlardan iborat. Harf ham qo'shing.")
                } else if (newPassword.isNotEmpty() && !validation.hasMinLength) {
                    InlinePasswordError("Kamida 8 ta belgi kiriting.")
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LabeledPasswordBox(
                    label = "Yangi parolni takrorlang",
                    value = confirmPassword,
                    onValueChange = {
                        confirmPassword = it
                        errorMessage = null
                    },
                    visible = showConfirm,
                    onToggleVisible = { showConfirm = !showConfirm },
                    isError = confirmPassword.isNotEmpty() && !validation.matchesConfirm
                )
                if (confirmPassword.isNotEmpty() && !validation.matchesConfirm) {
                    InlinePasswordError("Parollar mos kelmadi.")
                }
            }

            errorMessage?.let { InlinePasswordError(it) }

            successMessage?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = GradeMintBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Check, null, tint = GradeMintText, modifier = Modifier.size(18.dp))
                        Text(msg, color = GradeMintText, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f, fill = true))

            Button(
                onClick = {
                    if (canSubmit) {
                        isSaving = true
                        errorMessage = null
                        authViewModel.changePassword(oldPassword, newPassword) { res ->
                            isSaving = false
                            res.onSuccess {
                                successMessage = "Parol muvaffaqiyatli yangilandi"
                                oldPassword = ""
                                newPassword = ""
                                confirmPassword = ""
                            }.onFailure {
                                errorMessage = it.message ?: "Parolni o'zgartirishda xatolik"
                            }
                        }
                    }
                },
                enabled = canSubmit,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = IndigoPrimary,
                    disabledContainerColor = BorderLight,
                    disabledContentColor = TextMuted
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                if (isSaving) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                } else {
                    Text("Saqlash", fontSize = 16.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
private fun PasswordRequirementRow(text: String, met: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = if (met) Icons.Default.Check else Icons.Outlined.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (met) GradeMint else TextHint,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = text,
            fontSize = 13.5.sp,
            color = if (met) TextPrimary else TextSecondary
        )
    }
}

@Composable
private fun InlinePasswordError(message: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = Icons.Default.ErrorOutline,
            contentDescription = null,
            tint = DangerRed,
            modifier = Modifier.size(16.dp)
        )
        Text(text = message, fontSize = 13.sp, color = DangerRed)
    }
}

@Composable
private fun LabeledPasswordBox(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    visible: Boolean,
    onToggleVisible: () -> Unit,
    isError: Boolean = false
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = Color(0xFF374151)
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            isError = isError,
            shape = RoundedCornerShape(12.dp),
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            trailingIcon = {
                IconButton(onClick = onToggleVisible) {
                    Icon(
                        imageVector = if (visible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                        contentDescription = null,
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
    }
}
