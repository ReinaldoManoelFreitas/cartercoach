package com.cartercoach.tv.ui.telas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.cartercoach.tv.CarterApp
import com.cartercoach.tv.data.MedidaEntity
import com.cartercoach.tv.ui.Navegador
import com.cartercoach.tv.ui.Tela
import com.cartercoach.tv.ui.componentes.Aviso
import com.cartercoach.tv.ui.componentes.BotaoTv
import com.cartercoach.tv.ui.componentes.CartaoLeitura
import com.cartercoach.tv.ui.componentes.Paragrafo
import com.cartercoach.tv.ui.componentes.Seletor
import com.cartercoach.tv.ui.componentes.Subtitulo
import com.cartercoach.tv.ui.componentes.Titulo
import com.cartercoach.tv.ui.componentes.Verde
import com.cartercoach.tv.ui.componentes.focoInicial
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val ptBR = Locale.forLanguageTag("pt-BR")

@Composable
fun TelaProgresso(app: CarterApp, nav: Navegador) {
    val medidas by app.repositorio.medidas.collectAsState(initial = emptyList())
    val perfil by app.repositorio.perfil.collectAsState(initial = null)
    val ultima by app.repositorio.ultimaAvaliacao.collectAsState(initial = null)
    val escopo = rememberCoroutineScope()
    val fmt = remember { SimpleDateFormat("dd/MM", ptBR) }

    var peso by remember { mutableDoubleStateOf(0.0) }
    var flexoes by remember { mutableIntStateOf(0) }
    var prancha by remember { mutableIntStateOf(0) }
    var agach by remember { mutableIntStateOf(0) }
    var salvo by remember { mutableStateOf(false) }
    LaunchedEffect(perfil?.pesoKg) { if (peso == 0.0) perfil?.let { peso = it.pesoKg } }
    LaunchedEffect(medidas.size) {
        medidas.lastOrNull()?.let { m ->
            if (flexoes == 0) flexoes = m.maxFlexoesInclinadas ?: 0
            if (prancha == 0) prancha = m.pranchaSegundos ?: 0
            if (agach == 0) agach = m.agachamentos ?: 0
        }
    }

    Row(Modifier.fillMaxSize().padding(horizontal = 56.dp, vertical = 32.dp), horizontalArrangement = Arrangement.spacedBy(32.dp)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Titulo("Progresso")
            lembreteFotos(ultima?.criadaEm)?.let {
                Aviso("📷 $it")
                BotaoTv("Refazer avaliação por fotos", { nav.substituir(Tela.Avaliacao) })
            }
            val pesos = medidas.mapNotNull { m -> m.pesoKg?.let { m.data to it } }
            CartaoLeitura {
                Subtitulo("Peso ao longo do tempo")
                if (pesos.size < 2) Paragrafo("Registre o peso pelo menos duas vezes para ver o gráfico.")
                else {
                    GraficoLinha(pesos.map { it.second }, Modifier.fillMaxWidth().height(200.dp))
                    Paragrafo(String.format(ptBR, "%s: %.1f kg  →  %s: %.1f kg", fmt.format(Date(pesos.first().first)), pesos.first().second, fmt.format(Date(pesos.last().first)), pesos.last().second))
                }
            }
            CartaoLeitura {
                Subtitulo("Testes de força")
                if (medidas.isEmpty()) Paragrafo("Nenhum teste ainda. Faça os testes ao lado a cada 2 a 4 semanas.")
                medidas.takeLast(8).reversed().forEach { m ->
                    Paragrafo(
                        "${fmt.format(Date(m.data))}: " + listOfNotNull(
                            m.pesoKg?.let { String.format(ptBR, "%.1f kg", it) },
                            m.maxFlexoesInclinadas?.let { "$it flexões inclinadas" },
                            m.pranchaSegundos?.let { "prancha $it s" },
                            m.agachamentos?.let { "$it agachamentos" },
                        ).joinToString(" · "),
                    )
                }
            }
        }
        Column(Modifier.width(620.dp).verticalScroll(rememberScrollState())) {
            Subtitulo("Registrar hoje")
            Paragrafo("Máximo com boa técnica, sem chegar à dor. Prancha: inclinada ou no chão, conforme seu nível.")
            Seletor("Peso", String.format(ptBR, "%.1f kg", peso), { peso = (peso - 0.5).coerceAtLeast(35.0) }, { peso = (peso + 0.5).coerceAtMost(250.0) }, Modifier.focoInicial())
            Seletor("Flexões inclinadas", "$flexoes", { flexoes = (flexoes - 1).coerceAtLeast(0) }, { flexoes++ })
            Seletor("Prancha (s)", "$prancha s", { prancha = (prancha - 5).coerceAtLeast(0) }, { prancha += 5 })
            Seletor("Agachamentos", "$agach", { agach = (agach - 1).coerceAtLeast(0) }, { agach++ })
            BotaoTv("Salvar medidas", {
                escopo.launch {
                    app.repositorio.salvarMedida(
                        MedidaEntity(
                            data = System.currentTimeMillis(),
                            pesoKg = peso.takeIf { it > 0 },
                            maxFlexoesInclinadas = flexoes.takeIf { it > 0 },
                            pranchaSegundos = prancha.takeIf { it > 0 },
                            agachamentos = agach.takeIf { it > 0 },
                        ),
                    )
                    salvo = true
                }
            }, Modifier.padding(top = 12.dp), destaque = true)
            if (salvo) Paragrafo("Medidas salvas.", cor = Verde)
        }
    }
}

@Composable
private fun GraficoLinha(valores: List<Double>, modifier: Modifier) {
    val min = valores.min()
    val max = valores.max()
    val faixa = (max - min).takeIf { it > 0.1 } ?: 1.0
    Canvas(modifier.padding(8.dp)) {
        val passo = if (valores.size > 1) size.width / (valores.size - 1) else 0f
        fun ponto(i: Int) = Offset(i * passo, size.height - ((valores[i] - min) / faixa * size.height).toFloat())
        val path = Path().apply {
            moveTo(ponto(0).x, ponto(0).y)
            for (i in 1 until valores.size) lineTo(ponto(i).x, ponto(i).y)
        }
        drawLine(Color(0x55FFFFFF), Offset(0f, size.height), Offset(size.width, size.height), 2f)
        drawPath(path, Verde, style = Stroke(width = 5f))
        valores.indices.forEach { drawCircle(Verde, 8f, ponto(it)) }
    }
}
