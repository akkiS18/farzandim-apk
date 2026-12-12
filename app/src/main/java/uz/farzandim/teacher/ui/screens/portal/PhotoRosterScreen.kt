package uz.farzandim.teacher.ui.screens.portal

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import uz.farzandim.teacher.data.model.TenantUserDto
import uz.farzandim.teacher.ui.components.*
import uz.farzandim.teacher.ui.theme.*
import uz.farzandim.teacher.ui.viewmodel.PhotoRosterViewModel
import uz.farzandim.teacher.util.resolveMediaUrl
import java.util.Locale

enum class PhotoFilterMode {
    ALL, WITH_PHOTO, WITHOUT_PHOTO
}

fun filterPhotoRosterStudents(
    students: List<TenantUserDto>,
    mode: PhotoFilterMode
): List<TenantUserDto> = when (mode) {
    PhotoFilterMode.ALL -> students
    PhotoFilterMode.WITH_PHOTO -> students.filter { !it.photoUrl.isNullOrBlank() }
    PhotoFilterMode.WITHOUT_PHOTO -> students.filter { it.photoUrl.isNullOrBlank() }
}

@Composable
fun PhotoRosterScreen(
    viewModel: PhotoRosterViewModel,
    onBack: () -> Unit
) {
    val classes by viewModel.classes.collectAsState()
    val selectedClassId by viewModel.selectedClassId.collectAsState()
    val students by viewModel.students.collectAsState()
    val baseUrl by viewModel.baseUrl.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    var filterMode by remember { mutableStateOf(PhotoFilterMode.ALL) }
    var practiceMode by remember { mutableStateOf(false) }
    var viewerStartIndex by remember { mutableStateOf<Int?>(null) }

    val curClass = classes.find { it.id == selectedClassId }
    val withPhotoCount = remember(students) { students.count { !it.photoUrl.isNullOrBlank() } }
    val withoutPhotoCount = remember(students) { students.count { it.photoUrl.isNullOrBlank() } }
    val filteredStudents = remember(students, filterMode) {
        filterPhotoRosterStudents(students, filterMode)
    }

    BackHandler(enabled = viewerStartIndex != null || practiceMode) {
        when {
            viewerStartIndex != null -> viewerStartIndex = null
            practiceMode -> practiceMode = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .navigationBarsPadding()
    ) {
        if (practiceMode) {
            PracticeFlashcardMode(
                className = curClass?.name ?: "",
                students = students,
                baseUrl = baseUrl,
                onExit = { practiceMode = false }
            )
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                EditorialSubTopBar(
                    title = "Tabel rasm",
                    subtitle = "${curClass?.name ?: ""} · ${students.size} o'quvchi",
                    onBack = onBack,
                    actions = {
                        if (students.isNotEmpty()) {
                            TextButton(onClick = { practiceMode = true }) {
                                Icon(Icons.Default.School, contentDescription = null, tint = HarvardCrimson, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Mashq", color = HarvardCrimson, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                )

                Surface(color = CardBackground, border = BorderStroke(1.dp, BorderLight)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            classes.forEach { cls ->
                                FilterChipButton(cls.name, cls.id == selectedClassId) {
                                    viewModel.selectClass(cls.id)
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChipButton("Barchasi (${students.size})", filterMode == PhotoFilterMode.ALL) {
                                filterMode = PhotoFilterMode.ALL
                            }
                            FilterChipButton("Rasmli ($withPhotoCount)", filterMode == PhotoFilterMode.WITH_PHOTO) {
                                filterMode = PhotoFilterMode.WITH_PHOTO
                            }
                            FilterChipButton("Rasmsiz ($withoutPhotoCount)", filterMode == PhotoFilterMode.WITHOUT_PHOTO) {
                                filterMode = PhotoFilterMode.WITHOUT_PHOTO
                            }
                        }
                    }
                }

                when {
                    isLoading && students.isEmpty() -> {
                        SkeletonList(count = 4, modifier = Modifier.padding(16.dp))
                    }
                    filteredStudents.isEmpty() -> {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Person, contentDescription = null, tint = TextMuted, modifier = Modifier.size(40.dp))
                                Text("O'quvchilar topilmadi", fontSize = 13.sp, color = TextMuted)
                            }
                        }
                    }
                    else -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentPadding = PaddingValues(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(filteredStudents, key = { _, s -> s.realStudentId }) { idx, student ->
                                val initials = "${student.lastName.firstOrNull() ?: ""}${student.firstName.firstOrNull() ?: ""}".uppercase()
                                val photoUri = resolveMediaUrl(baseUrl, student.photoUrl)
                                Surface(
                                    shape = ShapeLg,
                                    color = OxfordSlateLight,
                                    border = BorderStroke(1.dp, BorderLight),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(0.75f)
                                        .clickable { viewerStartIndex = idx }
                                ) {
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        Box(
                                            modifier = Modifier.fillMaxSize().background(OxfordSlateLight),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(initials, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = OxfordSlate)
                                        }
                                        if (photoUri != null) {
                                            AsyncImage(
                                                model = photoUri,
                                                contentDescription = student.fullName,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .fillMaxWidth()
                                                .background(
                                                    Brush.verticalGradient(
                                                        listOf(Color.Transparent, Color(0xCC0B1120))
                                                    )
                                                )
                                                .padding(horizontal = 6.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = "${idx + 1}. ${student.lastName} ${student.firstName}",
                                                color = Color.White,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                lineHeight = 12.sp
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

        if (viewerStartIndex != null && filteredStudents.isNotEmpty()) {
            PhotoRosterFullscreenViewer(
                students = filteredStudents,
                initialIndex = viewerStartIndex!!.coerceIn(0, filteredStudents.lastIndex),
                classNameFallback = curClass?.name ?: "",
                baseUrl = baseUrl,
                onDismiss = { viewerStartIndex = null }
            )
        }
    }
}

@Composable
private fun PracticeFlashcardMode(
    className: String,
    students: List<TenantUserDto>,
    baseUrl: String,
    onExit: () -> Unit
) {
    val basePool = remember(students) {
        val withPhoto = students.filter { !it.photoUrl.isNullOrBlank() }
        withPhoto.ifEmpty { students }
    }
    var deck by remember(basePool) { mutableStateOf(basePool.shuffled()) }
    var index by remember(deck) { mutableIntStateOf(0) }
    var revealed by remember(index, deck) { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
    ) {
        EditorialSubTopBar(
            title = "Mashq rejimi",
            subtitle = if (deck.isEmpty()) className else "$className · ${index + 1} / ${deck.size}",
            onBack = onExit,
            actions = {
                TextButton(onClick = {
                    deck = basePool.shuffled()
                    index = 0
                    revealed = false
                }) {
                    Icon(Icons.Default.Shuffle, contentDescription = null, tint = OxfordSlate, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Aralashtirish", color = OxfordSlate, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        )

        if (deck.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("Mashq uchun o'quvchilar yo'q", color = TextMuted)
            }
        } else {
            val student = deck[index]
            val photoUri = resolveMediaUrl(baseUrl, student.photoUrl)
            val initials = "${student.lastName.firstOrNull() ?: ""}${student.firstName.firstOrNull() ?: ""}".uppercase()
            val progress = (index + 1).toFloat() / deck.size.toFloat()

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(4.dp),
                color = HarvardCrimson,
                trackColor = OxfordSlateLight
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    shape = ShapeLg,
                    color = CardBackground,
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier
                        .fillMaxWidth(0.76f)
                        .aspectRatio(0.75f)
                        .clickable { revealed = !revealed }
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier.fillMaxSize().background(OxfordSlateLight),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(initials, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 44.sp, color = OxfordSlate)
                        }
                        if (photoUri != null) {
                            AsyncImage(
                                model = photoUri,
                                contentDescription = "O'quvchi rasmi",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))

                if (revealed) {
                    Text(
                        text = student.fullName,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = TextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${student.className ?: className} sinf",
                        fontSize = 13.sp,
                        color = TextMuted
                    )
                } else {
                    Surface(
                        shape = ShapePill,
                        color = OxfordSlateLight,
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier.clickable { revealed = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Visibility, contentDescription = null, tint = OxfordSlate, modifier = Modifier.size(18.dp))
                            Text("Ismni ko'rsatish", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = OxfordSlate)
                        }
                    }
                }
            }

            Surface(color = CardBackground, border = BorderStroke(1.dp, BorderLight)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    EditorialButton(
                        text = "Oldingi",
                        style = EditorialButtonStyle.OUTLINE,
                        enabled = index > 0,
                        onClick = { if (index > 0) index-- },
                        modifier = Modifier.weight(1f)
                    )
                    if (index < deck.lastIndex) {
                        EditorialButton(
                            text = "Keyingi",
                            style = EditorialButtonStyle.CRIMSON,
                            onClick = { index++ },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        EditorialButton(
                            text = "Tugatish",
                            style = EditorialButtonStyle.OXFORD,
                            onClick = onExit,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PhotoRosterFullscreenViewer(
    students: List<TenantUserDto>,
    initialIndex: Int,
    classNameFallback: String,
    baseUrl: String,
    onDismiss: () -> Unit
) {
    val pagerState = rememberPagerState(initialPage = initialIndex) { students.size }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B1120))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val st = students[page]
            val photoUri = resolveMediaUrl(baseUrl, st.photoUrl)
            val initials = "${st.lastName.firstOrNull() ?: ""}${st.firstName.firstOrNull() ?: ""}".uppercase()
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 64.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    shape = ShapeLg,
                    color = OxfordSlate,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.75f)
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(initials, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 54.sp, color = Color.White)
                        if (photoUri != null) {
                            AsyncImage(
                                model = photoUri,
                                contentDescription = st.fullName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    text = st.fullName,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${st.className ?: classNameFallback} sinf",
                    fontSize = 13.sp,
                    color = Color(0xFF94A3B8)
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val pCount = st.parentsCount ?: 0
                    EditorialTag(
                        text = if (pCount > 0) "$pCount vasiy" else "Vasiysiz",
                        fg = Color.White,
                        bg = Color(0xFF1E293B),
                        border = Color(0xFF334155)
                    )
                    st.avgGrade?.let { avg ->
                        EditorialTag(
                            text = "O'rtacha: ${String.format(Locale.US, "%.1f", avg)}",
                            fg = Color(0xFF86EFAC),
                            bg = Color(0xFF14532D),
                            border = Color(0xFF166534)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(shape = ShapePill, color = Color(0xFF1E293B)) {
                Text(
                    text = "${pagerState.currentPage + 1} / ${students.size}",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.clip(CircleShape).background(Color(0xFF1E293B))
            ) {
                Icon(Icons.Default.Close, contentDescription = "Yopish", tint = Color.White)
            }
        }
    }
}
