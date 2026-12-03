package com.jobdeck.app.ui.components

import android.graphics.BitmapShader
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import android.content.res.Resources
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntSize
import com.jobdeck.app.R
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun Modifier.glassSurface(
    shape: Shape = RoundedCornerShape(20.dp),
    intensity: Float = 1f,
    preserveDarkBackdrop: Boolean = false,
): Modifier {
    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.background.luminance() < 0.5f
    val backgroundImage = remember(context.applicationContext) {
        GlassBackgroundCache.get(context.resources)
    }
    val androidBitmap = remember(backgroundImage) { backgroundImage.asAndroidBitmap() }
    val backdropShader = remember(androidBitmap) {
        BitmapShader(androidBitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
    }
    val edgeShader = remember(androidBitmap) {
        BitmapShader(androidBitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
    }
    val blurRadius = with(density) { 13.dp.toPx() }
    val backdropLayer = rememberGraphicsLayer().apply {
        renderEffect = BlurEffect(blurRadius, blurRadius)
    }
    val backdropPaint = remember(blurRadius, backdropShader) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            isFilterBitmap = true
            shader = backdropShader
        }
    }
    val edgePaint = remember(edgeShader) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            isFilterBitmap = true
            shader = edgeShader
            style = Paint.Style.STROKE
        }
    }
    val shaderMatrix = remember { Matrix() }
    val edgeMatrix = remember { Matrix() }
    var windowOffset by remember { mutableStateOf(Offset.Zero) }
    var pointerTarget by remember { mutableStateOf(Offset.Unspecified) }
    val animatedPointer by animateOffsetAsState(
        targetValue = if (pointerTarget == Offset.Unspecified) Offset.Zero else pointerTarget,
        animationSpec = tween(durationMillis = 420),
        label = "glass-specular-light",
    )

    return this
        .onGloballyPositioned { coordinates -> windowOffset = coordinates.positionInWindow() }
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    awaitPointerEvent().changes.firstOrNull()?.let { change ->
                        pointerTarget = change.position
                    }
                }
            }
        }
        .shadow(
            elevation = 11.dp,
            shape = shape,
            ambientColor = colorScheme.primary.copy(alpha = 0.14f),
            spotColor = Color.Black.copy(alpha = if (isDark) 0.34f else 0.20f),
        )
        .drawWithCache {
            val outlinePath = shape.createOutline(size, layoutDirection, this).toPath()
            val rootWidth = view.width.toFloat().coerceAtLeast(size.width)
            val rootHeight = view.height.toFloat().coerceAtLeast(size.height)
            val imageScale = max(
                rootWidth / backgroundImage.width,
                rootHeight / backgroundImage.height,
            )
            val imageLeft = (rootWidth - backgroundImage.width * imageScale) / 2f
            val imageTop = (rootHeight - backgroundImage.height * imageScale) / 2f
            val baseTranslateX = imageLeft - windowOffset.x
            val baseTranslateY = imageTop - windowOffset.y
            val edgeZoom = 1.018f
            val light = if (pointerTarget != Offset.Unspecified) {
                animatedPointer
            } else {
                Offset(size.width * 0.24f, size.height * 0.08f)
            }
            val lightShiftX = ((light.x / size.width.coerceAtLeast(1f)) - 0.5f) * 2.2f * density.density
            val lightShiftY = ((light.y / size.height.coerceAtLeast(1f)) - 0.5f) * 1.4f * density.density
            val edgeStroke = 5.5.dp.toPx()
            val rimStroke = 0.9.dp.toPx()

            shaderMatrix.setValues(
                floatArrayOf(
                    imageScale, 0f, baseTranslateX,
                    0f, imageScale, baseTranslateY,
                    0f, 0f, 1f,
                )
            )
            edgeMatrix.setValues(
                floatArrayOf(
                    imageScale * edgeZoom,
                    0f,
                    baseTranslateX * edgeZoom + size.width * (1f - edgeZoom) / 2f + lightShiftX,
                    0f,
                    imageScale * edgeZoom,
                    baseTranslateY * edgeZoom + size.height * (1f - edgeZoom) / 2f + lightShiftY,
                    0f,
                    0f,
                    1f,
                )
            )
            backdropShader.setLocalMatrix(shaderMatrix)
            edgeShader.setLocalMatrix(edgeMatrix)
            edgePaint.strokeWidth = edgeStroke

            onDrawWithContent {
                backdropLayer.record(
                    density = this,
                    layoutDirection = layoutDirection,
                    size = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                ) {
                    drawIntoCanvas { canvas ->
                        canvas.nativeCanvas.drawRect(
                        -blurRadius,
                        -blurRadius,
                        size.width + blurRadius,
                        size.height + blurRadius,
                        backdropPaint,
                    )
                    }
                }
                clipPath(outlinePath) { drawLayer(backdropLayer) }
                drawIntoCanvas { canvas ->
                    canvas.nativeCanvas.drawPath(outlinePath.asAndroidPath(), edgePaint)
                }

                clipPath(outlinePath) {
                    drawRect(
                        color = when {
                            preserveDarkBackdrop -> Color.Black.copy(alpha = 0.10f)
                            isDark -> colorScheme.background.copy(alpha = GLASS_CARD_SCRIM_DARK)
                            else -> colorScheme.background.copy(alpha = GLASS_CARD_SCRIM_LIGHT)
                        }
                    )
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = if (isDark) {
                                listOf(
                                    Color.White.copy(alpha = 0.075f * intensity),
                                    colorScheme.primaryContainer.copy(alpha = 0.065f * intensity),
                                    Color.Black.copy(alpha = 0.04f * intensity),
                                )
                            } else {
                                listOf(
                                    Color.White.copy(alpha = 0.16f * intensity),
                                    colorScheme.primaryContainer.copy(alpha = 0.055f * intensity),
                                    Color.White.copy(alpha = 0.035f * intensity),
                                )
                            }
                        )
                    )
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (isDark) 0.14f else 0.18f),
                                Color.White.copy(alpha = 0.035f),
                                Color.Transparent,
                            ),
                            center = light,
                            radius = max(size.width, size.height) * 0.78f,
                        )
                    )
                }

                drawPath(
                    path = outlinePath,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (isDark) 0.34f else 0.46f),
                            Color.White.copy(alpha = 0.10f),
                            colorScheme.primary.copy(alpha = 0.16f),
                            Color.White.copy(alpha = 0.24f),
                        ),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height),
                    ),
                    style = Stroke(width = rimStroke),
                )
                drawContent()
            }
        }
}

/*
 * Scrim opacities over liquid_glass_background.png. These are the minimums (plus a small
 * margin) that keep every text color role at WCAG AA 4.5:1 over the brightest areas of the
 * image. Lowering them makes text unreadable on the bright cyan streaks.
 */
const val GLASS_PAGE_SCRIM_LIGHT = 0.80f
const val GLASS_PAGE_SCRIM_DARK = 0.72f
private const val GLASS_CARD_SCRIM_LIGHT = 0.74f
private const val GLASS_CARD_SCRIM_DARK = 0.82f

private fun Outline.toPath(): Path = when (this) {
    is Outline.Generic -> path
    is Outline.Rectangle -> Path().apply { addRect(Rect(rect.left, rect.top, rect.right, rect.bottom)) }
    is Outline.Rounded -> Path().apply { addRoundRect(roundRect) }
}

private object GlassBackgroundCache {
    private var image: ImageBitmap? = null

    fun get(resources: Resources): ImageBitmap = synchronized(this) {
        image ?: ImageBitmap.imageResource(resources, R.drawable.liquid_glass_background)
            .also { image = it }
    }
}
