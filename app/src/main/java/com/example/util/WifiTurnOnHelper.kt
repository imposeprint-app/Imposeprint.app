package com.example.util

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.ExpressiveAlertDialog
import com.example.ui.theme.LocalIsLightCanvasTone
import kotlinx.coroutines.delay

enum class WifiPromptPurpose {
    PRINT,
    SCAN
}

object WifiTurnOnHelper {

    internal fun resolveWifiAvailability(
        wifiManagerEnabled: Boolean?,
        hasWifiTransport: Boolean
    ): Boolean {
        return wifiManagerEnabled ?: hasWifiTransport
    }

    internal fun resolveWifiSettingsAction(sdkInt: Int = Build.VERSION.SDK_INT): String {
        return if (sdkInt >= Build.VERSION_CODES.Q) {
            Settings.Panel.ACTION_WIFI
        } else {
            Settings.ACTION_WIFI_SETTINGS
        }
    }

    fun isWifiEnabled(context: Context): Boolean {
        val appCtx = context.applicationContext ?: context
        val wifiManagerEnabled: Boolean? = runCatching {
            val wm = appCtx.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            wm?.isWifiEnabled
        }.onFailure { com.example.util.AppLogger.d("WifiTurnOnHelper", "Operation failed", it) }.getOrNull()

        val hasWifiTransport: Boolean = runCatching {
            val cm = appCtx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val active = cm?.activeNetwork ?: return@runCatching false
            cm.getNetworkCapabilities(active)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        }.onFailure { com.example.util.AppLogger.d("WifiTurnOnHelper", "Operation failed", it) }.getOrDefault(false)

        return resolveWifiAvailability(
            wifiManagerEnabled = wifiManagerEnabled,
            hasWifiTransport = hasWifiTransport
        )
    }

    fun launchEnableWifiPanel(context: Context): Boolean {
        val candidateActions = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(Settings.Panel.ACTION_WIFI)
            }
            add(Settings.ACTION_WIFI_SETTINGS)
            add(Settings.ACTION_SETTINGS)
        }
        val pm = context.packageManager
        for (action in candidateActions) {
            val intent = Intent(action).apply {
                if (context !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            val canHandle = runCatching { intent.resolveActivity(pm) != null }.onFailure { com.example.util.AppLogger.d("WifiTurnOnHelper", "Operation failed", it) }.getOrDefault(false)
            if (canHandle) {
                val started = runCatching {
                    context.startActivity(intent)
                    true
                }.onFailure { com.example.util.AppLogger.d("WifiTurnOnHelper", "Operation failed", it) }.getOrDefault(false)
                if (started) return true
            }
        }
        return false
    }
}

/**
 * Shown strictly on demand when the user attempts to Print or Scan over Wi-Fi while Wi-Fi is off.
 * Automatically detects when Wi-Fi is turned back on (via native Settings Panel return or Quick Settings)
 * and invokes [onWifiEnabled].
 */
@Composable
fun WifiRequiredPromptDialog(
    purpose: WifiPromptPurpose,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
    onWifiEnabled: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scheme = MaterialTheme.colorScheme
    val isLightTone = LocalIsLightCanvasTone.current
    val titleColor = scheme.onSurface
    val bodyColor = scheme.onSurfaceVariant

    val latestOnWifiEnabled by rememberUpdatedState(onWifiEnabled)
    var resumeTrigger by remember { mutableIntStateOf(0) }
    var triggered by remember { mutableIntStateOf(0) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                resumeTrigger += 1
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Check right on resume and gently while visible so both Settings.Panel and Quick Settings toggles auto-continue
    LaunchedEffect(resumeTrigger) {
        val checks = if (resumeTrigger > 0) listOf(0L, 250L, 600L) else listOf(0L)
        for (waitMs in checks) {
            if (waitMs > 0L) delay(waitMs)
            if (triggered == 0 && WifiTurnOnHelper.isWifiEnabled(context)) {
                triggered = 1
                latestOnWifiEnabled()
                return@LaunchedEffect
            }
        }
    }

    LaunchedEffect(Unit) {
        while (triggered == 0) {
            delay(650L)
            if (triggered == 0 && WifiTurnOnHelper.isWifiEnabled(context)) {
                triggered = 1
                latestOnWifiEnabled()
                return@LaunchedEffect
            }
        }
    }

    val titleText = when (purpose) {
        WifiPromptPurpose.PRINT -> tr("Turn On Wi-Fi to Print")
        WifiPromptPurpose.SCAN -> tr("Turn On Wi-Fi to Scan")
    }
    val messageText = when (purpose) {
        WifiPromptPurpose.PRINT -> tr(
            "Wi-Fi is currently turned off. Turn on Wi-Fi to find and send this document to your printer."
        )
        WifiPromptPurpose.SCAN -> tr(
            "Wi-Fi is currently turned off. Turn on Wi-Fi to connect to your printer scanner."
        )
    }

    ExpressiveAlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("wifi_prompt_dialog"),
        cornerRadius = 28.dp,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = scheme.primary.copy(alpha = 0.14f),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = WifiOffIcon,
                            contentDescription = null,
                            tint = scheme.primary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
                Text(
                    text = titleText,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = titleColor
                )
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = messageText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = bodyColor
                )
                if (!secondaryActionLabel.isNullOrBlank() && onSecondaryAction != null) {
                    OutlinedButton(
                        onClick = onSecondaryAction,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("wifi_prompt_secondary_button")
                    ) {
                        Text(
                            text = secondaryActionLabel,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (WifiTurnOnHelper.isWifiEnabled(context)) {
                        if (triggered == 0) {
                            triggered = 1
                            latestOnWifiEnabled()
                        }
                    } else {
                        WifiTurnOnHelper.launchEnableWifiPanel(context)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = scheme.primary,
                    contentColor = scheme.onPrimary
                ),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("wifi_prompt_turn_on_button")
            ) {
                Icon(
                    imageVector = WifiIcon,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .size(18.dp)
                )
                Text(
                    text = tr("Turn On Wi-Fi"),
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("wifi_prompt_dismiss_button")
            ) {
                Text(
                    text = tr("Cancel"),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    )
}

private val WifiIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "Wifi",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(1f, 9f)
            lineToRelative(2f, 2f)
            curveToRelative(4.97f, -4.97f, 13.03f, -4.97f, 18f, 0f)
            lineToRelative(2f, -2f)
            curveTo(16.93f, 2.93f, 7.08f, 2.93f, 1f, 9f)
            close()
            moveTo(9f, 17f)
            lineToRelative(3f, 3f)
            lineToRelative(3f, -3f)
            curveToRelative(-1.65f, -1.66f, -4.34f, -1.66f, -6f, 0f)
            close()
            moveTo(5f, 13f)
            lineToRelative(2f, 2f)
            curveToRelative(2.76f, -2.76f, 7.24f, -2.76f, 10f, 0f)
            lineToRelative(2f, -2f)
            curveTo(15.14f, 9.14f, 8.87f, 9.14f, 5f, 13f)
            close()
        }
    }.build()
}

private val WifiOffIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "WifiOff",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(22.99f, 9f)
            curveTo(19.15f, 5.16f, 13.8f, 3.76f, 8.84f, 4.78f)
            lineToRelative(2.52f, 2.52f)
            curveToRelative(3.47f, -0.17f, 6.99f, 1.05f, 9.63f, 3.7f)
            lineToRelative(2f, -2f)
            close()
            moveTo(18.99f, 13f)
            curveToRelative(-1.29f, -1.29f, -2.84f, -2.13f, -4.49f, -2.56f)
            lineToRelative(3.53f, 3.53f)
            lineToRelative(0.96f, -0.97f)
            close()
            moveTo(2f, 3.05f)
            lineTo(5.07f, 6.1f)
            curveTo(3.6f, 6.82f, 2.22f, 7.78f, 1f, 9f)
            lineToRelative(1.99f, 2f)
            curveToRelative(1.24f, -1.24f, 2.67f, -2.16f, 4.2f, -2.77f)
            lineToRelative(2.24f, 2.24f)
            curveTo(7.81f, 10.89f, 6.27f, 11.73f, 5f, 13f)
            verticalLineToRelative(0.01f)
            lineTo(6.99f, 15f)
            curveToRelative(1.36f, -1.36f, 3.14f, -2.04f, 4.92f, -2.06f)
            lineTo(18.98f, 20f)
            lineToRelative(1.27f, -1.26f)
            lineTo(3.29f, 1.79f)
            lineTo(2f, 3.05f)
            close()
            moveTo(9f, 17f)
            lineToRelative(3f, 3f)
            lineToRelative(3f, -3f)
            curveToRelative(-1.65f, -1.66f, -4.34f, -1.66f, -6f, 0f)
            close()
        }
    }.build()
}
