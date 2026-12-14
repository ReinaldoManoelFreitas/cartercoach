package com.cartercoach.tv.domain

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Trilhas de progressão. O [chave] é o nome usado no JSON trocado com o Claude e no banco,
 * por isso ficou igual; o [rotulo] é o que aparece na tela.
 */
enum class Trilha(val chave: String, val rotulo: String) {
    EMPURRAR("empurrar", "Braços e socos"),
    PUXAR("puxar", "Ombros e costas"),
    PERNAS("pernas", "Pernas"),
    CORE("core", "Abdômen"),
    HABILIDADES("habilidades", "Cardio e coordenação");

    companion object {
        fun porChave(chave: String): Trilha? = entries.firstOrNull { it.chave == chave }
    }
}

enum class Impacto { BAIXO, MEDIO, ALTO }

/** Como o exercício é medido. [chave] é o valor usado no JSON. */
enum class Medida(val chave: String) {
    REPETICOES("repeticoes"),
    SEGUNDOS("segundos");

    companion object {
        fun porChave(chave: String): Medida? = entries.firstOrNull { it.chave == chave }
    }
}

enum class Equipamento(val rotulo: String) {
    BARRA("Barra fixa"),
    PARALELAS("Paralelas"),
    ELASTICO("Elástico"),
}

const val NIVEL_MIN = 0
const val NIVEL_MAX = 5

/** IMC acima do qual saltos, burpees, pliometria e alto impacto ficam proibidos. */
const val IMC_LIMITE_IMPACTO = 35.0

data class Exercicio(
    val id: String,
    val nome: String,
    val trilha: Trilha,
    val nivel: Int,
    val medida: Medida,
    val impacto: Impacto,
    /** Equipamentos necessários (vazio = só corpo, parede, cadeira ou mesa firme). Basta ter UM da lista. */
    val equipamentos: Set<Equipamento> = emptySet(),
    val descricao: String,
    val regressaoId: String? = null,
    val progressaoId: String? = null,
    /** true para o exercício que representa o nível na trilha; false para acessórios. */
    val principal: Boolean = true,
    val seriesPadrao: Int = 2,
    val alvoPadrao: Int = 8,
    val descansoPadrao: Int = 60,
)

data class Perfil(
    val alturaCm: Int,
    val pesoKg: Double,
    val idade: Int,
    val lesoes: String,
    val equipamentos: Set<Equipamento>,
    val diasPorSemana: Int,
    val minutosPorSessao: Int,
) {
    val imc: Double
        get() {
            val m = alturaCm / 100.0
            return pesoKg / (m * m)
        }

    val altoImpactoProibido: Boolean get() = imc > IMC_LIMITE_IMPACTO
}

// ---------- Estruturas do JSON (mesmo formato da resposta do Claude) ----------

@Serializable
data class Plano(val semanas: List<Semana>)

@Serializable
data class Semana(val numero: Int, val sessoes: List<Sessao>)

@Serializable
data class Sessao(val nome: String, val exercicios: List<ItemTreino>)

@Serializable
data class ItemTreino(
    @SerialName("exercicio_id") val exercicioId: String,
    val series: Int,
    /** Repetições ou segundos por série, conforme [medida]. */
    val alvo: Int,
    val medida: String,
    @SerialName("descanso_segundos") val descansoSegundos: Int,
    val observacao: String,
)

@Serializable
data class Analise(
    val postura: String,
    @SerialName("composicao_corporal") val composicaoCorporal: String,
    val mobilidade: String,
    @SerialName("pontos_de_atencao") val pontosDeAtencao: List<String>,
    @SerialName("nivel_estimado") val nivelEstimado: String,
    val limitacoes: List<String>,
)

@Serializable
data class NiveisTrilha(
    val empurrar: Int,
    val puxar: Int,
    val pernas: Int,
    val core: Int,
    val habilidades: Int,
) {
    fun comoMapa(): Map<Trilha, Int> = mapOf(
        Trilha.EMPURRAR to empurrar,
        Trilha.PUXAR to puxar,
        Trilha.PERNAS to pernas,
        Trilha.CORE to core,
        Trilha.HABILIDADES to habilidades,
    )

    fun limitados(): NiveisTrilha = NiveisTrilha(
        empurrar.coerceIn(NIVEL_MIN, NIVEL_MAX),
        puxar.coerceIn(NIVEL_MIN, NIVEL_MAX),
        pernas.coerceIn(NIVEL_MIN, NIVEL_MAX),
        core.coerceIn(NIVEL_MIN, NIVEL_MAX),
        habilidades.coerceIn(NIVEL_MIN, NIVEL_MAX),
    )

    companion object {
        val INICIAL = NiveisTrilha(0, 0, 0, 0, 0)

        fun deMapa(m: Map<Trilha, Int>) = NiveisTrilha(
            m[Trilha.EMPURRAR] ?: 0,
            m[Trilha.PUXAR] ?: 0,
            m[Trilha.PERNAS] ?: 0,
            m[Trilha.CORE] ?: 0,
            m[Trilha.HABILIDADES] ?: 0,
        )
    }
}

@Serializable
data class RespostaCoach(
    val analise: Analise,
    @SerialName("nivel_por_trilha") val nivelPorTrilha: NiveisTrilha,
    val plano: Plano,
    val alertas: List<String>,
)
