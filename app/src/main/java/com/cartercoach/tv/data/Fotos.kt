package com.cartercoach.tv.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.cartercoach.tv.domain.ImagemPose
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.ByteArrayOutputStream
import java.io.File

enum class Pose(val chave: String, val rotulo: String, val instrucao: String) {
    FRENTE("frente", "Frente", "De frente para a câmera, braços levemente afastados do corpo."),
    LATERAL("lateral", "Lateral", "De lado (perfil direito), braços relaxados ao lado do corpo."),
    COSTAS("costas", "Costas", "De costas para a câmera, pés na largura do quadril."),
    ;

    companion object {
        fun porChave(c: String) = entries.firstOrNull { it.chave == c }
    }
}

/**
 * Fotos guardadas só no armazenamento interno do app (sem backup, sem nuvem).
 * Cada foto é reduzida para no máximo 1568 px no lado maior antes de salvar.
 */
class Fotos(context: Context) {

    private val pasta = File(context.filesDir, "fotos").apply { mkdirs() }

    private val _versao = MutableStateFlow(0)
    /** Muda a cada foto recebida, para a tela recarregar a prévia. */
    val versao: StateFlow<Int> = _versao.asStateFlow()

    fun arquivo(pose: Pose) = File(pasta, "${pose.chave}.jpg")

    fun existe(pose: Pose) = arquivo(pose).exists()

    fun todasPresentes() = Pose.entries.all { existe(it) }

    /** Decodifica, reduz e salva. Retorna false se os bytes não forem uma imagem. */
    fun salvar(pose: Pose, bytes: ByteArray): Boolean {
        val jpeg = reduzir(bytes) ?: return false
        arquivo(pose).writeBytes(jpeg)
        _versao.value++
        return true
    }

    fun apagarTodas() {
        Pose.entries.forEach { arquivo(it).delete() }
        _versao.value++
    }

    fun paraAnalise(): List<ImagemPose> = Pose.entries.filter { existe(it) }.map { ImagemPose(it.chave, arquivo(it).readBytes()) }

    fun bitmap(pose: Pose, maxLado: Int = 480): Bitmap? {
        val f = arquivo(pose)
        if (!f.exists()) return null
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f.path, opts)
        opts.inSampleSize = amostra(opts.outWidth, opts.outHeight, maxLado)
        opts.inJustDecodeBounds = false
        return BitmapFactory.decodeFile(f.path, opts)
    }

    private fun reduzir(bytes: ByteArray): ByteArray? {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        if (opts.outWidth <= 0 || opts.outHeight <= 0) return null
        opts.inSampleSize = amostra(opts.outWidth, opts.outHeight, MAX_LADO)
        opts.inJustDecodeBounds = false
        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: return null
        val escala = MAX_LADO.toFloat() / maxOf(bmp.width, bmp.height)
        val final = if (escala < 1f) {
            Bitmap.createScaledBitmap(bmp, (bmp.width * escala).toInt(), (bmp.height * escala).toInt(), true)
        } else bmp
        return ByteArrayOutputStream().use { out ->
            final.compress(Bitmap.CompressFormat.JPEG, 85, out)
            out.toByteArray()
        }
    }

    private fun amostra(w: Int, h: Int, alvo: Int): Int {
        var s = 1
        while (maxOf(w, h) / (s * 2) >= alvo) s *= 2
        return s
    }

    companion object {
        /** Lado máximo recomendado para imagens enviadas ao Claude. */
        const val MAX_LADO = 1568
    }
}
