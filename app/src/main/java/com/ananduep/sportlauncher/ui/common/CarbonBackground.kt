package com.ananduep.sportlauncher.ui.common

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import com.ananduep.sportlauncher.ui.theme.LocalAppTheme

/**
 * Background with a subtle carbon-fibre twill. The texture is one tiny bitmap built once and
 * repeated by a shader; drawWithCache keeps the brushes, so nothing is rebuilt per frame.
 */
@Composable
fun CarbonBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val theme = LocalAppTheme.current
    val tile = remember(theme.background, theme.backgroundWeave) {
        buildCarbonTile(theme.background, theme.backgroundWeave)
    }
    Box(
        modifier = modifier.drawWithCache {
            val weave = ShaderBrush(ImageShader(tile, TileMode.Repeated, TileMode.Repeated))
            val vignette = Brush.radialGradient(
                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f)),
                center = Offset(size.width * 0.5f, size.height * 0.4f),
                radius = size.maxDimension * 0.75f,
            )
            onDrawBehind {
                drawRect(theme.background)
                if (theme.backgroundWeave != theme.background) drawRect(weave)
                drawRect(vignette)
            }
        },
        content = content,
    )
}

/**
 * 12x12 px twill tile: two 6x6 cells lit along one axis, two along the other, like woven carbon.
 */
private fun buildCarbonTile(base: Color, weave: Color): ImageBitmap {
    val n = 12
    val half = n / 2
    val pixels = IntArray(n * n)
    for (y in 0 until n) {
        for (x in 0 until n) {
            val cellX = x / half
            val cellY = y / half
            val horizontal = (cellX + cellY) % 2 == 0
            // Position across the strand, 0..1, giving each strand a soft rounded highlight.
            val t = if (horizontal) (y % half) / (half - 1f) else (x % half) / (half - 1f)
            val shade = 1f - kotlin.math.abs(t - 0.5f) * 2f // 0 at edges, 1 in the middle
            val amount = if (horizontal) 0.35f + 0.65f * shade else 0.15f + 0.45f * shade
            pixels[y * n + x] = lerp(base, weave, amount).toArgb()
        }
    }
    val bmp = Bitmap.createBitmap(pixels, n, n, Bitmap.Config.ARGB_8888)
    return bmp.asImageBitmap()
}
