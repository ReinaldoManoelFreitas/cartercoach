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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import com.cartercoach.tv.CarterApp
import com.cartercoach.tv.data.Configuracoes
import com.cartercoach.tv.ui.Navegador
import com.cartercoach.tv.ui.componentes.Alternador
import com.cartercoach.tv.ui.componentes.Aviso
import com.cartercoach.tv.ui.componentes.BotaoTv
import com.cartercoach.tv.ui.componentes.CampoTexto
import com.cartercoach.tv.ui.componentes.Paragrafo
import com.cartercoach.tv.ui.componentes.Subtitulo
import com.cartercoach.tv.ui.componentes.Titulo
import com.cartercoach.tv.ui.componentes.Verde
import com.cartercoach.tv.ui.componentes.focoInicial

@Composable
fun TelaConfiguracoes(app: CarterApp, nav: Navegador) {
    val cfg = app.configuracoes
    val chave by cfg.chave.collectAsState()
    val modelo by cfg.modelo.collectAsState()
    val demo by cfg.modoDemo.collectAsState()
    var novaChave by remember { mutableStateOf("") }
    var novoModelo by remember { mutableStateOf(modelo) }
    var mostrarQr by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf<String?>(null) }
    // Do campo, a seta para baixo vai direto ao botão "Salvar" (e não ao botão mais próximo na tela)
    val frSalvarChave = remember { FocusRequester() }
    val frSalvarModelo = remember { FocusRequester() }

    Row(Modifier.fillMaxSize().padding(horizontal = 64.dp, vertical = 32.dp), horizontalArrangement = Arrangement.spacedBy(32.dp)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Titulo("Configurações")

            Subtitulo("Chave da API do Claude")
            Paragrafo("Atual: ${Configuracoes.mascarar(chave)}")
            Paragrafo("Guardada criptografada só nesta TV. Nunca fica no código.")
            CampoTexto(novaChave, { novaChave = it.trim() }, "Digite ou cole a chave (sk-ant-...)", Modifier.focoInicial().focusProperties { down = frSalvarChave }, senha = true)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BotaoTv("Salvar chave", modifier = Modifier.focusRequester(frSalvarChave), onClick = {
                    if (novaChave.length >= 20) { cfg.salvarChave(novaChave); novaChave = ""; msg = "Chave salva." }
                    else msg = "A chave parece curta demais."
                })
                BotaoTv(if (mostrarQr) "Fechar QR code" else "Colar pelo celular", { mostrarQr = !mostrarQr })
                BotaoTv("Apagar chave", { cfg.apagarChave(); msg = "Chave apagada." })
            }

            Subtitulo("Modelo")
            CampoTexto(novoModelo, { novoModelo = it.trim() }, Configuracoes.MODELO_PADRAO, Modifier.focusProperties { down = frSalvarModelo })
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BotaoTv("Salvar modelo", modifier = Modifier.focusRequester(frSalvarModelo), onClick = { cfg.salvarModelo(novoModelo); novoModelo = cfg.modelo.value; msg = "Modelo: ${cfg.modelo.value}" })
                BotaoTv("Usar padrão", { cfg.salvarModelo(Configuracoes.MODELO_PADRAO); novoModelo = Configuracoes.MODELO_PADRAO })
            }

            Subtitulo("Modo demonstração")
            Paragrafo("Ligado: a análise usa uma resposta de exemplo, sem internet e sem custo. Desligue para usar a API do Claude de verdade.")
            Alternador("Modo demonstração", demo, { cfg.salvarModoDemo(!demo) }, Modifier.width(360.dp))

            msg?.let { Paragrafo(it, cor = Verde) }
            Aviso("Cada análise real é cobrada na sua conta da API. As fotos só são enviadas quando você escolhe Analisar.")
        }
        if (mostrarQr) {
            Column(Modifier.width(340.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Subtitulo("Cole a chave no celular")
                QrDoServidor(rememberServidorLocal(app))
                Paragrafo("Abra o link, role até \"Chave da API\" e toque em Enviar.")
            }
        }
    }
}
