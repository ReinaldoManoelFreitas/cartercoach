package com.cartercoach.tv.domain

/**
 * Plano padrão por nível, usado quando não há avaliação ou quando a resposta da IA é inválida.
 * Segue o formato dos vídeos escolhidos: aquecimento com marcha e um circuito em pé, por tempo,
 * com um exercício de cada trilha e extras de pernas, abdômen e cardio. Cada dia da semana
 * usa outra combinação de exercícios do mesmo nível, para variar como nos vídeos.
 */
object PlanoPadrao {

    const val SEMANAS = 4

    /** Ordem do circuito: alterna pernas, braços e abdômen para dar descanso a cada parte. */
    private val ORDEM = listOf(Trilha.PERNAS, Trilha.EMPURRAR, Trilha.CORE, Trilha.PUXAR, Trilha.HABILIDADES)
    private val EXTRAS = listOf(Trilha.PERNAS, Trilha.CORE, Trilha.HABILIDADES)

    fun gerar(niveis: NiveisTrilha, perfil: Perfil): Plano {
        val n = niveis.limitados().comoMapa()
        val dias = perfil.diasPorSemana.coerceIn(1, 6)
        val semanas = (1..SEMANAS).map { numero ->
            Semana(
                numero = numero,
                sessoes = (1..dias).map { dia -> sessao(dia, numero, n, perfil) },
            )
        }
        return Plano(semanas)
    }

    private fun sessao(dia: Int, semana: Int, n: Map<Trilha, Int>, perfil: Perfil): Sessao {
        val itens = mutableListOf<ItemTreino>()

        // Aquecimento: marcha no lugar (sempre baixo impacto), como no começo dos vídeos
        val marcha = Catalogo.porId("marcha_lugar")!!
        itens += item(marcha, 1, if (perfil.imc > 30) 240 else 180, marcha.descansoPadrao, "Aquecimento: comece devagar")

        val usados = mutableSetOf<String>()
        fun escolher(t: Trilha, deslocamento: Int, acima: Int): Exercicio? {
            val nivel = n[t] ?: 0
            // Exercícios do nível anterior até [acima] níveis acima do atual, para variar sem pesar
            val opcoes = Catalogo.opcoes(t, nivel + acima, perfil).filter { it.nivel >= nivel - 1 && it.id !in usados }
            if (opcoes.isEmpty()) return null
            return opcoes[(dia - 1 + deslocamento) % opcoes.size].also { usados += it.id }
        }

        // Semanas 1 e 2: séries do catálogo; semanas 3 e 4: uma série a mais
        val extraSerie = if (semana >= 3) 1 else 0
        for (t in ORDEM) {
            val ex = escolher(t, 0, acima = 0) ?: continue
            itens += item(ex, ex.seriesPadrao + extraSerie, ex.alvoPadrao, ex.descansoPadrao, "")
        }
        // Extras podem ser do nível seguinte (o validador aceita até 1 acima), sempre sem salto se IMC > 35
        for (t in EXTRAS) {
            val ex = escolher(t, 1, acima = 1) ?: continue
            itens += item(ex, ex.seriesPadrao, ex.alvoPadrao, ex.descansoPadrao, "")
        }

        // Corta extras do fim até caber no tempo disponível (mantém aquecimento + 3)
        while (itens.size > 4 && Volume.minutosEstimados(itens) > perfil.minutosPorSessao) {
            itens.removeAt(itens.lastIndex)
        }
        return Sessao(nome = "Treino ${'A' + ((dia - 1) % 3)}", exercicios = itens)
    }

    private fun item(ex: Exercicio, series: Int, alvo: Int, descanso: Int, obs: String) = ItemTreino(
        exercicioId = ex.id,
        series = series,
        alvo = alvo,
        medida = ex.medida.chave,
        descansoSegundos = descanso,
        observacao = obs,
    )
}

object Volume {
    /** Segundos estimados por repetição, usado só para estimar a duração. */
    private const val SEG_POR_REP = 3
    private const val TRANSICAO_SEG = 30

    fun segundosEstimados(item: ItemTreino): Int {
        val execucao = if (item.medida == Medida.SEGUNDOS.chave) item.alvo else item.alvo * SEG_POR_REP
        return item.series * execucao + (item.series - 1).coerceAtLeast(0) * item.descansoSegundos + TRANSICAO_SEG
    }

    fun minutosEstimados(itens: List<ItemTreino>): Int = (itens.sumOf { segundosEstimados(it) } + 59) / 60
}
