package com.mlptech.faverin

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.Collator
import java.util.Locale

data class ChecklistUiState(
    val novoTexto: String = "",
    val itens: List<ChecklistItem> = listOf(
        ChecklistItem(id = 1L, titulo = "Configurar projeto no Android Studio", concluido = true),
        ChecklistItem(id = 2L, titulo = "Testar checklist no emulador ou celular")
    ),
    val itemEmEdicao: ChecklistItem? = null,
    val ordenarAlfanumerico: Boolean = false
) {
    val itensPendentes: List<ChecklistItem>
        get() = itens.filter { !it.concluido }.aplicarOrdenacao(ordenarAlfanumerico)

    val itensVerificados: List<ChecklistItem>
        get() = itens.filter { it.concluido }.aplicarOrdenacao(ordenarAlfanumerico)

    val totalItens: Int get() = itens.size
    val totalConcluidos: Int get() = itens.count { it.concluido }
    val progresso: Float
        get() = if (totalItens == 0) 0f else totalConcluidos.toFloat() / totalItens
}

private val collatorPtBr: Collator = Collator.getInstance(Locale("pt", "BR")).apply {
    strength = Collator.PRIMARY
}

private val regexPartes = Regex("(\\d+|\\D+)")

private fun List<ChecklistItem>.aplicarOrdenacao(ativo: Boolean): List<ChecklistItem> {
    if (!ativo) return this
    return sortedWith { a, b -> compararAlfanumericoNatural(a.titulo, b.titulo) }
}

private fun compararAlfanumericoNatural(textoA: String, textoB: String): Int {
    val partesA = regexPartes.findAll(textoA.trim()).map { it.value }.toList()
    val partesB = regexPartes.findAll(textoB.trim()).map { it.value }.toList()

    val limite = minOf(partesA.size, partesB.size)
    for (i in 0 until limite) {
        val pA = partesA[i]
        val pB = partesB[i]

        val numA = pA.toBigIntegerOrNull()
        val numB = pB.toBigIntegerOrNull()

        val resultado = if (numA != null && numB != null) {
            numA.compareTo(numB)
        } else {
            collatorPtBr.compare(pA, pB)
        }

        if (resultado != 0) return resultado
    }
    return partesA.size.compareTo(partesB.size)
}

class ChecklistViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(ChecklistUiState())
    val uiState: StateFlow<ChecklistUiState> = _uiState.asStateFlow()

    private var ultimoItemRemovido: ChecklistItem? = null
    private var ultimoIndiceRemovido: Int = -1

    fun alternarOrdenacao() {
        _uiState.update { it.copy(ordenarAlfanumerico = !it.ordenarAlfanumerico) }
    }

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
                itens = listOf(novoItem) + estadoAtual.itens,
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
        val listaAtual = _uiState.value.itens
        val indice = listaAtual.indexOfFirst { it.id == id }
        if (indice == -1) return

        ultimoItemRemovido = listaAtual[indice]
        ultimoIndiceRemovido = indice

        _uiState.update { estadoAtual ->
            estadoAtual.copy(
                itens = estadoAtual.itens.filterNot { it.id == id }
            )
        }
    }

    fun desfazerRemocao() {
        val itemParaRestaurar = ultimoItemRemovido ?: return
        val indiceOriginal = ultimoIndiceRemovido

        ultimoItemRemovido = null
        ultimoIndiceRemovido = -1

        _uiState.update { estadoAtual ->
            val novaLista = estadoAtual.itens.toMutableList()
            val posicaoSegura = indiceOriginal.coerceIn(0, novaLista.size)
            novaLista.add(posicaoSegura, itemParaRestaurar)
            estadoAtual.copy(itens = novaLista)
        }
    }

    fun limparConcluidos() {
        _uiState.update { estadoAtual ->
            estadoAtual.copy(
                itens = estadoAtual.itens.filterNot { it.concluido }
            )
        }
    }

    fun iniciarEdicao(item: ChecklistItem) {
        _uiState.update { it.copy(itemEmEdicao = item) }
    }

    fun cancelarEdicao() {
        _uiState.update { it.copy(itemEmEdicao = null) }
    }

    fun salvarEdicao(novoTitulo: String) {
        val textoLimpo = novoTitulo.trim()
        val itemAlvo = _uiState.value.itemEmEdicao ?: return

        if (textoLimpo.isNotEmpty()) {
            _uiState.update { estadoAtual ->
                estadoAtual.copy(
                    itens = estadoAtual.itens.map { item ->
                        if (item.id == itemAlvo.id) item.copy(titulo = textoLimpo) else item
                    },
                    itemEmEdicao = null
                )
            }
        } else {
            cancelarEdicao()
        }
    }
}