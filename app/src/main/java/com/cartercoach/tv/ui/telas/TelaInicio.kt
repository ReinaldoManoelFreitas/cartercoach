package com.cartercoach.tv.ui.telas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.cartercoach.tv.CarterApp
import com.cartercoach.tv.domain.NiveisTrilha
import com.cartercoach.tv.domain.Seguranca
import com.cartercoach.tv.domain.Trilha
import com.cartercoach.tv.ui.Navegador
import com.cartercoach.tv.ui.Tela
import com.cartercoach.tv.ui.componentes.Ambar
import com.cartercoach.tv.ui.componentes.Aviso
import com.cartercoach.tv.ui.componentes.BotaoTv
import com.cartercoach.tv.ui.componentes.CartaoLeitura
import com.cartercoach.tv.ui.componentes.Paragrafo
import com.cartercoach.tv.ui.componentes.Subtitulo
import com.cartercoach.tv.ui.componentes.Titulo
import com.cartercoach.tv.ui.componentes.focoInicial
import java.util.Locale
import java.util.concurrent.TimeUnit

const val DIAS_PARA_REFAZER_FOTOS = 28

fun lembreteFotos(ultimaAvaliacaoEm: Long?): String? {
    if (ultimaAvaliacaoEm == null) return "Você ainda não fez a avaliação por fotos."
    val dias = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis() - ultimaAvaliacaoEm)
    return if (dias >= DIAS_PARA_REFAZER_FOTOS) "Já se passaram $dias dias: hora de refazer as fotos (a cada 4 semanas)." else null
}

@Composable
fun TelaInicio(app: CarterApp, nav: Navegador) {
    val perfil by app.repositorio.perfil.collectAsState(initial = null)
    val niveis by app.repositorio.niveis.collectAsState(initial = NiveisTrilha.INICIAL)
    val ultima by app.repositorio.ultimaAvaliacao.collectAsState(initial = null)
    val demo by app.configuracoes.modoDemo.collectAsState()

    Row(Modifier.fillMaxSize().padding(horizontal = 64.dp, vertical = 40.dp), horizontalArrangement = Arrangement.spacedBy(48.dp)) {
        Column(Modifier.width(380.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Titulo("Carter Coach")
            BotaoTv("▶  Treinar agora", { nav.ir(Tela.Player) }, Modifier.width(360.dp).focoInicial(), destaque = true)
            BotaoTv("Plano de treino", { nav.ir(Tela.Plano) }, Modifier.width(360.dp))
            BotaoTv("Avaliação por fotos", { nav.ir(Tela.Avaliacao) }, Modifier.width(360.dp))
            BotaoTv("Como fazer os exercícios", { nav.ir(Tela.Biblioteca) }, Modifier.width(360.dp))
            BotaoTv("Progresso", { nav.ir(Tela.Progresso) }, Modifier.width(360.dp))
            BotaoTv("Configurações", { nav.ir(Tela.Configuracoes) }, Modifier.width(360.dp))
            ultima?.let { a -> BotaoTv("Última análise", { nav.ir(Tela.Resultado(a.id)) }, Modifier.width(360.dp)) }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            lembreteFotos(ultima?.criadaEm)?.let { Aviso("📷 $it") }
            if (demo) Aviso("Modo demonstração ligado: a análise usa uma resposta de exemplo, sem custo. Desligue em Configurações.")
            perfil?.let { p ->
                CartaoLeitura {
                    Subtitulo("Você")
                    Paragrafo(String.format(Locale.forLanguageTag("pt-BR"), "%d cm · %.1f kg · IMC %.1f", p.alturaCm, p.pesoKg, p.imc))
                    Paragrafo("${p.diasPorSemana} dias por semana · ${p.minutosPorSessao} min por sessão")
                    if (p.altoImpactoProibido) Paragrafo(Seguranca.REGRA_IMPACTO, cor = Ambar)
                }
            }
            CartaoLeitura {
                Subtitulo("Níveis por trilha (0 a 5)")
                niveis.comoMapa().forEach { (t: Trilha, n) -> Paragrafo("${t.rotulo}: nível $n  " + "●".repeat(n + 1) + "○".repeat(5 - n)) }
            }
            Aviso("Pare se sentir dor no peito, tontura, falta de ar desproporcional ou dor articular aguda.")
        }
    }
}
