package com.cartercoach.tv.domain

/**
 * Valida o plano devolvido pela IA. A IA monta o plano, mas é esta camada que decide se ele é seguro:
 * exercício existe no catálogo, respeita a regra de impacto, o equipamento disponível,
 * o nível de cada trilha e um volume razoável.
 */
object ValidadorPlano {

    const val SEMANAS_MAX = 12
    const val EXERCICIOS_POR_SESSAO_MAX = 10
    val SERIES = 1..6
    val REPETICOES = 1..30
    val SEGUNDOS = 5..1800
    val DESCANSO = 15..300
    /** A IA pode prescrever no máximo 1 nível acima do nível atual da trilha. */
    const val NIVEL_ACIMA_PERMITIDO = 1

    fun validar(plano: Plano, perfil: Perfil, niveis: NiveisTrilha): List<String> {
        val erros = mutableListOf<String>()
        val mapa = niveis.limitados().comoMapa()

        if (plano.semanas.isEmpty()) erros += "Plano sem semanas"
        if (plano.semanas.size > SEMANAS_MAX) erros += "Plano com mais de $SEMANAS_MAX semanas"

        plano.semanas.forEach { semana ->
            val s = "Semana ${semana.numero}"
            if (semana.sessoes.isEmpty()) erros += "$s sem sessões"
            if (semana.sessoes.size > perfil.diasPorSemana) {
                erros += "$s tem ${semana.sessoes.size} sessões, mais que ${perfil.diasPorSemana} dias disponíveis"
            }
            semana.sessoes.forEach { sessao ->
                val p = "$s / ${sessao.nome}"
                if (sessao.exercicios.isEmpty()) erros += "$p sem exercícios"
                if (sessao.exercicios.size > EXERCICIOS_POR_SESSAO_MAX) erros += "$p com exercícios demais"
                sessao.exercicios.forEach { item -> erros += validarItem(item, perfil, mapa).map { "$p: $it" } }
                val minutos = Volume.minutosEstimados(sessao.exercicios)
                if (minutos > perfil.minutosPorSessao * 5 / 4 + 5) {
                    erros += "$p dura cerca de $minutos min, acima de ${perfil.minutosPorSessao} min"
                }
            }
        }
        return erros
    }

    private fun validarItem(item: ItemTreino, perfil: Perfil, niveis: Map<Trilha, Int>): List<String> {
        val ex = Catalogo.porId(item.exercicioId)
            ?: return listOf("exercício '${item.exercicioId}' não existe no catálogo")
        val erros = mutableListOf<String>()
        if (perfil.altoImpactoProibido && ex.impacto == Impacto.ALTO) {
            erros += "'${ex.id}' é de alto impacto e o IMC está acima de ${IMC_LIMITE_IMPACTO.toInt()}"
        }
        if (!Catalogo.disponivel(ex, perfil) && ex.impacto != Impacto.ALTO) {
            erros += "'${ex.id}' exige equipamento indisponível"
        }
        val nivelTrilha = niveis[ex.trilha] ?: 0
        if (ex.nivel > nivelTrilha + NIVEL_ACIMA_PERMITIDO) {
            erros += "'${ex.id}' (nível ${ex.nivel}) está acima do nível $nivelTrilha da trilha ${ex.trilha.rotulo}"
        }
        if (Medida.porChave(item.medida) != ex.medida) {
            erros += "'${ex.id}' deve ser medido em ${ex.medida.chave}"
        }
        if (item.series !in SERIES) erros += "'${ex.id}' com ${item.series} séries"
        val faixa = if (ex.medida == Medida.SEGUNDOS) SEGUNDOS else REPETICOES
        if (item.alvo !in faixa) erros += "'${ex.id}' com alvo ${item.alvo} fora de $faixa"
        if (item.descansoSegundos !in DESCANSO) erros += "'${ex.id}' com descanso de ${item.descansoSegundos}s"
        return erros
    }
}
