package com.docvault.reader.model

import android.graphics.PointF
import java.util.UUID

data class Annotation(
    val id: String = UUID.randomUUID().toString(),
    val type: AnnotationType,
    val page: Int,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val color: Int = 0xFFFFEB3B.toInt(),
    val alpha: Float = 0.4f,
    val text: String = "",
    val strokeWidth: Float = 6f,
    val points: List<PointF> = emptyList()
)

enum class AnnotationType {
    NONE,
    HIGHLIGHT,
    UNDERLINE,
    STRIKETHROUGH,
    TEXT_NOTE,
    FREEHAND,
    RECTANGLE
}
