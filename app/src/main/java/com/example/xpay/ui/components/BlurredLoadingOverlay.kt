package com.example.xpay.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.xpay.ui.theme.LightBg
@Composable
fun BlurredLoadingOverlay(
    isLoading: Boolean,
    modifier: Modifier = Modifier,
    maxBlurRadius: Dp = 16.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val blurRadius by animateDpAsState(
        targetValue = if (isLoading) maxBlurRadius else 0.dp,
        animationSpec = tween(durationMillis = 300),
        label = "blurAnimation"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (blurRadius > 0.dp) {
                        Modifier.blur(blurRadius)
                    }else Modifier
                ),
            content = content
        )
    }
    // Loading Indicator & Semi-Transparent Tint
    AnimatedVisibility(
        visible = isLoading,
        enter = fadeIn(animationSpec = tween(300)),
        exit = fadeOut(animationSpec = tween(300))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(LightBg), // Dim overlay
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(
                color = Color.White
            )
        }
    }

}