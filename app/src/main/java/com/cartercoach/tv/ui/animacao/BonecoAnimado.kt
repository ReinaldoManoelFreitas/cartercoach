package com.cartercoach.tv.ui.animacao

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

private val Vermelho = Color(0xFFFF2929)
private val VermelhoLegenda = Color(0xFFFF7777)
private val CinzaClaro = Color(0xFFF2F2F2)
private val CinzaCorpo = Color(0xFFD9D9D9)
private val CinzaSombra = Color(0xFF8F8F8F)
private val CinzaObjeto = Color(0xFF34373D)
private val BrushFundo = Brush.radialGradient(listOf(Color(0xFF2A2A2E), Color(0xFF0A0A0C)))
private val BrushCorpo = Brush.verticalGradient(listOf(CinzaClaro, CinzaCorpo, CinzaSombra))
private val BrushLonge = Brush.verticalGradient(listOf(Color(0xFFAAAAAA), Color(0xFF989898), Color(0xFF646464)))
private data class CacheHalo(val paint: android.graphics.Paint, val retangulo: android.graphics.RectF)

/** Animação vetorial do exercício, sem foco para que o D-pad passe direto. */
@Composable
fun BonecoAnimado(exercicioId: String, modifier: Modifier = Modifier) {
    val demo = Demonstracoes.de(exercicioId)
    val paintCache = remember { List(10) {
        CacheHalo(android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            maskFilter = android.graphics.BlurMaskFilter(3f, android.graphics.BlurMaskFilter.Blur.NORMAL)
        }, android.graphics.RectF())
    } }
    val caminhoTronco = remember { Path() }
    Box(modifier) {
        if (demo == null) {
            Text("Sem animação", Modifier.align(Alignment.Center), color = Color.Gray)
            return@Box
        }
        var ms by remember(exercicioId) { mutableLongStateOf(0L) }
        LaunchedEffect(exercicioId) {
            val inicio = withFrameMillis { it }
            while (true) withFrameMillis { ms = it - inicio }
        }
        Canvas(Modifier.fillMaxSize().padding(12.dp)) {
            drawRect(BrushFundo)
            val q = Cinematica.quadroNoTempo(demo, ms)
            desenhar(demo, Cinematica.resolver(q), q.frente, ms, paintCache, caminhoTronco)
        }
        demo.legenda?.let {
            Text(it, Modifier.align(Alignment.TopStart).padding(12.dp), color = Color(0xFFAAB4C0), fontSize = 16.sp)
        }
        if (demo.sustentacao) {
            Text("Segure a posição", Modifier.align(Alignment.TopEnd).padding(12.dp), color = Color(0xFFFFC46B), fontSize = 16.sp)
        }
        if (demo.musculos.isNotEmpty()) {
            Text(
                demo.musculos.joinToString(" · ") { it.nome },
                Modifier.align(Alignment.BottomStart).padding(12.dp),
                color = VermelhoLegenda,
                fontSize = 16.sp,
                maxLines = 2,
            )
        }
    }
}

private fun DrawScope.desenhar(d: Demonstracao, e: Esqueleto, frente: Boolean, ms: Long, cache: List<CacheHalo>, tronco: Path) {
    val lado = minOf(size.width, size.height)
    val k = lado / 100f
    val origem = Offset((size.width - lado) / 2f, (size.height - lado) / 2f)
    fun o(pt: Ponto) = origem + Offset(pt.x * k, pt.y * k)
    fun largura(a: Ponto, b: Ponto, esp: Float, cor: Color, escuro: Boolean = false) {
        val pincel = if (escuro) BrushLonge else BrushCorpo
        drawLine(pincel, o(a), o(b), esp * k, cap = StrokeCap.Round)
    }
    fun linha(a: Ponto, b: Ponto, cor: Color = CinzaObjeto, esp: Float = 2.5f) = drawLine(cor, o(a), o(b), esp * k, cap = StrokeCap.Round)
    val peAbertura = abs(e.pe1.x - e.pe2.x).coerceAtLeast(10f)
    drawOval(Color.Black.copy(alpha = 0.35f), Offset(o(e.quadril).x - peAbertura * k, o(p(0, Medidas.CHAO)).y - 2 * k), Size(peAbertura * 2 * k, 5 * k))
    d.objetos.forEach { obj ->
        when (obj) {
            is Objeto.Bloco -> drawRoundRect(CinzaObjeto, o(p(obj.x, obj.y)), Size(obj.l * k, obj.a * k), androidx.compose.ui.geometry.CornerRadius(1.5f * k))
            is Objeto.Linha -> linha(obj.a, obj.b, CinzaObjeto, obj.espessura)
            is Objeto.Barra -> drawCircle(Color(0xFF85888C), 2.5f * k, o(obj.centro))
            is Objeto.Corda -> Unit
        }
    }
    val corLonge = !frente
    largura(e.ombro, e.cotovelo2, 4.3f, CinzaCorpo, corLonge); largura(e.cotovelo2, e.mao2, 3.6f, CinzaCorpo, corLonge)
    largura(e.quadril, e.joelho2, 7f, CinzaCorpo, corLonge); largura(e.joelho2, e.pe2, 5f, CinzaCorpo, corLonge)

    // Tórax e cintura formam uma silhueta contínua com volume suave.
    val eixo = e.ombro - e.quadril
    val n = eixo.comprimento().coerceAtLeast(0.01f)
    val nx = -eixo.y / n
    val ny = eixo.x / n
    tronco.reset()
    tronco.apply {
        moveTo(o(e.quadril).x - nx * 5f * k, o(e.quadril).y - ny * 5f * k)
        lineTo(o(e.ombro).x - nx * 8f * k, o(e.ombro).y - ny * 8f * k)
        lineTo(o(e.ombro).x + nx * 8f * k, o(e.ombro).y + ny * 8f * k)
        lineTo(o(e.quadril).x + nx * 5f * k, o(e.quadril).y + ny * 5f * k)
        close()
    }
    drawPath(tronco, BrushCorpo)
    drawOval(BrushCorpo, Offset(o(e.cabeca).x - 4.5f * k, o(e.cabeca).y - 5.5f * k), Size(9 * k, 11 * k))
    // Shorts escuros cobrindo a articulação do quadril.
    drawOval(CinzaObjeto, Offset(o(e.quadril).x - 7 * k, o(e.quadril).y - 3 * k), Size(14 * k, 8 * k))
    largura(e.quadril, e.joelho1, 7f, CinzaCorpo); largura(e.joelho1, e.pe1, 5f, CinzaCorpo)
    largura(e.ombro, e.cotovelo1, 4.3f, CinzaCorpo); largura(e.cotovelo1, e.mao1, 3.6f, CinzaCorpo)
    listOf(e.pe1, e.pe2).forEach { drawRoundRect(Color(0xFFE8E8E8), Offset(o(it).x - 3 * k, o(it).y - 2 * k), Size(7 * k, 3 * k), androidx.compose.ui.geometry.CornerRadius(1.5f * k)) }

    // Halos de músculo e marcas vermelhas acompanham as juntas resolvidas pela cinemática.
    val pulso = 0.47f + 0.15f * sin(2.0 * PI * (ms % 1200L) / 1200.0).toFloat()
    d.musculos.forEach { musculo ->
        val (centro, raioX, raioY) = when (musculo) {
            Musculo.ABDOMEN -> Triple((e.ombro + e.quadril) * 0.66f, 3.4f, 5.5f)
            Musculo.OBLIQUOS -> Triple((e.ombro + e.quadril) * 0.58f + Ponto(3f, 0f), 2.2f, 5f)
            Musculo.PEITORAL -> Triple((e.ombro * 0.75f + e.quadril * 0.25f), 5.5f, 3f)
            Musculo.OMBROS, Musculo.BRACOS -> Triple((e.ombro + e.cotovelo1) * 0.5f, 3f, 5f)
            Musculo.COSTAS -> Triple((e.ombro * 0.35f + e.quadril * 0.65f) + Ponto(-3f, 0f), 2.4f, 6f)
            Musculo.GLUTEOS -> Triple(e.quadril + Ponto(0f, 3f), 5f, 3.5f)
            Musculo.QUADRICEPS -> Triple((e.quadril + e.joelho1) * 0.5f + Ponto(2f, 0f), 3.4f, 5.5f)
            Musculo.POSTERIORES -> Triple((e.quadril + e.joelho1) * 0.5f + Ponto(-2f, 0f), 2.8f, 5.5f)
            Musculo.PANTURRILHAS -> Triple((e.joelho1 + e.pe1) * 0.52f, 2.7f, 4.5f)
        }
        val ponto = o(centro)
        val area = Size(raioX * 2 * k, raioY * 2 * k)
        val topo = Offset(ponto.x - area.width / 2, ponto.y - area.height / 2)
        val halo = cache[musculo.ordinal]
        halo.paint.color = android.graphics.Color.argb((pulso * 255).toInt(), 255, 35, 35)
        halo.retangulo.set(topo.x, topo.y, topo.x + area.width, topo.y + area.height)
        drawContext.canvas.nativeCanvas.drawOval(halo.retangulo, halo.paint)
        drawOval(Vermelho, topo + Offset(area.width * 0.15f, area.height * 0.15f), Size(area.width * 0.7f, area.height * 0.7f))
    }
    d.objetos.filterIsInstance<Objeto.Corda>().forEach { linha(it.ancora, e.mao1, Color(0xFF77736E), 1.6f) }
}
