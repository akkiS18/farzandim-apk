package uz.farzandim.teacher.ui.screens.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.farzandim.teacher.R
import uz.farzandim.teacher.data.model.SchoolDto
import uz.farzandim.teacher.ui.components.EditorialButton
import uz.farzandim.teacher.ui.components.EditorialButtonStyle
import uz.farzandim.teacher.ui.components.SkeletonList
import uz.farzandim.teacher.ui.theme.*

@Composable
fun SchoolPickerScreen(
    schools: List<SchoolDto>,
    recentSchoolIds: List<String>,
    selectedSchoolId: String?,
    currentSubdomain: String,
    isLoading: Boolean,
    onRefresh: () -> Unit,
    onSelectSchool: (SchoolDto) -> Unit,
    onManualSubdomain: (String) -> Unit,
    onContinue: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var showManualInput by remember { mutableStateOf(false) }
    var manualSub by remember { mutableStateOf(currentSubdomain) }

    val filtered = remember(schools, searchQuery) {
        if (searchQuery.isBlank()) schools
        else schools.filter {
            it.name.contains(searchQuery, ignoreCase = true) ||
                (it.subdomain?.contains(searchQuery, ignoreCase = true) == true)
        }
    }

    val recentSchools = remember(filtered, recentSchoolIds) {
        recentSchoolIds.mapNotNull { rid -> filtered.find { it.id == rid } }
    }
    val otherSchools = remember(filtered, recentSchools) {
        val recentSet = recentSchools.map { it.id }.toSet()
        filtered.filterNot { it.id in recentSet }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Header
        Surface(
            color = CardBackground,
            border = BorderStroke(1.dp, BorderLight),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_logo),
                        contentDescription = "Farzandim",
                        modifier = Modifier.size(32.dp)
                    )
                    Column {
                        Text(
                            text = "FARZANDIM",
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = HarvardCrimson
                        )
                        Text(
                            text = "O'QITUVCHI ILOVASI · 1-QADAM / 2 DAN",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 0.8.sp,
                            color = TextMuted
                        )
                    }
                }
                Text(
                    text = "Maktabingizni tanlang",
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    color = TextPrimary
                )
                Text(
                    text = "Ma'lumotlaringiz faqat shu maktab bazasida saqlanadi.",
                    fontSize = 13.sp,
                    color = TextSecondary
                )

                // Search bar (0dp)
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Maktab nomi yoki raqami", fontSize = 14.sp, color = TextMuted) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextMuted) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Tozalash", tint = TextMuted)
                            }
                        } else {
                            IconButton(onClick = onRefresh) {
                                Icon(Icons.Default.Refresh, contentDescription = "Yangilash", tint = TextMuted)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(0.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = OxfordSlate,
                        unfocusedBorderColor = BorderMedium,
                        focusedContainerColor = CardBackground,
                        unfocusedContainerColor = CardBackground
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Schools List
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                isLoading && schools.isEmpty() -> {
                    SkeletonList(count = 5, modifier = Modifier.padding(16.dp))
                }
                filtered.isEmpty() -> {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Default.School, contentDescription = null, tint = TextMuted, modifier = Modifier.size(40.dp))
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = if (searchQuery.isBlank()) "Maktablar ro'yxati yuklanmadi" else "'$searchQuery' topilmadi",
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Spacer(Modifier.height(8.dp))
                        EditorialButton(
                            text = "Qayta yuklash",
                            style = EditorialButtonStyle.OUTLINE,
                            compact = true,
                            onClick = onRefresh
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (recentSchools.isNotEmpty()) {
                            item {
                                Text(
                                    text = "YAQINDA ISHLATILGAN",
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    letterSpacing = 1.sp,
                                    color = TextMuted,
                                    modifier = Modifier.padding(bottom = 2.dp)
                                )
                            }
                            items(recentSchools, key = { "rec_${it.id}" }) { school ->
                                SchoolRowItem(
                                    school = school,
                                    isSelected = isSchoolMatched(school, selectedSchoolId, currentSubdomain),
                                    onClick = { onSelectSchool(school) }
                                )
                            }
                            item { Spacer(Modifier.height(6.dp)) }
                        }

                        if (otherSchools.isNotEmpty()) {
                            item {
                                Text(
                                    text = "BARCHA MAKTABLAR",
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    letterSpacing = 1.sp,
                                    color = TextMuted,
                                    modifier = Modifier.padding(bottom = 2.dp)
                                )
                            }
                            items(otherSchools, key = { it.id }) { school ->
                                SchoolRowItem(
                                    school = school,
                                    isSelected = isSchoolMatched(school, selectedSchoolId, currentSubdomain),
                                    onClick = { onSelectSchool(school) }
                                )
                            }
                        }

                        item {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Maktabingiz ro'yxatda yo'qmi? Maktab ma'muriga murojaat qiling.",
                                fontSize = 12.sp,
                                color = TextMuted
                            )
                            TextButton(
                                onClick = { showManualInput = !showManualInput },
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text(
                                    text = if (showManualInput) "Qo'lda kiritishni yopish" else "Subdomenni qo'lda kiritish →",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = HarvardCrimson
                                )
                            }
                            if (showManualInput) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = manualSub,
                                        onValueChange = { manualSub = it.lowercase().replace(" ", "") },
                                        placeholder = { Text("test_school") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(0.dp),
                                        modifier = Modifier.weight(1f)
                                    )
                                    EditorialButton(
                                        text = "Tanlash",
                                        style = EditorialButtonStyle.OXFORD,
                                        onClick = {
                                            val clean = manualSub.trim().lowercase()
                                            if (clean.isNotEmpty()) {
                                                onManualSubdomain(clean)
                                                onContinue()
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom CTA
        Surface(
            color = CardBackground,
            border = BorderStroke(1.dp, BorderLight),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(modifier = Modifier.padding(16.dp)) {
                EditorialButton(
                    text = "Davom etish",
                    style = EditorialButtonStyle.CRIMSON,
                    enabled = schools.isEmpty() || selectedSchoolId != null || currentSubdomain.isNotBlank(),
                    onClick = onContinue,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

private fun isSchoolMatched(school: SchoolDto, selectedSchoolId: String?, currentSubdomain: String): Boolean {
    return (selectedSchoolId != null && school.id == selectedSchoolId) ||
        (!school.subdomain.isNullOrBlank() && school.subdomain.equals(currentSubdomain, ignoreCase = true))
}

@Composable
private fun SchoolRowItem(
    school: SchoolDto,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val badgeText = remember(school.name) {
        val nums = Regex("\\d+").find(school.name)?.value
        nums?.take(3) ?: school.name.trim().split(" ").filter { it.isNotBlank() }.take(2).mapNotNull { it.firstOrNull()?.uppercaseChar() }.joinToString("").ifEmpty { "M" }
    }

    Surface(
        color = if (isSelected) HarvardCrimsonLight else CardBackground,
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) HarvardCrimson else BorderLight),
        shape = RoundedCornerShape(0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(if (isSelected) HarvardCrimson else OxfordSlateLight),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = badgeText,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = if (isSelected) Color.White else OxfordSlate
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = school.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!school.subdomain.isNullOrBlank()) {
                    Text(
                        text = "${school.subdomain}.farzandim-edu.uz",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = TextMuted
                    )
                }
            }

            if (isSelected) {
                Icon(Icons.Default.Check, contentDescription = "Tanlangan", tint = HarvardCrimson)
            }
        }
    }
}
