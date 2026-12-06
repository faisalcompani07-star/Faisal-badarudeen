package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.LocalDiaryColors
import kotlin.math.abs

@Composable
fun LiquidGlassBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalDiaryColors.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgBase)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(colors.bgMeshA, Color.Transparent),
                        center = Offset(size.width * 0.15f, size.height * 0.12f),
                        radius = size.maxDimension * 0.55f
                    ),
                    radius = size.maxDimension * 0.55f,
                    center = Offset(size.width * 0.15f, size.height * 0.12f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(colors.bgMeshB, Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.22f),
                        radius = size.maxDimension * 0.55f
                    ),
                    radius = size.maxDimension * 0.55f,
                    center = Offset(size.width * 0.85f, size.height * 0.22f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(colors.bgMeshC, Color.Transparent),
                        center = Offset(size.width * 0.50f, size.height * 0.88f),
                        radius = size.maxDimension * 0.58f
                    ),
                    radius = size.maxDimension * 0.58f,
                    center = Offset(size.width * 0.50f, size.height * 0.88f)
                )
            },
        content = content
    )
}

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Int = 22,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalDiaryColors.current
    val shape = RoundedCornerShape(cornerRadius.dp)
    Column(
        modifier = modifier
            .shadow(
                elevation = if (colors.isDark) 12.dp else 8.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.12f),
                spotColor = Color.Black.copy(alpha = 0.14f)
            )
            .clip(shape)
            .background(colors.glassSurface)
            .border(1.dp, colors.glassBorder, shape),
        content = content
    )
}

enum class FlipDirection { NONE, NEXT, PREV }

@Composable
fun DiaryBookSheet(
    flipTriggerKey: Int,
    flipDirection: FlipDirection,
    onSwipeNext: (() -> Unit)? = null,
    onSwipePrev: (() -> Unit)? = null,
    showCornerPeel: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalDiaryColors.current
    val density = LocalDensity.current
    val rotation = remember { Animatable(0f) }
    val foldAlpha = remember { Animatable(0f) }

    LaunchedEffect(flipTriggerKey) {
        if (flipDirection != FlipDirection.NONE) {
            val midAngle = if (flipDirection == FlipDirection.NEXT) -62f else 38f
            foldAlpha.snapTo(0.85f)
            rotation.animateTo(
                targetValue = midAngle,
                animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing)
            )
            rotation.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
            )
            foldAlpha.animateTo(0f, animationSpec = tween(180))
        }
    }

    var dragAccum by remember { mutableFloatStateOf(0f) }
    val shape = RoundedCornerShape(22.dp)
    val peelDescription = stringResource(R.string.cd_corner_peel)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                rotationY = rotation.value
                cameraDistance = 14f * density.density
                transformOrigin = TransformOrigin(0f, 0.5f)
            }
            .then(
                if (onSwipeNext != null && onSwipePrev != null) {
                    Modifier.pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragStart = { dragAccum = 0f },
                            onHorizontalDrag = { _, dragAmount -> dragAccum += dragAmount },
                            onDragEnd = {
                                if (abs(dragAccum) > 120f) {
                                    if (dragAccum < 0) onSwipeNext() else onSwipePrev()
                                }
                                dragAccum = 0f
                            }
                        )
                    }
                } else {
                    Modifier
                }
            )
            .shadow(
                elevation = if (colors.isDark) 16.dp else 10.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.16f),
                spotColor = Color.Black.copy(alpha = 0.18f)
            )
            .clip(shape)
            .background(colors.diaryPaper)
            .border(1.dp, colors.glassBorder, shape)
            .drawBehind {
                // Left spine shadow
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(colors.spineShadow, Color.Transparent),
                        startX = 0f,
                        endX = 16.dp.toPx()
                    )
                )
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 22.dp, end = 16.dp, top = 16.dp, bottom = 20.dp),
            content = content
        )

        // Top-right Bookmark Ribbon
        Canvas(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 20.dp)
                .size(width = 16.dp, height = 42.dp)
        ) {
            val path = Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width, 0f)
                lineTo(size.width, size.height)
                lineTo(size.width / 2f, size.height - 8.dp.toPx())
                lineTo(0f, size.height)
                close()
            }
            drawPath(path = path, color = colors.ribbonColor)
        }

        // Bottom-right Corner Peel
        if (showCornerPeel && onSwipeNext != null) {
            Canvas(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(48.dp)
                    .semantics { contentDescription = peelDescription }
                    .clickable(onClick = onSwipeNext)
            ) {
                val peelSize = 32.dp.toPx()
                val startX = size.width - peelSize
                val startY = size.height - peelSize
                val triangle = Path().apply {
                    moveTo(size.width, startY)
                    lineTo(startX, size.height)
                    lineTo(size.width, size.height)
                    close()
                }
                drawPath(
                    path = triangle,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.72f),
                            Color(0xFF0F172A).copy(alpha = 0.16f)
                        ),
                        start = Offset(startX, startY),
                        end = Offset(size.width, size.height)
                    )
                )
            }
        }

        // Dynamic Page-Flip Fold Shadow
        if (foldAlpha.value > 0.01f) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.16f * foldAlpha.value),
                                Color.White.copy(alpha = 0.25f * foldAlpha.value),
                                Color.Black.copy(alpha = 0.10f * foldAlpha.value)
                            )
                        )
                    )
            )
        }
    }
}

@Composable
fun RuledJournalEditor(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalDiaryColors.current
    val lineHeightDp = 30.dp
    val lineHeightSp = 30.sp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 190.dp)
            .clip(RoundedCornerShape(10.dp))
            .drawBehind {
                val marginX = 12.dp.toPx()
                drawLine(
                    color = colors.marginLine,
                    start = Offset(marginX, 0f),
                    end = Offset(marginX, size.height),
                    strokeWidth = 2.dp.toPx()
                )
                val step = lineHeightDp.toPx()
                var y = step
                while (y < size.height) {
                    drawLine(
                        color = colors.ruledLine,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx()
                    )
                    y += step
                }
            }
            .padding(start = 20.dp, end = 6.dp, top = 4.dp, bottom = 8.dp)
    ) {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 15.sp,
                    lineHeight = lineHeightSp,
                    color = colors.inkMuted.copy(alpha = 0.72f)
                )
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            textStyle = TextStyle(
                fontFamily = MaterialTheme.typography.bodyLarge.fontFamily,
                fontSize = 15.sp,
                lineHeight = lineHeightSp,
                color = colors.inkPrimary
            ),
            cursorBrush = SolidColor(colors.accentTeal),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 180.dp)
        )
    }
}
