package com.cartercoach.tv.domain

import kotlinx.serialization.json.Json

/** Porta para o modelo de IA. A implementação real usa a API do Claude; os testes usam um falso. */
interface CoachApi {
    suspend fun gerar(sistema: String, usuario: String, imagens: List<ImagemPose>): String
}

class ImagemPose(val pose: String, val jpeg: ByteArray)

/** Erro com mensagem já pronta para mostrar ao usuário. */
class ErroCoachApi(val mensagemAmigavel: String, causa: Throwable? = null) : Exception(mensagemAmigavel, causa)

data class ResultadoAvaliacao(
    val resposta: RespostaCoach,
    val plano: Plano,
    val planoDaIa: Boolean,
    val errosPlano: List<String>,
    val alertas: List<String>,
)

object ProcessadorResposta {

    val json = Json {
        ignoreUnknownKeys = false
        isLenient = false
        explicitNulls = true
    }

    /** Parse estrito. Retorna null se não for exatamente o JSON esperado. */
    fun interpretar(texto: String): RespostaCoach? {
        val limpo = texto.trim()
            .removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
        val resposta = runCatching { json.decodeFromString(RespostaCoach.serializer(), limpo) }.getOrNull()
            ?: return null
        // Campos obrigatórios não podem vir vazios
        val a = resposta.analise
        if (a.postura.isBlank() || a.nivelEstimado.isBlank()) return null
        return resposta
    }

    /** Aplica as regras de segurança: níveis limitados, plano validado ou trocado pelo plano padrão. */
    fun aplicar(resposta: RespostaCoach, perfil: Perfil): ResultadoAvaliacao {
        val niveis = resposta.nivelPorTrilha.limitados()
        val erros = ValidadorPlano.validar(resposta.plano, perfil, niveis)
        val planoOk = erros.isEmpty()
        val plano = if (planoOk) resposta.plano else PlanoPadrao.gerar(niveis, perfil)

        val alertas = buildList {
            addAll(resposta.alertas.filter { it.isNotBlank() })
            if (perfil.altoImpactoProibido) add(Seguranca.REGRA_IMPACTO)
            if (!planoOk) {
                add("O plano sugerido pela IA não passou na validação de segurança e foi trocado pelo plano padrão do seu nível.")
            }
        }.distinct()

        return ResultadoAvaliacao(
            resposta = resposta.copy(nivelPorTrilha = niveis),
            plano = plano,
            planoDaIa = planoOk,
            errosPlano = erros,
            alertas = alertas,
        )
    }
}

sealed interface ResultadoAnalise {
    data class Sucesso(val resultado: ResultadoAvaliacao, val jsonBruto: String) : ResultadoAnalise
    data class Falha(val mensagem: String) : ResultadoAnalise
}

/** Chama a IA, faz o parse e, se falhar, tenta de novo uma única vez. */
class OrquestradorAnalise(private val api: CoachApi) {

    var tentativasFeitas = 0
        private set

    suspend fun analisar(
        perfil: Perfil,
        niveisAtuais: NiveisTrilha,
        historico: String,
        imagens: List<ImagemPose>,
    ): ResultadoAnalise {
        val sistema = PromptCoach.sistema()
        val usuarioBase = PromptCoach.usuario(perfil, niveisAtuais, historico, imagens.map { it.pose })
        tentativasFeitas = 0
        repeat(2) { tentativa ->
            tentativasFeitas++
            val usuario = if (tentativa == 0) usuarioBase else usuarioBase + "\n\n" + PromptCoach.PEDIDO_CORRECAO
            val texto = try {
                api.gerar(sistema, usuario, imagens)
            } catch (e: ErroCoachApi) {
                return ResultadoAnalise.Falha(e.mensagemAmigavel)
            }
            val resposta = ProcessadorResposta.interpretar(texto)
            if (resposta != null) {
                return ResultadoAnalise.Sucesso(ProcessadorResposta.aplicar(resposta, perfil), texto)
            }
        }
        return ResultadoAnalise.Falha(
            "Não foi possível entender a resposta da análise, mesmo depois de tentar de novo. " +
                "Suas fotos continuam salvas na TV. Tente novamente em alguns minutos.",
        )
    }
}
