package uz.farzandim.teacher.util

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.UpdateAvailability

data class AppUpdateState(
    val isUpdateAvailable: Boolean = false,
    val availableVersionCode: Int? = null
)

object AppUpdateHelper {

    private const val UPDATE_REQUEST_CODE = 4091

    @Volatile
    var hasDismissedUpdateModalInSession: Boolean = false

    /**
     * Checks Google Play for a newer version of the app.
     * Fails gracefully (returns isUpdateAvailable = false) on devices without Play Store.
     */
    fun checkForUpdate(context: Context, onResult: (AppUpdateState) -> Unit) {
        try {
            val manager = AppUpdateManagerFactory.create(context.applicationContext)
            manager.appUpdateInfo
                .addOnSuccessListener { info ->
                    val available = info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE ||
                        info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS
                    onResult(
                        AppUpdateState(
                            isUpdateAvailable = available,
                            availableVersionCode = if (available) info.availableVersionCode() else null
                        )
                    )
                }
                .addOnFailureListener {
                    onResult(AppUpdateState(isUpdateAvailable = false))
                }
        } catch (_: Throwable) {
            onResult(AppUpdateState(isUpdateAvailable = false))
        }
    }

    /**
     * Attempts Google Play in-app update if allowed, and falls back to opening the Play Store listing.
     */
    fun triggerUpdateOrOpenStore(context: Context) {
        val activity = context.findActivity()
        if (activity != null) {
            try {
                val manager = AppUpdateManagerFactory.create(context.applicationContext)
                manager.appUpdateInfo
                    .addOnSuccessListener { info ->
                        val isUpdateReady =
                            info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE ||
                                info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS
                        val updateType = when {
                            info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE) -> AppUpdateType.IMMEDIATE
                            info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE) -> AppUpdateType.FLEXIBLE
                            else -> null
                        }
                        if (isUpdateReady && updateType != null) {
                            val started = manager.startUpdateFlowForResult(
                                info,
                                activity,
                                AppUpdateOptions.defaultOptions(updateType),
                                UPDATE_REQUEST_CODE
                            )
                            if (!started) {
                                openPlayStore(context)
                            }
                        } else {
                            openPlayStore(context)
                        }
                    }
                    .addOnFailureListener {
                        openPlayStore(context)
                    }
                return
            } catch (_: Throwable) {
                // Fall back to Play Store browser link below
            }
        }
        openPlayStore(context)
    }

    fun openPlayStore(context: Context) {
        val packageName = context.packageName.removeSuffix(".debug")
        try {
            val marketIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("market://details?id=$packageName")
            ).apply {
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(marketIntent)
        } catch (_: Exception) {
            try {
                val webIntent = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://play.google.com/store/apps/details?id=$packageName")
                ).apply {
                    addCategory(Intent.CATEGORY_BROWSABLE)
                    if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(webIntent)
            } catch (_: Exception) {
                Toast.makeText(
                    context,
                    "https://play.google.com/store/apps/details?id=$packageName",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}
