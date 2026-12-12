package uz.farzandim.parent.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.farzandim.parent.R
import uz.farzandim.parent.ui.theme.*

data class QuickActionItem(
    val titleRes: Int,
    val icon: ImageVector,
    val iconBgColor: Color,
    val iconTintColor: Color,
    val sub: String = "",
    val subColor: Color = TextMuted,
    val onClick: () -> Unit
)

/**
 * Xizmatlar bloki — har bir qatorda 3 tadan kvadrat (`1:1`) karta.
 */
@Composable
fun QuickActionGrid(
    onOpenDynamics: () -> Unit,
    onOpenBalance: () -> Unit,
    onOpenMenu: () -> Unit,
    onOpenAnnouncements: () -> Unit,
    onOpenClubs: () -> Unit,
    onOpenBooks: () -> Unit,
    onOpenAiReport: () -> Unit,
    onOpenGames: () -> Unit = {},
    dynamicsSub: String = "",
    balanceSub: String = "",
    balanceNegative: Boolean = false,
    announcementsSub: String = "",
    modifier: Modifier = Modifier
) {
    val items = listOf(
        QuickActionItem(
            R.string.service_dynamics, Icons.AutoMirrored.Filled.TrendingUp, IndigoContainer, IndigoPrimary,
            sub = dynamicsSub, subColor = GradeSkyText, onClick = onOpenDynamics
        ),
        QuickActionItem(
            R.string.service_balance, Icons.Default.AccountBalanceWallet, WarningOrangeBg, WarningOrange,
            sub = balanceSub, subColor = if (balanceNegative) DangerRed else GradeMintText, onClick = onOpenBalance
        ),
        QuickActionItem(R.string.service_menu, Icons.Default.Restaurant, GradeAmberBg, GradeAmberText, onClick = onOpenMenu),
        QuickActionItem(
            R.string.service_announcements, Icons.Default.Campaign, IndigoContainer, IndigoPrimary,
            sub = announcementsSub, subColor = DangerRed, onClick = onOpenAnnouncements
        ),
        QuickActionItem(R.string.service_clubs, Icons.Default.Stars, GradeMintBg, GradeMintText, onClick = onOpenClubs),
        QuickActionItem(R.string.service_books, Icons.AutoMirrored.Filled.MenuBook, GradeAmberBg, GradeAmberText, onClick = onOpenBooks),
        QuickActionItem(R.string.service_ai_report, Icons.Default.AutoAwesome, PinkTileBg, PinkTileFg, onClick = onOpenAiReport),
        QuickActionItem(R.string.service_games, Icons.Default.SportsEsports, ChipNeutralBg, BehaviorVioletText, onClick = onOpenGames)
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Xizmatlar",
            fontSize = 16.sp,
            color = TextPrimary,
            fontWeight = FontWeight.Bold
        )

        items.chunked(3).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { action ->
                    QuickActionTile(action = action, modifier = Modifier.weight(1f))
                }
                repeat(3 - rowItems.size) { Spacer(modifier = Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    action: QuickActionItem,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CardBackground,
        border = BorderStroke(1.dp, BorderLight),
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(16.dp))
            .clickable { action.onClick() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = RoundedCornerShape(13.dp),
                color = action.iconBgColor,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = action.icon,
                        contentDescription = null,
                        tint = action.iconTintColor,
                        modifier = Modifier.size(23.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(7.dp))

            Text(
                text = stringResource(id = action.titleRes),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                color = TextPrimary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (action.sub.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = action.sub,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = action.subColor,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
