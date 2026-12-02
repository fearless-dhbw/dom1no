package dom1no.client.viewmodel

import dom1no.client.transport.AuthApiClient
import dom1no.client.transport.ClientResult
import dom1no.shared.auth.AuthSession
import dom1no.shared.social.PlayerSummary
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModelTest {

    private class FakeAuthApiClient : AuthApiClient {
        var nextResult: ClientResult<AuthSession> = ClientResult.Success(
            AuthSession(PlayerSummary("p1", "PLAYER1"), "token-1"),
        )
        var loggedOutToken: String? = null

        override suspend fun register(username: String, password: String) = nextResult
        override suspend fun login(username: String, password: String) = nextResult
        override suspend fun logout(token: String) {
            loggedOutToken = token
        }
    }

    @Test
    fun `updates session on login, switches tabs, and clears state on logout`() = runTest {
        val fakeClient = FakeAuthApiClient()
        val viewModel = AppViewModel(fakeClient, this)

        assertNull(viewModel.uiState.value.session)

        viewModel.login("PLAYER1", "secret-pass")
        advanceUntilIdle()

        assertEquals("PLAYER1", viewModel.uiState.value.session?.player?.username)
        assertNull(viewModel.uiState.value.errorMessage)

        viewModel.selectTab(AppTab.FRIENDS)
        assertEquals(AppTab.FRIENDS, viewModel.uiState.value.activeTab)

        viewModel.logout()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.session)
        assertEquals("token-1", fakeClient.loggedOutToken)
    }

    @Test
    fun `surfaces error message when authentication fails`() = runTest {
        val fakeClient = FakeAuthApiClient().apply {
            nextResult = ClientResult.Failure("Invalid username or password.")
        }
        val viewModel = AppViewModel(fakeClient, this)

        viewModel.login("PLAYER1", "wrong")
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.session)
        assertEquals("Invalid username or password.", viewModel.uiState.value.errorMessage)
    }
}
