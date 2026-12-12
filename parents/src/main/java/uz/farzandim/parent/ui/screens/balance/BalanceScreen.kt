package uz.farzandim.parent.ui.screens.balance

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.farzandim.parent.data.model.TransactionDto
import uz.farzandim.parent.ui.theme.*
import uz.farzandim.parent.ui.viewmodel.ParentViewModel
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

private enum class TxFilter(val label: String) {
    ALL("Hammasi"),
    CHARGES("Hisoblangan"),
    DEPOSITS("To'langan")
}

/**
 * Maket `S-Balans.dc.html` & `S-Tolov.dc.html`:
 * Oq balans/qarz kartasi, filter pilllar (`Hammasi`, `Hisoblangan`, `To'langan`),
 * yagona amallar tarixi kartasi va har bir tranzaksiya uchun `TransactionDetailBottomSheet`.
 */
@Composable
fun BalanceScreen(
    viewModel: ParentViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedChild by viewModel.selectedChild.collectAsState()
    val nextCharge by viewModel.nextCharge.collectAsState()
    val transactions by viewModel.balanceHistory.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    var selectedFilter by remember { mutableStateOf(TxFilter.ALL) }
    var selectedTx by remember { mutableStateOf<TransactionDto?>(null) }

    val currencyFmt = remember { NumberFormat.getIntegerInstance(Locale.US) }

    LaunchedEffect(selectedChild?.id) {
        selectedChild?.id?.let { viewModel.fetchBalanceHistory(it) }
    }

    val filteredTx = remember(transactions, selectedFilter) {
        when (selectedFilter) {
            TxFilter.ALL -> transactions
            TxFilter.CHARGES -> transactions.filter { !isDepositTransaction(it) }
            TxFilter.DEPOSITS -> transactions.filter { isDepositTransaction(it) }
        }
    }

    val currentBalance = selectedChild?.balance ?: 0.0
    val nextAmount = nextCharge?.amount
    val isDebt = currentBalance < 0.0 || (nextAmount != null && currentBalance < nextAmount)
    val displayAmount = abs(currentBalance).toLong()
    val formattedBalance = "${currencyFmt.format(displayAmount).replace(",", " ")} so'm"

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
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Orqaga",
                            tint = Color(0xFF374151)
                        )
                    }
                    Text(
                        text = "Balans va to'lovlar",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }
                HorizontalDivider(color = BorderLight)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = CardBackground,
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${selectedChild?.firstName ?: "Farzand"} · ${if (currentBalance < 0) "joriy qarz" else "joriy balans"}",
                                    fontSize = 13.sp,
                                    color = TextMuted
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (currentBalance < 0) "-$formattedBalance" else formattedBalance,
                                    fontSize = 30.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDebt) WarningOrange else GradeMintText,
                                    letterSpacing = (-0.5).sp
                                )
                            }

                            if (nextAmount != null && nextAmount > 0) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = WarningOrangeBg
                                ) {
                                    Text(
                                        text = "Kutilmoqda",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = WarningOrange,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        if (nextAmount != null && nextAmount > 0) {
                            val nextAmt = currencyFmt.format(nextAmount.toLong()).replace(",", " ")
                            val dateStr = nextCharge?.chargeDate?.take(10) ?: "—"
                            Text(
                                text = "Keyingi to'lov: $nextAmt so'm · Muddati: $dateStr",
                                fontSize = 13.sp,
                                color = TextSecondary
                            )
                        }

                        Text(
                            text = "Balans hisobi maktab buxgalteriyasi tomonidan yuritiladi.",
                            fontSize = 12.sp,
                            color = TextMuted
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TxFilter.entries.forEach { filter ->
                        val selected = selectedFilter == filter
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (selected) TextPrimary else CardBackground,
                            border = if (selected) null else BorderStroke(1.dp, BorderLight),
                            modifier = Modifier
                                .height(36.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { selectedFilter = filter }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 14.dp)
                            ) {
                                Text(
                                    text = filter.label,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (selected) Color.White else Color(0xFF374151)
                                )
                            }
                        }
                    }
                }
            }

            when {
                isLoading && transactions.isEmpty() -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = IndigoPrimary)
                        }
                    }
                }

                filteredTx.isEmpty() -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = CardBackground,
                            border = BorderStroke(1.dp, BorderLight),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = TextHint,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    text = "To'lovlar tarixi bo'sh",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }

                else -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = CardBackground,
                            border = BorderStroke(1.dp, BorderLight),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                filteredTx.forEachIndexed { idx, tx ->
                                    if (idx > 0) HorizontalDivider(color = BorderLight)
                                    TransactionRowItem(
                                        tx = tx,
                                        currencyFmt = currencyFmt,
                                        onClick = { selectedTx = tx }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    val childDisplayName = listOfNotNull(selectedChild?.firstName, selectedChild?.lastName)
        .filter { it.isNotBlank() }
        .joinToString(" ")
        .ifBlank { null }

    selectedTx?.let { tx ->
        TransactionDetailBottomSheet(
            tx = tx,
            childName = childDisplayName,
            className = selectedChild?.className,
            currencyFmt = currencyFmt,
            onDismiss = { selectedTx = null }
        )
    }
}

@Composable
private fun TransactionRowItem(
    tx: TransactionDto,
    currencyFmt: NumberFormat,
    onClick: () -> Unit
) {
    val isDeposit = isDepositTransaction(tx)
    val iconBg = if (isDeposit) GradeMintBg else WarningOrangeBg
    val iconFg = if (isDeposit) GradeMintText else WarningOrange
    val amountText = formatTransactionAmount(tx, currencyFmt).removeSuffix(" so'm")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isDeposit) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                contentDescription = null,
                tint = iconFg,
                modifier = Modifier.size(20.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = tx.description?.takeIf { it.isNotBlank() }
                    ?: if (isDeposit) "Balans to'ldirildi" else "Xizmat to'lovi",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val statusWord = if (isDeposit) "qabul qilindi" else "hisoblandi"
            Text(
                text = "${tx.createdAt?.take(10) ?: ""} · $statusWord",
                fontSize = 12.5.sp,
                color = TextMuted
            )
        }

        Text(
            text = amountText,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Bold,
            color = iconFg
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TransactionDetailBottomSheet(
    tx: TransactionDto,
    childName: String?,
    className: String?,
    currencyFmt: NumberFormat,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isDeposit = isDepositTransaction(tx)
    val accentBg = if (isDeposit) GradeMintBg else WarningOrangeBg
    val accentFg = if (isDeposit) GradeMintText else WarningOrange
    val fullAmount = formatTransactionAmount(tx, currencyFmt)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(accentBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isDeposit) Icons.Default.Check else Icons.Default.ArrowDownward,
                        contentDescription = null,
                        tint = accentFg,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Text(
                    text = fullAmount,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentFg,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (isDeposit) "To'lov qabul qilindi" else "Hisobdan yechildi",
                    fontSize = 14.sp,
                    color = TextSecondary
                )
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CardBackground,
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    TxDetailRow("Sana", tx.createdAt?.take(16)?.replace("T", ", ") ?: "—")
                    HorizontalDivider(color = BorderLight)
                    TxDetailRow("Turi", if (isDeposit) "Kirim (To'lov)" else "Chiqim")
                    HorizontalDivider(color = BorderLight)
                    TxDetailRow("Izoh", tx.description?.takeIf { it.isNotBlank() } ?: "—")
                    if (!childName.isNullOrBlank()) {
                        HorizontalDivider(color = BorderLight)
                        val studentVal = listOfNotNull(childName, className).joinToString(", ")
                        TxDetailRow("O'quvchi", studentVal)
                    }
                    HorizontalDivider(color = BorderLight)
                    TxDetailRow("Operatsiya raqami", "#${tx.id}")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val shareText = buildString {
                            appendLine("Farzandim — To'lov ma'lumoti")
                            appendLine("Summa: $fullAmount")
                            appendLine("Sana: ${tx.createdAt?.take(16)?.replace("T", ", ") ?: "—"}")
                            appendLine("Izoh: ${tx.description ?: "—"}")
                            if (!childName.isNullOrBlank()) appendLine("O'quvchi: $childName")
                            appendLine("Operatsiya: #${tx.id}")
                        }
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        context.startActivity(Intent.createChooser(intent, "Chekni ulashish"))
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BorderMedium),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                ) {
                    Icon(Icons.Outlined.Share, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Ulashish", fontSize = 15.sp, fontWeight = FontWeight.Medium)
                }

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                ) {
                    Text("Yopish", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun TxDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, fontSize = 14.sp, color = TextMuted)
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = TextPrimary,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}

fun isDepositTransaction(tx: TransactionDto): Boolean {
    val t = tx.type?.uppercase() ?: ""
    return t == "PAYMENT" ||
        t == "TOP_UP" ||
        t == "DEPOSIT" ||
        t == "CREDIT" ||
        t == "REFUND" ||
        ((tx.amount ?: 0.0) > 0.0 && t != "CHARGE" && t != "FEE" && t != "DEBIT")
}

fun formatTransactionAmount(tx: TransactionDto, currencyFmt: NumberFormat): String {
    val isDeposit = isDepositTransaction(tx)
    val sign = if (isDeposit) "+" else "-"
    val amtText = currencyFmt.format(abs(tx.amount ?: 0.0).toLong()).replace(",", " ")
    return "$sign$amtText so'm"
}
