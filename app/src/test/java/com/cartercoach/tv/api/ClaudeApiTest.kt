package com.cartercoach.tv.api

import com.cartercoach.tv.domain.ErroCoachApi
import com.cartercoach.tv.domain.ImagemPose
import com.cartercoach.tv.domain.RespostaMock
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** Testa a montagem da requisição e a leitura da resposta, sem nenhuma chamada de rede. */
class ClaudeApiTest {

    @Test
    fun `corpo tem modelo, imagens em base64, schema e nenhuma chave`() {
        val corpo = ClaudeApi.montarCorpo(
            "claude-sonnet-5-5", "sistema", "usuario",
            listOf(ImagemPose("frente", byteArrayOf(1, 2, 3))),
        )
        assertEquals("claude-sonnet-5-5", corpo["model"]!!.jsonPrimitive.content)
        assertEquals("json_schema", corpo["output_config"]!!.jsonObject["format"]!!.jsonObject["type"]!!.jsonPrimitive.content)
        val conteudo = corpo["messages"]!!.jsonArray[0].jsonObject["content"]!!.jsonArray
        val img = conteudo.first { it.jsonObject["type"]!!.jsonPrimitive.content == "image" }.jsonObject["source"]!!.jsonObject
        assertEquals("base64", img["type"]!!.jsonPrimitive.content)
        assertEquals("AQID", img["data"]!!.jsonPrimitive.content)
        assertFalse(corpo.toString().contains("sk-ant"))
    }

    @Test
    fun `extrai o texto da resposta`() {
        val resp = buildJsonObject {
            put("stop_reason", "end_turn")
            put("content", buildJsonArray {
                add(buildJsonObject { put("type", "thinking"); put("thinking", "") })
                add(buildJsonObject { put("type", "text"); put("text", JsonPrimitive(RespostaMock.JSON)) })
            })
        }.toString()
        assertEquals(RespostaMock.JSON, ClaudeApi.extrairTexto(resp))
    }

    @Test
    fun `recusa vira erro amigavel`() {
        try {
            ClaudeApi.extrairTexto("""{"stop_reason":"refusal","content":[]}""")
            fail()
        } catch (e: ErroCoachApi) {
            assertTrue(e.mensagemAmigavel.contains("recusada"))
        }
    }

    @Test
    fun `codigos http viram mensagens em portugues`() {
        assertTrue(ClaudeApi.mensagemDeErro(401).contains("Chave"))
        assertTrue(ClaudeApi.mensagemDeErro(429).contains("limite"))
    }
}
