package com.cartercoach.tv.data

import com.cartercoach.tv.domain.AjusteSessao
import com.cartercoach.tv.domain.Catalogo
import com.cartercoach.tv.domain.CoachApi
import com.cartercoach.tv.domain.Decisao
import com.cartercoach.tv.domain.Equipamento
import com.cartercoach.tv.domain.ImagemPose
import com.cartercoach.tv.domain.NiveisTrilha
import com.cartercoach.tv.domain.OrquestradorAnalise
import com.cartercoach.tv.domain.Perfil
import com.cartercoach.tv.domain.Plano
import com.cartercoach.tv.domain.PlanoPadrao
import com.cartercoach.tv.domain.ProcessadorResposta
import com.cartercoach.tv.domain.RegistroTrilha
import com.cartercoach.tv.domain.RegraProgressao
import com.cartercoach.tv.domain.RespostaCoach
import com.cartercoach.tv.domain.ResultadoAnalise
import com.cartercoach.tv.domain.Sessao
import com.cartercoach.tv.domain.Trilha
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class PlanoAtivo(val id: Long, val plano: Plano, val niveisDoPlano: NiveisTrilha, val origem: String, val criadoEm: Long) {
    val sessoes: List<Pair<Int, Sessao>> get() = plano.semanas.flatMap { s -> s.sessoes.map { s.numero to it } }
}

data class AvaliacaoSalva(val id: Long, val criadaEm: Long, val resposta: RespostaCoach, val alertas: List<String>, val planoDaIa: Boolean, val modoDemo: Boolean)

data class MudancaNivel(val trilha: Trilha, val de: Int, val para: Int)

/** Resultado de uma trilha na sessão, montado pelo player. */
data class ResultadoTrilhaSessao(val trilha: Trilha, val nivel: Int, val seriesAlvo: Int, val seriesConcluidas: Int, val maisFacil: Int)

class Repositorio(private val dao: CoachDao) {

    private val json = Json { ignoreUnknownKeys = true }

    val perfil: Flow<Perfil?> = dao.perfil().map { it?.paraDominio() }

    val niveis: Flow<NiveisTrilha> = dao.niveis().map { lista -> paraNiveis(lista) }

    val planoAtivo: Flow<PlanoAtivo?> = dao.planoAtivo().map { it?.paraDominio() }

    fun treinosDoPlano(planoId: Long): Flow<Int> = dao.treinosDoPlano(planoId)

    val ultimaAvaliacao: Flow<AvaliacaoSalva?> = dao.ultimaAvaliacao().map { it?.paraDominio() }

    val medidas: Flow<List<MedidaEntity>> = dao.medidas()

    suspend fun avaliacao(id: Long): AvaliacaoSalva? = dao.avaliacao(id)?.paraDominio()

    suspend fun salvarPerfil(p: Perfil) {
        dao.salvarPerfil(
            PerfilEntity(
                alturaCm = p.alturaCm, pesoKg = p.pesoKg, idade = p.idade, lesoes = p.lesoes,
                equipamentos = p.equipamentos.joinToString(",") { it.name },
                diasPorSemana = p.diasPorSemana, minutosPorSessao = p.minutosPorSessao,
                avisoAceitoEm = System.currentTimeMillis(),
            ),
        )
        if (dao.niveisAgora().isEmpty()) salvarNiveis(NiveisTrilha.INICIAL)
        if (dao.planoAtivoAgora() == null) {
            salvarPlano(PlanoPadrao.gerar(paraNiveis(dao.niveisAgora()), p), paraNiveis(dao.niveisAgora()), ORIGEM_PADRAO, null)
        }
    }

    /** Roda a análise (real ou mock), salva avaliação, níveis e o novo plano. */
    suspend fun analisar(api: CoachApi, imagens: List<ImagemPose>, modoDemo: Boolean): Pair<ResultadoAnalise, Long?> {
        val perfil = dao.perfilAgora()?.paraDominio() ?: return ResultadoAnalise.Falha("Complete seu perfil antes da avaliação.") to null
        val niveisAtuais = paraNiveis(dao.niveisAgora())
        val r = OrquestradorAnalise(api).analisar(perfil, niveisAtuais, historicoResumo(), imagens)
        if (r !is ResultadoAnalise.Sucesso) return r to null

        val res = r.resultado
        val id = dao.inserirAvaliacao(
            AvaliacaoEntity(
                criadaEm = System.currentTimeMillis(),
                respostaJson = ProcessadorResposta.json.encodeToString(RespostaCoach.serializer(), res.resposta),
                alertasJson = json.encodeToString(ListSerializer(String.serializer()), res.alertas),
                planoDaIa = res.planoDaIa,
                modoDemo = modoDemo,
            ),
        )
        val niveis = res.resposta.nivelPorTrilha
        salvarNiveis(niveis)
        salvarPlano(res.plano, niveis, if (res.planoDaIa) ORIGEM_IA else ORIGEM_PADRAO, id)
        return r to id
    }

    /**
     * Troca o plano ativo pelo plano padrão quando ele usa exercícios que saíram do catálogo
     * (planos salvos antes da troca para os exercícios dos vídeos).
     */
    suspend fun atualizarPlanoSeAntigo() {
        val plano = dao.planoAtivoAgora()?.paraDominio() ?: return
        val perfil = dao.perfilAgora()?.paraDominio() ?: return
        val antigo = plano.sessoes.any { (_, s) -> s.exercicios.any { Catalogo.porId(it.exercicioId) == null } }
        if (antigo) {
            val niveis = paraNiveis(dao.niveisAgora())
            salvarPlano(PlanoPadrao.gerar(niveis, perfil), niveis, ORIGEM_PADRAO, null)
        }
    }

    /** Próxima sessão do plano ativo, já ajustada aos níveis atuais. */
    suspend fun proximaSessao(): Triple<PlanoAtivo, Int, Sessao>? {
        val plano = dao.planoAtivoAgora()?.paraDominio() ?: return null
        val perfil = dao.perfilAgora()?.paraDominio() ?: return null
        val feitos = dao.treinosDoPlanoAgora(plano.id)
        val sessoes = plano.sessoes
        if (sessoes.isEmpty()) return null
        val indice = feitos % sessoes.size
        val sessao = AjusteSessao.ajustar(sessoes[indice].second, plano.niveisDoPlano, paraNiveis(dao.niveisAgora()), perfil)
        return Triple(plano, indice, sessao)
    }

    suspend fun perfilAgora(): Perfil? = dao.perfilAgora()?.paraDominio()

    /** Salva o treino e aplica a regra de progressão em cada trilha treinada. */
    suspend fun registrarTreino(
        planoId: Long, indiceSessao: Int, nomeSessao: String, rpe: Int, duracaoSeg: Int,
        resultados: List<ResultadoTrilhaSessao>,
    ): List<MudancaNivel> {
        val agora = System.currentTimeMillis()
        val treinoId = dao.inserirTreino(TreinoEntity(data = agora, planoId = planoId, indiceSessao = indiceSessao, nomeSessao = nomeSessao, rpe = rpe, duracaoSeg = duracaoSeg))
        dao.inserirRegistros(resultados.map {
            RegistroTrilhaEntity(treinoId = treinoId, data = agora, trilha = it.trilha.name, nivel = it.nivel, seriesAlvo = it.seriesAlvo, seriesConcluidas = it.seriesConcluidas, rpe = rpe, maisFacil = it.maisFacil)
        })

        val atuais = paraNiveis(dao.niveisAgora()).comoMapa().toMutableMap()
        val mudancas = mutableListOf<MudancaNivel>()
        for (t in resultados.map { it.trilha }.distinct()) {
            val nivel = atuais[t] ?: 0
            val historico = dao.registrosDaTrilha(t.name).map {
                RegistroTrilha(t, it.nivel, it.seriesAlvo, it.seriesConcluidas, it.rpe, it.maisFacil)
            }
            val decisao = RegraProgressao.decidir(nivel, historico)
            if (decisao != Decisao.MANTEM) {
                val novo = RegraProgressao.aplicar(nivel, decisao)
                atuais[t] = novo
                mudancas += MudancaNivel(t, nivel, novo)
            }
        }
        if (mudancas.isNotEmpty()) salvarNiveis(NiveisTrilha.deMapa(atuais))
        return mudancas
    }

    suspend fun salvarMedida(m: MedidaEntity) {
        dao.inserirMedida(m)
        // Peso novo atualiza o perfil (e o IMC usado nas regras de impacto)
        val p = dao.perfilAgora()
        if (m.pesoKg != null && p != null) dao.salvarPerfil(p.copy(pesoKg = m.pesoKg))
    }

    private suspend fun historicoResumo(): String {
        val fmt = SimpleDateFormat("dd/MM", Locale.forLanguageTag("pt-BR"))
        return dao.ultimosTreinos(8).joinToString("\n") {
            "- ${fmt.format(Date(it.data))}: ${it.nomeSessao}, RPE ${it.rpe}, ${it.duracaoSeg / 60} min"
        }
    }

    private suspend fun salvarNiveis(n: NiveisTrilha) {
        val agora = System.currentTimeMillis()
        dao.salvarNiveis(n.comoMapa().map { (t, v) -> NivelEntity(t.name, v, agora) })
    }

    private suspend fun salvarPlano(plano: Plano, niveis: NiveisTrilha, origem: String, avaliacaoId: Long?) {
        dao.desativarPlanos()
        dao.inserirPlano(
            PlanoEntity(
                criadoEm = System.currentTimeMillis(),
                planoJson = json.encodeToString(Plano.serializer(), plano),
                niveisJson = json.encodeToString(NiveisTrilha.serializer(), niveis),
                origem = origem, avaliacaoId = avaliacaoId, ativo = true,
            ),
        )
    }

    private fun paraNiveis(lista: List<NivelEntity>): NiveisTrilha =
        NiveisTrilha.deMapa(lista.mapNotNull { e -> Trilha.entries.firstOrNull { it.name == e.trilha }?.let { it to e.nivel } }.toMap())

    private fun PerfilEntity.paraDominio() = Perfil(
        alturaCm = alturaCm, pesoKg = pesoKg, idade = idade, lesoes = lesoes,
        equipamentos = equipamentos.split(",").mapNotNull { n -> Equipamento.entries.firstOrNull { it.name == n } }.toSet(),
        diasPorSemana = diasPorSemana, minutosPorSessao = minutosPorSessao,
    )

    private fun PlanoEntity.paraDominio() = PlanoAtivo(
        id = id,
        plano = json.decodeFromString(Plano.serializer(), planoJson),
        niveisDoPlano = json.decodeFromString(NiveisTrilha.serializer(), niveisJson),
        origem = origem,
        criadoEm = criadoEm,
    )

    private fun AvaliacaoEntity.paraDominio() = AvaliacaoSalva(
        id = id, criadaEm = criadaEm,
        resposta = json.decodeFromString(RespostaCoach.serializer(), respostaJson),
        alertas = json.decodeFromString(ListSerializer(String.serializer()), alertasJson),
        planoDaIa = planoDaIa, modoDemo = modoDemo,
    )

    companion object {
        const val ORIGEM_IA = "ia"
        const val ORIGEM_PADRAO = "padrao"
    }
}
