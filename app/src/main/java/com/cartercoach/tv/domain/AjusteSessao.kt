package com.cartercoach.tv.domain

/**
 * Ajusta uma sessão do plano aos níveis atuais. O plano foi montado para [niveisDoPlano];
 * quando a regra de progressão sobe ou desce uma trilha, o exercício principal daquela trilha
 * anda o mesmo número de níveis (respeitando equipamento e regra de impacto).
 * Acessórios ficam como estão.
 */
object AjusteSessao {

    fun ajustar(sessao: Sessao, niveisDoPlano: NiveisTrilha, niveisAtuais: NiveisTrilha, perfil: Perfil): Sessao {
        val base = niveisDoPlano.limitados().comoMapa()
        val atual = niveisAtuais.limitados().comoMapa()
        val itens = sessao.exercicios.map { item ->
            val ex = Catalogo.porId(item.exercicioId) ?: return@map item
            if (!ex.principal) return@map item
            val delta = (atual[ex.trilha] ?: 0) - (base[ex.trilha] ?: 0)
            if (delta == 0) return@map item
            val alvo = Catalogo.melhorDisponivel(ex.trilha, ex.nivel + delta, perfil)
            if (alvo.id == ex.id) item
            else item.copy(
                exercicioId = alvo.id,
                alvo = alvo.alvoPadrao,
                medida = alvo.medida.chave,
                descansoSegundos = alvo.descansoPadrao,
                observacao = "Ajustado ao seu nível atual",
            )
        }.filter { item ->
            // Segurança extra: nunca deixa passar alto impacto com IMC > 35
            val ex = Catalogo.porId(item.exercicioId)
            ex != null && Catalogo.disponivel(ex, perfil)
        }
        return sessao.copy(exercicios = itens)
    }

    /** Variação "Mais fácil" para o player. Retorna null se já está na mais fácil. */
    fun maisFacil(item: ItemTreino, perfil: Perfil): ItemTreino? {
        var ex = Catalogo.porId(item.exercicioId)?.let { Catalogo.regressao(it) } ?: return null
        while (!Catalogo.disponivel(ex, perfil)) {
            ex = Catalogo.regressao(ex) ?: return null
        }
        return item.copy(
            exercicioId = ex.id,
            alvo = ex.alvoPadrao,
            medida = ex.medida.chave,
            descansoSegundos = ex.descansoPadrao,
            observacao = "Versão mais fácil",
        )
    }
}
