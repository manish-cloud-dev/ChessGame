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
    private fun generateKingMoves(
        state: BoardState,
        from: Square,
        piece: ChessPiece
    ): List<ChessMove> {
        val moves = generateJumpMoves(state, from, piece, KING_OFFSETS).toMutableList()
        val row = if (piece.color == PieceColor.WHITE) 7 else 0
        if (from.row != row || from.col != 4 || isKingInCheck(state, piece.color)) return moves

        val canKingside = if (piece.color == PieceColor.WHITE) state.castlingRights.whiteKingside
        else state.castlingRights.blackKingside
        val canQueenside = if (piece.color == PieceColor.WHITE) state.castlingRights.whiteQueenside
        else state.castlingRights.blackQueenside

        val enemy = piece.color.opposite()
        if (canKingside &&
            state.pieceAt(Square(row, 5)) == null &&
            state.pieceAt(Square(row, 6)) == null &&
            !isSquareAttacked(state, Square(row, 5), enemy) &&
            !isSquareAttacked(state, Square(row, 6), enemy)
        ) {
            moves.add(ChessMove(from, Square(row, 6), piece, isCastlingKingside = true))
        }

        if (canQueenside &&
            state.pieceAt(Square(row, 3)) == null &&
            state.pieceAt(Square(row, 2)) == null &&
            state.pieceAt(Square(row, 1)) == null &&
            !isSquareAttacked(state, Square(row, 3), enemy) &&
            !isSquareAttacked(state, Square(row, 2), enemy)
        ) {
            moves.add(ChessMove(from, Square(row, 2), piece, isCastlingQueenside = true))
        }
        return moves
    }

    fun isKingInCheck(state: BoardState, kingColor: PieceColor): Boolean {
        val kingSq = findKing(state, kingColor) ?: return false
        return isSquareAttacked(state, kingSq, kingColor.opposite())
    }

    fun findKing(state: BoardState, color: PieceColor): Square? {
        for (r in 0..7) {
            for (c in 0..7) {
                val p = state.board[r][c]
                if (p?.type == PieceType.KING && p.color == color) return Square(r, c)
            }
        }
        return null
    }

    fun isSquareAttacked(state: BoardState, sq: Square, byColor: PieceColor): Boolean {
        val pawnDir = if (byColor == PieceColor.WHITE) 1 else -1
        for (dc in listOf(-1, 1)) {
            val pSq = Square(sq.row + pawnDir, sq.col + dc)
            val p = state.pieceAt(pSq)
            if (p != null && p.color == byColor && p.type == PieceType.PAWN) return true
        }
        for ((dr, dc) in KNIGHT_OFFSETS) {
            val p = state.pieceAt(Square(sq.row + dr, sq.col + dc))
            if (p != null && p.color == byColor && p.type == PieceType.KNIGHT) return true
        }
        for ((dr, dc) in KING_OFFSETS) {
            val p = state.pieceAt(Square(sq.row + dr, sq.col + dc))
            if (p != null && p.color == byColor && p.type == PieceType.KING) return true
        }
        for ((dr, dc) in BISHOP_DIRS) {
            var r = sq.row + dr; var c = sq.col + dc
            while (r in 0..7 && c in 0..7) {
                val p = state.board[r][c]
                if (p != null) {
                    if (p.color == byColor && (p.type == PieceType.BISHOP || p.type == PieceType.QUEEN)) return true
                    break
                }
                r += dr; c += dc
            }
        }
        for ((dr, dc) in ROOK_DIRS) {
            var r = sq.row + dr; var c = sq.col + dc
            while (r in 0..7 && c in 0..7) {
                val p = state.board[r][c]
                if (p != null) {
                    if (p.color == byColor && (p.type == PieceType.ROOK || p.type == PieceType.QUEEN)) return true
                    break
                }
                r += dr; c += dc
            }
        }
        return false
    }

    fun makeMove(state: BoardState, move: ChessMove): BoardState {
        val next = applyRawMove(state, move)
        val nextKey = next.positionKey()
        val updatedHistory = next.positionHistory.toMutableMap()
        val count = (updatedHistory[nextKey] ?: 0) + 1
        updatedHistory[nextKey] = count

        val withHistory = next.copy(positionHistory = updatedHistory)
        val legalResponses = getLegalMoves(withHistory)
        val inCheck = isKingInCheck(withHistory, withHistory.turn)

        val status = when {
            legalResponses.isEmpty() && inCheck ->
                if (withHistory.turn == PieceColor.WHITE) GameStatus.CHECKMATE_BLACK_WINS
                else GameStatus.CHECKMATE_WHITE_WINS
            legalResponses.isEmpty() -> GameStatus.STALEMATE
            withHistory.halfMoveClock >= 100 -> GameStatus.DRAW_FIFTY_MOVE
            count >= 3 -> GameStatus.DRAW_THREEFOLD_REPETITION
            isInsufficientMaterial(withHistory) -> GameStatus.DRAW_INSUFFICIENT_MATERIAL
            inCheck -> GameStatus.CHECK
            else -> GameStatus.IN_PROGRESS
        }
        return withHistory.copy(status = status)
    }

    private fun applyRawMove(state: BoardState, move: ChessMove): BoardState {
        val grid = state.board.map { it.toMutableList() }
        val movingPiece = move.promotion?.let { ChessPiece(it, move.piece.color) } ?: move.piece
        grid[move.from.row][move.from.col] = null
        grid[move.to.row][move.to.col] = movingPiece

        if (move.isEnPassant) {
            grid[move.from.row][move.to.col] = null
        }
        if (move.isCastlingKingside) {
            grid[move.from.row][5] = grid[move.from.row][7]
            grid[move.from.row][7] = null
        } else if (move.isCastlingQueenside) {
            grid[move.from.row][3] = grid[move.from.row][0]
            grid[move.from.row][0] = null
        }

        var cr = state.castlingRights
        if (move.piece.type == PieceType.KING) {
            cr = if (move.piece.color == PieceColor.WHITE)
                cr.copy(whiteKingside = false, whiteQueenside = false)
            else cr.copy(blackKingside = false, blackQueenside = false)
        }
        if (move.from == Square(7, 0) || move.to == Square(7, 0)) cr = cr.copy(whiteQueenside = false)
        if (move.from == Square(7, 7) || move.to == Square(7, 7)) cr = cr.copy(whiteKingside = false)
        if (move.from == Square(0, 0) || move.to == Square(0, 0)) cr = cr.copy(blackQueenside = false)
        if (move.from == Square(0, 7) || move.to == Square(0, 7)) cr = cr.copy(blackKingside = false)

        val newEp = if (move.piece.type == PieceType.PAWN && abs(move.to.row - move.from.row) == 2) {
            Square((move.from.row + move.to.row) / 2, move.from.col)
        } else null

        val resetClock = move.piece.type == PieceType.PAWN || move.capturedPiece != null
        return state.copy(
            board = grid,
            turn = state.turn.opposite(),
            castlingRights = cr,
            enPassantTarget = newEp,
            halfMoveClock = if (resetClock) 0 else state.halfMoveClock + 1,
            fullMoveNumber = if (state.turn == PieceColor.BLACK) state.fullMoveNumber + 1 else state.fullMoveNumber,
            moveHistory = state.moveHistory + move
        )
    }

    private fun isInsufficientMaterial(state: BoardState): Boolean {
        val pieces = state.board.flatten().filterNotNull()
        if (pieces.size == 2) return true
        if (pieces.size == 3 && pieces.any { it.type == PieceType.BISHOP || it.type == PieceType.KNIGHT }) return true
        return false
    }

    private val KNIGHT_OFFSETS = listOf(-2 to -1, -2 to 1, -1 to -2, -1 to 2, 1 to -2, 1 to 2, 2 to -1, 2 to 1)
    private val KING_OFFSETS = listOf(-1 to -1, -1 to 0, -1 to 1, 0 to -1, 0 to 1, 1 to -1, 1 to 0, 1 to 1)
    private val BISHOP_DIRS = listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1)
    private val ROOK_DIRS = listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)
}
