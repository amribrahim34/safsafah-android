package com.example.ui.home

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import coil.size.Size
import coil.transform.Transformation
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Category pictures are an icon over an English caption. This keeps only the icon and puts it in
 * the exact middle of a square, wherever the artist drew it.
 */
internal object CenterIcon : Transformation {
    /** The caption starts below this share of the height. */
    private const val ICON_AREA = 0.7f

    override val cacheKey = "center-icon"

    override suspend fun transform(input: Bitmap, size: Size): Bitmap {
        val width = input.width
        val height = (input.height * ICON_AREA).toInt()
        val pixels = IntArray(width * height)
        input.getPixels(pixels, 0, width, 0, 0, width, height)
        val icon = Rect(width, height, 0, 0)
        pixels.forEachIndexed { index, pixel ->
            val inked = Color.alpha(pixel) > 128 &&
                Color.red(pixel) + Color.green(pixel) + Color.blue(pixel) < 600
            if (inked) {
                val x = index % width
                val y = index / width
                icon.left = minOf(icon.left, x)
                icon.top = minOf(icon.top, y)
                icon.right = maxOf(icon.right, x + 1)
                icon.bottom = maxOf(icon.bottom, y + 1)
            }
        }
        if (icon.isEmpty) return input

        val side = (max(icon.width(), icon.height()) * 1.8f).roundToInt()
        val output = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        canvas.drawColor(Color.WHITE)
        val left = (side - icon.width()) / 2
        val top = (side - icon.height()) / 2
        canvas.drawBitmap(input, icon, Rect(left, top, left + icon.width(), top + icon.height()), Paint(Paint.FILTER_BITMAP_FLAG))
        return output
    }
}
