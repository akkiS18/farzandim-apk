package uz.farzandim.parent.ui.screens.announcements

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.farzandim.parent.data.local.entity.AnnouncementEntity
import uz.farzandim.parent.ui.components.ActivityFeedStream
import uz.farzandim.parent.ui.components.AnnouncementDetailScreen
import uz.farzandim.parent.ui.components.FullscreenImageViewer
import uz.farzandim.parent.ui.theme.*
import uz.farzandim.parent.ui.viewmodel.ParentViewModel

private data class GalleryState(
    val images: List<String>,
    val startIndex: Int,
    val title: String
)

/**
 * Maket `S-Elonlar.dc.html`, `S-Elon.dc.html`, `S-Sorov.dc.html`, `S-Rasm.dc.html`.
 */
@Composable
fun AnnouncementsScreen(
    viewModel: ParentViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val announcements by viewModel.announcements.collectAsState()
    val readAnnouncementIds by viewModel.readAnnouncementIds.collectAsState()
    val unreadCount by viewModel.unreadAnnouncementsCount.collectAsState()

    var selectedAnnouncement by remember { mutableStateOf<AnnouncementEntity?>(null) }
    var galleryState by remember { mutableStateOf<GalleryState?>(null) }

    // Keep detail screen reactive when poll votes update the DB entity
    val activeDetail = remember(selectedAnnouncement, announcements) {
        selectedAnnouncement?.let { sel -> announcements.firstOrNull { it.id == sel.id } ?: sel }
    }

    BackHandler(enabled = activeDetail != null && galleryState == null) {
        selectedAnnouncement = null
    }

    if (activeDetail != null) {
        AnnouncementDetailScreen(
            announcement = activeDetail,
            onBack = { selectedAnnouncement = null },
            onVotePoll = { optionId ->
                viewModel.markAnnouncementRead(activeDetail.id)
                viewModel.votePoll(activeDetail.id, optionId)
            },
            onOpenGallery = { imgs, startIdx, title ->
                viewModel.markAnnouncementRead(activeDetail.id)
                galleryState = GalleryState(imgs, startIdx, title)
            }
        )
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(AppBackground)
        ) {
            Surface(color = CardBackground, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Orqaga", tint = Color(0xFF374151))
                        }
                        Text(
                            text = "E'lonlar va so'rovnomalar",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        if (unreadCount > 0) {
                            TextButton(onClick = { viewModel.markAnnouncementsSeen() }) {
                                Text(
                                    text = "Hammasini o'qish",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = IndigoPrimary
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = BorderLight)
                }
            }

            ActivityFeedStream(
                announcements = announcements,
                readAnnouncementIds = readAnnouncementIds,
                onVotePoll = { annId, optId ->
                    viewModel.markAnnouncementRead(annId)
                    viewModel.votePoll(annId, optId)
                },
                onOpenDetail = { ann ->
                    viewModel.markAnnouncementRead(ann.id)
                    selectedAnnouncement = ann
                },
                onOpenGallery = { imgs, startIdx, title ->
                    announcements.firstOrNull { it.title == title }?.let { viewModel.markAnnouncementRead(it.id) }
                    galleryState = GalleryState(imgs, startIdx, title)
                },
                modifier = Modifier.weight(1f)
            )
        }
    }

    galleryState?.let { g ->
        FullscreenImageViewer(
            images = g.images,
            initialIndex = g.startIndex,
            title = g.title,
            onDismiss = { galleryState = null }
        )
    }
}
