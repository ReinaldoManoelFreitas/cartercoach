package com.cartercoach.tv.domain

import com.cartercoach.tv.domain.Impacto.ALTO
import com.cartercoach.tv.domain.Impacto.BAIXO
import com.cartercoach.tv.domain.Impacto.MEDIO
import com.cartercoach.tv.domain.Trilha.CORE
import com.cartercoach.tv.domain.Trilha.EMPURRAR
import com.cartercoach.tv.domain.Trilha.HABILIDADES
import com.cartercoach.tv.domain.Trilha.PERNAS
import com.cartercoach.tv.domain.Trilha.PUXAR

/**
 * Catálogo fechado de exercícios, montado a partir dos quatro vídeos de treino em casa
 * escolhidos pelo usuário (cardio em pé, sem equipamento, por tempo). A IA só pode usar ids daqui.
 * Os de impacto ALTO (saltos) existem para quem tiver IMC até 35; acima disso o validador
 * os recusa e o app usa a versão sem salto indicada em [Exercicio.regressaoId].
 */
object Catalogo {

    /** Tempo de trabalho e descanso por faixa de nível, como nos vídeos (30/30 → 40/20 → 45/15). */
    private fun ex(
        id: String, nome: String, trilha: Trilha, nivel: Int, impacto: Impacto, descricao: String,
        regressaoId: String? = null, progressaoId: String? = null, principal: Boolean = true,
        series: Int? = null, alvo: Int? = null, descanso: Int? = null,
    ) = Exercicio(
        id = id, nome = nome, trilha = trilha, nivel = nivel, medida = Medida.SEGUNDOS, impacto = impacto,
        descricao = descricao, regressaoId = regressaoId, progressaoId = progressaoId, principal = principal,
        seriesPadrao = series ?: if (nivel >= 4) 3 else 2,
        alvoPadrao = alvo ?: when { nivel <= 1 -> 30; nivel <= 3 -> 40; else -> 45 },
        descansoPadrao = descanso ?: when { nivel <= 1 -> 30; nivel <= 3 -> 20; else -> 15 },
    )

    val exercicios: List<Exercicio> = listOf(
        // ---------------- PERNAS ----------------
        ex("marcha_lugar", "Marcha no lugar", PERNAS, 0, BAIXO,
            "Marche sem sair do lugar, levantando os joelhos e balançando os braços. É o aquecimento.",
            principal = false, series = 1, alvo = 180, descanso = 30),
        ex("passo_lateral", "Passo lateral com braços", PERNAS, 0, BAIXO,
            "Passo largo para um lado abrindo os braços, junta os pés e vai para o outro lado.",
            progressaoId = "calcanhar_gluteo"),
        ex("calcanhar_gluteo", "Calcanhar no glúteo (sem salto)", PERNAS, 1, BAIXO,
            "Leve um calcanhar de cada vez em direção ao bumbum, sem pular.",
            regressaoId = "passo_lateral", progressaoId = "agachamento"),
        ex("joelho_alto", "Joelho alto alternado", PERNAS, 1, BAIXO,
            "Suba um joelho de cada vez até perto da altura do quadril, como uma marcha alta.",
            regressaoId = "passo_lateral", progressaoId = "agachamento_sumo"),
        ex("agachamento", "Agachamento", PERNAS, 2, BAIXO,
            "Pés na largura dos ombros, leve o quadril para trás e para baixo e suba.",
            regressaoId = "calcanhar_gluteo", progressaoId = "agachamento_stiff"),
        ex("agachamento_sumo", "Agachamento sumô", PERNAS, 2, BAIXO,
            "Pés bem afastados e virados para fora, desça abrindo os joelhos.",
            regressaoId = "joelho_alto", progressaoId = "passo_atras_bracos"),
        ex("agachamento_stiff", "Agachamento + stiff", PERNAS, 3, BAIXO,
            "Um agachamento e depois uma inclinação à frente com as pernas quase esticadas.",
            regressaoId = "agachamento", progressaoId = "corrida_lugar"),
        ex("passo_atras_bracos", "Passo atrás com braços acima", PERNAS, 3, BAIXO,
            "Passo curto para trás dobrando os joelhos e levando os braços para cima, alternando.",
            regressaoId = "agachamento_sumo", progressaoId = "corrida_lugar"),
        ex("corrida_lugar", "Corrida no lugar", PERNAS, 4, ALTO,
            "Corra sem sair do lugar, aterrissando na ponta dos pés.",
            regressaoId = "joelho_alto", progressaoId = "pulador_calcanhar"),
        ex("pulador_calcanhar", "Pulador + calcanhar no glúteo", PERNAS, 5, ALTO,
            "Pulinhos trocando de pé e levando o calcanhar ao bumbum.",
            regressaoId = "calcanhar_gluteo"),

        // ---------------- BRAÇOS E SOCOS (chave "empurrar") ----------------
        ex("socos_alternados", "Socos alternados", EMPURRAR, 0, BAIXO,
            "Mãos na guarda, soque à frente alternando os braços.",
            progressaoId = "passo_lado_soco"),
        ex("passo_lado_soco", "Passo ao lado + soco", EMPURRAR, 1, BAIXO,
            "Passo para o lado soltando um soco para esse lado, alternando.",
            regressaoId = "socos_alternados", progressaoId = "socos_acima"),
        ex("socos_acima", "Socos para cima", EMPURRAR, 2, BAIXO,
            "Soque para o alto alternando os braços, com a barriga firme.",
            regressaoId = "passo_lado_soco", progressaoId = "deslocamento_soco"),
        ex("deslocamento_soco", "Deslocamento + soco", EMPURRAR, 3, BAIXO,
            "Passinhos para o lado sem cruzar as pernas e um soco a cada parada.",
            regressaoId = "socos_acima", progressaoId = "deslocamento_soco_duplo"),
        ex("deslocamento_soco_duplo", "Deslocamento + soco duplo", EMPURRAR, 4, BAIXO,
            "Passinhos para o lado e dois socos seguidos a cada parada.",
            regressaoId = "deslocamento_soco", progressaoId = "salto_abre_fecha_socos"),
        ex("salto_abre_fecha_socos", "Salto abre/fecha + socos", EMPURRAR, 5, ALTO,
            "Salte abrindo e fechando as pernas enquanto solta socos.",
            regressaoId = "passo_lado_soco"),

        // ---------------- OMBROS E COSTAS (chave "puxar") ----------------
        ex("circulos_bracos", "Círculos com os braços", PUXAR, 0, BAIXO,
            "Braços abertos na altura dos ombros fazendo círculos pequenos.",
            progressaoId = "peck_deck"),
        ex("tapa_frontal", "Tapa frontal (abre e cruza os braços)", PUXAR, 0, BAIXO,
            "Abra os braços para os lados e cruze à frente do corpo, com passadas leves.",
            progressaoId = "peck_deck"),
        ex("peck_deck", "Peck deck (abre e fecha os cotovelos)", PUXAR, 1, BAIXO,
            "Cotovelos na altura dos ombros: junte os antebraços à frente do rosto e abra.",
            regressaoId = "circulos_bracos", progressaoId = "peck_deck_passo_atras"),
        ex("peck_deck_passo_atras", "Elevação lateral peck deck + passo atrás", PUXAR, 2, BAIXO,
            "Passo atrás abrindo os braços para os lados; volte fechando os braços à frente do peito.",
            regressaoId = "peck_deck", progressaoId = "arco_joelhada"),
        ex("arco_joelhada", "Arco + joelhada", PUXAR, 3, BAIXO,
            "Braços para cima e para trás; puxe os braços para baixo enquanto sobe o joelho.",
            regressaoId = "peck_deck_passo_atras", progressaoId = "machado_joelho"),
        ex("machado_joelho", "Machado no joelho alternado", PUXAR, 4, BAIXO,
            "Mãos juntas no alto, desça na diagonal até o joelho do outro lado, que sobe.",
            regressaoId = "arco_joelhada"),

        // ---------------- ABDÔMEN (chave "core") ----------------
        ex("abdominal_em_pe", "Abdominal em pé", CORE, 0, BAIXO,
            "Mãos atrás da cabeça, suba o joelho e curve o tronco ao encontro dele.",
            progressaoId = "cotovelo_cruzado"),
        ex("cotovelo_cruzado", "Cotovelo cruzado", CORE, 1, BAIXO,
            "Mãos atrás da cabeça, leve o cotovelo ao joelho do lado oposto, alternando.",
            regressaoId = "abdominal_em_pe", progressaoId = "tapa_pe_alternado"),
        ex("joelho_cotovelo_lateral", "Joelho no cotovelo lateral", CORE, 1, BAIXO,
            "Suba o joelho pela lateral e desça o cotovelo do mesmo lado ao encontro dele.",
            regressaoId = "abdominal_em_pe", progressaoId = "tapa_entre_pernas"),
        ex("maos_trocadas", "Mãos trocadas (alcance lateral)", CORE, 1, BAIXO,
            "Pernas afastadas, estique um braço por cima da cabeça inclinando o tronco para o lado, alternando.",
            regressaoId = "abdominal_em_pe", progressaoId = "tapa_pe_alternado"),
        ex("tapa_pe_alternado", "Tapa no pé alternado", CORE, 2, BAIXO,
            "Suba o pé à frente do corpo e toque nele com a mão do lado oposto, alternando.",
            regressaoId = "cotovelo_cruzado", progressaoId = "alavanca_tapa_pe"),
        ex("tapa_entre_pernas", "Tapa entre pernas", CORE, 2, BAIXO,
            "Braços para cima; suba o joelho e bata palmas por baixo da coxa.",
            regressaoId = "joelho_cotovelo_lateral", progressaoId = "alavanca_tapa_pe"),
        ex("alavanca_tapa_pe", "Alavanca frontal + tapa no pé", CORE, 3, BAIXO,
            "Mãos juntas no alto; suba a perna à frente e desça as mãos para tocar o pé.",
            regressaoId = "tapa_pe_alternado", progressaoId = "abs_militar"),
        ex("prancha", "Prancha", CORE, 3, BAIXO,
            "Antebraços e pontas dos pés no chão, corpo reto, barriga firme.",
            regressaoId = "tapa_entre_pernas", progressaoId = "abs_militar", series = 2, alvo = 20, descanso = 40),
        ex("abs_militar", "Abdominal militar", CORE, 4, BAIXO,
            "Deitado com os joelhos dobrados, suba o tronco até sentar e desça devagar.",
            regressaoId = "prancha", series = 3, alvo = 30, descanso = 30),
        ex("escalador", "Escalador (mountain climber)", CORE, 4, MEDIO,
            "Em prancha alta, traga os joelhos ao peito alternando.",
            regressaoId = "prancha", series = 3, alvo = 30, descanso = 30),

        // ---------------- CARDIO E COORDENAÇÃO (chave "habilidades") ----------------
        ex("polichinelo_sem_salto", "Polichinelo sem salto", HABILIDADES, 0, BAIXO,
            "Abra uma perna para o lado levando os braços para cima, volte e troque de perna.",
            progressaoId = "joelhada_chute"),
        ex("joelhada_chute", "Joelhada + chute", HABILIDADES, 1, BAIXO,
            "Suba o joelho e depois chute à frente com a mesma perna, alternando.",
            regressaoId = "polichinelo_sem_salto", progressaoId = "deslocamento_joelhada"),
        ex("deslocamento_joelhada", "Deslocamento + joelhada", HABILIDADES, 2, BAIXO,
            "Passinhos para o lado e uma joelhada a cada parada.",
            regressaoId = "joelhada_chute", progressaoId = "deslocamento_tapa_pe"),
        ex("deslocamento_tapa_pe", "Deslocamento + tapa no pé", HABILIDADES, 3, BAIXO,
            "Passinhos para o lado e um toque da mão no pé a cada parada.",
            regressaoId = "deslocamento_joelhada", progressaoId = "salto_abre_fecha"),
        ex("salto_abre_fecha", "Salto abre/fecha", HABILIDADES, 4, ALTO,
            "Pulos abrindo e fechando as pernas, mãos na cintura.",
            regressaoId = "polichinelo_sem_salto", progressaoId = "corrida_lateral"),
        ex("polichinelo", "Polichinelo", HABILIDADES, 4, ALTO,
            "Pulos abrindo e fechando braços e pernas.",
            regressaoId = "polichinelo_sem_salto", progressaoId = "corrida_lateral"),
        ex("simulacao_corda", "Simulação de corda", HABILIDADES, 4, ALTO,
            "Pulinhos girando os punhos como se pulasse corda.",
            regressaoId = "joelho_alto", progressaoId = "corrida_lateral"),
        ex("corrida_lateral", "Corrida lateral", HABILIDADES, 5, ALTO,
            "Passos rápidos e saltados para um lado e para o outro.",
            regressaoId = "deslocamento_joelhada"),
    )

    private val porId: Map<String, Exercicio> = exercicios.associateBy { it.id }

    fun porId(id: String): Exercicio? = porId[id]

    /** Exercício principal que representa o [nivel] na trilha: o de nível mais alto que não passa dele. */
    fun principal(trilha: Trilha, nivel: Int): Exercicio {
        val n = nivel.coerceIn(NIVEL_MIN, NIVEL_MAX)
        return exercicios.filter { it.trilha == trilha && it.principal && it.nivel <= n }.maxBy { it.nivel }
    }

    fun disponivel(ex: Exercicio, perfil: Perfil): Boolean {
        val equipOk = ex.equipamentos.isEmpty() || ex.equipamentos.any { it in perfil.equipamentos }
        val impactoOk = !(perfil.altoImpactoProibido && ex.impacto == ALTO)
        return equipOk && impactoOk
    }

    /**
     * Opções principais da trilha que o perfil pode fazer, do nível mais alto (até [nivel]) para o mais baixo.
     * O nível 0 de cada trilha é sempre de baixo impacto e sem equipamento.
     */
    fun opcoes(trilha: Trilha, nivel: Int, perfil: Perfil): List<Exercicio> {
        val n = nivel.coerceIn(NIVEL_MIN, NIVEL_MAX)
        return exercicios
            .filter { it.trilha == trilha && it.principal && it.nivel <= n && disponivel(it, perfil) }
            .sortedByDescending { it.nivel }
    }

    /** Melhor exercício principal da trilha com nível <= [nivel] que o perfil pode fazer. */
    fun melhorDisponivel(trilha: Trilha, nivel: Int, perfil: Perfil): Exercicio =
        opcoes(trilha, nivel, perfil).firstOrNull() ?: principal(trilha, NIVEL_MIN)

    fun regressao(ex: Exercicio): Exercicio? = ex.regressaoId?.let { porId(it) }
    fun progressao(ex: Exercicio): Exercicio? = ex.progressaoId?.let { porId(it) }
}
