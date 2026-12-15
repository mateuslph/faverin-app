package com.mlptech.faverin

import androidx.lifecycle.ViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.Collator
import java.util.Locale

data class ChecklistItem(
    val id: String = "",
    val titulo: String = "",
    val concluido: Boolean = false,
    val criadaEm: Long = System.currentTimeMillis()
)

data class ChecklistUiState(
    val novoTexto: String = "",
    val itens: List<ChecklistItem> = emptyList(),
    val itemEmEdicao: ChecklistItem? = null,
    val ordenarAlfanumerico: Boolean = false,
    val carregando: Boolean = false,
    val erroMensagem: String? = null
) {
    val itensPendentes: List<ChecklistItem> =
        itens.filter { !it.concluido }.aplicarOrdenacao(ordenarAlfanumerico)

    val itensVerificados: List<ChecklistItem> =
        itens.filter { it.concluido }.aplicarOrdenacao(ordenarAlfanumerico)

    val totalItens: Int = itens.size
    val totalConcluidos: Int = itens.count { it.concluido }
    val progresso: Float =
        if (totalItens == 0) 0f else totalConcluidos.toFloat() / totalItens
}

private val collatorPtBr: Collator = Collator.getInstance(Locale.forLanguageTag("pt-BR")).apply {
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

    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
    private var listenerRegistration: ListenerRegistration? = null

    private val _uiState = MutableStateFlow(ChecklistUiState())
    val uiState: StateFlow<ChecklistUiState> = _uiState.asStateFlow()

    private var ultimoItemRemovido: ChecklistItem? = null

    private fun colecaoTarefasUsuario() =
        auth.currentUser?.uid?.let { uid ->
            db.collection("usuarios").document(uid).collection("tarefas")
        }

    fun iniciarSincronizacao() {
        val colecao = colecaoTarefasUsuario() ?: return
        listenerRegistration?.remove()
        _uiState.update { it.copy(carregando = true, erroMensagem = null) }

        listenerRegistration = colecao
            .orderBy("criadaEm", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, erro ->
                if (erro != null) {
                    _uiState.update {
                        it.copy(
                            carregando = false,
                            erroMensagem = erro.localizedMessage ?: "Erro ao sincronizar tarefas."
                        )
                    }
                    return@addSnapshotListener
                }

                if (snapshot == null) {
                    _uiState.update { it.copy(carregando = false) }
                    return@addSnapshotListener
                }

                val listaAtualizada = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(ChecklistItem::class.java)?.copy(id = doc.id)
                }

                _uiState.update { estadoAtual ->
                    estadoAtual.copy(
                        itens = listaAtualizada,
                        carregando = false,
                        erroMensagem = null
                    )
                }
            }
    }

    fun pararSincronizacao() {
        listenerRegistration?.remove()
        listenerRegistration = null
        ultimoItemRemovido = null
        _uiState.value = ChecklistUiState()
    }

    fun limparErro() {
        _uiState.update { it.copy(erroMensagem = null) }
    }

    fun alternarOrdenacao() {
        _uiState.update { it.copy(ordenarAlfanumerico = !it.ordenarAlfanumerico) }
    }

    fun onTextoAlterado(texto: String) {
        _uiState.update { it.copy(novoTexto = texto) }
    }

    fun adicionarItem() {
        val colecao = colecaoTarefasUsuario() ?: return
        val textoLimpo = _uiState.value.novoTexto.trim()
        if (textoLimpo.isEmpty()) return

        _uiState.update { it.copy(novoTexto = "") }

        val docRef = colecao.document()
        val novoItem = ChecklistItem(
            id = docRef.id,
            titulo = textoLimpo,
            concluido = false,
            criadaEm = System.currentTimeMillis()
        )
        docRef.set(novoItem).addOnFailureListener { e ->
            _uiState.update { it.copy(erroMensagem = e.localizedMessage) }
        }
    }

    fun alternarConcluido(id: String) {
        val colecao = colecaoTarefasUsuario() ?: return
        val itemAtual = _uiState.value.itens.find { it.id == id } ?: return

        colecao.document(id)
            .update("concluido", !itemAtual.concluido)
            .addOnFailureListener { e ->
                _uiState.update { it.copy(erroMensagem = e.localizedMessage) }
            }
    }

    fun removerItem(id: String) {
        val colecao = colecaoTarefasUsuario() ?: return
        val itemAlvo = _uiState.value.itens.find { it.id == id } ?: return

        ultimoItemRemovido = itemAlvo
        if (_uiState.value.itemEmEdicao?.id == id) {
            _uiState.update { it.copy(itemEmEdicao = null) }
        }

        colecao.document(id)
            .delete()
            .addOnFailureListener { e ->
                _uiState.update { it.copy(erroMensagem = e.localizedMessage) }
            }
    }

    fun desfazerRemocao() {
        val colecao = colecaoTarefasUsuario() ?: return
        val itemParaRestaurar = ultimoItemRemovido ?: return
        ultimoItemRemovido = null

        colecao.document(itemParaRestaurar.id)
            .set(itemParaRestaurar)
            .addOnFailureListener { e ->
                _uiState.update { it.copy(erroMensagem = e.localizedMessage) }
            }
    }

    fun limparConcluidos() {
        val colecao = colecaoTarefasUsuario() ?: return
        val concluidos = _uiState.value.itens.filter { it.concluido }
        if (concluidos.isEmpty()) return

        concluidos.chunked(500).forEach { lote ->
            val batch = db.batch()
            lote.forEach { item ->
                batch.delete(colecao.document(item.id))
            }
            batch.commit().addOnFailureListener { e ->
                _uiState.update { it.copy(erroMensagem = e.localizedMessage) }
            }
        }
    }

    fun iniciarEdicao(item: ChecklistItem) {
        _uiState.update { it.copy(itemEmEdicao = item) }
    }

    fun cancelarEdicao() {
        _uiState.update { it.copy(itemEmEdicao = null) }
    }

    fun salvarEdicao(novoTitulo: String) {
        val colecao = colecaoTarefasUsuario() ?: return
        val textoLimpo = novoTitulo.trim()
        val itemAlvo = _uiState.value.itemEmEdicao ?: return

        _uiState.update { it.copy(itemEmEdicao = null) }

        if (textoLimpo.isNotEmpty() && textoLimpo != itemAlvo.titulo) {
            colecao.document(itemAlvo.id)
                .update("titulo", textoLimpo)
                .addOnFailureListener { e ->
                    _uiState.update { it.copy(erroMensagem = e.localizedMessage) }
                }
        }
    }

    override fun onCleared() {
        listenerRegistration?.remove()
        super.onCleared()
    }
}