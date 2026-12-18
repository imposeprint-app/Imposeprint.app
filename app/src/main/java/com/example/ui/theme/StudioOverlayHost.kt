package com.example.ui.theme

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import dev.chrisbanes.haze.HazeState

/**
 * Coordinates same-window layered overlays (full-screen studios, crop, settings, alerts, popups)
 * inside MainActivity's Compose hierarchy so every studio & modal can run hardware-accelerated
 * real-time Haze backdrop blur directly over the exact previous screen underneath it.
 */
class StudioOverlayEntry(
    val token: Any,
    isFullScreen: Boolean,
    onDismissRequest: () -> Unit,
    onBackOverride: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.(
        dismissAnimated: () -> Unit,
        dialogMotion: ExpressiveDialogMotionController,
        predictiveBackState: PredictiveBackState
    ) -> Unit
) {
    val layerHazeState: HazeState = HazeState()

    var isFullScreenState by mutableStateOf(isFullScreen)
    var onDismissRequestState by mutableStateOf(onDismissRequest)
    var onBackOverrideState by mutableStateOf(onBackOverride)
    var modifierState by mutableStateOf(modifier)
    var contentState by mutableStateOf(content)
}

class StudioOverlayHost {
    val entries = mutableStateListOf<StudioOverlayEntry>()

    fun register(entry: StudioOverlayEntry) {
        if (entries.none { it.token === entry.token }) {
            entries.add(entry)
        }
    }

    fun unregister(token: Any) {
        entries.removeAll { it.token === token }
    }
}

@Composable
fun rememberStudioOverlayHost(): StudioOverlayHost = remember { StudioOverlayHost() }

val LocalStudioOverlayHost = compositionLocalOf<StudioOverlayHost?> { null }
