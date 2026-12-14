package com.cartercoach.tv

import android.app.Application
import com.cartercoach.tv.api.ClaudeApi
import com.cartercoach.tv.api.MockCoachApi
import com.cartercoach.tv.data.BancoCoach
import com.cartercoach.tv.data.Configuracoes
import com.cartercoach.tv.data.Fotos
import com.cartercoach.tv.data.Repositorio
import com.cartercoach.tv.domain.CoachApi
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch

/** Contêiner simples de dependências (um único usuário, sem framework de injeção). */
class CarterApp : Application() {

    lateinit var repositorio: Repositorio
        private set
    lateinit var configuracoes: Configuracoes
        private set
    lateinit var fotos: Fotos
        private set

    private val apiReal by lazy { ClaudeApi(chave = { configuracoes.chave.value }, modelo = { configuracoes.modelo.value }) }
    private val apiMock = MockCoachApi()

    /** No modo demonstração nenhuma chamada paga é feita. */
    fun api(): CoachApi = if (configuracoes.modoDemo.value) apiMock else apiReal

    override fun onCreate() {
        super.onCreate()
        repositorio = Repositorio(BancoCoach.criar(this).dao())
        // Builds de debug começam em modo demonstração para não gastar créditos sem querer
        configuracoes = Configuracoes(this, modoDemoPadrao = BuildConfig.DEBUG)
        fotos = Fotos(this)
        // Planos salvos com exercícios que saíram do catálogo viram o plano padrão novo
        MainScope().launch { repositorio.atualizarPlanoSeAntigo() }
    }
}
