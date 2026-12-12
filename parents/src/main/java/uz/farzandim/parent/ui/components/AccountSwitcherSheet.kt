package uz.farzandim.parent.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.farzandim.parent.R
import uz.farzandim.parent.data.model.SavedAccount
import uz.farzandim.parent.ui.theme.*

private fun maskPassport(passport: String?): String? {
    val clean = passport?.trim()?.takeIf { it.isNotBlank() } ?: return null
    return if (clean.length >= 6) {
        "${clean.take(2)} ***${clean.takeLast(4)}"
    } else clean
}

private fun schoolInitialBadge(name: String?, subdomain: String): String {
    val src = (name?.takeIf { it.isNotBlank() } ?: subdomain).trim()
    val digits = src.takeWhile { it.isDigit() }
    if (digits.isNotEmpty()) return digits.take(3)
    val words = src.split(" ", "-", "_").filter { it.isNotBlank() }
    return when {
        words.size >= 2 -> "${words[0].first().uppercaseChar()}${words[1].first().uppercaseChar()}"
        src.isNotEmpty() -> src.take(2).uppercase()
        else -> "M"
    }
}

/**
 * Maket 2.3 "Hisoblar (oyna)" (`B-Hisob.dc.html`):
 * Maktab hisoblarini ko'rish, almashtirish yoki yangi hisob qo'shish.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountSwitcherBottomSheet(
    accounts: List<SavedAccount>,
    activeAccountKey: String?,
    onSelectAccount: (String) -> Unit,
    onAddAccount: () -> Unit,
    onRemoveAccount: (String) -> Unit,
    onDismiss: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var pendingRemoveAccount by remember { mutableStateOf<SavedAccount?>(null) }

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(36.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(BorderMedium)
                    .align(Alignment.CenterHorizontally)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (onBack != null) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Orqaga",
                            tint = Color(0xFF374151)
                        )
                    }
                }
                Text(
                    text = "Maktab hisoblari",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
            }

            Text(
                text = "Har bir maktab alohida hisob. Bittasini tanlang yoki yangisini qo'shing.",
                fontSize = 14.sp,
                color = TextSecondary
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CardBackground,
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp)
                ) {
                    itemsIndexed(accounts, key = { _, a -> a.accountKey }) { idx, account ->
                        val isActive = account.accountKey == activeAccountKey
                        if (idx > 0) {
                            HorizontalDivider(color = BorderLight)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (isActive) IndigoContainer else Color.Transparent)
                                .clickable(enabled = !isActive) { onSelectAccount(account.accountKey) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isActive) IndigoPrimary else ChipNeutralBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = schoolInitialBadge(account.schoolName, account.subdomain),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isActive) Color.White else Color(0xFF374151)
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = account.schoolName ?: account.subdomain,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val sub = listOfNotNull(
                                    account.fullName.takeIf { it.isNotBlank() },
                                    maskPassport(account.passport)
                                ).joinToString(" · ")
                                if (sub.isNotEmpty()) {
                                    Text(
                                        text = sub,
                                        fontSize = 12.5.sp,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            if (isActive) {
                                Text(
                                    text = stringResource(id = R.string.active_account_badge),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = IndigoDark,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(IndigoPill)
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            } else {
                                IconButton(
                                    onClick = { pendingRemoveAccount = account },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "O'chirish",
                                        tint = TextMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Dashed border "Hisob qo'shish" button (52dp, #A5B4FC dashed, #3730A3)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onAddAccount),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    drawRoundRect(
                        color = Color(0xFFA5B4FC),
                        cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                        style = Stroke(
                            width = 1.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                        )
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = IndigoDark, modifier = Modifier.size(20.dp))
                    Text(
                        text = stringResource(id = R.string.add_account_btn),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = IndigoDark
                    )
                }
            }
        }
    }

    pendingRemoveAccount?.let { acc ->
        AlertDialog(
            onDismissRequest = { pendingRemoveAccount = null },
            containerColor = CardBackground,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = "Hisobni o'chirasizmi?",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            },
            text = {
                val label = listOfNotNull(
                    acc.fullName.takeIf { it.isNotBlank() },
                    acc.schoolName?.takeIf { it.isNotBlank() } ?: acc.subdomain
                ).joinToString(" · ")
                Text(
                    text = "$label hisobi ushbu telefondan chiqariladi. Qayta kirish uchun parol kerak bo'ladi.",
                    fontSize = 14.sp,
                    color = TextSecondary
                )
            },
            dismissButton = {
                TextButton(onClick = { pendingRemoveAccount = null }) {
                    Text("Yo'q", color = Color(0xFF374151), fontWeight = FontWeight.Medium)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val key = acc.accountKey
                        pendingRemoveAccount = null
                        onRemoveAccount(key)
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
                ) {
                    Text("Ha", color = Color.White, fontWeight = FontWeight.Medium)
                }
            }
        )
    }
}
