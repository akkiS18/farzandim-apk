package uz.farzandim.teacher.ui.screens.portal

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.flow.collectLatest
import uz.farzandim.teacher.data.local.SessionManager
import uz.farzandim.teacher.data.model.CreateStudentRequest
import uz.farzandim.teacher.data.model.TenantUserDto
import uz.farzandim.teacher.ui.components.*
import uz.farzandim.teacher.ui.theme.*
import uz.farzandim.teacher.ui.viewmodel.StudentsParentsViewModel
import uz.farzandim.teacher.util.resolveMediaUrl
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun StudentsScreen(
    viewModel: StudentsParentsViewModel,
    onOpenParentsForStudent: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val classes by viewModel.classes.collectAsState()
    val selectedClassId by viewModel.selectedClassId.collectAsState()
    val activeStudents by viewModel.students.collectAsState()
    val archivedStudents by viewModel.archivedStudents.collectAsState()
    val studentParents by viewModel.selectedStudentParents.collectAsState()
    val studentGrades by viewModel.selectedStudentGrades.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isSaving by viewModel.isSaving.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableIntStateOf(0) } // 0 = Faol, 1 = Chiqib ketgan, 2 = Vasiysiz
    var openedStudent by remember { mutableStateOf<TenantUserDto?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var editingStudent by remember { mutableStateOf<TenantUserDto?>(null) }

    LaunchedEffect(Unit) {
        viewModel.toast.collectLatest { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
    }

    BackHandler(enabled = showForm || openedStudent != null) {
        when {
            showForm -> showForm = false
            openedStudent != null -> openedStudent = null
        }
    }

    val curClass = classes.find { it.id == selectedClassId }
    val withoutParentsCount = remember(activeStudents) { activeStudents.count { (it.parentsCount ?: 0) == 0 } }
    val displayList = remember(activeStudents, archivedStudents, filterMode, searchQuery) {
        val base = when (filterMode) {
            1 -> archivedStudents
            2 -> activeStudents.filter { (it.parentsCount ?: 0) == 0 }
            else -> activeStudents
        }
        if (searchQuery.isBlank()) base
        else base.filter { it.fullName.contains(searchQuery, ignoreCase = true) }
    }

    when {
        showForm && selectedClassId != null -> {
            StudentFormScreen(
                className = curClass?.name ?: "",
                existing = editingStudent,
                isSaving = isSaving,
                onBack = { showForm = false },
                onSave = { req, keepAdding ->
                    viewModel.saveStudent(selectedClassId!!, editingStudent?.realStudentId, req) {
                        if (!keepAdding) showForm = false
                    }
                }
            )
        }
        openedStudent != null -> {
            val st = openedStudent!!
            LaunchedEffect(st.realStudentId) {
                viewModel.loadStudentProfile(st.realStudentId)
            }
            StudentProfileView(
                student = st,
                className = curClass?.name ?: st.className ?: "",
                isArchived = filterMode == 1,
                parents = studentParents,
                grades = studentGrades,
                allClasses = classes.map { it.id to it.name },
                onBack = { openedStudent = null },
                onEdit = {
                    editingStudent = st
                    showForm = true
                },
                onTransfer = { targetClsId ->
                    viewModel.transferStudent(targetClsId, st.realStudentId) {
                        openedStudent = null
                    }
                },
                onLeave = { date ->
                    viewModel.leaveStudent(st.realStudentId, date) {
                        openedStudent = null
                    }
                },
                onRestore = {
                    viewModel.restoreStudent(st.realStudentId) {
                        openedStudent = null
                    }
                },
                onUnlinkParent = { pid ->
                    viewModel.unlinkParent(st.realStudentId, pid)
                },
                onAddParentClick = onOpenParentsForStudent
            )
        }
        else -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AppBackground)
                    .navigationBarsPadding()
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    EditorialSubTopBar(
                        title = "O'quvchilar",
                        subtitle = "${curClass?.name ?: ""} · ${activeStudents.size} ta faol",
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
                                placeholder = { Text("Ism yoki familiya bo'yicha qidirish", fontSize = 13.sp) },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextMuted) },
                                singleLine = true,
                                shape = ShapeMd,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChipButton("Faol (${activeStudents.size})", filterMode == 0) { filterMode = 0 }
                                FilterChipButton("Vasiysiz ($withoutParentsCount)", filterMode == 2) { filterMode = 2 }
                                FilterChipButton("Chiqib ketgan (${archivedStudents.size})", filterMode == 1) { filterMode = 1 }
                            }
                        }
                    }

                    if (isLoading && displayList.isEmpty()) {
                        SkeletonList(count = 5, modifier = Modifier.padding(16.dp))
                    } else if (displayList.isEmpty()) {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text("O'quvchilar topilmadi", color = TextMuted, fontSize = 13.sp)
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentPadding = PaddingValues(12.dp, 10.dp, 12.dp, 84.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(displayList, key = { _, s -> s.realStudentId }) { idx, s ->
                                val initials = "${s.lastName.firstOrNull() ?: ""}${s.firstName.firstOrNull() ?: ""}".uppercase()
                                val photoUri = resolveMediaUrl(SessionManager.DEFAULT_BASE_URL, s.photoUrl)
                                Surface(
                                    shape = ShapeLg,
                                    color = CardBackground,
                                    border = BorderStroke(1.dp, BorderLight),
                                    modifier = Modifier.fillMaxWidth().clickable { openedStudent = s }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Text("${idx + 1}", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = TextMuted, modifier = Modifier.width(22.dp))
                                        Box(
                                            modifier = Modifier.size(40.dp).clip(CircleShape).background(OxfordSlateLight),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(initials, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = OxfordSlate)
                                            if (photoUri != null) {
                                                AsyncImage(
                                                    model = photoUri,
                                                    contentDescription = s.fullName,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(s.fullName, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextPrimary)
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                val pCount = s.parentsCount ?: 0
                                                EditorialTag(
                                                    text = if (pCount > 0) "$pCount vasiy" else "Vasiysiz",
                                                    fg = if (pCount > 0) OxfordSlate else RoseBadge,
                                                    bg = if (pCount > 0) OxfordSlateLight else RoseBadgeBg,
                                                    border = if (pCount > 0) BorderLight else RoseBadgeBorder
                                                )
                                                s.avgGrade?.let { avg ->
                                                    val (fg, bg, br) = when {
                                                        avg >= 4.5 -> Triple(EmeraldBadge, EmeraldBadgeBg, EmeraldBadgeBorder)
                                                        avg >= 3.5 -> Triple(OxfordSlate, OxfordSlateLight, BorderLight)
                                                        avg >= 2.5 -> Triple(AmberBadge, AmberBadgeBg, AmberBadgeBorder)
                                                        else -> Triple(RoseBadge, RoseBadgeBg, RoseBadgeBorder)
                                                    }
                                                    EditorialTag(String.format(Locale.US, "%.1f", avg), fg, bg, br)
                                                }
                                                if (!s.birthdate.isNullOrBlank()) {
                                                    Text(s.birthdate.take(10), fontSize = 11.sp, color = TextMuted)
                                                }
                                            }
                                        }
                                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TextMuted)
                                    }
                                }
                            }
                        }
                    }
                }

                if (selectedClassId != null && filterMode != 1) {
                    ExtendedFloatingActionButton(
                        onClick = {
                            editingStudent = null
                            showForm = true
                        },
                        containerColor = HarvardCrimson,
                        contentColor = Color.White,
                        shape = ShapeLg,
                        modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
                        icon = { Icon(Icons.Default.Add, contentDescription = null, tint = Color.White) },
                        text = { Text("O'QUVCHI", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White) }
                    )
                }
            }
        }
    }
}

@Composable
private fun StudentProfileView(
    student: TenantUserDto,
    className: String,
    isArchived: Boolean,
    parents: List<uz.farzandim.teacher.data.model.StudentParentDto>,
    grades: List<uz.farzandim.teacher.data.model.GradeResponse>,
    allClasses: List<Pair<Int, String>>,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onTransfer: (Int) -> Unit,
    onLeave: (String) -> Unit,
    onRestore: () -> Unit,
    onUnlinkParent: (Int) -> Unit,
    onAddParentClick: () -> Unit
) {
    val initials = "${student.lastName.firstOrNull() ?: ""}${student.firstName.firstOrNull() ?: ""}".uppercase()
    val subjectAverages = remember(grades) {
        grades.filter { (it.gradeType == "MASTERY" || it.gradeType == "DAILY") && it.value.toDoubleOrNull() != null }
            .groupBy { it.subjectName ?: "Fan #${it.subjectId}" }
            .mapValues { (_, list) -> list.mapNotNull { it.value.toDoubleOrNull() }.average() }
    }
    val attGrades = remember(grades) { grades.filter { it.gradeType == "ATTENDANCE" } }
    val attPct = remember(attGrades) {
        if (attGrades.isEmpty()) null
        else (attGrades.count { it.value == "+" } * 100) / attGrades.size
    }

    var showTransferDialog by remember { mutableStateOf(false) }
    var showLeaveDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .navigationBarsPadding()
    ) {
        EditorialSubTopBar(
            title = "O'quvchi profili",
            onBack = onBack,
            actions = {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = "Tahrirlash", tint = OxfordSlate)
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(shape = ShapeLg, color = CardBackground, border = BorderStroke(1.dp, BorderLight), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        val photoUri = resolveMediaUrl(SessionManager.DEFAULT_BASE_URL, student.photoUrl)
                        Box(modifier = Modifier.size(56.dp).clip(CircleShape).background(OxfordSlate), contentAlignment = Alignment.Center) {
                            Text(initials, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            if (photoUri != null) {
                                AsyncImage(
                                    model = photoUri,
                                    contentDescription = student.fullName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(student.fullName, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            Text("$className sinf", fontSize = 12.sp, color = TextMuted)
                            Spacer(Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                EditorialTag(
                                    text = if (isArchived) "Chiqib ketgan" else "Faol",
                                    fg = if (isArchived) RoseBadge else EmeraldBadge,
                                    bg = if (isArchived) RoseBadgeBg else EmeraldBadgeBg,
                                    border = if (isArchived) RoseBadgeBorder else EmeraldBadgeBorder
                                )
                                EditorialTag("${parents.size} vasiy", OxfordSlate, OxfordSlateLight, BorderLight)
                            }
                        }
                    }
                    HorizontalDivider(color = BorderSubtle)
                    MetaLine("Tug'ilgan sana", student.birthdate?.take(10) ?: "—")
                    MetaLine("Kirgan sana", student.enrollmentDate?.take(10) ?: "—")
                    MetaLine("Metrika / INA", student.ina ?: student.passport ?: "—")
                    if (attPct != null) MetaLine("Davomat", "$attPct%")
                }
            }

            if (subjectAverages.isNotEmpty()) {
                Surface(color = CardBackground, border = BorderStroke(1.dp, BorderLight), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("FANLAR O'RTACHASI", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                        subjectAverages.forEach { (subj, avg) ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(subj, fontSize = 13.sp, color = TextPrimary)
                                Text(String.format(Locale.US, "%.2f", avg), fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = OxfordSlate)
                            }
                        }
                    }
                }
            }

            Surface(color = CardBackground, border = BorderStroke(1.dp, BorderLight), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("VASIYLAR (${parents.size})", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                        Text("+ QO'SHISH", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = HarvardCrimson, modifier = Modifier.clickable { onAddParentClick() })
                    }
                    if (parents.isEmpty()) {
                        Text("Vasiy biriktirilmagan", fontSize = 13.sp, color = TextMuted)
                    } else {
                        parents.forEach { p ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(p.fullName, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text("${p.relationType ?: "Vasiy"} · ${p.passport ?: p.phone ?: ""}", fontSize = 12.sp, color = TextMuted)
                                }
                                IconButton(onClick = { onUnlinkParent(p.id) }) {
                                    Icon(Icons.Default.LinkOff, contentDescription = "Uzish", tint = RoseBadge, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                if (isArchived) {
                    EditorialButton(text = "Tiklash", style = EditorialButtonStyle.CRIMSON, onClick = onRestore, modifier = Modifier.fillMaxWidth())
                } else {
                    EditorialButton(text = "Ko'chirish", style = EditorialButtonStyle.OUTLINE, onClick = { showTransferDialog = true }, modifier = Modifier.weight(1f))
                    EditorialButton(text = "Chiqarish", style = EditorialButtonStyle.DANGER, onClick = { showLeaveDialog = true }, modifier = Modifier.weight(1f))
                }
            }
        }
    }

    if (showTransferDialog) {
        AlertDialog(
            onDismissRequest = { showTransferDialog = false },
            shape = RoundedCornerShape(0.dp),
            containerColor = CardBackground,
            title = { Text("Boshqa sinfga ko'chirish", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    allClasses.forEach { (cid, cname) ->
                        Surface(
                            color = AppBackground,
                            border = BorderStroke(1.dp, BorderLight),
                            modifier = Modifier.fillMaxWidth().clickable {
                                showTransferDialog = false
                                onTransfer(cid)
                            }
                        ) {
                            Text("$cname sinfi", modifier = Modifier.padding(12.dp), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            },
            confirmButton = { EditorialButton("Yopish", style = EditorialButtonStyle.OUTLINE, compact = true, onClick = { showTransferDialog = false }) }
        )
    }

    if (showLeaveDialog) {
        val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
        var leaveDate by remember { mutableStateOf(today) }
        AlertDialog(
            onDismissRequest = { showLeaveDialog = false },
            shape = RoundedCornerShape(0.dp),
            containerColor = CardBackground,
            title = { Text("O'quvchini chiqarish", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = leaveDate,
                    onValueChange = { leaveDate = it },
                    label = { Text("Chiqish sanasi (YYYY-MM-DD)") },
                    singleLine = true,
                    shape = RoundedCornerShape(0.dp)
                )
            },
            confirmButton = {
                EditorialButton("Chiqarish", style = EditorialButtonStyle.CRIMSON, compact = true, onClick = {
                    showLeaveDialog = false
                    onLeave(leaveDate.take(10))
                })
            },
            dismissButton = {
                EditorialButton("Bekor", style = EditorialButtonStyle.OUTLINE, compact = true, onClick = { showLeaveDialog = false })
            }
        )
    }
}

@Composable
private fun MetaLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 12.sp, color = TextMuted)
        Text(value, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
    }
}

@Composable
private fun StudentFormScreen(
    className: String,
    existing: TenantUserDto?,
    isSaving: Boolean,
    onBack: () -> Unit,
    onSave: (CreateStudentRequest, keepAdding: Boolean) -> Unit
) {
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    var lastName by remember(existing) { mutableStateOf(existing?.lastName ?: "") }
    var firstName by remember(existing) { mutableStateOf(existing?.firstName ?: "") }
    var middleName by remember(existing) { mutableStateOf(existing?.middleName ?: "") }
    var birthdate by remember(existing) { mutableStateOf(existing?.birthdate?.take(10) ?: "") }
    var ina by remember(existing) { mutableStateOf(existing?.ina ?: existing?.passport ?: "") }
    var enrollmentDate by remember(existing) { mutableStateOf(existing?.enrollmentDate?.take(10) ?: today) }

    Column(modifier = Modifier.fillMaxSize().background(AppBackground).navigationBarsPadding()) {
        EditorialSubTopBar(
            title = if (existing != null) "O'quvchini tahrirlash" else "Yangi o'quvchi",
            subtitle = "$className sinfi",
            onBack = onBack
        )
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(value = lastName, onValueChange = { lastName = it }, label = { Text("Familiya *") }, singleLine = true, shape = RoundedCornerShape(0.dp), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = firstName, onValueChange = { firstName = it }, label = { Text("Ism *") }, singleLine = true, shape = RoundedCornerShape(0.dp), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = middleName, onValueChange = { middleName = it }, label = { Text("Otasining ismi") }, singleLine = true, shape = RoundedCornerShape(0.dp), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = birthdate, onValueChange = { birthdate = it }, label = { Text("Tug'ilgan sana (YYYY-MM-DD)") }, singleLine = true, shape = RoundedCornerShape(0.dp), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = ina, onValueChange = { ina = it }, label = { Text("Metrika / pasport raqami") }, singleLine = true, shape = RoundedCornerShape(0.dp), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = enrollmentDate, onValueChange = { enrollmentDate = it }, label = { Text("Maktabga kirgan sana (YYYY-MM-DD)") }, singleLine = true, shape = RoundedCornerShape(0.dp), modifier = Modifier.fillMaxWidth())
        }
        Surface(color = CardBackground, border = BorderStroke(1.dp, BorderLight)) {
            Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val canSave = lastName.isNotBlank() && firstName.isNotBlank()
                EditorialButton(
                    text = "Saqlash",
                    style = EditorialButtonStyle.CRIMSON,
                    enabled = canSave,
                    isLoading = isSaving,
                    onClick = {
                        onSave(
                            CreateStudentRequest(
                                firstName = firstName.trim(),
                                lastName = lastName.trim(),
                                middleName = middleName.trim().ifBlank { null },
                                birthdate = birthdate.trim().ifBlank { null },
                                enrollmentDate = enrollmentDate.trim().ifBlank { null },
                                ina = ina.trim().ifBlank { null }
                            ),
                            false
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
                if (existing == null) {
                    EditorialButton(
                        text = "+ Yana",
                        style = EditorialButtonStyle.OXFORD,
                        enabled = canSave,
                        isLoading = isSaving,
                        onClick = {
                            val req = CreateStudentRequest(
                                firstName = firstName.trim(),
                                lastName = lastName.trim(),
                                middleName = middleName.trim().ifBlank { null },
                                birthdate = birthdate.trim().ifBlank { null },
                                enrollmentDate = enrollmentDate.trim().ifBlank { null },
                                ina = ina.trim().ifBlank { null }
                            )
                            onSave(req, true)
                            lastName = ""
                            firstName = ""
                            middleName = ""
                            birthdate = ""
                            ina = ""
                        },
                        modifier = Modifier.weight(0.8f)
                    )
                }
            }
        }
    }
}
