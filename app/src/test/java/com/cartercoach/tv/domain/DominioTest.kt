package com.cartercoach.tv.domain

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Perfil do usuário real: 1,60 m, 105 kg, IMC ≈ 41. */
private val perfilReal = Perfil(
    alturaCm = 160, pesoKg = 105.0, idade = 35, lesoes = "",
    equipamentos = emptySet(), diasPorSemana = 3, minutosPorSessao = 30,
)

class CatalogoTest {

    @Test
    fun `cada trilha tem exercicio principal no nivel 0 e todos sao por tempo e sem equipamento`() {
        for (t in Trilha.entries) {
            assertTrue("$t", Catalogo.exercicios.any { it.trilha == t && it.principal && it.nivel == 0 })
        }
        Catalogo.exercicios.forEach {
            assertEquals(it.id, Medida.SEGUNDOS, it.medida)
            assertTrue(it.id, it.equipamentos.isEmpty())
        }
    }

    @Test
    fun `ids sao unicos e regressoes e progressoes apontam para exercicios existentes`() {
        assertEquals(Catalogo.exercicios.size, Catalogo.exercicios.map { it.id }.toSet().size)
        Catalogo.exercicios.forEach { ex ->
            ex.regressaoId?.let { assertNotNull("regressão de ${ex.id}", Catalogo.porId(it)) }
            ex.progressaoId?.let { assertNotNull("progressão de ${ex.id}", Catalogo.porId(it)) }
        }
    }

    @Test
    fun `trilhas de progressao seguem a ordem dos videos`() {
        val socos = (0..5).map { Catalogo.principal(Trilha.EMPURRAR, it).id }
        assertEquals(listOf("socos_alternados", "passo_lado_soco", "socos_acima", "deslocamento_soco", "deslocamento_soco_duplo", "salto_abre_fecha_socos"), socos)
        val pernas = (0..5).map { Catalogo.principal(Trilha.PERNAS, it).id }
        assertEquals(listOf("passo_lateral", "calcanhar_gluteo", "agachamento", "agachamento_stiff", "corrida_lugar", "pulador_calcanhar"), pernas)
    }

    @Test
    fun `todo exercicio de alto impacto tem uma versao sem salto`() {
        Catalogo.exercicios.filter { it.impacto == Impacto.ALTO }.forEach { ex ->
            val semSalto = Catalogo.regressao(ex)
            assertNotNull(ex.id, semSalto)
            assertEquals(ex.id, Impacto.BAIXO, semSalto!!.impacto)
        }
    }

    @Test
    fun `niveis 0 e 1 nao exigem equipamento nem tem alto impacto`() {
        Catalogo.exercicios.filter { it.principal && it.nivel <= 1 }.forEach {
            assertTrue(it.id, it.equipamentos.isEmpty())
            assertEquals(it.id, Impacto.BAIXO, it.impacto)
        }
    }

    @Test
    fun `com imc acima de 35 o melhor disponivel pula os saltos`() {
        assertEquals("deslocamento_tapa_pe", Catalogo.melhorDisponivel(Trilha.HABILIDADES, 5, perfilReal).id)
        assertEquals("deslocamento_soco_duplo", Catalogo.melhorDisponivel(Trilha.EMPURRAR, 5, perfilReal).id)
        val magro = perfilReal.copy(pesoKg = 60.0)
        assertEquals("corrida_lateral", Catalogo.melhorDisponivel(Trilha.HABILIDADES, 5, magro).id)
    }

    @Test
    fun `imc do usuario fica acima de 35 e proibe alto impacto`() {
        assertEquals(41.0, perfilReal.imc, 0.1)
        assertTrue(perfilReal.altoImpactoProibido)
        assertFalse(Catalogo.disponivel(Catalogo.porId("polichinelo")!!, perfilReal))
        val magro = perfilReal.copy(pesoKg = 70.0)
        assertTrue(Catalogo.disponivel(Catalogo.porId("polichinelo")!!, magro))
    }
}

class RegraProgressaoTest {

    private fun reg(rpe: Int, concluidas: Int = 2, alvo: Int = 2, maisFacil: Int = 0, nivel: Int = 1) =
        RegistroTrilha(Trilha.EMPURRAR, nivel, alvo, concluidas, rpe, maisFacil)

    @Test
    fun `sobe com duas sessoes seguidas completas e rpe ate 7`() {
        assertEquals(Decisao.SOBE, RegraProgressao.decidir(1, listOf(reg(7), reg(6))))
    }

    @Test
    fun `nao sobe com uma sessao so`() {
        assertEquals(Decisao.MANTEM, RegraProgressao.decidir(1, listOf(reg(5))))
    }

    @Test
    fun `nao sobe se a sessao anterior teve rpe 8`() {
        assertEquals(Decisao.MANTEM, RegraProgressao.decidir(1, listOf(reg(8), reg(6))))
    }

    @Test
    fun `nao sobe se nao completou as series`() {
        assertEquals(Decisao.MANTEM, RegraProgressao.decidir(1, listOf(reg(6), reg(6, concluidas = 1))))
    }

    @Test
    fun `desce com rpe 9 ou mais`() {
        assertEquals(Decisao.DESCE, RegraProgressao.decidir(1, listOf(reg(6), reg(9))))
        assertEquals(Decisao.DESCE, RegraProgressao.decidir(1, listOf(reg(10))))
    }

    @Test
    fun `desce com mais facil marcado 2 vezes no nivel`() {
        assertEquals(Decisao.DESCE, RegraProgressao.decidir(1, listOf(reg(6, maisFacil = 1), reg(6, maisFacil = 1))))
        assertEquals(Decisao.DESCE, RegraProgressao.decidir(1, listOf(reg(6, maisFacil = 2))))
    }

    @Test
    fun `descer tem prioridade e nivel 0 nao desce`() {
        assertEquals(Decisao.MANTEM, RegraProgressao.decidir(0, listOf(reg(9, nivel = 0))))
    }

    @Test
    fun `historico de outro nivel nao conta`() {
        val hist = listOf(reg(5, nivel = 0), reg(5, nivel = 1))
        assertEquals(Decisao.MANTEM, RegraProgressao.decidir(1, hist))
    }

    @Test
    fun `nivel 5 nao passa do maximo`() {
        assertEquals(Decisao.MANTEM, RegraProgressao.decidir(5, listOf(reg(5, nivel = 5), reg(5, nivel = 5))))
        assertEquals(5, RegraProgressao.aplicar(5, Decisao.SOBE))
    }
}

class PlanoPadraoEValidadorTest {

    @Test
    fun `plano padrao do nivel 0 e valido e so tem baixo impacto`() {
        val plano = PlanoPadrao.gerar(NiveisTrilha.INICIAL, perfilReal)
        assertEquals(4, plano.semanas.size)
        assertEquals(emptyList<String>(), ValidadorPlano.validar(plano, perfilReal, NiveisTrilha.INICIAL))
        plano.semanas.flatMap { it.sessoes }.flatMap { it.exercicios }.forEach {
            assertEquals(Impacto.BAIXO, Catalogo.porId(it.exercicioId)!!.impacto)
        }
    }

    @Test
    fun `plano padrao e valido em todos os niveis e respeita o tempo`() {
        for (n in 0..5) {
            val niveis = NiveisTrilha(n, n, n, n, n)
            val perfil = perfilReal.copy(minutosPorSessao = 20, diasPorSemana = 2)
            val plano = PlanoPadrao.gerar(niveis, perfil)
            assertEquals("nível $n", emptyList<String>(), ValidadorPlano.validar(plano, perfil, niveis))
        }
    }

    @Test
    fun `plano padrao comeca com marcha, usa todas as trilhas e varia entre os dias`() {
        val sessoes = PlanoPadrao.gerar(NiveisTrilha.INICIAL, perfilReal.copy(minutosPorSessao = 45)).semanas[0].sessoes
        sessoes.forEach { s ->
            assertEquals("marcha_lugar", s.exercicios.first().exercicioId)
            val trilhas = s.exercicios.drop(1).map { Catalogo.porId(it.exercicioId)!!.trilha }.toSet()
            assertEquals(Trilha.entries.toSet(), trilhas)
        }
        assertTrue(sessoes[0].exercicios != sessoes[1].exercicios)
    }

    private fun planoCom(vararg itens: ItemTreino) = Plano(listOf(Semana(1, listOf(Sessao("A", itens.toList())))))
    private fun item(id: String, series: Int = 2, alvo: Int = 10, medida: String = "repeticoes", descanso: Int = 60) =
        ItemTreino(id, series, alvo, medida, descanso, "")

    @Test
    fun `recusa exercicio fora do catalogo`() {
        val erros = ValidadorPlano.validar(planoCom(item("supino_inventado")), perfilReal, NiveisTrilha.INICIAL)
        assertTrue(erros.single().contains("não existe"))
    }

    @Test
    fun `recusa saltos com imc acima de 35`() {
        val niveis = NiveisTrilha(3, 3, 3, 3, 0)
        val niveisSalto = NiveisTrilha(0, 0, 4, 0, 4)
        assertTrue(ValidadorPlano.validar(planoCom(item("polichinelo", alvo = 30, medida = "segundos", descanso = 30)), perfilReal, niveisSalto).any { it.contains("alto impacto") })
        assertTrue(ValidadorPlano.validar(planoCom(item("corrida_lugar", alvo = 30, medida = "segundos", descanso = 30)), perfilReal, niveisSalto).any { it.contains("alto impacto") })
        val magro = perfilReal.copy(pesoKg = 60.0)
        assertTrue(ValidadorPlano.validar(planoCom(item("polichinelo", alvo = 30, medida = "segundos", descanso = 30)), magro, niveisSalto).isEmpty())
    }

    @Test
    fun `recusa volume absurdo, medida errada e nivel alto demais`() {
        assertTrue(ValidadorPlano.validar(planoCom(item("socos_alternados", series = 12, alvo = 30, medida = "segundos")), perfilReal, NiveisTrilha.INICIAL).isNotEmpty())
        assertTrue(ValidadorPlano.validar(planoCom(item("socos_alternados", alvo = 4000, medida = "segundos")), perfilReal, NiveisTrilha.INICIAL).isNotEmpty())
        assertTrue(ValidadorPlano.validar(planoCom(item("socos_alternados", medida = "repeticoes")), perfilReal, NiveisTrilha.INICIAL).isNotEmpty())
        assertTrue(ValidadorPlano.validar(planoCom(item("socos_acima", alvo = 30, medida = "segundos")), perfilReal, NiveisTrilha.INICIAL).isNotEmpty())
        assertTrue(ValidadorPlano.validar(planoCom(item("socos_alternados", alvo = 30, medida = "segundos", descanso = 30)), perfilReal, NiveisTrilha.INICIAL).isEmpty())
    }

    @Test
    fun `recusa mais sessoes que dias disponiveis`() {
        val s = Sessao("A", listOf(item("socos_alternados", alvo = 30, medida = "segundos")))
        val plano = Plano(listOf(Semana(1, listOf(s, s, s, s))))
        assertTrue(ValidadorPlano.validar(plano, perfilReal, NiveisTrilha.INICIAL).any { it.contains("dias") })
    }

}

class RespostaEOrquestradorTest {

    @Test
    fun `resposta mock passa no parse estrito e na validacao`() {
        val r = ProcessadorResposta.interpretar(RespostaMock.JSON)
        assertNotNull(r)
        val res = ProcessadorResposta.aplicar(r!!, perfilReal)
        assertTrue(res.errosPlano.toString(), res.planoDaIa)
        assertTrue(res.alertas.contains(Seguranca.REGRA_IMPACTO))
    }

    @Test
    fun `parse estrito recusa chaves desconhecidas, faltando e texto solto`() {
        assertNull(ProcessadorResposta.interpretar("Aqui está seu plano: " + RespostaMock.JSON))
        assertNull(ProcessadorResposta.interpretar(RespostaMock.JSON.replace("\"alertas\"", "\"avisos\"")))
        assertNull(ProcessadorResposta.interpretar("""{"analise":{}}"""))
        assertNotNull(ProcessadorResposta.interpretar("```json\n" + RespostaMock.JSON + "\n```"))
    }

    @Test
    fun `plano da ia com salto e trocado pelo plano padrao`() {
        val ruim = RespostaMock.JSON.replace("\"exercicio_id\":\"socos_alternados\"", "\"exercicio_id\":\"salto_abre_fecha\"")
        val res = ProcessadorResposta.aplicar(ProcessadorResposta.interpretar(ruim)!!, perfilReal)
        assertFalse(res.planoDaIa)
        assertEquals(PlanoPadrao.gerar(NiveisTrilha.INICIAL, perfilReal), res.plano)
        assertTrue(res.alertas.any { it.contains("plano padrão") })
    }

    @Test
    fun `niveis fora da faixa sao limitados`() {
        val r = ProcessadorResposta.interpretar(RespostaMock.JSON.replace("\"empurrar\":0", "\"empurrar\":9"))!!
        assertEquals(5, ProcessadorResposta.aplicar(r, perfilReal).resposta.nivelPorTrilha.empurrar)
    }

    private class ApiFalsa(private val respostas: List<String>) : CoachApi {
        var chamadas = 0
        var ultimoSistema = ""
        var ultimoUsuario = ""
        override suspend fun gerar(sistema: String, usuario: String, imagens: List<ImagemPose>): String {
            ultimoSistema = sistema; ultimoUsuario = usuario
            return respostas[chamadas++]
        }
    }

    private val fotos = listOf(ImagemPose("frente", byteArrayOf(1)), ImagemPose("lateral", byteArrayOf(2)), ImagemPose("costas", byteArrayOf(3)))

    @Test
    fun `tenta de novo uma vez quando o json e invalido`() = runBlocking {
        val api = ApiFalsa(listOf("não é json", RespostaMock.JSON))
        val r = OrquestradorAnalise(api).analisar(perfilReal, NiveisTrilha.INICIAL, "", fotos)
        assertTrue(r is ResultadoAnalise.Sucesso)
        assertEquals(2, api.chamadas)
        assertTrue(api.ultimoUsuario.contains("ATENÇÃO"))
    }

    @Test
    fun `depois de duas falhas mostra erro amigavel`() = runBlocking {
        val api = ApiFalsa(listOf("x", "y", "z"))
        val r = OrquestradorAnalise(api).analisar(perfilReal, NiveisTrilha.INICIAL, "", fotos)
        assertTrue(r is ResultadoAnalise.Falha)
        assertEquals(2, api.chamadas)
    }

    @Test
    fun `erro da api vira mensagem amigavel sem nova tentativa`() = runBlocking {
        val api = object : CoachApi {
            var n = 0
            override suspend fun gerar(sistema: String, usuario: String, imagens: List<ImagemPose>): String {
                n++; throw ErroCoachApi("Chave inválida")
            }
        }
        val r = OrquestradorAnalise(api).analisar(perfilReal, NiveisTrilha.INICIAL, "", fotos)
        assertEquals("Chave inválida", (r as ResultadoAnalise.Falha).mensagem)
        assertEquals(1, api.n)
    }

    @Test
    fun `prompt contem restricoes de seguranca e o catalogo`() {
        val s = PromptCoach.sistema()
        assertTrue(s.contains("burpee"))
        assertTrue(s.contains("salto"))
        assertTrue(s.contains("diagnóstico médico"))
        assertTrue(s.contains("vídeos"))
        assertTrue(s.contains("marcha_lugar"))
        Catalogo.exercicios.forEach { assertTrue(it.id, s.contains("- ${it.id} |")) }
        val u = PromptCoach.usuario(perfilReal, NiveisTrilha.INICIAL, "", listOf("frente", "lateral", "costas"))
        assertTrue(u.contains("160 cm"))
        assertTrue(u.contains("alto impacto proibido"))
    }

    @Test
    fun `schema exige todas as chaves de topo e lista os ids do catalogo`() {
        val txt = SchemaResposta.schema.toString()
        listOf("analise", "nivel_por_trilha", "plano", "alertas", "socos_alternados", "additionalProperties").forEach {
            assertTrue(it, txt.contains(it))
        }
    }
}

class AjusteSessaoTest {

    private val sessao = Sessao("A", listOf(
        ItemTreino("marcha_lugar", 1, 180, "segundos", 30, ""),
        ItemTreino("socos_alternados", 2, 30, "segundos", 30, ""),
        ItemTreino("circulos_bracos", 2, 30, "segundos", 30, ""),
    ))

    @Test
    fun `quando sobe de nivel o principal da trilha avanca e o aquecimento fica`() {
        val ajustada = AjusteSessao.ajustar(sessao, NiveisTrilha.INICIAL, NiveisTrilha(1, 0, 0, 0, 0), perfilReal)
        assertEquals(listOf("marcha_lugar", "passo_lado_soco", "circulos_bracos"), ajustada.exercicios.map { it.exercicioId })
    }

    @Test
    fun `quando sobe ate o salto com imc acima de 35 fica na versao sem salto`() {
        val base = NiveisTrilha(0, 0, 0, 0, 3)
        val s = Sessao("A", listOf(ItemTreino("deslocamento_tapa_pe", 2, 40, "segundos", 20, "")))
        assertEquals("deslocamento_tapa_pe", AjusteSessao.ajustar(s, base, NiveisTrilha(0, 0, 0, 0, 5), perfilReal).exercicios.single().exercicioId)
        assertEquals("deslocamento_joelhada", AjusteSessao.ajustar(s, base, NiveisTrilha(0, 0, 0, 0, 2), perfilReal).exercicios.single().exercicioId)
    }

    @Test
    fun `mais facil usa a regressao e para na mais facil`() {
        val lado = ItemTreino("passo_lado_soco", 2, 30, "segundos", 30, "")
        assertEquals("socos_alternados", AjusteSessao.maisFacil(lado, perfilReal)!!.exercicioId)
        assertNull(AjusteSessao.maisFacil(ItemTreino("socos_alternados", 2, 30, "segundos", 30, ""), perfilReal))
    }

    @Test
    fun `mais facil de um salto e a versao sem salto`() {
        val polichinelo = ItemTreino("polichinelo", 2, 45, "segundos", 15, "")
        assertEquals("polichinelo_sem_salto", AjusteSessao.maisFacil(polichinelo, perfilReal)!!.exercicioId)
    }
}
