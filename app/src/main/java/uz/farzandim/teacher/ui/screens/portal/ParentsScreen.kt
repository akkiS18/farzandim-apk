package uz.farzandim.teacher.ui.screens.portal

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.collectLatest
import uz.farzandim.teacher.data.model.CreateParentRequest
import uz.farzandim.teacher.data.model.ParentAccessCodeResponse
import uz.farzandim.teacher.data.model.TenantUserDto
import uz.farzandim.teacher.data.model.UpdateParentRequest
import uz.farzandim.teacher.ui.components.*
import uz.farzandim.teacher.ui.theme.*
import uz.farzandim.teacher.ui.viewmodel.StudentsParentsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParentsScreen(
    viewModel: StudentsParentsViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val classes by viewModel.classes.collectAsState()
    val selectedClassId by viewModel.selectedClassId.collectAsState()
    val parents by viewModel.parents.collectAsState()
    val students by viewModel.students.collectAsState()
    val passportMatch by viewModel.passportMatch.collectAsState()
    val accessCodeSheetState by viewModel.accessCodeSheetState.collectAsState()
    val accessCodeLoading by viewModel.accessCodeLoading.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isSaving by viewModel.isSaving.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("ALL") } // ALL | ACTIVE | CODE_SENT | NOT_LOGGED_IN
    var showAddForm by remember { mutableStateOf(false) }
    var editParent by remember { mutableStateOf<TenantUserDto?>(null) }

    LaunchedEffect(Unit) {
        viewModel.toast.collectLatest { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
    }

    BackHandler(enabled = showAddForm) {
        showAddForm = false
        viewModel.clearPassportMatch()
    }

    val curClass = classes.find { it.id == selectedClassId }
    val activeCount = remember(parents) { parents.count { it.appStatus == "ACTIVE" } }
    val codeSentCount = remember(parents) { parents.count { it.appStatus == "CODE_SENT" } }
    val notLoggedCount = remember(parents) { parents.count { it.appStatus == "NOT_LOGGED_IN" } }

    val filtered = remember(parents, searchQuery, statusFilter) {
        parents.filter { p ->
            val matchStatus = statusFilter == "ALL" || p.appStatus == statusFilter
            val matchQuery = searchQuery.isBlank() ||
                p.fullName.contains(searchQuery, ignoreCase = true) ||
                (p.studentName?.contains(searchQuery, ignoreCase = true) == true) ||
                (p.passport?.contains(searchQuery, ignoreCase = true) == true)
            matchStatus && matchQuery
        }
    }

    if (showAddForm) {
        AddParentFormScreen(
            className = curClass?.name ?: "",
            students = students,
            passportMatch = passportMatch,
            isSaving = isSaving,
            onCheckPassport = { viewModel.checkPassport(it) },
            onBack = {
                showAddForm = false
                viewModel.clearPassportMatch()
            },
            onSave = { studentIds, req ->
                viewModel.addOrLinkParent(studentIds, req) {
                    showAddForm = false
                    viewModel.clearPassportMatch()
                }
            }
        )
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(AppBackground)
                .navigationBarsPadding()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                EditorialSubTopBar(
                    title = "Ota-onalar",
                    subtitle = "${curClass?.name ?: ""} · ${parents.size} ta vasiy",
                    onBack = onBack
                )

                Surface(color = CardBackground, border = BorderStroke(1.dp, BorderLight)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            classes.filter { it.isMainTeacher }.ifEmpty { classes }.forEach { cls ->
                                FilterChipButton(cls.name, cls.id == selectedClassId) {
                                    viewModel.selectClass(cls.id)
                                }
                            }
                        }
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Vasiy, farzandi yoki pasport bo'yicha qidirish", fontSize = 13.sp) },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextMuted) },
                            singleLine = true,
                            shape = ShapeMd,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChipButton("Hammasi (${parents.size})", statusFilter == "ALL") { statusFilter = "ALL" }
                            FilterChipButton("Faol ($activeCount)", statusFilter == "ACTIVE") { statusFilter = "ACTIVE" }
                            FilterChipButton("Kod berilgan ($codeSentCount)", statusFilter == "CODE_SENT") { statusFilter = "CODE_SENT" }
                            FilterChipButton("Kirmagan ($notLoggedCount)", statusFilter == "NOT_LOGGED_IN") { statusFilter = "NOT_LOGGED_IN" }
                        }
                    }
                }

                if (isLoading && filtered.isEmpty()) {
                    SkeletonList(count = 5, modifier = Modifier.padding(16.dp))
                } else if (filtered.isEmpty()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("Vasiylar topilmadi", fontSize = 13.sp, color = TextMuted)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(12.dp, 10.dp, 12.dp, 84.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filtered, key = { "${it.id}_${it.studentName ?: ""}" }) { p ->
                            val initials = "${p.lastName.firstOrNull() ?: ""}${p.firstName.firstOrNull() ?: ""}".uppercase()
                            val relLabel = when (p.relationType?.uppercase()) {
                                "FATHER" -> "Otasi"
                                "MOTHER" -> "Onasi"
                                "GUARDIAN" -> "Vasiy"
                                else -> null
                            }
                            val (stText, stFg, stBg, stBr) = when (p.appStatus) {
                                "ACTIVE" -> listOf("Faol", EmeraldBadge, EmeraldBadgeBg, EmeraldBadgeBorder)
                                "CODE_SENT" -> listOf("Kod: ${p.activeAccessCode ?: "—"}", AmberBadge, AmberBadgeBg, AmberBadgeBorder)
                                else -> listOf("Kirmagan", RoseBadge, RoseBadgeBg, RoseBadgeBorder)
                            }
                            Surface(
                                shape = ShapeLg,
                                color = CardBackground,
                                border = BorderStroke(1.dp, BorderLight),
                                modifier = Modifier.fillMaxWidth().clickable { editParent = p }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.size(40.dp).clip(CircleShape).background(OxfordSlateLight),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(initials, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = OxfordSlate)
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(p.fullName, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextPrimary)
                                        Text(
                                            text = listOfNotNull(p.studentName, p.passport, p.phone).joinToString(" · "),
                                            fontSize = 12.sp,
                                            color = TextMuted
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            if (relLabel != null) {
                                                EditorialTag(relLabel, OxfordSlate, OxfordSlateLight, BorderLight)
                                            }
                                            EditorialTag(
                                                text = stText as String,
                                                fg = stFg as Color,
                                                bg = stBg as Color,
                                                border = stBr as Color
                                            )
                                        }
                                    }
                                    FilledTonalIconButton(
                                        onClick = { viewModel.openParentAccessCode(p) },
                                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                                            containerColor = OxfordSlateLight,
                                            contentColor = OxfordSlate
                                        )
                                    ) {
                                        Icon(Icons.Default.VpnKey, contentDescription = "Kirish kodi", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            ExtendedFloatingActionButton(
                onClick = { showAddForm = true },
                containerColor = HarvardCrimson,
                contentColor = Color.White,
                shape = ShapeLg,
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
                icon = { Icon(Icons.Default.Add, contentDescription = null, tint = Color.White) },
                text = { Text("VASIY", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White) }
            )
        }
    }

    if (accessCodeSheetState != null) {
        ParentAccessCodeSheet(
            state = accessCodeSheetState!!,
            isLoading = accessCodeLoading,
            onCopy = { code ->
                clipboard.setText(AnnotatedString(code))
                Toast.makeText(context, "Kod nusxalandi ✓", Toast.LENGTH_SHORT).show()
            },
            onShare = { code, name ->
                val text = "Farzandim ota-ona ilovasiga kirish kodi ($name):\n\nKOD: $code\n\nIlovani ochib \"Kod bilan kirish\" bo'limiga kiriting."
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, text)
                }
                context.startActivity(Intent.createChooser(intent, "Kirish kodini ulashish"))
            },
            onRegenerate = { viewModel.regenerateParentAccessCode(accessCodeSheetState!!.parentId) },
            onDismiss = { viewModel.dismissAccessCodeSheet() }
        )
    }

    if (editParent != null) {
        val target = editParent!!
        var firstName by remember(target) { mutableStateOf(target.firstName) }
        var lastName by remember(target) { mutableStateOf(target.lastName) }
        var phone by remember(target) { mutableStateOf(target.phone ?: "") }
        var newPassword by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { editParent = null },
            shape = ShapeDialog,
            containerColor = CardBackground,
            title = { Text("Vasiy ma'lumotlari", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = lastName, onValueChange = { lastName = it }, label = { Text("Familiya") }, singleLine = true, shape = ShapeMd)
                    OutlinedTextField(value = firstName, onValueChange = { firstName = it }, label = { Text("Ism") }, singleLine = true, shape = ShapeMd)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Telefon") }, singleLine = true, shape = ShapeMd)
                    OutlinedTextField(value = newPassword, onValueChange = { newPassword = it }, label = { Text("Yangi parol (ixtiyoriy)") }, singleLine = true, shape = ShapeMd)
                }
            },
            confirmButton = {
                EditorialButton(
                    text = "Saqlash",
                    style = EditorialButtonStyle.CRIMSON,
                    compact = true,
                    isLoading = isSaving,
                    onClick = {
                        viewModel.updateParent(
                            target.id,
                            UpdateParentRequest(
                                firstName = firstName.trim(),
                                lastName = lastName.trim(),
                                phone = phone.trim().ifBlank { null },
                                password = newPassword.trim().ifBlank { null }
                            )
                        ) { editParent = null }
                    }
                )
            },
            dismissButton = {
                EditorialButton(text = "Bekor", style = EditorialButtonStyle.OUTLINE, compact = true, onClick = { editParent = null })
            }
        )
    }
}

@Composable
private fun AddParentFormScreen(
    className: String,
    students: List<TenantUserDto>,
    passportMatch: uz.farzandim.teacher.data.model.PassportCheckMatch?,
    isSaving: Boolean,
    onCheckPassport: (String) -> Unit,
    onBack: () -> Unit,
    onSave: (List<Int>, CreateParentRequest) -> Unit
) {
    var passport by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var firstName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var relationIdx by remember { mutableIntStateOf(0) }
    val selectedStudentIds = remember { mutableStateListOf<Int>() }

    val relations = listOf("Otasi" to "FATHER", "Onasi" to "MOTHER", "Boshqa" to "GUARDIAN")

    Column(modifier = Modifier.fillMaxSize().background(AppBackground).navigationBarsPadding()) {
        EditorialSubTopBar(
            title = "Vasiy qo'shish",
            subtitle = "$className sinf",
            onBack = onBack
        )

        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = passport,
                onValueChange = {
                    val clean = it.uppercase().replace(" ", "")
                    passport = clean
                    onCheckPassport(clean)
                },
                label = { Text("Pasport seriya va raqami * (masalan AD2468135)") },
                singleLine = true,
                shape = RoundedCornerShape(0.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (passportMatch != null) {
                Surface(color = BlueBadgeBg, border = BorderStroke(1.dp, BlueBadgeBorder), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("BU PASPORT TIZIMDA BOR", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = BlueBadge)
                        Text("${passportMatch.lastName} ${passportMatch.firstName}", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TextPrimary)
                        if (passportMatch.children.isNotEmpty()) {
                            Text(
                                text = passportMatch.children.joinToString(", ") { "${it.fullName} (${it.className ?: ""})" },
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                        }
                        EditorialButton(
                            text = "Shu vasiyni bog'lash",
                            style = EditorialButtonStyle.OXFORD,
                            compact = true,
                            enabled = selectedStudentIds.isNotEmpty(),
                            isLoading = isSaving,
                            onClick = {
                                onSave(
                                    selectedStudentIds.toList(),
                                    CreateParentRequest(
                                        firstName = passportMatch.firstName,
                                        lastName = passportMatch.lastName,
                                        passport = passportMatch.passport ?: passport,
                                        phone = passportMatch.phone,
                                        password = "EXISTING_USER",
                                        relationType = relations[relationIdx].second
                                    )
                                )
                            }
                        )
                    }
                }
            }

            Text("KIM BO'LADI", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted)
            EditorialSegmentedControl(
                options = relations.map { it.first },
                selectedIndex = relationIdx,
                onSelect = { relationIdx = it }
            )

            Text("FARZANDI * (${selectedStudentIds.size} tanlandi)", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted)
            Surface(color = CardBackground, border = BorderStroke(1.dp, BorderLight), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.heightIn(max = 170.dp).verticalScroll(rememberScrollState())) {
                    students.forEach { st ->
                        val on = st.realStudentId in selectedStudentIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (on) selectedStudentIds.remove(st.realStudentId)
                                    else selectedStudentIds.add(st.realStudentId)
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = on,
                                onCheckedChange = {
                                    if (it) selectedStudentIds.add(st.realStudentId)
                                    else selectedStudentIds.remove(st.realStudentId)
                                }
                            )
                            Text(st.fullName, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }

            if (passportMatch == null) {
                OutlinedTextField(value = lastName, onValueChange = { lastName = it }, label = { Text("Familiya *") }, singleLine = true, shape = ShapeMd, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = firstName, onValueChange = { firstName = it }, label = { Text("Ism *") }, singleLine = true, shape = ShapeMd, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Telefon raqami (+998...)") }, singleLine = true, shape = ShapeMd, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Parol (ixtiyoriy — bo'sh qolsa 6 xonali kod beriladi)") }, singleLine = true, shape = ShapeMd, modifier = Modifier.fillMaxWidth())
            }
        }

        if (passportMatch == null) {
            Surface(color = CardBackground, border = BorderStroke(1.dp, BorderLight)) {
                Box(modifier = Modifier.padding(14.dp)) {
                    val ok = passport.length >= 7 && lastName.isNotBlank() && firstName.isNotBlank() &&
                        (password.isBlank() || password.length >= 4) && selectedStudentIds.isNotEmpty()
                    EditorialButton(
                        text = if (password.isBlank()) "Qo'shish va kirish kodi olish" else "Qo'shish va bog'lash",
                        style = EditorialButtonStyle.CRIMSON,
                        enabled = ok,
                        isLoading = isSaving,
                        onClick = {
                            onSave(
                                selectedStudentIds.toList(),
                                CreateParentRequest(
                                    firstName = firstName.trim(),
                                    lastName = lastName.trim(),
                                    passport = passport.trim(),
                                    phone = phone.trim().ifBlank { null },
                                    password = password.trim(),
                                    relationType = relations[relationIdx].second
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ParentAccessCodeSheet(
    state: ParentAccessCodeResponse,
    isLoading: Boolean,
    onCopy: (String) -> Unit,
    onShare: (String, String) -> Unit,
    onRegenerate: () -> Unit,
    onDismiss: () -> Unit
) {
    val code = state.code.orEmpty().ifBlank { "------" }
    val prettyCode = if (code.length == 6) "${code.substring(0, 3)} ${code.substring(3, 6)}" else code

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = ShapeSheet,
        containerColor = CardBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("KIRISH KODI (09-3)", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = OxfordSlate)
                Text(state.parentName ?: "Vasiy", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = TextPrimary)
                if (!state.phone.isNullOrBlank()) {
                    Text(state.phone, fontSize = 13.sp, color = TextMuted)
                }
            }

            Surface(
                shape = ShapeLg,
                color = OxfordSlateLight,
                border = BorderStroke(1.dp, OxfordSlate.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp), color = OxfordSlate)
                    } else {
                        Text(
                            text = prettyCode,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 32.sp,
                            letterSpacing = 4.sp,
                            color = OxfordSlate,
                            textAlign = TextAlign.Center
                        )
                    }
                    if (!state.expiresAt.isNullOrBlank()) {
                        Text(
                            text = "Amal qilish muddati: ${state.expiresAt.take(10)}",
                            fontSize = 12.sp,
                            color = TextMuted
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                EditorialButton(
                    text = "Nusxalash",
                    style = EditorialButtonStyle.OUTLINE,
                    enabled = !isLoading && code != "------",
                    onClick = { onCopy(code) },
                    modifier = Modifier.weight(1f)
                )
                EditorialButton(
                    text = "Ulashish",
                    style = EditorialButtonStyle.CRIMSON,
                    enabled = !isLoading && code != "------",
                    onClick = { onShare(code, state.parentName ?: "Vasiy") },
                    modifier = Modifier.weight(1f)
                )
            }

            EditorialButton(
                text = "Yangi kod yaratish",
                style = EditorialButtonStyle.OXFORD,
                isLoading = isLoading,
                onClick = onRegenerate,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
