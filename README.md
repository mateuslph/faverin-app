# ✅ FaverIn

Aplicativo Android nativo de checklist e gerenciamento de tarefas desenvolvido em **Kotlin** com **Jetpack Compose** e **Material Design 3**. O projeto adota arquitetura **MVVM** com fluxo unidirecional de dados (*Unidirectional Data Flow*), garantindo sobrevivência de estado a mudanças de configuração (rotação de tela) e interface reativa.

---

## ✨ Principais Funcionalidades

- 📋 **Organização em Seções Permanentes:** Separação dinâmica das tarefas em dois contêineres fixos com contadores em tempo real: **Pendente** (a fazer) e **Verificado** (concluídas).
- 📊 **Indicador de Progresso Animado:** Card superior com cálculo percentual e barra de progresso (`LinearProgressIndicator`) animada conforme a conclusão das tarefas.
- 🔤 **Ordenação Alfanumérica Natural (`A–Z`):** Filtro alternável (`FilterChip`) utilizando `Collator` (`pt-BR`) e separação léxica de blocos numéricos (ex.: `"Item 2"` antes de `"Item 10"`), preservando a ordem original de inserção para restauração imediata.
- ✏️ **Edição Inline via Diálogo:** Edição rápida de tarefas existentes por toque no botão dedicado ou toque longo (`combinedClickable`) com foco automático no campo de texto.
- 🗑️ **Gestos e Recuperação (`Swipe-to-Dismiss` + `Snackbar`):** Exclusão por deslize horizontal (`SwipeToDismissBox`) acompanhada de `Snackbar` interativa com ação **Desfazer**, restaurando o item no índice original da lista.
- 🧹 **Limpeza em Lote:** Ação rápida na barra superior para remover todas as tarefas concluídas de uma só vez.

---

## 🛠️ Stack Tecnológica e Dependências

| Camada / Recurso | Tecnologia | Versão / Especificação |
| :--- | :--- | :--- |
| 🟣 **Linguagem** | Kotlin | `2.2.10` |
| 🎨 **Interface (UI)** | Jetpack Compose + Material 3 | BOM `2026.02.01` |
| 🔄 **Gerenciamento de Estado** | AndroidX Lifecycle ViewModel + `StateFlow` | `2.11.1` |
| ⚙️ **Build System** | Gradle Kotlin DSL + Version Catalog (`libs.versions.toml`) | AGP `9.5.3` |
| 📱 **SDK** | Android SDK | `minSdk 27` / `targetSdk 37` |
| ☕ **Compatibilidade Java** | Bytecode Target | Java `11` |

---

## 🏗️ Arquitetura e Estrutura do Projeto

O projeto segue o padrão **MVVM (Model-View-ViewModel)** com estado imutável exposto via `StateFlow<ChecklistUiState>`:

```text
app/src/main/java/com/mlptech/faverin/
├── MainActivity.kt          # Ponto de entrada, Scaffold, componentes Composables e gestos
├── ChecklistViewModel.kt    # Gerenciamento de estado reativo, regras de ordenação e histórico de remoção
└── ui/theme/                # Definições de tema, tipografia e paleta de cores Material 3
