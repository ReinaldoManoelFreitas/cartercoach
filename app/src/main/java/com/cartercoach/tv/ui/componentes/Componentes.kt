package com.cartercoach.tv.ui.componentes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.text.input.ImeAction
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Surface
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import kotlinx.coroutines.delay

val Verde = Color(0xFF7BE0A8)
val Ambar = Color(0xFFFFC46B)
val Vermelho = Color(0xFFFF8A80)
val Cartao = Color(0xFF1C2329)
val Foco = Color(0xFFFFFFFF)

/** Pede o foco do D-pad para este elemento assim que a tela abre. */
@Composable
fun Modifier.focoInicial(): Modifier {
    val fr = remember { FocusRequester() }
    var focou by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        // Tenta algumas vezes: logo após uma troca de tela o elemento pode ainda não estar pronto
        repeat(6) { tentativa ->
            delay(80L * (tentativa + 1))
            if (focou) return@LaunchedEffect
            runCatching { fr.requestFocus() }
        }
    }
    return this.focusRequester(fr).onFocusChanged { if (it.isFocused || it.hasFocus) focou = true }
}

@Composable
fun Titulo(texto: String, modifier: Modifier = Modifier) {
    Text(texto, modifier = modifier.padding(bottom = 12.dp), fontSize = 34.sp, fontWeight = FontWeight.Bold, color = Verde)
}

@Composable
fun Subtitulo(texto: String, modifier: Modifier = Modifier, cor: Color = MaterialTheme.colorScheme.onSurface) {
    Text(texto, modifier = modifier.padding(top = 8.dp, bottom = 6.dp), fontSize = 24.sp, fontWeight = FontWeight.SemiBold, color = cor)
}

@Composable
fun Paragrafo(texto: String, modifier: Modifier = Modifier, cor: Color = MaterialTheme.colorScheme.onSurface) {
    Text(texto, modifier = modifier.padding(vertical = 3.dp), fontSize = 19.sp, color = cor, lineHeight = 26.sp)
}

/** Botão grande de TV. Foco visível: escala + borda branca (padrão do tv-material) */
@Composable
fun BotaoTv(texto: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, destaque: Boolean = false) {
    Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        colors = if (destaque) ButtonDefaults.colors(
            containerColor = Color(0xFF2F6F4F), contentColor = Color.White,
            focusedContainerColor = Color(0xFFB9F2CF), focusedContentColor = Color(0xFF0E2A1B),
        )
        else ButtonDefaults.colors(),
        border = ButtonDefaults.border(
            focusedBorder = androidx.tv.material3.Border(androidx.compose.foundation.BorderStroke(3.dp, Foco)),
        ),
    ) {
        Text(texto, fontSize = 20.sp)
    }
}

/** Alternador para listas de opções (equipamentos, dias): mostra ✓ quando ligado. */
@Composable
fun Alternador(texto: String, ligado: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    BotaoTv(texto = (if (ligado) "✓ " else "○ ") + texto, onClick = onToggle, modifier = modifier, destaque = ligado)
}

/** Seletor numérico para o controle remoto: botões − e +, sem teclado. */
@Composable
fun Seletor(rotulo: String, valor: String, menos: () -> Unit, mais: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier = modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(rotulo, fontSize = 20.sp, modifier = Modifier.width(260.dp))
        BotaoTv("−", menos)
        Text(valor, fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(140.dp).padding(horizontal = 12.dp))
        BotaoTv("+", mais)
    }
}

/**
 * Campo de texto para controle remoto: com foco ele só mostra a borda (o D-pad continua navegando);
 * o OK do controle entra no modo de edição e abre o teclado da TV; "Concluído" ou Voltar sai.
 */
@Composable
fun CampoTexto(
    valor: String,
    aoMudar: (String) -> Unit,
    dica: String,
    modifier: Modifier = Modifier,
    senha: Boolean = false,
) {
    var editando by remember { mutableStateOf(false) }
    var voltarFoco by remember { mutableStateOf(false) }
    val frCampo = remember { FocusRequester() }
    val frCaixa = remember { FocusRequester() }
    val forma = RoundedCornerShape(10.dp)

    if (!editando) {
        Surface(
            onClick = { editando = true },
            modifier = modifier.fillMaxWidth().focusRequester(frCaixa),
            shape = ClickableSurfaceDefaults.shape(forma),
            colors = ClickableSurfaceDefaults.colors(containerColor = Cartao, focusedContainerColor = Cartao),
            border = ClickableSurfaceDefaults.border(
                border = Border(BorderStroke(1.dp, Color.Gray), shape = forma),
                focusedBorder = Border(BorderStroke(3.dp, Foco), shape = forma),
            ),
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        ) {
            val mostrado = when {
                valor.isEmpty() -> dica
                senha -> "•".repeat(valor.length.coerceAtMost(24))
                else -> valor
            }
            Text(
                mostrado + if (valor.isEmpty()) "" else "   (OK para editar)",
                color = if (valor.isEmpty()) Color.Gray else Color.White,
                fontSize = 20.sp,
                modifier = Modifier.padding(14.dp),
            )
        }
    } else {
        LaunchedEffect(Unit) { runCatching { frCampo.requestFocus() } }
        var jaFocou by remember { mutableStateOf(false) }
        Box(
            modifier = modifier
                .fillMaxWidth()
                .background(Cartao, forma)
                .border(3.dp, Verde, forma)
                .padding(14.dp),
        ) {
            BasicTextField(
                value = valor,
                onValueChange = aoMudar,
                singleLine = true,
                textStyle = TextStyle(color = Color.White, fontSize = 20.sp),
                cursorBrush = SolidColor(Verde),
                visualTransformation = if (senha) PasswordVisualTransformation() else VisualTransformation.None,
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (senha) KeyboardType.Password else KeyboardType.Text,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { voltarFoco = true; editando = false }),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(frCampo)
                    .onFocusChanged {
                        if (it.isFocused) jaFocou = true
                        else if (jaFocou) editando = false
                    },
            )
        }
    }
    // Ao concluir a edição, devolve o foco para a caixa, para o D-pad seguir de onde estava
    LaunchedEffect(editando, voltarFoco) {
        if (!editando && voltarFoco) {
            voltarFoco = false
            runCatching { frCaixa.requestFocus() }
        }
    }
}

/**
 * Cartão de leitura focável: permite rolar telas longas só com o D-pad,
 * já que o foco passa por cada cartão e a lista acompanha.
 */
@Composable
fun CartaoLeitura(modifier: Modifier = Modifier, borda: Color = Color.Transparent, conteudo: @Composable ColumnScope.() -> Unit) {
    var focado by remember { mutableStateOf(false) }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .onFocusChanged { focado = it.isFocused }
            .focusable()
            .background(Cartao, RoundedCornerShape(12.dp))
            .border(if (focado) 3.dp else 1.dp, if (focado) Foco else borda, RoundedCornerShape(12.dp))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        content = conteudo,
    )
}

/** Faixa de aviso fixo (segurança). */
@Composable
fun Aviso(texto: String, cor: Color = Ambar) {
    Text(texto, color = cor, fontSize = 17.sp, modifier = Modifier.padding(vertical = 4.dp))
}
