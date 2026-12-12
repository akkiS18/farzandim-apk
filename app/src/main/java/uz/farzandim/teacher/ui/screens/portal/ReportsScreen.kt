package uz.farzandim.teacher.ui.screens.portal

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.collectLatest
import uz.farzandim.teacher.ui.components.*
import uz.farzandim.teacher.ui.theme.*
import uz.farzandim.teacher.ui.viewmodel.ReportsViewModel
import uz.farzandim.teacher.util.ExcelFileSaver
import uz.farzandim.teacher.util.SavedExcelFile
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    viewModel: ReportsViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val classes by viewModel.classes.collectAsState()
    val allSubjects by viewModel.subjects.collectAsState()
    val classSubjects by viewModel.classSubjects.collectAsState()
    val userRole by viewModel.userRole.collectAsState()
    val selectedClassId by viewModel.selectedClassId.collectAsState()
    val isDownloadingJournal by viewModel.isDownloadingJournal.collectAsState()
    val isDownloadingPassport by viewModel.isDownloadingPassport.collectAsState()

    val sdf = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val today = remember { sdf.format(Date()) }
    val weekAgo = remember {
        val c = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -7) }
        sdf.format(c.time)
    }
    val monthStart = remember {
        val c = Calendar.getInstance().apply { set(Calendar.DAY_OF_MONTH, 1) }
        sdf.format(c.time)
    }
    val quarterStart = remember {
        val c = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -60) }
        sdf.format(c.time)
    }

    var startDate by remember { mutableStateOf(monthStart) }
    var endDate by remember { mutableStateOf(today) }
    val selectedSubjectIds = remember { mutableStateListOf<Int>() }
    var savedFileSheet by remember { mutableStateOf<SavedExcelFile?>(null) }

    val availableSubjects = remember(classSubjects, allSubjects) {
        if (classSubjects.isNotEmpty()) classSubjects.map { it.id to it.name }
        else allSubjects.map { it.id to it.name }
    }

    LaunchedEffect(availableSubjects) {
        if (selectedSubjectIds.isEmpty() && availableSubjects.isNotEmpty()) {
            selectedSubjectIds.addAll(availableSubjects.map { it.first })
        }
    }

    LaunchedEffect(Unit) {
        viewModel.toast.collectLatest { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
    }

    val selectedClass = classes.find { it.id == selectedClassId }
    val mainTeacherClasses = remember(classes, userRole) {
        if (userRole.equals("ADMIN", ignoreCase = true)) classes
        else classes.filter { it.isMainTeacher }
    }
    var passportClassId by remember(mainTeacherClasses) {
        mutableStateOf(mainTeacherClasses.firstOrNull()?.id)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .navigationBarsPadding()
    ) {
        EditorialSubTopBar(
            title = "Hisobotlar",
            subtitle = "Excel (.xlsx) formatda yuklab olish",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Card 1: Multi-subject Journal Excel Export (17-1)
            Surface(
                shape = ShapeLg,
                color = CardBackground,
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier.size(38.dp).clip(CircleShape).background(HarvardCrimsonLight),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.TableChart, contentDescription = null, tint = HarvardCrimson, modifier = Modifier.size(20.dp))
                        }
                        Column {
                            Text("Sinf jurnali (Excel)", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = TextPrimary)
                            Text("Bir nechta fan va sanalar kesimida baholar", fontSize = 12.sp, color = TextMuted)
                        }
                    }

                    Text("SINF", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        classes.forEach { cls ->
                            FilterChipButton(cls.name, cls.id == selectedClassId) {
                                viewModel.selectClass(cls.id)
                                selectedSubjectIds.clear()
                            }
                        }
                    }

                    Text("DAVR", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChipButton("Shu hafta", startDate == weekAgo && endDate == today) {
                            startDate = weekAgo; endDate = today
                        }
                        FilterChipButton("Shu oy", startDate == monthStart && endDate == today) {
                            startDate = monthStart; endDate = today
                        }
                        FilterChipButton("Chorak", startDate == quarterStart && endDate == today) {
                            startDate = quarterStart; endDate = today
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = startDate,
                            onValueChange = { startDate = it },
                            label = { Text("Boshlanish") },
                            singleLine = true,
                            shape = ShapeMd,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = endDate,
                            onValueChange = { endDate = it },
                            label = { Text("Tugash") },
                            singleLine = true,
                            shape = ShapeMd,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "FANLAR (${selectedSubjectIds.size}/${availableSubjects.size})",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextMuted
                        )
                        val allSelected = availableSubjects.isNotEmpty() && selectedSubjectIds.size == availableSubjects.size
                        Text(
                            text = if (allSelected) "Bekor qilish" else "Barchasi",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = HarvardCrimson,
                            modifier = Modifier.clickable {
                                selectedSubjectIds.clear()
                                if (!allSelected) selectedSubjectIds.addAll(availableSubjects.map { it.first })
                            }
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        availableSubjects.forEach { (sid, sname) ->
                            val on = sid in selectedSubjectIds
                            FilterChipButton(sname, on) {
                                if (on) selectedSubjectIds.remove(sid) else selectedSubjectIds.add(sid)
                            }
                        }
                    }

                    EditorialButton(
                        text = "Excel yuklab olish (.xlsx)",
                        style = EditorialButtonStyle.CRIMSON,
                        enabled = selectedClassId != null && selectedSubjectIds.isNotEmpty(),
                        isLoading = isDownloadingJournal,
                        onClick = {
                            val cid = selectedClassId ?: return@EditorialButton
                            viewModel.exportJournal(
                                classId = cid,
                                className = selectedClass?.name ?: "$cid",
                                subjectIds = selectedSubjectIds.toList(),
                                startDate = startDate.trim(),
                                endDate = endDate.trim()
                            ) { payload ->
                                ExcelFileSaver.saveXlsx(context, payload.fileName, payload.bytes).fold(
                                    onSuccess = { saved -> savedFileSheet = saved },
                                    onFailure = { Toast.makeText(context, it.message ?: "Saqlab bo'lmadi", Toast.LENGTH_SHORT).show() }
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Card 2: Social Passport Export (Main Teacher / Admin)
            if (mainTeacherClasses.isNotEmpty()) {
                val passportClass = mainTeacherClasses.find { it.id == passportClassId } ?: mainTeacherClasses.first()
                Surface(
                    shape = ShapeLg,
                    color = CardBackground,
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier.size(38.dp).clip(CircleShape).background(OxfordSlateLight),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Description, contentDescription = null, tint = OxfordSlate, modifier = Modifier.size(20.dp))
                            }
                            Column {
                                Text("Ijtimoiy pasport", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = TextPrimary)
                                Text("Sinf o'quvchilari va vasiylari to'liq jadvali", fontSize = 12.sp, color = TextMuted)
                            }
                        }

                        if (mainTeacherClasses.size > 1) {
                            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                mainTeacherClasses.forEach { cls ->
                                    FilterChipButton(cls.name, cls.id == passportClass.id) {
                                        passportClassId = cls.id
                                    }
                                }
                            }
                        }

                        EditorialButton(
                            text = "${passportClass.name} · Ijtimoiy pasport (.xlsx)",
                            style = EditorialButtonStyle.OXFORD,
                            isLoading = isDownloadingPassport,
                            onClick = {
                                viewModel.exportSocialPassport(passportClass.id, passportClass.name) { payload ->
                                    ExcelFileSaver.saveXlsx(context, payload.fileName, payload.bytes).fold(
                                        onSuccess = { saved -> savedFileSheet = saved },
                                        onFailure = { Toast.makeText(context, it.message ?: "Saqlab bo'lmadi", Toast.LENGTH_SHORT).show() }
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }

    if (savedFileSheet != null) {
        val saved = savedFileSheet!!
        val sizeKb = ((saved.sizeBytes + 1023) / 1024).coerceAtLeast(1)
        ModalBottomSheet(
            onDismissRequest = { savedFileSheet = null },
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
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        modifier = Modifier.size(44.dp).clip(CircleShape).background(EmeraldBadgeBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = EmeraldBadge, modifier = Modifier.size(24.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("FAYL SAQLANDI", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = EmeraldBadge)
                        Text(saved.fileName, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextPrimary)
                        Text("$sizeKb KB · ${saved.locationLabel}", fontSize = 12.sp, color = TextMuted)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    EditorialButton(
                        text = "Ulashish",
                        style = EditorialButtonStyle.OUTLINE,
                        onClick = { ExcelFileSaver.shareExcelFile(context, saved.uri, saved.fileName) },
                        modifier = Modifier.weight(1f)
                    )
                    EditorialButton(
                        text = "Ochish",
                        style = EditorialButtonStyle.CRIMSON,
                        onClick = { ExcelFileSaver.openExcelFile(context, saved.uri) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
