package uz.farzandim.teacher.ui.screens.comments

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.collectLatest
import uz.farzandim.teacher.ui.components.EditorialSubTopBar
import uz.farzandim.teacher.ui.components.GradeCircleBadge
import uz.farzandim.teacher.ui.theme.*
import uz.farzandim.teacher.ui.viewmodel.CommentViewModel
import uz.farzandim.teacher.ui.viewmodel.FeedbackViewModel

private val QUICK_TEMPLATES = listOf(
    "Rahmat!",
    "Qayta so'rayman",
    "Uchrashaylik",
    "Darsda faol qatnashdi",
    "Uy vazifasini bajarmagan",
    "Qo'shimcha dars kerak"
)

@Composable
fun CommentScreen(
    gradeId: String,
    studentName: String,
    className: String,
    subjectName: String,
    date: String,
    viewModel: CommentViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val comments by viewModel.comments.collectAsState()
    val commentText by viewModel.commentText.collectAsState()
    val isSubmitting by viewModel.isSubmitting.collectAsState()

    LaunchedEffect(gradeId) { viewModel.setLocalGradeId(gradeId) }
    LaunchedEffect(Unit) {
        viewModel.eventMessage.collectLatest { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
    }

    EditorialChatScaffold(
        title = studentName,
        subtitle = "$className · $subjectName · $date",
        contextBadge = null,
        contextHeadline = "$subjectName · $date",
        inputValue = commentText,
        onInputChange = { viewModel.onCommentTextChange(it) },
        isSending = isSubmitting,
        onSend = { viewModel.submitComment() },
        onBack = onBack
    ) { modifier ->
        if (comments.isEmpty()) {
            EmptyChatPlaceholder(modifier)
        } else {
            LazyColumn(
                modifier = modifier.fillMaxWidth().padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 10.dp)
            ) {
                items(comments, key = { it.localId }) { comment ->
                    Surface(
                        shape = ShapeLg,
                        color = CardBackground,
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(comment.authorName ?: "O'qituvchi", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = OxfordSlate)
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(
                                        imageVector = if (comment.syncStatus == "SYNCED") Icons.Default.CheckCircle else Icons.Default.Schedule,
                                        contentDescription = null,
                                        tint = if (comment.syncStatus == "SYNCED") EmeraldBadge else AmberBadge,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(comment.createdAt.take(16).replace("T", " "), fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = TextMuted)
                                }
                            }
                            Text(comment.content, fontSize = 13.sp, color = TextPrimary, lineHeight = 18.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RemoteGradeChatScreen(
    remoteGradeId: Int,
    studentName: String,
    className: String,
    subjectName: String,
    gradeValue: String,
    date: String,
    viewModel: FeedbackViewModel,
    onBack: () -> Unit
) {
    val comments by viewModel.remoteGradeComments.collectAsState()
    val currentUserId by viewModel.currentUserId.collectAsState()
    val isSending by viewModel.isSending.collectAsState()
    var input by remember { mutableStateOf("") }

    LaunchedEffect(remoteGradeId) { viewModel.loadRemoteGradeComments(remoteGradeId) }

    EditorialChatScaffold(
        title = studentName,
        subtitle = "$className · $subjectName",
        contextBadge = gradeValue.ifBlank { null },
        contextHeadline = "$subjectName · $date",
        inputValue = input,
        onInputChange = { input = it },
        isSending = isSending,
        onSend = {
            viewModel.sendRemoteGradeComment(remoteGradeId, input) { input = "" }
        },
        onBack = onBack
    ) { modifier ->
        if (comments.isEmpty()) {
            EmptyChatPlaceholder(modifier)
        } else {
            LazyColumn(
                modifier = modifier.fillMaxWidth().padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 10.dp)
            ) {
                items(comments, key = { it.id }) { c ->
                    val fromMe = c.authorId == currentUserId
                    ChatBubbleCard(
                        author = c.authorName ?: if (fromMe) "Siz" else "Ota-ona",
                        content = c.content,
                        timestamp = c.createdAt.take(16).replace("T", " "),
                        fromMe = fromMe
                    )
                }
            }
        }
    }
}

@Composable
fun MenuCommentScreen(
    menuDate: String,
    parentId: Int,
    parentName: String,
    viewModel: FeedbackViewModel,
    onBack: () -> Unit
) {
    val comments by viewModel.menuComments.collectAsState()
    val currentUserId by viewModel.currentUserId.collectAsState()
    val isSending by viewModel.isSending.collectAsState()
    var input by remember { mutableStateOf("") }

    LaunchedEffect(menuDate, parentId) { viewModel.loadMenuComments(menuDate, parentId) }

    EditorialChatScaffold(
        title = parentName,
        subtitle = "Taomnoma bo'yicha fikr",
        contextBadge = null,
        contextHeadline = "Taomnoma · $menuDate",
        inputValue = input,
        onInputChange = { input = it },
        isSending = isSending,
        onSend = {
            viewModel.sendMenuComment(menuDate, parentId, input) { input = "" }
        },
        onBack = onBack
    ) { modifier ->
        if (comments.isEmpty()) {
            EmptyChatPlaceholder(modifier)
        } else {
            LazyColumn(
                modifier = modifier.fillMaxWidth().padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 10.dp)
            ) {
                items(comments, key = { it.id }) { c ->
                    val fromMe = c.authorId == currentUserId
                    ChatBubbleCard(
                        author = c.authorName ?: if (fromMe) "Siz" else parentName,
                        content = c.content,
                        timestamp = c.createdAt.take(16).replace("T", " "),
                        fromMe = fromMe
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatBubbleCard(
    author: String,
    content: String,
    timestamp: String,
    fromMe: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (fromMe) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            color = if (fromMe) OxfordSlate else CardBackground,
            border = BorderStroke(1.dp, if (fromMe) OxfordSlate else BorderLight),
            shape = RoundedCornerShape(
                topStart = 14.dp,
                topEnd = 14.dp,
                bottomStart = if (fromMe) 14.dp else 4.dp,
                bottomEnd = if (fromMe) 4.dp else 14.dp
            ),
            modifier = Modifier.widthIn(max = 310.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(author, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = if (fromMe) Color.White.copy(alpha = 0.8f) else OxfordSlate)
                    Text(timestamp, fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = if (fromMe) Color.White.copy(alpha = 0.65f) else TextMuted)
                }
                Text(content, fontSize = 13.sp, color = if (fromMe) Color.White else TextPrimary)
            }
        }
    }
}

@Composable
private fun EmptyChatPlaceholder(modifier: Modifier) {
    Box(modifier = modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Default.Forum, contentDescription = null, tint = BorderMedium, modifier = Modifier.size(44.dp))
            Text("Hali xabarlar yo'q", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextPrimary)
            Text("Pastdagi tezkor tugmalar yoki matn maydoni orqali yozishingiz mumkin", fontSize = 12.sp, color = TextMuted, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun EditorialChatScaffold(
    title: String,
    subtitle: String,
    contextBadge: String?,
    contextHeadline: String,
    inputValue: String,
    onInputChange: (String) -> Unit,
    isSending: Boolean,
    onSend: () -> Unit,
    onBack: () -> Unit,
    content: @Composable (Modifier) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .navigationBarsPadding()
            .imePadding()
    ) {
        EditorialSubTopBar(title = title, subtitle = subtitle, onBack = onBack)

        // Pinned context strip
        Surface(color = CardBackground, border = BorderStroke(1.dp, BorderLight), modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!contextBadge.isNullOrBlank()) {
                    GradeCircleBadge(value = contextBadge, size = 32.dp)
                }
                Text(contextHeadline, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = TextPrimary)
            }
        }

        content(Modifier.weight(1f))

        // Quick reply bar + input
        Surface(color = CardBackground, border = BorderStroke(1.dp, BorderLight), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QUICK_TEMPLATES.forEach { tpl ->
                        Surface(
                            shape = ShapePill,
                            color = AppBackground,
                            border = BorderStroke(1.dp, BorderLight),
                            modifier = Modifier.clickable {
                                val cur = inputValue.trim()
                                onInputChange(if (cur.isEmpty()) tpl else "$cur $tpl")
                            }
                        ) {
                            Text(tpl, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = OxfordSlate, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = inputValue,
                        onValueChange = onInputChange,
                        placeholder = { Text("Xabar yozing…", fontSize = 13.sp) },
                        shape = ShapeLg,
                        maxLines = 3,
                        trailingIcon = {
                            if (inputValue.isNotEmpty()) {
                                IconButton(onClick = { onInputChange("") }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Tozalash", tint = TextMuted, modifier = Modifier.size(18.dp))
                                }
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = ShapeMd,
                        color = if (inputValue.isNotBlank()) HarvardCrimson else BorderMedium,
                        modifier = Modifier.size(48.dp).clickable(enabled = inputValue.isNotBlank() && !isSending) { onSend() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isSending) {
                                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            } else {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Yuborish", tint = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}
