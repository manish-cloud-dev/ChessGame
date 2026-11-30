package com.luxury.marblechess.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.luxury.marblechess.domain.*

@Composable
fun GameSetupDialog(
    initialMode: GameMode,
    initialDifficulty: AiDifficulty,
    initialAutoFlip: Boolean,
    onDismiss: () -> Unit,
    onStartMatch: (GameMode, AiDifficulty, Boolean) -> Unit
) {
    var mode by remember { mutableStateOf(initialMode) }
    var difficulty by remember { mutableStateOf(initialDifficulty) }
    var autoFlip by remember { mutableStateOf(initialAutoFlip) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Luxury Marble Match", fontWeight = FontWeight.Bold, color = MarbleColors.GoldAccent) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Select Mode", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = mode == GameMode.PVE,
                        onClick = { mode = GameMode.PVE },
                        label = { Text("Player vs CPU") }
                    )
                    FilterChip(
                        selected = mode == GameMode.PVP,
                        onClick = { mode = GameMode.PVP },
                        label = { Text("2-Player Pass & Play") }
                    )
                }

                if (mode == GameMode.PVE) {
                    Text("CPU Difficulty", style = MaterialTheme.typography.labelLarge)
                    AiDifficulty.entries.forEach { level ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectable(selected = difficulty == level, onClick = { difficulty = level })
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = difficulty == level, onClick = { difficulty = level })
                            Column(modifier = Modifier.padding(start = 8.dp)) {
                                Text(level.label, fontWeight = FontWeight.SemiBold)
                                Text(level.description, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = autoFlip, onCheckedChange = { autoFlip = it })
                        Text("Auto-flip board after each turn")
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onStartMatch(mode, difficulty, autoFlip) }) {
                Text("Start Match")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun PromotionPickerDialog(
    moves: List<ChessMove>,
    onSelect: (ChessMove) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Promote Marble Pawn", color = MarbleColors.GoldAccent) },
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                moves.forEach { move ->
                    val promoType = move.promotion ?: PieceType.QUEEN
                    OutlinedButton(onClick = { onSelect(move) }) {
                        Text(promoType.name.take(1) + promoType.name.drop(1).lowercase())
                    }
                }
            }
        },
        confirmButton = {}
    )
}

@Composable
fun GameOverBannerDialog(
    status: GameStatus,
    onRestart: () -> Unit,
    onNewSetup: () -> Unit,
    onQuitApp: () -> Unit
) {
    val headline = when (status) {
        GameStatus.CHECKMATE_WHITE_WINS -> "Checkmate — Carrara White Wins!"
        GameStatus.CHECKMATE_BLACK_WINS -> "Checkmate — Nero Black Wins!"
        GameStatus.STALEMATE -> "Draw by Stalemate"
        GameStatus.DRAW_FIFTY_MOVE -> "Draw — 50-Move Rule"
        GameStatus.DRAW_THREEFOLD_REPETITION -> "Draw — Threefold Repetition"
        GameStatus.DRAW_INSUFFICIENT_MATERIAL -> "Draw — Insufficient Material"
        GameStatus.STOPPED -> "Match Stopped"
        else -> return
    }

    AlertDialog(
        onDismissRequest = {},
        title = { Text(headline, fontWeight = FontWeight.Bold, color = MarbleColors.GoldAccent) },
        text = { Text("Would you like to restart, configure a new match, or quit?") },
        confirmButton = {
            Button(onClick = onRestart) { Text("Restart") }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onNewSetup) { Text("New Setup") }
                TextButton(onClick = onQuitApp) { Text("Quit") }
            }
        }
    )
}
