package uz.farzandim.teacher.ui.screens.portal

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.collectLatest
import uz.farzandim.teacher.data.model.ClubDto
import uz.farzandim.teacher.data.model.SaveClubGradeItem
import uz.farzandim.teacher.ui.components.*
import uz.farzandim.teacher.ui.theme.*
import uz.farzandim.teacher.ui.viewmodel.ClubsViewModel
import java.text.SimpleDateFormat
import java.util.*

private val WEEK_DAYS_SHORT = mapOf(1 to "Du", 2 to "Se", 3 to "Ch", 4 to "Pa", 5 to "Ju", 6 to "Sh", 7 to "Ya")

@Composable
fun ClubsScreen(
    viewModel: ClubsViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val clubs by viewModel.clubs.collectAsState()
    val subjects by viewModel.subjects.collectAsState()
    val classes by viewModel.classes.collectAsState()
    val clubStudents by viewModel.clubStudents.collectAsState()
    val clubGrades by viewModel.clubGrades.collectAsState()
    val clubTopic by viewModel.clubTopic.collectAsState()
    val pickerStudents by viewModel.classStudentsForPicker.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isSaving by viewModel.isSaving.collectAsState()

    var selectedClub by remember { mutableStateOf<ClubDto?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.refresh()
        viewModel.toast.collectLatest { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
    }

    BackHandler(enabled = selectedClub != null) {
        selectedClub = null
    }

    if (selectedClub != null) {
        val currentClub = clubs.find { it.id == selectedClub!!.id } ?: selectedClub!!
        ClubDetailView(
            club = currentClub,
            clubStudents = clubStudents,
            clubGrades = clubGrades,
            clubTopic = clubTopic,
            classes = classes.map { it.id to it.name },
            pickerStudents = pickerStudents,
            isLoading = isLoading,
            isSaving = isSaving,
            onBack = { selectedClub = null },
            onLoadDetail = { d -> viewModel.loadClubDetail(currentClub.id, d) },
            onSaveGrades = { d, topic, items -> viewModel.saveClubGrades(currentClub.id, d, topic, items) },
            onApproveStudent = { sid, d -> viewModel.approveStudent(currentClub.id, sid, d) },
            onAddStudent = { sid, d -> viewModel.addStudent(currentClub.id, sid, d) },
            onRemoveStudent = { sid, d -> viewModel.removeStudent(currentClub.id, sid, d) },
            onLoadClassStudents = { cid -> viewModel.loadClassStudents(cid) },
            onAddSchedule = { dow, st, et, cb -> viewModel.addSchedule(currentClub.id, dow, st, et, cb) },
            onDeleteSchedule = { schedId -> viewModel.deleteSchedule(schedId) }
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
                    title = "To'garaklar",
                    subtitle = "Fan to'garaklari · ${clubs.size} ta",
                    onBack = onBack
                )

                if (isLoading && clubs.isEmpty()) {
                    SkeletonList(count = 3, modifier = Modifier.padding(16.dp))
                } else if (clubs.isEmpty()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("To'garaklar mavjud emas", fontSize = 13.sp, color = TextMuted)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 84.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(clubs, key = { it.id }) { club ->
                            Surface(
                                shape = ShapeLg,
                                color = CardBackground,
                                border = BorderStroke(1.dp, BorderLight),
                                modifier = Modifier.fillMaxWidth().clickable { selectedClub = club }
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Text(club.subjectName ?: "Fan", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = HarvardCrimson)
                                            if (!club.room.isNullOrBlank()) {
                                                EditorialTag("${club.room}-xona", OxfordSlate, OxfordSlateLight, BorderLight)
                                            }
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            if (club.gradedToday) {
                                                EditorialTag("Bugun baholandi ✓", EmeraldBadge, EmeraldBadgeBg, EmeraldBadgeBorder)
                                            }
                                            EditorialTag("${club.studentsCount} a'zo", OxfordSlate, OxfordSlateLight, BorderLight)
                                        }
                                    }
                                    Text(club.name, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = TextPrimary)
                                    val scheds = club.schedules.orEmpty()
                                    if (scheds.isEmpty()) {
                                        Text("Jadval belgilanmagan", fontSize = 12.sp, color = TextMuted)
                                    } else {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            scheds.forEach { sc ->
                                                EditorialTag(
                                                    text = "${WEEK_DAYS_SHORT[sc.dayOfWeek] ?: ""} ${sc.startTime}",
                                                    fg = OxfordSlate,
                                                    bg = AppBackground,
                                                    border = BorderLight
                                                )
                                            }
                                        }
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        val lvlText = club.allowedClassLevels?.takeIf { it.isNotEmpty() }?.joinToString(", ")?.let { "$it-sinf" } ?: "Barcha sinflar"
                                        Text(lvlText, fontSize = 11.sp, color = TextMuted)
                                        Text("JURNAL →", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = OxfordSlate)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            ExtendedFloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = HarvardCrimson,
                contentColor = Color.White,
                shape = ShapeLg,
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
                icon = { Icon(Icons.Default.Add, contentDescription = null, tint = Color.White) },
                text = { Text("TO'GARAK", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White) }
            )
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        var room by remember { mutableStateOf("") }
        var selectedSubjId by remember { mutableStateOf(subjects.firstOrNull()?.id) }
        val selectedLevels = remember { mutableStateListOf(7, 8) }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            shape = ShapeDialog,
            containerColor = CardBackground,
            title = { Text("Yangi to'garak", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("To'garak nomi *") }, singleLine = true, shape = ShapeMd)
                    OutlinedTextField(value = room, onValueChange = { room = it }, label = { Text("Xona raqami (ixtiyoriy)") }, singleLine = true, shape = ShapeMd)
                    Text("FAN", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                    LazyColumn(modifier = Modifier.heightIn(max = 120.dp)) {
                        items(subjects) { s ->
                            val on = s.id == selectedSubjId
                            Row(
                                modifier = Modifier.fillMaxWidth().background(if (on) OxfordSlateLight else CardBackground).clickable { selectedSubjId = s.id }.padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(s.name, fontSize = 13.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal)
                                if (on) Icon(Icons.Default.Check, contentDescription = null, tint = HarvardCrimson, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    Text("SINFLAR (1–11)", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        (5..11).forEach { lvl ->
                            val on = lvl in selectedLevels
                            Surface(
                                shape = ShapeSm,
                                color = if (on) OxfordSlate else CardBackground,
                                border = BorderStroke(1.dp, if (on) OxfordSlate else BorderLight),
                                modifier = Modifier.weight(1f).height(32.dp).clickable {
                                    if (on) selectedLevels.remove(lvl) else selectedLevels.add(lvl)
                                }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("$lvl", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (on) Color.White else TextPrimary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                EditorialButton(
                    text = "Yaratish",
                    style = EditorialButtonStyle.CRIMSON,
                    compact = true,
                    isLoading = isSaving,
                    enabled = name.isNotBlank() && selectedSubjId != null && selectedLevels.isNotEmpty(),
                    onClick = {
                        viewModel.createClub(name.trim(), selectedSubjId!!, room.trim(), selectedLevels.sorted()) {
                            showCreateDialog = false
                        }
                    }
                )
            },
            dismissButton = {
                EditorialButton("Bekor", style = EditorialButtonStyle.OUTLINE, compact = true, onClick = { showCreateDialog = false })
            }
        )
    }
}

@Composable
private fun ClubDetailView(
    club: ClubDto,
    clubStudents: List<uz.farzandim.teacher.data.model.ClubStudentDto>,
    clubGrades: List<uz.farzandim.teacher.data.model.ClubGradeDto>,
    clubTopic: String,
    classes: List<Pair<Int, String>>,
    pickerStudents: List<uz.farzandim.teacher.data.model.TenantUserDto>,
    isLoading: Boolean,
    isSaving: Boolean,
    onBack: () -> Unit,
    onLoadDetail: (String) -> Unit,
    onSaveGrades: (String, String, List<SaveClubGradeItem>) -> Unit,
    onApproveStudent: (Int, String) -> Unit,
    onAddStudent: (Int, String) -> Unit,
    onRemoveStudent: (Int, String) -> Unit,
    onLoadClassStudents: (Int) -> Unit,
    onAddSchedule: (Int, String, String, () -> Unit) -> Unit,
    onDeleteSchedule: (Int) -> Unit
) {
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    var date by remember { mutableStateOf(today) }
    var topicInput by remember(club.id, date) { mutableStateOf("") }
    var tabIdx by remember { mutableIntStateOf(0) } // 0=Jurnal, 1=A'zolar, 2=Jadval
    var showDatePicker by remember { mutableStateOf(false) }
    var showAddMemberDialog by remember { mutableStateOf(false) }
    var showAddSchedDialog by remember { mutableStateOf(false) }

    val gradeStateMap = remember { mutableStateMapOf<Int, Pair<String, String>>() } // studentId -> (attendance, scoreValue)

    LaunchedEffect(club.id, date) {
        onLoadDetail(date)
    }

    LaunchedEffect(clubTopic) {
        topicInput = clubTopic
    }

    LaunchedEffect(clubStudents, clubGrades) {
        gradeStateMap.clear()
        val remoteByStudent = clubGrades.associateBy { it.studentId }
        clubStudents.filter { it.status == "APPROVED" }.forEach { st ->
            val rg = remoteByStudent[st.studentId]
            gradeStateMap[st.studentId] = (rg?.attendance ?: "PRESENT") to (rg?.scoreValue ?: "")
        }
    }

    val approvedStudents = clubStudents.filter { it.status == "APPROVED" }
    val pendingStudents = clubStudents.filter { it.status == "PENDING" }

    Column(modifier = Modifier.fillMaxSize().background(AppBackground).navigationBarsPadding()) {
        EditorialSubTopBar(
            title = club.name,
            subtitle = "${club.subjectName ?: ""} · ${approvedStudents.size} a'zo",
            onBack = onBack
        )

        Surface(color = CardBackground, border = BorderStroke(1.dp, BorderLight)) {
            Box(modifier = Modifier.padding(12.dp)) {
                EditorialSegmentedControl(
                    options = listOf("Jurnal", "A'zolar (${clubStudents.size})", "Jadval"),
                    selectedIndex = tabIdx,
                    onSelect = { tabIdx = it }
                )
            }
        }

        when (tabIdx) {
            0 -> {
                Column(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    Surface(
                        color = CardBackground,
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier.fillMaxWidth().clickable { showDatePicker = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Sana: $date", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = OxfordSlate)
                            Text("O'ZGARTIRISH", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = HarvardCrimson)
                        }
                    }

                    Surface(color = CardBackground, border = BorderStroke(1.dp, BorderLight), modifier = Modifier.fillMaxWidth()) {
                        Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            OutlinedTextField(
                                value = topicInput,
                                onValueChange = { topicInput = it },
                                label = { Text("Bugungi mavzu (ixtiyoriy)") },
                                placeholder = { Text("Mashg'ulot mavzusi...") },
                                singleLine = true,
                                shape = ShapeMd,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    if (isLoading && approvedStudents.isEmpty()) {
                        SkeletonList(count = 4, modifier = Modifier.padding(16.dp))
                    } else if (approvedStudents.isEmpty()) {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text("Tasdiqlangan a'zolar yo'q", fontSize = 13.sp, color = TextMuted)
                        }
                    } else {
                        LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            items(approvedStudents, key = { it.studentId }) { st ->
                                val (att, score) = gradeStateMap[st.studentId] ?: ("PRESENT" to "")
                                val isAbsent = att == "ABSENT"
                                Surface(color = CardBackground, border = BorderStroke(1.dp, BorderSubtle), modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(st.studentName, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                            Text(st.className ?: "", fontSize = 11.sp, color = TextMuted)
                                        }

                                        Surface(
                                            color = if (isAbsent) RoseBadgeBg else EmeraldBadgeBg,
                                            border = BorderStroke(1.dp, if (isAbsent) RoseBadgeBorder else EmeraldBadgeBorder),
                                            modifier = Modifier.height(34.dp).clickable {
                                                val nextAtt = if (isAbsent) "PRESENT" else "ABSENT"
                                                gradeStateMap[st.studentId] = nextAtt to (if (nextAtt == "ABSENT") "" else score)
                                            }
                                        ) {
                                            Box(modifier = Modifier.padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = if (isAbsent) "− Yo'q" else "+ Bor",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isAbsent) RoseBadge else EmeraldBadge
                                                )
                                            }
                                        }

                                        if (!isAbsent) {
                                            listOf("5", "4", "3").forEach { v ->
                                                val sel = score == v
                                                Box(modifier = Modifier.clickable {
                                                    gradeStateMap[st.studentId] = att to (if (sel) "" else v)
                                                }) {
                                                    GradeCircleBadge(value = v, size = 32.dp, isSelected = sel)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Surface(color = CardBackground, border = BorderStroke(1.dp, BorderLight)) {
                        Box(modifier = Modifier.padding(12.dp)) {
                            EditorialButton(
                                text = "Saqlash",
                                style = EditorialButtonStyle.CRIMSON,
                                isLoading = isSaving,
                                onClick = {
                                    val items = gradeStateMap.entries.map { (sid, pair) ->
                                        SaveClubGradeItem(studentId = sid, attendance = pair.first, scoreValue = pair.second)
                                    }
                                    onSaveGrades(date, topicInput.trim(), items)
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            1 -> {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 80.dp)
                    ) {
                        if (pendingStudents.isNotEmpty()) {
                            item {
                                Text("ARIZALAR (${pendingStudents.size})", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = AmberBadge, modifier = Modifier.padding(14.dp))
                            }
                            items(pendingStudents, key = { "p_${it.studentId}" }) { st ->
                                Surface(color = AmberBadgeBg, border = BorderStroke(1.dp, AmberBadgeBorder), modifier = Modifier.fillMaxWidth()) {
                                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(st.studentName, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                            Text(st.className ?: "", fontSize = 11.sp, color = TextMuted)
                                        }
                                        EditorialButton(text = "Tasdiqlash", style = EditorialButtonStyle.OXFORD, compact = true, onClick = { onApproveStudent(st.studentId, date) })
                                    }
                                }
                            }
                        }
                        item {
                            Text("TASDIQLANGAN A'ZOLAR (${approvedStudents.size})", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted, modifier = Modifier.padding(14.dp))
                        }
                        items(approvedStudents, key = { "a_${it.studentId}" }) { st ->
                            Surface(color = CardBackground, border = BorderStroke(1.dp, BorderSubtle), modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(st.studentName, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text(st.className ?: "", fontSize = 11.sp, color = TextMuted)
                                    }
                                    IconButton(onClick = { onRemoveStudent(st.studentId, date) }) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Chiqarish", tint = RoseBadge)
                                    }
                                }
                            }
                        }
                    }

                    ExtendedFloatingActionButton(
                        onClick = { showAddMemberDialog = true },
                        containerColor = HarvardCrimson,
                        contentColor = Color.White,
                        shape = ShapeLg,
                        modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
                        icon = { Icon(Icons.Default.PersonAdd, contentDescription = null, tint = Color.White) },
                        text = { Text("A'ZO", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White) }
                    )
                }
            }

            else -> {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val scheds = club.schedules.orEmpty()
                        if (scheds.isEmpty()) {
                            item { Text("Hozircha jadval belgilanmagan", color = TextMuted, fontSize = 13.sp) }
                        } else {
                            items(scheds, key = { it.id }) { s ->
                                Surface(color = CardBackground, border = BorderStroke(1.dp, BorderLight), modifier = Modifier.fillMaxWidth()) {
                                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column {
                                            Text(WEEK_DAYS_SHORT[s.dayOfWeek] ?: "Kun ${s.dayOfWeek}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                            Text("${s.startTime} – ${s.endTime}", fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = TextMuted)
                                        }
                                        IconButton(onClick = { onDeleteSchedule(s.id) }) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = "O'chirish", tint = RoseBadge)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    ExtendedFloatingActionButton(
                        onClick = { showAddSchedDialog = true },
                        containerColor = OxfordSlate,
                        contentColor = Color.White,
                        shape = ShapeLg,
                        modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
                        icon = { Icon(Icons.Default.Add, contentDescription = null, tint = Color.White) },
                        text = { Text("VAQT", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White) }
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        EditorialDatePickerSheet(
            initialDate = date,
            onDismiss = { showDatePicker = false },
            onSelectDate = { d ->
                showDatePicker = false
                date = d
            }
        )
    }

    if (showAddMemberDialog) {
        var pickedClassId by remember { mutableStateOf(classes.firstOrNull()?.first) }
        LaunchedEffect(pickedClassId) { pickedClassId?.let { onLoadClassStudents(it) } }

        AlertDialog(
            onDismissRequest = { showAddMemberDialog = false },
            shape = RoundedCornerShape(0.dp),
            containerColor = CardBackground,
            title = { Text("A'zo qo'shish", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        classes.take(5).forEach { (cid, cname) ->
                            FilterChipButton(cname, cid == pickedClassId) { pickedClassId = cid }
                        }
                    }
                    LazyColumn(modifier = Modifier.heightIn(max = 260.dp)) {
                        items(pickerStudents) { st ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable {
                                    onAddStudent(st.realStudentId, date)
                                    showAddMemberDialog = false
                                }.padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(st.fullName, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                Icon(Icons.Default.Add, contentDescription = null, tint = HarvardCrimson, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            },
            confirmButton = { EditorialButton("Yopish", style = EditorialButtonStyle.OUTLINE, compact = true, onClick = { showAddMemberDialog = false }) }
        )
    }

    if (showAddSchedDialog) {
        var dow by remember { mutableIntStateOf(2) }
        var startTime by remember { mutableStateOf("14:30") }
        var endTime by remember { mutableStateOf("16:00") }

        AlertDialog(
            onDismissRequest = { showAddSchedDialog = false },
            shape = RoundedCornerShape(0.dp),
            containerColor = CardBackground,
            title = { Text("To'garak vaqti", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        (1..6).forEach { d ->
                            FilterChipButton(WEEK_DAYS_SHORT[d] ?: "$d", dow == d) { dow = d }
                        }
                    }
                    OutlinedTextField(value = startTime, onValueChange = { startTime = it }, label = { Text("Boshlanish (HH:MM)") }, singleLine = true, shape = RoundedCornerShape(0.dp))
                    OutlinedTextField(value = endTime, onValueChange = { endTime = it }, label = { Text("Tugash (HH:MM)") }, singleLine = true, shape = RoundedCornerShape(0.dp))
                }
            },
            confirmButton = {
                EditorialButton("Qo'shish", style = EditorialButtonStyle.CRIMSON, compact = true, onClick = {
                    onAddSchedule(dow, startTime, endTime) { showAddSchedDialog = false }
                })
            },
            dismissButton = { EditorialButton("Bekor", style = EditorialButtonStyle.OUTLINE, compact = true, onClick = { showAddSchedDialog = false }) }
        )
    }
}
