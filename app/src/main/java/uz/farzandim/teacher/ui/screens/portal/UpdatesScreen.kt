package uz.farzandim.teacher.ui.screens.portal

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.farzandim.teacher.BuildConfig
import uz.farzandim.teacher.R
import uz.farzandim.teacher.ui.components.EditorialButton
import uz.farzandim.teacher.ui.components.EditorialSubTopBar
import uz.farzandim.teacher.ui.theme.*
import uz.farzandim.teacher.util.AppUpdateHelper
import uz.farzandim.teacher.util.AppUpdateState

/** Ilova versiyasi va Play Market orqali yangilash ekrani (parents ilovasidagi bilan bir xil). */
@Composable
fun UpdatesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var updateState by remember { mutableStateOf(AppUpdateState()) }

    LaunchedEffect(Unit) {
        AppUpdateHelper.checkForUpdate(context) { state -> updateState = state }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .navigationBarsPadding()
    ) {
        EditorialSubTopBar(title = "Yangilanishlar", onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = ShapeLg,
                color = CardBackground,
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(ShapeLg)
                            .background(OxfordSlateLight)
                            .border(1.dp, BorderLight, ShapeLg),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_logo),
                            contentDescription = "Farzandim logotipi",
                            modifier = Modifier.size(56.dp)
                        )
                    }
                    Text(
                        text = if (updateState.isUpdateAvailable) {
                            "Yangi versiya mavjud"
                        } else {
                            "Farzandim O'qituvchi ${BuildConfig.VERSION_NAME}"
                        },
                        fontFamily = FontFamily.Serif,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = if (updateState.isUpdateAvailable) {
                            "Hozirgi versiya: ${BuildConfig.VERSION_NAME} · Yangilash tavsiya etiladi"
                        } else {
                            "Siz ilovaning eng so'nggi versiyasidan foydalanmoqdasiz."
                        },
                        fontSize = 13.sp,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    EditorialButton(
                        text = if (updateState.isUpdateAvailable) "Play Marketda yangilash" else "Play Marketda ko'rish",
                        icon = Icons.Default.Download,
                        onClick = { AppUpdateHelper.triggerUpdateOrOpenStore(context) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Surface(
                shape = ShapeLg,
                color = CardBackground,
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("O'rnatilgan versiya", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
                    Text(
                        "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp,
                        color = TextMuted
                    )
                }
            }

            Text(
                text = "Play Market sozlamalarida avtomatik yangilashni yoqsangiz, yangi versiyalar o'zi o'rnatiladi.",
                fontSize = 12.5.sp,
                color = TextSecondary
            )
        }
    }
}
