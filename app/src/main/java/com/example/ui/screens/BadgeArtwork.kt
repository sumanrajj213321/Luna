package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.util.ArrayDeque

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R

private val badgeSpriteIndex = mapOf(
    "lucky_star" to 11,
    "top_fan" to 1,
    "social_star" to 2,
    "explorer" to 3,
    "dreamer" to 4,
    "super_star" to 5,
    "friendship" to 6,
    "party_king" to 7,
    "fashion_icon" to 8,
    "royal" to 9,
    "legend_badge" to 10,
    "vibeplay_star" to 11
)

/**
 * Displays the bundled badge sprite in its original artwork shape.
 * Badges are static: no pulse, tilt, shadow animation, or shine sweep.
 */
@Composable
fun BadgeArtwork(badgeId: String, badgeSize: Dp, animated: Boolean = false) {
    val context = LocalContext.current
    val sprite = remember(context) {
        runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.vibeplay_badges_sheet)
                ?.let { removeConnectedLightBackground(it, columns = 5, rows = 3) }
                ?.asImageBitmap()
        }.getOrNull()
    }
    val featuredSprite = remember(context) {
        runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.featured_badges_sheet)
                ?.let { removeConnectedLightBackground(it, columns = 2, rows = 2) }
                ?.asImageBitmap()
        }.getOrNull()
    }
    val featuredIndex = when (badgeId) {
        "top_fan" -> 0
        "social_star" -> 1
        "explorer" -> 2
        "dreamer" -> 3
        else -> -1
    }
    val index = (badgeSpriteIndex[badgeId] ?: 11).coerceIn(0, 11)

    Canvas(modifier = Modifier.size(badgeSize)) {
        if (featuredIndex >= 0 && featuredSprite != null) {
            val cellWidth = featuredSprite.width / 2
            val cellHeight = featuredSprite.height / 2
            val column = featuredIndex % 2
            val row = featuredIndex / 2
            drawImage(
                image = featuredSprite,
                srcOffset = IntOffset(column * cellWidth, row * cellHeight),
                srcSize = IntSize(cellWidth, cellHeight),
                dstOffset = IntOffset.Zero,
                dstSize = IntSize(size.width.toInt(), size.height.toInt())
            )
        } else {
            val artwork = sprite ?: return@Canvas
            val columns = 5
            val rows = 3
            val cellWidth = artwork.width / columns
            val cellHeight = artwork.height / rows
            if (cellWidth <= 0 || cellHeight <= 0) return@Canvas

            val column = index % columns
            val row = index / columns
            drawImage(
                image = artwork,
                srcOffset = IntOffset(column * cellWidth, row * cellHeight),
                srcSize = IntSize(cellWidth, cellHeight),
                dstOffset = IntOffset.Zero,
                dstSize = IntSize(size.width.toInt(), size.height.toInt())
            )
        }
    }
}


/**
 * Removes baked light or dark matte backgrounds from each badge sprite cell.
 * Only background-colored pixels connected to that cell's outer edge are
 * cleared, preserving interior lettering, shadows, and highlights.
 */
private fun removeConnectedLightBackground(
    source: Bitmap,
    columns: Int,
    rows: Int
): Bitmap {
    val output = source.copy(Bitmap.Config.ARGB_8888, true)
    val pixels = IntArray(output.width * output.height)
    output.getPixels(pixels, 0, output.width, 0, 0, output.width, output.height)

    fun isMatte(pixel: Int): Boolean {
        val alpha = (pixel ushr 24) and 0xFF
        if (alpha < 16) return false
        val red = (pixel ushr 16) and 0xFF
        val green = (pixel ushr 8) and 0xFF
        val blue = pixel and 0xFF
        val minimum = minOf(red, green, blue)
        val maximum = maxOf(red, green, blue)
        val isLightMatte = minimum >= 188 && maximum - minimum <= 34
        val isDarkMatte = maximum <= 150
        return isLightMatte || isDarkMatte
    }

    val cellWidth = output.width / columns
    val cellHeight = output.height / rows
    for (row in 0 until rows) {
        for (column in 0 until columns) {
            val left = column * cellWidth
            val top = row * cellHeight
            val visited = BooleanArray(cellWidth * cellHeight)
            val queue = ArrayDeque<Int>()

            fun seed(x: Int, y: Int) {
                val local = y * cellWidth + x
                if (!visited[local] && isMatte(pixels[(top + y) * output.width + left + x])) {
                    visited[local] = true
                    queue.addLast(local)
                }
            }

            for (x in 0 until cellWidth) {
                seed(x, 0)
                seed(x, cellHeight - 1)
            }
            for (y in 0 until cellHeight) {
                seed(0, y)
                seed(cellWidth - 1, y)
            }

            while (queue.isNotEmpty()) {
                val local = queue.removeFirst()
                val x = local % cellWidth
                val y = local / cellWidth
                val absolute = (top + y) * output.width + left + x
                pixels[absolute] = pixels[absolute] and 0x00FFFFFF

                if (x > 0) seed(x - 1, y)
                if (x + 1 < cellWidth) seed(x + 1, y)
                if (y > 0) seed(x, y - 1)
                if (y + 1 < cellHeight) seed(x, y + 1)
            }
        }
    }

    output.setPixels(pixels, 0, output.width, 0, 0, output.width, output.height)
    return output
}
