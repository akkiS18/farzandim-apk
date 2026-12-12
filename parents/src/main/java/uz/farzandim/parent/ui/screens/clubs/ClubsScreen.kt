package uz.farzandim.parent.ui.screens.clubs

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.outlined.SportsSoccer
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
import uz.farzandim.parent.data.local.entity.ChildEntity
import uz.farzandim.parent.data.local.entity.ClubEntity
import uz.farzandim.parent.data.model.ClubGradeDto
import uz.farzandim.parent.ui.theme.*
import uz.farzandim.parent.ui.viewmodel.ParentViewModel
import java.util.Locale

/**
 * Maket `S-Togarak.dc.html`, `S-TogAriza.dc.html`, `S-TogTafsil.dc.html`, `S-TogChiqish.dc.html`.
 */
@Composable
fun ClubsScreen(
    viewModel: ParentViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedChild by viewModel.selectedChild.collectAsState()
    val clubs by viewModel.clubs.collectAsState()
    val clubGrades by viewModel.clubGrades.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    var joinSheetClub by remember { mutableStateOf<ClubEntity?>(null) }
    var detailClub by remember { mutableStateOf<ClubEntity?>(null) }
    var leaveDialogClub by remember { mutableStateOf<ClubEntity?>(null) }

    LaunchedEffect(selectedChild?.id) {
        selectedChild?.id?.let { id ->
            viewModel.fetchClubs(id)
            viewModel.fetchClubGrades(id)
        }
    }

    val activeDetail = remember(detailClub, clubs) {
        detailClub?.let { d -> clubs.firstOrNull { it.id == d.id } }
    }

    BackHandler(enabled = activeDetail != null && leaveDialogClub == null) {
        detailClub = null
    }

    if (activeDetail != null) {
        ClubDetailScreen(
            club = activeDetail,
            grades = remember(clubGrades, activeDetail.id) {
                clubGrades.filter { it.clubId == activeDetail.id }.sortedByDescending { it.lessonDate }
            },
            onBack = { detailClub = null },
            onRequestLeave = { leaveDialogClub = activeDetail },
            modifier = modifier
        )
    } else {
        val joinedClubs = remember(clubs) {
            clubs.filter { it.status.equals("APPROVED", ignoreCase = true) }
        }
        val otherClubs = remember(clubs) {
            clubs.filter { !it.status.equals("APPROVED", ignoreCase = true) }
        }

        Column(
            modifier = modifier
                .fillMaxSize()
                .background(AppBackground)
        ) {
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
                            text = "To'garaklar",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    HorizontalDivider(color = BorderLight)
                }
            }

            when {
                isLoading && clubs.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = IndigoPrimary)
                    }
                }

                clubs.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Outlined.SportsSoccer, null, tint = TextHint, modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "To'garaklar ro'yxati bo'sh",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (joinedClubs.isNotEmpty()) {
                            item {
                                val headerName = selectedChild?.firstName?.uppercase() ?: "FARZAND"
                                Text(
                                    text = "$headerName QATNASHADI",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    letterSpacing = 0.6.sp,
                                    color = TextMuted
                                )
                            }
                            items(joinedClubs, key = { "j_${it.id}" }) { club ->
                                ClubCardItem(
                                    club = club,
                                    onCardClick = { detailClub = club },
                                    onApplyClick = {},
                                    onCancelPendingClick = {}
                                )
                            }
                        }

                        if (otherClubs.isNotEmpty()) {
                            item {
                                Text(
                                    text = "QO'SHILISH MUMKIN",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    letterSpacing = 0.6.sp,
                                    color = TextMuted,
                                    modifier = Modifier.padding(top = if (joinedClubs.isNotEmpty()) 8.dp else 0.dp)
                                )
                            }
                            items(otherClubs, key = { "o_${it.id}" }) { club ->
                                ClubCardItem(
                                    club = club,
                                    onCardClick = {
                                        if (!club.status.equals("PENDING", ignoreCase = true)) {
                                            joinSheetClub = club
                                        }
                                    },
                                    onApplyClick = { joinSheetClub = club },
                                    onCancelPendingClick = { leaveDialogClub = club }
                                )
                            }
                        }

                        item { Spacer(modifier = Modifier.height(24.dp)) }
                    }
                }
            }
        }
    }

    joinSheetClub?.let { club ->
        val child = selectedChild
        if (child != null) {
            ClubJoinBottomSheet(
                club = club,
                child = child,
                onSubmit = {
                    viewModel.requestJoinClub(club.id, child.id)
                    joinSheetClub = null
                },
                onDismiss = { joinSheetClub = null }
            )
        }
    }

    leaveDialogClub?.let { club ->
        val child = selectedChild
        if (child != null) {
            ClubLeaveConfirmDialog(
                club = club,
                childFirstName = child.firstName,
                onConfirm = {
                    viewModel.cancelClubRequest(club.id, child.id)
                    leaveDialogClub = null
                    detailClub = null
                },
                onDismiss = { leaveDialogClub = null }
            )
        }
    }
}

@Composable
private fun ClubCardItem(
    club: ClubEntity,
    onCardClick: () -> Unit,
    onApplyClick: () -> Unit,
    onCancelPendingClick: () -> Unit
) {
    val isApproved = club.status.equals("APPROVED", ignoreCase = true)
    val isPending = club.status.equals("PENDING", ignoreCase = true)

    val (iconBg, iconFg) = when {
        isApproved -> TextPrimary to Color.White
        isPending -> GradeAmberBg to GradeAmberText
        else -> GradeMintBg to GradeMintText
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CardBackground,
        border = BorderStroke(1.dp, BorderLight),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onCardClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.SportsSoccer, null, tint = iconFg, modifier = Modifier.size(24.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = club.name,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val meta = listOfNotNull(
                    club.scheduleText?.takeIf { it.isNotBlank() },
                    club.teacherName?.takeIf { it.isNotBlank() }
                ).joinToString(" · ")
                if (meta.isNotEmpty()) {
                    Text(
                        text = meta,
                        fontSize = 12.5.sp,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            when {
                isApproved -> {
                    Text(
                        text = "A'zo",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = GradeMintText,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(GradeMintBg)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                isPending -> {
                    Text(
                        text = "Ko'rib chiqilmoqda",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = WarningOrange,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(WarningOrangeBg)
                            .clickable(onClick = onCancelPendingClick)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                else -> {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = IndigoPrimary,
                        modifier = Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onApplyClick)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            Text("Ariza", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ClubJoinBottomSheet(
    club: ClubEntity,
    child: ChildEntity,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit
) {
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

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(GradeMintBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.SportsSoccer, null, tint = GradeMintText, modifier = Modifier.size(26.dp))
                }
                Column {
                    Text("${club.name}ga ariza", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Text(
                        text = club.teacherName?.let { "Murabbiy: $it" } ?: "Maktab to'garagi",
                        fontSize = 13.sp,
                        color = TextSecondary
                    )
                }
            }

            if (!club.description.isNullOrBlank()) {
                Text(club.description, fontSize = 14.sp, color = TextSecondary)
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CardBackground,
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (!club.scheduleText.isNullOrBlank()) {
                        ClubDetailRow("Jadval", club.scheduleText)
                        HorizontalDivider(color = BorderLight)
                    }
                    val studentLabel = listOfNotNull(child.firstName, child.className).joinToString(", ")
                    ClubDetailRow("O'quvchi", studentLabel)
                }
            }

            Button(
                onClick = onSubmit,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text("Ariza yuborish", fontSize = 16.sp, fontWeight = FontWeight.Medium, color = Color.White)
            }
        }
    }
}

@Composable
private fun ClubDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 14.sp, color = TextMuted)
        Spacer(modifier = Modifier.width(12.dp))
        Text(value, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextPrimary, textAlign = TextAlign.End)
    }
}

@Composable
private fun ClubDetailScreen(
    club: ClubEntity,
    grades: List<ClubGradeDto>,
    onBack: () -> Unit,
    onRequestLeave: () -> Unit,
    modifier: Modifier = Modifier
) {
    val presentCount = remember(grades) {
        grades.count { it.attendance.equals("PRESENT", ignoreCase = true) || it.attendance == "+" }
    }
    val avgScore = remember(grades) {
        val nums = grades.mapNotNull { it.scoreValue?.toDoubleOrNull() }
        if (nums.isEmpty()) "—" else String.format(Locale.US, "%.1f", nums.average())
    }
    val latestFeedback = remember(grades) {
        grades.firstOrNull { !it.feedback.isNullOrBlank() }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppBackground)
    ) {
        // Dark Header (S-TogTafsil.dc.html)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(TextPrimary)
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Orqaga", tint = Color.White)
            }
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.SportsSoccer, null, tint = Color.White, modifier = Modifier.size(28.dp))
                }
                Column {
                    Text(club.name, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    if (!club.teacherName.isNullOrBlank()) {
                        Text("Murabbiy: ${club.teacherName}", fontSize = 13.sp, color = BorderMedium)
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ClubKpiTile(
                        value = if (grades.isEmpty()) "—" else "$presentCount/${grades.size}",
                        label = "Qatnashdi",
                        modifier = Modifier.weight(1f)
                    )
                    ClubKpiTile(
                        value = avgScore,
                        label = "O'rtacha ball",
                        modifier = Modifier.weight(1f)
                    )
                    ClubKpiTile(
                        value = "A'zo",
                        label = "Holat",
                        valueColor = GradeMintText,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (!club.scheduleText.isNullOrBlank() || !club.description.isNullOrBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CardBackground,
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("Ma'lumot", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                            if (!club.scheduleText.isNullOrBlank()) {
                                Text("Jadval: ${club.scheduleText}", fontSize = 13.5.sp, color = TextPrimary)
                            }
                            if (!club.description.isNullOrBlank()) {
                                Text(club.description, fontSize = 13.5.sp, color = TextSecondary)
                            }
                        }
                    }
                }
            }

            if (latestFeedback != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CardBackground,
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("Murabbiy izohi", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                            Text(latestFeedback.feedback.orEmpty(), fontSize = 14.sp, color = TextSecondary)
                            Text(latestFeedback.lessonDate.take(10), fontSize = 12.sp, color = TextMuted)
                        }
                    }
                }
            }

            item {
                TextButton(
                    onClick = onRequestLeave,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("A'zolikdan chiqish", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = DangerRed)
                }
            }
        }
    }
}

@Composable
private fun ClubKpiTile(
    value: String,
    label: String,
    valueColor: Color = TextPrimary,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CardBackground,
        border = BorderStroke(1.dp, BorderLight),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(value, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = valueColor)
            Text(label, fontSize = 12.5.sp, color = TextSecondary)
        }
    }
}

@Composable
private fun ClubLeaveConfirmDialog(
    club: ClubEntity,
    childFirstName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val isPending = club.status.equals("PENDING", ignoreCase = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardBackground,
        shape = RoundedCornerShape(24.dp),
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFDECEC)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, null, tint = DangerRed, modifier = Modifier.size(24.dp))
            }
        },
        title = {
            Text(
                text = if (isPending) "${club.name} arizasini bekor qilasizmi?" else "${club.name}dan chiqasizmi?",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        },
        text = {
            Text(
                text = if (isPending) {
                    "$childFirstName uchun yuborilgan ariza bekor qilinadi."
                } else {
                    "$childFirstName to'garak ro'yxatidan chiqariladi. Qaytish uchun yana ariza berish kerak bo'ladi."
                },
                fontSize = 14.sp,
                color = TextSecondary
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Qolish", color = Color(0xFF374151), fontWeight = FontWeight.Medium)
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
            ) {
                Text("Ha, chiqish", color = Color.White, fontWeight = FontWeight.Medium)
            }
        }
    )
}
