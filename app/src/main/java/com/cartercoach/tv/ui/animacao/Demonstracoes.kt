package com.cartercoach.tv.ui.animacao

/** Objetos do cenário (parede, caixa...), nas mesmas coordenadas do boneco. */
enum class Musculo(val nome: String) {
    ABDOMEN("Abdômen"), OBLIQUOS("Oblíquos"), PEITORAL("Peitoral"), OMBROS("Ombros"),
    BRACOS("Braços"), COSTAS("Costas"), GLUTEOS("Glúteos"), QUADRICEPS("Quadríceps"),
    POSTERIORES("Posteriores"), PANTURRILHAS("Panturrilhas"),
}

sealed interface Objeto {
    /** Bloco cheio: parede, porta, banco, caixa. */
    data class Bloco(val x: Float, val y: Float, val l: Float, val a: Float) : Objeto
    data class Linha(val a: Ponto, val b: Ponto, val espessura: Float = 2.5f) : Objeto
    /** Barra vista de lado (um círculo). */
    data class Barra(val centro: Ponto) : Objeto
    /** Toalha ou elástico preso em [ancora] e seguro pelas mãos. */
    data class Corda(val ancora: Ponto) : Objeto
}

/**
 * Demonstração de um exercício: poses-chave em ciclo, cenário e o passo a passo em texto
 * para quem nunca fez o exercício.
 */
data class Demonstracao(
    val quadros: List<Quadro>,
    val passos: List<String>,
    val atencao: String,
    val objetos: List<Objeto> = emptyList(),
    /** Duração de cada transição (quadro i → i+1, e do último de volta ao primeiro). */
    val msPorTransicao: List<Int>? = null,
    /** true para exercícios de segurar a posição (prancha...). */
    val sustentacao: Boolean = false,
    /** Legenda curta mostrada sobre a animação, como "Visto de frente". */
    val legenda: String? = null,
    val musculos: Set<Musculo> = emptySet(),
) {
    fun tempos(): List<Int> = msPorTransicao ?: List(quadros.size) { if (sustentacao) 1800 else 1500 }
}

// ---------- montagem das poses ----------

/** Vista de lado, olhando para a direita. Membro 1 = lado da câmera. */
private fun lado(quadril: Ponto, mao1: Ponto, mao2: Ponto, pe1: Ponto, pe2: Ponto, tronco: Float = -90f) =
    Quadro(quadril, tronco, mao1 = mao1, pe1 = pe1, mao2 = mao2, pe2 = pe2)

/** Vista de frente. D = lado direito da tela, E = lado esquerdo. */
private fun frente(quadril: Ponto, maoD: Ponto, maoE: Ponto, peD: Ponto, peE: Ponto, tronco: Float = -90f) =
    Quadro(quadril, tronco, mao1 = maoD, pe1 = peD, mao2 = maoE, pe2 = peE, frente = true)

/** Variação mínima de uma pose parada, para mostrar a respiração durante a sustentação. */
private fun respira(q: Quadro, dy: Float = -0.8f) = q.copy(quadril = q.quadril + p(0, dy))

/** Mesma pose com as pernas trocadas (vista de lado: a outra perna faz o movimento). */
private fun trocaPernas(q: Quadro) = q.copy(pe1 = q.pe2, pe2 = q.pe1)
private fun trocaBracos(q: Quadro) = q.copy(mao1 = q.mao2, mao2 = q.mao1)

/** Espelha uma pose de frente da direita para a esquerda (em torno de x = 50). */
private fun espelho(q: Quadro): Quadro {
    fun m(pt: Ponto) = p(100f - pt.x, pt.y)
    return q.copy(
        quadril = m(q.quadril), tronco = 180f - q.tronco, cabeca = 180f - q.cabeca,
        mao1 = m(q.mao2), mao2 = m(q.mao1), pe1 = m(q.pe2), pe2 = m(q.pe1),
    )
}

private const val DE_FRENTE = "Visto de frente"
private fun altoImpacto(semSalto: String) =
    "Exercício de alto impacto: proibido enquanto o IMC estiver acima de 35. A versão sem salto é \"$semSalto\"."

// ---------- poses usadas por mais de um exercício ----------

// De lado
private val EM_PE = Quadro(p(53, 58.5), -90f, mao1 = p(66, 52), pe1 = p(55, 92))
private val AGACHADO = Quadro(p(40, 77), -50f, mao1 = p(76, 56), pe1 = p(55, 92))
private val PES_LADO_1 = p(53, 92)
private val PES_LADO_2 = p(47, 92)
private val EM_PE_MAOS_PEITO = lado(p(50, 58.5), p(56, 44), p(54, 46), PES_LADO_1, PES_LADO_2)
private val EM_PE_MAOS_CIMA = lado(p(50, 58.5), p(52, 11), p(50, 11), PES_LADO_1, PES_LADO_2)
private val EM_PE_MAOS_NUCA = lado(p(50, 58.5), p(45, 26), p(44, 27), PES_LADO_1, PES_LADO_2)

// De frente
private val PES_D = p(54, 92)
private val PES_E = p(46, 92)
private val F_EM_PE = frente(p(50, 58.5), p(57, 57), p(43, 57), PES_D, PES_E)
private val F_GUARDA = frente(p(50, 58.5), p(54, 29), p(46, 29), PES_D, PES_E)
private val F_MAOS_NUCA = frente(p(50, 58.5), p(54, 25), p(46, 25), PES_D, PES_E)

/** De frente, pernas afastadas com o quadril em [x] e as mãos na guarda. */
private fun fGuardaEm(x: Float) = frente(p(x, 60), p(x + 4, 31), p(x - 4, 31), p(x + 10, 92), p(x - 10, 92))
/** De frente, soco para a direita (true) ou para a esquerda, com o quadril em [x]. */
private fun fSocoEm(x: Float, direita: Boolean) =
    if (direita) frente(p(x, 60), p(x + 24, 36), p(x - 4, 31), p(x + 10, 92), p(x - 10, 92))
    else frente(p(x, 60), p(x + 4, 31), p(x - 24, 36), p(x + 10, 92), p(x - 10, 92))
/** Soco cruzado logo depois do soco: o outro braço cruza o corpo para o mesmo lado. */
private fun fSocoCruzadoEm(x: Float, direita: Boolean) =
    if (direita) frente(p(x, 60), p(x + 4, 31), p(x + 18, 38), p(x + 10, 92), p(x - 10, 92))
    else frente(p(x, 60), p(x - 18, 38), p(x - 4, 31), p(x + 10, 92), p(x - 10, 92))

/** Pé esquerdo sobe cruzando à frente e a mão direita toca nele (quadril em [x]). */
private fun fTapaPeEm(x: Float): Quadro = frente(
    p(x, 59), maoD = p(x + 8, 60), maoE = p(x + 3, 26), peD = p(x + 4, 92), peE = p(x + 8, 68), tronco = -75f,
)

object Demonstracoes {

    private val porId: Map<String, Demonstracao> by lazy { mapOf(
        // ================= PERNAS =================
        "marcha_lugar" to Demonstracao(
            quadros = listOf(
                lado(p(50, 58.5), mao1 = p(42, 52), mao2 = p(60, 48), pe1 = p(57, 80), pe2 = p(49, 92)),
                lado(p(50, 58.5), mao1 = p(60, 48), mao2 = p(42, 52), pe1 = p(51, 92), pe2 = p(57, 80)),
            ),
            msPorTransicao = listOf(450, 450),
            passos = listOf(
                "Fique em pé, com a postura reta e o olhar à frente.",
                "Levante um joelho de cada vez, como se andasse sem sair do lugar.",
                "Balance os braços junto: o braço contrário à perna que sobe.",
                "Mantenha um ritmo em que ainda consiga conversar.",
            ),
            atencao = "É o aquecimento de todo treino: comece devagar e acelere aos poucos.",
        ),
        "passo_lateral" to Demonstracao(
            quadros = listOf(
                F_EM_PE,
                frente(p(56, 60), p(80, 36), p(32, 36), p(67, 92), p(47, 92)),
                F_EM_PE,
                frente(p(44, 60), p(68, 36), p(20, 36), p(53, 92), p(33, 92)),
            ),
            msPorTransicao = listOf(650, 650, 650, 650),
            legenda = DE_FRENTE,
            passos = listOf(
                "Em pé, pés juntos e braços soltos ao lado do corpo.",
                "Dê um passo largo para um lado abrindo os braços na altura dos ombros.",
                "Junte o outro pé e baixe os braços.",
                "Repita para o outro lado, num ritmo constante.",
            ),
            atencao = "Passe o peso de uma perna para a outra sem pular.",
        ),
        "calcanhar_gluteo" to Demonstracao(
            quadros = listOf(
                lado(p(50, 58.5), p(57, 42), p(55, 44), pe1 = p(41, 75), pe2 = p(50, 92)),
                lado(p(50, 58.5), p(57, 42), p(55, 44), pe1 = p(50, 92), pe2 = p(41, 75)),
            ),
            msPorTransicao = listOf(450, 450),
            passos = listOf(
                "Em pé, mãos à frente do peito ou na cintura.",
                "Dobre um joelho levando o calcanhar em direção ao bumbum.",
                "Volte o pé ao chão e faça com a outra perna, alternando.",
                "Sem pular: um pé fica sempre no chão.",
            ),
            atencao = "Joelho de apoio levemente dobrado e tronco reto.",
        ),
        "joelho_alto" to run {
            val a = lado(p(50, 58.5), mao1 = p(42, 50), mao2 = p(60, 46), pe1 = p(64, 74), pe2 = p(50, 92))
            Demonstracao(
                quadros = listOf(a, trocaBracos(trocaPernas(a))),
                msPorTransicao = listOf(500, 500),
                passos = listOf(
                    "Em pé, coluna reta.",
                    "Suba um joelho até perto da altura do quadril (ou o mais alto que conseguir).",
                    "Desça e suba o outro, alternando, como uma marcha bem alta.",
                    "Balance os braços junto com as pernas.",
                ),
                atencao = "Um pé sempre no chão. Se faltar ar, diminua a altura do joelho.",
            )
        },
        "agachamento" to Demonstracao(
            quadros = listOf(EM_PE, AGACHADO),
            msPorTransicao = listOf(1100, 1100),
            passos = listOf(
                "Pés na largura dos ombros, pontas levemente para fora.",
                "Leve os braços à frente para equilibrar.",
                "Desça levando o quadril para trás, como se fosse sentar, até onde for confortável.",
                "Suba empurrando o chão com o pé inteiro.",
            ),
            atencao = "Calcanhares sempre no chão e joelhos na direção das pontas dos pés.",
        ),
        "agachamento_sumo" to Demonstracao(
            quadros = listOf(
                frente(p(50, 61), p(53, 44), p(47, 44), p(63, 92), p(37, 92)),
                frente(p(50, 72), p(53, 55), p(47, 55), p(63, 92), p(37, 92)),
            ),
            msPorTransicao = listOf(1200, 1200),
            legenda = DE_FRENTE,
            passos = listOf(
                "Afaste bem os pés, mais que a largura dos ombros, com as pontas viradas para fora.",
                "Junte as mãos à frente do peito.",
                "Desça o quadril reto para baixo, abrindo os joelhos na direção das pontas dos pés.",
                "Suba apertando o bumbum.",
            ),
            atencao = "Joelhos sempre na direção dos pés, nunca para dentro.",
        ),
        "agachamento_stiff" to Demonstracao(
            quadros = listOf(
                EM_PE, AGACHADO, EM_PE,
                Quadro(p(43, 60), -25f, mao1 = p(64, 74), pe1 = p(52, 92)),
            ),
            msPorTransicao = listOf(1000, 1000, 1000, 1000),
            passos = listOf(
                "Faça um agachamento: desça e suba.",
                "Depois, com os joelhos quase esticados, leve o quadril para trás e incline o tronco à frente.",
                "As mãos descem pela frente das pernas; suba contraindo o bumbum.",
                "Alterne: um agachamento, um stiff.",
            ),
            atencao = "No stiff as costas ficam retas: desça só até sentir alongar a parte de trás da coxa.",
        ),
        "passo_atras_bracos" to run {
            val afundo = Quadro(p(47, 68), -88f, mao1 = p(51, 21), pe1 = p(57, 92), mao2 = p(49, 21), pe2 = p(29, 90))
            Demonstracao(
                quadros = listOf(EM_PE_MAOS_PEITO, afundo, EM_PE_MAOS_PEITO, trocaPernas(afundo)),
                msPorTransicao = listOf(800, 800, 800, 800),
                passos = listOf(
                    "Em pé, pés na largura do quadril, mãos à frente do peito.",
                    "Dê um passo curto para trás e dobre os dois joelhos, levando os braços para cima.",
                    "Volte à posição inicial baixando os braços.",
                    "Repita com a outra perna, alternando.",
                ),
                atencao = "Passo curto e controlado. Se precisar, apoie uma mão na parede para equilibrar.",
            )
        },
        "corrida_lugar" to run {
            val a = lado(p(50, 57.5), mao1 = p(42, 50), mao2 = p(60, 44), pe1 = p(63, 73), pe2 = p(49, 91))
            val ar = lado(p(50, 54.5), mao1 = p(52, 52), mao2 = p(52, 52), pe1 = p(56, 82), pe2 = p(45, 84))
            Demonstracao(
                quadros = listOf(a, ar, trocaBracos(trocaPernas(a)), trocaPernas(ar)),
                msPorTransicao = listOf(280, 280, 280, 280),
                passos = listOf(
                    "Corra sem sair do lugar, tirando um pé de cada vez do chão.",
                    "Aterrisse na ponta do pé, com o joelho levemente dobrado.",
                    "Braços dobrados acompanham o movimento.",
                ),
                atencao = altoImpacto("Joelho alto alternado"),
            )
        },
        "pulador_calcanhar" to run {
            val a = lado(p(50, 58.5), mao1 = p(60, 46), mao2 = p(42, 50), pe1 = p(40, 75), pe2 = p(49, 92))
            val ar = lado(p(50, 55), mao1 = p(51, 53), mao2 = p(51, 53), pe1 = p(48, 84), pe2 = p(52, 84))
            Demonstracao(
                quadros = listOf(a, ar, trocaBracos(trocaPernas(a)), ar),
                msPorTransicao = listOf(300, 300, 300, 300),
                passos = listOf(
                    "Dê pulinhos trocando de pé, como se pulasse corda.",
                    "A cada pulo, leve um calcanhar em direção ao bumbum.",
                    "Aterrisse suave, na ponta dos pés.",
                ),
                atencao = altoImpacto("Calcanhar no glúteo (sem salto)"),
            )
        },

        // ================= BRAÇOS E SOCOS =================
        "socos_alternados" to run {
            val a = lado(p(50, 59.5), mao1 = p(74, 36), mao2 = p(57, 32), pe1 = p(57, 92), pe2 = p(43, 92))
            Demonstracao(
                quadros = listOf(a, trocaBracos(a)),
                msPorTransicao = listOf(450, 450),
                passos = listOf(
                    "Em pé, um pé um pouco à frente do outro e joelhos levemente dobrados.",
                    "Mãos fechadas na altura do queixo, como um boxeador.",
                    "Estique um braço à frente num soco e volte; depois o outro, alternando.",
                    "Solte o ar a cada soco.",
                ),
                atencao = "Não trave o cotovelo no fim do soco: estique quase tudo e volte.",
            )
        },
        "passo_lado_soco" to Demonstracao(
            quadros = listOf(
                F_GUARDA,
                frente(p(56, 60), p(80, 36), p(52, 31), p(67, 92), p(47, 92)),
                F_GUARDA,
                frente(p(44, 60), p(48, 31), p(20, 36), p(53, 92), p(33, 92)),
            ),
            msPorTransicao = listOf(600, 600, 600, 600),
            legenda = DE_FRENTE,
            passos = listOf(
                "Em pé, mãos fechadas na altura do queixo.",
                "Dê um passo para o lado e solte um soco para esse mesmo lado.",
                "Volte o braço para a guarda e junte os pés.",
                "Repita para o outro lado, alternando.",
            ),
            atencao = "Gire levemente o tronco no soco, sem forçar a lombar.",
        ),
        "socos_acima" to run {
            val a = frente(p(50, 59.5), p(57, 12), p(46, 30), p(56, 92), p(44, 92))
            Demonstracao(
                quadros = listOf(a, a.copy(mao1 = p(54, 30), mao2 = p(43, 12))),
                msPorTransicao = listOf(450, 450),
                legenda = DE_FRENTE,
                passos = listOf(
                    "Em pé, pés afastados na largura dos ombros.",
                    "Mãos fechadas na altura do queixo.",
                    "Soque para cima, esticando um braço acima da cabeça, e volte.",
                    "Alterne os braços num ritmo constante.",
                ),
                atencao = "Mantenha a barriga firme e não arqueie as costas.",
            )
        },
        "deslocamento_soco" to Demonstracao(
            quadros = listOf(
                fGuardaEm(50f), fSocoEm(58f, true), fGuardaEm(66f), fSocoEm(58f, false),
                fGuardaEm(50f), fSocoEm(42f, false), fGuardaEm(34f), fSocoEm(42f, true),
            ),
            msPorTransicao = List(8) { 420 },
            legenda = DE_FRENTE,
            passos = listOf(
                "Pés afastados, joelhos levemente dobrados e mãos na guarda.",
                "Dê passinhos rápidos para o lado, sem cruzar as pernas.",
                "A cada parada, solte um soco.",
                "Vá alguns passos para um lado e volte para o outro.",
            ),
            atencao = "Sem pular: os pés deslizam rente ao chão.",
        ),
        "deslocamento_soco_duplo" to Demonstracao(
            quadros = listOf(
                fGuardaEm(50f), fSocoEm(58f, true), fSocoCruzadoEm(58f, true), fGuardaEm(66f),
                fSocoEm(58f, false), fSocoCruzadoEm(58f, false), fGuardaEm(50f),
                fSocoEm(42f, false), fSocoCruzadoEm(42f, false), fGuardaEm(34f),
                fSocoEm(42f, true), fSocoCruzadoEm(42f, true),
            ),
            msPorTransicao = List(12) { 350 },
            legenda = DE_FRENTE,
            passos = listOf(
                "Pés afastados, joelhos levemente dobrados e mãos na guarda.",
                "Dê passinhos rápidos para o lado, sem cruzar as pernas.",
                "A cada parada, solte dois socos seguidos: um com cada braço.",
                "Vá alguns passos para um lado e volte para o outro.",
            ),
            atencao = "Sem pular: os pés deslizam rente ao chão. Solte o ar em cada soco.",
        ),
        "salto_abre_fecha_socos" to run {
            val fechado = frente(p(50, 58.5), p(54, 29), p(46, 29), PES_D, PES_E)
            val ar = frente(p(50, 54), p(54, 25), p(46, 25), p(57, 86), p(43, 86))
            val abertoD = frente(p(50, 61), p(74, 37), p(46, 32), p(63, 92), p(37, 92))
            val abertoE = frente(p(50, 61), p(54, 32), p(26, 37), p(63, 92), p(37, 92))
            Demonstracao(
                quadros = listOf(fechado, ar, abertoD, ar, fechado, ar, abertoE, ar),
                msPorTransicao = List(8) { 300 },
                legenda = DE_FRENTE,
                passos = listOf(
                    "Pés juntos e mãos na guarda.",
                    "Salte abrindo as pernas e solte um soco para o lado.",
                    "Salte de novo fechando as pernas e volte a mão para a guarda.",
                    "Alterne o braço a cada abertura.",
                ),
                atencao = altoImpacto("Passo ao lado + soco"),
            )
        },

        // ================= OMBROS E COSTAS =================
        "circulos_bracos" to Demonstracao(
            quadros = listOf(
                frente(p(50, 58.5), p(70, 30.5), p(30, 30.5), PES_D, PES_E),
                frente(p(50, 58.5), p(74, 34.5), p(26, 34.5), PES_D, PES_E),
                frente(p(50, 58.5), p(70, 38.5), p(30, 38.5), PES_D, PES_E),
                frente(p(50, 58.5), p(66, 34.5), p(34, 34.5), PES_D, PES_E),
            ),
            msPorTransicao = List(4) { 280 },
            legenda = DE_FRENTE,
            passos = listOf(
                "Em pé, abra os braços esticados na altura dos ombros.",
                "Faça círculos pequenos com as mãos.",
                "Na metade do tempo, inverta o sentido dos círculos.",
                "Mantenha os ombros longe das orelhas.",
            ),
            atencao = "Se cansar, baixe os braços alguns segundos e volte.",
        ),
        "tapa_frontal" to run {
            val cruzado = frente(p(50, 58.5), p(42, 50), p(58, 50), PES_D, PES_E)
            Demonstracao(
                quadros = listOf(
                    frente(p(53, 59.5), p(76, 44), p(30, 44), p(62, 92), p(47, 92)),
                    cruzado,
                    frente(p(47, 59.5), p(70, 44), p(24, 44), p(53, 92), p(38, 92)),
                    cruzado,
                ),
                msPorTransicao = List(4) { 500 },
                legenda = DE_FRENTE,
                passos = listOf(
                    "Em pé, braços soltos.",
                    "Dê um passo para o lado abrindo bem os braços.",
                    "Volte o pé e cruze os braços à frente do corpo, como um abraço rápido.",
                    "Alterne o lado do passo a cada abertura.",
                ),
                atencao = "Abra o peito ao levar os braços para trás, sem dar trancos.",
            )
        },
        "peck_deck" to Demonstracao(
            quadros = listOf(
                frente(p(50, 58.5), p(63, 22.5), p(37, 22.5), PES_D, PES_E),
                frente(p(50, 58.5), p(52, 22), p(48, 22), PES_D, PES_E),
            ),
            msPorTransicao = listOf(700, 700),
            legenda = DE_FRENTE,
            passos = listOf(
                "Em pé, levante os cotovelos até a altura dos ombros, mãos para cima.",
                "Junte os antebraços na frente do rosto.",
                "Abra os cotovelos para os lados, apertando as costas, como se abrisse uma porta dupla.",
                "Repita no ritmo, sem baixar os cotovelos.",
            ),
            atencao = "Se os ombros cansarem, baixe um pouco os cotovelos.",
        ),
        "peck_deck_passo_atras" to run {
            val fechado = frente(p(50, 58.5), p(53, 40), p(47, 40), PES_D, PES_E)
            Demonstracao(
                quadros = listOf(
                    fechado,
                    frente(p(50, 62), p(73, 36), p(27, 36), p(55, 89), p(45, 92)),
                    fechado,
                    frente(p(50, 62), p(73, 36), p(27, 36), p(55, 92), p(45, 89)),
                ),
                msPorTransicao = List(4) { 750 },
                legenda = DE_FRENTE,
                passos = listOf(
                    "Em pé, braços dobrados à frente do peito.",
                    "Dê um passo para trás com uma perna enquanto abre os braços para os lados, até a altura dos ombros.",
                    "Volte a perna e feche os braços à frente do peito, como se abraçasse uma árvore.",
                    "Alterne as pernas.",
                ),
                atencao = "Os braços sobem só até a altura dos ombros.",
            )
        },
        "arco_joelhada" to run {
            val arco = Quadro(p(50, 58.5), -95f, mao1 = p(46, 12), pe1 = PES_LADO_1, mao2 = p(44, 13), pe2 = PES_LADO_2)
            val joelhada = Quadro(p(50, 58.5), -75f, mao1 = p(62, 58), pe1 = p(64, 74), mao2 = p(60, 58), pe2 = p(49, 92))
            Demonstracao(
                quadros = listOf(arco, joelhada, arco, trocaPernas(joelhada)),
                msPorTransicao = listOf(700, 500, 700, 500),
                passos = listOf(
                    "Em pé, leve os braços esticados para cima e um pouco para trás, abrindo o peito.",
                    "Puxe os braços para baixo com força enquanto sobe um joelho em direção às mãos.",
                    "Volte os braços para cima e o pé ao chão.",
                    "Alterne as pernas.",
                ),
                atencao = "Contraia a barriga ao puxar; não precisa encostar as mãos no joelho.",
            )
        },
        "machado_joelho" to run {
            val cimaD = frente(p(50, 58.5), p(59, 12), p(58, 12), PES_D, PES_E)
            val baixoE = frente(p(50, 59), p(41, 58), p(40, 58), p(54, 92), p(45, 77), tronco = -110f)
            Demonstracao(
                quadros = listOf(cimaD, baixoE, espelho(cimaD), espelho(baixoE)),
                msPorTransicao = listOf(650, 500, 650, 500),
                legenda = DE_FRENTE,
                passos = listOf(
                    "Em pé, junte as mãos acima da cabeça, de um lado.",
                    "Desça as mãos na diagonal, como se cortasse lenha, até o joelho do lado oposto.",
                    "Ao mesmo tempo, suba esse joelho ao encontro das mãos.",
                    "Volte e faça para o outro lado, alternando.",
                ),
                atencao = "Gire o tronco com a barriga firme, sem dar trancos na coluna.",
            )
        },

        // ================= ABDÔMEN =================
        "abdominal_em_pe" to run {
            val curvado = Quadro(p(50, 58.5), -70f, mao1 = p(54, 27), pe1 = p(62, 72), mao2 = p(53, 28), pe2 = p(49, 92))
            Demonstracao(
                quadros = listOf(EM_PE_MAOS_NUCA, curvado, EM_PE_MAOS_NUCA, trocaPernas(curvado)),
                msPorTransicao = List(4) { 600 },
                passos = listOf(
                    "Em pé, mãos atrás da cabeça e cotovelos abertos.",
                    "Suba um joelho e, ao mesmo tempo, curve o tronco à frente, levando o cotovelo em direção a ele.",
                    "Volte à posição em pé.",
                    "Alterne as pernas.",
                ),
                atencao = "Não puxe a cabeça com as mãos: quem faz a força é a barriga.",
            )
        },
        "cotovelo_cruzado" to run {
            val b = frente(p(50, 58.5), p(58, 26), p(51, 26), p(47, 76), PES_E, tronco = -80f)
            Demonstracao(
                quadros = listOf(F_MAOS_NUCA, b, F_MAOS_NUCA, espelho(b)),
                msPorTransicao = List(4) { 600 },
                legenda = DE_FRENTE,
                passos = listOf(
                    "Em pé, mãos atrás da cabeça e cotovelos abertos.",
                    "Suba um joelho cruzando à frente do corpo.",
                    "Gire o tronco e leve o cotovelo do lado oposto em direção a esse joelho.",
                    "Volte e troque de lado, alternando.",
                ),
                atencao = "Gire a partir da cintura e solte o ar ao aproximar cotovelo e joelho.",
            )
        },
        "joelho_cotovelo_lateral" to run {
            val b = frente(p(50, 58.5), p(61, 28), p(54, 26), p(58, 76), PES_E, tronco = -72f)
            Demonstracao(
                quadros = listOf(F_MAOS_NUCA, b, F_MAOS_NUCA, espelho(b)),
                msPorTransicao = List(4) { 600 },
                legenda = DE_FRENTE,
                passos = listOf(
                    "Em pé, pés afastados, mãos atrás da cabeça.",
                    "Suba um joelho pela lateral do corpo.",
                    "Incline o tronco para o mesmo lado, descendo o cotovelo ao encontro do joelho.",
                    "Volte e troque de lado.",
                ),
                atencao = "Movimento curto e controlado: aperte a lateral da barriga.",
            )
        },
        "maos_trocadas" to run {
            val a = frente(p(50, 61), p(38, 14), p(40, 58), p(63, 92), p(37, 92), tronco = -100f)
            Demonstracao(
                quadros = listOf(a, espelho(a)),
                msPorTransicao = listOf(900, 900),
                legenda = DE_FRENTE,
                passos = listOf(
                    "Pernas bem afastadas, joelhos levemente dobrados.",
                    "Estique um braço por cima da cabeça e incline o tronco para o lado oposto.",
                    "A outra mão desliza pela lateral da perna.",
                    "Troque as mãos e incline para o outro lado, alternando.",
                ),
                atencao = "Incline só para o lado, sem jogar o tronco para a frente.",
            )
        },
        "tapa_pe_alternado" to run {
            val b = fTapaPeEm(50f)
            Demonstracao(
                quadros = listOf(F_EM_PE, b, F_EM_PE, espelho(b)),
                msPorTransicao = List(4) { 600 },
                legenda = DE_FRENTE,
                passos = listOf(
                    "Em pé, braços soltos.",
                    "Dobre um joelho e suba o pé cruzando à frente do corpo.",
                    "Toque o pé com a mão do lado oposto.",
                    "Volte e troque de perna, alternando.",
                ),
                atencao = "Se não alcançar o pé, toque a canela ou o joelho.",
            )
        },
        "tapa_entre_pernas" to run {
            val b = Quadro(p(50, 58.5), -60f, mao1 = p(63, 62), pe1 = p(64, 72), mao2 = p(62, 62), pe2 = p(49, 92))
            Demonstracao(
                quadros = listOf(EM_PE_MAOS_CIMA, b, EM_PE_MAOS_CIMA, trocaPernas(b)),
                msPorTransicao = listOf(600, 450, 600, 450),
                passos = listOf(
                    "Em pé, braços esticados para cima.",
                    "Suba um joelho e bata palmas por baixo da coxa.",
                    "Volte os braços para cima e o pé ao chão.",
                    "Alterne as pernas.",
                ),
                atencao = "Mantenha as costas o mais retas possível ao descer os braços.",
            )
        },
        "alavanca_tapa_pe" to run {
            val cima = lado(p(50, 58.5), p(52, 11), p(51, 11), PES_LADO_1, PES_LADO_2)
            val tapa = Quadro(p(50, 58.5), -55f, mao1 = p(74, 60), pe1 = p(75, 64), mao2 = p(73, 61), pe2 = p(49, 92))
            Demonstracao(
                quadros = listOf(cima, tapa, cima, trocaPernas(tapa)),
                msPorTransicao = listOf(650, 500, 650, 500),
                passos = listOf(
                    "Em pé, mãos juntas acima da cabeça.",
                    "Suba uma perna à frente, quase esticada, como uma alavanca.",
                    "Desça as mãos e toque o pé (ou a canela).",
                    "Volte as mãos para cima e troque de perna.",
                ),
                atencao = "Suba a perna só até onde for confortável; tocar o joelho já vale.",
            )
        },
        "prancha" to run {
            val q = Quadro(p(49.2, 82.7), -12.4f, mao1 = p(85, 91), pe1 = p(16, 90))
            Demonstracao(
                quadros = listOf(q, respira(q)),
                sustentacao = true,
                passos = listOf(
                    "Apoie os antebraços no chão, cotovelos embaixo dos ombros.",
                    "Estique as pernas para trás, apoiado nas pontas dos pés.",
                    "Corpo reto da cabeça aos pés, barriga e bumbum contraídos.",
                    "Segure a posição respirando normalmente.",
                ),
                atencao = "Se o quadril cair ou a lombar doer, apoie os joelhos no chão.",
            )
        },
        "abs_militar" to Demonstracao(
            quadros = listOf(
                Quadro(p(42, 86), 180f, mao1 = p(24, 80), pe1 = p(62, 91)),
                Quadro(p(42, 86), -60f, mao1 = p(62, 72), pe1 = p(62, 91)),
            ),
            msPorTransicao = listOf(1000, 1000),
            passos = listOf(
                "Deite de costas num tapete, joelhos dobrados e pés no chão.",
                "Suba o tronco até ficar sentado, levando as mãos em direção aos joelhos.",
                "Desça devagar, vértebra por vértebra.",
                "Se precisar, prenda os pés embaixo de um sofá.",
            ),
            atencao = "Não puxe o pescoço. Se a lombar doer, faça só metade da subida.",
        ),
        "escalador" to Demonstracao(
            quadros = listOf(
                Quadro(p(49.1, 76.2), -23.9f, mao1 = p(70, 91), pe1 = p(54, 86), pe2 = p(18, 90)),
                Quadro(p(49.1, 76.2), -23.9f, mao1 = p(70, 91), pe1 = p(18, 90), pe2 = p(54, 86)),
            ),
            msPorTransicao = listOf(600, 600),
            passos = listOf(
                "Fique em prancha alta: mãos no chão embaixo dos ombros e braços esticados.",
                "Traga um joelho em direção ao peito.",
                "Volte e traga o outro, alternando num ritmo constante.",
            ),
            atencao = "Impacto médio: mantenha o quadril baixo e o ritmo controlado.",
        ),

        // ================= CARDIO E COORDENAÇÃO =================
        "polichinelo_sem_salto" to Demonstracao(
            quadros = listOf(
                F_EM_PE,
                frente(p(51, 60), p(59, 13), p(43, 13), p(62, 92), p(46, 92)),
                F_EM_PE,
                frente(p(49, 60), p(57, 13), p(41, 13), p(54, 92), p(38, 92)),
            ),
            msPorTransicao = List(4) { 600 },
            legenda = DE_FRENTE,
            passos = listOf(
                "Em pé, pés juntos e braços ao lado do corpo.",
                "Abra uma perna para o lado e leve os dois braços acima da cabeça.",
                "Volte a perna e baixe os braços.",
                "Repita abrindo a outra perna, alternando. Sem pular.",
            ),
            atencao = "É a versão sem impacto do polichinelo: um pé fica sempre no chão.",
        ),
        "joelhada_chute" to run {
            val joelho = lado(p(50, 58.5), p(58, 32), p(55, 34), pe1 = p(64, 74), pe2 = p(50, 92))
            val chute = lado(p(49, 58.5), p(58, 32), p(55, 34), pe1 = p(79, 62), pe2 = p(48, 92), tronco = -95f)
            val guarda = lado(p(50, 58.5), p(58, 32), p(55, 34), PES_LADO_1, PES_LADO_2)
            Demonstracao(
                quadros = listOf(guarda, joelho, chute, guarda, trocaPernas(joelho), trocaPernas(chute)),
                msPorTransicao = List(6) { 450 },
                passos = listOf(
                    "Em pé, mãos na altura do queixo.",
                    "Suba um joelho até a altura do quadril.",
                    "Sem baixar a coxa, estique a perna num chute à frente.",
                    "Volte o pé ao chão e repita com a outra perna.",
                ),
                atencao = "Chute baixo e sem força no começo; o importante é o equilíbrio.",
            )
        },
        "deslocamento_joelhada" to run {
            fun joelho(x: Float, direita: Boolean) =
                if (direita) frente(p(x, 60), p(x + 6, 48), p(x - 6, 48), p(x + 5, 76), p(x - 6, 92))
                else frente(p(x, 60), p(x + 6, 48), p(x - 6, 48), p(x + 6, 92), p(x - 5, 76))
            Demonstracao(
                quadros = listOf(
                    fGuardaEm(50f), joelho(58f, true), fGuardaEm(66f), joelho(58f, false),
                    fGuardaEm(50f), joelho(42f, false), fGuardaEm(34f), joelho(42f, true),
                ),
                msPorTransicao = List(8) { 420 },
                legenda = DE_FRENTE,
                passos = listOf(
                    "Pés afastados, joelhos levemente dobrados, mãos na altura do peito.",
                    "Dê passinhos rápidos para o lado, sem cruzar as pernas.",
                    "A cada parada, suba um joelho e baixe as mãos ao encontro dele.",
                    "Vá alguns passos para um lado e volte para o outro.",
                ),
                atencao = "Sem pular: os pés deslizam rente ao chão.",
            )
        },
        "deslocamento_tapa_pe" to Demonstracao(
            quadros = listOf(
                fGuardaEm(50f), fTapaPeEm(58f), fGuardaEm(66f), espelho(fTapaPeEm(42f)),
                fGuardaEm(50f), espelho(fTapaPeEm(58f)), fGuardaEm(34f), fTapaPeEm(42f),
            ),
            msPorTransicao = List(8) { 450 },
            legenda = DE_FRENTE,
            passos = listOf(
                "Pés afastados, joelhos levemente dobrados, mãos na altura do peito.",
                "Dê passinhos rápidos para o lado, sem cruzar as pernas.",
                "A cada parada, suba um pé cruzando à frente do corpo e toque nele com a mão do outro lado.",
                "Vá alguns passos para um lado e volte para o outro.",
            ),
            atencao = "Se não alcançar o pé, toque a canela ou o joelho.",
        ),
        "salto_abre_fecha" to run {
            val fechado = frente(p(50, 58.5), p(58, 56), p(42, 56), PES_D, PES_E)
            val ar = frente(p(50, 54), p(58, 51.5), p(42, 51.5), p(57, 86), p(43, 86))
            val aberto = frente(p(50, 61), p(58, 58.5), p(42, 58.5), p(63, 92), p(37, 92))
            Demonstracao(
                quadros = listOf(fechado, ar, aberto, ar),
                msPorTransicao = List(4) { 320 },
                legenda = DE_FRENTE,
                passos = listOf(
                    "Pés juntos e mãos na cintura.",
                    "Salte abrindo as pernas.",
                    "Salte de novo fechando as pernas.",
                    "Aterrisse sempre na ponta dos pés, com os joelhos levemente dobrados.",
                ),
                atencao = altoImpacto("Polichinelo sem salto"),
            )
        },
        "polichinelo" to Demonstracao(
            quadros = listOf(
                F_EM_PE,
                frente(p(50, 56), p(60, 10), p(40, 10), p(61, 88), p(39, 88)),
            ),
            msPorTransicao = listOf(450, 450),
            legenda = DE_FRENTE,
            passos = listOf(
                "Em pé, braços ao lado do corpo.",
                "Salte abrindo as pernas e levando os braços acima da cabeça.",
                "Salte de novo fechando pernas e braços.",
            ),
            atencao = altoImpacto("Polichinelo sem salto"),
        ),
        "simulacao_corda" to Demonstracao(
            quadros = listOf(
                lado(p(50, 58.5), p(58, 57), p(57, 58), PES_LADO_1, PES_LADO_2),
                lado(p(50, 55), p(59, 54), p(58, 55), p(53, 88), p(47, 88)),
            ),
            msPorTransicao = listOf(300, 300),
            legenda = "Corda imaginária",
            passos = listOf(
                "Em pé, cotovelos perto do corpo e mãos ao lado do quadril, como se segurasse uma corda.",
                "Gire os punhos em pequenos círculos.",
                "A cada volta da corda, dê um pulinho baixo com os dois pés.",
            ),
            atencao = altoImpacto("Joelho alto alternado"),
        ),
        "corrida_lateral" to run {
            fun apoio(x: Float) = frente(p(x, 60), p(x + 5, 44), p(x - 5, 44), p(x + 10, 92), p(x - 10, 92))
            val ar = frente(p(50, 56), p(55, 40), p(45, 40), p(55, 86), p(45, 86))
            Demonstracao(
                quadros = listOf(apoio(40f), ar, apoio(60f), ar),
                msPorTransicao = List(4) { 300 },
                legenda = DE_FRENTE,
                passos = listOf(
                    "Pés afastados, joelhos dobrados, tronco levemente inclinado à frente.",
                    "Dê passos rápidos e saltados para um lado.",
                    "Pare e volte para o outro lado.",
                ),
                atencao = altoImpacto("Deslocamento + joelhada"),
            )
        },
    ).mapValues { (id, demo) -> demo.copy(musculos = musculosPorId.getValue(id)) } }

    private val musculosPorId = mapOf(
        "marcha_lugar" to setOf(Musculo.QUADRICEPS, Musculo.PANTURRILHAS),
        "passo_lateral" to setOf(Musculo.OMBROS, Musculo.QUADRICEPS, Musculo.GLUTEOS),
        "calcanhar_gluteo" to setOf(Musculo.POSTERIORES, Musculo.GLUTEOS),
        "joelho_alto" to setOf(Musculo.ABDOMEN, Musculo.QUADRICEPS),
        "agachamento" to setOf(Musculo.QUADRICEPS, Musculo.GLUTEOS),
        "agachamento_sumo" to setOf(Musculo.QUADRICEPS, Musculo.GLUTEOS, Musculo.POSTERIORES),
        "agachamento_stiff" to setOf(Musculo.POSTERIORES, Musculo.GLUTEOS, Musculo.QUADRICEPS),
        "passo_atras_bracos" to setOf(Musculo.QUADRICEPS, Musculo.GLUTEOS, Musculo.OMBROS),
        "corrida_lugar" to setOf(Musculo.QUADRICEPS, Musculo.GLUTEOS, Musculo.PANTURRILHAS),
        "pulador_calcanhar" to setOf(Musculo.POSTERIORES, Musculo.PANTURRILHAS, Musculo.GLUTEOS),
        "socos_alternados" to setOf(Musculo.OMBROS, Musculo.BRACOS, Musculo.ABDOMEN),
        "passo_lado_soco" to setOf(Musculo.OMBROS, Musculo.BRACOS, Musculo.QUADRICEPS),
        "socos_acima" to setOf(Musculo.OMBROS, Musculo.BRACOS, Musculo.ABDOMEN),
        "deslocamento_soco" to setOf(Musculo.OMBROS, Musculo.BRACOS, Musculo.OBLIQUOS),
        "deslocamento_soco_duplo" to setOf(Musculo.OMBROS, Musculo.BRACOS, Musculo.OBLIQUOS),
        "salto_abre_fecha_socos" to setOf(Musculo.OMBROS, Musculo.BRACOS, Musculo.QUADRICEPS, Musculo.GLUTEOS),
        "circulos_bracos" to setOf(Musculo.OMBROS), "tapa_frontal" to setOf(Musculo.PEITORAL, Musculo.OMBROS),
        "peck_deck" to setOf(Musculo.PEITORAL, Musculo.OMBROS),
        "peck_deck_passo_atras" to setOf(Musculo.PEITORAL, Musculo.OMBROS, Musculo.GLUTEOS),
        "arco_joelhada" to setOf(Musculo.COSTAS, Musculo.OMBROS, Musculo.ABDOMEN, Musculo.QUADRICEPS),
        "machado_joelho" to setOf(Musculo.OBLIQUOS, Musculo.ABDOMEN, Musculo.QUADRICEPS),
        "abdominal_em_pe" to setOf(Musculo.ABDOMEN, Musculo.OBLIQUOS),
        "cotovelo_cruzado" to setOf(Musculo.OBLIQUOS, Musculo.ABDOMEN),
        "joelho_cotovelo_lateral" to setOf(Musculo.OBLIQUOS, Musculo.ABDOMEN),
        "maos_trocadas" to setOf(Musculo.OBLIQUOS, Musculo.OMBROS),
        "tapa_pe_alternado" to setOf(Musculo.ABDOMEN, Musculo.QUADRICEPS),
        "tapa_entre_pernas" to setOf(Musculo.ABDOMEN, Musculo.QUADRICEPS, Musculo.OMBROS),
        "alavanca_tapa_pe" to setOf(Musculo.ABDOMEN, Musculo.QUADRICEPS, Musculo.OMBROS),
        "prancha" to setOf(Musculo.ABDOMEN, Musculo.OMBROS, Musculo.GLUTEOS),
        "abs_militar" to setOf(Musculo.ABDOMEN, Musculo.OBLIQUOS),
        "escalador" to setOf(Musculo.ABDOMEN, Musculo.OMBROS, Musculo.QUADRICEPS),
        "polichinelo_sem_salto" to setOf(Musculo.OMBROS, Musculo.QUADRICEPS, Musculo.GLUTEOS),
        "joelhada_chute" to setOf(Musculo.QUADRICEPS, Musculo.GLUTEOS, Musculo.ABDOMEN),
        "deslocamento_joelhada" to setOf(Musculo.QUADRICEPS, Musculo.GLUTEOS, Musculo.ABDOMEN),
        "deslocamento_tapa_pe" to setOf(Musculo.ABDOMEN, Musculo.OBLIQUOS, Musculo.QUADRICEPS),
        "salto_abre_fecha" to setOf(Musculo.QUADRICEPS, Musculo.GLUTEOS, Musculo.PANTURRILHAS),
        "polichinelo" to setOf(Musculo.OMBROS, Musculo.QUADRICEPS, Musculo.PANTURRILHAS),
        "simulacao_corda" to setOf(Musculo.OMBROS, Musculo.PANTURRILHAS, Musculo.QUADRICEPS),
        "corrida_lateral" to setOf(Musculo.QUADRICEPS, Musculo.GLUTEOS, Musculo.PANTURRILHAS),
    )

    fun de(id: String): Demonstracao? = porId[id]

    val ids: Set<String> get() = porId.keys
}
