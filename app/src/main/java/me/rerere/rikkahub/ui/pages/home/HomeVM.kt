package me.rerere.rikkahub.ui.pages.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import me.rerere.ai.core.MessageRole
import me.rerere.rikkahub.data.datastore.SettingsStore
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.data.model.Avatar
import me.rerere.rikkahub.data.model.ConversationSummary
import me.rerere.rikkahub.data.repository.ConversationRepository
import kotlin.uuid.Uuid

data class HomeUiState(
    val assistants: List<HomeAssistant> = emptyList(),
    val recentChats: List<HomeRecentChat> = emptyList(),
    val currentAssistantId: Uuid? = null,
)

data class HomeAssistant(
    val assistant: Assistant,
    val description: String,
    val tagNames: List<String>,
)

data class HomeRecentChat(
    val conversation: ConversationSummary,
    val assistantName: String,
    val avatar: Avatar,
)

class HomeVM(
    private val settingsStore: SettingsStore,
    conversationRepository: ConversationRepository,
) : ViewModel() {
    val uiState: StateFlow<HomeUiState> = combine(
        settingsStore.settingsFlow,
        conversationRepository.getRecentConversationSummaries(limit = 16),
    ) { settings, recentChats ->
        val assistantsById = settings.assistants.associateBy { it.id }
        val tagsById = settings.assistantTags.associateBy { it.id }
        HomeUiState(
            assistants = settings.assistants.map { assistant ->
                HomeAssistant(
                    assistant = assistant,
                    description = assistant.homeDescription(),
                    tagNames = assistant.tags.mapNotNull { tagsById[it]?.name },
                )
            },
            recentChats = recentChats.mapNotNull { summary ->
                assistantsById[summary.assistantId]?.let { assistant ->
                    HomeRecentChat(
                        conversation = summary,
                        assistantName = assistant.name,
                        avatar = assistant.avatar,
                    )
                }
            },
            currentAssistantId = settings.assistantId,
        )
    }
        .flowOn(Dispatchers.Default)
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HomeUiState(),
        )

    suspend fun prepareNewChat(assistantId: Uuid) {
        settingsStore.updateAssistant(assistantId)
        settingsStore.markAssistantUsed(assistantId)
    }
}

private val descriptionRegex = Regex(
    pattern = "Description:\\s*(.*?)(?:\\n\\s*\\n|\\n(?:" +
        "Personality|Scenario|System Prompt|Creator|Tags|First Message|" +
        "Example Messages|Post History Instructions):|$)",
    option = RegexOption.DOT_MATCHES_ALL,
)

internal fun Assistant.homeDescription(): String {
    val prompt = systemPrompt.trim()
    if (prompt.isNotEmpty()) {
        descriptionRegex.find(prompt)
            ?.groupValues
            ?.getOrNull(1)
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?.let { return it.toHomeDescription() }

        prompt.lineSequence()
            .map { it.trim() }
            .firstOrNull { line ->
                line.isNotEmpty() &&
                    !line.startsWith("<") &&
                    !line.startsWith("{{") &&
                    !line.startsWith("##")
            }
            ?.let { return it.toHomeDescription() }
    }

    presetMessages
        .firstOrNull { it.role == MessageRole.ASSISTANT }
        ?.toText()
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?.let { return it.toHomeDescription() }

    return ""
}

private fun String.toHomeDescription(): String {
    val singleLine = replace(Regex("\\s+"), " ").trim()
    return if (singleLine.length > 220) {
        singleLine.take(217).trimEnd() + "..."
    } else {
        singleLine
    }
}
