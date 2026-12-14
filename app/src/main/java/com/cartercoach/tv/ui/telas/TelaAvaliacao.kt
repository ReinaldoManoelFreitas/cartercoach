package com.cartercoach.tv.ui.telas

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import com.cartercoach.tv.CarterApp
import com.cartercoach.tv.data.Pose
import com.cartercoach.tv.domain.ResultadoAnalise
import com.cartercoach.tv.domain.Seguranca
import com.cartercoach.tv.server.QrCode
import com.cartercoach.tv.server.ServidorLocal
import com.cartercoach.tv.ui.Navegador
import com.cartercoach.tv.ui.Tela
import com.cartercoach.tv.ui.componentes.Ambar
import com.cartercoach.tv.ui.componentes.Aviso
import com.cartercoach.tv.ui.componentes.BotaoTv
import com.cartercoach.tv.ui.componentes.Cartao
import com.cartercoach.tv.ui.componentes.CartaoLeitura
import com.cartercoach.tv.ui.componentes.Paragrafo
import com.cartercoach.tv.ui.componentes.Subtitulo
import com.cartercoach.tv.ui.componentes.Titulo
import com.cartercoach.tv.ui.componentes.Verde
import com.cartercoach.tv.ui.componentes.Vermelho
import com.cartercoach.tv.ui.componentes.focoInicial
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Liga o servidor local enquanto a tela estiver aberta e devolve o endereço (ou null sem rede). */
@Composable
fun rememberServidorLocal(app: CarterApp): String? {
    val servidor = remember {
        ServidorLocal(
            aoReceberFoto = { pose, bytes -> app.fotos.salvar(pose, bytes) },
            aoReceberChave = { app.configuracoes.salvarChave(it) },
        )
    }
    var url by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(servidor) { url = withContext(Dispatchers.IO) { runCatching { servidor.iniciar() }.getOrNull() } }
    DisposableEffect(servidor) { onDispose { Thread { servidor.parar() }.start() } }
    return url
}

@Composable
fun QrDoServidor(url: String?) {
    val qr = remember(url) { url?.let { QrCode.gerar(it, 420).asImageBitmap() } }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        if (qr != null) {
            Image(qr, "QR code para abrir a página no celular", Modifier.size(260.dp))
            Text(url.orEmpty(), color = Verde)
        } else {
            Paragrafo("Sem rede local. Conecte a TV ao Wi-Fi ou cabo para usar o celular.", cor = Vermelho)
        }
    }
}

@Composable
fun TelaAvaliacao(app: CarterApp, nav: Navegador) {
    val url = rememberServidorLocal(app)
    val versao by app.fotos.versao.collectAsState()
    val demo by app.configuracoes.modoDemo.collectAsState()
    val escopo = rememberCoroutineScope()
    var analisando by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf<String?>(null) }

    Row(Modifier.fillMaxSize().padding(horizontal = 48.dp, vertical = 32.dp), horizontalArrangement = Arrangement.spacedBy(32.dp)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Titulo("Avaliação por fotos")
            CartaoLeitura(Modifier.focoInicial()) {
                Subtitulo("Como tirar as fotos")
                Paragrafo("• Roupa justa (bermuda e top ou camiseta justa), descalço.")
                Paragrafo("• Corpo inteiro no quadro, da cabeça aos pés, câmera na altura do quadril a uns 2,5 m.")
                Paragrafo("• Fundo liso e boa luz. Postura natural, sem encolher a barriga.")
                Pose.entries.forEach { Paragrafo("• ${it.rotulo}: ${it.instrucao}") }
            }
            Aviso(Seguranca.NAO_E_DIAGNOSTICO)
            Aviso("As fotos ficam só nesta TV e são enviadas apenas para a API do Claude ao tocar em Analisar.")
            if (demo) Aviso("Modo demonstração: a análise usa uma resposta de exemplo e não envia as fotos.", Verde)

            Subtitulo("Fotos recebidas")
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Pose.entries.forEach { pose -> Previa(app, pose, versao) }
            }

            erro?.let { Paragrafo(it, cor = Vermelho) }
            Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                BotaoTv(
                    if (analisando) "Analisando..." else "Analisar",
                    {
                        if (analisando) return@BotaoTv
                        analisando = true; erro = null
                        escopo.launch {
                            val (r, id) = app.repositorio.analisar(app.api(), app.fotos.paraAnalise(), demo)
                            analisando = false
                            when (r) {
                                is ResultadoAnalise.Sucesso -> if (id != null) nav.substituir(Tela.Resultado(id))
                                is ResultadoAnalise.Falha -> erro = r.mensagem
                            }
                        }
                    },
                    Modifier.width(260.dp),
                    enabled = app.fotos.todasPresentes() && !analisando && versao >= 0,
                    destaque = true,
                )
                BotaoTv("Apagar fotos", { app.fotos.apagarTodas() }, enabled = !analisando)
            }
            if (!app.fotos.todasPresentes()) Paragrafo("Envie as 3 fotos pelo celular para liberar a análise.", cor = Ambar)
        }
        Column(Modifier.width(340.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Subtitulo("Aponte a câmera do celular")
            QrDoServidor(url)
            Paragrafo("Celular e TV precisam estar na mesma rede Wi-Fi.")
        }
    }
}

@Composable
private fun Previa(app: CarterApp, pose: Pose, versao: Int) {
    val bmp = remember(versao) { app.fotos.bitmap(pose, 400)?.asImageBitmap() }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(width = 150.dp, height = 220.dp).background(Cartao, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center,
        ) {
            if (bmp != null) Image(bmp, pose.rotulo, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
            else Text("aguardando", color = Ambar)
        }
        Text((if (bmp != null) "✔ " else "") + pose.rotulo)
    }
}
