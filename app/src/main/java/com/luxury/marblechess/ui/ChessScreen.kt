package com.luxury.marblechess.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.luxury.marblechess.domain.*
import com.luxury.marblechess.timer.GameTimerController
import com.luxury.marblechess.viewmodel.ChessViewModel

@Composable
fun ChessScreen(
    viewModel: ChessViewModel,
    onQuitApp: () -> Unit
) {
    val ui by viewModel.uiState.collectAsState()
    val timer by viewModel.timerState.collectAsState()
    var showQuitConfirm by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MarbleColors.ObsidianBg,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "MARBLE CHESS",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MarbleColors.GoldAccent
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MarbleColors.CardSurface
                ) {
                    Text(
                        text = "Match: ${GameTimerController.formatTime(timer.globalElapsedMs)}",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        fontFamily = FontFamily.Monospace,
                        color = MarbleColors.CarraraLight
                    )
                }
                IconButton(onClick = { showQuitConfirm = true }) {
                    Icon(Icons.Default.PowerSettingsNew, contentDescription = "Quit", tint = MarbleColors.GoldAccent)
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Player Clock & Captured Tray (Black)
            PlayerClockCard(
                label = if (ui.gameMode == GameMode.PVE) "Nero CPU (${ui.aiDifficulty.label})" else "Nero Black",
                thinkTimeMs = timer.blackThinkMs,
                isActive = ui.boardState.turn == PieceColor.BLACK && !viewModel.isGameOver(ui.boardState.status),
                isThinking = ui.isCalculatingAi,
                capturedPieces = ui.capturedByBlack
            )

            // 8x8 Luxury Marble Board
            ChessBoardCanvas(
                boardState = ui.boardState,
                selectedSquare = ui.selectedSquare,
                validMoves = ui.validMovesForSelected,
                hintMove = ui.hintMove,
                activeAnimation = ui.activeAnimation,
                flipped = ui.boardFlipped,
                onSquareTapped = viewModel::onSquareTapped
            )

            // Bottom Player Clock & Captured Tray (White)
            PlayerClockCard(
                label = "Carrara White",
                thinkTimeMs = timer.whiteThinkMs,
                isActive = ui.boardState.turn == PieceColor.WHITE && !viewModel.isGameOver(ui.boardState.status),
                isThinking = ui.isCalculatingHint,
                capturedPieces = ui.capturedByWhite
            )

            // Action Control Bar
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                OutlinedButton(
                    onClick = viewModel::undoMove,
                    enabled = ui.boardState.moveHistory.isNotEmpty() && !ui.isCalculatingAi
                ) {
                    Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Undo")
                }

                if (ui.gameMode == GameMode.PVE) {
                    OutlinedButton(
                        onClick = viewModel::requestHint,
                        enabled = !ui.isCalculatingAi && !ui.isCalculatingHint
                    ) {
                        Icon(Icons.Default.Lightbulb, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Hint")
                    }
                } else {
                    OutlinedButton(onClick = viewModel::toggleBoardFlip) {
                        Icon(Icons.Default.ScreenRotation, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Flip")
                    }
                }

                OutlinedButton(onClick = viewModel::stopGame) {
                    Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Stop")
                }

                Button(onClick = viewModel::openSetupDialog) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New")
                }
            }
        }
    }

    if (ui.showSetupDialog) {
        GameSetupDialog(
            initialMode = ui.gameMode,
            initialDifficulty = ui.aiDifficulty,
            initialAutoFlip = ui.autoFlipPvP,
            onDismiss = viewModel::dismissSetupDialog,
            onStartMatch = viewModel::startNewGame
        )
    }

    if (ui.pendingPromotionMoves.isNotEmpty()) {
        PromotionPickerDialog(
            moves = ui.pendingPromotionMoves,
            onSelect = viewModel::onPromotionSelected,
            onDismiss = viewModel::cancelPromotion
        )
    }

    if (viewModel.isGameOver(ui.boardState.status)) {
        GameOverBannerDialog(
            status = ui.boardState.status,
            onRestart = viewModel::restartCurrentGame,
            onNewSetup = viewModel::openSetupDialog,
            onQuitApp = onQuitApp
        )
    }

    if (showQuitConfirm) {
        AlertDialog(
            onDismissRequest = { showQuitConfirm = false },
            title = { Text("Quit MarbleChess?") },
            text = { Text("Your current match progress will end.") },
            confirmButton = { Button(onClick = onQuitApp) { Text("Quit App") } },
            dismissButton = { TextButton(onClick = { showQuitConfirm = false }) { Text("Resume") } }
        )
    }
}

@Composable
private fun PlayerClockCard(
    label: String,
    thinkTimeMs: Long,
    isActive: Boolean,
    isThinking: Boolean,
    capturedPieces: List<ChessPiece>
) {
    val borderColor = if (isActive) MarbleColors.GoldAccent else MarbleColors.CardSurface
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.5.dp, borderColor, RoundedCornerShape(10.dp)),
        shape = RoundedCornerShape(10.dp),
        color = MarbleColors.CardSurface
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isThinking) "$label • Thinking..." else label,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isActive) MarbleColors.GoldAccent else MarbleColors.CarraraLight
                )
                val capturedText = if (capturedPieces.isEmpty()) "No captures"
                else capturedPieces.joinToString(" ") { it.type.symbol }
                Text(
                    text = "Captured: $capturedText",
                    style = MaterialTheme.typography.bodySmall,
                    color = MarbleColors.CarraraVein
                )
            }
            Text(
                text = GameTimerController.formatTime(thinkTimeMs),
                style = MaterialTheme.typography.titleMedium,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = if (isActive) MarbleColors.GoldAccent else MarbleColors.CarraraLight
            )
        }
    }
}
