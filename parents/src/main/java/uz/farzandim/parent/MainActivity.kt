package uz.farzandim.parent

import android.content.Context
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.koin.androidx.viewmodel.ext.android.viewModel
import uz.farzandim.parent.data.local.SessionManager
import uz.farzandim.parent.data.model.SavedAccount
import uz.farzandim.parent.ui.screens.auth.LoginScreen
import uz.farzandim.parent.ui.screens.auth.PublicGamesAuthScreen
import uz.farzandim.parent.ui.screens.family.GlobalFamilyHostScreen
import uz.farzandim.parent.ui.screens.games.GamesWebViewScreen
import uz.farzandim.parent.ui.screens.main.MainContainerScreen
import uz.farzandim.parent.ui.screens.pin.PinScreen
import uz.farzandim.parent.ui.screens.pin.PinScreenMode
import uz.farzandim.parent.ui.theme.*
import uz.farzandim.parent.ui.viewmodel.AuthViewModel
import uz.farzandim.parent.util.LocaleHelper

class MainActivity : FragmentActivity() {

    private val authViewModel: AuthViewModel by viewModel()

    override fun attachBaseContext(newBase: Context) {
        val sessionManager = SessionManager(newBase)
        val savedLang = runBlocking {
            try {
                sessionManager.languageFlow.first()
            } catch (_: Exception) {
                "uz"
            }
        }
        val localizedContext = LocaleHelper.setLocale(newBase, savedLang)
        super.attachBaseContext(localizedContext)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )

        setContent {
            val currentLang by authViewModel.language.collectAsState()
            val baseContext = LocalContext.current
            val baseConfig = LocalConfiguration.current

            val localizedContext = remember(currentLang, baseContext) {
                LocaleHelper.setLocale(baseContext, currentLang)
            }
            val localizedConfig = remember(currentLang, baseConfig) {
                LocaleHelper.getLocalizedConfiguration(baseConfig, currentLang)
            }

            CompositionLocalProvider(
                LocalConfiguration provides localizedConfig,
                LocalContext provides localizedContext
            ) {
                FarzandimParentTheme {
                    val isAuthenticated by authViewModel.isAuthenticated.collectAsState()
                    val isGlobalAuthenticated by authViewModel.isGlobalAuthenticated.collectAsState()
                    val isPinSet by authViewModel.isPinSet.collectAsState()
                    val savedAccounts by authViewModel.savedAccounts.collectAsState()
                    val activeAccountKey by authViewModel.activeAccountKey.collectAsState()
                    val userRole by authViewModel.userRole.collectAsState()
                    val autoLockMinutes by authViewModel.autoLockMinutes.collectAsState()

                    val activeAccount = remember(savedAccounts, activeAccountKey) {
                        savedAccounts.firstOrNull { it.accountKey == activeAccountKey } ?: savedAccounts.firstOrNull()
                    }
                    val isPublicGamesAccount = SavedAccount.isPublicGamesRole(userRole) ||
                        (activeAccount?.isPublicGamesOnly == true)

                    var isUnlocked by rememberSaveable { mutableStateOf(false) }
                    var isAddingAccount by rememberSaveable { mutableStateOf(false) }
                    var showPublicGamesAuth by rememberSaveable { mutableStateOf(false) }
                    var backgroundedAt by rememberSaveable { mutableLongStateOf(0L) }
                    val lifecycleOwner = LocalLifecycleOwner.current

                    LaunchedEffect(isAuthenticated) {
                        if (isAuthenticated == false) {
                            isAddingAccount = false
                        } else if (isAuthenticated == true) {
                            showPublicGamesAuth = false
                        }
                    }

                    DisposableEffect(lifecycleOwner, autoLockMinutes) {
                        val observer = LifecycleEventObserver { _, event ->
                            when (event) {
                                Lifecycle.Event.ON_STOP -> {
                                    backgroundedAt = System.currentTimeMillis()
                                }
                                Lifecycle.Event.ON_START -> {
                                    if (backgroundedAt > 0L && autoLockMinutes >= 0) {
                                        val timeoutMs = autoLockMinutes * 60_000L
                                        if (timeoutMs == 0L || System.currentTimeMillis() - backgroundedAt > timeoutMs) {
                                            isUnlocked = false
                                        }
                                    }
                                    backgroundedAt = 0L
                                }
                                else -> {}
                            }
                        }
                        lifecycleOwner.lifecycle.addObserver(observer)
                        onDispose {
                            lifecycleOwner.lifecycle.removeObserver(observer)
                        }
                    }

                    when {
                        isGlobalAuthenticated == null || isAuthenticated == null -> {
                            SplashScreen()
                        }
                        isGlobalAuthenticated == true -> {
                            GlobalFamilyHostScreen(
                                authViewModel = authViewModel,
                                onLogout = {
                                    authViewModel.logoutGlobal {
                                        isUnlocked = false
                                        showPublicGamesAuth = false
                                    }
                                }
                            )
                        }
                        isAuthenticated == false -> {
                            if (showPublicGamesAuth) {
                                PublicGamesAuthScreen(
                                    viewModel = authViewModel,
                                    onAuthSuccess = {
                                        showPublicGamesAuth = false
                                    },
                                    onBack = {
                                        authViewModel.resetPublicAuthState()
                                        showPublicGamesAuth = false
                                    }
                                )
                            } else {
                                LoginScreen(
                                    viewModel = authViewModel,
                                    onLoginSuccess = {},
                                    onOpenPublicGamesAuth = {
                                        authViewModel.resetPublicAuthState()
                                        showPublicGamesAuth = true
                                    }
                                )
                            }
                        }
                        else -> {
                            if (isPublicGamesAccount) {
                                GamesWebViewScreen(
                                    onBack = {},
                                    activeAccount = activeAccount,
                                    selectedChildId = activeAccount?.userId,
                                    fallbackSchoolId = SavedAccount.PUBLIC_SCHOOL_ID,
                                    isPublicStandalone = true,
                                    onLogout = {
                                        authViewModel.logout {
                                            isUnlocked = false
                                            showPublicGamesAuth = false
                                        }
                                    }
                                )
                            } else if (isPinSet == null) {
                                SplashScreen()
                            } else if (!isUnlocked) {
                                val pinMode = if (isPinSet == true) PinScreenMode.ENTER else PinScreenMode.CREATE
                                PinScreen(
                                    viewModel = authViewModel,
                                    mode = pinMode,
                                    showStepLabel = false,
                                    onForgotPin = {
                                        authViewModel.logout {
                                            isUnlocked = false
                                        }
                                    },
                                    onSuccess = {
                                        isUnlocked = true
                                    }
                                )
                            } else if (isAddingAccount) {
                                LoginScreen(
                                    viewModel = authViewModel,
                                    onLoginSuccess = {
                                        isAddingAccount = false
                                    },
                                    isAddingAccount = true,
                                    onCancelAddAccount = {
                                        authViewModel.cancelAddAccount {
                                            isAddingAccount = false
                                        }
                                    }
                                )
                            } else {
                                MainContainerScreen(
                                    onLogout = {
                                        val isLastAccount = savedAccounts.size <= 1
                                        authViewModel.logout {
                                            if (isLastAccount) {
                                                isUnlocked = false
                                            }
                                        }
                                    },
                                    onAddAccount = {
                                        authViewModel.resetState()
                                        isAddingAccount = true
                                    },
                                    authViewModel = authViewModel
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
 * Maket 1.1 "Ochilish ekrani" (`A-Splash.dc.html`):
 * #4F46E5 fon, 112dp oq yumaloq logo kartasi, "Farzandim / Ota-onalar uchun", pastda progress + versiya.
 */
@Composable
private fun SplashScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(IndigoPrimary)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(30.dp),
                color = CardBackground,
                modifier = Modifier.size(112.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_logo),
                        contentDescription = "Farzandim logotipi",
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Farzandim",
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    letterSpacing = (-0.25).sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Ota-onalar uchun",
                    fontSize = 15.sp,
                    color = IndigoPill
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 52.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(120.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(IndigoLight)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.45f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.White)
                )
            }
            Text(
                text = "Versiya ${BuildConfig.VERSION_NAME}",
                fontSize = 12.sp,
                color = IndigoPill
            )
        }
    }
}
