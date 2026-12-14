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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.cartercoach.tv.CarterApp
import com.cartercoach.tv.domain.Equipamento
import com.cartercoach.tv.domain.Perfil
import com.cartercoach.tv.domain.Seguranca
import com.cartercoach.tv.ui.Navegador
import com.cartercoach.tv.ui.Tela
import com.cartercoach.tv.ui.componentes.Alternador
import com.cartercoach.tv.ui.componentes.Ambar
import com.cartercoach.tv.ui.componentes.BotaoTv
import com.cartercoach.tv.ui.componentes.CampoTexto
import com.cartercoach.tv.ui.componentes.CartaoLeitura
import com.cartercoach.tv.ui.componentes.Paragrafo
import com.cartercoach.tv.ui.componentes.Seletor
import com.cartercoach.tv.ui.componentes.Subtitulo
import com.cartercoach.tv.ui.componentes.Titulo
import com.cartercoach.tv.ui.componentes.Vermelho
import com.cartercoach.tv.ui.componentes.focoInicial
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun TelaOnboarding(app: CarterApp, nav: Navegador) {
    var etapa by remember { mutableIntStateOf(0) }
    if (etapa == 0) AvisoMedico { etapa = 1 } else FormularioPerfil(app, nav)
}

@Composable
fun AvisoMedico(aoAceitar: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 64.dp, vertical = 36.dp).verticalScroll(rememberScrollState()),
    ) {
        Titulo("Antes de começar")
        CartaoLeitura(Modifier.focoInicial(), borda = Ambar) {
            Subtitulo("Liberação médica", cor = Ambar)
            Paragrafo(Seguranca.AVISO_MEDICO)
            Paragrafo(Seguranca.REGRA_IMPACTO)
        }
        CartaoLeitura(borda = Vermelho) {
            Subtitulo("Pare o treino imediatamente se sentir:", cor = Vermelho)
            Seguranca.SINAIS_PARA_PARAR.forEach { Paragrafo("• $it") }
            Paragrafo("Se os sintomas não passarem com repouso, procure atendimento médico.")
        }
        CartaoLeitura {
            Subtitulo("Sobre a análise das fotos")
            Paragrafo(Seguranca.NAO_E_DIAGNOSTICO)
            Paragrafo("As fotos ficam só na TV e são enviadas apenas para a API do Claude no momento da análise.")
        }
        BotaoTv("Li e entendi, continuar", aoAceitar, Modifier.padding(top = 16.dp), destaque = true)
    }
}

@Composable
private fun FormularioPerfil(app: CarterApp, nav: Navegador) {
    val escopo = rememberCoroutineScope()
    var altura by remember { mutableIntStateOf(160) }
    var peso by remember { mutableDoubleStateOf(105.0) }
    var idade by remember { mutableIntStateOf(30) }
    var lesoes by remember { mutableStateOf("") }
    var equipamentos by remember { mutableStateOf(emptySet<Equipamento>()) }
    var dias by remember { mutableIntStateOf(3) }
    var minutos by remember { mutableIntStateOf(30) }

    val imc = peso / ((altura / 100.0) * (altura / 100.0))

    Column(
        Modifier.fillMaxSize().padding(horizontal = 64.dp, vertical = 36.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Titulo("Seus dados")
        Seletor("Altura", "$altura cm", { altura = (altura - 1).coerceAtLeast(120) }, { altura = (altura + 1).coerceAtMost(220) }, Modifier.focoInicial())
        Seletor("Peso", String.format(Locale.forLanguageTag("pt-BR"), "%.1f kg", peso), { peso = (peso - 0.5).coerceAtLeast(35.0) }, { peso = (peso + 0.5).coerceAtMost(250.0) })
        Seletor("Idade", "$idade anos", { idade = (idade - 1).coerceAtLeast(14) }, { idade = (idade + 1).coerceAtMost(90) })
        Paragrafo(String.format(Locale.forLanguageTag("pt-BR"), "IMC calculado: %.1f", imc), cor = if (imc > 35) Ambar else Paragrafo_Cor)

        Subtitulo("Lesões ou limitações (opcional)")
        CampoTexto(lesoes, { lesoes = it.take(300) }, "Ex.: dor no joelho direito, hérnia lombar")

        Subtitulo("Equipamentos disponíveis")
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Alternador("Nenhum", equipamentos.isEmpty(), { equipamentos = emptySet() })
            Equipamento.entries.forEach { e ->
                Alternador(e.rotulo, e in equipamentos, {
                    equipamentos = if (e in equipamentos) equipamentos - e else equipamentos + e
                })
            }
        }

        Subtitulo("Disponibilidade")
        Seletor("Dias por semana", "$dias", { dias = (dias - 1).coerceAtLeast(1) }, { dias = (dias + 1).coerceAtMost(6) })
        Seletor("Minutos por sessão", "$minutos min", { minutos = (minutos - 5).coerceAtLeast(15) }, { minutos = (minutos + 5).coerceAtMost(90) })

        BotaoTv(
            "Salvar e começar",
            {
                escopo.launch {
                    app.repositorio.salvarPerfil(
                        Perfil(altura, peso, idade, lesoes.trim(), equipamentos, dias, minutos),
                    )
                    nav.substituirTudo(Tela.Inicio)
                }
            },
            Modifier.padding(top = 16.dp).width(360.dp),
            destaque = true,
        )
    }
}

private val Paragrafo_Cor = androidx.compose.ui.graphics.Color(0xFFEEF1F5)
