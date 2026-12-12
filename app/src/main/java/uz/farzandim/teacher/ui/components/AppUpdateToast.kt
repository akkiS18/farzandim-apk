package uz.farzandim.teacher.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.farzandim.teacher.R
import uz.farzandim.teacher.ui.theme.*
import uz.farzandim.teacher.util.AppUpdateHelper

/**
 * Parents ilovasidagi kabi: yangi versiya chiqqanda bosh sahifa tepasida ko'rinadi,
 * 5 soniyada yo'qoladi va bitta sessiyada faqat bir marta chiqadi.
 */
@Composable
fun AppUpdateToast(
    isUpdateAvailable: Boolean,
    onOpenUpdates: () -> Unit,
    modifier: Modifier = Modifier
) {
    var visible by remember { mutableStateOf(false) }
    val progress = remember { Animatable(1f) }

    fun dismiss() {
        AppUpdateHelper.hasDismissedUpdateModalInSession = true
        visible = false
    }

    LaunchedEffect(isUpdateAvailable) {
        if (isUpdateAvailable && !AppUpdateHelper.hasDismissedUpdateModalInSession) {
            visible = true
            progress.snapTo(1f)
            progress.animateTo(0f, animationSpec = tween(durationMillis = 5000, easing = LinearEasing))
            dismiss()
        }
    }

    AnimatedVisibility(
        visible = visible && isUpdateAvailable,
        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
        modifier = modifier.padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Surface(
            shape = ShapeLg,
            color = CardBackground,
            border = BorderStroke(1.dp, BorderLight),
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            dismiss()
                            onOpenUpdates()
                        }
                        .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = ShapeMd,
                        color = CardBackground,
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_logo),
                            contentDescription = null,
                            modifier = Modifier.padding(4.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(id = R.string.update_available_title),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = "Yangilash uchun bosing",
                            fontSize = 12.5.sp,
                            color = TextSecondary
                        )
                    }
                    Surface(
                        shape = ShapeMd,
                        color = HarvardCrimsonLight,
                        modifier = Modifier
                            .clip(ShapeMd)
                            .clickable {
                                dismiss()
                                onOpenUpdates()
                            }
                    ) {
                        Text(
                            text = "Ko'rish",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = HarvardCrimson,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                    IconButton(onClick = { dismiss() }, modifier = Modifier.size(40.dp)) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Yopish",
                            tint = TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(HarvardCrimsonLight)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress.value)
                            .fillMaxHeight()
                            .background(HarvardCrimson)
                    )
                }
            }
        }
    }
}
