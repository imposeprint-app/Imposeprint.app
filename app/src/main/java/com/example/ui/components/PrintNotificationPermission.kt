package com.example.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.print.PrintQueueNotificationHelper
import com.example.util.PdfPrintHelper.findActivity

/**
 * Returns a safe wrapper lambda `(onProceed: () -> Unit) -> Unit` that asks for runtime
 * `POST_NOTIFICATIONS` permission on Android 13+ (API 33+) when not yet granted, and ALWAYS
 * invokes `onProceed` after the user responds (or immediately if already granted, below API 33,
 * or if no active Activity is attached) so printing is never blocked or crashed if permission is denied.
 */
@Composable
fun rememberPrintNotificationPermissionRequester(): (onProceed: () -> Unit) -> Unit {
    val context = LocalContext.current
    var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        val action = pendingAction
        pendingAction = null
        action?.invoke()
    }

    return remember(context, launcher) {
        { onProceed ->
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                PrintQueueNotificationHelper.hasNotificationPermission(context)
            ) {
                onProceed()
            } else {
                val activity = context.findActivity()?.takeUnless { it.isFinishing || it.isDestroyed }
                if (activity == null) {
                    onProceed()
                } else if (pendingAction != null) {
                    // A print permission prompt is already active; ignore duplicate tap.
                    return@remember
                } else {
                    pendingAction = onProceed
                    try {
                        launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } catch (_: Throwable) {
                        pendingAction = null
                        onProceed()
                    }
                }
            }
        }
    }
}
