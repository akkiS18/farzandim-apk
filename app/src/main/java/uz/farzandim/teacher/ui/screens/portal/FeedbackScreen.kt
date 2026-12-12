package uz.farzandim.teacher.ui.screens.portal

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.collectLatest
import uz.farzandim.teacher.data.model.CommentFeedItemDto
import uz.farzandim.teacher.ui.components.*
import uz.farzandim.teacher.ui.theme.*
import uz.farzandim.teacher.ui.viewmodel.FeedbackViewModel

private data class FeedbackThread(
    val threadKey: String,
    val isGrade: Boolean,
    val latestItem: CommentFeedItemDto
)

@Composable
fun FeedbackScreen(
    viewModel: FeedbackViewModel,
    onOpenRemoteGradeChat: (gradeId: Int, studentName: String, className: String, subjectName: String, gradeValue: String, date: String) -> Unit,
    onOpenMenuChat: (menuDate: String, parentId: Int, parentName: String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val feed by viewModel.feed.collectAsState()
    val readKeys by viewModel.readKeys.collectAsState()
    val currentUserId by viewModel.currentUserId.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    var filterType by remember { mutableStateOf("ALL") } // ALL | GRADE | MENU

    LaunchedEffect(Unit) {
        viewModel.refresh()
        viewModel.toast.collectLatest { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
    }

    val threads = remember(feed, filterType) {
        val grouped = LinkedHashMap<String, CommentFeedItemDto>()
        for (item in feed) {
            if (filterType != "ALL" && item.type != filterType) continue
            val key = if (item.type == "GRADE") "G_${item.gradeId ?: item.id}" else "M_${item.menuDate?.take(10) ?: ""}_${item.parentId ?: 0}"
            if (!grouped.containsKey(key)) {
                grouped[key] = item
            }
        }
        grouped.map { (k, item) -> FeedbackThread(k, item.type == "GRADE", item) }
    }

    val unreadCount = remember(threads, readKeys, currentUserId) {
        threads.count { it.latestItem.authorId != currentUserId && !it.latestItem.isRead && it.threadKey !in readKeys }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .navigationBarsPadding()
    ) {
        EditorialSubTopBar(
            title = "Izoh va fikrlar",
            subtitle = if (unreadCount > 0) "$unreadCount ta o'qilmagan" else "${threads.size} ta suhbat",
            onBack = onBack
        )

        Surface(color = CardBackground, border = BorderStroke(1.dp, BorderLight)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChipButton("Hammasi", filterType == "ALL") { filterType = "ALL" }
                FilterChipButton("Baholar", filterType == "GRADE") { filterType = "GRADE" }
                FilterChipButton("Taomnoma", filterType == "MENU") { filterType = "MENU" }
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                isLoading && feed.isEmpty() -> SkeletonList(count = 5, modifier = Modifier.padding(16.dp))
                threads.isEmpty() -> {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Default.Forum, contentDescription = null, tint = TextMuted, modifier = Modifier.size(40.dp))
                        Spacer(Modifier.height(10.dp))
                        Text("Izohlar hozircha yo'q", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(threads, key = { it.threadKey }) { t ->
                            val item = t.latestItem
                            val isUnread = item.authorId != currentUserId && !item.isRead && t.threadKey !in readKeys
                            val fromMe = item.authorId == currentUserId

                            Surface(
                                shape = ShapeLg,
                                color = if (isUnread) HarvardCrimsonLight.copy(alpha = 0.45f) else CardBackground,
                                border = BorderStroke(1.dp, if (isUnread) HarvardCrimson.copy(alpha = 0.35f) else BorderLight),
                                modifier = Modifier.fillMaxWidth().clickable {
                                    viewModel.markThreadRead(t.threadKey)
                                    if (t.isGrade && item.gradeId != null) {
                                        onOpenRemoteGradeChat(
                                            item.gradeId,
                                            item.studentName ?: "O'quvchi",
                                            item.className ?: "",
                                            item.subjectName ?: "Fan",
                                            item.gradeValue ?: "",
                                            item.createdAt.take(10)
                                        )
                                    } else if (!t.isGrade && item.menuDate != null && item.parentId != null) {
                                        onOpenMenuChat(
                                            item.menuDate.take(10),
                                            item.parentId,
                                            item.authorName ?: "Ota-ona"
                                        )
                                    }
                                }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (isUnread) {
                                        Box(modifier = Modifier.width(4.dp).fillMaxHeight().background(HarvardCrimson))
                                    }
                                    Row(
                                        modifier = Modifier.weight(1f).padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        if (t.isGrade && !item.gradeValue.isNullOrBlank()) {
                                            GradeCircleBadge(value = item.gradeValue, size = 38.dp)
                                        } else {
                                            Box(
                                                modifier = Modifier.size(38.dp).clip(CircleShape).background(OxfordSlateLight),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Default.Restaurant, contentDescription = null, tint = OxfordSlate, modifier = Modifier.size(18.dp))
                                            }
                                        }

                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = item.authorName ?: "Foydalanuvchi",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 14.sp,
                                                    color = TextPrimary
                                                )
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    if (isUnread) {
                                                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(HarvardCrimson))
                                                    }
                                                    Text(item.createdAt.take(10), fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = TextMuted)
                                                }
                                            }
                                            Text(
                                                text = if (t.isGrade)
                                                    "${item.studentName ?: ""} · ${item.subjectName ?: ""}"
                                                else
                                                    "Taomnoma · ${item.menuDate?.take(10) ?: ""}",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = HarvardCrimson
                                            )
                                            Text(
                                                text = if (fromMe) "Siz: ${item.content}" else item.content,
                                                fontSize = 13.sp,
                                                fontWeight = if (isUnread) FontWeight.SemiBold else FontWeight.Normal,
                                                color = TextSecondary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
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
}
