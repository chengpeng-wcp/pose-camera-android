package com.pose.camera.ui.camera

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.util.AttributeSet
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View

class PoseOverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    private var bitmap: Bitmap? = null
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { alpha = 100 } // ~39%
    private val matrix = Matrix()

    var offsetX = 0f
    var offsetY = 0f
    // Pose images should not be scaled by pinch gestures (camera zoom handles scaling)
    var scaleFactor = 1f
    var isMirrored = false

    private var isLongPressDragging = false
    private var lastTouchY = 0f

    /** 叠在预览上时会拦截触摸；双指捏合由此转发给相机变焦。 */
    var onPinchZoom: ((Float) -> Unit)? = null

    private val scaleDetector = ScaleGestureDetector(
        context,
        object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(detector: ScaleGestureDetector): Boolean {
                onPinchZoom?.invoke(detector.scaleFactor)
                return true
            }
        },
    )

    private val gestureDetector = GestureDetector(context,
        object : GestureDetector.SimpleOnGestureListener() {
            override fun onScroll(
                e1: MotionEvent?,
                e2: MotionEvent,
                distanceX: Float,
                distanceY: Float,
            ): Boolean {
                if (!isLongPressDragging) {
                    offsetX -= distanceX
                    offsetY -= distanceY
                    invalidate()
                }
                return true
            }

            override fun onLongPress(e: MotionEvent) {
                isLongPressDragging = true
                lastTouchY = e.y
            }
        })

    fun setBitmap(bmp: Bitmap) {
        bitmap = bmp
        offsetX = 0f
        offsetY = 0f
        scaleFactor = 1f
        invalidate()
    }

    fun clearBitmap() {
        bitmap = null
        invalidate()
    }

    fun setOverlayAlpha(alpha: Int) {
        paint.alpha = alpha.coerceIn(0, 255)
        invalidate()
    }

    fun toggleMirror() {
        isMirrored = !isMirrored
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val bmp = bitmap ?: return
        val cx = width / 2f
        val cy = height / 2f
        val fitScale = minOf(width / bmp.width.toFloat(), height / bmp.height.toFloat())

        matrix.reset()
        matrix.postScale(fitScale * scaleFactor, fitScale * scaleFactor, cx, cy)
        if (isMirrored) matrix.postScale(-1f, 1f, cx, cy)
        matrix.postTranslate(offsetX, offsetY)

        canvas.drawBitmap(bmp, matrix, paint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        scaleDetector.onTouchEvent(event)
        if (scaleDetector.isInProgress) return true

        if (isLongPressDragging) {
            when (event.action) {
                MotionEvent.ACTION_MOVE -> {
                    val dy = event.y - lastTouchY
                    paint.alpha = (paint.alpha + dy.toInt()).coerceIn(20, 255)
                    lastTouchY = event.y
                    invalidate()
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    isLongPressDragging = false
                }
            }
            return true
        }
        gestureDetector.onTouchEvent(event)
        return true
    }
}
