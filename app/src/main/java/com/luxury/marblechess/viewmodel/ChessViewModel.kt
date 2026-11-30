package com.luxury.marblechess.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.luxury.marblechess.domain.*
import com.luxury.marblechess.timer.GameTimerController
import com.luxury.marblechess.timer.TimerState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AnimationEvent(
    val id: Long = System.nanoTime(),
    val move: ChessMove
)

data class ChessUiState(
    val boardState: BoardState = ChessEngine.createInitialBoard(),
    val gameMode: GameMode = GameMode.PVE,
    val aiDifficulty: AiDifficulty = AiDifficulty.INTERMEDIATE,
    val showSetupDialog: Boolean = true,
    val selectedSquare: Square? = null,
    val validMovesForSelected: List<ChessMove> = emptyList(),
    val pendingPromotionMoves: List<ChessMove> = emptyList(),
    val hintMove: ChessMove? = null,
    val isCalculatingAi: Boolean = false,
    val isCalculatingHint: Boolean = false,
    val autoFlipPvP: Boolean = false,
    val boardFlipped: Boolean = false,
    val activeAnimation: AnimationEvent? = null,
    val capturedByWhite: List<ChessPiece> = emptyList(),
    val capturedByBlack: List<ChessPiece> = emptyList()
)

class ChessViewModel : ViewModel() {

    private val timerController = GameTimerController(viewModelScope)
    val timerState: StateFlow<TimerState> = timerController.timerState

    private val _uiState = MutableStateFlow(ChessUiState())
    val uiState: StateFlow<ChessUiState> = _uiState.asStateFlow()

    private val stateHistory = ArrayDeque<BoardState>()
    private var aiJob: Job? = null

    fun startNewGame(mode: GameMode, difficulty: AiDifficulty, autoFlip: Boolean = false) {
        aiJob?.cancel()
        stateHistory.clear()
        val initial = ChessEngine.createInitialBoard()
        _uiState.value = ChessUiState(
            boardState = initial,
            gameMode = mode,
            aiDifficulty = difficulty,
            showSetupDialog = false,
            autoFlipPvP = autoFlip,
            boardFlipped = false
        )
        timerController.reset()
        timerController.start(PieceColor.WHITE)
    }

    fun openSetupDialog() {
        _uiState.update { it.copy(showSetupDialog = true) }
    }

    fun dismissSetupDialog() {
        _uiState.update { it.copy(showSetupDialog = false) }
    }

    fun stopGame() {
        aiJob?.cancel()
        timerController.stop()
        _uiState.update {
            it.copy(
                boardState = it.boardState.copy(status = GameStatus.STOPPED),
                selectedSquare = null,
                validMovesForSelected = emptyList(),
                isCalculatingAi = false
            )
        }
    }

    fun restartCurrentGame() {
        val current = _uiState.value
        startNewGame(current.gameMode, current.aiDifficulty, current.autoFlipPvP)
    }

    fun toggleBoardFlip() {
        _uiState.update { it.copy(boardFlipped = !it.boardFlipped) }
    }

    fun onSquareTapped(square: Square) {
        val ui = _uiState.value
        val state = ui.boardState
        if (ui.isCalculatingAi || ui.activeAnimation != null) return
        if (isGameOver(state.status)) return
        if (ui.gameMode == GameMode.PVE && state.turn == PieceColor.BLACK) return

        val matchingMoves = ui.validMovesForSelected.filter { it.to == square }
        if (matchingMoves.isNotEmpty()) {
            if (matchingMoves.size > 1 && matchingMoves.first().promotion != null) {
                _uiState.update { it.copy(pendingPromotionMoves = matchingMoves) }
            } else {
                executeMoveWithAnimation(matchingMoves.first())
            }
            return
        }

        val tappedPiece = state.pieceAt(square)
        if (tappedPiece != null && tappedPiece.color == state.turn) {
            val moves = ChessEngine.getLegalMoves(state, square)
            _uiState.update {
                it.copy(
                    selectedSquare = square,
                    validMovesForSelected = moves,
                    hintMove = null
                )
            }
        } else {
            _uiState.update {
                it.copy(selectedSquare = null, validMovesForSelected = emptyList())
            }
        }
    }

    fun onPromotionSelected(move: ChessMove) {
        _uiState.update { it.copy(pendingPromotionMoves = emptyList()) }
        executeMoveWithAnimation(move)
    }

    fun cancelPromotion() {
        _uiState.update { it.copy(pendingPromotionMoves = emptyList()) }
    }

    private fun executeMoveWithAnimation(move: ChessMove) {
        viewModelScope.launch {
            timerController.setAnimationPause(true)
            stateHistory.addLast(_uiState.value.boardState)

            _uiState.update {
                it.copy(
                    selectedSquare = null,
                    validMovesForSelected = emptyList(),
                    hintMove = null,
                    activeAnimation = AnimationEvent(move = move)
                )
            }

            delay(340L) // Smooth 60fps glide & capture burst window

            val updatedBoard = ChessEngine.makeMove(_uiState.value.boardState, move)
            val newCapturedWhite = if (move.capturedPiece?.color == PieceColor.BLACK) {
                _uiState.value.capturedByWhite + move.capturedPiece
            } else _uiState.value.capturedByWhite

            val newCapturedBlack = if (move.capturedPiece?.color == PieceColor.WHITE) {
                _uiState.value.capturedByBlack + move.capturedPiece
            } else _uiState.value.capturedByBlack

            val shouldFlip = _uiState.value.gameMode == GameMode.PVP &&
                    _uiState.value.autoFlipPvP &&
                    updatedBoard.turn == PieceColor.BLACK

            _uiState.update {
                it.copy(
                    boardState = updatedBoard,
                    activeAnimation = null,
                    capturedByWhite = newCapturedWhite,
                    capturedByBlack = newCapturedBlack,
                    boardFlipped = if (_uiState.value.gameMode == GameMode.PVP && _uiState.value.autoFlipPvP)
                        updatedBoard.turn == PieceColor.BLACK else it.boardFlipped
                )
            }

            timerController.setAnimationPause(false)

            if (isGameOver(updatedBoard.status)) {
                timerController.stop()
            } else {
                timerController.switchTurn(updatedBoard.turn)
                if (_uiState.value.gameMode == GameMode.PVE && updatedBoard.turn == PieceColor.BLACK) {
                    triggerAiMove()
                }
            }
        }
    }

    private fun triggerAiMove() {
        aiJob?.cancel()
        aiJob = viewModelScope.launch {
            _uiState.update { it.copy(isCalculatingAi = true) }
            val current = _uiState.value
            val bestMove = ChessAI.findBestMove(current.boardState, current.aiDifficulty)
            _uiState.update { it.copy(isCalculatingAi = false) }
            if (bestMove != null && !isGameOver(_uiState.value.boardState.status)) {
                executeMoveWithAnimation(bestMove)
            }
        }
    }

    fun requestHint() {
        val ui = _uiState.value
        if (ui.isCalculatingAi || ui.isCalculatingHint || isGameOver(ui.boardState.status)) return
        viewModelScope.launch {
            _uiState.update { it.copy(isCalculatingHint = true) }
            val best = ChessAI.calculateHint(ui.boardState)
            _uiState.update { it.copy(isCalculatingHint = false, hintMove = best) }
        }
    }

    fun undoMove() {
        val ui = _uiState.value
        if (ui.isCalculatingAi || ui.activeAnimation != null || stateHistory.isEmpty()) return
        val stepsToPop = if (ui.gameMode == GameMode.PVE && stateHistory.size >= 2) 2 else 1
        var restored = ui.boardState
        repeat(stepsToPop) {
            if (stateHistory.isNotEmpty()) restored = stateHistory.removeLast()
        }
        recalculateCapturedAndRestore(restored)
    }

    private fun recalculateCapturedAndRestore(restored: BoardState) {
        val capWhite = restored.moveHistory.mapNotNull { it.capturedPiece }.filter { it.color == PieceColor.BLACK }
        val capBlack = restored.moveHistory.mapNotNull { it.capturedPiece }.filter { it.color == PieceColor.WHITE }
        _uiState.update {
            it.copy(
                boardState = restored,
                selectedSquare = null,
                validMovesForSelected = emptyList(),
                hintMove = null,
                capturedByWhite = capWhite,
                capturedByBlack = capBlack
            )
        }
        timerController.switchTurn(restored.turn)
        if (!timerState.value.isRunning && !isGameOver(restored.status)) {
            timerController.start(restored.turn)
        }
    }

    fun isGameOver(status: GameStatus): Boolean = when (status) {
        GameStatus.IN_PROGRESS, GameStatus.CHECK -> false
        else -> true
    }
}
