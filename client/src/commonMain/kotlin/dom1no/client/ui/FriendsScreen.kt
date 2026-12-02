package dom1no.client.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dom1no.client.social.FriendsViewModel
import dom1no.client.social.PlayerRowState

@Composable
fun FriendsScreen(viewModel: FriendsViewModel) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(viewModel) {
        viewModel.refreshPendingRequests()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Find players", style = MaterialTheme.typography.titleMedium)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::onQueryChanged,
                label = { Text("Username") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            Button(
                enabled = !state.isLoading,
                onClick = viewModel::search,
            ) {
                Text("Search")
            }
        }

        if (state.isLoading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        val feedback = state.feedback
        if (feedback != null) {
            Text(
                text = feedback,
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        if (state.players.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                state.players.forEach { row ->
                    PlayerSearchResultRow(
                        row = row,
                        isLoading = state.isLoading,
                        onSendRequest = {
                            viewModel.sendFriendRequest(row.player.playerId, row.player.username)
                        },
                        onViewIncoming = viewModel::refreshPendingRequests,
                    )
                }
            }
        }

        HorizontalDivider()

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Pending requests", style = MaterialTheme.typography.titleMedium)
            OutlinedButton(
                enabled = !state.isLoadingRequests,
                onClick = viewModel::refreshPendingRequests,
            ) {
                Text("Refresh")
            }
        }

        if (state.isLoadingRequests) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        val requestsError = state.requestsError
        if (requestsError != null) {
            Text(
                text = requestsError,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        Text(
            text = "Incoming (${state.incomingRequests.size})",
            style = MaterialTheme.typography.titleSmall,
        )
        if (state.incomingRequests.isEmpty()) {
            Text(
                text = "No incoming friend requests.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                state.incomingRequests.forEach { request ->
                    Surface(
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = request.sender.username,
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = "Incoming request (${request.status.name.lowercase()})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        Text(
            text = "Outgoing (${state.outgoingRequests.size})",
            style = MaterialTheme.typography.titleSmall,
        )
        if (state.outgoingRequests.isEmpty()) {
            Text(
                text = "No outgoing friend requests.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                state.outgoingRequests.forEach { request ->
                    Surface(
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = request.recipient.username,
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = "Pending request (${request.status.name.lowercase()})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerSearchResultRow(
    row: PlayerRowState,
    isLoading: Boolean,
    onSendRequest: () -> Unit,
    onViewIncoming: () -> Unit,
) {
    Surface(
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = row.player.username,
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = row.player.playerId,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (row.hasIncomingRequest) {
                OutlinedButton(
                    enabled = row.actionEnabled && !isLoading,
                    onClick = onViewIncoming,
                ) {
                    Text(row.actionLabel)
                }
            } else {
                Button(
                    enabled = row.actionEnabled && !isLoading,
                    onClick = onSendRequest,
                ) {
                    Text(row.actionLabel)
                }
            }
        }
    }
}
