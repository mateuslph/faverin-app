package com.mlptech.faverin

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ChecklistUiState(
    val novoTexto: String = "",
    val itens: List<ChecklistItem> = listOf(
        ChecklistItem(id = 1L, titulo = "Configurar projeto no Android Studio", concluido = true),
        ChecklistItem(id = 2L, titulo = "Testar checklist no emulador ou celular")
    )
) {
    val totalItens: Int get() = itens.size
    val totalConcluidos: Int get() = itens.count { it.concluido }
    val progresso: Float
        get() = if (totalItens == 0) 0f else totalConcluidos.toFloat() / totalItens
}

class ChecklistViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(ChecklistUiState())
    val uiState: StateFlow<ChecklistUiState> = _uiState.asStateFlow()

    fun onTextoAlterado(texto: String) {
        _uiState.update { it.copy(novoTexto = texto) }
    }

    fun adicionarItem() {
        val textoLimpo = _uiState.value.novoTexto.trim()
        if (textoLimpo.isEmpty()) return

        val novoItem = ChecklistItem(
            id = System.currentTimeMillis(),
            titulo = textoLimpo
        )

        _uiState.update { estadoAtual ->
            estadoAtual.copy(
                itens = listOf(novoItem) + estadoAtual.itens, // Novos itens entram no topo
                novoTexto = ""
            )
        }
    }

    fun alternarConcluido(id: Long) {
        _uiState.update { estadoAtual ->
            estadoAtual.copy(
                itens = estadoAtual.itens.map { item ->
                    if (item.id == id) item.copy(concluido = !item.concluido) else item
                }
            )
        }
    }

    fun removerItem(id: Long) {
        _uiState.update { estadoAtual ->
            estadoAtual.copy(
                itens = estadoAtual.itens.filterNot { it.id == id }
            )
        }
    }

    fun limparConcluidos() {
        _uiState.update { estadoAtual ->
            estadoAtual.copy(
                itens = estadoAtual.itens.filterNot { it.concluido }
            )
        }
    }
}