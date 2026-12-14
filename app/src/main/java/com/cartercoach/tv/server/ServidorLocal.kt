package com.cartercoach.tv.server

import com.cartercoach.tv.data.Pose
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.cio.CIO
import io.ktor.server.engine.EmbeddedServer
import io.ktor.server.engine.embeddedServer
import io.ktor.server.request.receive
import io.ktor.server.request.receiveText
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.routing
import java.net.Inet4Address
import java.net.NetworkInterface
import java.security.SecureRandom

/**
 * Servidor HTTP embutido (Ktor/CIO) que só roda enquanto a tela de avaliação ou de configurações
 * está aberta. O celular, na mesma rede, abre a página pelo QR code e envia as fotos ou a chave.
 * Cada abertura gera um token novo; sem ele, o servidor recusa tudo.
 */
class ServidorLocal(
    private val aoReceberFoto: (Pose, ByteArray) -> Boolean,
    private val aoReceberChave: (String) -> Unit,
) {
    private var servidor: EmbeddedServer<*, *>? = null

    val token: String = SecureRandom().let { r -> (1..16).joinToString("") { "%02x".format(r.nextInt(256)) } }

    /** Inicia (se ainda não estiver rodando) e devolve o endereço para o QR code, ou null sem rede. */
    fun iniciar(porta: Int = PORTA): String? {
        val ip = ipLocal() ?: return null
        if (servidor == null) {
            servidor = embeddedServer(CIO, port = porta, host = "0.0.0.0") {
                routing {
                    get("/") {
                        if (!tokenOk(call)) return@get call.respondText("Link expirado. Escaneie o QR code da TV de novo.", status = HttpStatusCode.Forbidden)
                        call.respondText(PaginaCelular.html(token), ContentType.Text.Html)
                    }
                    post("/foto/{pose}") {
                        if (!tokenOk(call)) return@post call.respondText("token", status = HttpStatusCode.Forbidden)
                        val pose = Pose.porChave(call.parameters["pose"].orEmpty())
                            ?: return@post call.respondText("pose inválida", status = HttpStatusCode.BadRequest)
                        val bytes = call.receive<ByteArray>()
                        if (bytes.isEmpty() || bytes.size > TAMANHO_MAX) {
                            return@post call.respondText("tamanho inválido", status = HttpStatusCode.PayloadTooLarge)
                        }
                        if (aoReceberFoto(pose, bytes)) call.respondText("ok")
                        else call.respondText("não é uma imagem", status = HttpStatusCode.UnsupportedMediaType)
                    }
                    post("/chave") {
                        if (!tokenOk(call)) return@post call.respondText("token", status = HttpStatusCode.Forbidden)
                        val chave = call.receiveText().trim()
                        if (chave.length !in 20..300 || chave.any { it.isWhitespace() }) {
                            return@post call.respondText("chave inválida", status = HttpStatusCode.BadRequest)
                        }
                        aoReceberChave(chave)
                        call.respondText("ok")
                    }
                }
            }.start(wait = false)
        }
        return "http://$ip:$porta/?t=$token"
    }

    fun parar() {
        servidor?.stop(200, 1000)
        servidor = null
    }

    private fun tokenOk(call: ApplicationCall) = call.request.queryParameters["t"] == token

    companion object {
        const val PORTA = 8080
        const val TAMANHO_MAX = 15 * 1024 * 1024

        fun ipLocal(): String? = runCatching {
            NetworkInterface.getNetworkInterfaces().toList()
                .filter { it.isUp && !it.isLoopback }
                .flatMap { it.inetAddresses.toList() }
                .filterIsInstance<Inet4Address>()
                .firstOrNull { it.isSiteLocalAddress }
                ?.hostAddress
        }.getOrNull()
    }
}
