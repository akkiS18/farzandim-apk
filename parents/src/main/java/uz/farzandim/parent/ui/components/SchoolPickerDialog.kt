package uz.farzandim.parent.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.farzandim.parent.data.model.SchoolDto
import uz.farzandim.parent.ui.theme.*

private fun schoolBadgeCode(school: SchoolDto): String {
    val name = school.name.trim()
    val leadingDigits = name.takeWhile { it.isDigit() }
    if (leadingDigits.isNotEmpty()) return leadingDigits.take(3)
    val words = name.split(" ", "-", "_").filter { it.isNotBlank() }
    return when {
        words.size >= 2 -> "${words[0].first().uppercaseChar()}${words[1].first().uppercaseChar()}"
        name.isNotEmpty() -> name.take(2).uppercase()
        else -> "M"
    }
}

/**
 * Maket 1.4 "Maktabni tanlash" (`A-Maktab.dc.html`) va 1.5 "Maktab topilmadi · kod bilan" (`A-MaktabYoq.dc.html`).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SchoolPickerDialog(
    schools: List<SchoolDto>,
    isLoading: Boolean,
    currentSubdomain: String,
    onDismiss: () -> Unit,
    onSelectSchool: (SchoolDto) -> Unit,
    onRefresh: () -> Unit,
    onManualSubdomain: (String) -> Unit,
    onSelectOtherForGames: (() -> Unit)? = null
) {
    var searchQuery by remember { mutableStateOf("") }
    var showManualCodeMode by remember { mutableStateOf(false) }
    var manualSubdomainInput by remember { mutableStateOf(currentSubdomain) }

    val filteredSchools = remember(schools, searchQuery) {
        if (searchQuery.isBlank()) schools
        else schools.filter {
            it.name.contains(searchQuery, ignoreCase = true) ||
                (it.subdomain?.contains(searchQuery, ignoreCase = true) == true)
        }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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
                .fillMaxHeight(0.86f)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(top = 8.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Drag handle
            Box(
                modifier = Modifier
                    .width(36.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(BorderMedium)
                    .align(Alignment.CenterHorizontally)
            )

            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Maktabni tanlang",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(44.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Yopish", tint = TextSecondary)
                }
            }

            // Search bar (height 48dp, bg #F4F5F9, radius 12dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(AppBackground)
                    .then(
                        if (searchQuery.isNotEmpty() || showManualCodeMode) {
                            Modifier.border(2.dp, IndigoPrimary, RoundedCornerShape(12.dp))
                        } else Modifier
                    )
                    .padding(start = 14.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Default.Search, contentDescription = null, tint = TextMuted, modifier = Modifier.size(20.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text("Maktab nomi yoki kodi", fontSize = 15.sp, color = TextMuted)
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = {
                            searchQuery = it
                            if (showManualCodeMode && it.isEmpty()) showManualCodeMode = false
                        },
                        singleLine = true,
                        textStyle = TextStyle(fontSize = 15.sp, color = TextPrimary),
                        cursorBrush = SolidColor(IndigoPrimary),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Tozalash", tint = TextMuted, modifier = Modifier.size(18.dp))
                    }
                } else {
                    IconButton(onClick = onRefresh, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.Refresh, contentDescription = "Yangilash", tint = TextMuted, modifier = Modifier.size(18.dp))
                    }
                }
            }

            if (isLoading && schools.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(color = IndigoPrimary, modifier = Modifier.size(32.dp), strokeWidth = 3.dp)
                        Text("Maktablar yuklanmoqda...", fontSize = 13.sp, color = TextSecondary)
                    }
                }
            } else if (showManualCodeMode || filteredSchools.isEmpty()) {
                // 1.5 Maktab topilmadi · kod bilan
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (filteredSchools.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 20.dp, bottom = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(ChipNeutralBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.SearchOff, null, tint = TextMuted, modifier = Modifier.size(30.dp))
                            }
                            Text(
                                text = if (searchQuery.isBlank()) "Maktablar ro'yxati bo'sh" else "\"$searchQuery\" topilmadi",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Maktabingiz hali ro'yxatda bo'lmasligi mumkin. Maktab kodini kiriting yoki boshqacha yozib ko'ring.",
                                fontSize = 14.sp,
                                color = TextSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.widthIn(max = 300.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = BorderLight)

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Maktab kodi",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF374151)
                        )
                        OutlinedTextField(
                            value = manualSubdomainInput,
                            onValueChange = { manualSubdomainInput = it.lowercase().replace(" ", "") },
                            placeholder = { Text("Masalan: bektemir-3", color = TextHint) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = IndigoPrimary,
                                unfocusedBorderColor = BorderMedium,
                                focusedContainerColor = CardBackground,
                                unfocusedContainerColor = CardBackground
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "Kodni sinf rahbaringiz yoki maktab ma'muriyatidan so'rang.",
                            fontSize = 12.5.sp,
                            color = TextSecondary
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    if (onSelectOtherForGames != null) {
                        OtherSchoolForGamesCard(
                            onClick = {
                                onDismiss()
                                onSelectOtherForGames()
                            }
                        )
                    }

                    if (showManualCodeMode && filteredSchools.isNotEmpty()) {
                        TextButton(
                            onClick = { showManualCodeMode = false },
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text("Ro'yxatga qaytish", color = IndigoPrimary, fontWeight = FontWeight.Medium)
                        }
                    }

                    Button(
                        onClick = {
                            val clean = manualSubdomainInput.trim().lowercase()
                            if (clean.isNotEmpty()) {
                                onManualSubdomain(clean)
                                onDismiss()
                            }
                        },
                        enabled = manualSubdomainInput.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text("Davom etish", fontSize = 16.sp, fontWeight = FontWeight.Medium, color = Color.White)
                    }
                }
            } else {
                Text(
                    text = "MAKTABLAR RO'YXATI",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.6.sp,
                    color = TextMuted
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CardBackground,
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        itemsIndexed(filteredSchools, key = { _, s -> s.id }) { index, school ->
                            val isSelected = school.subdomain.equals(currentSubdomain, ignoreCase = true) ||
                                school.id.equals(currentSubdomain, ignoreCase = true)

                            if (index > 0) {
                                HorizontalDivider(color = BorderLight)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (isSelected) IndigoContainer else Color.Transparent)
                                    .clickable {
                                        onSelectSchool(school)
                                        onDismiss()
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isSelected) IndigoPrimary else ChipNeutralBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = schoolBadgeCode(school),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) Color.White else Color(0xFF374151)
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = school.name,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (!school.subdomain.isNullOrBlank()) {
                                        Text(
                                            text = "${school.subdomain}.farzandim-edu.uz",
                                            fontSize = 12.5.sp,
                                            color = if (isSelected) TextSecondary else TextMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Tanlangan",
                                        tint = IndigoPrimary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (onSelectOtherForGames != null) {
                    OtherSchoolForGamesCard(
                        onClick = {
                            onDismiss()
                            onSelectOtherForGames()
                        }
                    )
                }

                OutlinedButton(
                    onClick = { showManualCodeMode = true },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BorderMedium),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(
                        text = "Ro'yxatda yo'qmi? Maktab kodi bilan kirish",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun OtherSchoolForGamesCard(
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = IndigoContainer,
        border = BorderStroke(1.dp, IndigoBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(IndigoPrimary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.SportsEsports,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Boshqa",
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = "Maktabim ro'yxatda yo'q · faqat o'yinlar",
                    fontSize = 12.5.sp,
                    color = IndigoDark
                )
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = IndigoPrimary,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
