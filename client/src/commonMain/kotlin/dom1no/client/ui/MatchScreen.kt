package dom1no.client.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dom1no.client.viewmodel.MatchViewModel
import dom1no.shared.auth.AuthSession
import dom1no.shared.gameplay.*

internal fun configurationLabel(configuration: MatchConfigurationDto): String = when (configuration) {
    MatchConfigurationDto.TWO_PLAYER_INDIVIDUAL -> "2 players · individual draw"
    MatchConfigurationDto.THREE_PLAYER_INDIVIDUAL -> "3 players · individual draw"
    MatchConfigurationDto.FOUR_PLAYER_PARTNERSHIP -> "4 players · partnership block"
}

internal fun resultText(state: MatchServerMessage.MatchState): String {
    val result = state.result ?: return ""
    val winners = result.outcomes.filterValues { it == ParticipantOutcomeDto.WIN }.keys
    val drawn = result.outcomes.filterValues { it == ParticipantOutcomeDto.DRAW }.keys
    val heading = when {
        drawn.isNotEmpty() -> "Draw"
        state.configuration == MatchConfigurationDto.FOUR_PLAYER_PARTNERSHIP -> {
            val team = state.seats.firstOrNull { it.seatNumber in winners }?.teamNumber
            "Team $team wins"
        }
        else -> "Seat ${winners.joinToString()} wins"
    }
    val reason = if (result.endReason == EndReasonDto.EMPTY_HAND) "empty hand" else "blocked game"
    val totals = if (result.endReason == EndReasonDto.BLOCKED) {
        if (state.configuration == MatchConfigurationDto.FOUR_PLAYER_PARTNERSHIP) {
            state.seats.groupBy { it.teamNumber }.entries.joinToString { (team, seats) ->
                "Team $team: ${seats.sumOf { result.remainingPips[it.seatNumber] ?: 0 }} pips"
            }
        } else result.remainingPips.entries.joinToString { "Seat ${it.key}: ${it.value} pips" }
    } else ""
    return listOf(heading, reason, totals).filter(String::isNotBlank).joinToString(" — ")
}

@Composable
fun MatchScreen(session: AuthSession, viewModel: MatchViewModel) {
    val state by viewModel.uiState.collectAsState()
    var matchId by remember { mutableStateOf("") }
    var configuration by remember { mutableStateOf(MatchConfigurationDto.TWO_PLAYER_INDIVIDUAL) }
    var roster by remember { mutableStateOf(session.player.playerId + "\n") }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SelectionContainer { Text("Your player ID: ${session.player.playerId}") }
        if (!state.connected) {
            Text("Connect to a preconfigured match", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = matchId, onValueChange = { matchId = it }, label = { Text("Match ID") },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(enabled = matchId.isNotBlank() && !state.connecting && !state.creating,
                    onClick = { viewModel.connect(matchId) }) { Text("Connect") }
                if (state.matchId.isNotBlank()) {
                    OutlinedButton(enabled = !state.connecting && !state.creating,
                        onClick = { viewModel.connect(state.matchId) }) { Text("Reconnect") }
                }
            }
            if (state.match == null) {
                Text("Or create an arranged match", style = MaterialTheme.typography.titleMedium)
                Text("Register every player first. Paste their IDs in seat order, including yours. Partners sit in seats 1 & 3 and 2 & 4.")
                MatchConfigurationDto.entries.forEach { option ->
                    FilterChip(
                        selected = configuration == option,
                        onClick = { configuration = option },
                        label = { Text(configurationLabel(option)) },
                        enabled = !state.creating && !state.connecting,
                    )
                }
                OutlinedTextField(
                    value = roster, onValueChange = { roster = it },
                    label = { Text("Player IDs, one per line") }, modifier = Modifier.fillMaxWidth(),
                )
                Button(enabled = !state.creating && !state.connecting,
                    onClick = { viewModel.create(configuration, roster) }) { Text("Create match and connect") }
            }
        } else {
            OutlinedButton(onClick = viewModel::disconnect) { Text("Disconnect") }
        }
        Text("${state.action.name.lowercase().replaceFirstChar { it.uppercase() }}: ${state.feedback}")
        val match = state.match
        if (match != null) {
            SelectionContainer { Text("Match ID: ${match.matchId}") }
            Text(configurationLabel(match.configuration), style = MaterialTheme.typography.titleMedium)
            if (!state.connected) Text("Last confirmed snapshot — it may be out of date.")
            Text("Version ${match.version} · Stock: ${match.boneyardCount} · Consecutive passes: ${match.consecutivePasses}")
            match.seats.forEach { seat ->
                val label = buildString {
                    append("Seat ${seat.seatNumber}")
                    if (seat.seatNumber == match.seatNumber) append(" (you)")
                    seat.teamNumber?.let { append(" · Team $it") }
                    append(" · ${match.handCounts[seat.seatNumber - 1]} tiles")
                    if (match.status == MatchStatusDto.ACTIVE && seat.seatNumber == match.activeSeatNumber) append(" · ACTIVE")
                }
                Text(label)
            }
            Text("Board", style = MaterialTheme.typography.titleMedium)
            Text("Open ends: left ${match.boardTiles.firstOrNull()?.leftPip ?: "—"} · right ${match.boardTiles.lastOrNull()?.rightPip ?: "—"}")
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                match.boardTiles.forEach { tile ->
                    Surface(tonalElevation = 2.dp) { Text("[${tile.leftPip} | ${tile.rightPip}]", Modifier.padding(8.dp)) }
                }
            }
            Text("Your hand — select a tile, then choose an end", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                match.ownHand.forEach { tile ->
                    FilterChip(selected = state.selectedTile == tile, onClick = { viewModel.selectTile(tile) },
                        label = { Text("${tile.lowPip} | ${tile.highPip}") }, enabled = state.canAct)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BoardEndDto.entries.forEach { end ->
                    FilterChip(selected = state.selectedEnd == end, onClick = { viewModel.selectEnd(end) },
                        label = { Text("${end.name.lowercase()} end") }, enabled = state.canAct)
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(enabled = state.canAct && state.selectedTile != null, onClick = viewModel::place) { Text("Place selected tile") }
                OutlinedButton(enabled = state.canAct, onClick = viewModel::draw) { Text("Draw") }
                OutlinedButton(enabled = state.canAct, onClick = viewModel::pass) { Text("Pass") }
            }
            Text("The server validates every action, including whether drawing or passing is allowed.")
            if (match.status == MatchStatusDto.FINISHED) {
                Text(resultText(match), style = MaterialTheme.typography.titleLarge)
                match.result?.outcomes?.forEach { (seat, outcome) ->
                    Text("Seat $seat: ${outcome.name.lowercase()}")
                }
                OutlinedButton(onClick = viewModel::leaveMatch) { Text("Leave finished match") }
            }
        }
    }
}
