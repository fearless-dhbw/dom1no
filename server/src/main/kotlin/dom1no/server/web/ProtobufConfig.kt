package dom1no.server.web

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.converter.protobuf.KotlinSerializationProtobufHttpMessageConverter

/** Reads and writes the `:shared` @Serializable contracts as binary Protocol Buffers. */
@Configuration(proxyBeanMethods = false)
class ProtobufConfig {
    @Bean
    fun protobufHttpMessageConverter() = KotlinSerializationProtobufHttpMessageConverter()
}
