package uz.farzandim.parent.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.farzandim.parent.R
import uz.farzandim.parent.data.local.entity.ChildEntity
import uz.farzandim.parent.ui.theme.*

@Composable
fun ChildCarousel(
    children: List<ChildEntity>,
    selectedChildId: Int?,
    onChildSelected: (Int) -> Unit,
    todayGradesCount: Int = 0,
    isLoading: Boolean = false,
    onRefresh: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (children.isEmpty()) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = CardBackground,
            border = BorderStroke(1.dp, CardBorder),
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = SkyBlueContainer,
                    modifier = Modifier.size(46.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.dp,
                                color = SkyBluePrimary
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.School,
                                contentDescription = null,
                                tint = SkyBluePrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isLoading) stringResource(id = R.string.child_loading) else stringResource(id = R.string.child_not_found),
                        style = Typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                    Text(
                        text = if (isLoading) stringResource(id = R.string.please_wait) else stringResource(id = R.string.child_contact_school),
                        style = Typography.bodySmall,
                        color = TextSecondary
                    )
                }
                if (!isLoading) {
                    IconButton(onClick = onRefresh) {
                        Icon(
                            imageVector = Icons.Default.School,
                            contentDescription = stringResource(id = R.string.retry_btn),
                            tint = SkyBluePrimary
                        )
                    }
                }
            }
        }
        return
    }

    Column(modifier = modifier.fillMaxWidth()) {
        if (children.size == 1) {
            val singleChild = children.first()
            ChildCard(
                child = singleChild,
                isSelected = true,
                todayGradesCount = todayGradesCount,
                onClick = { onChildSelected(singleChild.id) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            )
        } else {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(children) { child ->
                    val isSelected = child.id == selectedChildId
                    ChildCard(
                        child = child,
                        isSelected = isSelected,
                        todayGradesCount = if (isSelected) todayGradesCount else 0,
                        onClick = { onChildSelected(child.id) },
                        modifier = Modifier.width(288.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ChildCard(
    child: ChildEntity,
    isSelected: Boolean,
    todayGradesCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = if (isSelected) SkyBluePrimary.copy(alpha = 0.35f) else BorderLight
    val containerColor = if (isSelected) CardBackground else CardBackgroundSecondary
    val formattedBalance = try {
        java.text.NumberFormat.getNumberInstance(java.util.Locale.US).apply {
            maximumFractionDigits = 0
        }.format(child.balance).replace(',', ' ')
    } catch (_: Exception) {
        "${child.balance.toLong()}"
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
        shadowElevation = if (isSelected) 2.dp else 0.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top: Avatar + Name + Class Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (isSelected)
                                Brush.linearGradient(listOf(SkyBlueDark, SkyBluePrimary))
                            else
                                Brush.linearGradient(listOf(BorderMedium, BorderMedium))
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    val initial = child.firstName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "O"
                    Text(
                        text = initial,
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "${child.firstName} ${child.lastName}".trim(),
                        style = Typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "O'quvchi profili",
                        style = Typography.labelSmall,
                        color = TextMuted,
                        maxLines = 1
                    )
                }

                Surface(
                    color = if (isSelected) SkyBlueContainer else CardBackground,
                    shape = RoundedCornerShape(10.dp),
                    border = if (!isSelected) BorderStroke(1.dp, BorderLight) else null
                ) {
                    Text(
                        text = child.className?.takeIf { it.isNotBlank() } ?: "Sinf",
                        style = Typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) SkyBlueDark else TextSecondary,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            HorizontalDivider(color = BorderLight.copy(alpha = 0.8f), thickness = 0.8.dp)

            // Bottom 2-Column Metric Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Hisob balansi",
                        style = Typography.labelSmall,
                        color = TextMuted
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountBalanceWallet,
                            contentDescription = null,
                            tint = if (child.balance < 0) GradeCoral else GradeMintText,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "$formattedBalance so'm",
                            style = Typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (child.balance < 0) GradeCoral else GradeMintText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Bugungi baholar",
                        style = Typography.labelSmall,
                        color = TextMuted
                    )
                    Surface(
                        color = if (todayGradesCount > 0) SunsetOrangeContainer else CardBackgroundSecondary,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = if (todayGradesCount > 0) "$todayGradesCount ta" else "0 ta",
                            style = Typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (todayGradesCount > 0) SunsetOrangeDark else TextSecondary,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}
