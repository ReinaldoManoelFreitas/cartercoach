package com.cartercoach.tv.ui.telas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.cartercoach.tv.domain.Catalogo
import com.cartercoach.tv.domain.Equipamento
import com.cartercoach.tv.domain.Impacto
import com.cartercoach.tv.domain.Trilha
import com.cartercoach.tv.ui.Navegador
import com.cartercoach.tv.ui.Tela
import com.cartercoach.tv.ui.animacao.BonecoAnimado
import com.cartercoach.tv.ui.animacao.Demonstracoes
import com.cartercoach.tv.ui.componentes.Ambar
import com.cartercoach.tv.ui.componentes.BotaoTv
import com.cartercoach.tv.ui.componentes.Paragrafo
import com.cartercoach.tv.ui.componentes.Subtitulo
import com.cartercoach.tv.ui.componentes.Titulo
import com.cartercoach.tv.ui.componentes.Vermelho
import com.cartercoach.tv.ui.componentes.focoInicial

private fun nomeEquipamento(e: Equipamento) = when (e) {
    Equipamento.BARRA -> "barra fixa"
    Equipamento.PARALELAS -> "paralelas"
    Equipamento.ELASTICO -> "elástico"
}

/** Animação grande + passo a passo de um exercício, para quem nunca fez. */
@Composable
fun TelaComoFazer(nav: Navegador, exercicioId: String) {
    val ex = Catalogo.porId(exercicioId)
    val demo = Demonstracoes.de(exercicioId)
    if (ex == null) {
        Column(Modifier.padding(64.dp)) {
            Paragrafo("Exercício não encontrado.")
            BotaoTv("Voltar", { nav.voltar() }, Modifier.focoInicial())
        }
        return
    }
    val reg = Catalogo.regressao(ex)
    val prog = Catalogo.progressao(ex)

    Column(Modifier.fillMaxSize().padding(horizontal = 56.dp, vertical = 24.dp)) {
        Titulo(ex.nome)
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(32.dp)) {
            BonecoAnimado(exercicioId, Modifier.width(440.dp).fillMaxHeight())
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val equip = if (ex.equipamentos.isEmpty()) "sem equipamento" else "precisa de " + ex.equipamentos.joinToString(" ou ") { nomeEquipamento(it) }
                Text("${ex.trilha.rotulo} · nível ${ex.nivel} · $equip", color = Cinza, fontSize = 17.sp)
                if (ex.impacto == Impacto.ALTO) Text("Proibido enquanto o IMC estiver acima de 35.", color = Vermelho, fontSize = 18.sp)
                (demo?.passos ?: listOf(ex.descricao)).forEachIndexed { i, passo ->
                    Text("${i + 1}.  $passo", fontSize = 19.sp, lineHeight = 25.sp)
                }
                demo?.atencao?.let { Text("Atenção: $it", color = Ambar, fontSize = 18.sp, lineHeight = 24.sp) }
            }
        }
        Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            BotaoTv("Voltar", { nav.voltar() }, Modifier.focoInicial(), destaque = true)
            reg?.let { r -> BotaoTv("◀ Mais fácil", { nav.substituir(Tela.ComoFazer(r.id)) }) }
            prog?.let { pr -> BotaoTv("Próximo passo ▶", { nav.substituir(Tela.ComoFazer(pr.id)) }) }
            Text(
                listOfNotNull(reg?.let { "mais fácil: ${it.nome}" }, prog?.let { "próximo: ${it.nome}" }).joinToString("  ·  "),
                color = Cinza, fontSize = 16.sp, lineHeight = 21.sp,
            )
        }
    }
}

private val Cinza = androidx.compose.ui.graphics.Color(0xFFAAB4C0)

/** Lista de todos os exercícios por trilha, cada um abre a animação. */
@Composable
fun TelaBiblioteca(nav: Navegador) {
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 64.dp, vertical = 32.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Titulo("Como fazer os exercícios")
            Paragrafo("Escolha um exercício para ver a animação e o passo a passo.")
        }
        Trilha.entries.forEach { trilha ->
            item { Subtitulo(trilha.rotulo, Modifier.padding(top = 12.dp)) }
            val lista = Catalogo.exercicios.filter { it.trilha == trilha }.sortedWith(compareBy({ !it.principal }, { it.nivel }))
            items(lista, key = { it.id }) { ex ->
                val sufixo = when {
                    ex.impacto == Impacto.ALTO -> "   (alto impacto: proibido com IMC acima de 35)"
                    ex.principal -> "   (nível ${ex.nivel})"
                    else -> "   (complementar)"
                }
                val primeiro = trilha == Trilha.entries.first() && ex == lista.first()
                BotaoTv(
                    ex.nome + sufixo,
                    { nav.ir(Tela.ComoFazer(ex.id)) },
                    (if (primeiro) Modifier.focoInicial() else Modifier).fillMaxWidth(),
                )
            }
        }
    }
}
