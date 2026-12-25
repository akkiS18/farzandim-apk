package uz.farzandim.parent.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.farzandim.parent.R
import uz.farzandim.parent.ui.theme.*
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * 4 ta asosiy bo'lim: Asosiy · Kundalik · Xabarlar · Profil.
 */
enum class ParentBottomTab(
    val titleRes: Int,
    val icon: ImageVector
) {
    HOME(R.string.nav_home, Icons.Outlined.Home),
    DIARY(R.string.nav_diary, Icons.Outlined.AutoStories),
    COMMENTS(R.string.nav_comments, Icons.AutoMirrored.Outlined.Chat),
    SETTINGS(R.string.nav_settings, Icons.Outlined.Person)
}

/**
 * Video namunasidagi kabi harakatlanuvchi doira indikatorli animatsiyali pastki menyu
 * (`Indigo` brend ranglari bilan uyg'unlashtirilgan).
 */
@Composable
fun ParentBottomNavigationBar(
    currentTab: ParentBottomTab,
    onTabSelected: (ParentBottomTab) -> Unit,
    unapprovedGradesCount: Int = 0,
    unreadCommentsCount: Int = 0,
    profileBadgeCount: Int = 0,
    showProfileDot: Boolean = false,
    modifier: Modifier = Modifier
) {
    val tabs = remember { ParentBottomTab.entries }
    val selectedIndex = tabs.indexOf(currentTab).coerceAtLeast(0)
    val density = LocalDensity.current

    val animatedIndex by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "tabIndicatorSlide"
    )

    val travel = abs(animatedIndex - selectedIndex).coerceIn(0f, 1f)
    val bubbleDiameter = 74.dp
    val barHeight = 68.dp
    val topOverhang = 12.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Transparent)
    ) {
        // Layer 1: White elevated bottom bar surface leaving 12.dp overhang headroom at top
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(top = topOverhang),
            color = CardBackground,
            shadowElevation = 10.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(color = BorderLight, thickness = 0.8.dp)
                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .height(barHeight)
                )
            }
        }

        // Layer 2: Sliding circular Indigo bubble overlapping the top border smoothly
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp)
                .height(barHeight + topOverhang)
        ) {
            val slotWidthPx = with(density) { (maxWidth / tabs.size).toPx() }
            val bubbleSizePx = with(density) { bubbleDiameter.toPx() }
            val topOffsetPx = with(density) { 2.dp.toPx() }
            val xOffsetPx = (slotWidthPx * animatedIndex + (slotWidthPx - bubbleSizePx) / 2f).roundToInt()

            Box(
                modifier = Modifier
                    .offset { IntOffset(x = xOffsetPx, y = topOffsetPx.roundToInt()) }
                    .size(bubbleDiameter)
                    .graphicsLayer {
                        scaleX = 1f + travel * 0.16f
                        scaleY = 1f - travel * 0.10f
                    }
                    .clip(CircleShape)
                    .background(Color(0xFFE3E8FF))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                IndigoPrimary.copy(alpha = 0.22f),
                                IndigoPrimary.copy(alpha = 0.08f)
                            )
                        )
                    )
                    .border(
                        width = 1.dp,
                        color = IndigoBorder.copy(alpha = 0.55f),
                        shape = CircleShape
                    )
            )
        }

        // Layer 3: Foreground tabs, animated icons, labels and red notification badges
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(top = topOverhang, start = 8.dp, end = 8.dp)
                .navigationBarsPadding()
                .height(barHeight),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { tab ->
                val isSelected = currentTab == tab

                val iconColor by animateColorAsState(
                    targetValue = if (isSelected) IndigoPrimary else TextMuted,
                    label = "tabIconColor"
                )
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) IndigoDark else TextSecondary,
                    label = "tabTextColor"
                )
                val iconScale by animateFloatAsState(
                    targetValue = if (isSelected) 1.12f else 1.0f,
                    animationSpec = spring(
                        dampingRatio = 0.65f,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "tabIconScale"
                )
                val contentLift by animateDpAsState(
                    targetValue = if (isSelected) (-3).dp else 0.dp,
                    animationSpec = spring(
                        dampingRatio = 0.7f,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "tabLift"
                )

                val badgeCount = when (tab) {
                    ParentBottomTab.DIARY -> unapprovedGradesCount
                    ParentBottomTab.COMMENTS -> unreadCommentsCount
                    ParentBottomTab.SETTINGS -> profileBadgeCount
                    else -> 0
                }

                val interactionSource = remember { MutableInteractionSource() }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            role = Role.Tab
                        ) { onTabSelected(tab) },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.offset(y = contentLift)
                    ) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = stringResource(id = tab.titleRes),
                                tint = iconColor,
                                modifier = Modifier
                                    .size(23.dp)
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    }
                            )

                            if (tab == ParentBottomTab.SETTINGS && (showProfileDot || badgeCount > 0)) {
                                Box(
                                    modifier = Modifier
                                        .offset(x = 3.dp, y = (-2).dp)
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(BadgeRed)
                                        .border(1.5.dp, CardBackground, CircleShape)
                                )
                            } else if (badgeCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .offset(x = 10.dp, y = (-5).dp)
                                        .defaultMinSize(minWidth = 18.dp, minHeight = 18.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(BadgeRed)
                                        .border(2.dp, CardBackground, RoundedCornerShape(9.dp))
                                        .padding(horizontal = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(3.dp))

                        Text(
                            text = stringResource(id = tab.titleRes),
                            fontSize = 11.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
