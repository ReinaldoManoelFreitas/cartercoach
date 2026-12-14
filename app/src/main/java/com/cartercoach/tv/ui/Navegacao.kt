package com.cartercoach.tv.ui

import androidx.compose.runtime.snapshots.SnapshotStateList

sealed interface Tela {
    data object Onboarding : Tela
    data object Inicio : Tela
    data object Avaliacao : Tela
    data class Resultado(val avaliacaoId: Long) : Tela
    data object Plano : Tela
    data object Player : Tela
    data object Progresso : Tela
    data object Configuracoes : Tela
    data object Biblioteca : Tela
    data class ComoFazer(val exercicioId: String) : Tela
}

/** Pilha de telas simples; o botão Voltar do controle desempilha. */
class Navegador(private val pilha: SnapshotStateList<Tela>) {
    fun ir(t: Tela) { pilha.add(t) }
    fun voltar() { if (pilha.size > 1) pilha.removeAt(pilha.lastIndex) }
    fun substituirTudo(t: Tela) { pilha.clear(); pilha.add(t) }
    fun substituir(t: Tela) { if (pilha.isNotEmpty()) pilha.removeAt(pilha.lastIndex); pilha.add(t) }
}
