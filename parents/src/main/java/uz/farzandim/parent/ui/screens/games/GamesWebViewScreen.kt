package uz.farzandim.parent.ui.screens.games

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.gson.Gson
import java.net.URLEncoder
import kotlinx.coroutines.delay
import uz.farzandim.parent.R
import uz.farzandim.parent.data.local.SessionManager
import uz.farzandim.parent.data.model.SavedAccount
import uz.farzandim.parent.ui.theme.AppBackground
import uz.farzandim.parent.ui.theme.CardBackground
import uz.farzandim.parent.ui.theme.CardBorder
import uz.farzandim.parent.ui.theme.DangerRed
import uz.farzandim.parent.ui.theme.SkyBluePrimary
import uz.farzandim.parent.ui.theme.TextMuted
import uz.farzandim.parent.ui.theme.TextPrimary
import uz.farzandim.parent.ui.theme.TextSecondary
import uz.farzandim.parent.ui.theme.Typography

private const val GAMES_URL = "https://games.farzandim-edu.uz"
private const val GAMES_HOST = "games.farzandim-edu.uz"

fun isTrustedGamesUrl(url: String?): Boolean {
    if (url.isNullOrBlank()) return false
    return try {
        val uri = Uri.parse(url)
        uri?.scheme.equals("https", ignoreCase = true) &&
            uri?.host.equals(GAMES_HOST, ignoreCase = true)
    } catch (_: Exception) {
        false
    }
}

data class GamesSsoBundle(
    val targetUrl: String,
    val cookieValue: String,
    val localStorageScript: String
)

fun buildGamesSsoBundle(
    account: SavedAccount?,
    selectedChildId: Int?,
    fallbackSchoolId: String? = null
): GamesSsoBundle {
    if (account == null || account.token.isBlank()) {
        return GamesSsoBundle(
            targetUrl = GAMES_URL,
            cookieValue = "",
            localStorageScript = ""
        )
    }

    val cleanSubdomain = account.subdomain.trim().lowercase()
        .ifBlank { SessionManager.DEFAULT_SUBDOMAIN }
    val originHost = if (account.isPublicGamesOnly) GAMES_HOST else "$cleanSubdomain.farzandim-edu.uz"
    val effectiveSchoolId = account.schoolId.takeIf { it.isNotBlank() }
        ?: fallbackSchoolId?.takeIf { it.isNotBlank() }
        ?: SessionManager.extractSchoolIdFromJwt(account.token)
        ?: cleanSubdomain

    val schoolName = account.schoolName?.takeIf { it.isNotBlank() }
        ?: if (account.isPublicGamesOnly) "Farzandim Games" else SessionManager.formatSubdomainToSchoolName(cleanSubdomain)

    val userMap = linkedMapOf<String, Any?>(
        "id" to account.userId,
        "first_name" to account.firstName,
        "last_name" to account.lastName,
        "role" to account.role.ifBlank { "PARENT" },
        "school_id" to effectiveSchoolId,
        "school_name" to schoolName,
        "school_subdomain" to cleanSubdomain
    )
    if (!account.passport.isNullOrBlank()) {
        userMap["passport"] = account.passport
    }
    if (!account.username.isNullOrBlank()) {
        userMap["username"] = account.username
    }

    val payloadMap = linkedMapOf<String, Any?>(
        "token" to account.token,
        "school_id" to effectiveSchoolId,
        "user" to userMap,
        "origin_host" to originHost,
        "ts" to System.currentTimeMillis()
    )
    if (!account.refreshToken.isNullOrBlank()) {
        payloadMap["refresh_token"] = account.refreshToken
    }
    if (selectedChildId != null && selectedChildId > 0) {
        payloadMap["child_id"] = selectedChildId
    }

    val gson = Gson()
    val payloadJson = gson.toJson(payloadMap)
    val userJson = gson.toJson(userMap)
    val base64Payload = SessionManager.encodeUtf8ToBase64(payloadJson)
    val encodedPayload = URLEncoder.encode(base64Payload, "UTF-8")

    val localStorageScript = buildString {
        append("(function(){try{")
        append("localStorage.setItem('games_token',").append(gson.toJson(account.token)).append(");")
        if (!account.refreshToken.isNullOrBlank()) {
            append("localStorage.setItem('games_refresh_token',").append(gson.toJson(account.refreshToken)).append(");")
        } else {
            append("localStorage.removeItem('games_refresh_token');")
        }
        append("localStorage.setItem('games_school_id',").append(gson.toJson(effectiveSchoolId)).append(");")
        append("localStorage.setItem('games_user',").append(gson.toJson(userJson)).append(");")
        if (selectedChildId != null && selectedChildId > 0) {
            append("localStorage.setItem('games_selected_child_id',").append(gson.toJson(selectedChildId.toString())).append(");")
        } else {
            append("localStorage.removeItem('games_selected_child_id');")
        }
        append("localStorage.setItem('games_origin_host',").append(gson.toJson(originHost)).append(");")
        append("}catch(e){}})();")
    }

    return GamesSsoBundle(
        targetUrl = "$GAMES_URL/#sso=$encodedPayload",
        cookieValue = encodedPayload,
        localStorageScript = localStorageScript
    )
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun GamesWebViewScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    activeAccount: SavedAccount? = null,
    selectedChildId: Int? = null,
    fallbackSchoolId: String? = null,
    isPublicStandalone: Boolean = false,
    embeddedInFamilyHost: Boolean = false,
    onLogout: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var progress by remember { mutableIntStateOf(0) }
    var pageTitle by remember { mutableStateOf<String?>(null) }
    var hasError by remember { mutableStateOf(false) }
    var mountWebView by remember { mutableStateOf(isPublicStandalone) }
    var canWebViewGoBack by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    val ssoBundle = remember(activeAccount, selectedChildId, fallbackSchoolId) {
        buildGamesSsoBundle(
            account = activeAccount,
            selectedChildId = selectedChildId,
            fallbackSchoolId = fallbackSchoolId
        )
    }
    val latestSsoBundle by rememberUpdatedState(ssoBundle)
    val latestOnBack by rememberUpdatedState(onBack)
    val latestOnLogout by rememberUpdatedState(onLogout)

    fun performWebLogout() {
        val wv = webViewRef
        try {
            wv?.evaluateJavascript(
                "(function(){try{localStorage.removeItem('games_token');localStorage.removeItem('games_refresh_token');localStorage.removeItem('games_school_id');localStorage.removeItem('games_user');localStorage.removeItem('games_selected_child_id');localStorage.removeItem('games_origin_host');}catch(e){}})();",
                null
            )
            val cm = CookieManager.getInstance()
            cm.setCookie(
                GAMES_URL,
                "farzandim_sso=; Path=/; Domain=.farzandim-edu.uz; Max-Age=0; SameSite=Lax; Secure"
            )
            cm.setCookie(GAMES_URL, "farzandim_sso=; Path=/; Max-Age=0; SameSite=Lax")
            cm.flush()
        } catch (_: Exception) {}
        latestOnLogout?.invoke()
    }

    LaunchedEffect(isPublicStandalone) {
        if (!isPublicStandalone && !mountWebView) {
            // Wait for the bottom-to-top slide animation to settle before instantiating WebView
            delay(280)
            mountWebView = true
        }
    }

    BackHandler(enabled = !isPublicStandalone || canWebViewGoBack) {
        val wv = webViewRef
        if (wv != null && wv.canGoBack()) {
            wv.goBack()
        } else if (!isPublicStandalone) {
            onBack()
        }
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = CardBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (embeddedInFamilyHost) Modifier else Modifier.statusBarsPadding())
                .navigationBarsPadding()
        ) {
            if (!embeddedInFamilyHost) {
                // Compact Telegram Mini App top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                    if (!isPublicStandalone || canWebViewGoBack) {
                        IconButton(onClick = {
                            val wv = webViewRef
                            if (wv != null && wv.canGoBack()) {
                                wv.goBack()
                            } else if (!isPublicStandalone) {
                                onBack()
                            }
                        }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Orqaga",
                                tint = TextPrimary
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 8.dp)
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(SkyBluePrimary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.SportsEsports,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    val subtitleText = if (isPublicStandalone) {
                        val name = activeAccount?.fullName?.takeIf { it.isNotBlank() }.orEmpty()
                        val uname = activeAccount?.username?.takeIf { it.isNotBlank() }?.let { "@$it" }.orEmpty()
                        listOf(name, uname).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { "games.farzandim-edu.uz" }
                    } else {
                        "games.farzandim-edu.uz"
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp)
                    ) {
                        Text(
                            text = pageTitle?.takeIf { it.isNotBlank() }
                                ?: stringResource(id = R.string.service_games),
                            style = Typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitleText,
                            style = Typography.labelSmall,
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(onClick = {
                        hasError = false
                        progress = 0
                        val wv = webViewRef
                        if (wv != null) {
                            val current = wv.url.orEmpty()
                            if ((current.isBlank() || isTrustedGamesUrl(current)) && latestSsoBundle.localStorageScript.isNotBlank()) {
                                wv.evaluateJavascript(latestSsoBundle.localStorageScript, null)
                            }
                            if (current.isBlank() || current.contains("/login")) {
                                wv.loadUrl(latestSsoBundle.targetUrl)
                            } else {
                                wv.reload()
                            }
                        }
                    }) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Yangilash",
                            tint = TextSecondary
                        )
                    }

                    if (isPublicStandalone && onLogout != null) {
                        IconButton(onClick = { showLogoutDialog = true }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                contentDescription = "Chiqish",
                                tint = DangerRed
                            )
                        }
                    } else {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Yopish",
                                tint = TextSecondary
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = CardBorder)

                if (progress in 1..99) {
                    LinearProgressIndicator(
                        progress = { progress / 100f },
                        modifier = Modifier.fillMaxWidth(),
                        color = SkyBluePrimary
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.White)
                ) {
                    if (mountWebView) {
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { ctx ->
                                WebView(ctx).apply {
                                    layoutParams = ViewGroup.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT
                                    )
                                    setBackgroundColor(android.graphics.Color.WHITE)

                                    settings.javaScriptEnabled = true
                                    settings.domStorageEnabled = true
                                    settings.useWideViewPort = true
                                    settings.loadWithOverviewMode = false
                                    settings.setSupportZoom(false)
                                    settings.builtInZoomControls = false
                                    settings.displayZoomControls = false
                                    settings.textZoom = 100
                                    settings.allowFileAccess = false
                                    settings.allowContentAccess = false
                                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                    isVerticalScrollBarEnabled = false
                                    isHorizontalScrollBarEnabled = false
                                    overScrollMode = android.view.View.OVER_SCROLL_NEVER
                                    scrollBarStyle = android.view.View.SCROLLBARS_INSIDE_OVERLAY

                                    val cookieManager = CookieManager.getInstance()
                                    cookieManager.setAcceptCookie(true)
                                    cookieManager.setAcceptThirdPartyCookies(this, true)
                                    val initialBundle = latestSsoBundle
                                    if (initialBundle.cookieValue.isNotBlank()) {
                                        cookieManager.setCookie(
                                            GAMES_URL,
                                            "farzandim_sso=${initialBundle.cookieValue}; Path=/; Domain=.farzandim-edu.uz; Max-Age=86400; SameSite=Lax; Secure"
                                        )
                                        cookieManager.flush()
                                    }

                                    webChromeClient = object : WebChromeClient() {
                                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                            progress = newProgress
                                        }

                                        override fun onReceivedTitle(view: WebView?, title: String?) {
                                            if (!title.isNullOrBlank() && !title.startsWith("http")) {
                                                pageTitle = title
                                            }
                                        }
                                    }

                                    webViewClient = object : WebViewClient() {
                                        override fun doUpdateVisitedHistory(
                                            view: WebView?,
                                            url: String?,
                                            isReload: Boolean
                                        ) {
                                            super.doUpdateVisitedHistory(view, url, isReload)
                                            canWebViewGoBack = view?.canGoBack() == true
                                            if (isPublicStandalone && url != null && url.contains("app_logout=1")) {
                                                performWebLogout()
                                            }
                                        }

                                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                            super.onPageStarted(view, url, favicon)
                                            canWebViewGoBack = view?.canGoBack() == true
                                            if (isPublicStandalone && url != null && url.contains("app_logout=1")) {
                                                performWebLogout()
                                                return
                                            }
                                            val script = latestSsoBundle.localStorageScript
                                            if (script.isNotBlank() && isTrustedGamesUrl(url)) {
                                                view?.evaluateJavascript(script, null)
                                            }
                                        }

                                        override fun onPageFinished(view: WebView?, url: String?) {
                                            super.onPageFinished(view, url)
                                            canWebViewGoBack = view?.canGoBack() == true
                                            if (isTrustedGamesUrl(url)) {
                                                val script = latestSsoBundle.localStorageScript
                                                if (script.isNotBlank()) {
                                                    view?.evaluateJavascript(script, null)
                                                }
                                                view?.evaluateJavascript(
                                                    "(function(){try{var s=document.getElementById('__f_wv_fit');if(!s){s=document.createElement('style');s.id='__f_wv_fit';s.innerHTML='html,body{margin:0!important;padding:0!important;width:100%!important;max-width:100%!important;overflow-x:hidden!important;}';document.head.appendChild(s);}}catch(e){}})();",
                                                    null
                                                )
                                            }
                                        }

                                        override fun shouldOverrideUrlLoading(
                                            view: WebView?,
                                            request: WebResourceRequest?
                                        ): Boolean {
                                            val uri = request?.url ?: return false
                                            val urlStr = uri.toString()
                                            if (isPublicStandalone && urlStr.contains("app_logout=1")) {
                                                performWebLogout()
                                                return true
                                            }
                                            val scheme = uri.scheme?.lowercase()
                                            val host = uri.host?.lowercase().orEmpty()
                                            if (scheme == "http" || scheme == "https") {
                                                val path = uri.path.orEmpty()
                                                val isReturnToJournal = request.isForMainFrame &&
                                                    (host.endsWith(".farzandim-edu.uz") || host.endsWith(".akademx.uz")) &&
                                                    host != GAMES_HOST &&
                                                    (path.startsWith("/parents") || path == "/" || path.isEmpty())
                                                if (isReturnToJournal) {
                                                    if (!isPublicStandalone) {
                                                        latestOnBack()
                                                    }
                                                    return true
                                                }
                                                return false
                                            }
                                            return try {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(urlStr)))
                                                true
                                            } catch (_: Exception) {
                                                true
                                            }
                                        }

                                        override fun onReceivedError(
                                            view: WebView?,
                                            request: WebResourceRequest?,
                                            error: WebResourceError?
                                        ) {
                                            if (request?.isForMainFrame == true) {
                                                hasError = true
                                            }
                                        }
                                    }

                                    loadUrl(initialBundle.targetUrl)
                                    webViewRef = this
                                }
                            },
                            onRelease = { webView ->
                                webView.stopLoading()
                                webView.destroy()
                                if (webViewRef === webView) {
                                    webViewRef = null
                                }
                            }
                        )
                    }

                    if ((!mountWebView || progress < 75) && !hasError) {
                        Surface(
                            modifier = Modifier.fillMaxSize(),
                            color = AppBackground
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                CircularProgressIndicator(color = SkyBluePrimary)
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "O'yinlar yuklanmoqda...",
                                    style = Typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }

                    if (hasError) {
                        Surface(
                            modifier = Modifier.fillMaxSize(),
                            color = AppBackground
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SportsEsports,
                                    contentDescription = null,
                                    tint = SkyBluePrimary,
                                    modifier = Modifier.size(48.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "O'yinlar sahifasini yuklab bo'lmadi",
                                    style = Typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Internet ulanishini tekshirib, qayta urinib ko'ring.",
                                    style = Typography.bodySmall,
                                    color = TextSecondary
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Button(
                                    onClick = {
                                        hasError = false
                                        progress = 0
                                        webViewRef?.loadUrl(latestSsoBundle.targetUrl)
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(text = "Qayta yuklash")
                                }
                            }
                        }
                    }
                }
            }
        }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            containerColor = CardBackground,
            shape = RoundedCornerShape(24.dp),
            icon = {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFDECEC)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                        contentDescription = null,
                        tint = DangerRed,
                        modifier = Modifier.size(24.dp)
                    )
                }
            },
            title = {
                Text(
                    text = "Hisobdan chiqasizmi?",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            },
            text = {
                Text(
                    text = "Qayta kirish uchun yaratgan loginingiz va PIN parolingiz kerak bo'ladi.",
                    fontSize = 14.sp,
                    color = TextSecondary
                )
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Bekor qilish", color = TextSecondary, fontWeight = FontWeight.Medium)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        performWebLogout()
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
                ) {
                    Text("Chiqish", color = Color.White, fontWeight = FontWeight.Medium)
                }
            }
        )
    }
    }
