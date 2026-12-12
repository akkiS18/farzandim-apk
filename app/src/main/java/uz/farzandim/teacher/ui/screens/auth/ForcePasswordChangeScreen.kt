package uz.farzandim.teacher.ui.screens.auth

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.farzandim.teacher.ui.components.EditorialButton
import uz.farzandim.teacher.ui.components.EditorialButtonStyle
import uz.farzandim.teacher.ui.components.EditorialSubTopBar
import uz.farzandim.teacher.ui.components.EditorialTag
import uz.farzandim.teacher.ui.theme.*
import uz.farzandim.teacher.ui.viewmodel.AuthViewModel

@Composable
fun ForcePasswordChangeScreen(
    authViewModel: AuthViewModel,
    isForced: Boolean,
    onCompleted: () -> Unit,
    onBack: () -> Unit = {},
    onLogout: () -> Unit = {}
) {
    val pendingTempPassword by authViewModel.pendingTempPassword.collectAsState()
    val userPhone by authViewModel.userPhone.collectAsState()
    val isSaving by authViewModel.isChangingPassword.collectAsState()
    val changeResult by authViewModel.passwordChangeState.collectAsState()

    var currentPassword by remember { mutableStateOf(pendingTempPassword ?: "") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPwd by remember { mutableStateOf(false) }

    val needsOldPasswordInput = !isForced || pendingTempPassword.isNullOrBlank()
    val hasMinLen = newPassword.length >= 8
    val hasLetterAndDigit = newPassword.any { it.isLetter() } && newPassword.any { it.isDigit() }
    val phoneTail = userPhone?.filter { it.isDigit() }?.takeLast(7) ?: ""
    val notLikePhone = phoneTail.isBlank() || !newPassword.contains(phoneTail)
    val matchesConfirm = newPassword.isNotEmpty() && newPassword == confirmPassword
    val strengthScore = listOf(hasMinLen, hasLetterAndDigit, notLikePhone).count { it }

    BackHandler(enabled = isForced) {
        // Forced password reset has no back escape without saving or logging out
    }

    LaunchedEffect(Unit) {
        authViewModel.clearPasswordChangeState()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .navigationBarsPadding()
    ) {
        if (!isForced) {
            EditorialSubTopBar(
                title = "Parolni o'zgartirish",
                subtitle = "Hisob xavfsizligi",
                onBack = onBack
            )
        } else {
            Spacer(modifier = Modifier.statusBarsPadding().height(8.dp))
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (isForced) {
                EditorialTag(
                    text = "Xavfsizlik talabi",
                    fg = HarvardCrimson,
                    bg = HarvardCrimsonLight,
                    border = CrimsonBorder
                )
            }

            Text(
                text = "Yangi parol o'rnating",
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                color = TextPrimary
            )
            Text(
                text = if (isForced)
                    "Siz vaqtinchalik parol bilan kirdingiz. Davom etish uchun o'zingizning parolingizni o'rnating."
                else
                    "Xavfsizlik uchun kuchli paroldan foydalaning.",
                fontSize = 13.sp,
                color = TextSecondary
            )

            if (needsOldPasswordInput) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "JORIY PAROL",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = TextMuted
                    )
                    OutlinedTextField(
                        value = currentPassword,
                        onValueChange = { currentPassword = it },
                        singleLine = true,
                        shape = RoundedCornerShape(0.dp),
                        visualTransformation = if (showPwd) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "YANGI PAROL",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = TextMuted
                )
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it },
                    singleLine = true,
                    shape = RoundedCornerShape(0.dp),
                    visualTransformation = if (showPwd) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { showPwd = !showPwd }) {
                            Icon(if (showPwd) Icons.Default.Visibility else Icons.Default.VisibilityOff, contentDescription = null, tint = TextMuted)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Password strength bar & checklist
            Surface(
                color = CardBackground,
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Parol kuchi", fontSize = 12.sp, color = TextSecondary)
                        Text(
                            text = when (strengthScore) {
                                3 -> "Yaxshi"
                                2 -> "O'rtacha"
                                else -> "Zaif"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = when (strengthScore) {
                                3 -> EmeraldBadge
                                2 -> AmberBadge
                                else -> RoseBadge
                            }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (i in 1..3) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(4.dp)
                                    .background(
                                        if (i <= strengthScore) {
                                            when (strengthScore) {
                                                3 -> EmeraldBadge
                                                2 -> AmberBadge
                                                else -> RoseBadge
                                            }
                                        } else BorderLight
                                    )
                            )
                        }
                    }
                    PasswordRuleRow("Kamida 8 ta belgi", hasMinLen)
                    PasswordRuleRow("Harf va raqam aralash", hasLetterAndDigit)
                    PasswordRuleRow("Telefon raqamingizga o'xshamasin", notLikePhone)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "PAROLNI TAKRORLANG",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = TextMuted
                )
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    singleLine = true,
                    shape = RoundedCornerShape(0.dp),
                    isError = confirmPassword.isNotEmpty() && !matchesConfirm,
                    visualTransformation = if (showPwd) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )
                if (confirmPassword.isNotEmpty() && !matchesConfirm) {
                    Text("Parollar mos kelmadi", color = HarvardCrimson, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            changeResult?.exceptionOrNull()?.let { err ->
                Text(
                    text = err.message ?: "Parolni o'zgartirishda xatolik",
                    color = HarvardCrimson,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            EditorialButton(
                text = "Saqlash va davom etish",
                style = EditorialButtonStyle.CRIMSON,
                isLoading = isSaving,
                enabled = currentPassword.isNotBlank() && hasMinLen && hasLetterAndDigit && matchesConfirm,
                onClick = {
                    authViewModel.changePassword(currentPassword, newPassword, onCompleted)
                },
                modifier = Modifier.fillMaxWidth()
            )

            if (isForced) {
                EditorialButton(
                    text = "Akkauntdan chiqish",
                    style = EditorialButtonStyle.OUTLINE,
                    onClick = { authViewModel.logout(onLogout) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun PasswordRuleRow(label: String, ok: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = if (ok) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (ok) EmeraldBadge else TextMuted,
            modifier = Modifier.size(15.dp)
        )
        Text(label, fontSize = 12.sp, color = if (ok) TextPrimary else TextMuted)
    }
}
