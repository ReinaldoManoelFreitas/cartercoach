package com.cartercoach.tv.ui.telas

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.cartercoach.tv.ui.componentes.Cartao
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.cartercoach.tv.CarterApp
import com.cartercoach.tv.data.Repositorio
import com.cartercoach.tv.domain.Catalogo
import com.cartercoach.tv.domain.ItemTreino
import com.cartercoach.tv.domain.Medida
import com.cartercoach.tv.ui.Navegador
import com.cartercoach.tv.ui.Tela
import com.cartercoach.tv.ui.componentes.Ambar
import com.cartercoach.tv.ui.componentes.BotaoTv
import com.cartercoach.tv.ui.componentes.Paragrafo
import com.cartercoach.tv.ui.componentes.Subtitulo
import com.cartercoach.tv.ui.componentes.Titulo
import com.cartercoach.tv.ui.componentes.Verde
import com.cartercoach.tv.ui.componentes.focoInicial
import kotlinx.coroutines.flow.flowOf

fun descreverAlvo(item: ItemTreino): String {
    val alvo = if (item.medida == Medida.SEGUNDOS.chave) {
        if (item.alvo >= 120) "${item.alvo / 60} min" else "${item.alvo} s"
    } else "${item.alvo} repetições"
    return "${item.series} × $alvo · descanso ${item.descansoSegundos} s"
}

@Composable
fun TelaPlano(app: CarterApp, nav: Navegador) {
    val planoAtivo by app.repositorio.planoAtivo.collectAsState(initial = null)
    val p = planoAtivo
    val fluxoFeitos = remember(p?.id) { p?.let { app.repositorio.treinosDoPlano(it.id) } ?: flowOf(0) }
    val feitos by fluxoFeitos.collectAsState(initial = 0)

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 64.dp, vertical = 32.dp)) {
        item {
            Titulo("Plano de treino")
            if (p == null) {
                Paragrafo("Nenhum plano ainda. Complete o perfil ou faça a avaliação por fotos.")
                BotaoTv("Voltar", { nav.voltar() }, Modifier.focoInicial())
                return@item
            }
            Paragrafo(
                (if (p.origem == Repositorio.ORIGEM_IA) "Montado pela análise e validado pelo app." else "Plano padrão do seu nível.") +
                    "  Sessões concluídas: $feitos de ${p.sessoes.size}.",
            )
            Paragrafo("Se você subir ou descer de nível, o treino do dia é ajustado automaticamente.", cor = Ambar)
            Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                BotaoTv("▶  Treinar próxima sessão", { nav.substituir(Tela.Player) }, Modifier.focoInicial(), destaque = true)
            }
        }
        if (p != null) {
            p.plano.semanas.forEach { semana ->
                item { Subtitulo("Semana ${semana.numero}", cor = Verde) }
                items(semana.sessoes) { sessao ->
                    Column(
                        Modifier.fillMaxWidth().padding(vertical = 6.dp)
                            .background(Cartao, RoundedCornerShape(12.dp)).padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Subtitulo(sessao.nome)
                        sessao.exercicios.forEach { item -> LinhaExercicio(item) { nav.ir(Tela.ComoFazer(item.exercicioId)) } }
                    }
                }
            }
        }
    }
}

/** Linha do plano que abre a animação e o passo a passo do exercício. */
@Composable
private fun LinhaExercicio(item: ItemTreino, aoAbrir: () -> Unit) {
    val ex = Catalogo.porId(item.exercicioId)
    val forma = RoundedCornerShape(10.dp)
    Surface(
        onClick = aoAbrir,
        modifier = Modifier.fillMaxWidth(),
        shape = ClickableSurfaceDefaults.shape(forma),
        colors = ClickableSurfaceDefaults.colors(containerColor = Color.Transparent, focusedContainerColor = Color(0xFF263039)),
        border = ClickableSurfaceDefaults.border(focusedBorder = Border(BorderStroke(3.dp, Color.White), shape = forma)),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Paragrafo("• ${ex?.nome ?: item.exercicioId}: ${descreverAlvo(item)}", Modifier.weight(1f))
                Text("▶ ver como fazer", color = Verde, fontSize = 17.sp)
            }
            val reg = ex?.let { Catalogo.regressao(it) }
            val prog = ex?.let { Catalogo.progressao(it) }
            if (reg != null || prog != null) {
                Paragrafo("     mais fácil: ${reg?.nome ?: "—"}   ·   próximo passo: ${prog?.nome ?: "—"}", cor = Color(0xFFAAB4C0))
            }
            if (item.observacao.isNotBlank()) Paragrafo("     ${item.observacao}", cor = Ambar)
        }
    }
}
