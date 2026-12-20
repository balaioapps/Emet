package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.VerseImageBackgroundTheme
import com.example.domain.VerseImageFrameStyle
import com.example.domain.VerseImageTextureStyle
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun TexturePreviewGrid(
    selectedTexture: VerseImageTextureStyle,
    theme: VerseImageBackgroundTheme,
    hasCustomPhoto: Boolean,
    onSelectTexture: (VerseImageTextureStyle) -> Unit
) {
    val rows = VerseImageTextureStyle.entries.chunked(3)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { textureOption ->
                    TexturePreviewCard(
                        textureStyle = textureOption,
                        theme = theme,
                        hasCustomPhoto = hasCustomPhoto,
                        selected = selectedTexture == textureOption,
                        onClick = { onSelectTexture(textureOption) },
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat(3 - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun FramePreviewGrid(
    selectedFrame: VerseImageFrameStyle,
    theme: VerseImageBackgroundTheme,
    hasCustomPhoto: Boolean,
    onSelectFrame: (VerseImageFrameStyle) -> Unit
) {
    val rows = VerseImageFrameStyle.entries.chunked(3)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { frameOption ->
                    FramePreviewCard(
                        frameStyle = frameOption,
                        theme = theme,
                        hasCustomPhoto = hasCustomPhoto,
                        selected = selectedFrame == frameOption,
                        onClick = { onSelectFrame(frameOption) },
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat(3 - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun TexturePreviewCard(
    textureStyle: VerseImageTextureStyle,
    theme: VerseImageBackgroundTheme,
    hasCustomPhoto: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgStart = if (hasCustomPhoto) Color(0xFF1A2232) else Color(theme.bgStartColor)
    val bgEnd = if (hasCustomPhoto) Color(0xFF0B0F18) else Color(theme.bgEndColor)
    val accent = if (hasCustomPhoto) Color(0xFFE5B842) else Color(theme.accentColor)
    val isDark = if (hasCustomPhoto) true else theme.isDark

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = modifier
            .heightIn(min = 92.dp)
            .testTag("texture_style_${textureStyle.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier.padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Brush.linearGradient(listOf(bgStart, bgEnd)))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    when (textureStyle) {
                        VerseImageTextureStyle.NONE -> {
                            drawCircle(
                                color = accent.copy(alpha = 0.25f),
                                radius = min(w, h) * 0.14f,
                                center = Offset(w * 0.5f, h * 0.5f),
                                style = Stroke(width = 1.4.dp.toPx())
                            )
                        }
                        VerseImageTextureStyle.VIGNETTE -> {
                            drawRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        accent.copy(alpha = 0.34f),
                                        Color.Transparent,
                                        if (isDark) Color.Black.copy(alpha = 0.62f) else Color(0x553B2814)
                                    ),
                                    center = Offset(w * 0.5f, h * 0.48f),
                                    radius = w * 0.72f
                                )
                            )
                        }
                        VerseImageTextureStyle.CELESTIAL_LIGHT -> {
                            drawRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        if (isDark) accent.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.90f),
                                        accent.copy(alpha = 0.22f),
                                        Color.Transparent
                                    ),
                                    center = Offset(w * 0.5f, 0f),
                                    radius = h * 0.95f
                                )
                            )
                            val cone = Path().apply {
                                moveTo(w * 0.35f, 0f)
                                lineTo(w * 0.65f, 0f)
                                lineTo(w * 0.92f, h)
                                lineTo(w * 0.08f, h)
                                close()
                            }
                            drawPath(
                                path = cone,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = if (isDark) 0.26f else 0.42f),
                                        Color.Transparent
                                    )
                                )
                            )
                        }
                        VerseImageTextureStyle.SOFT_SUNBEAM -> {
                            val ray = Path().apply {
                                moveTo(0f, 0f)
                                lineTo(w * 0.45f, 0f)
                                lineTo(w * 0.95f, h)
                                lineTo(w * 0.52f, h)
                                close()
                            }
                            drawPath(
                                path = ray,
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        if (isDark) accent.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.65f),
                                        Color.Transparent
                                    ),
                                    start = Offset.Zero,
                                    end = Offset(w, h)
                                )
                            )
                        }
                        VerseImageTextureStyle.SOFT_MIST -> {
                            drawRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = if (isDark) 0.30f else 0.60f),
                                        Color.Transparent
                                    ),
                                    center = Offset(w * 0.30f, h * 0.75f),
                                    radius = w * 0.55f
                                )
                            )
                            drawRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        accent.copy(alpha = 0.35f),
                                        Color.Transparent
                                    ),
                                    center = Offset(w * 0.75f, h * 0.68f),
                                    radius = w * 0.50f
                                )
                            )
                        }
                        VerseImageTextureStyle.GOLDEN_DUST -> {
                            val specks = listOf(
                                Triple(0.22f, 0.30f, 3.2f),
                                Triple(0.45f, 0.22f, 2.0f),
                                Triple(0.72f, 0.28f, 3.8f),
                                Triple(0.32f, 0.65f, 4.4f),
                                Triple(0.58f, 0.54f, 2.4f),
                                Triple(0.80f, 0.72f, 3.4f),
                                Triple(0.18f, 0.80f, 2.2f),
                                Triple(0.66f, 0.82f, 1.8f)
                            )
                            specks.forEach { (fx, fy, rad) ->
                                drawCircle(
                                    color = accent.copy(alpha = 0.38f),
                                    radius = (rad * 2.1f).dp.toPx(),
                                    center = Offset(w * fx, h * fy)
                                )
                                drawCircle(
                                    color = accent.copy(alpha = 0.88f),
                                    radius = rad.dp.toPx() * 0.55f,
                                    center = Offset(w * fx, h * fy)
                                )
                            }
                        }
                        VerseImageTextureStyle.SOFT_AURORA -> {
                            val wave = Path().apply {
                                moveTo(0f, h * 0.22f)
                                cubicTo(w * 0.30f, h * 0.05f, w * 0.65f, h * 0.45f, w, h * 0.18f)
                                lineTo(w, h * 0.58f)
                                cubicTo(w * 0.65f, h * 0.82f, w * 0.32f, h * 0.36f, 0f, h * 0.55f)
                                close()
                            }
                            drawPath(
                                path = wave,
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        accent.copy(alpha = 0.55f),
                                        Color(0xFF5EEAD4).copy(alpha = 0.48f),
                                        Color.Transparent
                                    )
                                )
                            )
                        }
                        VerseImageTextureStyle.LIGHT_PRISM -> {
                            listOf(-0.08f to 0.36f, 0.25f to 0.26f, 0.58f to 0.22f).forEachIndexed { idx, (startF, alphaVal) ->
                                val band = Path().apply {
                                    moveTo(w * startF, 0f)
                                    lineTo(w * (startF + 0.22f), 0f)
                                    lineTo(w * (startF + 0.65f), h)
                                    lineTo(w * (startF + 0.40f), h)
                                    close()
                                }
                                drawPath(
                                    path = band,
                                    color = if (idx == 1) Color.White.copy(alpha = alphaVal) else accent.copy(alpha = alphaVal)
                                )
                            }
                        }
                        VerseImageTextureStyle.SACRED_HALO -> {
                            val center = Offset(w * 0.5f, h * 0.5f)
                            drawRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(accent.copy(alpha = 0.42f), Color.Transparent),
                                    center = center,
                                    radius = w * 0.45f
                                )
                            )
                            drawCircle(
                                color = accent.copy(alpha = 0.72f),
                                radius = h * 0.34f,
                                center = center,
                                style = Stroke(width = 1.5.dp.toPx())
                            )
                            drawCircle(
                                color = accent.copy(alpha = 0.40f),
                                radius = h * 0.44f,
                                center = center,
                                style = Stroke(width = 1.dp.toPx())
                            )
                        }
                        VerseImageTextureStyle.SACRED_GEOMETRY -> {
                            val cx = w * 0.5f
                            val cy = h * 0.5f
                            val r = min(w, h) * 0.38f
                            val stroke = Stroke(width = 1.2.dp.toPx())
                            drawCircle(color = accent.copy(alpha = 0.55f), radius = r, center = Offset(cx, cy), style = stroke)
                            rotate(45f, Offset(cx, cy)) {
                                drawRect(
                                    color = accent.copy(alpha = 0.50f),
                                    topLeft = Offset(cx - r * 0.7f, cy - r * 0.7f),
                                    size = Size(r * 1.4f, r * 1.4f),
                                    style = stroke
                                )
                            }
                            drawRect(
                                color = accent.copy(alpha = 0.40f),
                                topLeft = Offset(cx - r * 0.7f, cy - r * 0.7f),
                                size = Size(r * 1.4f, r * 1.4f),
                                style = stroke
                            )
                        }
                        VerseImageTextureStyle.STAINED_GLASS -> {
                            val cx = w * 0.5f
                            val cy = h * 0.45f
                            val r = min(w, h) * 0.38f
                            drawCircle(color = accent.copy(alpha = 0.22f), radius = r, center = Offset(cx, cy))
                            drawCircle(
                                color = accent.copy(alpha = 0.62f),
                                radius = r,
                                center = Offset(cx, cy),
                                style = Stroke(width = 1.3.dp.toPx())
                            )
                            drawCircle(
                                color = accent.copy(alpha = 0.48f),
                                radius = r * 0.55f,
                                center = Offset(cx, cy),
                                style = Stroke(width = 1.dp.toPx())
                            )
                            for (i in 0 until 6) {
                                val ang = Math.toRadians(i * 60.0)
                                drawLine(
                                    color = accent.copy(alpha = 0.55f),
                                    start = Offset(cx, cy),
                                    end = Offset(
                                        cx + (r * cos(ang)).toFloat(),
                                        cy + (r * sin(ang)).toFloat()
                                    ),
                                    strokeWidth = 1.dp.toPx()
                                )
                            }
                        }
                        VerseImageTextureStyle.STARRY_NIGHT -> {
                            val starColor = if (isDark) Color.White else accent
                            val stars = listOf(
                                Triple(0.22f, 0.28f, true),
                                Triple(0.54f, 0.24f, false),
                                Triple(0.76f, 0.34f, true),
                                Triple(0.36f, 0.62f, false),
                                Triple(0.65f, 0.70f, true),
                                Triple(0.20f, 0.74f, false),
                                Triple(0.84f, 0.68f, false)
                            )
                            stars.forEach { (fx, fy, big) ->
                                val sx = w * fx
                                val sy = h * fy
                                if (big) {
                                    val ro = 4.2.dp.toPx()
                                    val ri = 1.2.dp.toPx()
                                    val starPath = Path().apply {
                                        moveTo(sx, sy - ro)
                                        lineTo(sx + ri, sy - ri)
                                        lineTo(sx + ro, sy)
                                        lineTo(sx + ri, sy + ri)
                                        lineTo(sx, sy + ro)
                                        lineTo(sx - ri, sy + ri)
                                        lineTo(sx - ro, sy)
                                        lineTo(sx - ri, sy - ri)
                                        close()
                                    }
                                    drawPath(starPath, color = accent.copy(alpha = 0.92f))
                                } else {
                                    drawCircle(
                                        color = starColor.copy(alpha = 0.72f),
                                        radius = 1.4.dp.toPx(),
                                        center = Offset(sx, sy)
                                    )
                                }
                            }
                        }
                        VerseImageTextureStyle.PAPER_GRAIN -> {
                            val col = if (isDark) Color.White.copy(alpha = 0.28f) else Color(0x555E4423)
                            val pts = listOf(
                                0.14f to 0.25f, 0.42f to 0.18f, 0.70f to 0.24f,
                                0.28f to 0.48f, 0.60f to 0.44f, 0.84f to 0.52f,
                                0.18f to 0.74f, 0.52f to 0.78f, 0.76f to 0.72f
                            )
                            pts.forEach { (fx, fy) ->
                                drawLine(
                                    color = col,
                                    start = Offset(w * fx, h * fy),
                                    end = Offset(w * (fx + 0.12f), h * (fy + 0.03f)),
                                    strokeWidth = 1.1.dp.toPx()
                                )
                                drawCircle(color = col, radius = 1.dp.toPx(), center = Offset(w * (1f - fx), h * fy))
                            }
                        }
                        VerseImageTextureStyle.AGED_PARCHMENT -> {
                            drawRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        if (isDark) Color(0x88140B03) else Color(0x668A5F30)
                                    ),
                                    center = Offset(w * 0.5f, h * 0.5f),
                                    radius = w * 0.65f
                                )
                            )
                            val lineCol = if (isDark) Color(0x38F5E0B9) else Color(0x487F5426)
                            listOf(0.28f, 0.50f, 0.72f).forEach { fy ->
                                drawLine(
                                    color = lineCol,
                                    start = Offset(w * 0.14f, h * fy),
                                    end = Offset(w * 0.86f, h * (fy - 0.03f)),
                                    strokeWidth = 1.1.dp.toPx()
                                )
                            }
                        }
                        VerseImageTextureStyle.FINE_LINEN -> {
                            val weave = if (isDark) Color.White.copy(alpha = 0.24f) else Color(0x365C4B36)
                            val cols = 6
                            val rowsCount = 4
                            for (c in 1 until cols) {
                                val x = w * (c.toFloat() / cols)
                                drawLine(weave, Offset(x, 0f), Offset(x, h), strokeWidth = 0.9.dp.toPx())
                            }
                            for (r in 1 until rowsCount) {
                                val y = h * (r.toFloat() / rowsCount)
                                drawLine(weave, Offset(0f, y), Offset(w, y), strokeWidth = 0.9.dp.toPx())
                            }
                        }
                        VerseImageTextureStyle.SUBTLE_MARBLE -> {
                            val p1 = Path().apply {
                                moveTo(0f, h * 0.72f)
                                cubicTo(w * 0.30f, h * 0.42f, w * 0.55f, h * 0.84f, w, h * 0.28f)
                            }
                            val p2 = Path().apply {
                                moveTo(w * 0.12f, h * 0.22f)
                                cubicTo(w * 0.42f, h * 0.08f, w * 0.62f, h * 0.52f, w * 0.94f, h * 0.64f)
                            }
                            drawPath(p1, color = accent.copy(alpha = 0.52f), style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round))
                            drawPath(p2, color = if (isDark) Color.White.copy(alpha = 0.32f) else Color(0x406D6050), style = Stroke(width = 1.1.dp.toPx(), cap = StrokeCap.Round))
                        }
                        VerseImageTextureStyle.BOTANICAL_SILHOUETTE -> {
                            val stem = Path().apply {
                                moveTo(w * 0.92f, h * 0.08f)
                                quadraticTo(w * 0.68f, h * 0.32f, w * 0.54f, h * 0.68f)
                            }
                            drawPath(stem, color = accent.copy(alpha = 0.65f), style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round))
                            listOf(
                                Triple(0.80f, 0.20f, -25f),
                                Triple(0.70f, 0.36f, 32f),
                                Triple(0.60f, 0.52f, -28f)
                            ).forEach { (fx, fy, deg) ->
                                rotate(deg, Offset(w * fx, h * fy)) {
                                    drawOval(
                                        color = accent.copy(alpha = 0.48f),
                                        topLeft = Offset(w * fx - 5.dp.toPx(), h * fy - 2.3.dp.toPx()),
                                        size = Size(10.dp.toPx(), 4.6.dp.toPx())
                                    )
                                }
                            }
                        }
                        VerseImageTextureStyle.BORDER_GLOW -> {
                            val m = 4.5.dp.toPx()
                            drawRoundRect(
                                color = accent.copy(alpha = 0.42f),
                                topLeft = Offset(m, m),
                                size = Size(w - 2 * m, h - 2 * m),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                                style = Stroke(width = 4.5.dp.toPx())
                            )
                            drawRoundRect(
                                color = accent.copy(alpha = 0.82f),
                                topLeft = Offset(m, m),
                                size = Size(w - 2 * m, h - 2 * m),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                                style = Stroke(width = 1.4.dp.toPx())
                            )
                        }
                    }
                }

                if (selected) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .size(16.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }
                }
            }

            Text(
                text = textureStyle.label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun FramePreviewCard(
    frameStyle: VerseImageFrameStyle,
    theme: VerseImageBackgroundTheme,
    hasCustomPhoto: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgStart = if (hasCustomPhoto) Color(0xFF1A2232) else Color(theme.bgStartColor)
    val bgEnd = if (hasCustomPhoto) Color(0xFF0B0F18) else Color(theme.bgEndColor)
    val accent = if (hasCustomPhoto) Color(0xFFE5B842) else Color(theme.accentColor)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = modifier
            .heightIn(min = 92.dp)
            .testTag("frame_style_${frameStyle.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier.padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Brush.linearGradient(listOf(bgStart, bgEnd)))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val m = 6.dp.toPx()

                    // Discreta indicação de texto ao centro para contextualizar a moldura
                    val textLineColor = accent.copy(alpha = 0.24f)
                    drawLine(
                        color = textLineColor,
                        start = Offset(w * 0.30f, h * 0.44f),
                        end = Offset(w * 0.70f, h * 0.44f),
                        strokeWidth = 1.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = textLineColor,
                        start = Offset(w * 0.38f, h * 0.56f),
                        end = Offset(w * 0.62f, h * 0.56f),
                        strokeWidth = 1.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )

                    when (frameStyle) {
                        VerseImageFrameStyle.NONE -> {
                            drawRoundRect(
                                color = accent.copy(alpha = 0.25f),
                                topLeft = Offset(m, m),
                                size = Size(w - 2 * m, h - 2 * m),
                                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                                style = Stroke(
                                    width = 1.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                                )
                            )
                        }
                        VerseImageFrameStyle.THIN -> {
                            drawRoundRect(
                                color = accent.copy(alpha = 0.85f),
                                topLeft = Offset(m, m),
                                size = Size(w - 2 * m, h - 2 * m),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                                style = Stroke(width = 1.5.dp.toPx())
                            )
                        }
                        VerseImageFrameStyle.DOUBLE -> {
                            val m2 = m + 3.5.dp.toPx()
                            drawRoundRect(
                                color = accent.copy(alpha = 0.88f),
                                topLeft = Offset(m, m),
                                size = Size(w - 2 * m, h - 2 * m),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                                style = Stroke(width = 1.6.dp.toPx())
                            )
                            drawRoundRect(
                                color = accent.copy(alpha = 0.56f),
                                topLeft = Offset(m2, m2),
                                size = Size(w - 2 * m2, h - 2 * m2),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                                style = Stroke(width = 1.dp.toPx())
                            )
                        }
                        VerseImageFrameStyle.CORNERS -> {
                            val arm = 10.dp.toPx()
                            val strokeW = 2.dp.toPx()
                            drawRect(
                                color = accent.copy(alpha = 0.34f),
                                topLeft = Offset(m + 1.5.dp.toPx(), m + 1.5.dp.toPx()),
                                size = Size(w - 2 * m - 3.dp.toPx(), h - 2 * m - 3.dp.toPx()),
                                style = Stroke(width = 0.9.dp.toPx())
                            )
                            val c = accent.copy(alpha = 0.92f)
                            drawLine(c, Offset(m, m + arm), Offset(m, m), strokeW, StrokeCap.Round)
                            drawLine(c, Offset(m, m), Offset(m + arm, m), strokeW, StrokeCap.Round)
                            drawLine(c, Offset(w - m - arm, m), Offset(w - m, m), strokeW, StrokeCap.Round)
                            drawLine(c, Offset(w - m, m), Offset(w - m, m + arm), strokeW, StrokeCap.Round)
                            drawLine(c, Offset(m, h - m - arm), Offset(m, h - m), strokeW, StrokeCap.Round)
                            drawLine(c, Offset(m, h - m), Offset(m + arm, h - m), strokeW, StrokeCap.Round)
                            drawLine(c, Offset(w - m - arm, h - m), Offset(w - m, h - m), strokeW, StrokeCap.Round)
                            drawLine(c, Offset(w - m, h - m - arm), Offset(w - m, h - m), strokeW, StrokeCap.Round)
                        }
                        VerseImageFrameStyle.SACRED_ARCH -> {
                            val archPath = Path().apply {
                                val topArcH = (h - 2 * m) * 0.48f
                                moveTo(m, h - m)
                                lineTo(m, m + topArcH)
                                quadraticTo(m, m, w * 0.5f, m)
                                quadraticTo(w - m, m, w - m, m + topArcH)
                                lineTo(w - m, h - m)
                                close()
                            }
                            drawPath(
                                path = archPath,
                                color = accent.copy(alpha = 0.88f),
                                style = Stroke(width = 1.6.dp.toPx())
                            )
                        }
                        VerseImageFrameStyle.ORNATE_DOTS -> {
                            drawRect(
                                color = accent.copy(alpha = 0.68f),
                                topLeft = Offset(m, m),
                                size = Size(w - 2 * m, h - 2 * m),
                                style = Stroke(width = 1.2.dp.toPx())
                            )
                            val dotR = 2.3.dp.toPx()
                            val dotCol = accent.copy(alpha = 0.95f)
                            listOf(
                                Offset(m, m),
                                Offset(w - m, m),
                                Offset(m, h - m),
                                Offset(w - m, h - m),
                                Offset(w * 0.5f, m),
                                Offset(w * 0.5f, h - m)
                            ).forEach { pt ->
                                drawCircle(color = dotCol, radius = dotR, center = pt)
                            }
                        }
                        VerseImageFrameStyle.BOTANICAL_WREATH -> {
                            drawRoundRect(
                                color = accent.copy(alpha = 0.62f),
                                topLeft = Offset(m, m),
                                size = Size(w - 2 * m, h - 2 * m),
                                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                                style = Stroke(width = 1.1.dp.toPx())
                            )
                            listOf(
                                Triple(m + 4.dp.toPx(), m + 4.dp.toPx(), -45f),
                                Triple(w - m - 4.dp.toPx(), m + 4.dp.toPx(), 45f),
                                Triple(m + 4.dp.toPx(), h - m - 4.dp.toPx(), 45f),
                                Triple(w - m - 4.dp.toPx(), h - m - 4.dp.toPx(), -45f)
                            ).forEach { (lx, ly, angle) ->
                                rotate(angle, Offset(lx, ly)) {
                                    drawOval(
                                        color = accent.copy(alpha = 0.92f),
                                        topLeft = Offset(lx - 3.6.dp.toPx(), ly - 1.5.dp.toPx()),
                                        size = Size(7.2.dp.toPx(), 3.dp.toPx())
                                    )
                                }
                            }
                        }
                        VerseImageFrameStyle.MINIMAL_ACCENT -> {
                            val barW = 2.8.dp.toPx()
                            val topY = h * 0.20f
                            val barH = h * 0.60f
                            drawRoundRect(
                                color = accent.copy(alpha = 0.92f),
                                topLeft = Offset(m, topY),
                                size = Size(barW, barH),
                                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                            )
                            drawRoundRect(
                                color = accent.copy(alpha = 0.92f),
                                topLeft = Offset(w - m - barW, topY),
                                size = Size(barW, barH),
                                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                            )
                        }
                    }
                }

                if (selected) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .size(16.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }
                }
            }

            Text(
                text = frameStyle.label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
