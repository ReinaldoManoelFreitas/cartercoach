package com.cartercoach.tv.ui.animacao

import com.cartercoach.tv.domain.Catalogo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class DemonstracoesTest {

    @Test
    fun todoExercicioDoCatalogoTemAnimacaoEPassoAPasso() {
        Catalogo.exercicios.forEach { ex ->
            val d = Demonstracoes.de(ex.id)
            assertTrue("sem demonstração: ${ex.id}", d != null)
            assertTrue("poucas poses: ${ex.id}", d!!.quadros.size >= 2)
            assertTrue("passo a passo curto: ${ex.id}", d.passos.size >= 3)
            assertTrue("sem atenção: ${ex.id}", d.atencao.isNotBlank())
            assertEquals("tempos: ${ex.id}", d.quadros.size, d.tempos().size)
        }
    }

    @Test
    fun todaDemonstracaoTemAoMenosUmMusculoAlvo() {
        Demonstracoes.ids.forEach { id ->
            assertTrue("sem músculo-alvo: $id", Demonstracoes.de(id)!!.musculos.isNotEmpty())
        }
    }

    @Test
    fun naoHaDemonstracaoDeExercicioInexistente() {
        val ids = Catalogo.exercicios.map { it.id }.toSet()
        assertTrue(Demonstracoes.ids - ids == emptySet<String>())
    }

    private fun dist(a: Ponto, b: Ponto) = (a - b).comprimento()

    @Test
    fun bracosEPernasMantemOComprimentoDuranteTodaAAnimacao() {
        Demonstracoes.ids.forEach { id ->
            val d = Demonstracoes.de(id)!!
            val total = d.tempos().sum()
            for (ms in 0 until total step 50) {
                val e = Cinematica.resolver(Cinematica.quadroNoTempo(d, ms.toLong()))
                assertEquals("$id braço", Medidas.BRACO, dist(e.ombro, e.cotovelo1), 0.01f)
                assertEquals("$id antebraço", Medidas.ANTEBRACO, dist(e.cotovelo1, e.mao1), 0.01f)
                assertEquals("$id coxa", Medidas.COXA, dist(e.quadril, e.joelho2), 0.01f)
                assertEquals("$id canela", Medidas.CANELA, dist(e.joelho2, e.pe2), 0.01f)
            }
        }
    }

    @Test
    fun maosEPesChegamAosApoiosNasPosesChave() {
        // Nas poses-chave, mãos e pés (do lado da câmera) devem tocar o alvo, salvo saltos/ar
        val tolerancia = 2.5f
        val noAr = setOf("corrida_lugar", "pulador_calcanhar", "salto_abre_fecha_socos", "salto_abre_fecha", "polichinelo", "simulacao_corda", "corrida_lateral")
        Demonstracoes.ids.filter { it !in noAr }.forEach { id ->
            Demonstracoes.de(id)!!.quadros.forEachIndexed { i, q ->
                val e = Cinematica.resolver(q)
                assertTrue("$id quadro $i mão", dist(e.mao1, q.mao1) < tolerancia)
                assertTrue("$id quadro $i pé", dist(e.pe1, q.pe1) < tolerancia)
            }
        }
    }

    @Test
    fun ninguemAtravessaOChao() {
        Demonstracoes.ids.forEach { id ->
            val d = Demonstracoes.de(id)!!
            for (ms in 0 until d.tempos().sum() step 100) {
                val e = Cinematica.resolver(Cinematica.quadroNoTempo(d, ms.toLong()))
                listOf(e.joelho1, e.joelho2, e.pe1, e.pe2, e.mao1, e.mao2, e.cotovelo1, e.cotovelo2).forEach {
                    assertTrue("$id abaixo do chão: $it", it.y <= Medidas.CHAO + 2.5f)
                }
            }
        }
    }

    @Test
    fun interpolacaoDeAnguloPegaOCaminhoMaisCurto() {
        val a = Quadro(p(0, 0), 170f, p(0, 0), p(0, 0))
        val b = a.copy(tronco = -170f)
        val meio = Cinematica.interpolar(a, b, 0.5f).tronco
        assertTrue(abs(abs(meio) - 180f) < 0.01f)
    }
}
