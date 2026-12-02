package dom1no.client

import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import dom1no.client.transport.HttpAuthApiClient
import dom1no.client.ui.Dom1noApp
import dom1no.client.viewmodel.AppViewModel
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.websocket.WebSockets

fun main() = application {
    val serverUrl = System.getenv("DOM1NO_SERVER_URL") ?: "http://localhost:8080"
    val httpClient = remember {
        HttpClient(CIO) {
            install(WebSockets)
        }
    }
    val scope = rememberCoroutineScope()
    val viewModel = remember {
        AppViewModel(
            authClient = HttpAuthApiClient(httpClient = httpClient, baseUrl = serverUrl),
            scope = scope,
        )
    }

    Window(
        onCloseRequest = {
            httpClient.close()
            exitApplication()
        },
        title = "dom1no",
    ) {
        Dom1noApp(viewModel)
    }
}
