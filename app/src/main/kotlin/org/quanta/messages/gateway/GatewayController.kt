package org.quanta.messages.gateway

import android.content.Context
import android.util.Log
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.auth.UserPasswordCredential
import io.ktor.server.auth.authenticate
import io.ktor.server.auth.basic
import io.ktor.server.cio.CIO
import io.ktor.server.cio.CIOApplicationEngine
import io.ktor.server.engine.EmbeddedServer
import io.ktor.server.engine.embeddedServer
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.post
import io.ktor.server.routing.routing
import kotlinx.serialization.Serializable
import org.quanta.messages.extensions.config
import org.quanta.messages.helpers.AuditLogger
import org.quanta.messages.helpers.GATEWAY_MIN_PASSWORD_LENGTH
import org.quanta.messages.messaging.sendMessageCompat
import java.security.MessageDigest

@Serializable
data class GatewayMessageRequest(
    val textMessage: GatewayTextMessage? = null,
    val phoneNumbers: List<String> = emptyList(),
)

@Serializable
data class GatewayTextMessage(val text: String = "")

object GatewayController {
    private const val TAG = "QuantaGateway"
    private var server: EmbeddedServer<CIOApplicationEngine, CIOApplicationEngine.Configuration>? = null

    fun applyState(context: Context) {
        stop()
        if (context.config.gatewayEnabled && !context.config.localOnlyMode) {
            start(context.applicationContext)
        }
    }

    /** Returns false if credentials are too weak to safely start the gateway. */
    fun hasSafeCredentials(context: Context): Boolean {
        val username = context.config.gatewayUsername.trim()
        val password = context.config.gatewayPassword
        return username.isNotEmpty() && password.length >= GATEWAY_MIN_PASSWORD_LENGTH
    }

    private fun start(context: Context) {
        if (!hasSafeCredentials(context)) {
            Log.w(TAG, "Gateway not started: username empty or password shorter than $GATEWAY_MIN_PASSWORD_LENGTH")
            context.config.gatewayEnabled = false
            return
        }

        val port = context.config.gatewayPort.coerceIn(1024, 65535)
        val username = context.config.gatewayUsername.trim()
        val password = context.config.gatewayPassword
        val host = if (context.config.gatewayAllowLan) "0.0.0.0" else "127.0.0.1"

        server = embeddedServer(CIO, port = port, host = host) {
            install(ContentNegotiation) { json() }
            install(io.ktor.server.auth.Authentication) {
                basic("gateway") {
                    realm = "Quanta Gateway"
                    validate { credentials: UserPasswordCredential ->
                        if (secureEquals(credentials.name, username) &&
                            secureEquals(credentials.password, password)
                        ) {
                            io.ktor.server.auth.UserIdPrincipal(credentials.name)
                        } else {
                            null
                        }
                    }
                }
            }
            configureGatewayRoutes(context)
        }.start(wait = false)
        AuditLogger.log(
            context,
            "gateway_start host=$host port=$port lan=${context.config.gatewayAllowLan}",
        )
    }

    private fun Application.configureGatewayRoutes(context: Context) {
        routing {
            authenticate("gateway") {
                post("/message") {
                    val body = call.receive<GatewayMessageRequest>()
                    val text = body.textMessage?.text.orEmpty()
                    val numbers = body.phoneNumbers
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .distinct()
                    if (text.isBlank() || numbers.isEmpty() || numbers.size > 50 || text.length > 8000) {
                        call.respond(HttpStatusCode.BadRequest, "Invalid text or phone numbers")
                        return@post
                    }
                    context.sendMessageCompat(text, numbers, null, emptyList())
                    AuditLogger.log(context, "gateway_send count=${numbers.size}")
                    GatewayWebhook.notifyMessageSent(context, numbers, text)
                    call.respond(HttpStatusCode.Accepted, mapOf("status" to "queued"))
                }
            }
        }
    }

    fun stop() {
        server?.stop(1000, 2000)
        server = null
    }

    private fun secureEquals(a: String, b: String): Boolean {
        val aBytes = a.toByteArray(Charsets.UTF_8)
        val bBytes = b.toByteArray(Charsets.UTF_8)
        return MessageDigest.isEqual(aBytes, bBytes)
    }
}
