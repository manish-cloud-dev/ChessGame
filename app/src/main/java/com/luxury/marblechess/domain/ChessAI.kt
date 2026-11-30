package com.luxury.marblechess.domain

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

object ChessAI {

    suspend fun findBestMove(
        state: BoardState,
        difficulty: AiDifficulty
    ): ChessMove? = withContext(Dispatchers.Default) {
        val legalMoves = ChessEngine.getLegalMoves(state)
        if (legalMoves.isEmpty()) return@withContext null

        // Beginner: occasional intentional suboptimal/random move
        if (difficulty == AiDifficulty.BEGINNER && Random.nextFloat() < 0.35f) {
            return@withContext legalMoves.random()
        }

        val isMaximizing = state.turn == PieceColor.WHITE
        val orderedMoves = if (difficulty == AiDifficulty.ADVANCED) {
            orderMoves(legalMoves)
        } else {
            legalMoves.shuffled()
        }

        var bestMove: ChessMove? = orderedMoves.first()
        var bestScore = if (isMaximizing) Int.MIN_VALUE else Int.MAX_VALUE
        var alpha = Int.MIN_VALUE
        var beta = Int.MAX_VALUE

        for (move in orderedMoves) {
            val nextState = ChessEngine.makeMove(state, move)
            val score = minimax(
                state = nextState,
                depth = difficulty.depth - 1,
                alpha = alpha,
                beta = beta,
                isMaximizing = !isMaximizing,
                usePositional = difficulty != AiDifficulty.BEGINNER,
                useMoveOrdering = difficulty == AiDifficulty.ADVANCED
            )
            if (isMaximizing) {
                if (score > bestScore) {
                    bestScore = score
                    bestMove = move
                }
                alpha = max(alpha, bestScore)
            } else {
                if (score < bestScore) {
                    bestScore = score
                    bestMove = move
                }
                beta = min(beta, bestScore)
            }
        }
        bestMove
    }

    suspend fun calculateHint(state: BoardState): ChessMove? =
        findBestMove(state, AiDifficulty.ADVANCED)

    private fun minimax(
        state: BoardState,
        depth: Int,
        alpha: Int,
        beta: Int,
        isMaximizing: Boolean,
        usePositional: Boolean,
        useMoveOrdering: Boolean
    ): Int {
        when (state.status) {
            GameStatus.CHECKMATE_WHITE_WINS -> return 100_000 + depth
            GameStatus.CHECKMATE_BLACK_WINS -> return -100_000 - depth
            GameStatus.STALEMATE,
            GameStatus.DRAW_FIFTY_MOVE,
            GameStatus.DRAW_THREEFOLD_REPETITION,
            GameStatus.DRAW_INSUFFICIENT_MATERIAL -> return 0
            else -> {}
        }

        if (depth <= 0) {
            return evaluateBoard(state, usePositional)
        }

        val rawMoves = ChessEngine.getLegalMoves(state)
        val moves = if (useMoveOrdering) orderMoves(rawMoves) else rawMoves
        var a = alpha
        var b = beta

        if (isMaximizing) {
            var maxEval = Int.MIN_VALUE
            for (move in moves) {
                val eval = minimax(
                    ChessEngine.makeMove(state, move),
                    depth - 1, a, b, false, usePositional, useMoveOrdering
                )
                maxEval = max(maxEval, eval)
                a = max(a, eval)
                if (b <= a) break
            }
            return maxEval
        } else {
            var minEval = Int.MAX_VALUE
            for (move in moves) {
                val eval = minimax(
                    ChessEngine.makeMove(state, move),
                    depth - 1, a, b, true, usePositional, useMoveOrdering
                )
                minEval = min(minEval, eval)
                b = min(b, eval)
                if (b <= a) break
            }
            return minEval
        }
    }

    private fun orderMoves(moves: List<ChessMove>): List<ChessMove> {
        return moves.sortedByDescending { move ->
            var score = 0
            if (move.capturedPiece != null) {
                score += 10 * move.capturedPiece.type.value - move.piece.type.value
            }
            if (move.promotion != null) score += 800
            if (move.isCastlingKingside || move.isCastlingQueenside) score += 60
            score
        }
    }

    private fun evaluateBoard(state: BoardState, usePositional: Boolean): Int {
        var score = 0
        for (r in 0..7) {
            for (c in 0..7) {
                val piece = state.board[r][c] ?: continue
                val tableRow = if (piece.color == PieceColor.WHITE) r else 7 - r
                val posBonus = if (usePositional) getPieceSquareBonus(piece.type, tableRow, c) else 0
                val total = piece.type.value + posBonus
                score += if (piece.color == PieceColor.WHITE) total else -total
            }
        }
        return score
    }

    private fun getPieceSquareBonus(type: PieceType, r: Int, c: Int): Int {
        val centerDist = kotlin.math.abs(3.5 - r) + kotlin.math.abs(3.5 - c)
        return when (type) {
            PieceType.PAWN -> (7 - r) * 8 + (4 - centerDist.toInt()) * 3
            PieceType.KNIGHT, PieceType.BISHOP -> ((4.0 - centerDist) * 8).toInt()
            PieceType.QUEEN -> ((4.0 - centerDist) * 4).toInt()
            PieceType.ROOK -> if (r == 1) 15 else 0
            PieceType.KING -> if (r == 7 && (c <= 2 || c >= 6)) 20 else -10
        }
    }
}
