package com.cartercoach.tv.ui.animacao

import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * Bonequinho das demonstrações, desenhado pelo próprio app (sem imagens nem bibliotecas).
 * Coordenadas numa caixa de 100 × 100, com y crescendo para baixo e o chão em y = 92.
 * Visto de lado, olhando para a direita. Cada quadro diz onde ficam o quadril, a inclinação
 * do tronco e onde estão mãos e pés; cotovelos e joelhos são calculados (cinemática inversa),
 * então braços e pernas mantêm sempre o mesmo comprimento durante a animação.
 */

data class Ponto(val x: Float, val y: Float) {
    operator fun plus(o: Ponto) = Ponto(x + o.x, y + o.y)
    operator fun minus(o: Ponto) = Ponto(x - o.x, y - o.y)
    operator fun times(k: Float) = Ponto(x * k, y * k)
    fun comprimento(): Float = sqrt(x * x + y * y)
}

fun p(x: Number, y: Number) = Ponto(x.toFloat(), y.toFloat())

/** Direção em graus: 0 = direita, 90 = para baixo, 180 = esquerda, -90 = para cima. */
fun direcao(graus: Float): Ponto {
    val r = Math.toRadians(graus.toDouble())
    return Ponto(cos(r).toFloat(), sin(r).toFloat())
}

object Medidas {
    const val CHAO = 92f
    const val TRONCO = 24f
    const val PESCOCO = 9f
    const val RAIO_CABECA = 5.5f
    const val BRACO = 13f
    const val ANTEBRACO = 12f
    const val COXA = 17f
    const val CANELA = 17f
}

/**
 * Pose-chave. Membro 1 = o do lado da câmera (mais claro); membro 2 = o do outro lado.
 * [elevacaoOmbro] sobe os ombros em direção às orelhas.
 * Com [frente] = true o boneco é visto de frente: membro 1 é o lado direito da tela, membro 2 o
 * esquerdo, os dois com a mesma cor, e o membro 2 dobra espelhado (joelhos e cotovelos para fora).
 */
data class Quadro(
    val quadril: Ponto,
    val tronco: Float,
    val mao1: Ponto,
    val pe1: Ponto,
    val mao2: Ponto = mao1,
    val pe2: Ponto = pe1,
    val cabeca: Float = tronco,
    val elevacaoOmbro: Float = 0f,
    val frente: Boolean = false,
)

data class Esqueleto(
    val cabeca: Ponto, val ombro: Ponto, val quadril: Ponto,
    val cotovelo1: Ponto, val mao1: Ponto, val cotovelo2: Ponto, val mao2: Ponto,
    val joelho1: Ponto, val pe1: Ponto, val joelho2: Ponto, val pe2: Ponto,
)

object Cinematica {

    /**
     * Membro de dois segmentos que sai de [base] e tenta alcançar [alvo].
     * [lado] = +1 dobra a junta para um lado, -1 para o outro (cotovelos +1, joelhos -1:
     * com o boneco olhando para a direita, o joelho aponta para a frente).
     * Se o alvo estiver longe demais, o membro fica esticado na direção dele.
     */
    fun membro(base: Ponto, alvo: Ponto, l1: Float, l2: Float, lado: Float): Pair<Ponto, Ponto> {
        val v = alvo - base
        val d = v.comprimento()
        val angulo = if (d < 1e-4f) 90f else Math.toDegrees(atan2(v.y, v.x).toDouble()).toFloat()
        val dd = d.coerceIn(abs(l1 - l2) + 0.01f, l1 + l2 - 0.001f)
        val cosT = ((l1 * l1 + dd * dd - l2 * l2) / (2f * l1 * dd)).coerceIn(-1f, 1f)
        val t = Math.toDegrees(acos(cosT).toDouble()).toFloat()
        val junta = base + direcao(angulo + lado * t) * l1
        val ponta = base + direcao(angulo) * dd
        return junta to ponta
    }

    fun resolver(q: Quadro): Esqueleto {
        val ombro = q.quadril + direcao(q.tronco) * (Medidas.TRONCO + q.elevacaoOmbro)
        val cabeca = ombro + direcao(q.cabeca) * (Medidas.PESCOCO - q.elevacaoOmbro)
        val (c1, m1) = membro(ombro, q.mao1, Medidas.BRACO, Medidas.ANTEBRACO, +1f)
        val espelho = if (q.frente) -1f else 1f
        val (c2, m2) = membro(ombro, q.mao2, Medidas.BRACO, Medidas.ANTEBRACO, +1f * espelho)
        val (j1, p1) = membro(q.quadril, q.pe1, Medidas.COXA, Medidas.CANELA, -1f)
        val (j2, p2) = membro(q.quadril, q.pe2, Medidas.COXA, Medidas.CANELA, -1f * espelho)
        return Esqueleto(cabeca, ombro, q.quadril, c1, m1, c2, m2, j1, p1, j2, p2)
    }

    private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t
    private fun lerp(a: Ponto, b: Ponto, t: Float) = Ponto(lerp(a.x, b.x, t), lerp(a.y, b.y, t))

    /** Interpola ângulos pelo caminho mais curto (de 170° para -170° passa por 180°). */
    private fun lerpAngulo(a: Float, b: Float, t: Float): Float {
        var diff = (b - a) % 360f
        if (diff > 180f) diff -= 360f
        if (diff < -180f) diff += 360f
        return a + diff * t
    }

    fun interpolar(a: Quadro, b: Quadro, t: Float) = Quadro(
        quadril = lerp(a.quadril, b.quadril, t),
        tronco = lerpAngulo(a.tronco, b.tronco, t),
        mao1 = lerp(a.mao1, b.mao1, t),
        pe1 = lerp(a.pe1, b.pe1, t),
        mao2 = lerp(a.mao2, b.mao2, t),
        pe2 = lerp(a.pe2, b.pe2, t),
        cabeca = lerpAngulo(a.cabeca, b.cabeca, t),
        elevacaoOmbro = lerp(a.elevacaoOmbro, b.elevacaoOmbro, t),
        frente = a.frente,
    )

    /**
     * Quadro da animação no instante [ms]. Cada transição começa com uma pausa curta na pose
     * e depois anda com aceleração suave; depois do último quadro volta ao primeiro.
     */
    fun quadroNoTempo(d: Demonstracao, ms: Long): Quadro {
        val qs = d.quadros
        if (qs.size == 1) return qs[0]
        val tempos = d.tempos()
        val total = tempos.sum().coerceAtLeast(1)
        var resto = (ms % total).toInt()
        var i = 0
        while (resto >= tempos[i]) { resto -= tempos[i]; i++ }
        val u = resto.toFloat() / tempos[i]
        val s = if (u < PAUSA) 0f else (u - PAUSA) / (1f - PAUSA)
        val suave = s * s * (3f - 2f * s)
        return interpolar(qs[i], qs[(i + 1) % qs.size], suave)
    }

    private const val PAUSA = 0.2f
}
