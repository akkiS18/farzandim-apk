package uz.farzandim.parent.ui.screens.notifications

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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.farzandim.parent.ui.components.gradeColors
import uz.farzandim.parent.ui.theme.*
import uz.farzandim.parent.ui.viewmodel.ParentViewModel
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

private enum class NotificationTarget {
    DIARY,
    BALANCE,
    ANNOUNCEMENTS,
    COMMENTS
}

private data class NotificationUiItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val timeLabel: String,
    val isUnread: Boolean,
    val isToday: Boolean,
    val badgeGradeValue: String? = null,
    val badgeGradeType: String? = null,
    val initials: String? = null,
    val iconKind: String = "ANNOUNCEMENT", // GRADE, BALANCE, ANNOUNCEMENT, MESSAGE, ATTENDANCE
    val target: NotificationTarget
)

/**
 * Maket 2.4 "Bildirishnomalar" (`B-Bildirish.dc.html`):
 * Baholar, davomat, to'lov eslatmalari, o'qituvchi xabarlari va e'lonlarni bir joyda jamlovchi oyna.
 */
@Composable
fun NotificationsScreen(
    viewModel: ParentViewModel,
    onBack: () -> Unit,
    onOpenDiary: () -> Unit,
    onOpenBalance: () -> Unit,
    onOpenAnnouncements: () -> Unit,
    onOpenComments: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedChild by viewModel.selectedChild.collectAsState()
    val grades by viewModel.grades.collectAsState()
    val announcements by viewModel.announcements.collectAsState()
    val comments by viewModel.comments.collectAsState()
    val nextCharge by viewModel.nextCharge.collectAsState()
    val readAnnouncementIds by viewModel.readAnnouncementIds.collectAsState()
    val currentUserId by viewModel.currentUserId.collectAsState()

    val todayStr = remember { viewModel.todayDateStr }
    val childName = selectedChild?.firstName ?: "Farzandingiz"
    var markedAllRead by remember { mutableStateOf(false) }

    val items = remember(grades, announcements, comments, nextCharge, selectedChild, readAnnouncementIds, markedAllRead) {
        val list = mutableListOf<NotificationUiItem>()
        val fmt = NumberFormat.getNumberInstance(Locale.US).apply { maximumFractionDigits = 0 }

        // 1. Recent grades & attendance
        grades.sortedByDescending { it.gradeDate }.take(10).forEach { g ->
            val isToday = g.gradeDate.take(10) == todayStr
            val isAtt = g.gradeType == "ATTENDANCE"
            val title = when {
                isAtt && g.value == "k" -> "Davomat: kechikdi"
                isAtt && g.value == "-" -> "Davomat: kelmadi"
                isAtt && g.value == "sb" -> "Davomat: sababli"
                isAtt -> "Davomat: keldi"
                else -> "${g.subjectName}: ${g.value}"
            }
            val sub = buildString {
                append(childName)
                g.teacherName?.takeIf { it.isNotBlank() }?.let { append(" · $it") }
            }
            list.add(
                NotificationUiItem(
                    id = "grade-${g.id}",
                    title = title,
                    subtitle = sub,
                    timeLabel = g.createdAt?.takeIf { it.length >= 16 }?.substring(11, 16) ?: g.gradeDate.take(10),
                    isUnread = !markedAllRead && !g.approvedByParent,
                    isToday = isToday,
                    badgeGradeValue = if (isAtt) null else g.value,
                    badgeGradeType = if (isAtt) null else g.gradeType,
                    iconKind = if (isAtt) "ATTENDANCE" else "GRADE",
                    target = NotificationTarget.DIARY
                )
            )
        }

        // 2. Balance / Next Charge alert
        val bal = selectedChild?.balance ?: 0.0
        if (bal < 0) {
            list.add(
                NotificationUiItem(
                    id = "balance-debt",
                    title = "Qarzdorlik eslatmasi",
                    subtitle = "$childName · ${fmt.format(abs(bal)).replace(',', ' ')} so'm qarz mavjud",
                    timeLabel = "Bugun",
                    isUnread = !markedAllRead,
                    isToday = true,
                    iconKind = "BALANCE",
                    target = NotificationTarget.BALANCE
                )
            )
        } else if (nextCharge?.amount != null && nextCharge!!.amount!! > 0) {
            list.add(
                NotificationUiItem(
                    id = "balance-next",
                    title = "To'lov eslatmasi",
                    subtitle = "${fmt.format(nextCharge!!.amount!!).replace(',', ' ')} so'm · ${nextCharge?.chargeDate?.take(10) ?: ""}",
                    timeLabel = "Reja",
                    isUnread = false,
                    isToday = true,
                    iconKind = "BALANCE",
                    target = NotificationTarget.BALANCE
                )
            )
        }

        // 3. Recent messages (only incoming from teachers/staff)
        comments.filter { !it.isFromParent(currentUserId) }
            .sortedByDescending { it.createdAt ?: "" }.take(5).forEach { c ->
            val datePart = (c.createdAt ?: "").take(10)
            val author = c.authorName?.takeIf { it.isNotBlank() } ?: "Maktab xodimi"
            list.add(
                NotificationUiItem(
                    id = "msg-${c.id}",
                    title = author,
                    subtitle = c.content,
                    timeLabel = c.createdAt?.takeIf { it.length >= 16 }?.substring(11, 16) ?: datePart,
                    isUnread = false,
                    isToday = datePart == todayStr,
                    initials = author.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }.ifBlank { "X" },
                    iconKind = "MESSAGE",
                    target = NotificationTarget.COMMENTS
                )
            )
        }

        // 4. Announcements
        announcements.take(6).forEach { ann ->
            val datePart = ann.createdAt?.take(10).orEmpty()
            list.add(
                NotificationUiItem(
                    id = "ann-${ann.id}",
                    title = ann.title,
                    subtitle = ann.content.ifBlank { ann.authorName ?: "Maktab ma'muriyati" },
                    timeLabel = datePart,
                    isUnread = !markedAllRead && ann.id !in readAnnouncementIds,
                    isToday = datePart == todayStr,
                    iconKind = "ANNOUNCEMENT",
                    target = NotificationTarget.ANNOUNCEMENTS
                )
            )
        }

        list
    }

    val todayItems = remember(items) { items.filter { it.isToday } }
    val olderItems = remember(items) { items.filter { !it.isToday } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppBackground)
    ) {
        // White header bar
        Surface(color = CardBackground, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Orqaga",
                            tint = Color(0xFF374151)
                        )
                    }
                    Text(
                        text = "Bildirishnomalar",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 4.dp)
                    )
                    TextButton(
                        onClick = {
                            markedAllRead = true
                            viewModel.markAnnouncementsSeen()
                            val unapprovedIds = grades.filter { !it.approvedByParent }.map { it.id }
                            if (unapprovedIds.isNotEmpty()) {
                                viewModel.approveAllWeek(unapprovedIds)
                            }
                        }
                    ) {
                        Text(
                            text = "Hammasini o'qish",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = IndigoPrimary
                        )
                    }
                }
                HorizontalDivider(color = BorderLight)
            }
        }

        if (items.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(IndigoContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.NotificationsNone, null, tint = IndigoPrimary, modifier = Modifier.size(30.dp))
                    }
                    Text(
                        text = "Hozircha bildirishnomalar yo'q",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextSecondary
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (todayItems.isNotEmpty()) {
                    item {
                        Text(
                            text = "BUGUN",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.6.sp,
                            color = TextMuted,
                            modifier = Modifier.padding(vertical = 4.dp, horizontal = 2.dp)
                        )
                    }
                    items(todayItems, key = { it.id }) { item ->
                        NotificationCard(
                            item = item,
                            onClick = {
                                when (item.target) {
                                    NotificationTarget.DIARY -> onOpenDiary()
                                    NotificationTarget.BALANCE -> onOpenBalance()
                                    NotificationTarget.ANNOUNCEMENTS -> onOpenAnnouncements()
                                    NotificationTarget.COMMENTS -> onOpenComments()
                                }
                            }
                        )
                    }
                }

                if (olderItems.isNotEmpty()) {
                    item {
                        Text(
                            text = "OLDINROQ",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.6.sp,
                            color = TextMuted,
                            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp, start = 2.dp)
                        )
                    }
                    items(olderItems, key = { it.id }) { item ->
                        NotificationCard(
                            item = item,
                            onClick = {
                                when (item.target) {
                                    NotificationTarget.DIARY -> onOpenDiary()
                                    NotificationTarget.BALANCE -> onOpenBalance()
                                    NotificationTarget.ANNOUNCEMENTS -> onOpenAnnouncements()
                                    NotificationTarget.COMMENTS -> onOpenComments()
                                }
                            }
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun NotificationCard(
    item: NotificationUiItem,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CardBackground,
        border = BorderStroke(1.dp, if (item.isUnread) IndigoBorder else BorderLight),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            // Left 40x40 icon/grade badge
            when {
                item.badgeGradeValue != null -> {
                    val (gBg, gFg) = gradeColors(item.badgeGradeValue, item.badgeGradeType ?: "MASTERY")
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(gBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = item.badgeGradeValue,
                            fontSize = if (item.badgeGradeValue.length > 1) 14.sp else 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = gFg
                        )
                    }
                }
                item.iconKind == "MESSAGE" -> {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(IndigoContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = item.initials ?: "X",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = IndigoDark
                        )
                    }
                }
                item.iconKind == "BALANCE" -> {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(WarningOrangeBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.AccountBalanceWallet, null, tint = WarningOrange, modifier = Modifier.size(20.dp))
                    }
                }
                item.iconKind == "ATTENDANCE" -> {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(WarningOrangeBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Schedule, null, tint = WarningOrange, modifier = Modifier.size(20.dp))
                    }
                }
                else -> {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(IndigoContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Campaign, null, tint = IndigoPrimary, modifier = Modifier.size(20.dp))
                    }
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.title,
                        fontSize = 14.sp,
                        fontWeight = if (item.isUnread) FontWeight.Bold else FontWeight.Medium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = item.timeLabel, fontSize = 12.sp, color = TextMuted)
                }
                Text(
                    text = item.subtitle,
                    fontSize = 13.sp,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (item.isUnread) {
                Box(
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(IndigoPrimary)
                )
            }
        }
    }
}
