package io.github.ayankarmakar913.hyperion.ui.glass

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.util.fastCoerceIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

// Adapted from Kyant0/AndroidLiquidGlass (Apache-2.0) for Android (AGSL API 33+ with radial fallback)
class InteractiveHighlight(
    val animationScope: CoroutineScope,
    val position: (size: Size, offset: Offset) -> Offset = { _, offset -> offset },
    private val ambientWashAlpha: Float = 0.08f,
    private val glowAlpha: Float = 0.15f,
    private val glowRadiusFactor: Float = 1.5f,
) {
    private val pressProgressAnimationSpec = spring(0.5f, 300f, 0.001f)
    private val positionAnimationSpec = spring(0.5f, 300f, Offset.VisibilityThreshold)

    private val pressProgressAnimation = Animatable(0f, 0.001f)
    private val positionAnimation = Animatable(Offset.Zero, Offset.VectorConverter, Offset.VisibilityThreshold)

    private var startPosition = Offset.Zero
    val pressProgress: Float get() = pressProgressAnimation.value
    val offset: Offset get() = positionAnimation.value - startPosition

    private val shader: Any? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching {
                RuntimeShader(
                    """
                    uniform float2 size;
                    layout(color) uniform half4 color;
                    uniform float radius;
                    uniform float2 position;

                    half4 main(float2 coord) {
                        float dist = distance(coord, position);
                        float intensity = smoothstep(radius, radius * 0.18, dist);
                        return color * intensity;
                    }
                    """.trimIndent()
                )
            }.getOrNull()
        } else {
            null
        }

    val modifier: Modifier = Modifier.drawWithContent {
        val progress = pressProgressAnimation.value
        if (progress > 0f && (ambientWashAlpha > 0f || glowAlpha > 0f)) {
            if (ambientWashAlpha > 0f) {
                drawRect(
                    color = Color.White.copy(alpha = ambientWashAlpha * progress),
                    blendMode = BlendMode.Plus,
                )
            }
            if (glowAlpha > 0f) {
                val pos = position(size, positionAnimation.value)
                val clampedX = pos.x.fastCoerceIn(0f, size.width)
                val clampedY = pos.y.fastCoerceIn(0f, size.height)
                val radius = (size.minDimension * glowRadiusFactor).coerceAtLeast(1f)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && shader is RuntimeShader) {
                    shader.setFloatUniform("size", size.width, size.height)
                    shader.setColorUniform("color", Color.White.copy(alpha = glowAlpha * progress).toArgb())
                    shader.setFloatUniform("radius", radius)
                    shader.setFloatUniform("position", clampedX, clampedY)
                    drawRect(
                        brush = ShaderBrush(shader),
                        blendMode = BlendMode.Plus,
                    )
                } else {
                    val center = Offset(clampedX, clampedY)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = glowAlpha * progress),
                                Color.Transparent,
                            ),
                            center = center,
                            radius = radius,
                        ),
                        radius = radius,
                        center = center,
                        blendMode = BlendMode.Plus,
                    )
                }
            }
        }
        drawContent()
    }

    val gestureModifier: Modifier = Modifier.pointerInput(animationScope) {
        inspectDragGestures(
            onDragStart = { down ->
                startPosition = down.position
                animationScope.launch {
                    launch { pressProgressAnimation.animateTo(1f, pressProgressAnimationSpec) }
                    launch { positionAnimation.snapTo(startPosition) }
                }
            },
            onDragEnd = {
                animationScope.launch {
                    launch { pressProgressAnimation.animateTo(0f, pressProgressAnimationSpec) }
                    launch { positionAnimation.animateTo(startPosition, positionAnimationSpec) }
                }
            },
            onDragCancel = {
                animationScope.launch {
                    launch { pressProgressAnimation.animateTo(0f, pressProgressAnimationSpec) }
                    launch { positionAnimation.animateTo(startPosition, positionAnimationSpec) }
                }
            },
        ) { change, _ ->
            animationScope.launch { positionAnimation.snapTo(change.position) }
        }
    }
}
