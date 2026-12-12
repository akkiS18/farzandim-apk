package uz.farzandim.teacher

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.farzandim.teacher.ui.navigation.AppNavigation
import uz.farzandim.teacher.ui.theme.FarzandimTheme
import uz.farzandim.teacher.util.CrashReporter

class MainActivity : FragmentActivity() {

    private val requestNotificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { _ ->
            // Permission result handled
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        checkAndRequestNotificationPermission()
        val pendingCrash = if (BuildConfig.DEBUG) CrashReporter.readPendingCrash(this) else null
        setContent {
            FarzandimTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AppNavigation()
                }
                if (BuildConfig.DEBUG) {
                    var crashText by remember { mutableStateOf(pendingCrash) }
                    crashText?.let { text ->
                        CrashReportDialog(
                            text = text,
                            onCopy = { copyToClipboard(text) },
                            onShare = { shareText(text) },
                            onDismiss = {
                                CrashReporter.clear(this@MainActivity)
                                crashText = null
                            }
                        )
                    }
                }
            }
        }
    }

    private fun copyToClipboard(text: String) {
        val cm = getSystemService(ClipboardManager::class.java)
        cm?.setPrimaryClip(ClipData.newPlainText("crash", text))
        Toast.makeText(this, "Xato matni nusxalandi", Toast.LENGTH_SHORT).show()
    }

    private fun shareText(text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        startActivity(Intent.createChooser(intent, "Xato hisobotini yuborish"))
    }

    private fun checkAndRequestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                requestNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun CrashReportDialog(
    text: String,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ilova oldingi safar xato bilan yopilgan") },
        text = {
            Text(
                text = text,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                modifier = Modifier
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState())
            )
        },
        confirmButton = {
            TextButton(onClick = onShare) { Text("Yuborish") }
        },
        dismissButton = {
            TextButton(onClick = onCopy) { Text("Nusxalash") }
            TextButton(onClick = onDismiss) { Text("Yopish") }
        }
    )
}
