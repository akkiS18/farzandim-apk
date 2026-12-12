package uz.farzandim.parent.ui.screens.books

import android.app.Activity
import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import uz.farzandim.parent.data.local.entity.BookEntity
import uz.farzandim.parent.data.model.ReadingAssignmentDto
import uz.farzandim.parent.ui.components.resolveMediaUrl
import uz.farzandim.parent.ui.theme.*
import uz.farzandim.parent.ui.viewmodel.ParentViewModel
import kotlin.math.abs

private val COVER_GRADIENTS = listOf(
    listOf(Color(0xFF10B981), Color(0xFF065F46)),
    listOf(Color(0xFFF59E0B), Color(0xFF92400E)),
    listOf(Color(0xFFF472B6), Color(0xFF9D174D)),
    listOf(Color(0xFF60A5FA), Color(0xFF1E3A8A)),
    listOf(Color(0xFFEF4444), Color(0xFF7F1D1D)),
    listOf(Color(0xFF6366F1), Color(0xFF1E1B4B))
)

/**
 * Maket `S-Kutubxona.dc.html` & `S-Kitob.dc.html`:
 * Qidiruv bar, kategoriya pilllari, "O'qiyapti / Topshiriq" kartasi,
 * 3-ustunli muqova gridi va `BookDetailBottomSheet`.
 */
@Composable
fun BooksScreen(
    viewModel: ParentViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedChild by viewModel.selectedChild.collectAsState()
    val books by viewModel.books.collectAsState()
    val assignments by viewModel.readingAssignments.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Hammasi") }
    var selectedBook by remember { mutableStateOf<BookEntity?>(null) }

    LaunchedEffect(selectedChild?.id) {
        viewModel.fetchBooks(selectedChild?.classLevel)
        selectedChild?.id?.let { viewModel.fetchReadingAssignments(it) }
    }

    val categories = remember(books) {
        listOf("Hammasi") + books.mapNotNull { it.categoryName?.takeIf { c -> c.isNotBlank() } }.distinct()
    }

    val filteredBooks = remember(books, searchQuery, selectedCategory) {
        books.filter { book ->
            val matchCat = selectedCategory == "Hammasi" || book.categoryName.equals(selectedCategory, ignoreCase = true)
            val q = searchQuery.trim()
            val matchQuery = q.isEmpty() ||
                book.title.contains(q, ignoreCase = true) ||
                book.author.contains(q, ignoreCase = true)
            matchCat && matchQuery
        }
    }

    val pinnedAssignment = remember(assignments) { assignments.firstOrNull() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppBackground)
    ) {
        // White Header with Search & Filter Pills (S-Kutubxona.dc.html)
        Surface(color = CardBackground, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(top = 8.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .offset(x = (-8).dp)
                            .size(44.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Orqaga", tint = Color(0xFF374151))
                    }
                    Text(
                        text = "Kutubxona",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Search input
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(AppBackground)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Outlined.Search, null, tint = TextMuted, modifier = Modifier.size(20.dp))
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (searchQuery.isEmpty()) {
                            Text("Kitob yoki muallif", fontSize = 15.sp, color = TextHint)
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(fontSize = 15.sp, color = TextPrimary),
                            cursorBrush = SolidColor(IndigoPrimary),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Category filter pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        val isSel = selectedCategory == cat
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (isSel) TextPrimary else ChipNeutralBg,
                            modifier = Modifier
                                .height(36.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { selectedCategory = cat }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 14.dp)
                            ) {
                                Text(
                                    text = cat,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isSel) Color.White else Color(0xFF374151)
                                )
                            }
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = BorderLight)

        when {
            isLoading && books.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = IndigoPrimary)
                }
            }

            filteredBooks.isEmpty() && pinnedAssignment == null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Outlined.MenuBook, null, tint = TextHint, modifier = Modifier.size(48.dp))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Kitoblar topilmadi", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                }
            }

            else -> {
                val bookRows = remember(filteredBooks) { filteredBooks.chunked(3) }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (pinnedAssignment != null) {
                        item {
                            PinnedAssignmentCard(
                                assignment = pinnedAssignment,
                                childFirstName = selectedChild?.firstName ?: "Farzand",
                                onClick = {
                                    selectedBook = books.firstOrNull { it.id == pinnedAssignment.bookId } ?: BookEntity(
                                        id = pinnedAssignment.bookId,
                                        title = pinnedAssignment.bookTitle ?: pinnedAssignment.assignmentTitle,
                                        author = pinnedAssignment.bookAuthor ?: "",
                                        description = pinnedAssignment.bookDescription,
                                        coverUrl = pinnedAssignment.coverUrl,
                                        fileUrl = pinnedAssignment.downloadLink,
                                        level = null,
                                        categoryName = pinnedAssignment.categoryName,
                                        location = pinnedAssignment.locationInSchool
                                    )
                                }
                            )
                        }
                    }

                    items(bookRows) { rowBooks ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowBooks.forEach { book ->
                                BookGridTile(
                                    book = book,
                                    onClick = { selectedBook = book },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(3 - rowBooks.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(24.dp)) }
                }
            }
        }
    }

    selectedBook?.let { book ->
        BookDetailBottomSheet(
            book = book,
            onDismiss = { selectedBook = null }
        )
    }
}

@Composable
private fun PinnedAssignmentCard(
    assignment: ReadingAssignmentDto,
    childFirstName: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CardBackground,
        border = BorderStroke(1.dp, IndigoBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BookCoverArt(
                title = assignment.bookTitle ?: assignment.assignmentTitle,
                coverUrl = assignment.coverUrl,
                seed = assignment.bookId,
                modifier = Modifier
                    .width(52.dp)
                    .height(72.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$childFirstName o'qishi uchun",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = IndigoDark
                )
                Text(
                    text = assignment.bookTitle ?: assignment.assignmentTitle,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Muddat: ${assignment.endDate.take(10)}",
                    fontSize = 12.5.sp,
                    color = TextSecondary
                )
                if (!assignment.gradeValue.isNullOrBlank()) {
                    Text(
                        text = "Baho: ${assignment.gradeValue}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = GradeMintText
                    )
                }
            }
        }
    }
}

@Composable
private fun BookGridTile(
    book: BookEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDigital = !book.fileUrl.isNullOrBlank()
    val statusText = when {
        isDigital -> "Elektron"
        !book.location.isNullOrBlank() -> "Kutubxonada"
        else -> book.author
    }
    val statusColor = when {
        isDigital -> IndigoDark
        !book.location.isNullOrBlank() -> GradeMintText
        else -> TextMuted
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        BookCoverArt(
            title = book.title,
            coverUrl = book.coverUrl,
            seed = book.id,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(3f / 4f)
        )
        Text(
            text = book.title,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = TextPrimary,
            maxLines = 2,
            lineHeight = 16.sp,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = statusText,
            fontSize = 12.sp,
            color = statusColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun BookCoverArt(
    title: String,
    coverUrl: String?,
    seed: Int,
    modifier: Modifier = Modifier
) {
    val palette = COVER_GRADIENTS[abs(seed) % COVER_GRADIENTS.size]
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Brush.linearGradient(palette)),
        contentAlignment = Alignment.Center
    ) {
        // Spine shadow on the left edge
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxHeight()
                .width(5.dp)
                .background(Color.Black.copy(alpha = 0.2f))
        )
        if (!coverUrl.isNullOrBlank()) {
            AsyncImage(
                model = resolveMediaUrl(coverUrl),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = title.take(18),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(10.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BookDetailBottomSheet(
    book: BookEntity,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isDigital = !book.fileUrl.isNullOrBlank()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CardBackground,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(36.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(BorderMedium)
                    .align(Alignment.CenterHorizontally)
            )

            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                BookCoverArt(
                    title = book.title,
                    coverUrl = book.coverUrl,
                    seed = book.id,
                    modifier = Modifier
                        .width(96.dp)
                        .height(132.dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(book.title, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    if (book.author.isNotBlank()) {
                        Text(book.author, fontSize = 14.sp, color = TextSecondary)
                    }
                    Row(
                        modifier = Modifier.padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (isDigital) "Elektron kitob" else "Maktab kutubxonasi",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = GradeMintText,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(GradeMintBg)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                        if (book.level != null) {
                            Text(
                                text = "${book.level}-sinf",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF374151),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(ChipNeutralBg)
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            if (!book.description.isNullOrBlank()) {
                Text(book.description, fontSize = 14.sp, color = Color(0xFF374151))
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CardBackground,
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (!book.location.isNullOrBlank()) {
                        BookMetaRow("Olish joyi", book.location)
                        if (!book.categoryName.isNullOrBlank()) HorizontalDivider(color = BorderLight)
                    }
                    if (!book.categoryName.isNullOrBlank()) {
                        BookMetaRow("Bo'lim", book.categoryName)
                    }
                }
            }

            Button(
                onClick = {
                    val link = book.fileUrl
                    if (!link.isNullOrBlank()) {
                        val url = resolveMediaUrl(link)
                        try {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                                addCategory(Intent.CATEGORY_BROWSABLE)
                                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(intent)
                        } catch (_: Exception) {
                            Toast.makeText(context, url, Toast.LENGTH_LONG).show()
                        }
                    } else {
                        onDismiss()
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    text = if (isDigital) "O'qish / Yuklab olish" else "Tushunarli",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun BookMetaRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 14.sp, color = TextMuted)
        Spacer(modifier = Modifier.width(12.dp))
        Text(value, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
    }
}
