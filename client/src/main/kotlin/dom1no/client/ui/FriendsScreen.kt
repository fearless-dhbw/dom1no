package dom1no.client.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dom1no.client.social.FriendsUiState
import dom1no.client.social.PlayerRowState
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text

/**
 * Compose view contract for DUC-02. Platform-specific widgets are intentionally abstracted at this stage.
 */
@Composable
fun FriendsScreen(
    uiState: FriendsUiState,
    onQueryChanged: (String) -> Unit,
    onSearch: () -> Unit,
    onSendFriendRequest: (PlayerRowState) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Friends", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                modifier = Modifier.weight(1f),
                value = uiState.query,
                onValueChange = onQueryChanged,
                singleLine = true,
                label = { Text("Search username") },
            )
            Button(onClick = onSearch, enabled = !uiState.isLoading) {
                Text("Search")
            }
        }

        if (uiState.isLoading) {
            CircularProgressIndicator()
        }

        uiState.feedback?.let {
            Text(text = it, style = MaterialTheme.typography.bodyMedium)
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(uiState.players) { row ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text(row.player.username, style = MaterialTheme.typography.titleMedium)
                            Text(row.player.playerId, style = MaterialTheme.typography.bodySmall)
                        }
                        Button(onClick = { onSendFriendRequest(row) }, enabled = row.actionEnabled && !uiState.isLoading) {
                            Text(row.actionLabel)
                        }
                    }
                }
            }
        }
    }
}
