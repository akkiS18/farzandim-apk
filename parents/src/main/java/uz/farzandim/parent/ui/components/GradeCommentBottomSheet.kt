package uz.farzandim.parent.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.farzandim.parent.data.local.entity.ParentGradeEntity
import uz.farzandim.parent.data.model.CommentItemDto
import uz.farzandim.parent.ui.theme.*
import uz.farzandim.parent.util.isDeviceOnline

private val QUICK_REPLIES = listOf(
    "Rahmat, gaplashaman",
    "Tushunarli, rahmat",
    "Qachon uchrashsak bo'ladi?"
)

/**
 * Maket 4.3–4.4 (`X-Chat.dc.html`, `X-Xato.dc.html`):
 * Bahoga oid o'qituvchi ↔ ota-ona suhbat oynasi.
 * Tezkor javob chiplari, sana ajratuvchilar, hamda oflayn bo'lganda "Yuborilmadi · Qayta yuborish" holati.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GradeCommentBottomSheet(
    grade: ParentGradeEntity,
    comments: List<CommentItemDto>,
    onSendComment: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val teacherName = grade.teacherName?.takeIf { it.isNotBlank() } ?: "Fan o'qituvchisi"
    val initials = teacherName.trim().split(" ").filter { it.isNotBlank() }
        .take(2).joinToString("") { it.first().uppercaseChar().toString() }
        .ifEmpty { "O'" }

    CommentThreadModalSheet(
        title = teacherName,
        subtitle = "${grade.subjectName} · ${grade.gradeDate.take(10)}",
        avatarInitials = initials,
        isMenuSheet = false,
        gradeCard = grade,
        comments = comments,
        quickReplies = QUICK_REPLIES,
        onAttemptSend = { text ->
            if (!isDeviceOnline(context)) return@CommentThreadModalSheet false
            onSendComment(text)
            true
        },
        onDismiss = onDismiss
    )
}

/**
 * DashboardScreen dan keladigan `messages` / `onSendWithResult` imzosi uchun overload.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GradeCommentBottomSheet(
    grade: ParentGradeEntity,
    messages: List<CommentItemDto>,
    isLoading: Boolean = false,
    currentUserId: Int? = null,
    onDismiss: () -> Unit,
    onSendComment: (Int, String) -> Unit,
    onSendWithResult: ((Int, String, (Boolean) -> Unit) -> Unit)? = null
) {
    val context = LocalContext.current
    val teacherName = grade.teacherName?.takeIf { it.isNotBlank() } ?: "Fan o'qituvchisi"
    val initials = teacherName.trim().split(" ").filter { it.isNotBlank() }
        .take(2).joinToString("") { it.first().uppercaseChar().toString() }
        .ifEmpty { "O'" }

    CommentThreadModalSheet(
        title = teacherName,
        subtitle = "${grade.subjectName} · ${grade.gradeDate.take(10)}",
        avatarInitials = initials,
        isMenuSheet = false,
        gradeCard = grade,
        comments = messages,
        quickReplies = QUICK_REPLIES,
        onAttemptSend = { text ->
            if (!isDeviceOnline(context)) return@CommentThreadModalSheet false
            if (onSendWithResult != null) {
                onSendWithResult(grade.id, text) { }
            } else {
                onSendComment(grade.id, text)
            }
            true
        },
        onDismiss = onDismiss
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MenuCommentBottomSheet(
    menuDate: String,
    comments: List<CommentItemDto>,
    onSendComment: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    CommentThreadModalSheet(
        title = "Oshxona taomnomasi",
        subtitle = "$menuDate · Fikr va takliflar",
        avatarInitials = "OT",
        isMenuSheet = true,
        gradeCard = null,
        comments = comments,
        quickReplies = listOf("Taomlar juda mazali", "Rahmat!", "Sho'rroq bo'libdi"),
        onAttemptSend = { text ->
            if (!isDeviceOnline(context)) return@CommentThreadModalSheet false
            onSendComment(text)
            true
        },
        onDismiss = onDismiss
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CommentThreadModalSheet(
    title: String,
    subtitle: String,
    avatarInitials: String,
    isMenuSheet: Boolean,
    gradeCard: ParentGradeEntity?,
    comments: List<CommentItemDto>,
    quickReplies: List<String>,
    onAttemptSend: (String) -> Boolean,
    onDismiss: () -> Unit
) {
    var messageText by remember { mutableStateOf("") }
    val failedMessages = remember { mutableStateListOf<String>() }
    val listState = rememberLazyListState()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(comments.size, failedMessages.size) {
        val total = comments.size + failedMessages.size
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = AppBackground,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .imePadding()
                .navigationBarsPadding()
        ) {
            // Header
            Surface(color = CardBackground, modifier = Modifier.fillMaxWidth()) {
                Column {
                    Box(
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .width(36.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(BorderMedium)
                            .align(Alignment.CenterHorizontally)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(if (isMenuSheet) GradeAmberBg else IndigoPrimary),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isMenuSheet) {
                                Icon(Icons.Outlined.RestaurantMenu, null, tint = GradeAmberText, modifier = Modifier.size(20.dp))
                            } else {
                                Text(avatarInitials, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = subtitle,
                                fontSize = 12.sp,
                                color = TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.size(44.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Yopish", tint = Color(0xFF374151))
                        }
                    }
                    HorizontalDivider(color = BorderLight)
                }
            }

            // Messages list
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (gradeCard != null && gradeCard.value.isNotBlank()) {
                    item(key = "grade_header_card") {
                        val (gBg, gFg) = gradeColors(gradeCard.value, gradeCard.gradeType)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = CardBackground,
                            border = BorderStroke(1.dp, BorderLight),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(gBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(gradeCard.value, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = gFg)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(gradeCard.subjectName, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                    Text(gradeCard.gradeDate.take(10), fontSize = 12.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }

                if (comments.isEmpty() && failedMessages.isEmpty()) {
                    item(key = "empty_chat") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Hali izohlar yo'q. Savol yoki minnatdorchilik yozing.",
                                fontSize = 13.5.sp,
                                color = TextMuted
                            )
                        }
                    }
                }

                itemsIndexed(comments, key = { idx, c -> "c_${c.id}_$idx" }) { index, comment ->
                    val currentDate = comment.createdAt?.take(10)
                    val prevDate = if (index > 0) comments[index - 1].createdAt?.take(10) else null
                    if (currentDate != null && currentDate != prevDate) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = BorderLight
                            ) {
                                Text(
                                    text = currentDate,
                                    fontSize = 12.sp,
                                    color = TextMuted,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    val isParent = comment.resolvedRole.equals("PARENT", ignoreCase = true) || (
                        !comment.resolvedRole.equals("TEACHER", ignoreCase = true) &&
                            !comment.resolvedRole.equals("ADMIN", ignoreCase = true) &&
                            !comment.resolvedRole.equals("MAIN_TEACHER", ignoreCase = true) &&
                            !comment.resolvedRole.equals("SUBJECT_TEACHER", ignoreCase = true)
                        )

                    ChatBubble(
                        content = comment.content,
                        timeText = comment.createdAt?.takeIf { it.length >= 16 }?.substring(11, 16) ?: "",
                        isOutgoing = isParent
                    )
                }

                // Local failed-to-send bubbles with retry (X-Xato.dc.html)
                itemsIndexed(failedMessages, key = { idx, _ -> "failed_$idx" }) { idx, msg ->
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 4.dp),
                            color = IndigoPill,
                            border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
                            modifier = Modifier.widthIn(max = 290.dp)
                        ) {
                            Text(
                                text = msg,
                                fontSize = 14.sp,
                                color = TextPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Outlined.ErrorOutline, null, tint = DangerRed, modifier = Modifier.size(16.dp))
                            Text("Yuborilmadi.", fontSize = 12.5.sp, color = DangerRed)
                            Text(
                                text = "Qayta yuborish",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = IndigoDark,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable {
                                        if (onAttemptSend(msg)) {
                                            failedMessages.removeAt(idx)
                                        }
                                    }
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Quick reply chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickReplies.forEach { reply ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = CardBackground,
                        border = BorderStroke(1.dp, IndigoBorder),
                        modifier = Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable {
                                if (!onAttemptSend(reply)) {
                                    failedMessages.add(reply)
                                }
                            }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            Text(reply, fontSize = 13.sp, color = IndigoDark)
                        }
                    }
                }
            }

            // Input footer (X-Chat.dc.html)
            Surface(color = CardBackground, modifier = Modifier.fillMaxWidth()) {
                Column {
                    HorizontalDivider(color = BorderLight)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(CardBackgroundSecondary)
                                .border(1.dp, BorderMedium, RoundedCornerShape(22.dp))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (messageText.isEmpty()) {
                                Text("Xabar yozing…", fontSize = 15.sp, color = TextHint)
                            }
                            BasicTextField(
                                value = messageText,
                                onValueChange = { messageText = it },
                                textStyle = TextStyle(fontSize = 15.sp, color = TextPrimary),
                                cursorBrush = SolidColor(IndigoPrimary),
                                maxLines = 4,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        val canSend = messageText.trim().isNotEmpty()
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(if (canSend) IndigoPrimary else IndigoPrimary.copy(alpha = 0.45f))
                                .clickable(enabled = canSend) {
                                    val trimmed = messageText.trim()
                                    messageText = ""
                                    if (!onAttemptSend(trimmed)) {
                                        failedMessages.add(trimmed)
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Yuborish",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(
    content: String,
    timeText: String,
    isOutgoing: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isOutgoing) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = if (isOutgoing) {
                RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 4.dp)
            } else {
                RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 4.dp, bottomEnd = 16.dp)
            },
            color = if (isOutgoing) IndigoPrimary else CardBackground,
            border = if (isOutgoing) null else BorderStroke(1.dp, BorderLight),
            modifier = Modifier.widthIn(max = 290.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = content,
                    fontSize = 14.sp,
                    color = if (isOutgoing) Color.White else TextPrimary
                )
                if (timeText.isNotEmpty() || isOutgoing) {
                    Row(
                        modifier = Modifier.align(Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (timeText.isNotEmpty()) {
                            Text(
                                text = timeText,
                                fontSize = 11.5.sp,
                                color = if (isOutgoing) IndigoBorder else TextMuted
                            )
                        }
                        if (isOutgoing) {
                            Icon(
                                imageVector = Icons.Default.DoneAll,
                                contentDescription = "Yuborildi",
                                tint = IndigoBorder,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
