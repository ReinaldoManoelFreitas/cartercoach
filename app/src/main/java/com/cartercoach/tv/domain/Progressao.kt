package com.cartercoach.tv.domain

/** Resultado de uma trilha numa sessão de treino concluída. */
data class RegistroTrilha(
    val trilha: Trilha,
    val nivel: Int,
    val seriesAlvo: Int,
    val seriesConcluidas: Int,
    /** Esforço percebido da sessão (1 a 10). */
    val rpe: Int,
    /** Quantas vezes "Mais fácil" foi marcado nesta trilha na sessão. */
    val maisFacil: Int,
)

enum class Decisao { SOBE, DESCE, MANTEM }

/**
 * Regras de progressão:
 * - SOBE quando completa as séries-alvo com RPE <= 7 em 2 sessões seguidas.
 * - DESCE se a última sessão teve RPE >= 9 ou se "Mais fácil" foi marcado 2 vezes
 *   (somando as sessões desde que entrou no nível atual).
 * Descer tem prioridade sobre subir.
 */
object RegraProgressao {
    const val RPE_MAX_PARA_SUBIR = 7
    const val RPE_PARA_DESCER = 9
    const val MAIS_FACIL_PARA_DESCER = 2
    const val SESSOES_SEGUIDAS_PARA_SUBIR = 2

    /**
     * @param historico registros da trilha em ordem cronológica (mais recente por último).
     * Só contam os registros do nível atual: ao mudar de nível o histórico "zera".
     */
    fun decidir(nivelAtual: Int, historico: List<RegistroTrilha>): Decisao {
        val doNivel = historico.takeLastWhile { it.nivel == nivelAtual }
        if (doNivel.isEmpty()) return Decisao.MANTEM

        val ultima = doNivel.last()
        val maisFacilTotal = doNivel.sumOf { it.maisFacil }
        if (ultima.rpe >= RPE_PARA_DESCER || maisFacilTotal >= MAIS_FACIL_PARA_DESCER) {
            return if (nivelAtual > NIVEL_MIN) Decisao.DESCE else Decisao.MANTEM
        }

        val ultimas = doNivel.takeLast(SESSOES_SEGUIDAS_PARA_SUBIR)
        val todasBoas = ultimas.size == SESSOES_SEGUIDAS_PARA_SUBIR && ultimas.all {
            it.seriesConcluidas >= it.seriesAlvo && it.rpe <= RPE_MAX_PARA_SUBIR && it.maisFacil == 0
        }
        if (todasBoas && nivelAtual < NIVEL_MAX) return Decisao.SOBE
        return Decisao.MANTEM
    }

    fun aplicar(nivelAtual: Int, decisao: Decisao): Int = when (decisao) {
        Decisao.SOBE -> (nivelAtual + 1).coerceAtMost(NIVEL_MAX)
        Decisao.DESCE -> (nivelAtual - 1).coerceAtLeast(NIVEL_MIN)
        Decisao.MANTEM -> nivelAtual
    }
}
