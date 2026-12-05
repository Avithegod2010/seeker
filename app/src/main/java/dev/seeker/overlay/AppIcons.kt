package dev.seeker.overlay

import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface

/**
 * Material Icons (rounded cut), licensed Apache-2.0.
 *
 * The whole icon set ships as one 400 KB font: cheaper than a vector drawable per
 * action, and it keeps the icon picker in part 5 honest, because every action in
 * the registry resolves to a real glyph instead of a placeholder shape.
 */
object AppIcons {

    private var typeface: Typeface? = null

    private val glyphs = mapOf(
        "tune" to 0xe429,
        "home" to 0xe88a,
        "arrow_back" to 0xe5c4,
        "filter_none" to 0xe3e0,
        "notifications" to 0xe7f4,
        "lock" to 0xe897,
        "screenshot" to 0xf056,
        "splitscreen" to 0xf06d,
        "flashlight_on" to 0xf00b,
        "brightness_high" to 0xe1ac,
        "brightness_low" to 0xe1ad,
        "brightness_auto" to 0xe1ab,
        "volume_up" to 0xe050,
        "volume_down" to 0xe04d,
        "volume_off" to 0xe04f,
        "play_arrow" to 0xe037,
        "skip_next" to 0xe044,
        "skip_previous" to 0xe045,
        "power_settings_new" to 0xe8ac,
        "apps" to 0xe5c3,
        "link" to 0xe157,
        "search" to 0xe8b6,
        "screen_rotation" to 0xe1c1,
        "info" to 0xe88e,
        "close" to 0xe5cd,
        "notifications_off" to 0xe7f6,
        "dark_mode" to 0xe51c,
        "wifi" to 0xe63e,
        "bluetooth" to 0xe1a7,
        "graphic_eq" to 0xe1b8,
        "fullscreen" to 0xe5d0,
        "layers" to 0xe53b,
        "dashboard" to 0xe871,
        "settings" to 0xe8b8,
        "add" to 0xe145,
        "edit" to 0xe3c9,
        "palette" to 0xe40a,
        "expand_more" to 0xe5cf,
        "expand_less" to 0xe5ce,
        "refresh" to 0xe5d5,
        "check" to 0xe5ca,
        "schedule" to 0xe8b5,
    )

    fun glyph(name: String): String? =
        glyphs[name]?.let { String(Character.toChars(it)) }

    fun paint(context: Context, sizePx: Float, color: Int): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            val face = typeface ?: Typeface
                .createFromAsset(context.assets, FONT_ASSET)
                .also { typeface = it }
            typeface = face
            textSize = sizePx
            textAlign = Paint.Align.CENTER
            this.color = color
        }

    private const val FONT_ASSET = "MaterialIconsRound-Regular.otf"
}
