package com.omni.core.designsystem

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.omni.core.model.Availability
import com.omni.core.model.TelemetryValue

/** Placeholder shown when a measurement is unknown/unavailable/failed. */
const val UNAVAILABLE_LABEL = "—" // em dash: visibly *not* a numeric zero

/** Maps an availability state to the label the UI should show for it. */
fun availabilityLabel(availability: Availability): String = when (availability) {
    Availability.AVAILABLE -> ""
    Availability.UNKNOWN -> "Unknown"
    Availability.UNAVAILABLE -> "Not available"
    Availability.FAILED -> "Collection failed"
}

/** Convenience: value text or an explicit unavailable placeholder. */
@Composable
fun <T> TelemetryValue<T>.displayText(format: (T) -> String): String =
    if (isAvailable) format(value!!) else UNAVAILABLE_LABEL

@Composable
fun StatusChip(
    label: String,
    accent: Color = OmniColors.AccentBlue,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .backgroundChip()
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .backgroundCircle(accent)
        )
        Spacer(Modifier.width(7.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = OmniColors.Silver
        )
    }
}

private fun Modifier.backgroundChip(): Modifier = this.then(
    Modifier.backgroundShape(OmniColors.SecondaryBackground.copy(alpha = 0.75f), 50)
)

private fun Modifier.backgroundCircle(color: Color): Modifier =
    this.then(Modifier.backgroundShape(color, 50))

private fun Modifier.backgroundShape(color: Color, cornerPercent: Int): Modifier =
    this.then(
        androidx.compose.foundation.background(
            color = color,
            shape = androidx.compose.foundation.shape.RoundedCornerShape(cornerPercent)
        )
    )

/** Thin, rounded, animated telemetry bar. [fraction] is clamped to 0..1. */
@Composable
fun OmniTelemetryBar(
    fraction: Float,
    modifier: Modifier = Modifier,
    color: Color = OmniColors.AccentBlue,
    trackColor: Color = OmniColors.SecondaryBackground
) {
    val safeFraction = fraction.coerceIn(0f, 1f)
    val animated by animateFloatAsState(
        targetValue = safeFraction,
        animationSpec = tween(durationMillis = 700),
        label = "omniTelemetryBar"
    )
    LinearProgressIndicator(
        progress = { animated },
        modifier = modifier
            .fillMaxWidth()
            .height(8.dp),
        color = color,
        trackColor = trackColor,
        strokeCap = StrokeCap.Round
    )
}

/**
 * Circular telemetry ring with a centred value drawn by the caller via
 * [centerContent]. Restrained sweep animation on value changes.
 */
@Composable
fun OmniProgressRing(
    fraction: Float,
    modifier: Modifier = Modifier,
    size: Dp = 116.dp,
    strokeWidth: Dp = 10.dp,
    color: Color = OmniColors.AccentBlue,
    trackColor: Color = OmniColors.SecondaryBackground,
    centerContent: @Composable () -> Unit = {}
) {
    val safeFraction = fraction.coerceIn(0f, 1f)
    val animated by animateFloatAsState(
        targetValue = safeFraction,
        animationSpec = tween(durationMillis = 800),
        label = "omniProgressRing"
    )
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size)) {
            val stroke = strokeWidth.toPx()
            val inset = stroke / 2f
            val arcSize = androidx.compose.ui.geometry.Size(
                width = this.size.width - stroke,
                height = this.size.height - stroke
            )
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            if (animated > 0f) {
                drawArc(
                    color = color,
                    startAngle = -90f,
                    sweepAngle = 360f * animated,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
        }
        centerContent()
    }
}

/** Label/value row used by every detail screen. */
@Composable
fun InfoRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = OmniColors.OnDarkText,
    note: String? = null
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = OmniColors.SecondaryText
            )
            Spacer(Modifier.width(16.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = valueColor
            )
        }
        if (note != null) {
            Spacer(Modifier.height(3.dp))
            Text(
                text = note,
                style = MaterialTheme.typography.bodySmall,
                color = OmniColors.SecondaryText
            )
        }
    }
}

/** Honest explanatory note card ("what this number actually means"). */
@Composable
fun NoteCard(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit = {
        Icon(
            imageVector = Icons.Filled.Info,
            contentDescription = null,
            tint = OmniColors.AccentBlue,
            modifier = Modifier.size(18.dp)
        )
    }
) {
    GlassCard(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.Top) {
            icon()
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = OmniColors.Silver
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = OmniColors.SecondaryText
                )
            }
        }
    }
}

/** Small availability warning shown under a value that could not be collected. */
@Composable
fun AvailabilityNote(availability: Availability, modifier: Modifier = Modifier) {
    if (availability == Availability.AVAILABLE) return
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Icons.Filled.Warning,
            contentDescription = null,
            tint = OmniColors.Warning,
            modifier = Modifier.size(14.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = availabilityLabel(availability),
            style = MaterialTheme.typography.bodySmall,
            color = OmniColors.Warning
        )
    }
}

/**
 * Minimal sparkline/area chart for history values in the 0..100 (percent)
 * range. Drawn with Canvas - no charting library dependency. Values are
 * expected oldest-first; fewer than two points renders a flat baseline.
 */
@Composable
fun OmniLineChart(
    values: List<Float>,
    modifier: Modifier = Modifier,
    color: Color = OmniColors.AccentBlue,
    height: Dp = 96.dp
) {
    val safeValues = values.map { it.coerceIn(0f, 100f) }
    Canvas(modifier = modifier.fillMaxWidth().height(height)) {
        if (safeValues.isEmpty()) return@Canvas
        val w = size.width
        val h = size.height
        // Baseline
        drawLine(
            color = OmniColors.Hairline,
            start = Offset(0f, h),
            end = Offset(w, h),
            strokeWidth = 1.dp.toPx()
        )
        if (safeValues.size == 1) {
            val y = h - (safeValues.first() / 100f) * h
            drawCircle(color = color, radius = 5.dp.toPx(), center = Offset(w / 2f, y))
            return@Canvas
        }
        val stepX = w / (safeValues.size - 1).toFloat()
        val points = safeValues.mapIndexed { index, value ->
            Offset(stepX * index, h - (value / 100f) * h)
        }
        // Filled area under the line.
        val areaPath = Path().apply {
            moveTo(points.first().x, h)
            points.forEach { lineTo(it.x, it.y) }
            lineTo(points.last().x, h)
            close()
        }
        drawPath(path = areaPath, color = color.copy(alpha = 0.18f), style = Fill)
        // Line.
        val linePath = Path().apply {
            moveTo(points.first().x, points.first().y)
            points.drop(1).forEach { lineTo(it.x, it.y) }
        }
        drawPath(
            path = linePath,
            color = color,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
        )
        // End point marker.
        drawCircle(
            color = color,
            radius = 4.dp.toPx(),
            center = points.last()
        )
    }
}
