package com.example.popcornroute.home.presentation

import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Shader.TileMode
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

const val HOME_SHIMMER_TAG = "home_shimmer"

@Composable
internal fun HomeShimmer() {
    val transition = rememberInfiniteTransition(label = "home-shimmer")
    val offset = transition.animateFloat(
        initialValue = -700f,
        targetValue = 1_700f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_200),
            repeatMode = RepeatMode.Restart,
        ),
        label = "home-shimmer-offset",
    )
    val base = MaterialTheme.colorScheme.surfaceVariant
    val highlight = MaterialTheme.colorScheme.surfaceContainerHighest
    val colors = remember(base, highlight) { listOf(base, highlight, base) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag(HOME_SHIMMER_TAG),
        contentPadding = PaddingValues(top = 20.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(28.dp),
    ) {
        item {
            ShimmerBlock(
                offset = offset,
                colors = colors,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.6f),
                shape = RoundedCornerShape(22.dp),
            )
        }
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(3) { index ->
                    ShimmerBlock(
                        offset = offset,
                        colors = colors,
                        modifier = Modifier
                            .width(if (index == 0) 96.dp else 112.dp)
                            .height(40.dp),
                        shape = RoundedCornerShape(20.dp),
                    )
                }
            }
        }
        items(4) {
            ShimmerPosterRow(offset = offset, colors = colors)
        }
    }
}

@Composable
private fun ShimmerPosterRow(offset: State<Float>, colors: List<Color>) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        ShimmerBlock(
            offset = offset,
            colors = colors,
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .width(160.dp)
                .height(24.dp),
            shape = RoundedCornerShape(8.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            userScrollEnabled = false,
        ) {
            items(4) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ShimmerBlock(
                        offset = offset,
                        colors = colors,
                        modifier = Modifier
                            .width(132.dp)
                            .height(210.dp),
                        shape = RoundedCornerShape(14.dp),
                    )
                    ShimmerBlock(
                        offset = offset,
                        colors = colors,
                        modifier = Modifier
                            .width(112.dp)
                            .height(16.dp),
                        shape = RoundedCornerShape(6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ShimmerBlock(
    offset: State<Float>,
    colors: List<Color>,
    modifier: Modifier,
    shape: Shape,
) {
    val brush = remember(colors) { MovingShimmerBrush(colors) }
    Box(
        modifier = modifier
            .clip(shape)
            .drawBehind {
                brush.moveTo(offset.value)
                drawRect(brush = brush)
            },
    )
}

private class MovingShimmerBrush(colors: List<Color>) : ShaderBrush() {
    private val colorInts = colors.map(Color::toArgb).toIntArray()
    private val matrix = Matrix()
    private var offset = 0f
    private var nativeShader: android.graphics.Shader? = null

    fun moveTo(offset: Float) {
        if (this.offset == offset) return
        this.offset = offset
        updateMatrix()
    }

    override fun createShader(size: androidx.compose.ui.geometry.Size): Shader =
        LinearGradient(
            -500f,
            0f,
            0f,
            500f,
            colorInts,
            null,
            TileMode.CLAMP,
        ).also { shader ->
            nativeShader = shader
            updateMatrix()
        }

    private fun updateMatrix() {
        nativeShader?.let { shader ->
            matrix.setTranslate(offset, 0f)
            shader.setLocalMatrix(matrix)
        }
    }
}
