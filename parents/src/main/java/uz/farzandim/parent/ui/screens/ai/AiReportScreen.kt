package uz.farzandim.parent.ui.screens.ai

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.farzandim.parent.ui.theme.*
import uz.farzandim.parent.ui.viewmodel.ParentViewModel

/**
 * Maket `S-AiMuqova.dc.html`, `S-AiBolim.dc.html`, `S-AiYoq.dc.html`.
 */
@Composable
fun AiReportScreen(
    viewModel: ParentViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedChild by viewModel.selectedChild.collectAsState()
    val aiReport by viewModel.aiReport.collectAsState()
    val isLoading by viewModel.isAiReportLoading.collectAsState()
    val grades by viewModel.grades.collectAsState()

    LaunchedEffect(selectedChild?.id) {
        selectedChild?.id?.let { viewModel.fetchAiReport(it) }
    }

    val masteryNums = remember(grades) {
        grades.filter { it.gradeType == "MASTERY" || it.gradeType == "DAILY" }
            .mapNotNull { it.numericValue ?: it.value.toDoubleOrNull() }
            .filter { it in 1.0..5.0 }
    }
    val overallAvg = remember(masteryNums) {
        if (masteryNums.isEmpty()) null else masteryNums.average()
    }

    val activeReport = aiReport
    when {
        isLoading && activeReport == null -> {
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .background(AppBackground)
            ) {
                AiTopHeader(onBack = onBack)
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = IndigoPrimary)
                }
            }
        }

        activeReport == null || (activeReport.reportText.isNullOrBlank() && activeReport.summaryJson.isNullOrEmpty()) -> {
            Column(
                modifier = modifier
                    .fillMaxSize()
                    .background(AppBackground)
            ) {
                AiTopHeader(onBack = onBack)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp)
                        .padding(top = 72.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .clip(CircleShape)
                            .background(IndigoContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = IndigoPrimary,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Hisobot hali tayyor emas",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "AI haftalik xulosasi maktab tizimi tomonidan haftaning oxirida shakllantiriladi.",
                        fontSize = 14.sp,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        else -> {
            val fullChildName = listOfNotNull(selectedChild?.firstName, selectedChild?.lastName)
                .filter { it.isNotBlank() }
                .joinToString(" ")
                .ifBlank { selectedChild?.firstName ?: "O'quvchi" }
            AiStoryPager(
                report = activeReport,
                childFirstName = fullChildName,
                overallAvg = overallAvg,
                gradeCount = masteryNums.size,
                onClose = onBack,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun AiTopHeader(onBack: () -> Unit) {
    Surface(color = CardBackground, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Orqaga", tint = Color(0xFF374151))
                }
                Text(
                    text = "AI hisobot",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
            }
            HorizontalDivider(color = BorderLight)
        }
    }
}
