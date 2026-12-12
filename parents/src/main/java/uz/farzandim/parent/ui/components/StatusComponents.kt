package uz.farzandim.parent.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.farzandim.parent.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun formatLastSyncLabel(lastSyncMs: Long): String {
    if (lastSyncMs <= 0L) return "Oxirgi ma'lumotlar saqlangan"
    val timeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(lastSyncMs))
    return "Oxirgi yangilanish: $timeStr"
}

/**
 * Maket 2.7 "Oflayn rejim" (`B-Oflayn.dc.html`):
 * Pastki menyu ustidagi qora (#1F2937) suzuvchi ogohlantirish paneli.
 */
@Composable
fun OfflineFloatingBar(
    lastSyncTimeMs: Long,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = TextPrimary,
        shadowElevation = 8.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.WifiOff,
                contentDescription = null,
                tint = Color(0xFFFCD34D),
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Internet yo'q",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White
                )
                Text(
                    text = "${formatLastSyncLabel(lastSyncTimeMs)}. \"Ko'rdim\" belgilari keyin yuboriladi.",
                    fontSize = 12.5.sp,
                    color = BorderMedium
                )
            }
            TextButton(
                onClick = onRetry,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "Qayta",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFA5B4FC)
                )
            }
        }
    }
}

/**
 * Maket 7.1 "Internet yo'q" (`U-Internet.dc.html`).
 */
@Composable
fun OfflineErrorView(
    onRetry: () -> Unit,
    onOpenSavedDiary: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppBackground)
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(CircleShape)
                .background(GradeAmberBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.WifiOff, contentDescription = null, tint = GradeAmber, modifier = Modifier.size(44.dp))
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Internetga ulanmagan",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Bu sahifa hali yuklanmagan. Wi-Fi yoki mobil internetni tekshiring.",
            fontSize = 14.sp,
            color = TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 300.dp)
        )
        Spacer(modifier = Modifier.height(22.dp))
        Button(
            onClick = onRetry,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
            modifier = Modifier.height(52.dp)
        ) {
            Text(
                text = "Qayta urinish",
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 14.dp)
            )
        }
        if (onOpenSavedDiary != null) {
            Spacer(modifier = Modifier.height(8.dp))
            TextButton(onClick = onOpenSavedDiary) {
                Text(
                    text = "Saqlangan kundalikni ochish",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = IndigoPrimary
                )
            }
        }
    }
}

/**
 * Maket 7.2 "Server xatosi" (`U-Server.dc.html`).
 */
@Composable
fun ServerErrorView(
    errorCode: String? = null,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppBackground)
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(CircleShape)
                .background(GradeCoralBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Dns, contentDescription = null, tint = DangerRed, modifier = Modifier.size(44.dp))
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Nimadir noto'g'ri ketdi",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Maktab serveri hozir javob bermayapti. Bu sizning aybingiz emas — bir necha daqiqadan so'ng qayta urinib ko'ring.",
            fontSize = 14.sp,
            color = TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 300.dp)
        )
        Spacer(modifier = Modifier.height(22.dp))
        Button(
            onClick = onRetry,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
            modifier = Modifier.height(52.dp)
        ) {
            Text(
                text = "Qayta urinish",
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 14.dp)
            )
        }
        if (!errorCode.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(text = "Xato kodi: $errorCode", fontSize = 12.sp, color = TextMuted)
        }
    }
}

/**
 * Maket 7.3 "Sessiya tugadi" (`U-Sessiya.dc.html`).
 */
@Composable
fun SessionExpiredDialog(
    onRelogin: () -> Unit
) {
    AlertDialog(
        onDismissRequest = {},
        containerColor = CardBackground,
        shape = RoundedCornerShape(24.dp),
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(IndigoContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Lock, null, tint = IndigoPrimary, modifier = Modifier.size(24.dp))
            }
        },
        title = {
            Text(
                text = "Qayta kirish kerak",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        },
        text = {
            Text(
                text = "Xavfsizlik uchun kirish muddati tugadi yoki parolingiz boshqa qurilmada o'zgartirildi.",
                fontSize = 14.sp,
                color = TextSecondary
            )
        },
        confirmButton = {
            Button(
                onClick = onRelogin,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Kirish", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Color.White)
            }
        }
    )
}
