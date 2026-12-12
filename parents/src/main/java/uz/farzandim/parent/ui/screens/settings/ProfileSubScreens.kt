package uz.farzandim.parent.ui.screens.settings

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import uz.farzandim.parent.BuildConfig
import uz.farzandim.parent.R
import uz.farzandim.parent.data.local.entity.ChildEntity
import uz.farzandim.parent.ui.theme.*
import uz.farzandim.parent.ui.viewmodel.AuthViewModel
import uz.farzandim.parent.util.AppUpdateHelper
import uz.farzandim.parent.util.AppUpdateState

internal fun openExternalUrlSafe(context: Context, url: String) {
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, url, Toast.LENGTH_LONG).show()
    }
}

/**
 * Maket `P-Yangilash.dc.html`: Ilova versiyasi va Play Market orqali yangilash ekrani.
 */
@Composable
fun UpdatesScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var updateState by remember { mutableStateOf(AppUpdateState()) }

    LaunchedEffect(Unit) {
        AppUpdateHelper.checkForUpdate(context) { state ->
            updateState = state
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppBackground)
    ) {
        ProfileTopBar(title = "Yangilanishlar", onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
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
                            .clip(RoundedCornerShape(18.dp))
                            .background(IndigoContainer)
                            .border(1.dp, BorderLight, RoundedCornerShape(18.dp)),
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
                            "Farzandim ${BuildConfig.VERSION_NAME}"
                        },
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

                    Button(
                        onClick = { AppUpdateHelper.triggerUpdateOrOpenStore(context) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Icon(Icons.Outlined.Download, null, tint = Color.White, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (updateState.isUpdateAvailable) {
                                "Play Marketda yangilash"
                            } else {
                                "Play Marketda ko'rish"
                            },
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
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
                    Text("${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})", fontSize = 13.sp, color = TextMuted)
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

/**
 * Maket `P-Farzand.dc.html`: Farzandning maktabdagi ma'lumotlari ekrani.
 */
@Composable
fun ChildDetailScreen(
    child: ChildEntity,
    schoolName: String?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fullName = listOf(child.firstName, child.lastName, child.middleName)
        .filter { !it.isNullOrBlank() }
        .joinToString(" ")
        .ifBlank { child.firstName }
    val initial = child.firstName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "F"

    val rows = remember(child) {
        buildList {
            child.className?.takeIf { it.isNotBlank() }?.let { add("Sinf" to it) }
            child.birthdate?.takeIf { it.isNotBlank() }?.let { add("Tug'ilgan sana" to it.take(10)) }
            child.address?.takeIf { it.isNotBlank() }?.let { add("Manzil" to it) }
            child.ina?.takeIf { it.isNotBlank() }?.let { add("INA / Kod" to it) }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppBackground)
    ) {
        ProfileTopBar(title = "Farzand", onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CardBackground,
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(IndigoPrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(initial, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                    Text(
                        text = fullName,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        textAlign = TextAlign.Center
                    )
                    val subtitle = listOfNotNull(
                        child.className?.takeIf { it.isNotBlank() }?.let { "$it sinf" },
                        schoolName?.takeIf { it.isNotBlank() }
                    ).joinToString(" · ")
                    if (subtitle.isNotEmpty()) {
                        Text(text = subtitle, fontSize = 13.5.sp, color = TextSecondary, textAlign = TextAlign.Center)
                    }
                }
            }

            if (rows.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CardBackground,
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        rows.forEachIndexed { idx, (label, value) ->
                            if (idx > 0) HorizontalDivider(color = BorderLight)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(label, fontSize = 14.sp, color = TextMuted)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(value, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextPrimary, textAlign = TextAlign.End)
                            }
                        }
                    }
                }
            }

            Text(
                text = "Ma'lumotlarni faqat maktab o'zgartira oladi. Xato bo'lsa, sinf rahbariga murojaat qiling.",
                fontSize = 12.5.sp,
                color = TextSecondary
            )
        }
    }
}

private enum class PinChangeStep { OLD, NEW, CONFIRM }

/**
 * Maket `P-PinOzgar.dc.html`: 3-bosqichli PIN kodni almashtirish ekrani (Eski -> Yangi -> Tasdiq).
 */
@Composable
fun ChangePinScreen(
    authViewModel: AuthViewModel,
    onBack: () -> Unit,
    onSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var step by remember { mutableStateOf(PinChangeStep.OLD) }
    var digits by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun handleDigit(d: String) {
        if (digits.length >= 4) return
        errorMsg = null
        val updated = digits + d
        digits = updated
        if (updated.length == 4) {
            when (step) {
                PinChangeStep.OLD -> {
                    scope.launch {
                        val valid = authViewModel.verifyPin(updated)
                        if (valid) {
                            digits = ""
                            step = PinChangeStep.NEW
                        } else {
                            digits = ""
                            errorMsg = "Hozirgi PIN kod noto'g'ri"
                        }
                    }
                }

                PinChangeStep.NEW -> {
                    newPin = updated
                    digits = ""
                    step = PinChangeStep.CONFIRM
                }

                PinChangeStep.CONFIRM -> {
                    if (updated == newPin) {
                        authViewModel.setPin(newPin) {
                            onSuccess()
                        }
                    } else {
                        digits = ""
                        errorMsg = "PIN kodlar mos kelmadi. Qaytadan kiriting."
                    }
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppBackground)
            .statusBarsPadding()
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
                Icon(Icons.Default.Close, "Bekor qilish", tint = Color(0xFF374151))
            }
            Text(
                text = "PIN kodni o'zgartirish",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 44.dp)
            )
        }

        // Stepper (Eski — Yangi — Tasdiq)
        Row(
            modifier = Modifier.padding(top = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PinStepBadge(
                number = 1,
                label = "Eski",
                completed = step != PinChangeStep.OLD,
                active = step == PinChangeStep.OLD
            )
            Box(modifier = Modifier.width(20.dp).height(2.dp).background(BorderMedium))
            PinStepBadge(
                number = 2,
                label = "Yangi",
                completed = step == PinChangeStep.CONFIRM,
                active = step == PinChangeStep.NEW
            )
            Box(modifier = Modifier.width(20.dp).height(2.dp).background(BorderMedium))
            PinStepBadge(
                number = 3,
                label = "Tasdiq",
                completed = false,
                active = step == PinChangeStep.CONFIRM
            )
        }

        Spacer(modifier = Modifier.height(36.dp))

        Text(
            text = when (step) {
                PinChangeStep.OLD -> "Hozirgi PIN kodni kiriting"
                PinChangeStep.NEW -> "Yangi PIN kiriting"
                PinChangeStep.CONFIRM -> "Yangi PIN kodni tasdiqlang"
            },
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )

        Spacer(modifier = Modifier.height(24.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            repeat(4) { idx ->
                val filled = idx < digits.length
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(if (filled) IndigoPrimary else Color.Transparent)
                        .border(2.dp, if (errorMsg != null) DangerRed else IndigoPrimary, CircleShape)
                )
            }
        }

        if (errorMsg != null) {
            Spacer(modifier = Modifier.height(14.dp))
            Text(text = errorMsg!!, fontSize = 13.5.sp, color = DangerRed, fontWeight = FontWeight.Medium)
        }

        Spacer(modifier = Modifier.weight(1f))

        // Numeric Keypad
        val padRows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("", "0", "DEL")
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            padRows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    row.forEach { key ->
                        when (key) {
                            "" -> Spacer(modifier = Modifier.size(68.dp))
                            "DEL" -> {
                                Box(
                                    modifier = Modifier
                                        .size(68.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            if (digits.isNotEmpty()) {
                                                digits = digits.dropLast(1)
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.Backspace,
                                        contentDescription = "O'chirish",
                                        tint = TextPrimary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            else -> {
                                Box(
                                    modifier = Modifier
                                        .size(68.dp)
                                        .clip(CircleShape)
                                        .background(CardBackground)
                                        .clickable { handleDigit(key) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = key,
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = TextPrimary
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

@Composable
private fun PinStepBadge(
    number: Int,
    label: String,
    completed: Boolean,
    active: Boolean
) {
    val textColor = when {
        completed -> GradeMintText
        active -> IndigoDark
        else -> TextMuted
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .then(
                    when {
                        completed -> Modifier.background(GradeMintText)
                        active -> Modifier.background(IndigoPrimary)
                        else -> Modifier.border(2.dp, BorderMedium, CircleShape)
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            if (completed) {
                Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(13.dp))
            } else {
                Text(
                    text = number.toString(),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (active) Color.White else TextMuted
                )
            }
        }
        Text(
            text = label,
            fontSize = 12.5.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            color = textColor
        )
    }
}

/**
 * Maket `P-Til.dc.html`: Ilova tilini tanlash oynasi.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguageBottomSheet(
    currentLang: String,
    onSelectLang: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val options = listOf(
        Triple("uz", "O'zbekcha", "Lotin yozuvi"),
        Triple("ru", "Русский", "Rus tili"),
        Triple("en", "English", "Ingliz tili")
    )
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
            Text("Ilova tili", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = TextPrimary)

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CardBackground,
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    options.forEachIndexed { idx, (code, title, subtitle) ->
                        if (idx > 0) HorizontalDivider(color = BorderLight)
                        val isSel = currentLang.equals(code, ignoreCase = true)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (isSel) IndigoContainer else CardBackground)
                                .clickable {
                                    onSelectLang(code)
                                    onDismiss()
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = title,
                                    fontSize = 15.sp,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                    color = TextPrimary
                                )
                                Text(text = subtitle, fontSize = 12.5.sp, color = TextSecondary)
                            }
                            if (isSel) {
                                Icon(Icons.Default.Check, null, tint = IndigoPrimary, modifier = Modifier.size(22.dp))
                            }
                        }
                    }
                }
            }

            Text(
                text = "Fan nomlari va o'qituvchi izohlari maktab kiritgan tilda qoladi.",
                fontSize = 12.5.sp,
                color = TextSecondary
            )
        }
    }
}

/**
 * Maket `P-Qulf.dc.html`: Ilovadan chiqqandan keyin PIN so'rash muddatini sozlash.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutoLockBottomSheet(
    currentMinutes: Int,
    onSelectMinutes: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val options = listOf(
        0 to "Darhol",
        1 to "1 daqiqadan keyin",
        5 to "5 daqiqadan keyin",
        30 to "30 daqiqadan keyin",
        -1 to "Faqat telefon qayta yonganda"
    )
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
            Column {
                Text("Avtomatik qulflash", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Text(
                    text = "Ilovadan chiqqaningizdan keyin PIN qachon so'ralsin",
                    fontSize = 13.sp,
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
                    options.forEachIndexed { idx, (min, label) ->
                        if (idx > 0) HorizontalDivider(color = BorderLight)
                        val isSel = currentMinutes == min
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (isSel) IndigoContainer else CardBackground)
                                .clickable {
                                    onSelectMinutes(min)
                                    onDismiss()
                                }
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .border(
                                        width = if (isSel) 6.dp else 2.dp,
                                        color = if (isSel) IndigoPrimary else TextHint,
                                        shape = CircleShape
                                    )
                            )
                            Text(
                                text = label,
                                fontSize = 14.5.sp,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Maket `P-Yordam.dc.html`: Ko'p beriladigan savollar (accordion), bog'lanish va huquqiy hujjatlar.
 */
@Composable
fun HelpScreen(
    onBack: () -> Unit,
    onOpenComments: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val faqs = remember {
        listOf(
            "Baho noto'g'ri qo'yilgan bo'lsa?" to
                "Bahoni ochib, \"Javob yozish\" tugmasi orqali o'qituvchiga yozing. Bahoni faqat o'qituvchi o'zgartira oladi.",
            "Ikkinchi farzandni qanday qo'shaman?" to
                "Sinf rahbari yoki maktab admini bir xil pasport ma'lumotlaringizga barcha farzandlaringizni bog'lab bersa, ular avtomatik ko'rinadi.",
            "To'lov balansda ko'rinmayapti" to
                "Balans maktab buxgalteriyasi tomonidan kiritiladi. Tekshirish uchun maktab ma'muriyatiga murojaat qiling.",
            "PIN kodni unutdim" to
                "PIN kiritish ekranida \"PIN kodni unutdingizmi?\" tugmasini bosib hisobdan chiqing va pasport hamda parol bilan qayta kiring."
        )
    }
    var expandedIdx by remember { mutableIntStateOf(0) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppBackground)
    ) {
        ProfileTopBar(title = "Yordam va aloqa", onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "KO'P BERILADIGAN SAVOLLAR",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.6.sp,
                color = TextMuted
            )

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CardBackground,
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    faqs.forEachIndexed { idx, (q, a) ->
                        if (idx > 0) HorizontalDivider(color = BorderLight)
                        val isExp = expandedIdx == idx
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expandedIdx = if (isExp) -1 else idx }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = q,
                                    fontSize = 14.5.sp,
                                    fontWeight = if (isExp) FontWeight.Bold else FontWeight.Medium,
                                    color = TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = if (isExp) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            if (isExp) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(text = a, fontSize = 13.5.sp, color = TextSecondary)
                            }
                        }
                    }
                }
            }

            Text(
                text = "BOG'LANISH VA HUJJATLAR",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.6.sp,
                color = TextMuted,
                modifier = Modifier.padding(top = 4.dp)
            )

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CardBackground,
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenComments)
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Outlined.ChatBubbleOutline, null, tint = TextSecondary, modifier = Modifier.size(20.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Xabarlar bo'limi", fontSize = 14.5.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
                            Text("O'qituvchilar bilan baho bo'yicha muloqot", fontSize = 12.5.sp, color = TextMuted)
                        }
                    }
                    HorizontalDivider(color = BorderLight)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { openExternalUrlSafe(context, "https://farzandim-edu.uz/privacy/") }
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Outlined.Policy, null, tint = TextSecondary, modifier = Modifier.size(20.dp))
                        Text("Maxfiylik siyosati", fontSize = 14.5.sp, fontWeight = FontWeight.Medium, color = TextPrimary, modifier = Modifier.weight(1f))
                        Icon(Icons.AutoMirrored.Outlined.OpenInNew, null, tint = TextHint, modifier = Modifier.size(18.dp))
                    }
                    HorizontalDivider(color = BorderLight)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { openExternalUrlSafe(context, "https://farzandim-edu.uz/terms/") }
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Outlined.VerifiedUser, null, tint = TextSecondary, modifier = Modifier.size(20.dp))
                        Text("Foydalanish shartlari", fontSize = 14.5.sp, fontWeight = FontWeight.Medium, color = TextPrimary, modifier = Modifier.weight(1f))
                        Icon(Icons.AutoMirrored.Outlined.OpenInNew, null, tint = TextHint, modifier = Modifier.size(18.dp))
                    }
                    HorizontalDivider(color = BorderLight)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Ilova versiyasi", fontSize = 14.sp, color = TextMuted)
                        Text(BuildConfig.VERSION_NAME, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileTopBar(title: String, onBack: () -> Unit) {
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
                    text = title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
            }
            HorizontalDivider(color = BorderLight)
        }
    }
}
