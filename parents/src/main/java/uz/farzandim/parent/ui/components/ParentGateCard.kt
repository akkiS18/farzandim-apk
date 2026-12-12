package uz.farzandim.parent.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.farzandim.parent.data.model.ParentGateAttendanceResponse
import uz.farzandim.parent.data.model.ParentGateDayDto
import uz.farzandim.parent.ui.theme.*

enum class GateStatusKind {
    INSIDE, LEFT, ARRIVED, ABSENT_OR_NOT_YET
}

data class GateStatusSummary(
    val kind: GateStatusKind,
    val label: String
)

fun resolveGateStatusLabel(today: ParentGateDayDto?): GateStatusSummary = when {
    today == null || today.incomingTime.isNullOrBlank() ->
        GateStatusSummary(GateStatusKind.ABSENT_OR_NOT_YET, "Hali kelmadi")
    today.isInside ->
        GateStatusSummary(GateStatusKind.INSIDE, "Maktabda")
    !today.outgoingTime.isNullOrBlank() ->
        GateStatusSummary(GateStatusKind.LEFT, "Chiqib ketdi")
    else ->
        GateStatusSummary(GateStatusKind.ARRIVED, "Keldi")
}

@Composable
fun ParentGateCard(
    gate: ParentGateAttendanceResponse,
    childName: String,
    onOpenHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val today = gate.today
    val status = resolveGateStatusLabel(today)

    val (pillBg, pillFg, pillBorder) = when (status.kind) {
        GateStatusKind.INSIDE, GateStatusKind.ARRIVED -> Triple(GradeMintBg, GradeMint, GradeMintBorder)
        GateStatusKind.LEFT -> Triple(IndigoContainer, IndigoPrimary, IndigoBorder)
        GateStatusKind.ABSENT_OR_NOT_YET -> Triple(ChipNeutralBg, TextMuted, BorderLight)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CardBackground,
        border = BorderStroke(1.dp, BorderLight),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onOpenHistory() }
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(IndigoContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Sensors,
                        contentDescription = null,
                        tint = IndigoPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Maktabga kirish-chiqish",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "Turniket · $childName",
                        fontSize = 11.sp,
                        color = TextMuted
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = pillBg,
                    border = BorderStroke(1.dp, pillBorder)
                ) {
                    Text(
                        text = status.label,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = pillFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GateTimeTile(
                    title = "Kirish",
                    time = today?.incomingTime ?: "—",
                    icon = Icons.Default.Login,
                    accentColor = GradeMint,
                    modifier = Modifier.weight(1f)
                )
                GateTimeTile(
                    title = "Chiqish",
                    time = today?.outgoingTime ?: "—",
                    icon = Icons.Default.Logout,
                    accentColor = IndigoPrimary,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if ((today?.lateMinutes ?: 0) > 0) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = AttLateBg,
                        border = BorderStroke(1.dp, AttLateBorder)
                    ) {
                        Text(
                            text = "${today!!.lateMinutes} daq kechikdi",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AttLateText,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Tarix (${gate.history.size})",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = IndigoPrimary
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = IndigoPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun GateTimeTile(
    title: String,
    time: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = CardBackgroundSecondary,
        border = BorderStroke(1.dp, BorderLight),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(16.dp)
            )
            Column {
                Text(text = title, fontSize = 11.sp, color = TextMuted)
                Text(
                    text = time,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GateHistoryBottomSheet(
    childName: String,
    history: List<ParentGateDayDto>,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = CardBackground,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 10.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                    text = "Turniket tarixi",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = "$childName · oxirgi 14 kun",
                    fontSize = 13.sp,
                    color = TextMuted
                )
            }

            if (history.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "So'nggi kunlarda turniket qaydnomasi topilmadi",
                        fontSize = 13.sp,
                        color = TextMuted,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(history, key = { it.date }) { day ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CardBackgroundSecondary,
                            border = BorderStroke(1.dp, BorderLight),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(if (day.isInside) GradeMint else IndigoPrimary)
                                    )
                                    Column {
                                        Text(
                                            text = day.date,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = TextPrimary
                                        )
                                        if (day.lateMinutes > 0) {
                                            Text(
                                                text = "${day.lateMinutes} daq kechikdi",
                                                fontSize = 11.sp,
                                                color = AttLateText
                                            )
                                        }
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("Kirish", fontSize = 10.sp, color = TextMuted)
                                        Text(
                                            text = day.incomingTime ?: "—",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = GradeMint
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("Chiqish", fontSize = 10.sp, color = TextMuted)
                                        Text(
                                            text = day.outgoingTime ?: "—",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = IndigoPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
