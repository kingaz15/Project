package com.example.project.viewModel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.project.data.database.DatabaseSeeder
import com.example.project.data.support.SupportChatboxRepository
import com.example.project.model.ChatboxActionType
import com.example.project.model.ChatboxMessage
import com.example.project.model.ChatboxResponseSource
import com.example.project.model.ChatboxSender
import com.example.project.model.QuickReplyChip
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Immutable UI state for the 24/7 Customer Support Chatbox screen.
 */
data class SupportChatboxUiState(
    val boundAccountId: Int? = null,
    val messages: List<ChatboxMessage> = emptyList(),
    val isBotTyping: Boolean = false,
    val quickReplies: List<QuickReplyChip> = SupportChatboxViewModel.DEFAULT_QUICK_REPLIES,
    val isAiConfigured: Boolean = false,
    val snackbarMessage: String? = null
)

/**
 * ViewModel coordinating the automated CSKH chatbox conversation lifecycle,
 * account-scoped history loading, quick-reply dispatch, and history clearing.
 */
class SupportChatboxViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val repository = SupportChatboxRepository(application)

    private var activeAccountId: Int? = null
    private var hasBoundOnce: Boolean = false
    private var activeJob: Job? = null

    private val _uiState = MutableStateFlow(
        SupportChatboxUiState(
            isAiConfigured = repository.isAiConfigured(),
            messages = listOf(buildWelcomeMessage(accountId = null, isAiConfigured = repository.isAiConfigured()))
        )
    )
    val uiState: StateFlow<SupportChatboxUiState> = _uiState.asStateFlow()

    /**
     * Binds the chatbox to [accountId] (or `null` for guest sessions), cancelling any in-flight
     * work from a previous session and loading persisted history on [Dispatchers.IO].
     */
    fun bindAccount(accountId: Int?) {
        val accountChanged = !hasBoundOnce || activeAccountId != accountId
        if (!accountChanged && activeJob?.isActive == true) {
            return
        }

        activeJob?.cancel()
        activeAccountId = accountId
        hasBoundOnce = true
        val aiConfigured = repository.isAiConfigured()

        activeJob = viewModelScope.launch {
            val currentJob = coroutineContext[Job]
            _uiState.update {
                it.copy(
                    boundAccountId = accountId,
                    isBotTyping = false,
                    isAiConfigured = aiConfigured
                )
            }
            try {
                val persisted = withContext(Dispatchers.IO) {
                    DatabaseSeeder.seedIfNeeded(getApplication())
                    repository.getMessages(accountId)
                }
                if (activeJob == currentJob) {
                    _uiState.update {
                        it.copy(
                            boundAccountId = accountId,
                            messages = persisted.ifEmpty {
                                listOf(buildWelcomeMessage(accountId, aiConfigured))
                            },
                            isBotTyping = false,
                            isAiConfigured = aiConfigured
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (activeJob == currentJob) {
                    _uiState.update {
                        it.copy(
                            isBotTyping = false,
                            snackbarMessage = "Unable to load chat history: ${e.message ?: "Unknown error"}"
                        )
                    }
                }
            }
        }
    }

    /** Sends a user message, shows optimistic feedback + typing indicator, and persists bot reply. */
    fun sendMessage(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || _uiState.value.isBotTyping) return

        val targetAccountId = activeAccountId
        val aiConfigured = repository.isAiConfigured()
        val optimisticUserMsg = ChatboxMessage(
            id = OPTIMISTIC_USER_MSG_ID,
            accountId = targetAccountId,
            sender = ChatboxSender.USER,
            content = trimmed,
            sourceType = ChatboxResponseSource.LOCAL_FALLBACK,
            createdAt = System.currentTimeMillis()
        )

        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            val currentJob = coroutineContext[Job]
            _uiState.update { state ->
                val baseMessages = state.messages.filterNot { it.id == WELCOME_MESSAGE_ID }
                state.copy(
                    messages = baseMessages + optimisticUserMsg,
                    isBotTyping = true,
                    isAiConfigured = aiConfigured
                )
            }

            try {
                val updatedHistory = repository.sendUserMessage(
                    accountId = targetAccountId,
                    userText = trimmed
                )
                if (activeJob == currentJob) {
                    _uiState.update {
                        it.copy(
                            messages = updatedHistory.ifEmpty {
                                listOf(buildWelcomeMessage(targetAccountId, aiConfigured))
                            },
                            isBotTyping = false,
                            isAiConfigured = aiConfigured
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (activeJob == currentJob) {
                    val persisted = try {
                        repository.getMessages(targetAccountId)
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (_: Exception) {
                        emptyList()
                    }
                    _uiState.update {
                        it.copy(
                            messages = persisted.ifEmpty {
                                listOf(buildWelcomeMessage(targetAccountId, aiConfigured))
                            },
                            isBotTyping = false,
                            snackbarMessage = "Unable to send message: ${e.message ?: "Unknown error"}"
                        )
                    }
                }
            }
        }
    }

    /** Sends the full prompt associated with a predefined quick-reply [chip]. */
    fun onQuickReplyClick(chip: QuickReplyChip) {
        sendMessage(chip.prompt)
    }

    /** Clears persisted conversation history for the currently bound account or guest session. */
    fun clearChat() {
        val targetAccountId = activeAccountId
        val aiConfigured = repository.isAiConfigured()
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            val currentJob = coroutineContext[Job]
            try {
                repository.clearMessages(targetAccountId)
                if (activeJob == currentJob) {
                    _uiState.update {
                        it.copy(
                            messages = listOf(buildWelcomeMessage(targetAccountId, aiConfigured)),
                            isBotTyping = false,
                            snackbarMessage = "Chat history cleared"
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (activeJob == currentJob) {
                    _uiState.update {
                        it.copy(
                            isBotTyping = false,
                            snackbarMessage = "Unable to clear chat: ${e.message ?: "Unknown error"}"
                        )
                    }
                }
            }
        }
    }

    /** Dismisses the currently displayed snackbar message. */
    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    companion object {
        private const val WELCOME_MESSAGE_ID = -999
        private const val OPTIMISTIC_USER_MSG_ID = -1

        val DEFAULT_QUICK_REPLIES = listOf(
            QuickReplyChip(label = "Track my order", prompt = "Track my order"),
            QuickReplyChip(label = "Available vouchers", prompt = "Available vouchers"),
            QuickReplyChip(label = "Return & refund policy", prompt = "Return & refund policy"),
            QuickReplyChip(label = "Find popular products", prompt = "Find popular products"),
            QuickReplyChip(label = "How to contact a shop?", prompt = "How to contact a shop?")
        )

        fun buildWelcomeMessage(accountId: Int?, isAiConfigured: Boolean): ChatboxMessage {
            return ChatboxMessage(
                id = WELCOME_MESSAGE_ID,
                accountId = accountId,
                sender = ChatboxSender.BOT,
                content = "Hello! I'm your 24/7 Customer Support assistant. Ask me about tracking your orders, available vouchers, return & refund policies, finding products, or contacting a shop.",
                actionType = ChatboxActionType.NONE,
                sourceType = if (isAiConfigured) {
                    ChatboxResponseSource.AI_RAG
                } else {
                    ChatboxResponseSource.LOCAL_FALLBACK
                },
                createdAt = System.currentTimeMillis()
            )
        }
    }
}
