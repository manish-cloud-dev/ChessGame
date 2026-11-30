package com.luxury.marblechess.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.luxury.marblechess.domain.*
import com.luxury.marblechess.viewmodel.AnimationEvent
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ChessBoardCanvas(
    boardState: BoardState,
    selectedSquare: Square?,
    validMoves: List<ChessMove>,
    hintMove: ChessMove?,
    activeAnimation: AnimationEvent?,
    flipped: Boolean,
    onSquareTapped: (Square) -> Unit,
    modifier: Modifier = Modifier
) {
    val animProgress = remember { Animatable(0f) }
    LaunchedEffect(activeAnimation?.id) {
        if (activeAnimation != null) {
            animProgress.snapTo(0f)
            animProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
            )
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "board_pulse")
    val checkAlpha by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
        label = "check_alpha"
    )

    val kingInCheckSq = remember(boardState) {
        if (boardState.status == GameStatus.CHECK ||
            boardState.status == GameStatus.CHECKMATE_WHITE_WINS ||
            boardState.status == GameStatus.CHECKMATE_BLACK_WINS
        ) {
            ChessEngine.findKing(boardState, boardState.turn)
        } else null
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .shadow(14.dp, RoundedCornerShape(8.dp))
            .clip(RoundedCornerShape(8.dp))
            .border(3.dp, MarbleColors.GoldAccent, RoundedCornerShape(8.dp))
            .pointerInput(flipped, boardState) {
                detectTapGestures { offset ->
                    val sqSize = size.width / 8f
                    val visCol = (offset.x / sqSize).toInt().coerceIn(0, 7)
                    val visRow = (offset.y / sqSize).toInt().coerceIn(0, 7)
                    val row = if (flipped) 7 - visRow else visRow
                    val col = if (flipped) 7 - visCol else visCol
                    onSquareTapped(Square(row, col))
                }
            }
    ) {
        val sqSize = size.width / 8f
        val lastMove = boardState.moveHistory.lastOrNull()
        val validTargetMap = validMoves.associateBy { it.to }

        fun toScreenOffset(sq: Square): Offset {
            val vr = if (flipped) 7 - sq.row else sq.row
            val vc = if (flipped) 7 - sq.col else sq.col
            return Offset(vc * sqSize, vr * sqSize)
        }

        // 1. Draw Textured Carrara & Nero Marquina Marble Squares
        for (r in 0..7) {
            for (c in 0..7) {
                val sq = Square(r, c)
                val topLeft = toScreenOffset(sq)
                val isLight = (r + c) % 2 == 0
                drawMarbleTile(topLeft, sqSize, isLight)

                if (lastMove != null && (lastMove.from == sq || lastMove.to == sq)) {
                    drawRect(MarbleColors.LastMoveTint, topLeft, Size(sqSize, sqSize))
                }
                if (selectedSquare == sq) {
                    drawRect(MarbleColors.GoldAccent.copy(alpha = 0.42f), topLeft, Size(sqSize, sqSize))
                }
                if (kingInCheckSq == sq) {
                    drawRect(MarbleColors.CheckPulse.copy(alpha = checkAlpha), topLeft, Size(sqSize, sqSize))
                }
            }
        }

        // 2. Legal Move Indicators
        validTargetMap.forEach { (targetSq, move) ->
            val topLeft = toScreenOffset(targetSq)
            val center = Offset(topLeft.x + sqSize / 2f, topLeft.y + sqSize / 2f)
            if (move.capturedPiece != null) {
                drawCircle(
                    color = MarbleColors.CaptureRing,
                    radius = sqSize * 0.42f,
                    center = center,
                    style = Stroke(width = sqSize * 0.08f)
                )
            } else {
                drawCircle(
                    color = MarbleColors.MoveDot,
                    radius = sqSize * 0.16f,
                    center = center
                )
            }
        }

        // 3. Static Pieces (skipping animated origin & captured target during transition)
        val anim = activeAnimation
        val p = animProgress.value
        for (r in 0..7) {
            for (c in 0..7) {
                val sq = Square(r, c)
                if (anim != null && sq == anim.move.from) continue
                if (anim != null && sq == anim.move.to && anim.move.capturedPiece != null) continue
                val piece = boardState.board[r][c] ?: continue
                drawSculptedMarblePiece(piece, toScreenOffset(sq), sqSize)
            }
        }

        // 4. Active Movement & Capture Particle Animations
        if (anim != null) {
            val fromOff = toScreenOffset(anim.move.from)
            val toOff = toScreenOffset(anim.move.to)

            // Captured piece fracture/shrink + dust sparkle burst
            anim.move.capturedPiece?.let { victim ->
                val shrink = (1f - p).coerceAtLeast(0f)
                if (shrink > 0.05f) {
                    drawSculptedMarblePiece(
                        piece = victim,
                        topLeft = toOff,
                        squareSize = sqSize,
                        scale = shrink,
                        alpha = shrink
                    )
                }
                if (p > 0.35f) {
                    drawCaptureSparkles(
                        center = Offset(toOff.x + sqSize / 2f, toOff.y + sqSize / 2f),
                        sqSize = sqSize,
                        progress = (p - 0.35f) / 0.65f
                    )
                }
            }

            // Gliding piece (with Knight hop arc)
            val currentOff = Offset(
                x = fromOff.x + (toOff.x - fromOff.x) * p,
                y = fromOff.y + (toOff.y - fromOff.y) * p
            )
            val hopScale = if (anim.move.piece.type == PieceType.KNIGHT) {
                1f + 0.32f * sin(p * PI).toFloat()
            } else {
                1f + 0.08f * sin(p * PI).toFloat()
            }
            drawSculptedMarblePiece(
                piece = anim.move.piece,
                topLeft = currentOff,
                squareSize = sqSize,
                scale = hopScale
            )
        }

        // 5. Hint Arrow Overlay
        if (hintMove != null) {
            val start = toScreenOffset(hintMove.from) + Offset(sqSize / 2f, sqSize / 2f)
            val end = toScreenOffset(hintMove.to) + Offset(sqSize / 2f, sqSize / 2f)
            drawLine(
                color = MarbleColors.HintGlow,
                start = start,
                end = end,
                strokeWidth = sqSize * 0.12f,
                cap = StrokeCap.Round
            )
            drawCircle(MarbleColors.HintGlow, radius = sqSize * 0.18f, center = end)
        }
    }
}

private fun DrawScope.drawMarbleTile(topLeft: Offset, sqSize: Float, isLight: Boolean) {
    val brush = if (isLight) {
        Brush.linearGradient(
            colors = listOf(MarbleColors.CarraraLight, MarbleColors.CarraraMid),
            start = topLeft,
            end = Offset(topLeft.x + sqSize, topLeft.y + sqSize)
        )
    } else {
        Brush.linearGradient(
            colors = listOf(MarbleColors.NeroDark, MarbleColors.NeroDeep),
            start = topLeft,
            end = Offset(topLeft.x + sqSize, topLeft.y + sqSize)
        )
    }
    drawRect(brush = brush, topLeft = topLeft, size = Size(sqSize, sqSize))

    // Subtle organic marble veining
    val veinColor = if (isLight) MarbleColors.CarraraVein.copy(alpha = 0.28f)
    else MarbleColors.NeroVein.copy(alpha = 0.32f)
    drawLine(
        color = veinColor,
        start = Offset(topLeft.x + sqSize * 0.12f, topLeft.y + sqSize * 0.85f),
        end = Offset(topLeft.x + sqSize * 0.88f, topLeft.y + sqSize * 0.18f),
        strokeWidth = 1.6f
    )
}

private fun DrawScope.drawCaptureSparkles(center: Offset, sqSize: Float, progress: Float) {
    val particleCount = 10
    val maxRadius = sqSize * 0.52f * progress
    val alpha = (1f - progress).coerceIn(0f, 1f)
    for (i in 0 until particleCount) {
        val angle = (2.0 * PI * i / particleCount).toFloat()
        val pos = Offset(
            x = center.x + cos(angle) * maxRadius,
            y = center.y + sin(angle) * maxRadius
        )
        drawCircle(
            color = MarbleColors.GoldAccent.copy(alpha = alpha),
            radius = sqSize * 0.055f * (1f - progress * 0.5f),
            center = pos
        )
    }
}
