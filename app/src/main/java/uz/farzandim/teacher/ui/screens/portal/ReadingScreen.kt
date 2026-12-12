package uz.farzandim.teacher.ui.screens.portal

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import uz.farzandim.teacher.data.model.CreateReadingAssignmentRequest
import uz.farzandim.teacher.data.model.ReadingAssignmentDto
import uz.farzandim.teacher.data.model.ReadingStudentBookDto
import uz.farzandim.teacher.ui.components.*
import uz.farzandim.teacher.ui.theme.*
import uz.farzandim.teacher.ui.viewmodel.ReadingViewModel
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun ReadingScreen(
    viewModel: ReadingViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val assignments by viewModel.assignments.collectAsState()
    val books by viewModel.books.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val classes by viewModel.classes.collectAsState()
    val detail by viewModel.detail.collectAsState()
    val classStudents by viewModel.classStudents.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isSaving by viewModel.isSaving.collectAsState()

    var tabIdx by remember { mutableIntStateOf(0) } // 0=Topshiriqlar, 1=Kutubxona
    var selectedAssignment by remember { mutableStateOf<ReadingAssignmentDto?>(null) }
    var showCreate by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.refresh()
        viewModel.toast.collectLatest { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
    }

    BackHandler(enabled = showCreate || selectedAssignment != null) {
        when {
            showCreate -> showCreate = false
            selectedAssignment != null -> selectedAssignment = null
        }
    }

    when {
        showCreate -> {
            CreateReadingAssignmentView(
                books = books,
                classes = classes.map { it.id to it.name },
                classStudents = classStudents,
                isSaving = isSaving,
                onLoadClassStudents = { viewModel.loadClassStudents(it) },
                onGetAllClassStudentIds = { cid -> viewModel.getStudentIdsForClass(cid) },
                onBack = { showCreate = false },
                onSubmit = { req ->
                    viewModel.createAssignment(req) { showCreate = false }
                }
            )
        }
        selectedAssignment != null -> {
            val cur = selectedAssignment!!
            LaunchedEffect(cur.id) { viewModel.loadDetail(cur.id) }
            ReadingMatrixView(
                assignment = cur,
                detail = detail,
                isLoading = isLoading,
                isSaving = isSaving,
                onBack = { selectedAssignment = null },
                onGradeCell = { bookId, studentId, status, gradeVal, cb ->
                    viewModel.gradeCell(cur.id, bookId, studentId, status, gradeVal, cb)
                }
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
                        title = "Kitobxonlik",
                        subtitle = "Mutolaa topshiriqlari va kutubxona",
                        onBack = onBack
                    )

                    Surface(color = CardBackground, border = BorderStroke(1.dp, BorderLight)) {
                        Box(modifier = Modifier.padding(12.dp)) {
                            EditorialSegmentedControl(
                                options = listOf("Topshiriqlar (${assignments.size})", "Kutubxona (${books.size})"),
                                selectedIndex = tabIdx,
                                onSelect = { tabIdx = it }
                            )
                        }
                    }

                    if (tabIdx == 0) {
                        if (isLoading && assignments.isEmpty()) {
                            SkeletonList(count = 4, modifier = Modifier.padding(16.dp))
                        } else if (assignments.isEmpty()) {
                            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                Text("Mutolaa topshiriqlari yo'q", fontSize = 13.sp, color = TextMuted)
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 84.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(assignments, key = { it.id }) { a ->
                                    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
                                    val s = a.startDate.take(10)
                                    val e = a.endDate.take(10)
                                    val statusLbl = when {
                                        today < s -> "Rejada"
                                        today > e -> "Yakunlandi"
                                        else -> "Faol"
                                    }
                                    val total = a.totalStudents.coerceAtLeast(0)
                                    val completed = a.completedCount.coerceAtLeast(0)
                                    val pct = if (total > 0) (completed.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
                                    Surface(
                                        shape = ShapeLg,
                                        color = CardBackground,
                                        border = BorderStroke(1.dp, BorderLight),
                                        modifier = Modifier.fillMaxWidth().clickable { selectedAssignment = a }
                                    ) {
                                        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                                            Box(
                                                modifier = Modifier
                                                    .width(4.dp)
                                                    .fillMaxHeight()
                                                    .background(if (statusLbl == "Faol") HarvardCrimson else OxfordSlate)
                                            )
                                            Column(modifier = Modifier.weight(1f).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(a.title, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextPrimary, modifier = Modifier.weight(1f))
                                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                        a.avgGrade?.let { avg ->
                                                            EditorialTag(
                                                                text = "★ ${String.format(Locale.US, "%.1f", avg)}",
                                                                fg = AmberBadge,
                                                                bg = AmberBadgeBg,
                                                                border = AmberBadgeBorder
                                                            )
                                                        }
                                                        EditorialTag(
                                                            text = statusLbl,
                                                            fg = if (statusLbl == "Faol") EmeraldBadge else TextMuted,
                                                            bg = if (statusLbl == "Faol") EmeraldBadgeBg else AppBackground,
                                                            border = if (statusLbl == "Faol") EmeraldBadgeBorder else BorderLight
                                                        )
                                                    }
                                                }
                                                Text("${a.books?.size ?: 0} ta kitob · $s – $e", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = TextMuted)
                                                if (!a.classNames.isNullOrEmpty()) {
                                                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                        a.classNames.forEach { cn ->
                                                            EditorialTag(cn, OxfordSlate, OxfordSlateLight, BorderLight)
                                                        }
                                                    }
                                                }
                                                if (total > 0) {
                                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                            Text("O'quvchilar bajarishi", fontSize = 11.sp, color = TextMuted)
                                                            Text("$completed/$total o'qidi", fontFamily = FontFamily.Monospace, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = OxfordSlate)
                                                        }
                                                        LinearProgressIndicator(
                                                            progress = { pct },
                                                            modifier = Modifier.fillMaxWidth().height(5.dp),
                                                            color = if (completed >= total) EmeraldBadge else OxfordSlate,
                                                            trackColor = OxfordSlateLight
                                                        )
                                                    }
                                                }
                                                if (!a.description.isNullOrBlank()) {
                                                    Text(a.description, fontSize = 12.sp, color = TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        var selectedCatId by remember { mutableStateOf<Int?>(null) }
                        var bookSearch by remember { mutableStateOf("") }
                        val filteredBooks = remember(books, selectedCatId, bookSearch) {
                            books.filter { b ->
                                (selectedCatId == null || b.categoryId == selectedCatId) &&
                                    (bookSearch.isBlank() || b.title.contains(bookSearch, true) || (b.author?.contains(bookSearch, true) == true))
                            }
                        }
                        Column(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = bookSearch,
                                    onValueChange = { bookSearch = it },
                                    placeholder = { Text("Kitob yoki muallif qidirish", fontSize = 13.sp) },
                                    singleLine = true,
                                    shape = ShapeMd,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                if (categories.isNotEmpty()) {
                                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        FilterChipButton("Barchasi", selectedCatId == null) { selectedCatId = null }
                                        categories.forEach { cat ->
                                            FilterChipButton(cat.name, selectedCatId == cat.id) { selectedCatId = cat.id }
                                        }
                                    }
                                }
                            }
                            LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(bottom = 80.dp)) {
                                items(filteredBooks, key = { it.id }) { b ->
                                    Surface(color = CardBackground, border = BorderStroke(1.dp, BorderSubtle), modifier = Modifier.fillMaxWidth()) {
                                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(b.title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = TextPrimary)
                                            Text(listOfNotNull(b.author, b.categoryName, b.locationInSchool).joinToString(" · "), fontSize = 12.sp, color = TextMuted)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                ExtendedFloatingActionButton(
                    onClick = { showCreate = true },
                    containerColor = HarvardCrimson,
                    contentColor = Color.White,
                    shape = ShapeLg,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
                    icon = { Icon(Icons.Default.Add, contentDescription = null, tint = Color.White) },
                    text = { Text("TOPSHIRIQ", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White) }
                )
            }
        }
    }
}

@Composable
private fun CreateReadingAssignmentView(
    books: List<uz.farzandim.teacher.data.model.BookDto>,
    classes: List<Pair<Int, String>>,
    classStudents: List<uz.farzandim.teacher.data.model.TenantUserDto>,
    isSaving: Boolean,
    onLoadClassStudents: (Int) -> Unit,
    onGetAllClassStudentIds: suspend (Int) -> List<Int>,
    onBack: () -> Unit,
    onSubmit: (CreateReadingAssignmentRequest) -> Unit
) {
    val scope = rememberCoroutineScope()
    val sdf = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val today = remember { sdf.format(Date()) }
    val nextMonth = remember {
        val c = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 28) }
        sdf.format(c.time)
    }

    var title by remember { mutableStateOf("") }
    var bookSearch by remember { mutableStateOf("") }
    val selectedBookIds = remember { mutableStateListOf<Int>() }
    var selectedClassId by remember { mutableStateOf(classes.firstOrNull()?.first) }
    val selectedStudentIds = remember { mutableStateListOf<Int>() }
    var wholeClass by remember { mutableStateOf(true) }
    var startDate by remember { mutableStateOf(today) }
    var endDate by remember { mutableStateOf(nextMonth) }

    LaunchedEffect(selectedClassId) {
        selectedClassId?.let { onLoadClassStudents(it) }
    }

    val filteredBooks = remember(books, bookSearch) {
        if (bookSearch.isBlank()) books else books.filter { it.title.contains(bookSearch, true) }
    }

    Column(modifier = Modifier.fillMaxSize().background(AppBackground).navigationBarsPadding()) {
        EditorialSubTopBar(title = "Yangi topshiriq", subtitle = "Mutolaa", onBack = onBack)

        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Topshiriq nomi *") }, singleLine = true, shape = RoundedCornerShape(0.dp), modifier = Modifier.fillMaxWidth())

            Text("KITOBLAR * (${selectedBookIds.size} ta tanlandi)", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted)
            OutlinedTextField(value = bookSearch, onValueChange = { bookSearch = it }, placeholder = { Text("Kitob qidirish...") }, singleLine = true, shape = RoundedCornerShape(0.dp), modifier = Modifier.fillMaxWidth())
            Surface(color = CardBackground, border = BorderStroke(1.dp, BorderLight), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.heightIn(max = 160.dp).verticalScroll(rememberScrollState())) {
                    filteredBooks.forEach { b ->
                        val on = b.id in selectedBookIds
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                if (on) selectedBookIds.remove(b.id) else selectedBookIds.add(b.id)
                            }.padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(checked = on, onCheckedChange = { if (it) selectedBookIds.add(b.id) else selectedBookIds.remove(b.id) })
                            Column {
                                Text(b.title, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                Text(b.author ?: "", fontSize = 11.sp, color = TextMuted)
                            }
                        }
                    }
                }
            }

            Text("KIMLARGA", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                classes.take(5).forEach { (cid, cname) ->
                    FilterChipButton(cname, cid == selectedClassId) { selectedClassId = cid }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChipButton("Butun sinf", wholeClass) { wholeClass = true }
                FilterChipButton("Tanlanganlar", !wholeClass) { wholeClass = false }
            }
            if (!wholeClass) {
                Surface(color = CardBackground, border = BorderStroke(1.dp, BorderLight), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.heightIn(max = 140.dp).verticalScroll(rememberScrollState())) {
                        classStudents.forEach { st ->
                            val on = st.realStudentId in selectedStudentIds
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable {
                                    if (on) selectedStudentIds.remove(st.realStudentId) else selectedStudentIds.add(st.realStudentId)
                                }.padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(checked = on, onCheckedChange = { if (it) selectedStudentIds.add(st.realStudentId) else selectedStudentIds.remove(st.realStudentId) })
                                Text(st.fullName, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = startDate, onValueChange = { startDate = it }, label = { Text("Boshlanish") }, singleLine = true, shape = RoundedCornerShape(0.dp), modifier = Modifier.weight(1f))
                OutlinedTextField(value = endDate, onValueChange = { endDate = it }, label = { Text("Tugash") }, singleLine = true, shape = RoundedCornerShape(0.dp), modifier = Modifier.weight(1f))
            }
        }

        Surface(color = CardBackground, border = BorderStroke(1.dp, BorderLight)) {
            Box(modifier = Modifier.padding(14.dp)) {
                EditorialButton(
                    text = "Topshiriqni yaratish",
                    style = EditorialButtonStyle.CRIMSON,
                    isLoading = isSaving,
                    enabled = title.isNotBlank() && selectedBookIds.isNotEmpty() && selectedClassId != null,
                    onClick = {
                        scope.launch {
                            val stIds = if (wholeClass) {
                                onGetAllClassStudentIds(selectedClassId!!)
                            } else {
                                selectedStudentIds.toList()
                            }
                            if (stIds.isNotEmpty()) {
                                onSubmit(
                                    CreateReadingAssignmentRequest(
                                        title = title.trim(),
                                        startDate = startDate.take(10),
                                        endDate = endDate.take(10),
                                        bookIds = selectedBookIds.toList(),
                                        studentIds = stIds
                                    )
                                )
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReadingMatrixView(
    assignment: ReadingAssignmentDto,
    detail: uz.farzandim.teacher.data.model.ReadingAssignmentDetailDto?,
    isLoading: Boolean,
    isSaving: Boolean,
    onBack: () -> Unit,
    onGradeCell: (bookId: Int, studentId: Int, status: String, gradeValue: String?, () -> Unit) -> Unit
) {
    var editingCell by remember { mutableStateOf<ReadingStudentBookDto?>(null) }

    val books = detail?.books ?: assignment.books.orEmpty()
    val entries = detail?.students.orEmpty()
    val studentRows = remember(entries) {
        entries.groupBy { it.studentId }.map { (sid, list) ->
            Triple(sid, list.first().studentName, list.associateBy { it.bookId })
        }.sortedBy { it.second }
    }

    Column(modifier = Modifier.fillMaxSize().background(AppBackground).navigationBarsPadding()) {
        EditorialSubTopBar(
            title = assignment.title,
            subtitle = "${books.size} ta kitob · ${assignment.endDate.take(10)} gacha",
            onBack = onBack
        )

        // Legend
        Surface(color = CardBackground, border = BorderStroke(1.dp, BorderLight)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("5 Baholangan", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = EmeraldBadge)
                Text("… O'qimoqda", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = AmberBadge)
                Text("– Boshlamagan", fontSize = 11.sp, color = TextMuted)
            }
        }

        if (isLoading && detail == null) {
            SkeletonList(count = 5, modifier = Modifier.padding(16.dp))
        } else if (studentRows.isEmpty() || books.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("Ma'lumot topilmadi", fontSize = 13.sp, color = TextMuted)
            }
        } else {
            val hScroll = rememberScrollState()
            Column(modifier = Modifier.weight(1f).fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(hScroll).background(AppBackground).padding(vertical = 8.dp, horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("O'QUVCHI", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted, modifier = Modifier.width(140.dp))
                    books.forEach { b ->
                        Text(
                            text = b.title,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = OxfordSlate,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(84.dp).padding(horizontal = 4.dp)
                        )
                    }
                }
                HorizontalDivider(color = BorderLight)

                LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth().background(CardBackground)) {
                    items(studentRows, key = { it.first }) { (_, sName, byBook) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(hScroll).padding(vertical = 8.dp, horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(sName, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(140.dp))
                            books.forEach { b ->
                                val cell = byBook[b.id]
                                Box(
                                    modifier = Modifier.width(84.dp).clickable(enabled = cell != null) { editingCell = cell },
                                    contentAlignment = Alignment.Center
                                ) {
                                    val lbl = when {
                                        !cell?.gradeValue.isNullOrBlank() -> cell!!.gradeValue!!
                                        cell?.status == "completed" -> "✓"
                                        cell?.status == "reading" -> "…"
                                        else -> "–"
                                    }
                                    if (!cell?.gradeValue.isNullOrBlank()) {
                                        GradeCircleBadge(value = lbl, size = 30.dp)
                                    } else {
                                        Text(
                                            text = lbl,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = if (cell?.status == "reading") AmberBadge else TextMuted
                                        )
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = BorderSubtle)
                    }
                }
            }
        }
    }

    if (editingCell != null) {
        val target = editingCell!!
        val bookTitle = books.find { it.id == target.bookId }?.title ?: "Kitob"
        var stIdx by remember(target) {
            mutableIntStateOf(
                when (target.status) {
                    "reading" -> 1
                    "completed", "graded" -> 2
                    else -> 0
                }
            )
        }
        var selectedGrade by remember(target) { mutableStateOf(target.gradeValue ?: "") }

        ModalBottomSheet(
            onDismissRequest = { editingCell = null },
            shape = RoundedCornerShape(0.dp),
            containerColor = CardBackground
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp).navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(target.studentName, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(bookTitle, fontSize = 13.sp, color = HarvardCrimson, fontWeight = FontWeight.SemiBold)

                EditorialSegmentedControl(
                    options = listOf("Boshlamagan", "O'qimoqda", "O'qidi"),
                    selectedIndex = stIdx,
                    onSelect = { stIdx = it }
                )

                Text("BAHO", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf("5", "4", "3").forEach { v ->
                        val sel = selectedGrade == v
                        Box(modifier = Modifier.clickable {
                            selectedGrade = if (sel) "" else v
                            if (selectedGrade.isNotBlank()) stIdx = 2
                        }) {
                            GradeCircleBadge(value = v, size = 40.dp, isSelected = sel)
                        }
                    }
                }

                EditorialButton(
                    text = "Saqlash",
                    style = EditorialButtonStyle.CRIMSON,
                    isLoading = isSaving,
                    onClick = {
                        val status = when {
                            selectedGrade.isNotBlank() -> "graded"
                            stIdx == 2 -> "completed"
                            stIdx == 1 -> "reading"
                            else -> "assigned"
                        }
                        onGradeCell(target.bookId, target.studentId, status, selectedGrade) {
                            editingCell = null
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
