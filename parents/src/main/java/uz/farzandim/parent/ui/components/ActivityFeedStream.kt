package uz.farzandim.parent.ui.components

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import uz.farzandim.parent.BuildConfig
import uz.farzandim.parent.data.local.entity.AnnouncementEntity
import uz.farzandim.parent.data.model.PollOptionDto
import uz.farzandim.parent.ui.theme.*
import kotlin.math.roundToInt

private val gson = Gson()

fun parseAnnouncementImages(json: String?): List<String> {
    if (json.isNullOrBlank() || json == "null") return emptyList()
    return try {
        val type = object : TypeToken<List<String>>() {}.type
        gson.fromJson<List<String>>(json, type).orEmpty().filter { it.isNotBlank() }
    } catch (_: Exception) {
        emptyList()
    }
}

fun parsePollOptions(json: String?): List<PollOptionDto> {
    if (json.isNullOrBlank() || json == "null") return emptyList()
    return try {
        val type = object : TypeToken<List<PollOptionDto>>() {}.type
        gson.fromJson<List<PollOptionDto>>(json, type).orEmpty()
    } catch (_: Exception) {
        emptyList()
    }
}

fun resolveMediaUrl(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) return trimmed
    val base = BuildConfig.BASE_URL.trimEnd('/')
    return "$base/${trimmed.trimStart('/')}"
}

/**
 * Maket `S-Elonlar.dc.html`:
 * O'qilmagan e'lonlarda `#C7D2FE` chegara + ko'k nuqta, 2-ustunli rasm kollaji (`+N`),
 * so'rovnoma badge + ovozlar soni, va bosganda `S-Elon` / `S-Sorov` / `S-Rasm` ochilishi.
 */
@Composable
fun ActivityFeedStream(
    announcements: List<AnnouncementEntity>,
    readAnnouncementIds: Set<Int> = emptySet(),
    onVotePoll: (announcementId: Int, optionId: Int) -> Unit,
    onOpenDetail: (AnnouncementEntity) -> Unit,
    onOpenGallery: (images: List<String>, startIndex: Int, title: String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (announcements.isEmpty()) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(IndigoContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.Campaign, null, tint = IndigoPrimary, modifier = Modifier.size(44.dp))
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text("Hali e'lonlar yo'q", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Maktab yoki sinf rahbari yangi e'lon joylashtirsa, shu yerda ko'rinadi.",
                fontSize = 14.sp,
                color = TextSecondary
            )
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        itemsIndexed(announcements, key = { _, a -> a.id }) { _, ann ->
            val isUnread = ann.id !in readAnnouncementIds
            AnnouncementFeedCard(
                announcement = ann,
                isUnread = isUnread,
                onClick = { onOpenDetail(ann) },
                onImageClick = { imgs, startIdx ->
                    onOpenGallery(imgs, startIdx, ann.title)
                }
            )
        }
        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

@Composable
private fun AnnouncementFeedCard(
    announcement: AnnouncementEntity,
    isUnread: Boolean,
    onClick: () -> Unit,
    onImageClick: (List<String>, Int) -> Unit
) {
    val images = remember(announcement.imageUrlsJson) {
        parseAnnouncementImages(announcement.imageUrlsJson).map(::resolveMediaUrl)
    }
    val pollOptions = remember(announcement.pollOptionsJson) {
        parsePollOptions(announcement.pollOptionsJson)
    }
    val totalVotes = remember(pollOptions) { pollOptions.sumOf { it.votesCount } }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CardBackground,
        border = BorderStroke(1.dp, if (isUnread) IndigoBorder else BorderLight),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Meta row: Badge + Author + Date + Unread dot
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (announcement.isPoll) {
                    Text(
                        text = "So'rovnoma",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = IndigoDark,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(IndigoContainer)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                val metaText = listOfNotNull(
                    announcement.authorName?.takeIf { it.isNotBlank() } ?: "Maktab",
                    announcement.createdAt?.take(10)
                ).joinToString(" · ")
                Text(
                    text = metaText,
                    fontSize = 12.5.sp,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (isUnread) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(IndigoPrimary)
                    )
                }
            }

            Text(
                text = announcement.title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )

            if (announcement.isPoll && pollOptions.isNotEmpty()) {
                Text(
                    text = "${pollOptions.size} ta variant · $totalVotes ovoz",
                    fontSize = 13.5.sp,
                    color = TextSecondary
                )
            } else if (announcement.content.isNotBlank()) {
                Text(
                    text = announcement.content,
                    fontSize = 14.sp,
                    color = TextSecondary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Image Collage (S-Elonlar.dc.html)
            if (images.isNotEmpty()) {
                AnnouncementImageCollage(
                    images = images,
                    onImageClick = { idx -> onImageClick(images, idx) }
                )
            }
        }
    }
}

@Composable
private fun AnnouncementImageCollage(
    images: List<String>,
    onImageClick: (Int) -> Unit
) {
    when (images.size) {
        1 -> {
            AsyncImage(
                model = images[0],
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ChipNeutralBg)
                    .clickable { onImageClick(0) }
            )
        }

        2 -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(128.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                images.take(2).forEachIndexed { idx, url ->
                    AsyncImage(
                        model = url,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(10.dp))
                            .background(ChipNeutralBg)
                            .clickable { onImageClick(idx) }
                    )
                }
            }
        }

        else -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(136.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AsyncImage(
                    model = images[0],
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .weight(2f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(10.dp))
                        .background(ChipNeutralBg)
                        .clickable { onImageClick(0) }
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AsyncImage(
                        model = images[1],
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(ChipNeutralBg)
                            .clickable { onImageClick(1) }
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(TextPrimary)
                            .clickable { onImageClick(2) }
                    ) {
                        AsyncImage(
                            model = images[2],
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (images.size > 3) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color(0x991F2937)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "+${images.size - 2}",
                                    fontSize = 15.sp,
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
}

/**
 * Maket `S-Elon.dc.html` & `S-Sorov.dc.html` batafsil ko'rinish.
 */
@Composable
fun AnnouncementDetailScreen(
    announcement: AnnouncementEntity,
    onBack: () -> Unit,
    onVotePoll: (optionId: Int) -> Unit,
    onOpenGallery: (images: List<String>, startIndex: Int, title: String) -> Unit
) {
    val context = LocalContext.current
    val images = remember(announcement.imageUrlsJson) {
        parseAnnouncementImages(announcement.imageUrlsJson).map(::resolveMediaUrl)
    }
    val pollOptions = remember(announcement.pollOptionsJson) {
        parsePollOptions(announcement.pollOptionsJson)
    }
    val totalVotes = remember(pollOptions) { pollOptions.sumOf { it.votesCount } }
    val votedId = announcement.userVotedOptionId ?: pollOptions.firstOrNull { it.userVoted == true }?.id

    val authorName = announcement.authorName?.takeIf { it.isNotBlank() } ?: "Maktab ma'muriyati"
    val initials = authorName.trim().split(" ").filter { it.isNotBlank() }
        .take(2).joinToString("") { it.first().uppercaseChar().toString() }
        .ifEmpty { "M" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CardBackground)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Orqaga", tint = Color(0xFF374151))
            }
            Spacer(modifier = Modifier.weight(1f))
            IconButton(
                onClick = {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "${announcement.title}\n\n${announcement.content}")
                    }
                    context.startActivity(Intent.createChooser(intent, "E'lonni ulashish"))
                },
                modifier = Modifier.size(44.dp)
            ) {
                Icon(Icons.Outlined.Share, "Ulashish", tint = Color(0xFF374151))
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (announcement.isPoll) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "So'rovnoma",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = IndigoDark,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(IndigoContainer)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                    Text(
                        text = listOfNotNull(authorName, announcement.createdAt?.take(10)).joinToString(" · "),
                        fontSize = 12.5.sp,
                        color = TextMuted
                    )
                }
            }

            Text(
                text = announcement.title,
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                lineHeight = 29.sp
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(IndigoPrimary),
                    contentAlignment = Alignment.Center
                ) {
                    Text(initials, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
                Column {
                    Text(authorName, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
                    Text(announcement.createdAt?.take(16)?.replace("T", ", ") ?: "", fontSize = 12.5.sp, color = TextMuted)
                }
            }

            if (announcement.content.isNotBlank()) {
                Text(
                    text = announcement.content,
                    fontSize = 15.sp,
                    lineHeight = 23.sp,
                    color = Color(0xFF374151)
                )
            }

            if (images.isNotEmpty()) {
                AnnouncementImageCollage(
                    images = images,
                    onImageClick = { idx -> onOpenGallery(images, idx, announcement.title) }
                )
            }

            // Interactive Poll section (S-Sorov.dc.html)
            if (announcement.isPoll && pollOptions.isNotEmpty()) {
                if (votedId != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = GradeMintBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Check, null, tint = GradeMintText, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Ovozingiz qabul qilindi",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = GradeMintText
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    pollOptions.forEach { opt ->
                        val isMyVote = votedId == opt.id
                        val pct = when {
                            opt.percentage != null -> opt.percentage.roundToInt().coerceIn(0, 100)
                            totalVotes > 0 -> ((opt.votesCount * 100.0) / totalVotes).roundToInt().coerceIn(0, 100)
                            else -> 0
                        }
                        val fillFraction = if (votedId != null) pct / 100f else 0f

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .border(
                                    width = if (isMyVote) 2.dp else 1.dp,
                                    color = if (isMyVote) IndigoPrimary else BorderLight,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable(enabled = votedId == null) { onVotePoll(opt.id) }
                        ) {
                            if (votedId != null && fillFraction > 0f) {
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .fillMaxWidth(fillFraction)
                                        .background(if (isMyVote) IndigoContainer else ChipNeutralBg)
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (isMyVote) {
                                        Icon(Icons.Default.Check, null, tint = IndigoPrimary, modifier = Modifier.size(16.dp))
                                    }
                                    Text(
                                        text = opt.text,
                                        fontSize = 14.sp,
                                        fontWeight = if (isMyVote) FontWeight.Bold else FontWeight.Medium,
                                        color = TextPrimary
                                    )
                                }
                                if (votedId != null) {
                                    Text(
                                        text = "$pct%",
                                        fontSize = 14.sp,
                                        fontWeight = if (isMyVote) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isMyVote) TextPrimary else TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                Text(
                    text = "$totalVotes ovoz · natija har ovozdan keyin yangilanadi",
                    fontSize = 13.sp,
                    color = TextSecondary
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

/**
 * Maket `S-Rasm.dc.html`: To'liq ekranli rasm ko'ruvchi (`HorizontalPager` + ikki barmoq zoom).
 */
@Composable
fun FullscreenImageViewer(
    images: List<String>,
    initialIndex: Int,
    title: String,
    onDismiss: () -> Unit
) {
    val pagerState = rememberPagerState(initialPage = initialIndex.coerceIn(0, (images.size - 1).coerceAtLeast(0))) {
        images.size
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0B0B12))
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss, modifier = Modifier.size(44.dp)) {
                    Icon(Icons.Default.Close, "Yopish", tint = Color.White)
                }
                Text(
                    text = "${pagerState.currentPage + 1} / ${images.size}",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White,
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Spacer(modifier = Modifier.size(44.dp))
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                var scale by remember(page) { mutableFloatStateOf(1f) }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(page) {
                            detectTransformGestures { _, _, zoom, _ ->
                                scale = (scale * zoom).coerceIn(1f, 3f)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = images[page],
                        contentDescription = title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer(scaleX = scale, scaleY = scale)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(title, fontSize = 14.5.sp, fontWeight = FontWeight.Medium, color = Color.White)
                Text("Ikki barmoq bilan kattalashtiring.", fontSize = 12.5.sp, color = BorderMedium)
            }
        }
    }
}
