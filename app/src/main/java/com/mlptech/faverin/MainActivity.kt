package com.mlptech.faverin

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.launch

private const val WEB_CLIENT_ID = "309014097455-1ivlb9cn7d14a08b22ne59elhua07bp7.apps.googleusercontent.com"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    FaverInApp()
                }
            }
        }
    }
}

@Composable
fun FaverInApp(viewModel: ChecklistViewModel = viewModel()) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val authManager = remember { GoogleAuthManager(context, WEB_CLIENT_ID) }

    var usuarioLogado by remember { mutableStateOf<FirebaseUser?>(authManager.usuarioAtual) }
    var autenticando by remember { mutableStateOf(false) }
    var erroLogin by remember { mutableStateOf<String?>(null) }

    // Inicia ou encerra a sincronização em tempo real automaticamente conforme o login
    LaunchedEffect(usuarioLogado?.uid) {
        if (usuarioLogado != null) {
            viewModel.iniciarSincronizacao()
        } else {
            viewModel.pararSincronizacao()
        }
    }

    val usuario = usuarioLogado
    if (usuario == null) {
        TelaLoginGoogle(
            carregando = autenticando,
            mensagemErro = erroLogin,
            onEntrarClick = {
                scope.launch {
                    autenticando = true
                    erroLogin = null
                    authManager.entrarComGoogle()
                        .onSuccess { user ->
                            usuarioLogado = user
                        }
                        .onFailure { erro ->
                            erroLogin = erro.localizedMessage ?: "Falha ao autenticar com o Google."
                        }
                    autenticando = false
                }
            }
        )
    } else {
        TelaChecklistNuvem(
            usuario = usuario,
            viewModel = viewModel,
            onSairClick = {
                scope.launch {
                    viewModel.pararSincronizacao()
                    authManager.sair()
                    usuarioLogado = null
                }
            }
        )
    }
}

@Composable
fun TelaLoginGoogle(
    carregando: Boolean,
    mensagemErro: String?,
    onEntrarClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.CloudDone,
            contentDescription = null,
            modifier = Modifier.size(72.dp),
            tint = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "FaverIn",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Sincronize suas tarefas na nuvem e acesse em qualquer dispositivo.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(32.dp))

        if (carregando) {
            CircularProgressIndicator()
        } else {
            Button(
                onClick = onEntrarClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("Entrar com Google", style = MaterialTheme.typography.titleMedium)
            }
        }

        if (mensagemErro != null) {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = mensagemErro,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TelaChecklistNuvem(
    usuario: FirebaseUser,
    viewModel: ChecklistViewModel,
    onSairClick: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val teclado = LocalSoftwareKeyboardController.current

    // Exibe erros vindos do Firestore (ex.: regras de segurança ou rede)
    LaunchedEffect(uiState.erroMensagem) {
        val mensagem = uiState.erroMensagem ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(mensagem)
        viewModel.limparErro()
    }

    // Diálogo de edição de item
    uiState.itemEmEdicao?.let { item ->
        var textoEditado by remember(item.id) { mutableStateOf(item.titulo) }
        AlertDialog(
            onDismissRequest = viewModel::cancelarEdicao,
            title = { Text("Editar tarefa") },
            text = {
                OutlinedTextField(
                    value = textoEditado,
                    onValueChange = { textoEditado = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = { viewModel.salvarEdicao(textoEditado) }) {
                    Text("Salvar")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelarEdicao) {
                    Text("Cancelar")
                }
            }
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("FaverIn", fontWeight = FontWeight.Bold)
                        Text(
                            text = usuario.displayName ?: usuario.email.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::alternarOrdenacao) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Sort,
                            contentDescription = "Ordenar A-Z",
                            tint = if (uiState.ordenarAlfanumerico) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                    IconButton(onClick = onSairClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = "Sair da conta"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            // Campo para adicionar nova tarefa
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = uiState.novoTexto,
                    onValueChange = viewModel::onTextoAlterado,
                    placeholder = { Text("Nova tarefa...") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            viewModel.adicionarItem()
                            teclado?.hide()
                        }
                    ),
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        viewModel.adicionarItem()
                        teclado?.hide()
                    }
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Adicionar")
                }
            }

            // Barra de progresso
            if (uiState.totalItens > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Progresso: ${uiState.totalConcluidos}/${uiState.totalItens}",
                        style = MaterialTheme.typography.labelMedium
                    )
                    if (uiState.totalConcluidos > 0) {
                        TextButton(onClick = viewModel::limparConcluidos) {
                            Text("Limpar concluídos")
                        }
                    }
                }
                LinearProgressIndicator(
                    progress = { uiState.progresso },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            if (uiState.carregando) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(uiState.itensPendentes, key = { it.id }) { item ->
                        LinhaTarefa(
                            item = item,
                            onAlternar = { viewModel.alternarConcluido(item.id) },
                            onEditar = { viewModel.iniciarEdicao(item) },
                            onRemover = {
                                viewModel.removerItem(item.id)
                                scope.launch {
                                    val acao = snackbarHostState.showSnackbar(
                                        message = "Tarefa removida",
                                        actionLabel = "Desfazer",
                                        duration = SnackbarDuration.Short
                                    )
                                    if (acao == SnackbarResult.ActionPerformed) {
                                        viewModel.desfazerRemocao()
                                    }
                                }
                            }
                        )
                    }

                    if (uiState.itensVerificados.isNotEmpty()) {
                        item {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                            Text(
                                text = "Concluídas (${uiState.itensVerificados.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        items(uiState.itensVerificados, key = { it.id }) { item ->
                            LinhaTarefa(
                                item = item,
                                onAlternar = { viewModel.alternarConcluido(item.id) },
                                onEditar = { viewModel.iniciarEdicao(item) },
                                onRemover = {
                                    viewModel.removerItem(item.id)
                                    scope.launch {
                                        val acao = snackbarHostState.showSnackbar(
                                            message = "Tarefa removida",
                                            actionLabel = "Desfazer",
                                            duration = SnackbarDuration.Short
                                        )
                                        if (acao == SnackbarResult.ActionPerformed) {
                                            viewModel.desfazerRemocao()
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LinhaTarefa(
    item: ChecklistItem,
    onAlternar: () -> Unit,
    onEditar: () -> Unit,
    onRemover: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onAlternar)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = item.concluido,
                onCheckedChange = { onAlternar() }
            )
            Text(
                text = item.titulo,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp),
                textDecoration = if (item.concluido) TextDecoration.LineThrough else null,
                color = if (item.concluido) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )
            IconButton(onClick = onEditar) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Editar",
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(onClick = onRemover) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Remover",
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}