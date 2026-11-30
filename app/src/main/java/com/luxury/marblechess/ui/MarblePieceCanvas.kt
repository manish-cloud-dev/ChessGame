package com.luxury.marblechess.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import com.luxury.marblechess.domain.ChessPiece
import com.luxury.marblechess.domain.PieceColor
import com.luxury.marblechess.domain.PieceType

fun DrawScope.drawSculptedMarblePiece(
    piece: ChessPiece,
    topLeft: Offset,
    squareSize: Float,
    scale: Float = 1f,
    alpha: Float = 1f
) {
    val center = Offset(topLeft.x + squareSize / 2f, topLeft.y + squareSize / 2f)
    withTransform({
        scale(scale, scale, pivot = center)
    }) {
        val isWhite = piece.color == PieceColor.WHITE
        val fillBrush = if (isWhite) {
            Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFFFFF).copy(alpha = alpha),
                    Color(0xFFE3DFD3).copy(alpha = alpha),
                    Color(0xFFB5B0A1).copy(alpha = alpha)
                ),
                center = Offset(topLeft.x + squareSize * 0.35f, topLeft.y + squareSize * 0.3f),
                radius = squareSize * 0.65f
            )
        } else {
            Brush.radialGradient(
                colors = listOf(
                    Color(0xFF4A4A54).copy(alpha = alpha),
                    Color(0xFF222228).copy(alpha = alpha),
                    Color(0xFF0E0E12).copy(alpha = alpha)
                ),
                center = Offset(topLeft.x + squareSize * 0.35f, topLeft.y + squareSize * 0.3f),
                radius = squareSize * 0.65f
            )
        }

        val strokeColor = if (isWhite) {
            Color(0xFF6E6A5F).copy(alpha = alpha)
        } else {
            MarbleColors.GoldAccent.copy(alpha = 0.75f * alpha)
        }

        val s = squareSize
        val x = topLeft.x
        val y = topLeft.y

        // Contact shadow
        drawOval(
            color = Color.Black.copy(alpha = 0.35f * alpha),
            topLeft = Offset(x + s * 0.18f, y + s * 0.76f),
            size = Size(s * 0.64f, s * 0.14f)
        )

        val path = buildPiecePath(piece.type, x, y, s)
        drawPath(path = path, brush = fillBrush)
        drawPath(path = path, color = strokeColor, style = Stroke(width = s * 0.032f))

        // Glossy specular marble highlight
        drawCircle(
            color = Color.White.copy(alpha = (if (isWhite) 0.55f else 0.22f) * alpha),
            radius = s * 0.06f,
            center = Offset(x + s * 0.42f, y + s * 0.34f)
        )
    }
}

private fun buildPiecePath(type: PieceType, x: Float, y: Float, s: Float): Path {
    return Path().apply {
        // Common sculpted pedestal base
        moveTo(x + s * 0.24f, y + s * 0.82f)
        lineTo(x + s * 0.76f, y + s * 0.82f)
        lineTo(x + s * 0.70f, y + s * 0.72f)
        lineTo(x + s * 0.30f, y + s * 0.72f)
        close()

        when (type) {
            PieceType.PAWN -> {
                moveTo(x + s * 0.34f, y + s * 0.72f)
                lineTo(x + s * 0.42f, y + s * 0.44f)
                lineTo(x + s * 0.58f, y + s * 0.44f)
                lineTo(x + s * 0.66f, y + s * 0.72f)
                close()
                addOval(androidx.compose.ui.geometry.Rect(x + s * 0.36f, y + s * 0.22f, x + s * 0.64f, y + s * 0.48f))
            }
            PieceType.ROOK -> {
                moveTo(x + s * 0.32f, y + s * 0.72f)
                lineTo(x + s * 0.36f, y + s * 0.34f)
                lineTo(x + s * 0.28f, y + s * 0.34f)
                lineTo(x + s * 0.28f, y + s * 0.20f)
                lineTo(x + s * 0.38f, y + s * 0.20f)
                lineTo(x + s * 0.38f, y + s * 0.26f)
                lineTo(x + s * 0.46f, y + s * 0.26f)
                lineTo(x + s * 0.46f, y + s * 0.20f)
                lineTo(x + s * 0.54f, y + s * 0.20f)
                lineTo(x + s * 0.54f, y + s * 0.26f)
                lineTo(x + s * 0.62f, y + s * 0.26f)
                lineTo(x + s * 0.62f, y + s * 0.20f)
                lineTo(x + s * 0.72f, y + s * 0.20f)
                lineTo(x + s * 0.72f, y + s * 0.34f)
                lineTo(x + s * 0.64f, y + s * 0.34f)
                lineTo(x + s * 0.68f, y + s * 0.72f)
                close()
            }
            PieceType.KNIGHT -> {
                moveTo(x + s * 0.32f, y + s * 0.72f)
                lineTo(x + s * 0.35f, y + s * 0.42f)
                lineTo(x + s * 0.28f, y + s * 0.36f)
                lineTo(x + s * 0.44f, y + s * 0.18f)
                lineTo(x + s * 0.62f, y + s * 0.24f)
                lineTo(x + s * 0.68f, y + s * 0.48f)
                lineTo(x + s * 0.66f, y + s * 0.72f)
                close()
            }
            PieceType.BISHOP -> {
                moveTo(x + s * 0.33f, y + s * 0.72f)
                lineTo(x + s * 0.40f, y + s * 0.42f)
                lineTo(x + s * 0.50f, y + s * 0.20f)
                lineTo(x + s * 0.60f, y + s * 0.42f)
                lineTo(x + s * 0.67f, y + s * 0.72f)
                close()
                addOval(androidx.compose.ui.geometry.Rect(x + s * 0.45f, y + s * 0.12f, x + s * 0.55f, y + s * 0.22f))
            }
            PieceType.QUEEN -> {
                moveTo(x + s * 0.32f, y + s * 0.72f)
                lineTo(x + s * 0.26f, y + s * 0.26f)
                lineTo(x + s * 0.40f, y + s * 0.42f)
                lineTo(x + s * 0.50f, y + s * 0.18f)
                lineTo(x + s * 0.60f, y + s * 0.42f)
                lineTo(x + s * 0.74f, y + s * 0.26f)
                lineTo(x + s * 0.68f, y + s * 0.72f)
                close()
            }
            PieceType.KING -> {
                moveTo(x + s * 0.32f, y + s * 0.72f)
                lineTo(x + s * 0.36f, y + s * 0.32f)
                lineTo(x + s * 0.64f, y + s * 0.32f)
                lineTo(x + s * 0.68f, y + s * 0.72f)
                close()
                // Royal Cross
                addRect(androidx.compose.ui.geometry.Rect(x + s * 0.47f, y + s * 0.12f, x + s * 0.53f, y + s * 0.32f))
                addRect(androidx.compose.ui.geometry.Rect(x + s * 0.40f, y + s * 0.18f, x + s * 0.60f, y + s * 0.24f))
            }
        }
    }
}
