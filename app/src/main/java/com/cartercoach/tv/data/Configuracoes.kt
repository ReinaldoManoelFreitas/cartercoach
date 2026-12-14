package com.cartercoach.tv.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Chave da API, modelo e modo demonstração, guardados em EncryptedSharedPreferences.
 * A chave nunca fica no código nem no repositório: é digitada na TV ou colada pela página do celular.
 */
@Suppress("DEPRECATION") // security-crypto 1.1.0 marca a API como obsoleta, mas é a biblioteca pedida
class Configuracoes(context: Context, modoDemoPadrao: Boolean) {

    private val prefs: SharedPreferences = EncryptedSharedPreferences.create(
        context,
        "carter_coach_seguro",
        MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
    )

    private val _chave = MutableStateFlow(prefs.getString(K_CHAVE, null))
    val chave: StateFlow<String?> = _chave.asStateFlow()

    private val _modelo = MutableStateFlow(prefs.getString(K_MODELO, null) ?: MODELO_PADRAO)
    val modelo: StateFlow<String> = _modelo.asStateFlow()

    private val _modoDemo = MutableStateFlow(prefs.getBoolean(K_DEMO, modoDemoPadrao))
    val modoDemo: StateFlow<Boolean> = _modoDemo.asStateFlow()

    fun salvarChave(valor: String) {
        val limpa = valor.trim()
        prefs.edit().putString(K_CHAVE, limpa).apply()
        _chave.value = limpa
    }

    fun apagarChave() {
        prefs.edit().remove(K_CHAVE).apply()
        _chave.value = null
    }

    fun salvarModelo(valor: String) {
        val m = valor.trim().ifBlank { MODELO_PADRAO }
        prefs.edit().putString(K_MODELO, m).apply()
        _modelo.value = m
    }

    fun salvarModoDemo(ativo: Boolean) {
        prefs.edit().putBoolean(K_DEMO, ativo).apply()
        _modoDemo.value = ativo
    }

    companion object {
        const val MODELO_PADRAO = "claude-sonnet-5-5"
        private const val K_CHAVE = "api_key"
        private const val K_MODELO = "modelo"
        private const val K_DEMO = "modo_demo"

        /** Mostra só o começo e o fim da chave. */
        fun mascarar(chave: String?): String =
            if (chave.isNullOrBlank()) "nenhuma chave salva"
            else if (chave.length <= 12) "••••"
            else chave.take(7) + "••••" + chave.takeLast(4)
    }
}
