package uz.farzandim.parent.ui.screens.menu

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.farzandim.parent.data.model.MealSectionDto
import uz.farzandim.parent.ui.components.MenuCommentBottomSheet
import uz.farzandim.parent.ui.theme.*
import uz.farzandim.parent.ui.viewmodel.ParentViewModel
import uz.farzandim.parent.util.DiaryDateHelper
import java.util.Calendar

private val SHORT_DAYS = listOf("Du", "Se", "Ch", "Pa", "Ju", "Sh")
private val FEEDBACK_TAGS = listOf("Mazali", "Sovuq edi", "Porsiya kam", "Yemadi")

/**
 * Maket `S-Oshxona.dc.html` & `S-Fikr.dc.html`:
 * Oq header + hafta kunlari pilllari (`Se · bugun`), oq taomnoma kartalari,
 * va 5 yulduzli `MenuFeedbackBottomSheet` (`createMenuComment` ga yozadi) hamda avvalgi fikrlar chati.
 */
@Composable
fun MenuScreen(
    viewModel: ParentViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedDate by viewModel.selectedMenuDate.collectAsState()
    val menuSections by viewModel.menuSections.collectAsState()
    val menuNotes by viewModel.menuNotes.collectAsState()
    val isLoading by viewModel.isMenuLoading.collectAsState()
    val comments by viewModel.comments.collectAsState()
    val activeChatMessages by viewModel.activeChatMessages.collectAsState()

    val weekDays = remember {
        DiaryDateHelper.getWeekDays(DiaryDateHelper.getMondayOfDate(Calendar.getInstance()))
    }
    val todayIso = remember { viewModel.todayDateStr }

    var showFeedbackSheet by remember { mutableStateOf(false) }
    var showChatSheet by remember { mutableStateOf(false) }

    val dayCommentsCount = remember(comments, selectedDate) {
        comments.count { it.type == "MENU" && (it.menuDate ?: it.createdAt ?: "").take(10) == selectedDate }
    }

    LaunchedEffect(Unit) {
        viewModel.fetchDailyMenu(selectedDate)
        viewModel.fetchComments()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppBackground)
    ) {
        // White Header + Day Pills (S-Oshxona.dc.html)
        Surface(color = CardBackground, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Orqaga", tint = Color(0xFF374151))
                    }
                    Text(
                        text = "Oshxona menyusi",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    weekDays.forEachIndexed { idx, cal ->
                        val iso = DiaryDateHelper.toIsoDateStr(cal)
                        val isSel = iso == selectedDate
                        val isToday = iso == todayIso
                        val shortName = SHORT_DAYS.getOrElse(idx) { "" }
                        val pillLabel = if (isToday) "$shortName · bugun" else shortName

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (isSel) TextPrimary else ChipNeutralBg,
                            modifier = Modifier
                                .height(36.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { viewModel.selectMenuDate(iso) }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Text(
                                    text = pillLabel,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isSel) Color.White else Color(0xFF374151)
                                )
                            }
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = BorderLight)

        when {
            isLoading && menuSections.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = IndigoPrimary)
                }
            }

            menuSections.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.RestaurantMenu,
                        contentDescription = null,
                        tint = TextHint,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Bu kun uchun menyu kiritilmagan",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Boshqa kunni tanlab ko'ring yoki oshxona ma'lumotini kuting.",
                        fontSize = 13.5.sp,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(menuSections, key = { it.intervalName }) { section ->
                        MealSectionCard(section = section)
                    }

                    if (!menuNotes.isNullOrBlank()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = IndigoContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Izoh: $menuNotes",
                                    fontSize = 13.sp,
                                    color = IndigoDark,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }

                    item {
                        OutlinedButton(
                            onClick = { showFeedbackSheet = true },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, BorderMedium),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = CardBackground,
                                contentColor = TextPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                        ) {
                            Icon(Icons.Outlined.StarOutline, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Taomnoma haqida fikr bildirish",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    if (dayCommentsCount > 0) {
                        item {
                            TextButton(
                                onClick = {
                                    viewModel.loadMenuChat(selectedDate)
                                    showChatSheet = true
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Outlined.ChatBubbleOutline, null, tint = IndigoPrimary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Yozishmalarni ko'rish ($dayCommentsCount)",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = IndigoPrimary
                                )
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(24.dp)) }
                }
            }
        }
    }

    if (showFeedbackSheet) {
        val subtitle = remember(selectedDate, menuSections) {
            val firstDish = menuSections.firstOrNull()?.dishes?.firstOrNull()?.name
            listOfNotNull(selectedDate, firstDish).joinToString(" · ")
        }
        MenuFeedbackBottomSheet(
            subtitle = subtitle,
            onSubmit = { stars, tags, note ->
                val formatted = buildString {
                    append("Baho: $stars/5")
                    if (tags.isNotEmpty()) append(" · ${tags.joinToString(", ")}")
                    if (note.isNotBlank()) append("\n$note")
                }
                viewModel.createMenuComment(selectedDate, formatted)
                showFeedbackSheet = false
            },
            onDismiss = { showFeedbackSheet = false }
        )
    }

    if (showChatSheet) {
        MenuCommentBottomSheet(
            menuDate = selectedDate,
            comments = activeChatMessages,
            onSendComment = { text -> viewModel.createMenuComment(selectedDate, text) },
            onDismiss = {
                showChatSheet = false
                viewModel.clearActiveChat()
            }
        )
    }
}

@Composable
private fun MealSectionCard(section: MealSectionDto) {
    val totalCalories = remember(section.dishes) {
        section.dishes.mapNotNull { it.calories }.sum()
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CardBackground,
        border = BorderStroke(1.dp, BorderLight),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = section.intervalName,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }
            HorizontalDivider(color = BorderLight)

            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                section.dishes.forEach { dish ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = dish.name,
                                fontSize = 14.sp,
                                color = Color(0xFF374151),
                                modifier = Modifier.weight(1f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!dish.weight.isNullOrBlank()) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = dish.weight,
                                    fontSize = 13.sp,
                                    color = TextMuted
                                )
                            }
                        }
                        if (!dish.composition.isNullOrBlank()) {
                            Text(
                                text = dish.composition,
                                fontSize = 12.sp,
                                color = TextMuted
                            )
                        }
                    }
                }
            }

            if (totalCalories > 0) {
                HorizontalDivider(color = DividerSoft)
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "$totalCalories kkal",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF374151),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(ChipNeutralBg)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun MenuFeedbackBottomSheet(
    subtitle: String,
    onSubmit: (stars: Int, tags: Set<String>, note: String) -> Unit,
    onDismiss: () -> Unit
) {
    var stars by remember { mutableStateOf(4) }
    val selectedTags = remember { mutableStateListOf<String>() }
    var note by remember { mutableStateOf("") }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val ratingLabel = when (stars) {
        1 -> "Juda yomon"
        2 -> "Qoniqarsiz"
        3 -> "O'rtacha"
        4 -> "Yaxshi"
        else -> "A'lo"
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CardBackground,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(top = 8.dp, bottom = 28.dp),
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

            Column {
                Text(
                    text = "Taomlar qanday bo'ldi?",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = subtitle,
                    fontSize = 13.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // 5-Star selector
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    (1..5).forEach { n ->
                        val active = n <= stars
                        IconButton(onClick = { stars = n }, modifier = Modifier.size(52.dp)) {
                            Icon(
                                imageVector = if (active) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                contentDescription = "$n yulduz",
                                tint = if (active) Color(0xFFF59E0B) else BorderMedium,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                }
                Text(
                    text = ratingLabel,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = GradeAmberText
                )
            }

            // Sentiment Chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FEEDBACK_TAGS.forEach { tag ->
                    val isOn = tag in selectedTags
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isOn) IndigoContainer else CardBackground,
                        border = BorderStroke(1.dp, if (isOn) IndigoPrimary else BorderMedium),
                        modifier = Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable {
                                if (isOn) selectedTags.remove(tag) else selectedTags.add(tag)
                            }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            Text(
                                text = tag,
                                fontSize = 13.5.sp,
                                fontWeight = if (isOn) FontWeight.Medium else FontWeight.Normal,
                                color = if (isOn) IndigoDark else Color(0xFF374151)
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Izoh (ixtiyoriy)",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF374151)
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    placeholder = { Text("Oshxonaga yozmoqchi bo'lgan fikringiz", color = TextHint) },
                    minLines = 3,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = IndigoPrimary,
                        unfocusedBorderColor = BorderMedium
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Button(
                onClick = { onSubmit(stars, selectedTags.toSet(), note.trim()) },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text("Yuborish", fontSize = 16.sp, fontWeight = FontWeight.Medium, color = Color.White)
            }
        }
    }
}
