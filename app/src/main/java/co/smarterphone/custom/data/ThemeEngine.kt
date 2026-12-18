package co.smarterphone.custom.data

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import co.smarterphone.custom.R

enum class LauncherThemeId(val title: String, val blurb: String) {
    PAPER("Paper", "Black on off-white, like an e-reader."),
    ORGANIZER("Organizer LCD", "1990s gray-green organizer screen."),
    BACKLIGHT("Backlight", "Early-2000s cool blue-white glow."),
    AMBER("Amber", "Warm orange backlit keypad phone."),
    TERMINAL("Terminal", "Old monitor bright phosphor green."),
    CRASH("Crash", "Retro blue crash screen & gray."),
    COLOR("Color", "Early color phone with blue highlight."),
    AMOLED("AMOLED Black", "True #000000 black for max battery."),
    CUSTOM("Custom Studio", "Your own Paper, Ink, and Accent hex colors.")
}

enum class LauncherFontId(val title: String) {
    PLEX_MONO("IBM Plex Mono"),
    PIXEL("Silkscreen Pixel"),
    SANS("Clean Sans"),
    SERIF("Classic Serif")
}

data class LauncherPalette(
    val paper: Color,
    val surface: Color,
    val ink: Color,
    val dim: Color,
    val accent: Color,
    val onAccent: Color,
    val border: Color,
    val isDark: Boolean
)

object ThemeEngine {
    val plexMonoFamily = FontFamily(
        Font(R.font.plex_mono_regular, FontWeight.Normal),
        Font(R.font.plex_mono_medium, FontWeight.Medium),
        Font(R.font.plex_mono_semibold, FontWeight.SemiBold)
    )
    val pixelFamily = FontFamily(Font(R.font.silkscreen, FontWeight.Normal))

    fun fontFamily(id: LauncherFontId): FontFamily = when (id) {
        LauncherFontId.PLEX_MONO -> plexMonoFamily
        LauncherFontId.PIXEL -> pixelFamily
        LauncherFontId.SANS -> FontFamily.SansSerif
        LauncherFontId.SERIF -> FontFamily.Serif
    }

    fun parseHex(hex: String, fallback: Color): Color = try {
        val clean = hex.trim().removePrefix("#")
        val value = clean.toLong(16)
        when (clean.length) {
            6 -> Color(0xFF000000L or value)
            8 -> Color(value)
            else -> fallback
        }
    } catch (_: Exception) {
        fallback
    }

    fun palette(
        themeId: LauncherThemeId,
        dark: Boolean,
        highContrast: Boolean,
        customPaper: String,
        customInk: String,
        customAccent: String
    ): LauncherPalette {
        val base = when (themeId) {
            LauncherThemeId.PAPER -> if (!dark) LauncherPalette(
                paper = Color(0xFFF3EFE6), surface = Color(0xFFE7E2D6),
                ink = Color(0xFF181816), dim = Color(0xFF636058),
                accent = Color(0xFF181816), onAccent = Color(0xFFF3EFE6),
                border = Color(0xFFBEB8AA), isDark = false
            ) else LauncherPalette(
                paper = Color(0xFF161614), surface = Color(0xFF22221F),
                ink = Color(0xFFECE7DC), dim = Color(0xFF9C978B),
                accent = Color(0xFFECE7DC), onAccent = Color(0xFF161614),
                border = Color(0xFF3A3A35), isDark = true
            )

            LauncherThemeId.ORGANIZER -> if (!dark) LauncherPalette(
                paper = Color(0xFF9DB094), surface = Color(0xFF8EA185),
                ink = Color(0xFF192416), dim = Color(0xFF3E4E39),
                accent = Color(0xFF192416), onAccent = Color(0xFF9DB094),
                border = Color(0xFF607259), isDark = false
            ) else LauncherPalette(
                paper = Color(0xFF182217), surface = Color(0xFF233021),
                ink = Color(0xFF9DB094), dim = Color(0xFF6B7E65),
                accent = Color(0xFFB3C7A9), onAccent = Color(0xFF182217),
                border = Color(0xFF384A35), isDark = true
            )

            LauncherThemeId.BACKLIGHT -> if (!dark) LauncherPalette(
                paper = Color(0xFFD6E9F2), surface = Color(0xFFC3DCE8),
                ink = Color(0xFF0E2333), dim = Color(0xFF426075),
                accent = Color(0xFF0D4E7A), onAccent = Color(0xFFEAF6FC),
                border = Color(0xFF8FB4C7), isDark = false
            ) else LauncherPalette(
                paper = Color(0xFF0B1C28), surface = Color(0xFF142A3A),
                ink = Color(0xFFCAE9F8), dim = Color(0xFF72A1B8),
                accent = Color(0xFF5EC2F2), onAccent = Color(0xFF0B1C28),
                border = Color(0xFF264961), isDark = true
            )

            LauncherThemeId.AMBER -> if (!dark) LauncherPalette(
                paper = Color(0xFFF6B756), surface = Color(0xFFE6A440),
                ink = Color(0xFF2A1500), dim = Color(0xFF6E3E09),
                accent = Color(0xFF2A1500), onAccent = Color(0xFFF6B756),
                border = Color(0xFFA96D1C), isDark = false
            ) else LauncherPalette(
                paper = Color(0xFF1A0E03), surface = Color(0xFF281606),
                ink = Color(0xFFFFB23F), dim = Color(0xFFB5721C),
                accent = Color(0xFFFFB23F), onAccent = Color(0xFF1A0E03),
                border = Color(0xFF59340B), isDark = true
            )

            LauncherThemeId.TERMINAL -> if (!dark) LauncherPalette(
                paper = Color(0xFFD6F5D6), surface = Color(0xFFBEE8BE),
                ink = Color(0xFF092B09), dim = Color(0xFF2A622A),
                accent = Color(0xFF092B09), onAccent = Color(0xFFD6F5D6),
                border = Color(0xFF6EA96E), isDark = false
            ) else LauncherPalette(
                paper = Color(0xFF061106), surface = Color(0xFF0D1F0D),
                ink = Color(0xFF4AF626), dim = Color(0xFF2B8F1A),
                accent = Color(0xFF4AF626), onAccent = Color(0xFF061106),
                border = Color(0xFF1C4F16), isDark = true
            )

            LauncherThemeId.CRASH -> if (!dark) LauncherPalette(
                paper = Color(0xFFD9DCE2), surface = Color(0xFFC8CCD4),
                ink = Color(0xFF001EA8), dim = Color(0xFF3E509E),
                accent = Color(0xFF001EA8), onAccent = Color(0xFFFFFFFF),
                border = Color(0xFF8C96B8), isDark = false
            ) else LauncherPalette(
                paper = Color(0xFF001BA8), surface = Color(0xFF0A27BF),
                ink = Color(0xFFF0F2F7), dim = Color(0xFFA7B5ED),
                accent = Color(0xFFFFFFFF), onAccent = Color(0xFF001BA8),
                border = Color(0xFF4862D9), isDark = true
            )

            LauncherThemeId.COLOR -> if (!dark) LauncherPalette(
                paper = Color(0xFFF5F6FA), surface = Color(0xFFE6E9F2),
                ink = Color(0xFF161A26), dim = Color(0xFF5D657A),
                accent = Color(0xFF1E5EFF), onAccent = Color(0xFFFFFFFF),
                border = Color(0xFFC2C9DB), isDark = false
            ) else LauncherPalette(
                paper = Color(0xFF10131C), surface = Color(0xFF1B2030),
                ink = Color(0xFFF0F3FA), dim = Color(0xFF8E99B5),
                accent = Color(0xFF4D82FF), onAccent = Color(0xFF090D18),
                border = Color(0xFF313A52), isDark = true
            )

            LauncherThemeId.AMOLED -> LauncherPalette(
                paper = Color(0xFF000000), surface = Color(0xFF0D0D0D),
                ink = Color(0xFFF4F4F4), dim = Color(0xFF888888),
                accent = Color(0xFFFFFFFF), onAccent = Color(0xFF000000),
                border = Color(0xFF292929), isDark = true
            )

            LauncherThemeId.CUSTOM -> {
                val p = parseHex(customPaper, Color(0xFF121212))
                val i = parseHex(customInk, Color(0xFFEEEEEE))
                val a = parseHex(customAccent, Color(0xFF4D82FF))
                val lum = (0.299f * p.red + 0.587f * p.green + 0.114f * p.blue)
                val isD = lum < 0.5f
                LauncherPalette(
                    paper = p,
                    surface = if (isD) Color(
                        (p.red + 0.06f).coerceAtMost(1f),
                        (p.green + 0.06f).coerceAtMost(1f),
                        (p.blue + 0.06f).coerceAtMost(1f)
                    ) else Color(
                        (p.red - 0.05f).coerceAtLeast(0f),
                        (p.green - 0.05f).coerceAtLeast(0f),
                        (p.blue - 0.05f).coerceAtLeast(0f)
                    ),
                    ink = i,
                    dim = i.copy(alpha = 0.65f),
                    accent = a,
                    onAccent = if (0.299f * a.red + 0.587f * a.green + 0.114f * a.blue < 0.5f) Color.White else Color.Black,
                    border = i.copy(alpha = 0.30f),
                    isDark = isD
                )
            }
        }
        return if (highContrast) {
            base.copy(
                dim = base.ink.copy(alpha = 0.85f),
                border = base.ink.copy(alpha = 0.65f)
            )
        } else base
    }
}
