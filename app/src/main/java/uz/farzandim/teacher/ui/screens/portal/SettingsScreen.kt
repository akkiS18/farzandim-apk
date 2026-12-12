package uz.farzandim.teacher.ui.screens.portal

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import uz.farzandim.teacher.BuildConfig
import uz.farzandim.teacher.data.sync.SyncState
import uz.farzandim.teacher.ui.components.*
import uz.farzandim.teacher.ui.theme.*
import uz.farzandim.teacher.ui.viewmodel.AuthViewModel
import uz.farzandim.teacher.ui.viewmodel.JournalViewModel
import uz.farzandim.teacher.util.AppUpdateHelper
import uz.farzandim.teacher.util.AppUpdateState
import uz.farzandim.teacher.util.BiometricHelper
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun SettingsScreen(
    authViewModel: AuthViewModel,
    journalViewModel: JournalViewModel,
    onChangePassword: () -> Unit,
    onChangePin: () -> Unit,
    onOpenUpdates: () -> Unit,
    onSwitchSchool: () -> Unit,
    onLogout: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sessionManager = authViewModel.sessionManager

    val userFullName by authViewModel.userFullName.collectAsState()
    val firstName by authViewModel.userFirstName.collectAsState()
    val lastName by authViewModel.userLastName.collectAsState()
    val userPhone by authViewModel.userPhone.collectAsState()
    val schoolName by authViewModel.currentSchoolName.collectAsState()
    val biometricEnabled by sessionManager.biometricEnabledFlow.collectAsState(initial = false)
    val dailyReminderEnabled by sessionManager.dailyReminderEnabledFlow.collectAsState(initial = true)
    val wifiOnlyImages by sessionManager.wifiOnlyImagesFlow.collectAsState(initial = false)
    val syncState by journalViewModel.syncState.collectAsState()
    val lastSyncedAt by journalViewModel.lastSyncedAt.collectAsState()

    val isBiometricSupported = remember { BiometricHelper.isBiometricAvailable(context) }

    var updateState by remember { mutableStateOf(AppUpdateState()) }
    LaunchedEffect(Unit) {
        AppUpdateHelper.checkForUpdate(context) { state -> updateState = state }
    }

    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showLogoutConfirm by remember { mutableStateOf(false) }
    var showSwitchSchoolConfirm by remember { mutableStateOf(false) }

    val initials = remember(userFullName) {
        userFullName.split(" ").filter { it.isNotBlank() }.take(2)
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }.joinToString("").ifEmpty { "O'" }
    }

    val syncTimeStr = remember(lastSyncedAt) {
        lastSyncedAt?.let { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(it)) } ?: "—"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .navigationBarsPadding()
    ) {
        EditorialSubTopBar(
            title = "Sozlamalar",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Profile Card
            Surface(color = CardBackground, border = BorderStroke(1.dp, BorderLight), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(modifier = Modifier.size(56.dp).background(OxfordSlate), contentAlignment = Alignment.Center) {
                        Text(initials, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(userFullName, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = TextPrimary)
                        if (!userPhone.isNullOrBlank()) {
                            Text(userPhone!!, fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = TextSecondary)
                        }
                        Text(schoolName, fontSize = 12.sp, color = TextMuted)
                    }
                    TextButton(onClick = { showEditProfileDialog = true }) {
                        Text("Tahrirlash", color = HarvardCrimson, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }

            // Yangilanishlar (parents ilovasidagi kabi)
            UpdatesRow(isUpdateAvailable = updateState.isUpdateAvailable, onClick = onOpenUpdates)

            // XAVFSIZLIK
            SettingsGroupHeader("XAVFSIZLIK")
            Surface(color = CardBackground, border = BorderStroke(1.dp, BorderLight), modifier = Modifier.fillMaxWidth()) {
                Column {
                    SettingsNavRow(Icons.Default.LockReset, "Parolni o'zgartirish", onClick = onChangePassword)
                    HorizontalDivider(color = BorderSubtle)
                    SettingsNavRow(Icons.Default.Pin, "PIN kodni o'zgartirish", onClick = onChangePin)
                    if (isBiometricSupported) {
                        HorizontalDivider(color = BorderSubtle)
                        SettingsSwitchRow(
                            icon = Icons.Default.Fingerprint,
                            title = "Barmoq izi bilan kirish",
                            checked = biometricEnabled,
                            onCheckedChange = { enabled -> scope.launch { sessionManager.setBiometricEnabled(enabled) } }
                        )
                    }
                }
            }

            // SINXRONIZATSIYA
            SettingsGroupHeader("SINXRONIZATSIYA")
            Surface(color = CardBackground, border = BorderStroke(1.dp, BorderLight), modifier = Modifier.fillMaxWidth()) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Hozir sinxronlash", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = TextPrimary)
                            val queueDesc = when (syncState) {
                                is SyncState.Pending -> "${(syncState as SyncState.Pending).count} ta navbatda"
                                is SyncState.Offline -> "Oflayn rejim"
                                else -> "Oxirgi: $syncTimeStr · navbat bo'sh"
                            }
                            Text(queueDesc, fontSize = 12.sp, color = TextMuted)
                        }
                        EditorialButton(
                            text = "Sinxron",
                            style = EditorialButtonStyle.OXFORD,
                            compact = true,
                            onClick = {
                                journalViewModel.triggerManualSync()
                                Toast.makeText(context, "Sinxronizatsiya boshlandi", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                    HorizontalDivider(color = BorderSubtle)
                    SettingsSwitchRow(
                        icon = Icons.Default.NotificationsActive,
                        title = "Kunlik eslatma",
                        subtitle = "Baho kiritilmagan darslar haqida",
                        checked = dailyReminderEnabled,
                        onCheckedChange = { enabled -> scope.launch { sessionManager.setDailyReminderEnabled(enabled) } }
                    )
                    HorizontalDivider(color = BorderSubtle)
                    SettingsSwitchRow(
                        icon = Icons.Default.Wifi,
                        title = "Faqat Wi-Fi orqali rasm yuklash",
                        checked = wifiOnlyImages,
                        onCheckedChange = { enabled -> scope.launch { sessionManager.setWifiOnlyImages(enabled) } }
                    )
                }
            }

            // ILOVA
            SettingsGroupHeader("ILOVA")
            Surface(color = CardBackground, border = BorderStroke(1.dp, BorderLight), modifier = Modifier.fillMaxWidth()) {
                Column {
                    SettingsNavRow(Icons.Default.School, "Maktabni almashtirish", onClick = { showSwitchSchoolConfirm = true })
                    HorizontalDivider(color = BorderSubtle)
                    SettingsNavRow(Icons.Default.PrivacyTip, "Maxfiylik siyosati", onClick = {
                        try {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://farzandim-edu.uz/privacy")))
                        } catch (_: Exception) {}
                    })
                    HorizontalDivider(color = BorderSubtle)
                    SettingsNavRow(Icons.Default.ExitToApp, "Akkauntdan chiqish", tint = RoseBadge, onClick = { showLogoutConfirm = true })
                }
            }

            Text(
                text = "Farzandim O'qituvchi · v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                color = TextMuted,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }

    if (showEditProfileDialog) {
        var fName by remember(firstName) { mutableStateOf(firstName) }
        var lName by remember(lastName) { mutableStateOf(lastName) }
        var phone by remember(userPhone) { mutableStateOf(userPhone ?: "") }
        var isSaving by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            shape = RoundedCornerShape(0.dp),
            containerColor = CardBackground,
            title = { Text("Profilni tahrirlash", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = lName, onValueChange = { lName = it }, label = { Text("Familiya") }, singleLine = true, shape = RoundedCornerShape(0.dp))
                    OutlinedTextField(value = fName, onValueChange = { fName = it }, label = { Text("Ism") }, singleLine = true, shape = RoundedCornerShape(0.dp))
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Telefon") }, singleLine = true, shape = RoundedCornerShape(0.dp))
                }
            },
            confirmButton = {
                EditorialButton(
                    text = "Saqlash",
                    style = EditorialButtonStyle.CRIMSON,
                    compact = true,
                    isLoading = isSaving,
                    onClick = {
                        isSaving = true
                        authViewModel.updateProfile(fName, lName, phone) { res ->
                            isSaving = false
                            res.fold(
                                onSuccess = {
                                    Toast.makeText(context, "Profil saqlandi ✓", Toast.LENGTH_SHORT).show()
                                    showEditProfileDialog = false
                                },
                                onFailure = { err ->
                                    Toast.makeText(context, err.message ?: "Xatolik", Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
                    }
                )
            },
            dismissButton = {
                EditorialButton("Bekor", style = EditorialButtonStyle.OUTLINE, compact = true, onClick = { showEditProfileDialog = false })
            }
        )
    }

    if (showLogoutConfirm || showSwitchSchoolConfirm) {
        val isSwitch = showSwitchSchoolConfirm
        AlertDialog(
            onDismissRequest = {
                showLogoutConfirm = false
                showSwitchSchoolConfirm = false
            },
            shape = RoundedCornerShape(0.dp),
            containerColor = CardBackground,
            title = {
                Text(
                    text = if (isSwitch) "Maktabni almashtirish" else "Akkauntdan chiqish",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Yuborilmagan oflayn ma'lumotlar saqlanib qolishi uchun avval sinxronlash tugagani ma'qul. Davom etasizmi?",
                    fontSize = 13.sp,
                    color = TextSecondary
                )
            },
            confirmButton = {
                EditorialButton(
                    text = "Davom etish",
                    style = EditorialButtonStyle.CRIMSON,
                    compact = true,
                    onClick = {
                        showLogoutConfirm = false
                        showSwitchSchoolConfirm = false
                        if (isSwitch) authViewModel.logout(onSwitchSchool)
                        else authViewModel.logout(onLogout)
                    }
                )
            },
            dismissButton = {
                EditorialButton("Bekor", style = EditorialButtonStyle.OUTLINE, compact = true, onClick = {
                    showLogoutConfirm = false
                    showSwitchSchoolConfirm = false
                })
            }
        )
    }
}

@Composable
private fun UpdatesRow(isUpdateAvailable: Boolean, onClick: () -> Unit) {
    Surface(
        shape = ShapeLg,
        color = HarvardCrimsonLight,
        border = BorderStroke(1.dp, CrimsonBorder),
        modifier = Modifier.fillMaxWidth().clip(ShapeLg).clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(modifier = Modifier.size(40.dp)) {
                Box(
                    modifier = Modifier.fillMaxSize().clip(ShapeMd).background(HarvardCrimson),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
                if (isUpdateAvailable) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 5.dp, y = (-5).dp)
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(OxfordSlate)
                            .border(2.dp, HarvardCrimsonLight, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("1", fontSize = 10.sp, lineHeight = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Yangilanishlar", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Text(
                    text = if (isUpdateAvailable) {
                        "Yangi versiya mavjud · hozirgi ${BuildConfig.VERSION_NAME}"
                    } else {
                        "Ilova versiyasi ${BuildConfig.VERSION_NAME}"
                    },
                    fontSize = 12.5.sp,
                    color = HarvardCrimsonDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isUpdateAvailable) {
                Surface(shape = ShapeMd, color = HarvardCrimson) {
                    Text(
                        text = "Yangilash",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            } else {
                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = HarvardCrimsonDark)
            }
        }
    }
}

@Composable
private fun SettingsGroupHeader(title: String) {
    Text(
        text = title,
        fontFamily = FontFamily.Monospace,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.8.sp,
        color = TextMuted
    )
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    tint: Color = TextPrimary,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onClick() }.padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = tint, modifier = Modifier.weight(1f))
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TextMuted)
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(20.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, fontSize = 11.sp, color = TextMuted)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = OxfordSlate)
        )
    }
}
