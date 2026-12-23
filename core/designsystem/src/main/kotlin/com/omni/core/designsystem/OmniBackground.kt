package com.omni.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Full-screen midnight gradient: deep blue at the top fading into the
 * secondary surface, with a restrained accent glow anchored top-end. Static
 * brushes only - no animated/blurred layers - to protect battery and frame
 * time on mid-range devices.
 */
@Composable
fun OmniBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        OmniColors.Background,
                        Color(0xFF0B1626),
                        OmniColors.SecondaryBackground
                    )
                )
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(0x2668AEE0),
                            Color.Transparent
                        ),
                        radius = 900f
                    )
                )
        )
        content()
    }
}
