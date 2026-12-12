package uz.farzandim.parent.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.farzandim.parent.R
import uz.farzandim.parent.data.model.NextChargeDto
import uz.farzandim.parent.ui.theme.*
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

private fun formatUzsAmount(amount: Double): String {
    return try {
        NumberFormat.getNumberInstance(Locale.US).apply {
            maximumFractionDigits = 0
        }.format(abs(amount)).replace(',', ' ')
    } catch (_: Exception) {
        "${abs(amount).toLong()}"
    }
}

private fun isChargeWithinFiveDays(chargeDate: String?): Boolean {
    val cleanDate = chargeDate?.take(10) ?: return false
    return try {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
        val parsed = sdf.parse(cleanDate) ?: return false
        val today = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val diffDays = (parsed.time - today.timeInMillis) / (1000L * 60 * 60 * 24)
        diffDays in 0L..5L
    } catch (_: Exception) {
        false
    }
}

@Composable
fun PinnedActionCards(
    unapprovedGradesCount: Int,
    nextCharge: NextChargeDto?,
    onOpenDiary: () -> Unit,
    onOpenBalance: () -> Unit,
    modifier: Modifier = Modifier,
    balance: Double = 0.0
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Unapproved Grades Alert Card
        if (unapprovedGradesCount > 0) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SunsetOrangeContainer,
                border = BorderStroke(1.dp, SunsetOrangeLight.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SunsetOrangeAccent,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.AssignmentTurnedIn,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = stringResource(id = R.string.unapproved_grades_alert, unapprovedGradesCount),
                            fontSize = 13.sp,
                            lineHeight = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = SunsetOrangeDark,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Farzandingiz baholarini ko'zdan kechiring",
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Button(
                        onClick = onOpenDiary,
                        colors = ButtonDefaults.buttonColors(containerColor = SunsetOrangeAccent),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Text(
                            text = "Ko'rish",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        // 2. Red Debt Alert Card when balance < 0
        if (balance < 0) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = GradeCoralBg,
                border = BorderStroke(1.dp, GradeCoralBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = GradeCoralText,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Qarzdorlik: ${formatUzsAmount(balance)} so'm",
                            fontSize = 13.sp,
                            lineHeight = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = GradeCoralText,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Hisobni o'z vaqtida to'ldirishingizni so'raymiz",
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Button(
                        onClick = onOpenBalance,
                        colors = ButtonDefaults.buttonColors(containerColor = GradeCoralText),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Text(
                            text = "Balans",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        // 3. Next Payment Due Card (amber 5-day warning if insufficient balance, else sky-blue info)
        if (nextCharge?.amount != null && nextCharge.amount > 0) {
            val isUpcomingWarning = balance >= 0 && balance < nextCharge.amount && isChargeWithinFiveDays(nextCharge.chargeDate)
            val cardBg = if (isUpcomingWarning) GradeAmberBg else GradeSkyBg
            val cardBorder = if (isUpcomingWarning) GradeAmberText.copy(alpha = 0.45f) else GradeSkyBorder
            val accentColor = if (isUpcomingWarning) GradeAmberText else SkyBluePrimary
            val titleColor = if (isUpcomingWarning) GradeAmberText else SkyBlueDark
            val formattedAmount = formatUzsAmount(nextCharge.amount)

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = cardBg,
                border = BorderStroke(1.dp, cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = accentColor,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isUpcomingWarning) Icons.Default.Warning else Icons.Default.CreditCard,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = if (isUpcomingWarning) {
                                "Yaqin to'lov: $formattedAmount so'm"
                            } else {
                                "Oylik to'lov: $formattedAmount so'm"
                            },
                            fontSize = 13.sp,
                            lineHeight = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = titleColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isUpcomingWarning) {
                                "Muddati: ${nextCharge.chargeDate?.take(10) ?: "Yaqinda"} • Balans yetarli emas"
                            } else {
                                "Muddati: ${nextCharge.chargeDate?.take(10) ?: "Yaqinda"}"
                            },
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Button(
                        onClick = onOpenBalance,
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Text(
                            text = "Balans",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}
