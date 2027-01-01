package com.chao.mandarin.ui.library

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.chao.mandarin.data.repository.BookIllustrationTheme
import com.chao.mandarin.ui.components.TalkieMascotImage
import com.chao.mandarin.ui.components.TalkiePose
import com.chao.mandarin.ui.theme.isTalkieDarkTheme

/**
 * Minimalist single-scene illustration used as compact cover art in [LibraryScreen]
 * and exclusively at the very top of each page in [BookReaderScreen].
 * Zero bitmap bloat — adapts cleanly to Talkie Light (Warm Cream) and Dark (Deep Slate).
 */
@Composable
fun BookSceneBanner(
    theme: BookIllustrationTheme,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isDark = isTalkieDarkTheme()
    val palette = themePalette(theme, isDark)
    val corner = if (compact) 14.dp else 22.dp

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .then(
                if (compact) Modifier.size(width = 74.dp, height = 88.dp)
                else Modifier.fillMaxWidth().height(128.dp)
            )
            .clip(RoundedCornerShape(corner))
            .background(Brush.linearGradient(listOf(palette.first, palette.second)))
    ) {
        if (theme == BookIllustrationTheme.FOX_GREETING) {
            TalkieMascotImage(
                pose = TalkiePose.HERO,
                modifier = Modifier
                    .padding(if (compact) 4.dp else 8.dp)
                    .size(if (compact) 64.dp else 108.dp)
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawMinimalScene(theme = theme, accent = palette.third, isDark = isDark)
            }
        }
    }
}

private fun themePalette(theme: BookIllustrationTheme, isDark: Boolean): Triple<Color, Color, Color> =
    when (theme) {
        BookIllustrationTheme.FOX_GREETING -> if (isDark) Triple(Color(0xFF281A14), Color(0xFF152033), Color(0xFFF97316))
        else Triple(Color(0xFFFFF1E3), Color(0xFFFFE0C2), Color(0xFFF97316))

        BookIllustrationTheme.FAMILY_DINNER -> if (isDark) Triple(Color(0xFF2D1E16), Color(0xFF1E293B), Color(0xFFF59E0B))
        else Triple(Color(0xFFFFF4E0), Color(0xFFFFE4C4), Color(0xFFEA580C))

        BookIllustrationTheme.FRUIT_MARKET -> if (isDark) Triple(Color(0xFF291A1A), Color(0xFF192822), Color(0xFFEF4444))
        else Triple(Color(0xFFFFECEA), Color(0xFFE7F9EE), Color(0xFFDC2626))

        BookIllustrationTheme.SUNNY_PARK -> if (isDark) Triple(Color(0xFF102A24), Color(0xFF16253A), Color(0xFF10B981))
        else Triple(Color(0xFFE6FBF1), Color(0xFFFFF7DC), Color(0xFF059669))

        BookIllustrationTheme.TEA_HOUSE -> if (isDark) Triple(Color(0xFF132623), Color(0xFF261E19), Color(0xFF14B8A6))
        else Triple(Color(0xFFE6F5F1), Color(0xFFFBEFE2), Color(0xFF0D9488))

        BookIllustrationTheme.CAT_HOME -> if (isDark) Triple(Color(0xFF251E2E), Color(0xFF1A2234), Color(0xFFF59E0B))
        else Triple(Color(0xFFF5EEFF), Color(0xFFFFF0DD), Color(0xFFD97706))

        BookIllustrationTheme.STUDY_DESK -> if (isDark) Triple(Color(0xFF142138), Color(0xFF1E293B), Color(0xFF60A5FA))
        else Triple(Color(0xFFEAF2FF), Color(0xFFFFF3E6), Color(0xFF2563EB))

        BookIllustrationTheme.TRAIN_CITY -> if (isDark) Triple(Color(0xFF17223B), Color(0xFF2E1E1D), Color(0xFFF97316))
        else Triple(Color(0xFFE8F1FC), Color(0xFFFFE6DC), Color(0xFFEA580C))

        BookIllustrationTheme.BIRTHDAY_CAKE -> if (isDark) Triple(Color(0xFF2B1C28), Color(0xFF261E14), Color(0xFFF472B6))
        else Triple(Color(0xFFFFEDF4), Color(0xFFFFF4DC), Color(0xFFDB2777))

        BookIllustrationTheme.RAINY_BUS -> if (isDark) Triple(Color(0xFF122334), Color(0xFF1E293B), Color(0xFF38BDF8))
        else Triple(Color(0xFFE6F2FC), Color(0xFFEEF2F6), Color(0xFF0284C7))

        BookIllustrationTheme.RIVER_PONY -> if (isDark) Triple(Color(0xFF0F2633), Color(0xFF162C22), Color(0xFF14B8A6))
        else Triple(Color(0xFFE3F5FA), Color(0xFFE8F8EC), Color(0xFF0D9488))

        BookIllustrationTheme.CROW_PITCHER -> if (isDark) Triple(Color(0xFF262018), Color(0xFF182232), Color(0xFF38BDF8))
        else Triple(Color(0xFFFFF2DE), Color(0xFFE6F1FA), Color(0xFF0284C7))

        BookIllustrationTheme.TORTOISE_HARE -> if (isDark) Triple(Color(0xFF132920), Color(0xFF282016), Color(0xFF10B981))
        else Triple(Color(0xFFE4F7EB), Color(0xFFFFF3DC), Color(0xFF059669))

        BookIllustrationTheme.SHARING_PEARS -> if (isDark) Triple(Color(0xFF262514), Color(0xFF1B291E), Color(0xFFEAB308))
        else Triple(Color(0xFFFFF8DC), Color(0xFFEDF8E4), Color(0xFFCA8A04))

        BookIllustrationTheme.IRON_NEEDLE -> if (isDark) Triple(Color(0xFF1C2333), Color(0xFF24211E), Color(0xFFF97316))
        else Triple(Color(0xFFEDF1F7), Color(0xFFFFF0E1), Color(0xFF475569))

        BookIllustrationTheme.HIGH_SPEED_RAIL -> if (isDark) Triple(Color(0xFF102438), Color(0xFF15292E), Color(0xFF2DD4BF))
        else Triple(Color(0xFFE4F3FF), Color(0xFFE7FAF7), Color(0xFF0F766E))

        BookIllustrationTheme.TAIJI_PARK -> if (isDark) Triple(Color(0xFF142923), Color(0xFF202232), Color(0xFF34D399))
        else Triple(Color(0xFFE4F8F0), Color(0xFFF3F0FA), Color(0xFF059669))

        BookIllustrationTheme.RED_BICYCLE -> if (isDark) Triple(Color(0xFF2C191A), Color(0xFF241E22), Color(0xFFEF4444))
        else Triple(Color(0xFFFFECEA), Color(0xFFFFF5E8), Color(0xFFDC2626))

        BookIllustrationTheme.MOUNTAIN_HIKE -> if (isDark) Triple(Color(0xFF13262E), Color(0xFF1B2922), Color(0xFF10B981))
        else Triple(Color(0xFFE4F4FA), Color(0xFFE9F8EE), Color(0xFF0D9488))

        BookIllustrationTheme.DUMPLING_EVE -> if (isDark) Triple(Color(0xFF311819), Color(0xFF261C14), Color(0xFFEF4444))
        else Triple(Color(0xFFFFE9E5), Color(0xFFFFF2D6), Color(0xFFDC2626))
    }

private fun DrawScope.drawMinimalScene(theme: BookIllustrationTheme, accent: Color, isDark: Boolean) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h / 2f
    val softSurface = if (isDark) Color(0xFF334155) else Color.White.copy(alpha = 0.85f)
    val ground = accent.copy(alpha = if (isDark) 0.24f else 0.16f)

    // Subtle ground horizon arc
    drawOval(
        color = ground,
        topLeft = Offset(-w * 0.15f, h * 0.72f),
        size = Size(w * 1.3f, h * 0.55f)
    )

    when (theme) {
        BookIllustrationTheme.FAMILY_DINNER -> {
            drawCircle(color = accent.copy(alpha = 0.25f), radius = h * 0.26f, center = Offset(cx, cy - h * 0.04f))
            drawRoundRect(
                color = softSurface,
                topLeft = Offset(cx - h * 0.28f, cy + h * 0.04f),
                size = Size(h * 0.56f, h * 0.20f),
                cornerRadius = CornerRadius(h * 0.1f, h * 0.1f)
            )
            drawSteamLine(cx - h * 0.10f, cy - h * 0.18f, accent, h)
            drawSteamLine(cx + h * 0.08f, cy - h * 0.20f, accent, h)
        }
        BookIllustrationTheme.FRUIT_MARKET -> {
            drawCircle(color = accent, radius = h * 0.23f, center = Offset(cx, cy + h * 0.06f))
            drawLine(color = Color(0xFF78350F), start = Offset(cx, cy - h * 0.16f), end = Offset(cx + h * 0.04f, cy - h * 0.28f), strokeWidth = h * 0.04f, cap = StrokeCap.Round)
            drawOval(color = Color(0xFF10B981), topLeft = Offset(cx + h * 0.02f, cy - h * 0.27f), size = Size(h * 0.18f, h * 0.09f))
        }
        BookIllustrationTheme.SUNNY_PARK -> {
            drawCircle(color = Color(0xFFF59E0B), radius = h * 0.16f, center = Offset(cx + h * 0.22f, cy - h * 0.20f))
            drawRoundRect(color = Color(0xFF92400E), topLeft = Offset(cx - h * 0.22f, cy + h * 0.04f), size = Size(h * 0.08f, h * 0.28f), cornerRadius = CornerRadius(6f, 6f))
            drawCircle(color = accent, radius = h * 0.21f, center = Offset(cx - h * 0.18f, cy - h * 0.04f))
        }
        BookIllustrationTheme.TEA_HOUSE -> {
            drawRoundRect(color = softSurface, topLeft = Offset(cx - h * 0.20f, cy - h * 0.02f), size = Size(h * 0.40f, h * 0.30f), cornerRadius = CornerRadius(h * 0.09f, h * 0.09f))
            drawCircle(color = accent, radius = h * 0.09f, center = Offset(cx + h * 0.20f, cy + h * 0.10f), style = Stroke(width = h * 0.045f))
            drawSteamLine(cx - h * 0.07f, cy - h * 0.26f, accent, h)
            drawSteamLine(cx + h * 0.06f, cy - h * 0.28f, accent, h)
        }
        BookIllustrationTheme.CAT_HOME -> {
            val headR = h * 0.20f
            val ears = Path().apply {
                moveTo(cx - headR * 0.8f, cy - headR * 0.3f)
                lineTo(cx - headR * 0.55f, cy - headR * 1.25f)
                lineTo(cx - headR * 0.05f, cy - headR * 0.7f)
                close()
                moveTo(cx + headR * 0.8f, cy - headR * 0.3f)
                lineTo(cx + headR * 0.55f, cy - headR * 1.25f)
                lineTo(cx + headR * 0.05f, cy - headR * 0.7f)
                close()
            }
            drawPath(ears, color = accent)
            drawCircle(color = accent, radius = headR, center = Offset(cx, cy + h * 0.04f))
            drawCircle(color = Color.White, radius = h * 0.03f, center = Offset(cx - headR * 0.38f, cy + h * 0.01f))
            drawCircle(color = Color.White, radius = h * 0.03f, center = Offset(cx + headR * 0.38f, cy + h * 0.01f))
        }
        BookIllustrationTheme.STUDY_DESK -> {
            drawRoundRect(color = accent, topLeft = Offset(cx - h * 0.30f, cy - h * 0.12f), size = Size(h * 0.29f, h * 0.36f), cornerRadius = CornerRadius(10f, 10f))
            drawRoundRect(color = softSurface, topLeft = Offset(cx + h * 0.01f, cy - h * 0.12f), size = Size(h * 0.29f, h * 0.36f), cornerRadius = CornerRadius(10f, 10f))
            drawLine(color = accent.copy(alpha = 0.6f), start = Offset(cx + h * 0.07f, cy - h * 0.02f), end = Offset(cx + h * 0.24f, cy - h * 0.02f), strokeWidth = h * 0.028f, cap = StrokeCap.Round)
            drawLine(color = accent.copy(alpha = 0.6f), start = Offset(cx + h * 0.07f, cy + h * 0.08f), end = Offset(cx + h * 0.24f, cy + h * 0.08f), strokeWidth = h * 0.028f, cap = StrokeCap.Round)
        }
        BookIllustrationTheme.TRAIN_CITY -> {
            val wall = Path().apply {
                moveTo(0f, h * 0.78f)
                lineTo(w * 0.25f, h * 0.44f)
                lineTo(w * 0.55f, h * 0.60f)
                lineTo(w * 0.82f, h * 0.32f)
                lineTo(w, h * 0.42f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(wall, color = accent.copy(alpha = 0.35f))
            drawCircle(color = accent, radius = h * 0.16f, center = Offset(w * 0.25f, h * 0.28f))
        }
        BookIllustrationTheme.BIRTHDAY_CAKE -> {
            drawRoundRect(color = softSurface, topLeft = Offset(cx - h * 0.24f, cy + h * 0.04f), size = Size(h * 0.48f, h * 0.26f), cornerRadius = CornerRadius(12f, 12f))
            drawRoundRect(color = accent, topLeft = Offset(cx - h * 0.24f, cy + h * 0.02f), size = Size(h * 0.48f, h * 0.09f), cornerRadius = CornerRadius(10f, 10f))
            drawRoundRect(color = Color(0xFF60A5FA), topLeft = Offset(cx - h * 0.03f, cy - h * 0.18f), size = Size(h * 0.06f, h * 0.20f), cornerRadius = CornerRadius(6f, 6f))
            drawCircle(color = Color(0xFFF59E0B), radius = h * 0.055f, center = Offset(cx, cy - h * 0.25f))
        }
        BookIllustrationTheme.RAINY_BUS -> {
            drawArc(color = accent, startAngle = 180f, sweepAngle = 180f, useCenter = true, topLeft = Offset(cx - h * 0.28f, cy - h * 0.22f), size = Size(h * 0.56f, h * 0.44f))
            drawLine(color = accent, start = Offset(cx, cy), end = Offset(cx, cy + h * 0.28f), strokeWidth = h * 0.04f, cap = StrokeCap.Round)
            for (dx in listOf(-0.30f, -0.14f, 0.18f, 0.32f)) {
                drawLine(color = accent.copy(alpha = 0.55f), start = Offset(cx + h * dx, cy - h * 0.32f), end = Offset(cx + h * (dx - 0.05f), cy - h * 0.18f), strokeWidth = h * 0.025f, cap = StrokeCap.Round)
            }
        }
        BookIllustrationTheme.RIVER_PONY, BookIllustrationTheme.MOUNTAIN_HIKE -> {
            val peak1 = Path().apply {
                moveTo(w * 0.05f, h * 0.80f)
                lineTo(w * 0.38f, h * 0.24f)
                lineTo(w * 0.70f, h * 0.80f)
                close()
            }
            val peak2 = Path().apply {
                moveTo(w * 0.38f, h * 0.82f)
                lineTo(w * 0.68f, h * 0.34f)
                lineTo(w * 0.96f, h * 0.82f)
                close()
            }
            drawPath(peak1, color = accent.copy(alpha = 0.45f))
            drawPath(peak2, color = accent.copy(alpha = 0.75f))
            drawCircle(color = Color(0xFFF59E0B).copy(alpha = 0.85f), radius = h * 0.11f, center = Offset(w * 0.22f, h * 0.26f))
        }
        BookIllustrationTheme.CROW_PITCHER -> {
            drawRoundRect(color = softSurface, topLeft = Offset(cx - h * 0.16f, cy - h * 0.06f), size = Size(h * 0.32f, h * 0.36f), cornerRadius = CornerRadius(h * 0.08f, h * 0.08f))
            drawRoundRect(color = accent.copy(alpha = 0.75f), topLeft = Offset(cx - h * 0.13f, cy + h * 0.08f), size = Size(h * 0.26f, h * 0.19f), cornerRadius = CornerRadius(8f, 8f))
            drawCircle(color = Color(0xFF475569), radius = h * 0.05f, center = Offset(cx - h * 0.05f, cy + h * 0.22f))
            drawCircle(color = Color(0xFF64748B), radius = h * 0.045f, center = Offset(cx + h * 0.06f, cy + h * 0.23f))
            drawCircle(color = Color(0xFF1E293B), radius = h * 0.07f, center = Offset(cx, cy - h * 0.20f))
        }
        BookIllustrationTheme.TORTOISE_HARE -> {
            drawArc(color = accent, startAngle = 180f, sweepAngle = 180f, useCenter = true, topLeft = Offset(cx - h * 0.28f, cy - h * 0.08f), size = Size(h * 0.56f, h * 0.42f))
            drawCircle(color = accent.copy(alpha = 0.85f), radius = h * 0.09f, center = Offset(cx + h * 0.30f, cy + h * 0.06f))
            drawRoundRect(color = Color(0xFF92400E), topLeft = Offset(cx - h * 0.22f, cy + h * 0.12f), size = Size(h * 0.10f, h * 0.12f), cornerRadius = CornerRadius(8f, 8f))
            drawRoundRect(color = Color(0xFF92400E), topLeft = Offset(cx + h * 0.12f, cy + h * 0.12f), size = Size(h * 0.10f, h * 0.12f), cornerRadius = CornerRadius(8f, 8f))
        }
        BookIllustrationTheme.SHARING_PEARS -> {
            drawCircle(color = accent, radius = h * 0.18f, center = Offset(cx - h * 0.14f, cy + h * 0.08f))
            drawCircle(color = accent.copy(alpha = 0.78f), radius = h * 0.12f, center = Offset(cx + h * 0.18f, cy + h * 0.14f))
            drawOval(color = Color(0xFF10B981), topLeft = Offset(cx - h * 0.14f, cy - h * 0.18f), size = Size(h * 0.12f, h * 0.07f))
        }
        BookIllustrationTheme.IRON_NEEDLE -> {
            drawLine(color = accent, start = Offset(cx - h * 0.30f, cy + h * 0.16f), end = Offset(cx + h * 0.26f, cy - h * 0.16f), strokeWidth = h * 0.08f, cap = StrokeCap.Round)
            drawLine(color = softSurface, start = Offset(cx + h * 0.05f, cy - h * 0.04f), end = Offset(cx + h * 0.34f, cy - h * 0.21f), strokeWidth = h * 0.03f, cap = StrokeCap.Round)
            drawCircle(color = Color(0xFFF59E0B), radius = h * 0.055f, center = Offset(cx + h * 0.32f, cy - h * 0.20f))
        }
        BookIllustrationTheme.HIGH_SPEED_RAIL -> {
            drawRoundRect(color = softSurface, topLeft = Offset(cx - h * 0.48f, cy - h * 0.10f), size = Size(h * 0.88f, h * 0.26f), cornerRadius = CornerRadius(h * 0.14f, h * 0.14f))
            drawRoundRect(color = accent, topLeft = Offset(cx - h * 0.48f, cy + h * 0.04f), size = Size(h * 0.88f, h * 0.07f), cornerRadius = CornerRadius(6f, 6f))
            drawRoundRect(color = accent.copy(alpha = 0.7f), topLeft = Offset(cx - h * 0.32f, cy - h * 0.04f), size = Size(h * 0.16f, h * 0.07f), cornerRadius = CornerRadius(4f, 4f))
            drawRoundRect(color = accent.copy(alpha = 0.7f), topLeft = Offset(cx - h * 0.08f, cy - h * 0.04f), size = Size(h * 0.16f, h * 0.07f), cornerRadius = CornerRadius(4f, 4f))
        }
        BookIllustrationTheme.TAIJI_PARK -> {
            val r = h * 0.25f
            drawCircle(color = softSurface, radius = r, center = Offset(cx, cy))
            drawArc(color = accent, startAngle = -90f, sweepAngle = 180f, useCenter = true, topLeft = Offset(cx - r, cy - r), size = Size(r * 2f, r * 2f))
            drawCircle(color = accent, radius = r * 0.5f, center = Offset(cx, cy - r * 0.5f))
            drawCircle(color = softSurface, radius = r * 0.5f, center = Offset(cx, cy + r * 0.5f))
            drawCircle(color = softSurface, radius = r * 0.15f, center = Offset(cx, cy - r * 0.5f))
            drawCircle(color = accent, radius = r * 0.15f, center = Offset(cx, cy + r * 0.5f))
        }
        BookIllustrationTheme.RED_BICYCLE -> {
            val wr = h * 0.15f
            val lw = Offset(cx - h * 0.22f, cy + h * 0.12f)
            val rw = Offset(cx + h * 0.22f, cy + h * 0.12f)
            drawCircle(color = accent, radius = wr, center = lw, style = Stroke(width = h * 0.04f))
            drawCircle(color = accent, radius = wr, center = rw, style = Stroke(width = h * 0.04f))
            drawLine(color = accent, start = lw, end = Offset(cx - h * 0.04f, cy - h * 0.08f), strokeWidth = h * 0.04f, cap = StrokeCap.Round)
            drawLine(color = accent, start = Offset(cx - h * 0.04f, cy - h * 0.08f), end = rw, strokeWidth = h * 0.04f, cap = StrokeCap.Round)
            drawLine(color = accent, start = lw, end = Offset(cx + h * 0.08f, cy + h * 0.12f), strokeWidth = h * 0.035f, cap = StrokeCap.Round)
        }
        BookIllustrationTheme.DUMPLING_EVE -> {
            drawCircle(color = accent, radius = h * 0.23f, center = Offset(cx, cy - h * 0.02f))
            drawLine(color = Color(0xFFF59E0B), start = Offset(cx - h * 0.12f, cy - h * 0.25f), end = Offset(cx + h * 0.12f, cy - h * 0.25f), strokeWidth = h * 0.045f, cap = StrokeCap.Round)
            drawLine(color = Color(0xFFF59E0B), start = Offset(cx - h * 0.10f, cy + h * 0.21f), end = Offset(cx + h * 0.10f, cy + h * 0.21f), strokeWidth = h * 0.045f, cap = StrokeCap.Round)
            drawLine(color = Color(0xFFF59E0B), start = Offset(cx, cy + h * 0.22f), end = Offset(cx, cy + h * 0.34f), strokeWidth = h * 0.035f, cap = StrokeCap.Round)
        }
        BookIllustrationTheme.FOX_GREETING -> Unit
    }
}

private fun DrawScope.drawSteamLine(x: Float, topY: Float, color: Color, h: Float) {
    val path = Path().apply {
        moveTo(x, topY + h * 0.18f)
        cubicTo(x - h * 0.06f, topY + h * 0.10f, x + h * 0.06f, topY + h * 0.06f, x, topY)
    }
    drawPath(
        path = path,
        color = color.copy(alpha = 0.55f),
        style = Stroke(width = h * 0.032f, cap = StrokeCap.Round)
    )
}
