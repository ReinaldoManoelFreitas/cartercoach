package com.cartercoach.tv.api

import com.cartercoach.tv.domain.CoachApi
import com.cartercoach.tv.domain.ErroCoachApi
import com.cartercoach.tv.domain.ImagemPose
import com.cartercoach.tv.domain.RespostaMock
import com.cartercoach.tv.domain.SchemaResposta
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.Base64
import java.util.concurrent.TimeUnit

/**
 * Cliente da API Messages do Claude via HTTPS (OkHttp). As imagens vão em base64 e a resposta
 * é pedida como saída estruturada (JSON Schema). Nada além de api.anthropic.com é contatado.
 */
class ClaudeApi(
    private val chave: () -> String?,
    private val modelo: () -> String,
) : CoachApi {

    private val http = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.MINUTES)
        .callTimeout(6, TimeUnit.MINUTES)
        .build()

    override suspend fun gerar(sistema: String, usuario: String, imagens: List<ImagemPose>): String = withContext(Dispatchers.IO) {
        val key = chave()?.takeIf { it.isNotBlank() }
            ?: throw ErroCoachApi("Nenhuma chave da API configurada. Abra Configurações e cadastre a chave.")
        val corpo = montarCorpo(modelo(), sistema, usuario, imagens).toString()

        val req = Request.Builder()
            .url(URL)
            .header("x-api-key", key)
            .header("anthropic-version", VERSAO_API)
            .apply { if (usaFallback(modelo())) header("anthropic-beta", BETA_FALLBACK) }
            .post(corpo.toRequestBody("application/json".toMediaType()))
            .build()

        val (codigo, texto) = try {
            http.newCall(req).execute().use { it.code to it.body.string() }
        } catch (e: IOException) {
            throw ErroCoachApi("Sem conexão com a API do Claude. Verifique a internet da TV e tente de novo.", e)
        }
        if (codigo !in 200..299) throw ErroCoachApi(mensagemDeErro(codigo), null)
        extrairTexto(texto)
    }

    companion object {
        const val URL = "https://api.anthropic.com/v1/messages"
        const val VERSAO_API = "2026-10-21"
        const val BETA_FALLBACK = "server-side-fallback-2026-07-01"
        const val MAX_TOKENS = 16000

        private val json = Json { ignoreUnknownKeys = true }

        /** Modelos que aceitam o fallback automático do servidor em caso de recusa. */
        private val MODELOS_COM_FALLBACK = setOf("claude-sonnet-5-5", "claude-opus-5-5", "claude-opus-5", "claude-fable-5-2", "claude-fable-5-1")

        fun usaFallback(modelo: String) = modelo in MODELOS_COM_FALLBACK

        fun montarCorpo(modelo: String, sistema: String, usuario: String, imagens: List<ImagemPose>): JsonObject = buildJsonObject {
            put("model", modelo)
            put("max_tokens", MAX_TOKENS)
            put("system", sistema)
            if (usaFallback(modelo)) put("fallbacks", "default")
            putJsonObject("output_config") {
                putJsonObject("format") {
                    put("type", "json_schema")
                    put("schema", SchemaResposta.schema)
                }
            }
            putJsonArray("messages") {
                addJsonObject {
                    put("role", "user")
                    putJsonArray("content") {
                        imagens.forEach { img ->
                            addJsonObject {
                                put("type", "text")
                                put("text", "Foto: ${img.pose}")
                            }
                            addJsonObject {
                                put("type", "image")
                                putJsonObject("source") {
                                    put("type", "base64")
                                    put("media_type", "image/jpeg")
                                    put("data", Base64.getEncoder().encodeToString(img.jpeg))
                                }
                            }
                        }
                        addJsonObject {
                            put("type", "text")
                            put("text", usuario)
                        }
                    }
                }
            }
        }

        /** Junta os blocos de texto da resposta. Recusa e corte por limite viram erro amigável. */
        fun extrairTexto(corpo: String): String {
            val raiz = runCatching { json.parseToJsonElement(corpo).jsonObject }.getOrNull()
                ?: throw ErroCoachApi("A API respondeu algo inesperado. Tente de novo.")
            when (raiz["stop_reason"]?.jsonPrimitive?.contentOrNull) {
                "refusal" -> throw ErroCoachApi("A análise foi recusada pelo modelo. Tente com outras fotos.")
                "max_tokens" -> throw ErroCoachApi("A resposta ficou longa demais e foi cortada. Tente de novo.")
            }
            return raiz["content"]?.jsonArray.orEmpty()
                .map { it.jsonObject }
                .filter { it["type"]?.jsonPrimitive?.contentOrNull == "text" }
                .joinToString("") { it["text"]?.jsonPrimitive?.contentOrNull.orEmpty() }
        }

        fun mensagemDeErro(codigo: Int): String = when (codigo) {
            401 -> "Chave da API inválida. Confira a chave em Configurações."
            403 -> "A chave não tem permissão para este modelo. Confira o modelo em Configurações."
            404 -> "Modelo não encontrado. Confira o nome do modelo em Configurações."
            413 -> "As fotos ficaram grandes demais. Envie de novo pelo celular."
            429 -> "Muitas requisições ou limite de uso atingido. Espere alguns minutos."
            in 500..599 -> "O serviço do Claude está instável agora. Tente de novo em alguns minutos."
            else -> "Erro $codigo ao falar com a API do Claude."
        }
    }
}

/** Resposta fixa, sem rede e sem custo. Usada no modo demonstração e no emulador. */
class MockCoachApi : CoachApi {
    override suspend fun gerar(sistema: String, usuario: String, imagens: List<ImagemPose>): String {
        delay(1500) // simula o tempo de resposta para a tela de carregamento aparecer
        return RespostaMock.JSON
    }
}
