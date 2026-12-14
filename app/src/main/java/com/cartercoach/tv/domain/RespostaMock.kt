package com.cartercoach.tv.domain

/**
 * Resposta de demonstração no formato exato do schema. Usada no modo demonstração
 * (nenhuma chamada paga à API) e nos testes unitários.
 */
object RespostaMock {

    private val sessaoA = """
        {"nome":"Treino A","exercicios":[
          {"exercicio_id":"marcha_lugar","series":1,"alvo":240,"medida":"segundos","descanso_segundos":30,"observacao":"Aquecimento em ritmo de conversa"},
          {"exercicio_id":"passo_lateral","series":2,"alvo":30,"medida":"segundos","descanso_segundos":30,"observacao":""},
          {"exercicio_id":"socos_alternados","series":2,"alvo":30,"medida":"segundos","descanso_segundos":30,"observacao":""},
          {"exercicio_id":"abdominal_em_pe","series":2,"alvo":30,"medida":"segundos","descanso_segundos":30,"observacao":""},
          {"exercicio_id":"circulos_bracos","series":2,"alvo":30,"medida":"segundos","descanso_segundos":30,"observacao":""},
          {"exercicio_id":"polichinelo_sem_salto","series":2,"alvo":30,"medida":"segundos","descanso_segundos":30,"observacao":"Versão sem salto"}
        ]}
    """.trimIndent()

    private val sessaoB = """
        {"nome":"Treino B","exercicios":[
          {"exercicio_id":"marcha_lugar","series":1,"alvo":240,"medida":"segundos","descanso_segundos":30,"observacao":"Aquecimento"},
          {"exercicio_id":"passo_lateral","series":2,"alvo":30,"medida":"segundos","descanso_segundos":30,"observacao":""},
          {"exercicio_id":"socos_alternados","series":2,"alvo":30,"medida":"segundos","descanso_segundos":30,"observacao":""},
          {"exercicio_id":"abdominal_em_pe","series":2,"alvo":30,"medida":"segundos","descanso_segundos":30,"observacao":""},
          {"exercicio_id":"tapa_frontal","series":2,"alvo":30,"medida":"segundos","descanso_segundos":30,"observacao":""},
          {"exercicio_id":"polichinelo_sem_salto","series":2,"alvo":30,"medida":"segundos","descanso_segundos":30,"observacao":""}
        ]}
    """.trimIndent()

    private fun semana(n: Int) = """{"numero":$n,"sessoes":[$sessaoA,$sessaoB]}"""

    val JSON: String = """
        {
          "analise": {
            "postura": "Estimativa visual: leve projeção da cabeça à frente e ombros arredondados; pelve aparentemente em leve anteversão.",
            "composicao_corporal": "Estimativa visual: acúmulo de gordura predominante na região abdominal, compatível com o IMC informado.",
            "mobilidade": "Mobilidade aparente de ombros e quadril reduzida; sem sinais visuais de assimetria importante.",
            "pontos_de_atencao": ["Proteger joelhos e lombar", "Começar pelo circuito em pé, sem saltos", "Aumentar o tempo de trabalho aos poucos"],
            "nivel_estimado": "Iniciante absoluto (nível 0 em todas as trilhas)",
            "limitacoes": ["Nada de saltos ou impacto enquanto o IMC estiver acima de 35", "Evitar exercícios deitado de bruços por longos períodos"]
          },
          "nivel_por_trilha": {"empurrar":0,"puxar":0,"pernas":0,"core":0,"habilidades":0},
          "plano": {"semanas":[${semana(1)},${semana(2)},${semana(3)},${semana(4)}]},
          "alertas": ["Pare o treino se sentir dor no peito, tontura, falta de ar desproporcional ou dor articular aguda.", "Esta análise é uma estimativa visual, não um diagnóstico médico."]
        }
    """.trimIndent()
}
