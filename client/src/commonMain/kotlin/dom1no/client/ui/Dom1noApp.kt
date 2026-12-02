package dom1no.client.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import dom1no.client.social.FriendsViewModel
import dom1no.client.social.SocialApiClient
import dom1no.client.viewmodel.AppTab
import dom1no.client.viewmodel.AppViewModel
import dom1no.client.viewmodel.MatchViewModel
import dom1no.client.transport.MatchApiClient
import dom1no.client.transport.MatchSocketClient

@Composable
fun Dom1noApp(
    viewModel: AppViewModel,
    matchSocket: MatchSocketClient,
    matchApi: MatchApiClient,
    socialApiFactory: (String) -> SocialApiClient,
) {
    val state by viewModel.uiState.collectAsState()

    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            val session = state.session
            if (session == null) {
                AuthScreen(
                    isSubmitting = state.isSubmitting,
                    errorMessage = state.errorMessage,
                    onLogin = viewModel::login,
                    onRegister = viewModel::register,
                )
            } else {
                val sessionScope = rememberCoroutineScope()
                val matchViewModel = remember(session.token) {
                    MatchViewModel(session, matchSocket, matchApi, sessionScope)
                }
                val friendsViewModel = remember(session.token) {
                    FriendsViewModel(socialApiFactory(session.token), sessionScope)
                }
                DisposableEffect(matchViewModel, friendsViewModel) {
                    onDispose {
                        matchViewModel.disconnect()
                        friendsViewModel.clear()
                    }
                }
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "dom1no — ${session.player.username}",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        OutlinedButton(onClick = viewModel::logout) {
                            Text("Sign out")
                        }
                    }

                    PrimaryTabRow(selectedTabIndex = state.activeTab.ordinal) {
                        Tab(
                            selected = state.activeTab == AppTab.MATCH,
                            onClick = { viewModel.selectTab(AppTab.MATCH) },
                            text = { Text("Match (DUC-01)") },
                        )
                        Tab(
                            selected = state.activeTab == AppTab.FRIENDS,
                            onClick = { viewModel.selectTab(AppTab.FRIENDS) },
                            text = { Text("Friends (DUC-02)") },
                        )
                    }

                    Column(modifier = Modifier.fillMaxSize()) {
                        when (state.activeTab) {
                            AppTab.MATCH -> MatchScreen(session, matchViewModel)
                            AppTab.FRIENDS -> FriendsScreen(friendsViewModel)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthScreen(
    isSubmitting: Boolean,
    errorMessage: String?,
    onLogin: (String, String) -> Unit,
    onRegister: (String, String) -> Unit,
) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("dom1no", style = MaterialTheme.typography.headlineMedium)
            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                label = { Text("Username") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
            )
            if (errorMessage != null) {
                Text(text = errorMessage, color = MaterialTheme.colorScheme.error)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    enabled = !isSubmitting,
                    onClick = { onLogin(username, password) },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Sign in")
                }
                OutlinedButton(
                    enabled = !isSubmitting,
                    onClick = { onRegister(username, password) },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Register")
                }
            }
        }
    }
}
