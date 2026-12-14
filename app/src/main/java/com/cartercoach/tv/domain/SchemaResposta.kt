package com.cartercoach.tv.domain

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/**
 * JSON Schema da resposta. É enviado ao Claude (saída estruturada) e espelha as classes
 * [RespostaCoach]; o app ainda valida com o parser estrito e o [ValidadorPlano].
 */
object SchemaResposta {

    private fun str() = buildJsonObject { put("type", "string") }
    private fun int() = buildJsonObject { put("type", "integer") }
    private fun arr(items: JsonObject) = buildJsonObject { put("type", "array"); put("items", items) }
    private fun enumStr(vararg v: String) = buildJsonObject {
        put("type", "string")
        put("enum", JsonArray(v.map { JsonPrimitive(it) }))
    }

    private fun obj(vararg props: Pair<String, JsonObject>) = buildJsonObject {
        put("type", "object")
        putJsonObject("properties") { props.forEach { (k, v) -> put(k, v) } }
        putJsonArray("required") { props.forEach { add(JsonPrimitive(it.first)) } }
        put("additionalProperties", false)
    }

    val schema: JsonObject by lazy {
        val item = obj(
            "exercicio_id" to enumStr(*Catalogo.exercicios.map { it.id }.toTypedArray()),
            "series" to int(),
            "alvo" to int(),
            "medida" to enumStr(Medida.REPETICOES.chave, Medida.SEGUNDOS.chave),
            "descanso_segundos" to int(),
            "observacao" to str(),
        )
        val sessao = obj("nome" to str(), "exercicios" to arr(item))
        val semana = obj("numero" to int(), "sessoes" to arr(sessao))
        obj(
            "analise" to obj(
                "postura" to str(),
                "composicao_corporal" to str(),
                "mobilidade" to str(),
                "pontos_de_atencao" to arr(str()),
                "nivel_estimado" to str(),
                "limitacoes" to arr(str()),
            ),
            "nivel_por_trilha" to obj(
                "empurrar" to int(), "puxar" to int(), "pernas" to int(), "core" to int(), "habilidades" to int(),
            ),
            "plano" to obj("semanas" to arr(semana)),
            "alertas" to arr(str()),
        )
    }
}
