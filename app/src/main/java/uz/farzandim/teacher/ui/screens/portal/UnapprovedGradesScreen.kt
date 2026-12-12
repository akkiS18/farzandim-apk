package uz.farzandim.teacher.ui.screens.portal

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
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
import uz.farzandim.teacher.ui.components.*
import uz.farzandim.teacher.ui.theme.*
import uz.farzandim.teacher.ui.viewmodel.UnapprovedGradesViewModel

@Composable
fun UnapprovedGradesScreen(
    viewModel: UnapprovedGradesViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val grades by viewModel.grades.collectAsState()
    val classes by viewModel.classes.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isApproving by viewModel.isApproving.collectAsState()

    var filterClassId by remember { mutableStateOf<Int?>(null) }
    var filterType by remember { mutableStateOf("ALL") } // ALL | MASTERY | ATTENDANCE | BEHAVIOR
    val selectedIds = remember { mutableStateListOf<Int>() }

    LaunchedEffect(Unit) {
        viewModel.refresh()
        viewModel.toast.collectLatest { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
    }

    val filtered = remember(grades, filterClassId, filterType) {
        grades.filter { g ->
            val clsOk = filterClassId == null || g.classId == filterClassId
            val gt = g.gradeType?.uppercase() ?: "MASTERY"
            val typeOk = when (filterType) {
                "MASTERY" -> gt == "MASTERY" || gt == "DAILY"
                "ATTENDANCE" -> gt == "ATTENDANCE"
                "BEHAVIOR" -> gt == "BEHAVIOR"
                else -> true
            }
            clsOk && typeOk
        }
    }

    val grouped = remember(filtered) {
        filtered.groupBy { "${it.gradeDate.take(10)} · ${it.className ?: ""} · ${it.subjectName ?: ""} · ${it.lessonNumber ?: 1}-soat" }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .navigationBarsPadding()
    ) {
        EditorialSubTopBar(
            title = "Tasdiqlanmagan",
            subtitle = "${filtered.size} ta baho tasdiq kutmoqda",
            onBack = onBack
        )

        // Filter row
        Surface(color = CardBackground, border = BorderStroke(1.dp, BorderLight)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChipButton("Barchasi", filterType == "ALL") { filterType = "ALL" }
                FilterChipButton("Baho", filterType == "MASTERY") { filterType = "MASTERY" }
                FilterChipButton("Davomat", filterType == "ATTENDANCE") { filterType = "ATTENDANCE" }
                FilterChipButton("Xulq", filterType == "BEHAVIOR") { filterType = "BEHAVIOR" }
                classes.forEach { cls ->
                    FilterChipButton(cls.name, filterClassId == cls.id) {
                        filterClassId = if (filterClassId == cls.id) null else cls.id
                    }
                }
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                isLoading && grades.isEmpty() -> SkeletonList(count = 5, modifier = Modifier.padding(16.dp))
                filtered.isEmpty() -> {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldBadge, modifier = Modifier.size(44.dp))
                        Spacer(Modifier.height(10.dp))
                        Text("Barcha baholar tasdiqlangan", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text("Tasdiq kutayotgan baho topilmadi.", fontSize = 13.sp, color = TextMuted)
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        grouped.forEach { (header, groupGrades) ->
                            item(key = "h_$header") {
                                Text(
                                    text = header.uppercase(),
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    color = OxfordSlate,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                            items(groupGrades, key = { it.id }) { g ->
                                val isChecked = g.id in selectedIds
                                val typeLabel = when (g.gradeType?.uppercase()) {
                                    "ATTENDANCE" -> "Davomat"
                                    "BEHAVIOR" -> "Xulq"
                                    else -> if (g.gradeCategory == "QUARTERLY_EXAM") "Choraklik" else "Kundalik"
                                }
                                Surface(
                                    color = if (isChecked) HarvardCrimsonLight else CardBackground,
                                    border = BorderStroke(1.dp, if (isChecked) HarvardCrimson else BorderLight),
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        if (isChecked) selectedIds.remove(g.id) else selectedIds.add(g.id)
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Checkbox(
                                            checked = isChecked,
                                            onCheckedChange = {
                                                if (it) selectedIds.add(g.id) else selectedIds.remove(g.id)
                                            },
                                            colors = CheckboxDefaults.colors(checkedColor = OxfordSlate)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(g.studentName ?: "O'quvchi #${g.studentId}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextPrimary)
                                            Text(typeLabel, fontSize = 11.sp, color = TextMuted)
                                        }
                                        GradeCircleBadge(value = g.value, size = 34.dp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (filtered.isNotEmpty()) {
            Surface(color = CardBackground, border = BorderStroke(1.dp, BorderLight)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EditorialButton(
                        text = if (selectedIds.size == filtered.size) "Bekor" else "Hammasi (${filtered.size})",
                        style = EditorialButtonStyle.OUTLINE,
                        compact = true,
                        onClick = {
                            if (selectedIds.size == filtered.size) selectedIds.clear()
                            else {
                                selectedIds.clear()
                                selectedIds.addAll(filtered.map { it.id })
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    EditorialButton(
                        text = "Tasdiqlash (${selectedIds.size})",
                        style = EditorialButtonStyle.CRIMSON,
                        compact = true,
                        isLoading = isApproving,
                        enabled = selectedIds.isNotEmpty(),
                        onClick = {
                            viewModel.approveSelected(selectedIds.toList()) {
                                selectedIds.clear()
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
internal fun FilterChipButton(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        color = if (selected) OxfordSlate else CardBackground,
        border = BorderStroke(1.dp, if (selected) OxfordSlate else BorderLight),
        modifier = Modifier.height(34.dp).clickable { onClick() }
    ) {
        Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) Color.White else TextSecondary
            )
        }
    }
}
