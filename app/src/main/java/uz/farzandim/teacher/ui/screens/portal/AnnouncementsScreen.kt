package uz.farzandim.teacher.ui.screens.portal

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.collectLatest
import uz.farzandim.teacher.data.model.AnnouncementDto
import uz.farzandim.teacher.data.model.CreateAnnouncementRequest
import uz.farzandim.teacher.data.model.PollNonVoterDto
import uz.farzandim.teacher.ui.components.*
import uz.farzandim.teacher.ui.theme.*
import uz.farzandim.teacher.ui.viewmodel.AnnouncementsViewModel

@Composable
fun AnnouncementsScreen(
    viewModel: AnnouncementsViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val announcements by viewModel.announcements.collectAsState()
    val classes by viewModel.classes.collectAsState()
    val currentUserId by viewModel.currentUserId.collectAsState()
    val voters by viewModel.voters.collectAsState()
    val nonVoters by viewModel.nonVoters.collectAsState()
    val isReminding by viewModel.isReminding.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isSaving by viewModel.isSaving.collectAsState()

    var filterMode by remember { mutableIntStateOf(0) } // 0=All, 1=Mine, 2=Polls, 3=Drafts
    var showCreate by remember { mutableStateOf(false) }
    var pollResultsTarget by remember { mutableStateOf<AnnouncementDto?>(null) }

    LaunchedEffect(Unit) {
        viewModel.refresh()
        viewModel.toast.collectLatest { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
    }

    BackHandler(enabled = showCreate || pollResultsTarget != null) {
        when {
            pollResultsTarget != null -> pollResultsTarget = null
            showCreate -> showCreate = false
        }
    }

    val filtered = remember(announcements, filterMode, currentUserId) {
        announcements.filter { a ->
            when (filterMode) {
                1 -> a.authorId == currentUserId
                2 -> a.isPoll
                3 -> a.isDraft
                else -> true
            }
        }
    }

    when {
        pollResultsTarget != null -> {
            val a = pollResultsTarget!!
            LaunchedEffect(a.id) {
                viewModel.loadPollVoters(a.id)
                viewModel.trackView(a.id)
            }
            PollResultsView(
                announcement = a,
                voters = voters,
                nonVoters = nonVoters,
                isLoading = isLoading,
                isReminding = isReminding,
                onRemindNonVoters = { viewModel.remindPollNonVoters(a.id) },
                onBack = { pollResultsTarget = null }
            )
        }
        showCreate -> {
            CreateAnnouncementView(
                classes = classes.map { it.id to it.name },
                isSaving = isSaving,
                onBack = { showCreate = false },
                onSubmit = { req ->
                    viewModel.createAnnouncement(req) { showCreate = false }
                }
            )
        }
        else -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AppBackground)
                    .navigationBarsPadding()
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    EditorialSubTopBar(
                        title = "E'lonlar",
                        subtitle = "E'lonlar va so'rovnomalar",
                        onBack = onBack
                    )

                    Surface(color = CardBackground, border = BorderStroke(1.dp, BorderLight)) {
                        val draftCount = announcements.count { it.isDraft }
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChipButton("Barchasi", filterMode == 0) { filterMode = 0 }
                            FilterChipButton("Mening e'lonlarim", filterMode == 1) { filterMode = 1 }
                            FilterChipButton("So'rovnomalar", filterMode == 2) { filterMode = 2 }
                            FilterChipButton("Qoralamalar ($draftCount)", filterMode == 3) { filterMode = 3 }
                        }
                    }

                    if (isLoading && announcements.isEmpty()) {
                        SkeletonList(count = 4, modifier = Modifier.padding(16.dp))
                    } else if (filtered.isEmpty()) {
                        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text("E'lonlar hozircha yo'q", fontSize = 13.sp, color = TextMuted)
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 84.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(filtered, key = { it.id }) { a ->
                                val isMine = a.authorId == currentUserId
                                val totalVotes = a.pollOptions?.sumOf { it.voteCount } ?: 0
                                Surface(
                                    shape = ShapeLg,
                                    color = CardBackground,
                                    border = BorderStroke(1.dp, if (a.isDraft) AmberBadgeBorder else BorderLight),
                                    modifier = Modifier.fillMaxWidth().clickable { viewModel.trackView(a.id) }
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                EditorialTag(
                                                    text = if (a.isPoll) "So'rovnoma" else "E'lon",
                                                    fg = if (a.isPoll) BlueBadge else OxfordSlate,
                                                    bg = if (a.isPoll) BlueBadgeBg else OxfordSlateLight,
                                                    border = if (a.isPoll) BlueBadgeBorder else BorderLight
                                                )
                                                if (a.isDraft) {
                                                    EditorialTag("Qoralama", AmberBadge, AmberBadgeBg, AmberBadgeBorder)
                                                }
                                                if (!isMine) {
                                                    EditorialTag("Faqat kuzatuv", TextMuted, AppBackground, BorderLight)
                                                }
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Text("👁 ${a.viewsCount}", fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = TextMuted)
                                                Text(a.createdAt.take(10), fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = TextMuted)
                                            }
                                        }

                                        Text(a.title, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = TextPrimary)
                                        Text(a.content, fontSize = 13.sp, color = TextSecondary)

                                        if (a.isPoll && !a.pollOptions.isNullOrEmpty()) {
                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                a.pollOptions.forEach { opt ->
                                                    val pct = if (totalVotes > 0) (opt.voteCount * 100) / totalVotes else 0
                                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                            Text(opt.optionText, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                                            Text("$pct%", fontFamily = FontFamily.Monospace, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = OxfordSlate)
                                                        }
                                                        Box(modifier = Modifier.fillMaxWidth().height(5.dp).background(BorderLight)) {
                                                            Box(modifier = Modifier.fillMaxWidth(pct / 100f).fillMaxHeight().background(OxfordSlate))
                                                        }
                                                    }
                                                }
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text("$totalVotes ta ovoz", fontSize = 11.sp, color = TextMuted)
                                                Text(
                                                    text = "NATIJALAR →",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = HarvardCrimson,
                                                    modifier = Modifier.clickable { pollResultsTarget = a }
                                                )
                                            }
                                        } else {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(a.authorName ?: "", fontSize = 11.sp, color = TextMuted)
                                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    if (a.sendWeb) EditorialTag("Web", OxfordSlate, OxfordSlateLight, BorderLight)
                                                    if (a.sendTelegram) EditorialTag("TG", EmeraldBadge, EmeraldBadgeBg, EmeraldBadgeBorder)
                                                }
                                            }
                                        }

                                        if (a.isDraft && isMine) {
                                            EditorialButton(
                                                text = "Nashr qilish",
                                                style = EditorialButtonStyle.CRIMSON,
                                                compact = true,
                                                isLoading = isSaving,
                                                onClick = { viewModel.publishAnnouncement(a.id) },
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                ExtendedFloatingActionButton(
                    onClick = { showCreate = true },
                    containerColor = HarvardCrimson,
                    contentColor = Color.White,
                    shape = ShapeLg,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
                    icon = { Icon(Icons.Default.Add, contentDescription = null, tint = Color.White) },
                    text = { Text("YANGI E'LON", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White) }
                )
            }
        }
    }
}

@Composable
private fun CreateAnnouncementView(
    classes: List<Pair<Int, String>>,
    isSaving: Boolean,
    onBack: () -> Unit,
    onSubmit: (CreateAnnouncementRequest) -> Unit
) {
    var typeIdx by remember { mutableIntStateOf(0) } // 0=Oddiy e'lon, 1=So'rovnoma
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var sendWeb by remember { mutableStateOf(true) }
    var sendTelegram by remember { mutableStateOf(true) }
    val options = remember { mutableStateListOf("", "") }
    val selectedClassIds = remember { mutableStateListOf<Int>() }

    LaunchedEffect(classes) {
        if (selectedClassIds.isEmpty() && classes.isNotEmpty()) {
            selectedClassIds.add(classes.first().first)
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(AppBackground).navigationBarsPadding()) {
        EditorialSubTopBar(title = "Yangi e'lon", onBack = onBack)

        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            EditorialSegmentedControl(
                options = listOf("Oddiy e'lon", "So'rovnoma"),
                selectedIndex = typeIdx,
                onSelect = { typeIdx = it }
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Sarlavha *") },
                singleLine = true,
                shape = ShapeMd,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                label = { Text("Batafsil matn *") },
                minLines = 3,
                maxLines = 6,
                shape = ShapeMd,
                modifier = Modifier.fillMaxWidth()
            )

            Surface(shape = ShapeLg, color = CardBackground, border = BorderStroke(1.dp, BorderLight), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("YUBORISH KANALLARI", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Web / Ilova", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Switch(checked = sendWeb, onCheckedChange = { sendWeb = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Telegram bot", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Switch(checked = sendTelegram, onCheckedChange = { sendTelegram = it })
                    }
                }
            }

            if (typeIdx == 1) {
                Text("VARIANTLAR *", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                options.forEachIndexed { idx, opt ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = opt,
                            onValueChange = { options[idx] = it },
                            placeholder = { Text("${idx + 1}-variant") },
                            singleLine = true,
                            shape = RoundedCornerShape(0.dp),
                            modifier = Modifier.weight(1f)
                        )
                        if (options.size > 2) {
                            IconButton(onClick = { options.removeAt(idx) }) {
                                Icon(Icons.Default.Close, contentDescription = "O'chirish", tint = TextMuted)
                            }
                        }
                    }
                }
                TextButton(onClick = { options.add("") }) {
                    Text("+ Variant qo'shish", fontWeight = FontWeight.Bold, color = HarvardCrimson)
                }
            }

            Text("KIMLARGA YUBORILADI * (${selectedClassIds.size} sinf)", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted)
            Surface(color = CardBackground, border = BorderStroke(1.dp, BorderLight), modifier = Modifier.fillMaxWidth()) {
                Column {
                    classes.forEach { (cid, cname) ->
                        val on = cid in selectedClassIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (on) selectedClassIds.remove(cid) else selectedClassIds.add(cid)
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = on,
                                onCheckedChange = {
                                    if (it) selectedClassIds.add(cid) else selectedClassIds.remove(cid)
                                }
                            )
                            Text("$cname sinfi (butun sinf)", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }

        Surface(color = CardBackground, border = BorderStroke(1.dp, BorderLight)) {
            Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val cleanOpts = options.map { it.trim() }.filter { it.isNotBlank() }
                val valid = title.isNotBlank() && content.isNotBlank() && selectedClassIds.isNotEmpty() &&
                    (typeIdx == 0 || cleanOpts.size >= 2)
                EditorialButton(
                    text = "Qoralama",
                    style = EditorialButtonStyle.OUTLINE,
                    enabled = valid,
                    isLoading = isSaving,
                    onClick = {
                        onSubmit(
                            CreateAnnouncementRequest(
                                title = title.trim(),
                                content = content.trim(),
                                classIds = selectedClassIds.toList(),
                                isPoll = typeIdx == 1,
                                options = if (typeIdx == 1) cleanOpts else null,
                                isDraft = true,
                                sendWeb = sendWeb,
                                sendTelegram = sendTelegram
                            )
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
                EditorialButton(
                    text = "Nashr qilish",
                    style = EditorialButtonStyle.CRIMSON,
                    enabled = valid,
                    isLoading = isSaving,
                    onClick = {
                        onSubmit(
                            CreateAnnouncementRequest(
                                title = title.trim(),
                                content = content.trim(),
                                classIds = selectedClassIds.toList(),
                                isPoll = typeIdx == 1,
                                options = if (typeIdx == 1) cleanOpts else null,
                                isDraft = false,
                                sendWeb = sendWeb,
                                sendTelegram = sendTelegram
                            )
                        )
                    },
                    modifier = Modifier.weight(1.4f)
                )
            }
        }
    }
}

@Composable
private fun PollResultsView(
    announcement: AnnouncementDto,
    voters: List<uz.farzandim.teacher.data.model.PollVoterDto>,
    nonVoters: List<PollNonVoterDto>,
    isLoading: Boolean,
    isReminding: Boolean,
    onRemindNonVoters: () -> Unit,
    onBack: () -> Unit
) {
    val totalVotes = announcement.pollOptions?.sumOf { it.voteCount } ?: voters.size
    var tabIdx by remember { mutableIntStateOf(0) } // 0=Ovoz berganlar, 1=Bermaganlar

    Column(modifier = Modifier.fillMaxSize().background(AppBackground).navigationBarsPadding()) {
        EditorialSubTopBar(
            title = "Natijalar",
            subtitle = announcement.title,
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Surface(shape = ShapeLg, color = CardBackground, border = BorderStroke(1.dp, BorderLight), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Jami ovozlar: $totalVotes ta · Bermaganlar: ${nonVoters.size}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        announcement.pollOptions?.forEach { opt ->
                            val pct = if (totalVotes > 0) (opt.voteCount * 100) / totalVotes else 0
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(opt.optionText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    Text("${opt.voteCount} · $pct%", fontFamily = FontFamily.Monospace, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = OxfordSlate)
                                }
                                Box(modifier = Modifier.fillMaxWidth().height(6.dp).background(BorderLight)) {
                                    Box(modifier = Modifier.fillMaxWidth(pct / 100f).fillMaxHeight().background(HarvardCrimson))
                                }
                            }
                        }
                    }
                }
            }

            item {
                EditorialSegmentedControl(
                    options = listOf("Ovoz berganlar (${voters.size})", "Bermaganlar (${nonVoters.size})"),
                    selectedIndex = tabIdx,
                    onSelect = { tabIdx = it }
                )
            }

            if (isLoading && voters.isEmpty() && nonVoters.isEmpty()) {
                item { SkeletonList(count = 4) }
            } else if (tabIdx == 0) {
                items(voters, key = { it.voteId }) { v ->
                    Surface(shape = ShapeLg, color = CardBackground, border = BorderStroke(1.dp, BorderLight), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(v.fullName, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(v.childrenInfo ?: v.studentClassName ?: v.phone ?: "", fontSize = 12.sp, color = TextMuted)
                            }
                            EditorialTag(v.optionText, OxfordSlate, OxfordSlateLight, BorderLight)
                        }
                    }
                }
            } else {
                if (nonVoters.isNotEmpty()) {
                    item {
                        EditorialButton(
                            text = "Bermaganlarga eslatma yuborish",
                            style = EditorialButtonStyle.CRIMSON,
                            isLoading = isReminding,
                            onClick = onRemindNonVoters,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                items(nonVoters, key = { it.userId }) { nv ->
                    Surface(shape = ShapeLg, color = CardBackground, border = BorderStroke(1.dp, BorderLight), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(nv.fullName, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(nv.childrenInfo.ifBlank { nv.phone }, fontSize = 12.sp, color = TextMuted)
                            }
                            EditorialTag(
                                text = if (nv.hasTelegram) "Telegram ✓" else "Telegram yo'q",
                                fg = if (nv.hasTelegram) EmeraldBadge else TextMuted,
                                bg = if (nv.hasTelegram) EmeraldBadgeBg else AppBackground,
                                border = if (nv.hasTelegram) EmeraldBadgeBorder else BorderLight
                            )
                        }
                    }
                }
            }
        }
    }
}
