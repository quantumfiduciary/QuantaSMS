package org.quanta.messages.gateway

import android.content.Context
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
import org.quanta.messages.messaging.sendMessageCompat

@Serializable
data class GatewayMessageRequest(
    val textMessage: GatewayTextMessage? = null,
    val phoneNumbers: List<String> = emptyList(),
)

@Serializable
data class GatewayTextMessage(val text: String = "")

object GatewayController {
    private var server: EmbeddedServer<CIOApplicationEngine, CIOApplicationEngine.Configuration>? = null

    fun applyState(context: Context) {
        stop()
        if (context.config.gatewayEnabled && !context.config.localOnlyMode) {
            start(context.applicationContext)
        }
    }

    private fun start(context: Context) {
        val port = context.config.gatewayPort
        val username = context.config.gatewayUsername
        val password = context.config.gatewayPassword

        server = embeddedServer(CIO, port = port) {
            install(ContentNegotiation) { json() }
            install(io.ktor.server.auth.Authentication) {
                basic("gateway") {
                    realm = "Quanta Gateway"
                    validate { credentials: UserPasswordCredential ->
                        if (credentials.name == username && credentials.password == password) {
                            io.ktor.server.auth.UserIdPrincipal(credentials.name)
                        } else {
                            null
                        }
                    }
                }
            }
            configureGatewayRoutes(context)
        }.start(wait = false)
    }

    private fun Application.configureGatewayRoutes(context: Context) {
        routing {
            authenticate("gateway") {
                post("/message") {
                    val body = call.receive<GatewayMessageRequest>()
                    val text = body.textMessage?.text.orEmpty()
                    val numbers = body.phoneNumbers
                    if (text.isBlank() || numbers.isEmpty()) {
                        call.respond(HttpStatusCode.BadRequest, "Missing text or phone numbers")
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
}
