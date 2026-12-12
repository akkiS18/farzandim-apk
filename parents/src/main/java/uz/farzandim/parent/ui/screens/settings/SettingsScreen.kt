package uz.farzandim.parent.ui.screens.settings

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import org.koin.androidx.compose.koinViewModel
import uz.farzandim.parent.BuildConfig
import uz.farzandim.parent.data.local.entity.ChildEntity
import uz.farzandim.parent.ui.components.AccountSwitcherBottomSheet
import uz.farzandim.parent.ui.theme.*
import uz.farzandim.parent.ui.viewmodel.AuthViewModel
import uz.farzandim.parent.ui.viewmodel.ParentViewModel
import uz.farzandim.parent.util.AppUpdateHelper
import uz.farzandim.parent.util.AppUpdateState
import uz.farzandim.parent.util.BiometricAvailability
import uz.farzandim.parent.util.BiometricHelper
import uz.farzandim.parent.util.LocaleHelper

private fun languageDisplayLabel(code: String): String = when (code.lowercase()) {
    "ru" -> "Русский"
    "en" -> "English"
    else -> "O'zbekcha"
}

private fun autoLockLabel(minutes: Int): String = when (minutes) {
    0 -> "Darhol"
    1 -> "1 daqiqa"
    5 -> "5 daqiqa"
    30 -> "30 daqiqa"
    else -> "Qayta yonganda"
}

/**
 * Maket `Profil.dc.html` & `P-Chiqish.dc.html`:
 * Ixcham profil kartasi, yangilanish banneri, farzandlar ro'yxati,
 * guruhlangan sozlamalar kartasi va "Hisobdan chiqish" tasdiqlash oynasi.
 */
@Composable
fun SettingsScreen(
    onLogout: () -> Unit,
    onAddAccount: () -> Unit = {},
    onOpenUpdates: () -> Unit = {},
    onOpenChildDetail: (ChildEntity) -> Unit = {},
    onOpenChangePin: () -> Unit = {},
    onOpenChangePassword: () -> Unit = {},
    onOpenHelp: () -> Unit = {},
    modifier: Modifier = Modifier,
    authViewModel: AuthViewModel = koinViewModel(),
    parentViewModel: ParentViewModel = koinViewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentLang by authViewModel.language.collectAsState()
    val userFullName by authViewModel.userFullName.collectAsState()
    val subdomain by authViewModel.subdomain.collectAsState()
    val schoolName by authViewModel.schoolName.collectAsState()
    val biometricEnabled by authViewModel.biometricEnabled.collectAsState()
    val autoLockMinutes by authViewModel.autoLockMinutes.collectAsState()
    val passwordResetRequired by authViewModel.passwordResetRequired.collectAsState()
    val savedAccounts by authViewModel.savedAccounts.collectAsState()
    val activeAccountKey by authViewModel.activeAccountKey.collectAsState()
    val children by parentViewModel.children.collectAsState()

    var showLogoutDialog by remember { mutableStateOf(false) }
    var showLanguageSheet by remember { mutableStateOf(false) }
    var showAutoLockSheet by remember { mutableStateOf(false) }
    var showAccountSheet by remember { mutableStateOf(false) }
    var updateState by remember { mutableStateOf(AppUpdateState()) }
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
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(Unit) {
        AppUpdateHelper.checkForUpdate(context) { state ->
            updateState = state
        }
    }

    val displayName = userFullName.ifBlank { "Ota-ona" }
    val initials = displayName.trim().split(" ").filter { it.isNotBlank() }
        .take(2).joinToString("") { it.first().uppercaseChar().toString() }
        .ifEmpty { "O" }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppBackground)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Compact Profile Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = CardBackground,
            border = BorderStroke(1.dp, BorderLight),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(IndigoPrimary),
                    contentAlignment = Alignment.Center
                ) {
                    Text(initials, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayName,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Vasiy · ${schoolName ?: subdomain}",
                        fontSize = 13.sp,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 2. App Update Banner Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = IndigoContainer,
            border = BorderStroke(1.dp, IndigoBorder),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onOpenUpdates)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(modifier = Modifier.size(40.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(12.dp))
                            .background(IndigoPrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.Download, null, tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                    if (updateState.isUpdateAvailable) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 5.dp, y = (-5).dp)
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(BadgeRed)
                                .border(2.dp, IndigoContainer, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("1", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text("Yangilanishlar", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Text(
                        text = if (updateState.isUpdateAvailable) {
                            "Yangi versiya mavjud · hozirgi ${BuildConfig.VERSION_NAME}"
                        } else {
                            "Ilova versiyasi ${BuildConfig.VERSION_NAME}"
                        },
                        fontSize = 12.5.sp,
                        color = IndigoDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (updateState.isUpdateAvailable) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = IndigoPrimary
                    ) {
                        Text(
                            text = "Yangilash",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                } else {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = IndigoDark, modifier = Modifier.size(18.dp))
                }
            }
        }

        // 3. Children Section
        if (children.isNotEmpty()) {
            Text(
                text = "FARZANDLAR",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.6.sp,
                color = TextMuted
            )
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CardBackground,
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    children.forEachIndexed { idx, child ->
                        if (idx > 0) HorizontalDivider(color = BorderLight)
                        val avatarBg = if (idx % 2 == 0) IndigoPrimary else PinkTileBg
                        val avatarFg = if (idx % 2 == 0) Color.White else PinkTileFg
                        val cInitial = child.firstName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "F"

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenChildDetail(child) }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(avatarBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(cInitial, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = avatarFg)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${child.firstName} ${child.lastName}".trim(),
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                child.className?.takeIf { it.isNotBlank() }?.let { cls ->
                                    Text("$cls sinf", fontSize = 12.5.sp, color = TextMuted)
                                }
                            }
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = TextHint, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        // 4. Settings Grouped Card
        Text(
            text = "SOZLAMALAR",
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.6.sp,
            color = TextMuted
        )

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = CardBackground,
            border = BorderStroke(1.dp, BorderLight),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                SettingsRowItem(
                    icon = Icons.Outlined.Translate,
                    title = "Ilova tili",
                    trailingValue = languageDisplayLabel(currentLang),
                    onClick = { showLanguageSheet = true }
                )
                HorizontalDivider(color = BorderLight)
                SettingsRowItem(
                    icon = Icons.Outlined.ManageAccounts,
                    title = "Maktab hisoblari",
                    trailingValue = savedAccounts.size.toString(),
                    onClick = { showAccountSheet = true }
                )
                HorizontalDivider(color = BorderLight)
                SettingsRowItem(
                    icon = Icons.Outlined.Lock,
                    title = "PIN kod",
                    trailingValue = "",
                    onClick = onOpenChangePin
                )
                HorizontalDivider(color = BorderLight)

                // Biometric switch row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable {
                            when {
                                biometricAvailability == BiometricAvailability.AVAILABLE -> {
                                    authViewModel.setBiometricEnabled(!biometricEnabled)
                                }
                                biometricAvailability == BiometricAvailability.NONE_ENROLLED -> {
                                    Toast.makeText(
                                        context,
                                        "Qurilmada barmoq izi qo'shilmagan. Sozlamalarni ochamiz...",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    val enrollIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                        Intent(Settings.ACTION_BIOMETRIC_ENROLL)
                                    } else {
                                        Intent(Settings.ACTION_SECURITY_SETTINGS)
                                    }
                                    try {
                                        context.startActivity(enrollIntent)
                                    } catch (_: Exception) {
                                        context.startActivity(Intent(Settings.ACTION_SETTINGS))
                                    }
                                }
                                else -> {
                                    Toast.makeText(
                                        context,
                                        "Bu qurilmada biometrik autentifikatsiya mavjud emas",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Outlined.Fingerprint, null, tint = TextSecondary, modifier = Modifier.size(20.dp))
                    Text(
                        text = "Barmoq izi / FaceID",
                        fontSize = 14.5.sp,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = biometricEnabled && biometricAvailability == BiometricAvailability.AVAILABLE,
                        onCheckedChange = { checked ->
                            if (biometricAvailability == BiometricAvailability.AVAILABLE) {
                                authViewModel.setBiometricEnabled(checked)
                            } else {
                                Toast.makeText(context, "Biometrika mavjud emas", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = IndigoPrimary
                        )
                    )
                }

                HorizontalDivider(color = BorderLight)
                SettingsRowItem(
                    icon = Icons.Outlined.Key,
                    title = "Parol",
                    trailingValue = "",
                    subtitle = if (passwordResetRequired) "Vaqtinchalik parolni almashtiring" else null,
                    showBadgeDot = passwordResetRequired,
                    onClick = onOpenChangePassword
                )
                HorizontalDivider(color = BorderLight)
                SettingsRowItem(
                    icon = Icons.Outlined.Timer,
                    title = "Avtomatik qulflash",
                    trailingValue = autoLockLabel(autoLockMinutes),
                    onClick = { showAutoLockSheet = true }
                )
                HorizontalDivider(color = BorderLight)
                SettingsRowItem(
                    icon = Icons.Outlined.HelpOutline,
                    title = "Yordam va aloqa",
                    trailingValue = "",
                    onClick = onOpenHelp
                )
            }
        }

        // 5. Sign Out Button Card
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = CardBackground,
            border = BorderStroke(1.dp, BorderLight),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable { showLogoutDialog = true }
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.AutoMirrored.Filled.ExitToApp, null, tint = DangerRed, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Hisobdan chiqish", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = DangerRed)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }

    if (showLanguageSheet) {
        LanguageBottomSheet(
            currentLang = currentLang,
            onSelectLang = { code ->
                authViewModel.setLanguage(code)
                LocaleHelper.setLocale(context, code)
                (context as? Activity)?.recreate()
            },
            onDismiss = { showLanguageSheet = false }
        )
    }

    if (showAutoLockSheet) {
        AutoLockBottomSheet(
            currentMinutes = autoLockMinutes,
            onSelectMinutes = { min -> authViewModel.setAutoLockMinutes(min) },
            onDismiss = { showAutoLockSheet = false }
        )
    }

    if (showAccountSheet) {
        AccountSwitcherBottomSheet(
            accounts = savedAccounts,
            activeAccountKey = activeAccountKey,
            onSelectAccount = { key ->
                authViewModel.switchAccount(key) {
                    showAccountSheet = false
                }
            },
            onAddAccount = {
                showAccountSheet = false
                onAddAccount()
            },
            onRemoveAccount = { key ->
                authViewModel.removeAccount(key) { hasRemaining ->
                    if (!hasRemaining) {
                        showAccountSheet = false
                        onLogout()
                    }
                }
            },
            onDismiss = { showAccountSheet = false }
        )
    }

    // P-Chiqish Logout Confirm Dialog
    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            containerColor = CardBackground,
            shape = RoundedCornerShape(24.dp),
            icon = {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFDECEC)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.AutoMirrored.Filled.ExitToApp, null, tint = DangerRed, modifier = Modifier.size(24.dp))
                }
            },
            title = {
                Text(
                    text = "Hisobdan chiqasizmi?",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            },
            text = {
                Text(
                    text = "Qayta kirish uchun maktab bergan parol kerak bo'ladi. PIN kod va barmoq izi shu telefondan o'chiriladi.",
                    fontSize = 14.sp,
                    color = TextSecondary
                )
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Bekor qilish", color = Color(0xFF374151), fontWeight = FontWeight.Medium)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        authViewModel.logout { onLogout() }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
                ) {
                    Text("Chiqish", color = Color.White, fontWeight = FontWeight.Medium)
                }
            }
        )
    }
}

@Composable
private fun SettingsRowItem(
    icon: ImageVector,
    title: String,
    trailingValue: String,
    subtitle: String? = null,
    showBadgeDot: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, null, tint = TextSecondary, modifier = Modifier.size(20.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 14.5.sp,
                color = TextPrimary
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = WarningOrange
                )
            }
        }
        if (trailingValue.isNotBlank()) {
            Text(trailingValue, fontSize = 13.sp, color = TextMuted)
        }
        if (showBadgeDot) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(BadgeRed)
            )
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = TextHint, modifier = Modifier.size(18.dp))
    }
}
