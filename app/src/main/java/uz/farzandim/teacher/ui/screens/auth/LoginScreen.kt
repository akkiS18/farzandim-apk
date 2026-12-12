package uz.farzandim.teacher.ui.screens.auth

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.farzandim.teacher.ui.components.EditorialButton
import uz.farzandim.teacher.ui.components.EditorialButtonStyle
import uz.farzandim.teacher.ui.components.EditorialSubTopBar
import uz.farzandim.teacher.ui.theme.*
import uz.farzandim.teacher.ui.viewmodel.AuthUiState
import uz.farzandim.teacher.ui.viewmodel.AuthViewModel

class UzbekPhoneVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text.take(9)
        val formatted = StringBuilder()
        for (i in raw.indices) {
            formatted.append(raw[i])
            if ((i == 1 || i == 4 || i == 6) && i != raw.lastIndex) {
                formatted.append(" ")
            }
        }
        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val clamped = offset.coerceIn(0, raw.length)
                return when {
                    clamped <= 2 -> clamped
                    clamped <= 5 -> clamped + 1
                    clamped <= 7 -> clamped + 2
                    else -> clamped + 3
                }.coerceAtMost(formatted.length)
            }
            override fun transformedToOriginal(offset: Int): Int {
                val clamped = offset.coerceIn(0, formatted.length)
                val orig = when {
                    clamped <= 2 -> clamped
                    clamped <= 6 -> (clamped - 1).coerceAtLeast(0)
                    clamped <= 9 -> (clamped - 2).coerceAtLeast(0)
                    else -> (clamped - 3).coerceAtLeast(0)
                }
                return orig.coerceAtMost(raw.length)
            }
        }
        return TransformedText(AnnotatedString(formatted.toString()), offsetMapping)
    }
}

@Composable
fun LoginScreen(
    viewModel: AuthViewModel,
    onChangeSchool: () -> Unit,
    onLoginSuccess: () -> Unit
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val currentSubdomain by viewModel.subdomain.collectAsState()
    val currentSchoolName by viewModel.currentSchoolName.collectAsState()

    var phoneInput by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var rememberMe by remember { mutableStateOf(true) }
    var showForgotDialog by remember { mutableStateOf(false) }

    val phoneTransformation = remember { UzbekPhoneVisualTransformation() }

    val errState = uiState as? AuthUiState.Error
    var remainingLockSeconds by remember(errState) { mutableIntStateOf(errState?.lockedUntilSeconds ?: 0) }
    LaunchedEffect(errState) {
        var secs = errState?.lockedUntilSeconds ?: 0
        remainingLockSeconds = secs
        while (secs > 0) {
            kotlinx.coroutines.delay(1000L)
            secs--
            remainingLockSeconds = secs
        }
    }

    LaunchedEffect(uiState) {
        if (uiState is AuthUiState.Authenticated) {
            onLoginSuccess()
        }
    }

    val schoolCode = remember(currentSchoolName) {
        Regex("\\d+").find(currentSchoolName)?.value?.take(3)
            ?: currentSchoolName.trim().split(" ").filter { it.isNotBlank() }.take(2).mapNotNull { it.firstOrNull()?.uppercaseChar() }.joinToString("").ifEmpty { "M" }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .navigationBarsPadding()
    ) {
        EditorialSubTopBar(
            title = "Tizimga kirish",
            subtitle = "2-qadam · 2 dan",
            onBack = onChangeSchool
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Selected School Card (v2 ShapeMd + CircleShape badge)
            Surface(
                color = CardBackground,
                border = BorderStroke(1.dp, BorderLight),
                shape = ShapeMd,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(ShapeMd)
                    .clickable { onChangeSchool() }
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier.size(34.dp).clip(CircleShape).background(OxfordSlate),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(schoolCode, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = androidx.compose.ui.graphics.Color.White)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = currentSchoolName.ifBlank { "$currentSubdomain.farzandim-edu.uz" },
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = TextPrimary
                        )
                        Text(
                            text = "$currentSubdomain.farzandim-edu.uz",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = TextMuted
                        )
                    }
                    Text(
                        text = "O'zgartirish",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = HarvardCrimson
                    )
                }
            }

            // Phone Input
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "TELEFON RAQAM",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 0.8.sp,
                    color = TextMuted
                )
                OutlinedTextField(
                    value = phoneInput,
                    onValueChange = { input ->
                        viewModel.clearError()
                        val digits = input.filter { it.isDigit() }
                        val local = if (digits.startsWith("998") && digits.length > 9) digits.drop(3)
                        else if (digits.startsWith("998") && digits.length <= 3) ""
                        else digits
                        if (local.length <= 9) phoneInput = local
                    },
                    placeholder = { Text("90 123 45 67") },
                    prefix = {
                        Text("+998 ", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    },
                    visualTransformation = phoneTransformation,
                    singleLine = true,
                    shape = ShapeMd,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = OxfordSlate,
                        unfocusedBorderColor = BorderMedium,
                        focusedContainerColor = CardBackground,
                        unfocusedContainerColor = CardBackground
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Password Input
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "PAROL",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 0.8.sp,
                    color = TextMuted
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        viewModel.clearError()
                        password = it
                    },
                    placeholder = { Text("Parolingizni kiriting") },
                    singleLine = true,
                    shape = ShapeMd,
                    isError = uiState is AuthUiState.Error,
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
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = OxfordSlate,
                        unfocusedBorderColor = BorderMedium,
                        errorBorderColor = HarvardCrimson,
                        focusedContainerColor = CardBackground,
                        unfocusedContainerColor = CardBackground
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                if (errState != null) {
                    if (remainingLockSeconds > 0) {
                        val mins = remainingLockSeconds / 60
                        val secs = remainingLockSeconds % 60
                        Surface(
                            color = RoseBadgeBg,
                            border = BorderStroke(1.dp, RoseBadgeBorder),
                            shape = ShapeMd,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.LockClock, contentDescription = null, tint = RoseBadge, modifier = Modifier.size(18.dp))
                                Text(
                                    text = String.format("Bloklandi · %02d:%02d dan so'ng qayta urinib ko'ring", mins, secs),
                                    color = RoseBadge,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    } else {
                        val errMsg = if (errState.remainingAttempts != null && errState.remainingAttempts > 0) {
                            "${errState.message}. ${errState.remainingAttempts} ta urinish qoldi."
                        } else {
                            errState.message
                        }
                        Text(
                            text = errMsg,
                            color = HarvardCrimson,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Remember me & Forgot Password
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { rememberMe = !rememberMe }
                ) {
                    Checkbox(
                        checked = rememberMe,
                        onCheckedChange = { rememberMe = it },
                        colors = CheckboxDefaults.colors(checkedColor = OxfordSlate)
                    )
                    Text("Meni eslab qol", fontSize = 13.sp, color = TextSecondary)
                }

                TextButton(onClick = { showForgotDialog = true }) {
                    Text(
                        text = "Parolni unutdim",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = HarvardCrimson
                    )
                }
            }

            Surface(
                color = AppBackground,
                border = BorderStroke(1.dp, BorderLight),
                shape = ShapeMd,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = TextMuted, modifier = Modifier.size(16.dp))
                    Text(
                        text = "Kirgandan so'ng ilovani himoyalash uchun 4 xonali PIN kod o'rnatasiz.",
                        fontSize = 12.sp,
                        color = TextMuted
                    )
                }
            }

            EditorialButton(
                text = "Kirish",
                style = EditorialButtonStyle.CRIMSON,
                enabled = remainingLockSeconds <= 0,
                isLoading = uiState is AuthUiState.Loading,
                onClick = {
                    viewModel.login(if (phoneInput.isNotBlank()) "+998$phoneInput" else "", password)
                },
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                Text("Kirish orqali ", fontSize = 12.sp, color = TextMuted)
                Text(
                    text = "maxfiylik siyosati",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = HarvardCrimson,
                    modifier = Modifier.clickable {
                        try {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://farzandim-edu.uz/privacy")))
                        } catch (_: Exception) {}
                    }
                )
                Text("ga rozilik bildirasiz", fontSize = 12.sp, color = TextMuted)
            }
        }
    }

    if (showForgotDialog) {
        AlertDialog(
            onDismissRequest = { showForgotDialog = false },
            shape = ShapeDialog,
            containerColor = CardBackground,
            title = {
                Text("Parolni tiklash", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, color = TextPrimary)
            },
            text = {
                Text(
                    text = "Parolingizni unutgan bo'lsangiz, maktabingiz ma'muriga (Admin) murojaat qiling — u sizga yangi vaqtinchalik parol beradi.",
                    fontSize = 13.sp,
                    color = TextSecondary
                )
            },
            confirmButton = {
                EditorialButton(
                    text = "Tushunarli",
                    style = EditorialButtonStyle.OXFORD,
                    compact = true,
                    onClick = { showForgotDialog = false }
                )
            }
        )
    }
}
