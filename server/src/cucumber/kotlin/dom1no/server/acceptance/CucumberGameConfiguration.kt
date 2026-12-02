package dom1no.server.acceptance

import dom1no.server.gameplay.MatchWebSocketHandler
import dom1no.server.websocket.MatchWebSocketEndpoint
import dom1no.shared.codec.ProtobufCodec
import dom1no.shared.gameplay.MatchServerMessage
import io.cucumber.spring.CucumberContextConfiguration
import kotlinx.coroutines.CompletableDeferred
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import org.springframework.context.annotation.Primary
import org.springframework.web.socket.*
import org.springframework.web.socket.handler.WebSocketSessionDecorator
import java.util.concurrent.atomic.AtomicInteger

@CucumberContextConfiguration
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = [
    "spring.datasource.url=jdbc:h2:mem:duc01;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.flyway.enabled=false",
    "spring.jpa.hibernate.ddl-auto=create-drop",
])
@Import(MatchWireFaultConfiguration::class)
class CucumberGameConfiguration

/** Network fault controls only: all authentication, decoding, rules and projections stay real. */
class MatchWireFaults {
    val commandsReceived = AtomicInteger()
    @Volatile var dropNextReply = false
    @Volatile var droppedConnection: WebSocketSession? = null
    var dropped = CompletableDeferred<MatchServerMessage>()

    fun reset() {
        commandsReceived.set(0)
        dropNextReply = false
        droppedConnection = null
        dropped = CompletableDeferred()
    }
}

@TestConfiguration(proxyBeanMethods = false)
class MatchWireFaultConfiguration {
    @Bean fun matchWireFaults() = MatchWireFaults()

    @Bean
    @Primary
    fun faultControlledEndpoint(handler: MatchWebSocketHandler, faults: MatchWireFaults): MatchWebSocketEndpoint =
        object : MatchWebSocketEndpoint {
            override fun afterConnectionEstablished(session: WebSocketSession) {
                handler.afterConnectionEstablished(object : WebSocketSessionDecorator(session) {
                    override fun sendMessage(message: WebSocketMessage<*>) {
                        if (message is BinaryMessage && faults.dropNextReply) {
                            faults.dropNextReply = false
                            val bytes = ByteArray(message.payload.remaining())
                            message.payload.get(bytes)
                            // Drop the genuine response before any bytes reach the client.
                            faults.droppedConnection = this
                            faults.dropped.complete(ProtobufCodec.decode<MatchServerMessage>(bytes))
                        } else super.sendMessage(message)
                    }
                })
            }
            override fun handleMessage(session: WebSocketSession, message: WebSocketMessage<*>) {
                faults.commandsReceived.incrementAndGet()
                handler.handleMessage(session, message)
            }
            override fun handleTransportError(session: WebSocketSession, exception: Throwable) =
                handler.handleTransportError(session, exception)
            override fun afterConnectionClosed(session: WebSocketSession, status: CloseStatus) =
                handler.afterConnectionClosed(session, status)
            override fun supportsPartialMessages() = handler.supportsPartialMessages()
        }
}
