package dom1no.client

import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.Composable
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import dom1no.client.social.HttpSocialApiClient
import dom1no.client.transport.HttpAuthApiClient
import dom1no.client.transport.HttpMatchApiClient
import dom1no.client.transport.KtorMatchSocketClient
import dom1no.client.ui.Dom1noApp
import dom1no.client.viewmodel.AppViewModel
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.websocket.WebSockets

/** Optional window count makes a local two-, three- or four-player match possible in one JVM. */
fun main(args: Array<String>) = application {
    val serverUrl = System.getenv("DOM1NO_SERVER_URL") ?: "http://localhost:8080"
    val windowCount = args.firstOrNull()?.toIntOrNull()?.coerceIn(1, 4) ?: 1
    repeat(windowCount) { index ->
        key(index) { PlayerWindow(serverUrl, index, ::exitApplication) }
    }
}

@Composable
private fun PlayerWindow(serverUrl: String, index: Int, onClose: () -> Unit) {
    val httpClient = remember {
        HttpClient(CIO) {
            install(WebSockets)
        }
    }
    val scope = rememberCoroutineScope()
    val matchSocket = remember { KtorMatchSocketClient(httpClient, serverUrl) }
    val matchApi = remember { HttpMatchApiClient(httpClient, serverUrl) }
    DisposableEffect(httpClient) { onDispose { httpClient.close() } }
    val viewModel = remember {
        AppViewModel(
            authClient = HttpAuthApiClient(httpClient = httpClient, baseUrl = serverUrl),
            scope = scope,
        )
    }

    Window(
        onCloseRequest = onClose,
        title = "dom1no — Player ${index + 1}",
    ) {
        Dom1noApp(
            viewModel = viewModel,
            matchSocket = matchSocket,
            matchApi = matchApi,
            socialApiFactory = { token -> HttpSocialApiClient(httpClient, serverUrl, token) },
        )
    }
}
