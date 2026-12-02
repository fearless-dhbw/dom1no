package dom1no.shared.auth

import dom1no.shared.social.PlayerSummary
import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

@Serializable
data class AuthCredentials(
    @ProtoNumber(1) val username: String,
    @ProtoNumber(2) val password: String,
)

@Serializable
data class AuthSession(
    @ProtoNumber(1) val player: PlayerSummary,
    @ProtoNumber(2) val token: String,
)

@Serializable
data class ApiErrorResponse(
    @ProtoNumber(1) val code: String,
    @ProtoNumber(2) val message: String,
)
