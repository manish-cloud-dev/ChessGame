package com.luxury.marblechess.domain

enum class PieceColor {
    WHITE, BLACK;
    fun opposite(): PieceColor = if (this == WHITE) BLACK else WHITE
}

enum class PieceType(val value: Int, val symbol: String) {
    PAWN(100, "P"),
    KNIGHT(320, "N"),
    BISHOP(330, "B"),
    ROOK(500, "R"),
    QUEEN(900, "Q"),
    KING(20000, "K")
}

data class ChessPiece(
    val type: PieceType,
    val color: PieceColor
)

data class Square(val row: Int, val col: Int) {
    fun isValid(): Boolean = row in 0..7 && col in 0..7
    fun toAlgebraic(): String = "${'a' + col}${8 - row}"
}

data class ChessMove(
    val from: Square,
    val to: Square,
    val piece: ChessPiece,
    val capturedPiece: ChessPiece? = null,
    val promotion: PieceType? = null,
    val isEnPassant: Boolean = false,
    val isCastlingKingside: Boolean = false,
    val isCastlingQueenside: Boolean = false
)

enum class GameMode { PVP, PVE }

enum class AiDifficulty(val label: String, val depth: Int, val description: String) {
    BEGINNER("Beginner", 2, "Casual play with occasional blunders"),
    INTERMEDIATE("Intermediate", 3, "Tactical Alpha-Beta search"),
    ADVANCED("Advanced", 4, "Deep positional search with move ordering")
}

enum class GameStatus {
    IN_PROGRESS,
    CHECK,
    CHECKMATE_WHITE_WINS,
    CHECKMATE_BLACK_WINS,
    STALEMATE,
    DRAW_FIFTY_MOVE,
    DRAW_THREEFOLD_REPETITION,
    DRAW_INSUFFICIENT_MATERIAL,
    STOPPED
}

data class CastlingRights(
    val whiteKingside: Boolean = true,
    val whiteQueenside: Boolean = true,
    val blackKingside: Boolean = true,
    val blackQueenside: Boolean = true
)

data class BoardState(
    val board: List<List<ChessPiece?>>,
    val turn: PieceColor = PieceColor.WHITE,
    val castlingRights: CastlingRights = CastlingRights(),
    val enPassantTarget: Square? = null,
    val halfMoveClock: Int = 0,
    val fullMoveNumber: Int = 1,
    val moveHistory: List<ChessMove> = emptyList(),
    val positionHistory: Map<String, Int> = emptyMap(),
    val status: GameStatus = GameStatus.IN_PROGRESS
) {
    fun pieceAt(sq: Square): ChessPiece? =
        if (sq.isValid()) board[sq.row][sq.col] else null

    fun positionKey(): String {
        val sb = StringBuilder()
        for (r in 0..7) {
            for (c in 0..7) {
                val p = board[r][c]
                sb.append(if (p == null) "." else "${p.color.name[0]}${p.type.symbol}")
            }
        }
        sb.append("|${turn.name[0]}|")
        sb.append("${castlingRights.whiteKingside}${castlingRights.whiteQueenside}")
        sb.append("${castlingRights.blackKingside}${castlingRights.blackQueenside}|")
        sb.append(enPassantTarget?.toAlgebraic() ?: "-")
        return sb.toString()
    }
}
