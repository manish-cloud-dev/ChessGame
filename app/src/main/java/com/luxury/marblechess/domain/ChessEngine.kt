package com.luxury.marblechess.domain

import kotlin.math.abs

object ChessEngine {

    fun createInitialBoard(): BoardState {
        val backRank = listOf(
            PieceType.ROOK, PieceType.KNIGHT, PieceType.BISHOP, PieceType.QUEEN,
            PieceType.KING, PieceType.BISHOP, PieceType.KNIGHT, PieceType.ROOK
        )
        val grid = MutableList(8) { r ->
            MutableList<ChessPiece?>(8) { c ->
                when (r) {
                    0 -> ChessPiece(backRank[c], PieceColor.BLACK)
                    1 -> ChessPiece(PieceType.PAWN, PieceColor.BLACK)
                    6 -> ChessPiece(PieceType.PAWN, PieceColor.WHITE)
                    7 -> ChessPiece(backRank[c], PieceColor.WHITE)
                    else -> null
                }
            }
        }
        val initial = BoardState(board = grid)
        return initial.copy(positionHistory = mapOf(initial.positionKey() to 1))
    }

    fun getLegalMoves(state: BoardState, from: Square? = null): List<ChessMove> {
        if (state.status == GameStatus.STOPPED) return emptyList()
        val moves = mutableListOf<ChessMove>()
        for (r in 0..7) {
            for (c in 0..7) {
                if (from != null && (from.row != r || from.col != c)) continue
                val piece = state.board[r][c] ?: continue
                if (piece.color != state.turn) continue
                val pseudo = generatePseudoMoves(state, Square(r, c), piece)
                for (move in pseudo) {
                    val next = applyRawMove(state, move)
                    if (!isKingInCheck(next, piece.color)) {
                        moves.add(move)
                    }
                }
            }
        }
        return moves
    }

    private fun generatePseudoMoves(
        state: BoardState,
        from: Square,
        piece: ChessPiece
    ): List<ChessMove> {
        return when (piece.type) {
            PieceType.PAWN -> generatePawnMoves(state, from, piece)
            PieceType.KNIGHT -> generateJumpMoves(state, from, piece, KNIGHT_OFFSETS)
            PieceType.BISHOP -> generateSlidingMoves(state, from, piece, BISHOP_DIRS)
            PieceType.ROOK -> generateSlidingMoves(state, from, piece, ROOK_DIRS)
            PieceType.QUEEN -> generateSlidingMoves(state, from, piece, BISHOP_DIRS + ROOK_DIRS)
            PieceType.KING -> generateKingMoves(state, from, piece)
        }
    }

    private fun generatePawnMoves(
        state: BoardState,
        from: Square,
        piece: ChessPiece
    ): List<ChessMove> {
        val moves = mutableListOf<ChessMove>()
        val dir = if (piece.color == PieceColor.WHITE) -1 else 1
        val startRow = if (piece.color == PieceColor.WHITE) 6 else 1
        val promoRow = if (piece.color == PieceColor.WHITE) 0 else 7

        fun addPawnMove(to: Square, captured: ChessPiece? = null, isEp: Boolean = false) {
            if (to.row == promoRow) {
                listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT).forEach { promo ->
                    moves.add(ChessMove(from, to, piece, captured, promotion = promo, isEnPassant = isEp))
                }
            } else {
                moves.add(ChessMove(from, to, piece, captured, isEnPassant = isEp))
            }
        }

        val oneStep = Square(from.row + dir, from.col)
        if (oneStep.isValid() && state.pieceAt(oneStep) == null) {
            addPawnMove(oneStep)
            val twoStep = Square(from.row + dir * 2, from.col)
            if (from.row == startRow && state.pieceAt(twoStep) == null) {
                addPawnMove(twoStep)
            }
        }

        for (dc in listOf(-1, 1)) {
            val target = Square(from.row + dir, from.col + dc)
            if (!target.isValid()) continue
            val occupant = state.pieceAt(target)
            if (occupant != null && occupant.color != piece.color) {
                addPawnMove(target, captured = occupant)
            } else if (target == state.enPassantTarget) {
                val epPawnSq = Square(from.row, from.col + dc)
                val epPawn = state.pieceAt(epPawnSq)
                if (epPawn != null && epPawn.color != piece.color) {
                    addPawnMove(target, captured = epPawn, isEp = true)
                }
            }
        }
        return moves
    }

    private fun generateJumpMoves(
        state: BoardState,
        from: Square,
        piece: ChessPiece,
        offsets: List<Pair<Int, Int>>
    ): List<ChessMove> {
        val moves = mutableListOf<ChessMove>()
        for ((dr, dc) in offsets) {
            val to = Square(from.row + dr, from.col + dc)
            if (!to.isValid()) continue
            val target = state.pieceAt(to)
            if (target == null || target.color != piece.color) {
                moves.add(ChessMove(from, to, piece, target))
            }
        }
        return moves
    }

    private fun generateSlidingMoves(
        state: BoardState,
        from: Square,
        piece: ChessPiece,
        dirs: List<Pair<Int, Int>>
    ): List<ChessMove> {
        val moves = mutableListOf<ChessMove>()
        for ((dr, dc) in dirs) {
            var r = from.row + dr
            var c = from.col + dc
            while (r in 0..7 && c in 0..7) {
                val to = Square(r, c)
                val target = state.pieceAt(to)
                if (target == null) {
                    moves.add(ChessMove(from, to, piece))
                } else {
                    if (target.color != piece.color) {
                        moves.add(ChessMove(from, to, piece, target))
                    }
                    break
                }
                r += dr
                c += dc
            }
        }
        return moves
    }
