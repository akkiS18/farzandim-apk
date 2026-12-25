package uz.farzandim.parent.ui.screens.auth

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import uz.farzandim.parent.data.model.normalizePublicUsername
import uz.farzandim.parent.ui.theme.*
import uz.farzandim.parent.ui.viewmodel.AuthViewModel
import uz.farzandim.parent.ui.viewmodel.PublicAuthState
import uz.farzandim.parent.ui.viewmodel.UsernameCheckState

@Composable
fun PublicGamesAuthScreen(
    viewModel: AuthViewModel,
    onAuthSuccess: () -> Unit,
    onBack: () -> Unit
) {
    val usernameCheckState by viewModel.usernameCheckState.collectAsState()
    val publicAuthState by viewModel.publicAuthState.collectAsState()

    var isLoginTab by rememberSaveable { mutableStateOf(false) }
    var regStep by rememberSaveable { mutableIntStateOf(1) }

    var firstName by rememberSaveable { mutableStateOf("") }
    var lastName by rememberSaveable { mutableStateOf("") }
    var regUsername by rememberSaveable { mutableStateOf("") }
    var regPin by rememberSaveable { mutableStateOf("") }
    var regPinConfirm by rememberSaveable { mutableStateOf("") }
    var showRegPin by remember { mutableStateOf(false) }

    var loginUsername by rememberSaveable { mutableStateOf("") }
    var loginPin by rememberSaveable { mutableStateOf("") }
    var showLoginPin by remember { mutableStateOf(false) }

    LaunchedEffect(publicAuthState) {
        if (publicAuthState is PublicAuthState.Success) {
            viewModel.resetPublicAuthState()
            onAuthSuccess()
        }
    }

    // Live debounced backend username uniqueness check on Step 2
    LaunchedEffect(regUsername, isLoginTab, regStep) {
        if (!isLoginTab && regStep == 2) {
            val clean = normalizePublicUsername(regUsername)
            if (clean.isEmpty()) {
                viewModel.checkPublicUsername("")
            } else {
                delay(350)
                viewModel.checkPublicUsername(clean)
            }
        }
    }

    BackHandler {
        if (!isLoginTab && regStep > 1) {
            regStep -= 1
        } else {
            viewModel.resetPublicAuthState()
            onBack()
        }
    }

    val isLoading = publicAuthState is PublicAuthState.Loading
    val authError = (publicAuthState as? PublicAuthState.Error)?.message

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top header bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = {
                    if (!isLoginTab && regStep > 1) {
                        regStep -= 1
                    } else {
                        viewModel.resetPublicAuthState()
                        onBack()
                    }
                },
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Orqaga",
                    tint = TextPrimary
                )
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(IndigoPrimary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.SportsEsports,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Farzandim Games",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = "Maktabsiz tezkor o'yinlar rejimi",
                    fontSize = 12.5.sp,
                    color = TextSecondary
                )
            }
        }

        // 2-tab pill switcher: Ro'yxatdan o'tish | Hisobim bor
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = BorderLight.copy(alpha = 0.7f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TabPillButton(
                    text = "Ro'yxatdan o'tish",
                    selected = !isLoginTab,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        isLoginTab = false
                        viewModel.resetPublicAuthState()
                    }
                )
                TabPillButton(
                    text = "Hisobim bor",
                    selected = isLoginTab,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        isLoginTab = true
                        viewModel.resetPublicAuthState()
                    }
                )
            }
        }

        if (!isLoginTab) {
            // 3-step progress bar
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$regStep-qadam / 3",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = IndigoPrimary
                    )
                    Text(
                        text = when (regStep) {
                            1 -> "Ism va familiya"
                            2 -> "Noyob login"
                            else -> "Oddiy PIN parol"
                        },
                        fontSize = 12.5.sp,
                        color = TextMuted
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    repeat(3) { idx ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(if (idx < regStep) IndigoPrimary else BorderLight)
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CardBackground,
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (regStep) {
                        1 -> {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Ism va familiyangizni kiriting",
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Reytingda va o'yinlarda shu ism bilan ko'rinasiz.",
                                    fontSize = 13.5.sp,
                                    color = TextSecondary
                                )
                            }

                            PublicLabeledField(
                                label = "Ism",
                                value = firstName,
                                onValueChange = { firstName = it.take(60) },
                                placeholder = "Masalan: Ali",
                                capitalization = KeyboardCapitalization.Words
                            )
                            PublicLabeledField(
                                label = "Familiya",
                                value = lastName,
                                onValueChange = { lastName = it.take(60) },
                                placeholder = "Masalan: Valiyev",
                                capitalization = KeyboardCapitalization.Words
                            )

                            Button(
                                onClick = {
                                    viewModel.resetPublicAuthState()
                                    regStep = 2
                                },
                                enabled = firstName.isNotBlank() && lastName.isNotBlank(),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                            ) {
                                Text("Davom etish", fontSize = 16.sp, fontWeight = FontWeight.Medium, color = Color.White)
                            }
                        }

                        2 -> {
                            val cleanCurrent = normalizePublicUsername(regUsername)
                            val isAvailableForCurrent = usernameCheckState is UsernameCheckState.Available &&
                                (usernameCheckState as UsernameCheckState.Available).username == cleanCurrent

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Bir martalik login o'ylab toping",
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Kichik lotin harflari, raqamlar va . _ - ishlatish mumkin (kamida 3 belgi).",
                                    fontSize = 13.5.sp,
                                    color = TextSecondary
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Login",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFF374151)
                                )
                                OutlinedTextField(
                                    value = regUsername,
                                    onValueChange = { input ->
                                        regUsername = normalizePublicUsername(input)
                                    },
                                    placeholder = { Text("masalan: ali_01", color = TextHint) },
                                    singleLine = true,
                                    leadingIcon = {
                                        Text(
                                            text = "@",
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = IndigoPrimary
                                        )
                                    },
                                    trailingIcon = {
                                        when (val s = usernameCheckState) {
                                            is UsernameCheckState.Checking -> if (s.username == cleanCurrent) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(18.dp),
                                                    strokeWidth = 2.dp,
                                                    color = IndigoPrimary
                                                )
                                            }
                                            is UsernameCheckState.Available -> if (s.username == cleanCurrent) {
                                                Icon(Icons.Default.CheckCircle, null, tint = GradeMint)
                                            }
                                            is UsernameCheckState.Unavailable -> if (s.username == cleanCurrent) {
                                                Icon(Icons.Default.ErrorOutline, null, tint = DangerRed)
                                            }
                                            else -> {}
                                        }
                                    },
                                    isError = usernameCheckState is UsernameCheckState.Unavailable &&
                                        (usernameCheckState as UsernameCheckState.Unavailable).username == cleanCurrent,
                                    shape = RoundedCornerShape(12.dp),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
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

                                when (val s = usernameCheckState) {
                                    is UsernameCheckState.Checking -> if (s.username == cleanCurrent) {
                                        Text("Login tekshirilmoqda...", fontSize = 12.5.sp, color = TextSecondary)
                                    }
                                    is UsernameCheckState.Available -> if (s.username == cleanCurrent) {
                                        Text(
                                            text = s.message,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = GradeMintText
                                        )
                                    }
                                    is UsernameCheckState.Unavailable -> if (s.username == cleanCurrent) {
                                        Text(
                                            text = s.message,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = DangerRed
                                        )
                                    }
                                    is UsernameCheckState.Error -> if (s.username == cleanCurrent) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = s.message,
                                                fontSize = 12.5.sp,
                                                color = WarningOrange,
                                                modifier = Modifier.weight(1f)
                                            )
                                            TextButton(onClick = { viewModel.checkPublicUsername(cleanCurrent) }) {
                                                Text("Qayta", color = IndigoPrimary, fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                    }
                                    UsernameCheckState.Idle -> {}
                                }
                            }

                            Button(
                                onClick = {
                                    viewModel.resetPublicAuthState()
                                    regStep = 3
                                },
                                enabled = isAvailableForCurrent,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                            ) {
                                Text("Davom etish", fontSize = 16.sp, fontWeight = FontWeight.Medium, color = Color.White)
                            }
                        }

                        else -> {
                            val pinValid = regPin.trim().length >= 4
                            val pinMatches = pinValid && regPin.trim() == regPinConfirm.trim()

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Oddiy PIN parol o'rnating",
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Murakkab bo'lishi shart emas — kamida 4 ta belgi yoki raqam yetarli.",
                                    fontSize = 13.5.sp,
                                    color = TextSecondary
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = IndigoContainer,
                                border = BorderStroke(1.dp, IndigoBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Outlined.Person, null, tint = IndigoPrimary, modifier = Modifier.size(20.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${firstName.trim()} ${lastName.trim()}".trim(),
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = "@${normalizePublicUsername(regUsername)}",
                                            fontSize = 12.5.sp,
                                            color = IndigoDark
                                        )
                                    }
                                }
                            }

                            PublicPinField(
                                label = "PIN parol (kamida 4 belgi)",
                                value = regPin,
                                onValueChange = {
                                    regPin = it.take(32)
                                    if (authError != null) viewModel.resetPublicAuthState()
                                },
                                visible = showRegPin,
                                onToggleVisible = { showRegPin = !showRegPin },
                                isError = regPin.isNotEmpty() && !pinValid
                            )
                            PublicPinField(
                                label = "PIN parolni tasdiqlang",
                                value = regPinConfirm,
                                onValueChange = {
                                    regPinConfirm = it.take(32)
                                    if (authError != null) viewModel.resetPublicAuthState()
                                },
                                visible = showRegPin,
                                onToggleVisible = { showRegPin = !showRegPin },
                                isError = regPinConfirm.isNotEmpty() && !pinMatches
                            )

                            if (regPinConfirm.isNotEmpty() && !pinMatches) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Default.ErrorOutline, null, tint = DangerRed, modifier = Modifier.size(16.dp))
                                    Text("PIN parollar mos kelmadi", fontSize = 12.5.sp, color = DangerRed)
                                }
                            }

                            if (authError != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Default.ErrorOutline, null, tint = DangerRed, modifier = Modifier.size(16.dp))
                                    Text(authError, fontSize = 12.5.sp, color = DangerRed)
                                }
                            }

                            Button(
                                onClick = {
                                    viewModel.registerPublicGameUser(
                                        firstName = firstName,
                                        lastName = lastName,
                                        username = regUsername,
                                        pin = regPin
                                    )
                                },
                                enabled = pinMatches && !isLoading,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(20.dp)
                                    )
                                } else {
                                    Text(
                                        text = "Tasdiqlash va o'yinlarni boshlash",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Returning public player login tab
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = CardBackground,
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Hisobga kirish",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = "Avval yaratgan login va PIN parolingizni kiriting.",
                            fontSize = 13.5.sp,
                            color = TextSecondary
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Login",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF374151)
                        )
                        OutlinedTextField(
                            value = loginUsername,
                            onValueChange = {
                                loginUsername = normalizePublicUsername(it)
                                if (authError != null) viewModel.resetPublicAuthState()
                            },
                            placeholder = { Text("masalan: ali_01", color = TextHint) },
                            singleLine = true,
                            leadingIcon = {
                                Text(
                                    text = "@",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = IndigoPrimary
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = IndigoPrimary,
                                unfocusedBorderColor = BorderMedium,
                                focusedContainerColor = CardBackground,
                                unfocusedContainerColor = CardBackground
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    PublicPinField(
                        label = "PIN parol",
                        value = loginPin,
                        onValueChange = {
                            loginPin = it.take(32)
                            if (authError != null) viewModel.resetPublicAuthState()
                        },
                        visible = showLoginPin,
                        onToggleVisible = { showLoginPin = !showLoginPin }
                    )

                    if (authError != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.ErrorOutline, null, tint = DangerRed, modifier = Modifier.size(16.dp))
                            Text(authError, fontSize = 12.5.sp, color = DangerRed)
                        }
                    }

                    Button(
                        onClick = { viewModel.loginPublicGameUser(loginUsername, loginPin) },
                        enabled = loginUsername.length >= 3 && loginPin.trim().length >= 4 && !isLoading,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Text("O'yinlarga kirish", fontSize = 16.sp, fontWeight = FontWeight.Medium, color = Color.White)
                        }
                    }
                }
            }
        }

        // Info note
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
                    imageVector = Icons.Default.SportsEsports,
                    contentDescription = null,
                    tint = IndigoPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Bu rejimda faqat o'quv o'yinlari va reyting ochiladi. Maktab kundaligi, baholar va boshqa bo'limlar ko'rinmaydi.",
                    fontSize = 12.5.sp,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
private fun TabPillButton(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(11.dp),
        color = if (selected) CardBackground else Color.Transparent,
        shadowElevation = if (selected) 1.dp else 0.dp,
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(11.dp))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = text,
                fontSize = 13.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) IndigoPrimary else TextSecondary
            )
        }
    }
}

@Composable
private fun PublicLabeledField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None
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
            placeholder = { Text(placeholder, color = TextHint) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            keyboardOptions = KeyboardOptions(capitalization = capitalization),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = IndigoPrimary,
                unfocusedBorderColor = BorderMedium,
                focusedContainerColor = CardBackground,
                unfocusedContainerColor = CardBackground
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun PublicPinField(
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
            placeholder = { Text("Masalan: 1234", color = TextHint) },
            singleLine = true,
            isError = isError,
            leadingIcon = {
                Icon(Icons.Outlined.Lock, null, tint = TextMuted, modifier = Modifier.size(18.dp))
            },
            trailingIcon = {
                IconButton(onClick = onToggleVisible) {
                    Icon(
                        imageVector = if (visible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                        contentDescription = null,
                        tint = TextMuted
                    )
                }
            },
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            shape = RoundedCornerShape(12.dp),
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
