package com.cartercoach.tv.ui.telas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.cartercoach.tv.CarterApp
import com.cartercoach.tv.data.AvaliacaoSalva
import com.cartercoach.tv.domain.Seguranca
import com.cartercoach.tv.ui.Navegador
import com.cartercoach.tv.ui.Tela
import com.cartercoach.tv.ui.componentes.Ambar
import com.cartercoach.tv.ui.componentes.Aviso
import com.cartercoach.tv.ui.componentes.BotaoTv
import com.cartercoach.tv.ui.componentes.CartaoLeitura
import com.cartercoach.tv.ui.componentes.Paragrafo
import com.cartercoach.tv.ui.componentes.Subtitulo
import com.cartercoach.tv.ui.componentes.Titulo
import com.cartercoach.tv.ui.componentes.Vermelho
import com.cartercoach.tv.ui.componentes.focoInicial
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TelaResultado(app: CarterApp, nav: Navegador, avaliacaoId: Long) {
    val avaliacao by produceState<AvaliacaoSalva?>(null, avaliacaoId) { value = app.repositorio.avaliacao(avaliacaoId) }
    val a = avaliacao ?: return
    val an = a.resposta.analise
    val data = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.forLanguageTag("pt-BR")).format(Date(a.criadaEm))

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 64.dp, vertical = 32.dp)) {
        item {
            Titulo("Resultado da análise")
            Paragrafo("Avaliação de $data" + if (a.modoDemo) " (modo demonstração, resposta de exemplo)" else "")
            Aviso("⚠ ${Seguranca.NAO_E_DIAGNOSTICO}")
            Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                BotaoTv("Ver plano de treino", { nav.substituir(Tela.Plano) }, Modifier.focoInicial(), destaque = true)
                BotaoTv("Voltar ao início", { nav.substituirTudo(Tela.Inicio) })
            }
        }
        item {
            CartaoLeitura {
                Subtitulo("Nível estimado")
                Paragrafo(an.nivelEstimado)
                a.resposta.nivelPorTrilha.comoMapa().forEach { (t, n) -> Paragrafo("${t.rotulo}: nível $n") }
            }
        }
        item { CartaoLeitura { Subtitulo("Postura (estimativa visual)"); Paragrafo(an.postura) } }
        item { CartaoLeitura { Subtitulo("Composição corporal (estimativa visual)"); Paragrafo(an.composicaoCorporal) } }
        item { CartaoLeitura { Subtitulo("Mobilidade aparente"); Paragrafo(an.mobilidade) } }
        item {
            CartaoLeitura(borda = Ambar) {
                Subtitulo("Pontos de atenção", cor = Ambar)
                an.pontosDeAtencao.forEach { Paragrafo("• $it") }
            }
        }
        item {
            CartaoLeitura(borda = Ambar) {
                Subtitulo("Limitações a respeitar", cor = Ambar)
                an.limitacoes.forEach { Paragrafo("• $it") }
            }
        }
        item {
            CartaoLeitura(borda = Vermelho) {
                Subtitulo("Alertas", cor = Vermelho)
                a.alertas.forEach { Paragrafo("• $it") }
                if (!a.planoDaIa) Paragrafo("O plano mostrado é o plano padrão do seu nível.")
            }
        }
    }
}
