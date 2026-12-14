package com.cartercoach.tv.ui.telas

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.cartercoach.tv.CarterApp
import com.cartercoach.tv.ui.animacao.BonecoAnimado
import com.cartercoach.tv.data.MudancaNivel
import com.cartercoach.tv.data.PlanoAtivo
import com.cartercoach.tv.data.ResultadoTrilhaSessao
import com.cartercoach.tv.domain.AjusteSessao
import com.cartercoach.tv.domain.Catalogo
import com.cartercoach.tv.domain.ItemTreino
import com.cartercoach.tv.domain.Medida
import com.cartercoach.tv.domain.Perfil
import com.cartercoach.tv.domain.Sessao
import com.cartercoach.tv.domain.Trilha
import com.cartercoach.tv.ui.Navegador
import com.cartercoach.tv.ui.Tela
import com.cartercoach.tv.ui.componentes.Ambar
import com.cartercoach.tv.ui.componentes.Aviso
import com.cartercoach.tv.ui.componentes.BotaoTv
import com.cartercoach.tv.ui.componentes.Paragrafo
import com.cartercoach.tv.ui.componentes.Subtitulo
import com.cartercoach.tv.ui.componentes.Titulo
import com.cartercoach.tv.ui.componentes.Verde
import com.cartercoach.tv.ui.componentes.Vermelho
import com.cartercoach.tv.ui.componentes.focoInicial
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private sealed interface Fase {
    data object Executando : Fase
    data class Descanso(val total: Int, val proximoMesmoExercicio: Boolean) : Fase
    data object Rpe : Fase
    data class Fim(val mudancas: List<MudancaNivel>, val rpe: Int) : Fase
}

private data class Carga(val plano: PlanoAtivo, val indice: Int, val sessao: Sessao, val perfil: Perfil, val niveis: Map<Trilha, Int>)

@Composable
fun TelaPlayer(app: CarterApp, nav: Navegador) {
    var carga by remember { mutableStateOf<Carga?>(null) }
    var semPlano by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        val r = app.repositorio.proximaSessao()
        val perfil = app.repositorio.perfilAgora()
        if (r == null || perfil == null) semPlano = true
        else carga = Carga(r.first, r.second, r.third, perfil, app.repositorio.niveis.first().comoMapa())
    }
    // Tela sempre acesa durante o treino
    val view = LocalView.current
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    when {
        semPlano -> Column(Modifier.padding(64.dp)) {
            Titulo("Sem plano de treino")
            Paragrafo("Complete o perfil ou faça a avaliação por fotos primeiro.")
            BotaoTv("Voltar", { nav.voltar() }, Modifier.focoInicial())
        }
        carga != null -> Player(app, nav, carga!!)
    }
}

@Composable
private fun Player(app: CarterApp, nav: Navegador, c: Carga) {
    val escopo = rememberCoroutineScope()
    val bip = remember { ToneGenerator(AudioManager.STREAM_MUSIC, 90) }
    DisposableEffect(Unit) { onDispose { bip.release() } }

    val itens = remember { mutableStateListOf<ItemTreino>().apply { addAll(c.sessao.exercicios) } }
    var atual by remember { mutableIntStateOf(0) }
    var serie by remember { mutableIntStateOf(1) }
    var fase by remember { mutableStateOf<Fase>(Fase.Executando) }
    var segundosTotais by remember { mutableIntStateOf(0) }

    // Contabilidade por trilha (só exercícios principais contam para a progressão)
    val alvo = remember {
        mutableStateMapOf<Trilha, Int>().apply {
            c.sessao.exercicios.forEach { i -> Catalogo.porId(i.exercicioId)?.takeIf { it.principal }?.let { merge(it.trilha, i.series, Int::plus) } }
        }
    }
    val concluidas = remember { mutableStateMapOf<Trilha, Int>() }
    val maisFacil = remember { mutableStateMapOf<Trilha, Int>() }
    /** Trilha de origem de cada posição (a regressão não muda a trilha avaliada). */
    val trilhaDe = remember { c.sessao.exercicios.map { i -> Catalogo.porId(i.exercicioId)?.takeIf { it.principal }?.trilha } }

    LaunchedEffect(fase) {
        while (fase !is Fase.Fim) { delay(1000); segundosTotais++ }
    }

    fun proximoExercicio() {
        if (atual + 1 >= itens.size) fase = Fase.Rpe
        else { atual++; serie = 1; fase = Fase.Executando }
    }

    fun concluirSerie() {
        trilhaDe[atual]?.let { concluidas.merge(it, 1, Int::plus) }
        val item = itens[atual]
        if (serie < item.series) fase = Fase.Descanso(item.descansoSegundos, true)
        else if (atual + 1 < itens.size) fase = Fase.Descanso(item.descansoSegundos, false)
        else fase = Fase.Rpe
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 56.dp, vertical = 28.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("${c.sessao.nome} · exercício ${(atual + 1).coerceAtMost(itens.size)} de ${itens.size}", fontSize = 22.sp)
            Text("⏱ " + relogio(segundosTotais), fontSize = 26.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(12.dp))

        when (val f = fase) {
            Fase.Executando -> key(atual, serie, itens[atual].exercicioId) {
                Execucao(
                    item = itens[atual], serie = serie, bip = bip,
                    aoConcluir = { concluirSerie() },
                    aoPular = { proximoExercicio() },
                    aoMaisFacil = {
                        val facil = AjusteSessao.maisFacil(itens[atual], c.perfil)
                        if (facil != null) {
                            itens[atual] = facil.copy(series = itens[atual].series)
                            trilhaDe[atual]?.let { maisFacil.merge(it, 1, Int::plus) }
                        }
                    },
                    temMaisFacil = AjusteSessao.maisFacil(itens[atual], c.perfil) != null,
                )
            }
            is Fase.Descanso -> key(atual, serie, f) {
                Descanso(f.total, bip, proximo = if (f.proximoMesmoExercicio) "Série ${serie + 1} de ${itens[atual].series}" else "Próximo: ${nomeDe(itens[atual + 1])}") {
                    if (f.proximoMesmoExercicio) { serie++; fase = Fase.Executando } else proximoExercicio()
                }
            }
            Fase.Rpe -> Rpe { rpe ->
                escopo.launch {
                    val resultados = alvo.map { (t, a) ->
                        ResultadoTrilhaSessao(t, c.niveis[t] ?: 0, a, concluidas[t] ?: 0, maisFacil[t] ?: 0)
                    }
                    val mud = app.repositorio.registrarTreino(c.plano.id, c.indice, c.sessao.nome, rpe, segundosTotais, resultados)
                    fase = Fase.Fim(mud, rpe)
                }
            }
            is Fase.Fim -> Fim(f, segundosTotais) { nav.substituirTudo(Tela.Inicio) }
        }
        Spacer(Modifier.weight(1f))
        Aviso("Pare se sentir dor no peito, tontura, falta de ar desproporcional ou dor articular aguda.", Vermelho)
    }
}

private fun nomeDe(item: ItemTreino) = Catalogo.porId(item.exercicioId)?.nome ?: item.exercicioId

private fun relogio(s: Int) = "%02d:%02d".format(s / 60, s % 60)

@Composable
private fun Execucao(
    item: ItemTreino, serie: Int, bip: ToneGenerator,
    aoConcluir: () -> Unit, aoPular: () -> Unit, aoMaisFacil: () -> Unit, temMaisFacil: Boolean,
) {
    val ex = Catalogo.porId(item.exercicioId)
    val porTempo = item.medida == Medida.SEGUNDOS.chave
    var restante by remember { mutableIntStateOf(item.alvo) }
    var rodando by remember { mutableStateOf(false) }

    if (porTempo) {
        LaunchedEffect(rodando) {
            while (rodando && restante > 0) {
                delay(1000); restante--
                if (restante in 1..3) bip.startTone(ToneGenerator.TONE_PROP_BEEP, 150)
            }
            if (rodando && restante == 0) {
                bip.startTone(ToneGenerator.TONE_PROP_BEEP2, 600)
                rodando = false
                aoConcluir()
            }
        }
    }

    Column {
        Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
            Column(Modifier.weight(1f)) {
                Text(ex?.nome ?: item.exercicioId, fontSize = 46.sp, fontWeight = FontWeight.Bold, color = Verde, lineHeight = 52.sp)
                Text("Série $serie de ${item.series}", fontSize = 32.sp)
                Spacer(Modifier.height(6.dp))
                if (porTempo) {
                    Text(relogio(restante), fontSize = 84.sp, fontWeight = FontWeight.Bold)
                } else {
                    Text("${item.alvo} repetições", fontSize = 64.sp, fontWeight = FontWeight.Bold)
                }
                ex?.let { Paragrafo(it.descricao) }
                if (item.observacao.isNotBlank()) Paragrafo(item.observacao, cor = Ambar)
            }
            // Exemplo animado do exercício (muda junto quando usa "Mais fácil")
            BonecoAnimado(item.exercicioId, Modifier.width(380.dp).height(300.dp))
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            // O botão principal fica sempre na mesma posição para o foco do D-pad não se perder
            val aguardandoInicio = porTempo && !rodando && restante > 0
            BotaoTv(
                if (aguardandoInicio) "▶ Iniciar ${relogio(item.alvo)}" else "✓ Concluir série",
                { if (aguardandoInicio) rodando = true else { rodando = false; aoConcluir() } },
                Modifier.focoInicial().width(300.dp),
                destaque = true,
            )
            if (aguardandoInicio) BotaoTv("✓ Já fiz", aoConcluir)
            BotaoTv("Mais fácil", aoMaisFacil, enabled = temMaisFacil)
            BotaoTv("Pular exercício", { rodando = false; aoPular() })
        }
    }
}

@Composable
private fun Descanso(total: Int, bip: ToneGenerator, proximo: String, aoTerminar: () -> Unit) {
    var restante by remember { mutableIntStateOf(total) }
    LaunchedEffect(Unit) {
        while (restante > 0) {
            delay(1000); restante--
            if (restante in 1..3) bip.startTone(ToneGenerator.TONE_PROP_BEEP, 150)
        }
        bip.startTone(ToneGenerator.TONE_PROP_BEEP2, 600)
        aoTerminar()
    }
    Column(horizontalAlignment = Alignment.Start) {
        Text("Descanso", fontSize = 48.sp, color = Ambar, fontWeight = FontWeight.Bold)
        Text(relogio(restante), fontSize = 120.sp, fontWeight = FontWeight.Bold)
        Text(proximo, fontSize = 30.sp)
        Paragrafo("Respire fundo, beba água. Se algo doer de forma aguda, pare.")
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            BotaoTv("Pular descanso", aoTerminar, Modifier.focoInicial(), destaque = true)
            BotaoTv("+15 s", { restante += 15 })
        }
    }
}

@Composable
private fun Rpe(aoEscolher: (Int) -> Unit) {
    var enviado by remember { mutableStateOf(false) }
    Column {
        Titulo("Treino concluído! Qual foi o esforço?")
        Paragrafo("RPE: 1 = muito leve · 5 = moderado · 7 = puxado, mas daria mais umas repetições · 9 = quase no limite · 10 = máximo")
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            (1..10).forEach { n ->
                BotaoTv(
                    "$n",
                    { if (!enviado) { enviado = true; aoEscolher(n) } },
                    if (n == 6) Modifier.focoInicial() else Modifier,
                    destaque = n <= 7,
                )
            }
        }
    }
}

@Composable
private fun Fim(f: Fase.Fim, segundos: Int, aoSair: () -> Unit) {
    Column {
        Titulo("Treino salvo")
        Paragrafo("Duração: ${relogio(segundos)} · RPE ${f.rpe}")
        if (f.mudancas.isEmpty()) {
            Paragrafo("Níveis mantidos. Para subir: completar as séries com RPE até 7 em 2 sessões seguidas.")
        } else {
            f.mudancas.forEach { m ->
                val sobe = m.para > m.de
                Subtitulo(
                    "${m.trilha.rotulo}: nível ${m.de} → ${m.para} " + if (sobe) "▲ subiu!" else "▼ desceu para recuperar",
                    cor = if (sobe) Verde else Ambar,
                )
            }
        }
        // O botão só aparece depois que o botão de RPE (que tinha o foco) já saiu da tela,
        // para o foco do D-pad ficar visível nele.
        var mostrarBotao by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { delay(300); mostrarBotao = true }
        if (mostrarBotao) {
            BotaoTv("Voltar ao início", aoSair, Modifier.padding(top = 16.dp).focoInicial(), destaque = true)
        }
    }
}
