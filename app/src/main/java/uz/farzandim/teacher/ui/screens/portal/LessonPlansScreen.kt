package uz.farzandim.teacher.ui.screens.portal

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.collectLatest
import uz.farzandim.teacher.ui.components.*
import uz.farzandim.teacher.ui.theme.*
import uz.farzandim.teacher.ui.viewmodel.LessonPlanViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LessonPlansScreen(
    viewModel: LessonPlanViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    val classes by viewModel.classes.collectAsState()
    val selectedClassId by viewModel.selectedClassId.collectAsState()
    val presets by viewModel.presets.collectAsState()
    val selectedPreset by viewModel.selectedPreset.collectAsState()
    val classSubjects by viewModel.classSubjects.collectAsState()
    val selectedSubject by viewModel.selectedSubject.collectAsState()
    val slots by viewModel.slots.collectAsState()
    val hasChanges by viewModel.hasChanges.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isSaving by viewModel.isSaving.collectAsState()

    var activeRowIdx by remember { mutableIntStateOf(0) }
    var showPasteSheet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.toast.collectLatest { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
    }

    BackHandler(enabled = selectedSubject != null) {
        viewModel.closeSubject()
    }

    val curClassName = classes.find { it.id == selectedClassId }?.name ?: ""

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .navigationBarsPadding()
    ) {
        if (selectedSubject == null) {
            EditorialSubTopBar(
                title = "Ish rejasi",
                subtitle = "Mavzular rejasini tuzish",
                onBack = onBack
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Text("1 · SINF", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(classes, key = { it.id }) { cls ->
                            val on = cls.id == selectedClassId
                            Surface(
                                shape = ShapePill,
                                color = if (on) OxfordSlate else CardBackground,
                                border = BorderStroke(1.dp, if (on) OxfordSlate else BorderLight),
                                modifier = Modifier.height(38.dp).clickable { viewModel.selectClass(cls.id) }
                            ) {
                                Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                                    Text(cls.name, fontWeight = FontWeight.Bold, color = if (on) Color.White else TextPrimary)
                                }
                            }
                        }
                    }
                }

                item {
                    Text("2 · CHORAKNI TANLANG", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                    Spacer(Modifier.height(6.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        presets.forEach { preset ->
                            val on = selectedPreset?.id == preset.id
                            Surface(
                                shape = ShapeMd,
                                color = if (on) HarvardCrimsonLight else CardBackground,
                                border = BorderStroke(1.dp, if (on) HarvardCrimson else BorderLight),
                                modifier = Modifier.fillMaxWidth().clickable { viewModel.selectPreset(preset) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(preset.name, fontWeight = FontWeight.Bold, color = if (on) HarvardCrimson else TextPrimary)
                                    Text("${preset.startDate.take(10)} – ${preset.endDate.take(10)}", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = TextMuted)
                                }
                            }
                        }
                    }
                }

                item {
                    Text("3 · FANNI TANLANG", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                    Spacer(Modifier.height(6.dp))
                    if (isLoading && classSubjects.isEmpty()) {
                        SkeletonList(count = 3)
                    } else if (classSubjects.isEmpty()) {
                        Text("Ushbu sinfda fanlar topilmadi", fontSize = 13.sp, color = TextMuted)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            classSubjects.forEach { subj ->
                                val total = subj.totalSlots.coerceAtLeast(0)
                                val filled = subj.filledCount.coerceAtLeast(0)
                                val progress = if (total > 0) (filled.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
                                val isComplete = total > 0 && filled >= total
                                Surface(
                                    shape = ShapeLg,
                                    color = CardBackground,
                                    border = BorderStroke(1.dp, BorderLight),
                                    modifier = Modifier.fillMaxWidth().clickable { viewModel.openSubject(subj) }
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = subj.name,
                                                fontFamily = FontFamily.Serif,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 16.sp,
                                                color = TextPrimary,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                if (total > 0) {
                                                    EditorialTag(
                                                        text = "$filled/$total",
                                                        fg = if (isComplete) EmeraldBadge else OxfordSlate,
                                                        bg = if (isComplete) EmeraldBadgeBg else OxfordSlateLight,
                                                        border = if (isComplete) EmeraldBadgeBorder else BorderLight
                                                    )
                                                } else if (filled > 0) {
                                                    EditorialTag(
                                                        text = "$filled mavzu",
                                                        fg = OxfordSlate,
                                                        bg = OxfordSlateLight,
                                                        border = BorderLight
                                                    )
                                                }
                                                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TextMuted)
                                            }
                                        }
                                        if (total > 0) {
                                            LinearProgressIndicator(
                                                progress = { progress },
                                                modifier = Modifier.fillMaxWidth().height(5.dp),
                                                color = if (isComplete) EmeraldBadge else OxfordSlate,
                                                trackColor = OxfordSlateLight
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "Dars kunlari va soatlari sinf dars jadvalidan avtomatik hisoblanadi.",
                        fontSize = 12.sp,
                        color = TextMuted
                    )
                }
            }
        } else {
            // 06-2: Mavzular ro'yxati
            val filledCount = slots.count { it.topicName.isNotBlank() }
            EditorialSubTopBar(
                title = "${selectedSubject?.name} · $curClassName",
                subtitle = "${selectedPreset?.name ?: ""} · ${slots.size} dars · $filledCount ta mavzu",
                onBack = { viewModel.closeSubject() },
                actions = {
                    IconButton(onClick = { showPasteSheet = true }, enabled = slots.isNotEmpty()) {
                        Icon(Icons.Default.ContentPaste, contentDescription = "Excel/Word'dan joylash", tint = HarvardCrimson)
                    }
                }
            )

            // Quick Edit Bar for selected row
            val activeSlot = slots.getOrNull(activeRowIdx)
            if (activeSlot != null) {
                Surface(
                    color = OxfordSlateLight,
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "TEZKOR TAHRIRLASH · ${activeRowIdx + 1}-DARS (${activeSlot.displayDate.ifBlank { activeSlot.date.take(10) }} · ${activeSlot.dayLetter} · ${activeSlot.lessonNumber}-soat)",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = OxfordSlate
                        )
                        OutlinedTextField(
                            value = activeSlot.topicName,
                            onValueChange = { viewModel.updateSlotTopic(activeRowIdx, it) },
                            placeholder = { Text("Dars mavzusini kiriting...") },
                            singleLine = true,
                            shape = RoundedCornerShape(0.dp),
                            colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = CardBackground, unfocusedContainerColor = CardBackground),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = activeSlot.homework ?: "",
                            onValueChange = { viewModel.updateSlotHomework(activeRowIdx, it) },
                            placeholder = { Text("Uyga vazifa (ixtiyoriy)") },
                            singleLine = true,
                            shape = RoundedCornerShape(0.dp),
                            colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = CardBackground, unfocusedContainerColor = CardBackground),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            if (isLoading) {
                SkeletonList(count = 5, modifier = Modifier.padding(16.dp))
            } else if (slots.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Tanlangan davrda ushbu fan uchun dars jadvali topilmadi.",
                        fontSize = 13.sp,
                        color = TextMuted
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(bottom = 12.dp)
                ) {
                    itemsIndexed(slots, key = { i, s -> "${i}_${s.id}" }) { idx, slot ->
                        val isActive = idx == activeRowIdx
                        Surface(
                            color = if (isActive) HarvardCrimsonLight else CardBackground,
                            border = BorderStroke(1.dp, if (isActive) CrimsonBorder else BorderSubtle),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { activeRowIdx = idx }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "${idx + 1}",
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = if (isActive) HarvardCrimson else TextMuted,
                                    modifier = Modifier.width(24.dp)
                                )
                                Column(modifier = Modifier.width(72.dp)) {
                                    Text(slot.displayDate.ifBlank { slot.date.take(10) }, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                    Text("${slot.dayLetter} · ${slot.lessonNumber}-s", fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = TextMuted)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = slot.topicName.ifBlank { "Mavzu kiritilmagan" },
                                        fontSize = 13.sp,
                                        fontWeight = if (slot.topicName.isBlank()) FontWeight.Normal else FontWeight.SemiBold,
                                        color = if (slot.topicName.isBlank()) TextMuted else TextPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (!slot.homework.isNullOrBlank()) {
                                        Text(
                                            text = slot.homework,
                                            fontSize = 11.sp,
                                            color = BlueBadge,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                // Insert (+) & Merge actions
                                Row {
                                    IconButton(onClick = { viewModel.insertBlankAt(idx) }, modifier = Modifier.size(30.dp)) {
                                        Icon(Icons.Default.Add, contentDescription = "Bo'sh qator kiritish", tint = OxfordSlate, modifier = Modifier.size(16.dp))
                                    }
                                    if (idx < slots.lastIndex) {
                                        IconButton(onClick = { viewModel.mergeWithNext(idx) }, modifier = Modifier.size(30.dp)) {
                                            Icon(Icons.Default.MergeType, contentDescription = "Keyingisi bilan birlashtirish", tint = TextMuted, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Save Bar
            Surface(color = CardBackground, border = BorderStroke(1.dp, BorderLight)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = if (hasChanges) "Saqlanmagan o'zgarishlar bor" else "Barcha o'zgarishlar saqlangan",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (hasChanges) AmberBadge else TextMuted
                        )
                        Text("Bitta tranzaksiyada saqlanadi", fontSize = 11.sp, color = TextMuted)
                    }
                    EditorialButton(
                        text = "Saqlash",
                        style = EditorialButtonStyle.CRIMSON,
                        compact = true,
                        isLoading = isSaving,
                        onClick = { viewModel.saveAll() }
                    )
                }
            }

            // 06-3: Excel Copy-Paste Sheet
            if (showPasteSheet && slots.isNotEmpty()) {
                var pasteText by remember { mutableStateOf("") }
                var targetColIdx by remember { mutableIntStateOf(0) } // 0 = Mavzular, 1 = Uyga vazifa
                var startIdx by remember(activeRowIdx) { mutableIntStateOf(activeRowIdx.coerceIn(0, slots.lastIndex)) }

                val lines = remember(pasteText) {
                    pasteText.lines().map { it.trim() }.filter { it.isNotBlank() }
                }

                ModalBottomSheet(
                    onDismissRequest = { showPasteSheet = false },
                    shape = RoundedCornerShape(0.dp),
                    containerColor = CardBackground
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp).navigationBarsPadding(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Ro'yxatni joylash (Excel / Word)", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        EditorialSegmentedControl(
                            options = listOf("Mavzular", "Uyga vazifalar"),
                            selectedIndex = targetColIdx,
                            onSelect = { targetColIdx = it }
                        )
                        Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text("Boshlash: ${startIdx + 1}-dars (${slots.getOrNull(startIdx)?.displayDate ?: ""})", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = OxfordSlate)
                            TextButton(onClick = {
                                clipboard.getText()?.text?.let { pasteText = it }
                            }) {
                                Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp), tint = HarvardCrimson)
                                Spacer(Modifier.width(4.dp))
                                Text("Buferdan joylash", color = HarvardCrimson, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                        OutlinedTextField(
                            value = pasteText,
                            onValueChange = { pasteText = it },
                            placeholder = { Text("Har bir qator — bitta dars...") },
                            minLines = 4,
                            maxLines = 6,
                            shape = RoundedCornerShape(0.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (lines.isNotEmpty()) {
                            Text("OLDINDAN KO'RISH (${lines.size} QATOR)", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                            LazyColumn(modifier = Modifier.heightIn(max = 120.dp)) {
                                itemsIndexed(lines.take(6)) { offset, line ->
                                    val slotIdx = startIdx + offset
                                    if (slotIdx < slots.size) {
                                        Text("${slots[slotIdx].displayDate} → $line", fontSize = 12.sp, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            EditorialButton(text = "Bekor", style = EditorialButtonStyle.OUTLINE, onClick = { showPasteSheet = false }, modifier = Modifier.weight(1f))
                            EditorialButton(
                                text = "${lines.size} ta joylash",
                                style = EditorialButtonStyle.CRIMSON,
                                enabled = lines.isNotEmpty(),
                                onClick = {
                                    viewModel.pasteLines(startIdx, lines, if (targetColIdx == 1) "HOMEWORK" else "TOPIC")
                                    showPasteSheet = false
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}
