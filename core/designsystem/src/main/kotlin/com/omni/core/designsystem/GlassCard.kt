package com.omni.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp

/**
 * OMNI's glass surface: a translucent midnight fill, a hairline silver
 * border and a very subtle top-down sheen - layered depth without any
 * expensive backdrop blur.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(22.dp)
    val cardModifier = if (onClick != null) {
        modifier.clickable(onClick = onClick)
    } else {
        modifier
    }
    Card(
        modifier = cardModifier,
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = OmniColors.GlassSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, OmniColors.Hairline)
    ) {
        Box(
            modifier = Modifier
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            OmniColors.GlassSurfaceElevated.copy(alpha = 0.55f),
                            OmniColors.GlassSurface.copy(alpha = 0.0f)
                        )
                    )
                )
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                content = content
            )
        }
    }
}

/** Small uppercase section heading used above groups of telemetry. */
@Composable
fun SectionHeading(
    title: String,
    modifier: Modifier = Modifier
) {
    androidx.compose.material3.Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = OmniColors.AccentBlue,
        modifier = modifier
    )
}
