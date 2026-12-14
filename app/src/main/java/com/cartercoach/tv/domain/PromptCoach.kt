package com.cartercoach.tv.domain

import java.util.Locale

/** Textos de segurança mostrados no app e repetidos no prompt. */
object Seguranca {
    const val AVISO_MEDICO =
        "Antes de começar, procure um médico para uma liberação para atividade física. " +
            "Com IMC acima de 35, isso é ainda mais importante: peça uma avaliação cardiológica e articular."

    val SINAIS_PARA_PARAR = listOf(
        "Dor, aperto ou pressão no peito",
        "Tontura, vista escurecendo ou sensação de desmaio",
        "Falta de ar desproporcional ao esforço",
        "Dor articular aguda (joelho, quadril, ombro, coluna)",
        "Batimentos muito acelerados ou irregulares",
    )

    const val NAO_E_DIAGNOSTICO =
        "A análise das fotos é uma estimativa visual de postura, composição corporal e mobilidade aparente. " +
            "Não é um diagnóstico médico e não substitui avaliação profissional."

    const val REGRA_IMPACTO =
        "Enquanto o IMC estiver acima de 35: NENHUM salto, burpee, pliometria ou exercício de alto impacto."
}

object PromptCoach {

    fun sistema(): String = buildString {
        appendLine("Você é um treinador de calistenia especializado em pessoas com obesidade, começando do zero.")
        appendLine("Você recebe fotos (frente, lateral e costas) e o perfil do aluno, e responde em português do Brasil.")
        appendLine()
        appendLine("RESTRIÇÕES DE SEGURANÇA (obrigatórias):")
        appendLine("1. ${Seguranca.REGRA_IMPACTO}")
        appendLine("2. O treino segue os vídeos de treino em casa escolhidos pelo aluno: circuito em pé, sem equipamento, por tempo. A fase inicial usa só as versões sem salto e de baixa carga articular: marcha no lugar, passo lateral com braços, socos alternados, abdominal em pé, círculos com os braços e polichinelo sem salto.")
        appendLine("3. ${Seguranca.NAO_E_DIAGNOSTICO} Escreva a análise como estimativa visual e nunca nomeie doenças.")
        appendLine("4. Respeite as lesões informadas e o equipamento disponível.")
        appendLine("5. Inclua nos alertas os sinais para parar o treino: ${Seguranca.SINAIS_PARA_PARAR.joinToString("; ")}.")
        appendLine()
        appendLine("TRILHAS: empurrar = braços e socos; puxar = ombros e costas; pernas; core = abdômen; habilidades = cardio e coordenação.")
        appendLine("NÍVEIS: cada trilha vai de 0 (adaptação) a 5 (avançado).")
        appendLine("SESSÃO: comece com marcha_lugar como aquecimento e monte um circuito com exercícios de trilhas diferentes, de 20 a 45 segundos de trabalho e 15 a 30 segundos de descanso, como nos vídeos.")
        appendLine("Prescreva no máximo 1 nível acima do nível estimado da trilha. Séries de 1 a 6, repetições de 1 a 30, tempo de 5 a 1800 segundos, descanso de 15 a 300 segundos.")
        appendLine("Cada semana tem no máximo o número de dias disponíveis do aluno, e cada sessão cabe nos minutos disponíveis.")
        appendLine()
        appendLine("CATÁLOGO PERMITIDO (use somente estes ids; formato: id | nome | trilha | nível | medida | impacto | equipamento):")
        Catalogo.exercicios.forEach { ex ->
            val equip = if (ex.equipamentos.isEmpty()) "nenhum" else ex.equipamentos.joinToString("/") { it.rotulo }
            appendLine("- ${ex.id} | ${ex.nome} | ${ex.trilha.chave} | ${ex.nivel} | ${ex.medida.chave} | ${ex.impacto.name.lowercase()} | $equip")
        }
        appendLine()
        appendLine("FORMATO DA RESPOSTA: apenas um objeto JSON estrito, sem texto antes ou depois, sem markdown, com exatamente estas chaves:")
        appendLine("""{"analise":{"postura":"","composicao_corporal":"","mobilidade":"","pontos_de_atencao":[""],"nivel_estimado":"","limitacoes":[""]},""")
        appendLine(""" "nivel_por_trilha":{"empurrar":0,"puxar":0,"pernas":0,"core":0,"habilidades":0},""")
        appendLine(""" "plano":{"semanas":[{"numero":1,"sessoes":[{"nome":"","exercicios":[{"exercicio_id":"","series":2,"alvo":10,"medida":"repeticoes","descanso_segundos":60,"observacao":""}]}]}]},""")
        appendLine(""" "alertas":[""]}""")
        appendLine("O campo medida deve ser igual à medida do exercício no catálogo. Gere 4 semanas.")
    }

    fun usuario(perfil: Perfil, niveisAtuais: NiveisTrilha, historico: String, poses: List<String>): String = buildString {
        appendLine("PERFIL DO ALUNO")
        appendLine("- Altura: ${perfil.alturaCm} cm")
        appendLine("- Peso: ${fmt(perfil.pesoKg)} kg")
        appendLine("- IMC: ${fmt(perfil.imc)}${if (perfil.altoImpactoProibido) " (acima de 35: alto impacto proibido)" else ""}")
        appendLine("- Idade: ${perfil.idade} anos")
        appendLine("- Lesões ou limitações: ${perfil.lesoes.ifBlank { "nenhuma informada" }}")
        appendLine("- Equipamento: ${if (perfil.equipamentos.isEmpty()) "nenhum" else perfil.equipamentos.joinToString { it.rotulo }}")
        appendLine("- Disponibilidade: ${perfil.diasPorSemana} dias por semana, ${perfil.minutosPorSessao} minutos por sessão")
        appendLine("- Níveis atuais registrados no app: empurrar ${niveisAtuais.empurrar}, puxar ${niveisAtuais.puxar}, pernas ${niveisAtuais.pernas}, core ${niveisAtuais.core}, habilidades ${niveisAtuais.habilidades}")
        appendLine()
        appendLine("HISTÓRICO RECENTE")
        appendLine(historico.ifBlank { "Nenhum treino registrado ainda." })
        appendLine()
        appendLine("As imagens anexadas, na ordem: ${poses.joinToString(", ")}.")
        appendLine("Faça a análise visual, estime o nível de cada trilha e monte o plano seguindo todas as restrições.")
    }

    const val PEDIDO_CORRECAO =
        "ATENÇÃO: a resposta anterior não pôde ser lida como JSON válido no formato pedido. " +
            "Responda novamente apenas com o objeto JSON, sem markdown e sem texto adicional."

    private fun fmt(v: Double) = String.format(Locale.forLanguageTag("pt-BR"), "%.1f", v)
}
