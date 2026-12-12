package com.docvault.reader.ui.viewer

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import com.docvault.reader.model.Annotation
import com.docvault.reader.model.AnnotationType

class AnnotationOverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    var currentTool: AnnotationType = AnnotationType.NONE
    var currentColor: Int = Color.YELLOW
    var currentStrokeWidth: Float = 6f
    var currentPage: Int = 0

    private val annotations = mutableListOf<Annotation>()
    private var currentPath: Path? = null
    private var currentPoints = mutableListOf<PointF>()
    private var startX = 0f
    private var startY = 0f
    private var currentRect = RectF()

    var onAnnotationAdded: ((Annotation) -> Unit)? = null

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    fun setAnnotations(list: List<Annotation>) {
        annotations.clear()
        annotations.addAll(list.filter { it.page == currentPage })
        invalidate()
    }

    fun clearAnnotations() {
        annotations.clear()
        invalidate()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (currentTool == AnnotationType.NONE) return false

        val x = event.x
        val y = event.y

        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                startX = x
                startY = y
                when (currentTool) {
                    AnnotationType.FREEHAND -> {
                        currentPath = Path().apply { moveTo(x, y) }
                        currentPoints.clear()
                        currentPoints.add(PointF(x, y))
                    }
                    else -> { currentRect = RectF(x, y, x, y) }
                }
            }
            MotionEvent.ACTION_MOVE -> {
                when (currentTool) {
                    AnnotationType.FREEHAND -> {
                        currentPath?.lineTo(x, y)
                        currentPoints.add(PointF(x, y))
                    }
                    else -> {
                        currentRect = RectF(
                            minOf(startX, x), minOf(startY, y),
                            maxOf(startX, x), maxOf(startY, y)
                        )
                    }
                }
                invalidate()
            }
            MotionEvent.ACTION_UP -> {
                val w = width.toFloat().coerceAtLeast(1f)
                val h = height.toFloat().coerceAtLeast(1f)
                val annotation = when (currentTool) {
                    AnnotationType.FREEHAND -> Annotation(
                        type = AnnotationType.FREEHAND,
                        page = currentPage,
                        x = 0f, y = 0f, width = 1f, height = 1f,
                        color = currentColor,
                        strokeWidth = currentStrokeWidth,
                        points = currentPoints.map { PointF(it.x / w, it.y / h) }
                    )
                    else -> Annotation(
                        type = currentTool,
                        page = currentPage,
                        x = currentRect.left / w,
                        y = currentRect.top / h,
                        width = currentRect.width() / w,
                        height = currentRect.height() / h,
                        color = currentColor,
                        alpha = if (currentTool == AnnotationType.HIGHLIGHT) 0.4f else 1f,
                        strokeWidth = currentStrokeWidth
                    )
                }
                if (isValidAnnotation(annotation)) {
                    annotations.add(annotation)
                    onAnnotationAdded?.invoke(annotation)
                }
                currentPath = null
                currentPoints.clear()
                currentRect = RectF()
                invalidate()
            }
        }
        return true
    }

    private fun isValidAnnotation(a: Annotation): Boolean {
        return when (a.type) {
            AnnotationType.FREEHAND -> a.points.size > 2
            else -> a.width > 0.005f && a.height > 0.005f
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()

        annotations.forEach { ann ->
            drawAnnotation(canvas, ann, w, h)
        }

        // Draw current in-progress annotation
        currentPath?.let {
            paint.apply {
                color = currentColor
                alpha = 180
                style = Paint.Style.STROKE
                strokeWidth = currentStrokeWidth
            }
            canvas.drawPath(it, paint)
        }

        if (currentRect.width() > 0 && currentRect.height() > 0) {
            drawCurrentRect(canvas)
        }
    }

    private fun drawAnnotation(canvas: Canvas, ann: Annotation, w: Float, h: Float) {
        val left = ann.x * w
        val top = ann.y * h
        val right = (ann.x + ann.width) * w
        val bottom = (ann.y + ann.height) * h
        val rect = RectF(left, top, right, bottom)

        when (ann.type) {
            AnnotationType.HIGHLIGHT -> {
                paint.apply {
                    color = ann.color
                    alpha = (ann.alpha * 255).toInt()
                    style = Paint.Style.FILL
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.MULTIPLY)
                }
                canvas.drawRect(rect, paint)
                paint.xfermode = null
            }
            AnnotationType.UNDERLINE -> {
                strokePaint.apply {
                    color = ann.color
                    alpha = 255
                    strokeWidth = ann.strokeWidth
                }
                canvas.drawLine(left, bottom, right, bottom, strokePaint)
            }
            AnnotationType.STRIKETHROUGH -> {
                val mid = (top + bottom) / 2
                strokePaint.apply {
                    color = ann.color
                    alpha = 255
                    strokeWidth = ann.strokeWidth
                }
                canvas.drawLine(left, mid, right, mid, strokePaint)
            }
            AnnotationType.RECTANGLE -> {
                strokePaint.apply {
                    color = ann.color
                    alpha = 220
                    strokeWidth = ann.strokeWidth
                }
                canvas.drawRoundRect(rect, 4f, 4f, strokePaint)
            }
            AnnotationType.FREEHAND -> {
                if (ann.points.isNotEmpty()) {
                    val path = Path()
                    ann.points.firstOrNull()?.let { first ->
                        path.moveTo(first.x * w, first.y * h)
                        ann.points.drop(1).forEach { p -> path.lineTo(p.x * w, p.y * h) }
                    }
                    paint.apply {
                        color = ann.color
                        alpha = 220
                        style = Paint.Style.STROKE
                        strokeWidth = ann.strokeWidth
                    }
                    canvas.drawPath(path, paint)
                }
            }
            AnnotationType.TEXT_NOTE -> {
                paint.apply {
                    color = ann.color
                    alpha = 200
                    style = Paint.Style.FILL
                }
                canvas.drawCircle(left + 12f, top + 12f, 14f, paint)
                paint.apply {
                    color = Color.WHITE
                    textSize = 16f
                    style = Paint.Style.FILL
                }
                canvas.drawText("T", left + 7f, top + 18f, paint)
            }
            AnnotationType.NONE -> {}
        }
    }

    private fun drawCurrentRect(canvas: Canvas) {
        when (currentTool) {
            AnnotationType.HIGHLIGHT -> {
                paint.apply {
                    color = currentColor
                    alpha = 100
                    style = Paint.Style.FILL
                }
                canvas.drawRect(currentRect, paint)
            }
            AnnotationType.RECTANGLE -> {
                strokePaint.apply {
                    color = currentColor
                    alpha = 200
                    strokeWidth = currentStrokeWidth
                }
                canvas.drawRoundRect(currentRect, 4f, 4f, strokePaint)
            }
            AnnotationType.UNDERLINE -> {
                strokePaint.apply {
                    color = currentColor
                    strokeWidth = currentStrokeWidth
                }
                canvas.drawLine(currentRect.left, currentRect.bottom, currentRect.right, currentRect.bottom, strokePaint)
            }
            AnnotationType.STRIKETHROUGH -> {
                val mid = (currentRect.top + currentRect.bottom) / 2
                strokePaint.apply { color = currentColor; strokeWidth = currentStrokeWidth }
                canvas.drawLine(currentRect.left, mid, currentRect.right, mid, strokePaint)
            }
            else -> {}
        }
    }
}
