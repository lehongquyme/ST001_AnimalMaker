package com.tqascend.lionandfriends.maker.core.helper

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Rect
import android.view.View
import androidx.core.graphics.createBitmap

object BitmapHelper {
    /**
     * Uses a full-canvas first layer as the background. If the first layer is
     * transparent (a character layer), it is fitted with the remaining layers.
     */
    fun composeLayersFittedToFirstLayer(layers: List<Bitmap>, outputSize: Int): Bitmap {
        require(layers.isNotEmpty()) { "At least one bitmap layer is required" }

        val output = Bitmap.createBitmap(outputSize, outputSize, Bitmap.Config.ARGB_8888)
        val outputCanvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val destination = Rect(0, 0, outputSize, outputSize)

        val firstLayerIsBackground = layers.first().visibleBounds()?.let { bounds ->
            bounds.left == 0 && bounds.top == 0 &&
                bounds.right == layers.first().width && bounds.bottom == layers.first().height
        } == true

        if (firstLayerIsBackground) {
            outputCanvas.drawBitmap(layers.first(), null, destination, paint)
        }

        val foreground = Bitmap.createBitmap(outputSize, outputSize, Bitmap.Config.ARGB_8888)
        val foregroundCanvas = Canvas(foreground)
        val foregroundLayers = if (firstLayerIsBackground) layers.drop(1) else layers
        foregroundLayers.forEach { layer ->
            foregroundCanvas.drawBitmap(layer, null, destination, paint)
        }

        val visibleBounds = foreground.visibleBounds()
        if (visibleBounds == null) {
            foreground.recycle()
            return output
        }
        val safeSize = outputSize * 0.90f
        val scale = minOf(
            1f,
            safeSize / visibleBounds.width().coerceAtLeast(1),
            safeSize / visibleBounds.height().coerceAtLeast(1)
        )

        outputCanvas.save()
        outputCanvas.translate(
            outputSize / 2f - visibleBounds.exactCenterX() * scale,
            outputSize / 2f - visibleBounds.exactCenterY() * scale
        )
        outputCanvas.scale(scale, scale)
        outputCanvas.drawBitmap(foreground, 0f, 0f, paint)
        outputCanvas.restore()
        foreground.recycle()
        return output
    }

    private fun Bitmap.visibleBounds(): Rect? {
        val pixels = IntArray(width * height)
        getPixels(pixels, 0, width, 0, 0, width, height)

        var left = width
        var top = height
        var right = -1
        var bottom = -1
        pixels.forEachIndexed { index, pixel ->
            if (pixel ushr 24 == 0) return@forEachIndexed
            val x = index % width
            val y = index / width
            left = minOf(left, x)
            top = minOf(top, y)
            right = maxOf(right, x)
            bottom = maxOf(bottom, y)
        }
        return if (right < left || bottom < top) null else Rect(left, top, right + 1, bottom + 1)
    }

    fun getBitmapFromEditText(view: View): Bitmap {
        val backgroundDrawable = view.background

        val bitmap = createBitmap(view.width, view.height)
        val canvas = Canvas(bitmap)
        view.draw(canvas)

        if (backgroundDrawable != null) {
            backgroundDrawable.setBounds(0, 0, canvas.width, canvas.height)
            backgroundDrawable.draw(canvas)
        }
        return bitmap
    }
    fun Bitmap.roundTopCorners(radius: Float): Bitmap {
        val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rect = RectF(0f, 0f, width.toFloat(), height.toFloat())

        // Vẽ toàn bộ với bo 4 góc
        canvas.drawRoundRect(rect, radius, radius, paint)

        // Vẽ đè 2 góc dưới thành vuông
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        canvas.drawRect(
            0f,
            height / 2f,  // từ giữa xuống dưới → vuông
            width.toFloat(),
            height.toFloat(),
            paint
        )

        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(this, 0f, 0f, paint)

        return output
    }
}
