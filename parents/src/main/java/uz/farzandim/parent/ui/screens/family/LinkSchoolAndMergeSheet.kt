package uz.farzandim.parent.ui.screens.family

import android.widget.Toast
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
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import uz.farzandim.parent.data.model.GlobalChildDto
import uz.farzandim.parent.data.model.MergeSuggestionDto
import uz.farzandim.parent.data.model.SchoolDto
import uz.farzandim.parent.data.model.SchoolStudentCandidateDto
import uz.farzandim.parent.ui.components.SchoolPickerDialog
import uz.farzandim.parent.ui.theme.*
import uz.farzandim.parent.util.PassportVisualTransformation
import kotlin.math.roundToInt

enum class AddChildSheetTab(val label: String) {
    KEY("Kalit bilan"),
    SCHOOL("Maktab pasporti"),
    NEW_CHILD("Yangi bola")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddChildOrLinkSchoolSheet(
    initialTab: AddChildSheetTab = AddChildSheetTab.KEY,
    schools: List<SchoolDto>,
    isLoadingSchools: Boolean,
    isSubmitting: Boolean,
    errorMessage: String?,
    onRefreshSchools: () -> Unit,
    onLinkByKey: (String) -> Unit,
    onLinkSchoolByPassport: (schoolId: String, documentNo: String, phone: String, password: String) -> Unit,
    onCreateChild: (firstName: String, lastName: String, gradeLevel: Int) -> Unit,
    onClearError: () -> Unit,
    onDismiss: () -> Unit
) {
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }

    // Tab 1: Student Key / Legacy 6-char invite code
    var keyInput by remember { mutableStateOf("") }

    // Tab 2: School + Passport/Phone + Password
    var selectedSchool by remember { mutableStateOf<SchoolDto?>(null) }
    var showSchoolPicker by remember { mutableStateOf(false) }
    var passportInput by remember { mutableStateOf("") }
    var phoneInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    // Tab 3: Create New Games-Only Child
    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var gradeLevel by remember { mutableIntStateOf(1) }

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

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(IndigoContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.FamilyRestroom,
                        contentDescription = null,
                        tint = IndigoPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Farzand yoki maktab qo'shish",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "Mavjud o'quvchini ulang yoki yangi o'yin profili yarating",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Yopish", tint = TextMuted)
                }
            }

            // Segmented Tabs
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = AppBackground,
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AddChildSheetTab.entries.forEach { tab ->
                        val isSelected = activeTab == tab
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = if (isSelected) CardBackground else Color.Transparent,
                            border = if (isSelected) BorderStroke(1.dp, BorderLight) else null,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(9.dp))
                                .clickable {
                                    activeTab = tab
                                    onClearError()
                                }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 9.dp, horizontal = 4.dp)
                            ) {
                                Text(
                                    text = tab.label,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) IndigoPrimary else TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            when (activeTab) {
                AddChildSheetTab.KEY -> {
                    Text(
                        text = "O'qituvchi bergan 8 belgili o'quvchi kaliti (XXXX-XXXX), 6 belgili taklif kodi yoki boshqa ota-onaning farzand kalitini kiriting.",
                        fontSize = 13.sp,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = keyInput,
                        onValueChange = { raw ->
                            keyInput = raw.uppercase().filter { it.isLetterOrDigit() || it == '-' }.take(9)
                            onClearError()
                        },
                        label = { Text("Kalit kodi") },
                        placeholder = { Text("ABCD-2345 yoki K7P9M2") },
                        singleLine = true,
                        leadingIcon = {
                            Icon(Icons.Outlined.Key, contentDescription = null, tint = IndigoPrimary)
                        },
                        textStyle = LocalTextStyle.current.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            letterSpacing = 2.sp
                        ),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Characters,
                            keyboardType = KeyboardType.Text
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    ErrorBanner(errorMessage)

                    Button(
                        onClick = { onLinkByKey(keyInput) },
                        enabled = !isSubmitting && keyInput.filter { it.isLetterOrDigit() }.length >= 6,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp, modifier = Modifier.size(20.dp))
                        } else {
                            Text("Kalit bilan ulash", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                        }
                    }
                }

                AddChildSheetTab.SCHOOL -> {
                    Text(
                        text = "Farzandingiz maktabi Farzandim tizimiga ulangan bo'lsa, maktab hisobingizni Google hisobingizga bog'lang.",
                        fontSize = 13.sp,
                        color = TextSecondary
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CardBackground,
                        border = BorderStroke(1.dp, BorderMedium),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showSchoolPicker = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Outlined.School, contentDescription = null, tint = IndigoPrimary)
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Maktab (ixtiyoriy)", fontSize = 11.sp, color = TextMuted)
                                Text(
                                    text = selectedSchool?.name ?: "Avtomatik aniqlash yoki tanlang",
                                    fontSize = 14.sp,
                                    color = if (selectedSchool != null) TextPrimary else TextSecondary
                                )
                            }
                            Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = TextMuted)
                        }
                    }

                    OutlinedTextField(
                        value = passportInput,
                        onValueChange = { raw ->
                            passportInput = raw.filter { it.isLetterOrDigit() }.take(9).uppercase()
                            onClearError()
                        },
                        label = { Text("Pasport seriyasi va raqami") },
                        placeholder = { Text("AA 1234567") },
                        visualTransformation = PassportVisualTransformation(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Characters,
                            keyboardType = KeyboardType.Text
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = phoneInput,
                        onValueChange = {
                            phoneInput = it
                            onClearError()
                        },
                        label = { Text("Yoki telefon raqam (pasport bo'sh bo'lsa)") },
                        placeholder = { Text("+998 90 123 45 67") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = {
                            passwordInput = it
                            onClearError()
                        },
                        label = { Text("Maktab paroli") },
                        singleLine = true,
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

                    ErrorBanner(errorMessage)

                    Button(
                        onClick = {
                            onLinkSchoolByPassport(
                                selectedSchool?.id.orEmpty(),
                                passportInput,
                                phoneInput,
                                passwordInput
                            )
                        },
                        enabled = !isSubmitting && passwordInput.isNotBlank() &&
                            (passportInput.isNotBlank() || phoneInput.isNotBlank()),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp, modifier = Modifier.size(20.dp))
                        } else {
                            Text("Maktabni bog'lash", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                        }
                    }
                }

                AddChildSheetTab.NEW_CHILD -> {
                    Text(
                        text = "Farzandingiz uchun o'yin profili yarating. Keyinchalik uning maktabi ulanganda natijalarini birlashtirishingiz mumkin.",
                        fontSize = 13.sp,
                        color = TextSecondary
                    )

                    OutlinedTextField(
                        value = firstName,
                        onValueChange = {
                            firstName = it
                            onClearError()
                        },
                        label = { Text("Farzand ismi") },
                        placeholder = { Text("Masalan: Azizbek") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = lastName,
                        onValueChange = {
                            lastName = it
                            onClearError()
                        },
                        label = { Text("Familiyasi") },
                        placeholder = { Text("Masalan: Karimov") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Sinf darajasi: $gradeLevel-sinf",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextPrimary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            (1..6).forEach { g ->
                                GradeChip(g, gradeLevel == g, Modifier.weight(1f)) { gradeLevel = g }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            (7..11).forEach { g ->
                                GradeChip(g, gradeLevel == g, Modifier.weight(1f)) { gradeLevel = g }
                            }
                        }
                    }

                    ErrorBanner(errorMessage)

                    Button(
                        onClick = { onCreateChild(firstName, lastName, gradeLevel) },
                        enabled = !isSubmitting && firstName.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp, modifier = Modifier.size(20.dp))
                        } else {
                            Text("Profil yaratish", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                        }
                    }
                }
            }
        }
    }

    if (showSchoolPicker) {
        SchoolPickerDialog(
            schools = schools,
            isLoading = isLoadingSchools,
            currentSubdomain = selectedSchool?.subdomain ?: "",
            onDismiss = { showSchoolPicker = false },
            onSelectSchool = { school ->
                selectedSchool = school
                showSchoolPicker = false
            },
            onRefresh = onRefreshSchools,
            onManualSubdomain = { showSchoolPicker = false }
        )
    }
}

@Composable
private fun GradeChip(grade: Int, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) IndigoPrimary else AppBackground,
        border = BorderStroke(1.dp, if (selected) IndigoPrimary else BorderLight),
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = "$grade",
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color.White else TextPrimary
            )
        }
    }
}

@Composable
private fun ErrorBanner(message: String?) {
    if (message.isNullOrBlank()) return
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = DangerRed.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = DangerRed, modifier = Modifier.size(18.dp))
            Text(text = message, fontSize = 13.sp, color = DangerRed)
        }
    }
}

@Composable
fun MergeSuggestionsDialog(
    suggestions: List<MergeSuggestionDto>,
    unattachedSchoolStudents: List<SchoolStudentCandidateDto>,
    isBusy: Boolean,
    errorMessage: String?,
    onAcceptMerge: (MergeSuggestionDto) -> Unit,
    onRejectAndKeepSeparate: (schoolId: String, schoolStudentId: Int) -> Unit,
    onAttachStudentSeparate: (SchoolStudentCandidateDto) -> Unit,
    onDismiss: () -> Unit
) {
    val matchedKeys = remember(suggestions) {
        suggestions.map { "${it.schoolId}:${it.schoolStudentId}" }.toSet()
    }
    val extraStudents = remember(unattachedSchoolStudents, matchedKeys) {
        unattachedSchoolStudents.filterNot { "${it.schoolId}:${it.schoolStudentId}" in matchedKeys }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = CardBackground,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 24.dp)
                .heightIn(max = 640.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(IndigoContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.MergeType, contentDescription = null, tint = IndigoPrimary, modifier = Modifier.size(24.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "O'quvchilarni tasdiqlang",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = "Ikki profil faqat siz tasdiqlaganingizda birlashtiriladi",
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }
                }

                ErrorBanner(errorMessage)

                suggestions.forEach { s ->
                    val pct = (s.similarity * 100.0).roundToInt().coerceIn(0, 100)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = AppBackground,
                        border = BorderStroke(1.dp, IndigoBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "O'xshash bolalar topildi",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = IndigoPrimary
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = IndigoContainer
                                ) {
                                    Text(
                                        text = "$pct% mos",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = IndigoPrimary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = CardBackground,
                                    border = BorderStroke(1.dp, BorderLight),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("O'yin profili", fontSize = 10.sp, color = TextMuted)
                                        Text(
                                            text = s.childFullName,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TextPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${s.childGradeLevel}-sinf · ${s.childXp} XP · Lvl ${s.childLevel}",
                                            fontSize = 11.sp,
                                            color = SkyBluePrimary
                                        )
                                    }
                                }

                                Icon(Icons.Default.ArrowForward, contentDescription = null, tint = IndigoPrimary, modifier = Modifier.size(18.dp))

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = CardBackground,
                                    border = BorderStroke(1.dp, BorderLight),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("Maktab", fontSize = 10.sp, color = TextMuted)
                                        Text(
                                            text = s.schoolStudentName,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TextPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = listOf(s.schoolName, s.schoolClassName)
                                                .filter { it.isNotBlank() }
                                                .joinToString(" · "),
                                            fontSize = 11.sp,
                                            color = TextSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onRejectAndKeepSeparate(s.schoolId, s.schoolStudentId) },
                                    enabled = !isBusy,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Yo'q, alohida", fontSize = 12.sp, maxLines = 1)
                                }
                                Button(
                                    onClick = { onAcceptMerge(s) },
                                    enabled = !isBusy,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Ha, birlashtirish", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                }
                            }
                        }
                    }
                }

                if (extraStudents.isNotEmpty()) {
                    Text(
                        text = "Maktabdagi boshqa o'quvchilar",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                    extraStudents.forEach { st ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = AppBackground,
                            border = BorderStroke(1.dp, BorderLight),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(IndigoContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Outlined.School, contentDescription = null, tint = IndigoPrimary, modifier = Modifier.size(18.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = st.displayName,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = listOf(st.schoolName, st.className)
                                            .filter { it.isNotBlank() }
                                            .joinToString(" · "),
                                        fontSize = 12.sp,
                                        color = TextSecondary
                                    )
                                }
                                Button(
                                    onClick = { onAttachStudentSeparate(st) },
                                    enabled = !isBusy,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text("Qo'shish", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Keyinroq", color = TextSecondary)
                }
            }
        }
    }
}

@Composable
fun ShareChildKeyDialog(
    child: GlobalChildDto,
    isRotating: Boolean,
    onRotateKey: () -> Unit,
    onDismiss: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val key = child.shareKey.orEmpty()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardBackground,
        icon = {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(IndigoContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.Key, contentDescription = null, tint = IndigoPrimary)
            }
        },
        title = {
            Text(
                text = "${child.displayName} kaliti",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Ushbu kalit orqali ikkinchi ota-ona ham bu farzand profilini o'z Google hisobiga ulashi mumkin.",
                    fontSize = 13.sp,
                    color = TextSecondary
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = IndigoContainer,
                    border = BorderStroke(1.dp, IndigoBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = key.ifBlank { "Kalit mavjud emas" },
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 22.sp,
                        letterSpacing = 3.sp,
                        color = IndigoPrimary,
                        modifier = Modifier
                            .padding(vertical = 14.dp, horizontal = 12.dp)
                            .align(Alignment.CenterHorizontally)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onRotateKey,
                        enabled = !isRotating,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isRotating) "..." else "Yangilash", fontSize = 12.sp)
                    }
                    Button(
                        onClick = {
                            if (key.isNotBlank()) {
                                clipboard.setText(AnnotatedString(key))
                                Toast.makeText(context, "Kalit nusxalandi", Toast.LENGTH_SHORT).show()
                            }
                        },
                        enabled = key.isNotBlank(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Nusxalash", fontSize = 12.sp)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Yopish", color = IndigoPrimary, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}
