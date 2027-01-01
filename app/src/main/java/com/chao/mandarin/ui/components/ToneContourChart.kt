package com.chao.mandarin.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chao.mandarin.R
import com.chao.mandarin.domain.model.ScoreStatus
import com.chao.mandarin.ui.theme.ChaoAmber
import com.chao.mandarin.ui.theme.ChaoBlue
import com.chao.mandarin.ui.theme.ChaoGreen
import com.chao.mandarin.ui.theme.ChaoRed

/**
 * Draws a Chao 1..5 pitch grid comparing the ideal Mandarin tone contour (dashed blue)
 * against the learner's measured F0 contour (solid green/amber/red).
 */
@Composable
fun ToneContourChart(
    userContour: List<Float>,
    idealContour: List<Float>,
    status: ScoreStatus,
    modifier: Modifier = Modifier,
    sandhiBadge: String? = null
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val userColor = when (status) {
        ScoreStatus.GOOD -> ChaoGreen
        ScoreStatus.UNCERTAIN -> ChaoAmber
        ScoreStatus.NEEDS_REVIEW -> ChaoRed
        ScoreStatus.UNSCORED -> ChaoBlue
    }

    Column(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            LegendDot(color = ChaoBlue, label = stringResource(R.string.tone_chart_ideal))
            LegendDot(color = userColor, label = stringResource(R.string.tone_chart_you))
            Spacer(modifier = Modifier.weight(1f))
            if (!sandhiBadge.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ChaoBlue.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = sandhiBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = ChaoBlue,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End,
                modifier = Modifier
                    .width(24.dp)
                    .height(124.dp)
            ) {
                Text("5", fontSize = 11.sp, color = labelColor)
                Text("3", fontSize = 11.sp, color = labelColor)
                Text("1", fontSize = 11.sp, color = labelColor)
            }
            Spacer(modifier = Modifier.width(6.dp))
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(124.dp)
            ) {
                val padY = 10.dp.toPx()
                val padX = 6.dp.toPx()
                val usableW = size.width - padX * 2f
                val usableH = size.height - padY * 2f

                fun toY(chao: Float): Float {
                    val clamped = chao.coerceIn(1f, 5f)
                    val norm = (clamped - 1f) / 4f
                    return padY + (1f - norm) * usableH
                }

                // 5 Chao horizontal guide lines
                for (level in 1..5) {
                    val y = toY(level.toFloat())
                    drawLine(
                        color = gridColor.copy(alpha = if (level == 1 || level == 5) 0.9f else 0.55f),
                        start = Offset(padX, y),
                        end = Offset(size.width - padX, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                // Ideal reference contour (dashed)
                if (idealContour.size >= 2) {
                    val path = Path()
                    idealContour.forEachIndexed { idx, value ->
                        val x = padX + (idx.toFloat() / idealContour.lastIndex) * usableW
                        val y = toY(value)
                        if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(
                        path = path,
                        color = ChaoBlue.copy(alpha = 0.72f),
                        style = Stroke(
                            width = 3.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 7.dp.toPx()), 0f)
                        )
                    )
                }

                // User measured F0 contour (solid)
                if (userContour.size >= 2) {
                    val path = Path()
                    userContour.forEachIndexed { idx, value ->
                        val x = padX + (idx.toFloat() / userContour.lastIndex) * usableW
                        val y = toY(value)
                        if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(
                        path = path,
                        color = userColor,
                        style = Stroke(
                            width = 4.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                    // Start & end anchor dots
                    val startY = toY(userContour.first())
                    val endY = toY(userContour.last())
                    drawCircle(color = userColor, radius = 4.dp.toPx(), center = Offset(padX, startY))
                    drawCircle(color = userColor, radius = 4.dp.toPx(), center = Offset(size.width - padX, endY))
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Canvas(modifier = Modifier.size(10.dp)) {
            drawCircle(color = color)
        }
        Spacer(modifier = Modifier.width(5.dp))
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
