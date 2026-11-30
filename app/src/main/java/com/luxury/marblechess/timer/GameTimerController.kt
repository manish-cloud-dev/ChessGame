package com.luxury.marblechess.timer

import com.luxury.marblechess.domain.PieceColor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class TimerState(
    val globalElapsedMs: Long = 0L,
    val whiteThinkMs: Long = 0L,
    val blackThinkMs: Long = 0L,
    val isRunning: Boolean = false,
    val isAnimatingPause: Boolean = false,
    val activeTurn: PieceColor = PieceColor.WHITE
)

class GameTimerController(private val scope: CoroutineScope) {
    private val _timerState = MutableStateFlow(TimerState())
    val timerState: StateFlow<TimerState> = _timerState.asStateFlow()

    private var tickerJob: Job? = null

    fun start(initialTurn: PieceColor = PieceColor.WHITE) {
        _timerState.update {
            it.copy(isRunning = true, isAnimatingPause = false, activeTurn = initialTurn)
        }
        ensureTicker()
    }

    fun switchTurn(nextTurn: PieceColor) {
        _timerState.update { it.copy(activeTurn = nextTurn) }
    }

    fun setAnimationPause(paused: Boolean) {
        _timerState.update { it.copy(isAnimatingPause = paused) }
    }

    fun stop() {
        _timerState.update { it.copy(isRunning = false, isAnimatingPause = false) }
        tickerJob?.cancel()
        tickerJob = null
    }

    fun reset() {
        stop()
        _timerState.value = TimerState()
    }

    private fun ensureTicker() {
        if (tickerJob?.isActive == true) return
        tickerJob = scope.launch {
            var lastTick = System.currentTimeMillis()
            while (isActive) {
                delay(100L)
                val now = System.currentTimeMillis()
                val delta = now - lastTick
                lastTick = now

                val current = _timerState.value
                if (current.isRunning && !current.isAnimatingPause) {
                    _timerState.update { state ->
                        state.copy(
                            globalElapsedMs = state.globalElapsedMs + delta,
                            whiteThinkMs = if (state.activeTurn == PieceColor.WHITE)
                                state.whiteThinkMs + delta else state.whiteThinkMs,
                            blackThinkMs = if (state.activeTurn == PieceColor.BLACK)
                                state.blackThinkMs + delta else state.blackThinkMs
                        )
                    }
                }
            }
        }
    }

    companion object {
        fun formatTime(ms: Long): String {
            val totalSeconds = ms / 1000L
            val hours = totalSeconds / 3600
            val minutes = (totalSeconds % 3600) / 60
            val seconds = totalSeconds % 60
            return if (hours > 0) {
                String.format("%02d:%02d:%02d", hours, minutes, seconds)
            } else {
                String.format("%02d:%02d", minutes, seconds)
            }
        }
    }
}
