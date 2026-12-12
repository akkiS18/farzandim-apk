package uz.farzandim.parent.ui.screens.comments

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.RestaurantMenu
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
import uz.farzandim.parent.data.local.entity.ParentGradeEntity
import uz.farzandim.parent.data.model.CommentItemDto
import uz.farzandim.parent.ui.components.GradeCommentBottomSheet
import uz.farzandim.parent.ui.components.MenuCommentBottomSheet
import uz.farzandim.parent.ui.components.gradeColors
import uz.farzandim.parent.ui.theme.*
import uz.farzandim.parent.ui.viewmodel.ParentViewModel

data class CommentThread(
    val key: String,
    val subjectName: String?,
    val targetLabel: String,
    val gradeId: Int?,
    val menuDate: String?,
    val latestMessage: CommentItemDto,
    val messages: List<CommentItemDto>
) {
    val latestItem: CommentItemDto get() = latestMessage
    val messageCount: Int get() = messages.size
}

private enum class MessageFilterTab(val label: String) {
    ALL("Hammasi"),
    GRADES("Baholar"),
    MENU("Taomnoma")
}

/**
 * Maket `Xabarlar.dc.html` & `X-Bosh.dc.html`:
 * Oq header, pill tablar (`Hammasi`, `Baholar`, `Taomnoma`, `E'lonlar` ga tez o'tish),
 * yagona oq ro'yxat `#F1F2F5` ajratuvchilar bilan, va 96dp `#EEF2FF` bo'sh holat.
 */
@Composable
fun CommentsScreen(
    viewModel: ParentViewModel,
    onOpenAnnouncements: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val commentsFeed by viewModel.comments.collectAsState()
    val unreadAnnCount by viewModel.unreadAnnouncementsCount.collectAsState()
    val grades by viewModel.grades.collectAsState()
    val activeChatMessages by viewModel.activeChatMessages.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    var selectedTab by remember { mutableStateOf(MessageFilterTab.ALL) }
    var selectedGradeThread by remember { mutableStateOf<CommentThread?>(null) }
    var selectedMenuDate by remember { mutableStateOf<String?>(null) }

    val allThreads = remember(commentsFeed) { groupCommentsIntoThreads(commentsFeed) }
    val filteredThreads = remember(allThreads, selectedTab) {
        when (selectedTab) {
            MessageFilterTab.ALL -> allThreads
            MessageFilterTab.GRADES -> allThreads.filter { it.gradeId != null }
            MessageFilterTab.MENU -> allThreads.filter { it.menuDate != null }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.fetchComments()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppBackground)
    ) {
        // White Header (Xabarlar.dc.html)
        Surface(color = CardBackground, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Xabarlar",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MessageFilterTab.entries.forEach { tab ->
                        val selected = selectedTab == tab
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (selected) TextPrimary else ChipNeutralBg,
                            modifier = Modifier
                                .height(36.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { selectedTab = tab }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 14.dp)
                            ) {
                                Text(
                                    text = tab.label,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (selected) Color.White else Color(0xFF374151)
                                )
                            }
                        }
                    }

                    // Quick jump to Announcements pill
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = ChipNeutralBg,
                        modifier = Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(onClick = onOpenAnnouncements)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 14.dp)
                        ) {
                            Text(
                                text = "E'lonlar",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF374151)
                            )
                            if (unreadAnnCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .height(18.dp)
                                        .widthIn(min = 18.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(WarningOrange)
                                        .padding(horizontal = 5.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = unreadAnnCount.toString(),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = BorderLight)

        when {
            isLoading && allThreads.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = IndigoPrimary)
                }
            }

            filteredThreads.isEmpty() -> {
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
                            imageVector = Icons.Outlined.ChatBubbleOutline,
                            contentDescription = null,
                            tint = IndigoPrimary,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Hali xabar yo'q",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "O'qituvchi baho bo'yicha izoh qoldirsa, shu yerda ko'rinadi.",
                        fontSize = 14.sp,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(CardBackground)
                ) {
                    itemsIndexed(filteredThreads, key = { _, t -> t.key }) { index, thread ->
                        if (index > 0) {
                            HorizontalDivider(color = DividerSoft)
                        }
                        CommentThreadRow(
                            thread = thread,
                            linkedGrade = thread.gradeId?.let { id -> grades.firstOrNull { it.id == id } },
                            onClick = {
                                if (thread.gradeId != null) {
                                    viewModel.loadGradeChat(thread.gradeId)
                                    selectedGradeThread = thread
                                } else if (thread.menuDate != null) {
                                    val pid = thread.latestMessage.parentId
                                    viewModel.loadMenuChat(thread.menuDate, pid)
                                    selectedMenuDate = thread.menuDate
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    selectedGradeThread?.let { thread ->
        val gId = thread.gradeId ?: return@let
        val grade = grades.firstOrNull { it.id == gId } ?: ParentGradeEntity(
            id = gId,
            studentId = 0,
            subjectId = null,
            subjectName = thread.subjectName ?: "Baho",
            teacherName = thread.latestMessage.authorName,
            value = thread.latestMessage.gradeValue ?: "",
            numericValue = null,
            gradeDate = thread.latestMessage.createdAt?.take(10) ?: "",
            gradeType = "MASTERY",
            gradeCategory = "DAILY",
            lessonNumber = null,
            status = null,
            approvedByParent = true,
            createdAt = thread.latestMessage.createdAt
        )
        val threadComments = activeChatMessages.ifEmpty { thread.messages }
        GradeCommentBottomSheet(
            grade = grade,
            comments = threadComments,
            onSendComment = { text -> viewModel.createGradeComment(gId, text) },
            onDismiss = {
                selectedGradeThread = null
                viewModel.clearActiveChat()
            }
        )
    }

    selectedMenuDate?.let { mDate ->
        MenuCommentBottomSheet(
            menuDate = mDate,
            comments = activeChatMessages,
            onSendComment = { text -> viewModel.createMenuComment(mDate, text) },
            onDismiss = {
                selectedMenuDate = null
                viewModel.clearActiveChat()
            }
        )
    }
}

@Composable
private fun CommentThreadRow(
    thread: CommentThread,
    linkedGrade: ParentGradeEntity?,
    onClick: () -> Unit
) {
    val latest = thread.latestMessage
    val isFromTeacher = !latest.resolvedRole.equals("PARENT", ignoreCase = true) && (
        latest.resolvedRole.equals("TEACHER", ignoreCase = true) ||
            latest.resolvedRole.equals("ADMIN", ignoreCase = true) ||
            latest.resolvedRole.equals("MAIN_TEACHER", ignoreCase = true) ||
            latest.resolvedRole.equals("SUBJECT_TEACHER", ignoreCase = true)
        )
    val rowBg = if (isFromTeacher) Color(0xFFF7F7FF) else CardBackground
    val avatarBg = when {
        thread.menuDate != null -> GradeAmberBg
        isFromTeacher -> IndigoPrimary
        else -> IndigoPill
    }
    val avatarFg = when {
        thread.menuDate != null -> GradeAmberText
        isFromTeacher -> Color.White
        else -> IndigoDark
    }
    val authorTitle = latest.authorName?.takeIf { it.isNotBlank() }
        ?: thread.subjectName
        ?: "O'qituvchi"
    val initials = authorTitle.trim().split(" ").filter { it.isNotBlank() }
        .take(2).joinToString("") { it.first().uppercaseChar().toString() }
        .ifEmpty { "O'" }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(rowBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(avatarBg),
            contentAlignment = Alignment.Center
        ) {
            if (thread.menuDate != null) {
                Icon(Icons.Outlined.RestaurantMenu, null, tint = avatarFg, modifier = Modifier.size(22.dp))
            } else {
                Text(initials, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = avatarFg)
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = authorTitle,
                    fontSize = 14.5.sp,
                    fontWeight = if (isFromTeacher) FontWeight.Bold else FontWeight.Medium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                val timeLabel = latest.createdAt?.let { raw ->
                    if (raw.length >= 16) raw.substring(11, 16) else raw.take(10)
                } ?: ""
                Text(
                    text = timeLabel,
                    fontSize = 12.sp,
                    fontWeight = if (isFromTeacher) FontWeight.Medium else FontWeight.Normal,
                    color = if (isFromTeacher) IndigoDark else TextMuted
                )
            }

            Text(
                text = thread.targetLabel,
                fontSize = 12.5.sp,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val preview = if (isFromTeacher) latest.content else "Siz: ${latest.content}"
                Text(
                    text = preview,
                    fontSize = 13.5.sp,
                    fontWeight = if (isFromTeacher) FontWeight.Medium else FontWeight.Normal,
                    color = if (isFromTeacher) TextPrimary else TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                val gradeVal = linkedGrade?.value ?: latest.gradeValue
                if (!gradeVal.isNullOrBlank()) {
                    val (gBg, gFg) = gradeColors(gradeVal, linkedGrade?.gradeType)
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(gBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(gradeVal, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = gFg)
                    }
                }
            }
        }
    }
}

fun buildCommentThreadKey(item: CommentItemDto): String {
    return when {
        item.gradeId != null -> "GRADE-${item.gradeId}"
        !item.menuDate.isNullOrBlank() || item.type.equals("MENU", ignoreCase = true) -> {
            val d = (item.menuDate ?: item.createdAt ?: "").take(10)
            "MENU-${item.parentId ?: 0}-$d"
        }
        else -> "OTHER-${item.id}"
    }
}

fun groupCommentsIntoThreads(comments: List<CommentItemDto>): List<CommentThread> {
    return comments
        .groupBy { buildCommentThreadKey(it) }
        .map { (key, list) ->
            val sorted = list.sortedBy { it.createdAt ?: "" }
            val latest = sorted.last()
            val subject = sorted.firstNotNullOfOrNull { it.subjectName }
            val gradeVal = sorted.firstNotNullOfOrNull { it.gradeValue }
            val label = when {
                latest.gradeId != null -> listOfNotNull(
                    subject ?: "Baho",
                    gradeVal?.let { "Baho: $it" }
                ).joinToString(" · ")
                !latest.menuDate.isNullOrBlank() -> "Oshxona taomnomasi · ${latest.menuDate.take(10)}"
                else -> "Xabar"
            }
            CommentThread(
                key = key,
                subjectName = subject,
                targetLabel = label,
                gradeId = latest.gradeId,
                menuDate = latest.menuDate?.take(10),
                latestMessage = latest,
                messages = sorted
            )
        }
        .sortedByDescending { it.latestMessage.createdAt ?: "" }
}
