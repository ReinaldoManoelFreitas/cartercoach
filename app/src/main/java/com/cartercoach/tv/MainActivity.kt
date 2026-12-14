package com.cartercoach.tv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.darkColorScheme
import com.cartercoach.tv.ui.Navegador
import com.cartercoach.tv.ui.Tela
import com.cartercoach.tv.ui.telas.TelaAvaliacao
import com.cartercoach.tv.ui.telas.TelaBiblioteca
import com.cartercoach.tv.ui.telas.TelaComoFazer
import com.cartercoach.tv.ui.telas.TelaConfiguracoes
import com.cartercoach.tv.ui.telas.TelaInicio
import com.cartercoach.tv.ui.telas.TelaOnboarding
import com.cartercoach.tv.ui.telas.TelaPlano
import com.cartercoach.tv.ui.telas.TelaPlayer
import com.cartercoach.tv.ui.telas.TelaProgresso
import com.cartercoach.tv.ui.telas.TelaResultado

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as CarterApp
        setContent { App(app) }
    }
}

private val Fundo = Color(0xFF101418)

@Composable
private fun App(app: CarterApp) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Color(0xFF7BE0A8),
            onPrimary = Color(0xFF0B2A1B),
            surface = Fundo,
            onSurface = Color(0xFFEEF1F5),
            background = Fundo,
        ),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RectangleShape,
            colors = SurfaceDefaults.colors(containerColor = Fundo, contentColor = Color(0xFFEEF1F5)),
        ) {
            val pilha = remember { mutableStateListOf<Tela>() }
            val nav = remember { Navegador(pilha) }

            LaunchedEffect(Unit) {
                if (pilha.isEmpty()) {
                    pilha.add(if (app.repositorio.perfilAgora() == null) Tela.Onboarding else Tela.Inicio)
                }
            }
            BackHandler(enabled = pilha.size > 1) { nav.voltar() }

            Box(Modifier.fillMaxSize()) {
                when (val tela = pilha.lastOrNull()) {
                    null -> Unit
                    Tela.Onboarding -> TelaOnboarding(app, nav)
                    Tela.Inicio -> TelaInicio(app, nav)
                    Tela.Avaliacao -> TelaAvaliacao(app, nav)
                    is Tela.Resultado -> TelaResultado(app, nav, tela.avaliacaoId)
                    Tela.Plano -> TelaPlano(app, nav)
                    Tela.Player -> TelaPlayer(app, nav)
                    Tela.Progresso -> TelaProgresso(app, nav)
                    Tela.Configuracoes -> TelaConfiguracoes(app, nav)
                    Tela.Biblioteca -> TelaBiblioteca(nav)
                    is Tela.ComoFazer -> key(tela.exercicioId) { TelaComoFazer(nav, tela.exercicioId) }
                }
            }
        }
    }
}
