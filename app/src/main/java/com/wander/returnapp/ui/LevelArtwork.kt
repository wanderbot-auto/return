package com.wander.returnapp.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.ui.graphics.Color
import kotlin.random.Random

fun levelAccentColor(seedKey: String): Color {
    val random = Random(seedKey.hashCode())
    val hue = random.nextInt(0, 360).toFloat()
    val hsv = floatArrayOf(hue, 0.48f, 0.84f)
    return Color(android.graphics.Color.HSVToColor(hsv))
}

fun createLevelSceneBitmap(seedKey: String, size: Int): Bitmap {
    val random = Random(seedKey.hashCode())
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    val skyHue = random.nextInt(0, 360).toFloat()
    val skyTop = android.graphics.Color.HSVToColor(floatArrayOf(skyHue, 0.42f, 0.96f))
    val skyBottom = android.graphics.Color.HSVToColor(floatArrayOf((skyHue + 34f) % 360f, 0.28f, 0.98f))
    paint.shader = LinearGradient(
        0f,
        0f,
        0f,
        size.toFloat(),
        skyTop,
        skyBottom,
        Shader.TileMode.CLAMP,
    )
    canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)
    paint.shader = null

    drawSunOrMoon(canvas, size, random)
    drawClouds(canvas, size, random)
    drawTerrain(canvas, size, random)
    drawWater(canvas, size, random)
    drawScenery(canvas, size, random)
    drawSparkles(canvas, size, random)

    return bitmap
}

private fun drawSunOrMoon(canvas: Canvas, size: Int, random: Random) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val isNight = random.nextBoolean()
    val hue = if (isNight) 50f else 38f + random.nextInt(0, 14)
    val saturation = if (isNight) 0.18f else 0.48f
    val value = if (isNight) 1f else 1f
    paint.color = android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, value))
    val radius = size * (0.07f + random.nextFloat() * 0.05f)
    val cx = size * (0.18f + random.nextFloat() * 0.62f)
    val cy = size * (0.12f + random.nextFloat() * 0.18f)
    canvas.drawCircle(cx, cy, radius, paint)
    if (isNight) {
        paint.color = android.graphics.Color.argb(120, 255, 255, 255)
        canvas.drawCircle(cx + radius * 0.18f, cy - radius * 0.12f, radius * 0.78f, paint)
    }
}

private fun drawClouds(canvas: Canvas, size: Int, random: Random) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    repeat(3 + random.nextInt(3)) {
        val x = size * (0.15f + random.nextFloat() * 0.7f)
        val y = size * (0.12f + random.nextFloat() * 0.22f)
        val cloudSize = size * (0.06f + random.nextFloat() * 0.08f)
        val alpha = 110 + random.nextInt(90)
        paint.color = android.graphics.Color.argb(alpha, 255, 255, 255)
        canvas.drawCircle(x, y, cloudSize, paint)
        canvas.drawCircle(x + cloudSize * 0.8f, y + cloudSize * 0.08f, cloudSize * 0.82f, paint)
        canvas.drawCircle(x - cloudSize * 0.72f, y + cloudSize * 0.1f, cloudSize * 0.72f, paint)
        canvas.drawRoundRect(
            RectF(x - cloudSize * 1.28f, y, x + cloudSize * 1.34f, y + cloudSize * 0.72f),
            cloudSize,
            cloudSize,
            paint,
        )
    }
}

private fun drawTerrain(canvas: Canvas, size: Int, random: Random) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    repeat(2) { layer ->
        val hue = random.nextInt(70, 170).toFloat()
        val saturation = 0.32f + layer * 0.12f
        val value = 0.72f - layer * 0.12f
        paint.color = android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, value))
        val baseY = if (layer == 0) 0.58f else 0.7f
        val path = Path().apply {
            moveTo(0f, size * baseY)
            var x = 0f
            while (x <= size.toFloat()) {
                val nextX = x + size * (0.12f + random.nextFloat() * 0.18f)
                val controlY = size * (baseY - 0.12f - random.nextFloat() * 0.12f + layer * 0.04f)
                quadTo((x + nextX) / 2f, controlY, nextX, size * baseY)
                x = nextX
            }
            lineTo(size.toFloat(), size.toFloat())
            lineTo(0f, size.toFloat())
            close()
        }
        canvas.drawPath(path, paint)
    }
}

private fun drawWater(canvas: Canvas, size: Int, random: Random) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val hasWater = random.nextBoolean()
    if (!hasWater) return
    val hue = random.nextInt(175, 220).toFloat()
    val rgb = hsvRgb(hue, 0.36f, 0.92f)
    paint.color = android.graphics.Color.argb(138, rgb[0], rgb[1], rgb[2])
    val top = size * (0.66f + random.nextFloat() * 0.08f)
    canvas.drawRoundRect(
        RectF(size * 0.08f, top, size * 0.92f, size * 0.9f),
        size * 0.06f,
        size * 0.06f,
        paint,
    )
}

private fun drawScenery(canvas: Canvas, size: Int, random: Random) {
    val treeCount = 4 + random.nextInt(5)
    repeat(treeCount) { index ->
        val x = size * (0.12f + index * (0.76f / treeCount) + random.nextFloat() * 0.04f)
        val y = size * (0.62f + random.nextFloat() * 0.12f)
        drawTree(canvas, x, y, size * (0.06f + random.nextFloat() * 0.03f), random)
    }
    if (random.nextBoolean()) {
        drawHouse(canvas, size, random)
    } else {
        drawLanternOrBoat(canvas, size, random)
    }
}

private fun drawSparkles(canvas: Canvas, size: Int, random: Random) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(160, 255, 249, 230)
    }
    repeat(18 + random.nextInt(18)) {
        val radius = size * (0.003f + random.nextFloat() * 0.006f)
        canvas.drawCircle(
            size * random.nextFloat(),
            size * random.nextFloat() * 0.5f,
            radius,
            paint,
        )
    }
}

private fun drawTree(canvas: Canvas, x: Float, y: Float, size: Float, random: Random) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.color = android.graphics.Color.HSVToColor(floatArrayOf(random.nextInt(22, 36).toFloat(), 0.46f, 0.42f))
    canvas.drawRoundRect(RectF(x - size * 0.12f, y, x + size * 0.12f, y + size * 0.52f), size * 0.08f, size * 0.08f, paint)
    paint.color = android.graphics.Color.HSVToColor(floatArrayOf(random.nextInt(95, 145).toFloat(), 0.54f, 0.62f))
    canvas.drawCircle(x, y, size * 0.54f, paint)
    canvas.drawCircle(x - size * 0.32f, y + size * 0.1f, size * 0.34f, paint)
    canvas.drawCircle(x + size * 0.28f, y + size * 0.12f, size * 0.3f, paint)
}

private fun drawHouse(canvas: Canvas, size: Int, random: Random) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val left = size * (0.55f + random.nextFloat() * 0.12f)
    val top = size * (0.52f + random.nextFloat() * 0.08f)
    val width = size * (0.16f + random.nextFloat() * 0.07f)
    val height = size * (0.14f + random.nextFloat() * 0.06f)
    paint.color = android.graphics.Color.HSVToColor(floatArrayOf(random.nextInt(10, 32).toFloat(), 0.25f, 0.92f))
    canvas.drawRoundRect(RectF(left, top, left + width, top + height), size * 0.02f, size * 0.02f, paint)
    val roof = Path().apply {
        moveTo(left - width * 0.08f, top + height * 0.1f)
        lineTo(left + width * 0.5f, top - height * 0.42f)
        lineTo(left + width * 1.08f, top + height * 0.1f)
        close()
    }
    paint.color = android.graphics.Color.HSVToColor(floatArrayOf(random.nextInt(0, 15).toFloat(), 0.58f, 0.66f))
    canvas.drawPath(roof, paint)
    paint.color = android.graphics.Color.HSVToColor(floatArrayOf(42f, 0.46f, 1f))
    val windowWidth = width * 0.2f
    canvas.drawRoundRect(RectF(left + width * 0.18f, top + height * 0.24f, left + width * 0.18f + windowWidth, top + height * 0.52f), 8f, 8f, paint)
    canvas.drawRoundRect(RectF(left + width * 0.56f, top + height * 0.24f, left + width * 0.56f + windowWidth, top + height * 0.52f), 8f, 8f, paint)
}

private fun drawLanternOrBoat(canvas: Canvas, size: Int, random: Random) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    if (random.nextBoolean()) {
        val x = size * (0.64f + random.nextFloat() * 0.14f)
        val y = size * (0.63f + random.nextFloat() * 0.08f)
        paint.color = android.graphics.Color.HSVToColor(floatArrayOf(28f, 0.5f, 0.34f))
        canvas.drawRect(x, y, x + size * 0.01f, y + size * 0.12f, paint)
        paint.color = android.graphics.Color.HSVToColor(floatArrayOf(40f, 0.4f, 1f))
        canvas.drawOval(RectF(x - size * 0.025f, y + size * 0.02f, x + size * 0.035f, y + size * 0.08f), paint)
    } else {
        val left = size * (0.2f + random.nextFloat() * 0.5f)
        val top = size * (0.74f + random.nextFloat() * 0.06f)
        paint.color = android.graphics.Color.HSVToColor(floatArrayOf(24f, 0.42f, 0.48f))
        val boat = Path().apply {
            moveTo(left, top)
            quadTo(left + size * 0.08f, top + size * 0.03f, left + size * 0.16f, top)
            lineTo(left + size * 0.13f, top + size * 0.04f)
            lineTo(left + size * 0.03f, top + size * 0.04f)
            close()
        }
        canvas.drawPath(boat, paint)
    }
}

private fun hsvRgb(hue: Float, saturation: Float, value: Float): IntArray {
    val color = android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, value))
    return intArrayOf(
        android.graphics.Color.red(color),
        android.graphics.Color.green(color),
        android.graphics.Color.blue(color),
    )
}
