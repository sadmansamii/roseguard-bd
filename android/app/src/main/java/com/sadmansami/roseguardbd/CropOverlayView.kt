package com.sadmansami.roseguardbd

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Native zero-dependency interactive touch Square Leaf/Lesion Spot Cropper for Android.
 * Supports dragging the crop box, dragging any of the 4 corner handles, tapping to recenter,
 * and external zoom-slider control.
 */
class CropOverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    private var sourceBitmap: Bitmap? = null
    private val imgRect = RectF()
    private val cropRect = RectF()
    private var dragMode: String? = null
    private var startX = 0f
    private var startY = 0f
    private val origCrop = RectF()

    var onSizePercentChanged: ((Int) -> Unit)? = null

    private val dimPaint = Paint().apply { color = Color.argb(150, 8, 22, 16) }
    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(110, 255, 255, 255)
        strokeWidth = 2f
        style = Paint.Style.STROKE
    }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#4ADE80")
        strokeWidth = 6f
        style = Paint.Style.STROKE
    }
    private val handleFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }
    private val handleStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0F4C3A")
        strokeWidth = 4f
        style = Paint.Style.STROKE
    }

    fun setBitmap(bmp: Bitmap) {
        sourceBitmap = bmp
        computeImageRect()
        initCropBox(0.68f)
        invalidate()
    }

    fun setCropSizePercent(pct: Int) {
        if (imgRect.width() <= 0f) return
        val minDim = min(imgRect.width(), imgRect.height())
        val newSz = (minDim * pct.coerceIn(25, 100)) / 100f
        val cx = cropRect.centerX()
        val cy = cropRect.centerY()
        cropRect.set(cx - newSz / 2f, cy - newSz / 2f, cx + newSz / 2f, cy + newSz / 2f)
        clampCrop()
        invalidate()
    }

    fun extractCroppedBitmap(): Bitmap? {
        val bmp = sourceBitmap ?: return null
        if (imgRect.width() <= 0f || imgRect.height() <= 0f) return bmp
        val sx = (((cropRect.left - imgRect.left) / imgRect.width()) * bmp.width).roundToInt().coerceIn(0, bmp.width - 1)
        val sy = (((cropRect.top - imgRect.top) / imgRect.height()) * bmp.height).roundToInt().coerceIn(0, bmp.height - 1)
        val sw = ((cropRect.width() / imgRect.width()) * bmp.width).roundToInt().coerceIn(1, bmp.width - sx)
        val sh = ((cropRect.height() / imgRect.height()) * bmp.height).roundToInt().coerceIn(1, bmp.height - sy)
        return Bitmap.createBitmap(bmp, sx, sy, sw, sh)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        computeImageRect()
        initCropBox(0.68f)
    }

    private fun computeImageRect() {
        val bmp = sourceBitmap ?: return
        if (width <= 0 || height <= 0) return
        val scale = min(width.toFloat() / bmp.width, height.toFloat() / bmp.height)
        val dw = bmp.width * scale
        val dh = bmp.height * scale
        val left = (width - dw) / 2f
        val top = (height - dh) / 2f
        imgRect.set(left, top, left + dw, top + dh)
    }

    private fun initCropBox(frac: Float) {
        if (imgRect.width() <= 0f) return
        val sz = min(imgRect.width(), imgRect.height()) * frac
        val cx = imgRect.centerX()
        val cy = imgRect.centerY()
        cropRect.set(cx - sz / 2f, cy - sz / 2f, cx + sz / 2f, cy + sz / 2f)
        clampCrop()
    }

    private fun clampCrop() {
        val minDim = min(imgRect.width(), imgRect.height())
        val sz = cropRect.width().coerceIn(minDim * 0.22f, minDim)
        val l = cropRect.left.coerceIn(imgRect.left, imgRect.right - sz)
        val t = cropRect.top.coerceIn(imgRect.top, imgRect.bottom - sz)
        cropRect.set(l, t, l + sz, t + sz)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(Color.parseColor("#0F1F19"))
        val bmp = sourceBitmap ?: return
        if (imgRect.isEmpty) computeImageRect()
        canvas.drawBitmap(bmp, null, imgRect, null)

        // Dim outside crop square
        canvas.drawRect(imgRect.left, imgRect.top, imgRect.right, cropRect.top, dimPaint)
        canvas.drawRect(imgRect.left, cropRect.bottom, imgRect.right, imgRect.bottom, dimPaint)
        canvas.drawRect(imgRect.left, cropRect.top, cropRect.left, cropRect.bottom, dimPaint)
        canvas.drawRect(cropRect.right, cropRect.top, imgRect.right, cropRect.bottom, dimPaint)

        // Rule of thirds
        for (i in 1..2) {
            val gx = cropRect.left + cropRect.width() * i / 3f
            val gy = cropRect.top + cropRect.height() * i / 3f
            canvas.drawLine(gx, cropRect.top, gx, cropRect.bottom, gridPaint)
            canvas.drawLine(cropRect.left, gy, cropRect.right, gy, gridPaint)
        }

        // Border & 4 corner handles
        canvas.drawRect(cropRect, borderPaint)
        val r = 16f
        val pts = arrayOf(
            cropRect.left to cropRect.top,
            cropRect.right to cropRect.top,
            cropRect.left to cropRect.bottom,
            cropRect.right to cropRect.bottom,
        )
        for ((x, y) in pts) {
            canvas.drawCircle(x, y, r, handleFill)
            canvas.drawCircle(x, y, r, handleStroke)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        parent?.requestDisallowInterceptTouchEvent(true)
        val x = event.x
        val y = event.y
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                val hit = 48f
                dragMode = when {
                    hypot(x - cropRect.left, y - cropRect.top) < hit -> "nw"
                    hypot(x - cropRect.right, y - cropRect.top) < hit -> "ne"
                    hypot(x - cropRect.left, y - cropRect.bottom) < hit -> "sw"
                    hypot(x - cropRect.right, y - cropRect.bottom) < hit -> "se"
                    cropRect.contains(x, y) -> "move"
                    else -> {
                        val sz = cropRect.width()
                        cropRect.set(x - sz / 2f, y - sz / 2f, x + sz / 2f, y + sz / 2f)
                        clampCrop()
                        invalidate()
                        "move"
                    }
                }
                startX = x
                startY = y
                origCrop.set(cropRect)
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = x - startX
                val dy = y - startY
                val oSz = origCrop.width()
                when (dragMode) {
                    "move" -> cropRect.set(origCrop.left + dx, origCrop.top + dy, origCrop.right + dx, origCrop.bottom + dy)
                    "se" -> {
                        val nSz = oSz + max(dx, dy)
                        cropRect.set(origCrop.left, origCrop.top, origCrop.left + nSz, origCrop.top + nSz)
                    }
                    "nw" -> {
                        val nSz = oSz + max(-dx, -dy)
                        cropRect.set(origCrop.right - nSz, origCrop.bottom - nSz, origCrop.right, origCrop.bottom)
                    }
                    "ne" -> {
                        val nSz = oSz + max(dx, -dy)
                        cropRect.set(origCrop.left, origCrop.bottom - nSz, origCrop.left + nSz, origCrop.bottom)
                    }
                    "sw" -> {
                        val nSz = oSz + max(-dx, dy)
                        cropRect.set(origCrop.right - nSz, origCrop.top, origCrop.right, origCrop.top + nSz)
                    }
                }
                clampCrop()
                invalidate()
                val minDim = min(imgRect.width(), imgRect.height())
                if (minDim > 0f) {
                    onSizePercentChanged?.invoke(((cropRect.width() / minDim) * 100f).roundToInt().coerceIn(25, 100))
                }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                dragMode = null
                parent?.requestDisallowInterceptTouchEvent(false)
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}
