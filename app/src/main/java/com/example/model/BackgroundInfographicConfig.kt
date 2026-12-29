package com.example.model

import androidx.compose.runtime.Immutable
import org.json.JSONObject

/**
 * Ambient visual background options for Page Weaver's backdrop layer.
 */
enum class BackgroundInfographicStyle(
    val id: String,
    val label: String,
    val shortLabel: String,
    val description: String
) {
    NONE(
        id = "none",
        label = "Off (Clean)",
        shortLabel = "Off",
        description = "Clean theme backdrop without background graphics"
    ),
    CIRCLES(
        id = "circles",
        label = "Circles",
        shortLabel = "Circles",
        description = "Soft floating translucent circles drifting across the backdrop"
    ),
    RINGS(
        id = "rings",
        label = "Rings",
        shortLabel = "Rings",
        description = "Concentric geometric rings and subtle orbital halos"
    ),
    MESH(
        id = "mesh",
        label = "Mesh",
        shortLabel = "Mesh",
        description = "Smooth luminous multi-tone gradient mesh waves"
    ),
    GRID(
        id = "grid",
        label = "Grid",
        shortLabel = "Grid",
        description = "Crisp architectural grid lines with subtle glowing intersections"
    ),
    PARTICLES(
        id = "particles",
        label = "Particles",
        shortLabel = "Particles",
        description = "Floating micro-particles linked by delicate constellation threads"
    ),
    SNOW(
        id = "snow",
        label = "Snow",
        shortLabel = "Snow",
        description = "Gentle multi-depth drifting snowflakes and soft frost bokeh"
    ),
    SPACE(
        id = "space",
        label = "Space",
        shortLabel = "Space",
        description = "Twinkling deep starfield with soft nebula clouds and orbital arcs"
    ),
    LAVA_LAMP(
        id = "lava_lamp",
        label = "Lava Lamp",
        shortLabel = "Lava Lamp",
        description = "Smooth rising and merging glowing organic lava blobs"
    ),
    CUSTOM_IMAGE(
        id = "custom_image",
        label = "Custom Image",
        shortLabel = "Custom",
        description = "Your own graphic or image chosen from Photos"
    );

    companion object {
        fun fromId(raw: String?): BackgroundInfographicStyle {
            if (raw.isNullOrBlank()) return NONE
            val direct = entries.find {
                it.id.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true)
            }
            if (direct != null) return direct
            // Graceful migration for previously saved legacy style IDs
            return when (raw.lowercase()) {
                "print_telemetry" -> RINGS
                "imposition_blueprint" -> GRID
                "workflow_pipeline" -> PARTICLES
                "editorial_grid" -> MESH
                "fold_geometry" -> CIRCLES
                else -> NONE
            }
        }
    }
}

/**
 * Controls which Page Weaver screens display the background graphic layer.
 */
enum class BackgroundInfographicScope(val id: String, val label: String) {
    BOTH("both", "Home & Editor"),
    HOME_ONLY("home_only", "Home Only"),
    EDITOR_ONLY("editor_only", "Editor Only");

    companion object {
        fun fromId(raw: String?): BackgroundInfographicScope {
            if (raw.isNullOrBlank()) return BOTH
            return entries.find {
                it.id.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true)
            } ?: BOTH
        }
    }
}

/**
 * Target screen identifier evaluated against [BackgroundInfographicScope].
 */
enum class BackgroundInfographicTarget {
    HOME,
    EDITOR,
    PREVIEW
}

/**
 * Fit mode for user-imported custom background images.
 */
enum class BackgroundInfographicImageFit(val id: String, val label: String) {
    COVER("cover", "Cover"),
    CONTAIN("contain", "Fit"),
    TILE("tile", "Tile");

    companion object {
        fun fromId(raw: String?): BackgroundInfographicImageFit {
            if (raw.isNullOrBlank()) return COVER
            return entries.find {
                it.id.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true)
            } ?: COVER
        }
    }
}

/**
 * Optional workspace telemetry snapshot preserved for call-site compatibility.
 */
@Immutable
data class BackgroundInfographicTelemetry(
    val totalDocs: Int = 0,
    val totalPages: Int = 0,
    val totalSheets: Int = 0,
    val paperSavedPercent: Int = 0
) {
    companion object {
        val SAMPLE = BackgroundInfographicTelemetry(
            totalDocs = 12,
            totalPages = 84,
            totalSheets = 42,
            paperSavedPercent = 50
        )
    }
}

/**
 * Persistent configuration for Page Weaver's background graphic layer.
 */
@Immutable
data class BackgroundInfographicConfig(
    val style: BackgroundInfographicStyle = BackgroundInfographicStyle.NONE,
    val scope: BackgroundInfographicScope = BackgroundInfographicScope.BOTH,
    val opacity: Float = DEFAULT_OPACITY,
    val scale: Float = DEFAULT_SCALE,
    val tintWithTheme: Boolean = true,
    val customImagePath: String? = null,
    val imageFit: BackgroundInfographicImageFit = BackgroundInfographicImageFit.COVER,
    val animateMotion: Boolean = true
) {
    val isEnabled: Boolean
        get() = style != BackgroundInfographicStyle.NONE

    val hasValidCustomImage: Boolean
        get() = !customImagePath.isNullOrBlank()

    val hasRenderablePattern: Boolean
        get() = style != BackgroundInfographicStyle.NONE &&
            (style != BackgroundInfographicStyle.CUSTOM_IMAGE || hasValidCustomImage)

    fun shouldRenderOn(target: BackgroundInfographicTarget): Boolean {
        if (!hasRenderablePattern) return false
        return when (target) {
            BackgroundInfographicTarget.PREVIEW -> true
            BackgroundInfographicTarget.HOME ->
                scope == BackgroundInfographicScope.BOTH || scope == BackgroundInfographicScope.HOME_ONLY
            BackgroundInfographicTarget.EDITOR ->
                scope == BackgroundInfographicScope.BOTH || scope == BackgroundInfographicScope.EDITOR_ONLY
        }
    }

    fun sanitized(): BackgroundInfographicConfig {
        val safeOpacity = if (opacity.isFinite()) opacity.coerceIn(MIN_OPACITY, MAX_OPACITY) else DEFAULT_OPACITY
        val safeScale = if (scale.isFinite()) scale.coerceIn(MIN_SCALE, MAX_SCALE) else DEFAULT_SCALE
        val safePath = customImagePath?.trim()?.takeIf { it.isNotEmpty() }
        return copy(
            opacity = safeOpacity,
            scale = safeScale,
            customImagePath = safePath
        )
    }

    fun toJson(): JSONObject {
        val clean = sanitized()
        return JSONObject().apply {
            put("style", clean.style.id)
            put("scope", clean.scope.id)
            put("opacity", clean.opacity.toDouble())
            put("scale", clean.scale.toDouble())
            put("tintWithTheme", clean.tintWithTheme)
            put("customImagePath", clean.customImagePath ?: "")
            put("imageFit", clean.imageFit.id)
            put("animateMotion", clean.animateMotion)
        }
    }

    companion object {
        const val MIN_OPACITY = 0.05f
        const val MAX_OPACITY = 0.70f
        const val DEFAULT_OPACITY = 0.30f

        const val MIN_SCALE = 0.75f
        const val MAX_SCALE = 1.45f
        const val DEFAULT_SCALE = 1.0f

        val DEFAULT = BackgroundInfographicConfig()

        fun fromJson(obj: JSONObject?, fallback: BackgroundInfographicConfig = DEFAULT): BackgroundInfographicConfig {
            if (obj == null) return fallback.sanitized()
            val rawOpacity = obj.optDouble("opacity", fallback.opacity.toDouble()).toFloat()
            val rawScale = obj.optDouble("scale", fallback.scale.toDouble()).toFloat()
            val rawPath = (obj.optString("customImagePath", fallback.customImagePath ?: "") ?: "").trim()
            val animate = if (obj.has("animateMotion")) {
                obj.optBoolean("animateMotion", fallback.animateMotion)
            } else {
                obj.optBoolean("showLiveMetrics", fallback.animateMotion)
            }
            return BackgroundInfographicConfig(
                style = BackgroundInfographicStyle.fromId(obj.optString("style", fallback.style.id)),
                scope = BackgroundInfographicScope.fromId(obj.optString("scope", fallback.scope.id)),
                opacity = rawOpacity,
                scale = rawScale,
                tintWithTheme = obj.optBoolean("tintWithTheme", fallback.tintWithTheme),
                customImagePath = rawPath.ifBlank { null },
                imageFit = BackgroundInfographicImageFit.fromId(obj.optString("imageFit", fallback.imageFit.id)),
                animateMotion = animate
            ).sanitized()
        }
    }
}
