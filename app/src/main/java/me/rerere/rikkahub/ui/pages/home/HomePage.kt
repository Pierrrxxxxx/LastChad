package me.rerere.rikkahub.ui.pages.home

import android.text.format.DateUtils
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import me.rerere.rikkahub.R
import me.rerere.rikkahub.Screen
import me.rerere.rikkahub.data.model.Assistant
import me.rerere.rikkahub.data.model.Avatar
import me.rerere.rikkahub.ui.components.avatar.animated.AnimatedMarkAvatar
import me.rerere.rikkahub.ui.components.ui.Greeting
import me.rerere.rikkahub.ui.components.ui.UIAvatar
import me.rerere.rikkahub.ui.context.LocalNavController
import me.rerere.rikkahub.ui.hooks.HapticPattern
import me.rerere.rikkahub.ui.hooks.rememberPremiumHaptics
import me.rerere.rikkahub.ui.theme.AppShapes
import me.rerere.rikkahub.utils.navigateToChatPage
import java.time.Instant
import kotlin.uuid.Uuid
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

private val BannerHeight = 196.dp

@Composable
fun HomePage(vm: HomeVM = koinViewModel()) {
    val uiState by vm.uiState.collectAsStateWithLifecycle()
    val navController = LocalNavController.current
    val haptics = rememberPremiumHaptics()
    val scope = rememberCoroutineScope()

    var searchActive by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val query = searchQuery.trim()
    val visibleAssistants = remember(uiState.assistants, query) {
        if (query.isBlank()) {
            uiState.assistants
        } else {
            uiState.assistants.filter { entry ->
                entry.assistant.name.contains(query, ignoreCase = true) ||
                    entry.description.contains(query, ignoreCase = true) ||
                    entry.tagNames.any { it.contains(query, ignoreCase = true) }
            }
        }
    }
    val visibleChats = remember(uiState.recentChats, query) {
        if (query.isBlank()) {
            uiState.recentChats
        } else {
            uiState.recentChats.filter { chat ->
                chat.conversation.title.contains(query, ignoreCase = true) ||
                    chat.assistantName.contains(query, ignoreCase = true)
            }
        }
    }

    fun startNewChat(assistant: Assistant) {
        haptics.perform(HapticPattern.Pop)
        scope.launch {
            vm.prepareNewChat(assistant.id)
            navigateToChatPage(navController, chatId = Uuid.random())
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            HomeHeader()
        },
        bottomBar = {
            if (searchActive) {
                HomeSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    onClose = {
                        haptics.perform(HapticPattern.Tick)
                        searchActive = false
                        searchQuery = ""
                    },
                )
            } else {
                HomeBottomBar(
                    onSearchClick = {
                        haptics.perform(HapticPattern.Tick)
                        searchActive = true
                    },
                    onOpenCharacters = {
                        haptics.perform(HapticPattern.Tick)
                        navController.navigate(Screen.Assistant)
                    },
                    onOpenSettings = {
                        haptics.perform(HapticPattern.Tick)
                        navController.navigate(Screen.Setting)
                    },
                )
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = innerPadding.calculateTopPadding() + 8.dp,
                bottom = innerPadding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!searchActive) {
                item {
                    HomeBanner()
                }
            }

            if (!searchActive || visibleChats.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = stringResource(R.string.home_recent_chats),
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                item {
                    if (visibleChats.isEmpty()) {
                        EmptySectionCard(text = stringResource(R.string.home_no_recent_chats))
                    } else {
                        RecentChatsRow(
                            chats = visibleChats,
                            onChatClick = { chat ->
                                haptics.perform(HapticPattern.Tick)
                                navigateToChatPage(
                                    navController = navController,
                                    chatId = chat.conversation.id,
                                )
                            },
                        )
                    }
                }
            }

            if (!searchActive || visibleAssistants.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = stringResource(R.string.assistant_page_title),
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                if (visibleAssistants.isEmpty()) {
                    item {
                        EmptySectionCard(text = stringResource(R.string.home_no_results))
                    }
                } else {
                    items(visibleAssistants, key = { it.assistant.id }) { entry ->
                        CharacterCard(
                            entry = entry,
                            isCurrent = entry.assistant.id == uiState.currentAssistantId,
                            onClick = { startNewChat(entry.assistant) },
                        )
                    }
                }
            }

            if (searchActive && visibleChats.isEmpty() && visibleAssistants.isEmpty()) {
                item {
                    EmptySectionCard(text = stringResource(R.string.home_no_results))
                }
            }
        }
    }
}

@Composable
private fun HomeHeader() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .height(56.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "+",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun HomeBottomBar(
    onSearchClick: () -> Unit,
    onOpenCharacters: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = AppShapes.ButtonPill,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            shadowElevation = 0.dp,
        ) {
            Row(
                modifier = Modifier.padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    onClick = onSearchClick,
                    shape = AppShapes.ButtonPill,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = stringResource(R.string.home_search_label),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                IconButton(onClick = onOpenCharacters) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = stringResource(R.string.home_open_characters),
                    )
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = stringResource(R.string.home_open_settings),
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .focusRequester(focusRequester),
            shape = AppShapes.SearchField,
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
            placeholder = { Text(stringResource(R.string.home_search_placeholder)) },
            leadingIcon = {
                Icon(Icons.Rounded.Search, contentDescription = null)
            },
            trailingIcon = {
                IconButton(
                    onClick = {
                        if (query.isNotEmpty()) {
                            onQueryChange("")
                        } else {
                            onClose()
                        }
                    }
                ) {
                    Icon(
                        imageVector = if (query.isNotEmpty()) {
                            Icons.Rounded.Close
                        } else {
                            Icons.AutoMirrored.Rounded.ArrowBack
                        },
                        contentDescription = stringResource(R.string.cancel),
                    )
                }
            },
        )
    }
}

@Composable
private fun HomeBanner() {
    val colorScheme = MaterialTheme.colorScheme
    val skyTop = colorScheme.tertiaryContainer
    val skyBottom = colorScheme.primaryContainer
    val sunColor = colorScheme.tertiary
    val starColor = colorScheme.onTertiaryContainer
    val backWaveColor = colorScheme.secondary
    val frontWaveColor = colorScheme.primary

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(BannerHeight)
            .clip(AppShapes.CardLarge),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(skyTop, skyBottom),
                )
            )

            val sunCenter = Offset(x = size.width * 0.75f, y = size.height * 0.30f)
            drawCircle(
                color = sunColor.copy(alpha = 0.22f),
                radius = size.minDimension * 0.29f,
                center = sunCenter,
            )
            drawCircle(
                color = sunColor,
                radius = size.minDimension * 0.16f,
                center = sunCenter,
            )

            val stars = listOf(
                0.09f to 0.22f,
                0.20f to 0.42f,
                0.30f to 0.18f,
                0.46f to 0.36f,
                0.58f to 0.20f,
                0.86f to 0.16f,
                0.91f to 0.38f,
                0.40f to 0.52f,
                0.68f to 0.44f,
            )
            stars.forEachIndexed { index, (x, y) ->
                drawCircle(
                    color = starColor.copy(alpha = 0.5f + (index % 3) * 0.14f),
                    radius = (1.3f + (index % 3) * 0.45f).dp.toPx(),
                    center = Offset(x * size.width, y * size.height),
                )
            }

            val backWave = Path().apply {
                moveTo(0f, size.height * 0.53f)
                cubicTo(
                    size.width * 0.20f, size.height * 0.43f,
                    size.width * 0.36f, size.height * 0.63f,
                    size.width * 0.58f, size.height * 0.56f,
                )
                cubicTo(
                    size.width * 0.76f, size.height * 0.50f,
                    size.width * 0.90f, size.height * 0.61f,
                    size.width, size.height * 0.56f,
                )
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(path = backWave, color = backWaveColor.copy(alpha = 0.62f))

            val frontWave = Path().apply {
                moveTo(0f, size.height * 0.69f)
                cubicTo(
                    size.width * 0.24f, size.height * 0.60f,
                    size.width * 0.40f, size.height * 0.79f,
                    size.width * 0.64f, size.height * 0.71f,
                )
                cubicTo(
                    size.width * 0.82f, size.height * 0.65f,
                    size.width * 0.92f, size.height * 0.75f,
                    size.width, size.height * 0.70f,
                )
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(path = frontWave, color = frontWaveColor)
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 20.dp, vertical = 18.dp),
        ) {
            CompositionLocalProvider(LocalContentColor provides colorScheme.onPrimary) {
                Greeting(
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = title,
        modifier = modifier.padding(horizontal = 4.dp),
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
    )
}

@Composable
private fun RecentChatsRow(
    chats: List<HomeRecentChat>,
    onChatClick: (HomeRecentChat) -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(chats, key = { it.conversation.id }) { chat ->
            RecentChatCard(chat = chat, onClick = { onChatClick(chat) })
        }
    }
}

@Composable
private fun RecentChatCard(
    chat: HomeRecentChat,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = Modifier.width(208.dp),
        shape = AppShapes.CardMedium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            UIAvatar(
                name = chat.assistantName,
                value = chat.avatar,
                modifier = Modifier.size(40.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                val title = chat.conversation.title.ifBlank {
                    stringResource(R.string.home_untitled_conversation)
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = buildString {
                        if (chat.assistantName.isNotBlank()) {
                            append(chat.assistantName)
                            append(" · ")
                        }
                        append(chat.conversation.updateAt.toRelativeTime())
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun CharacterCard(
    entry: HomeAssistant,
    isCurrent: Boolean,
    onClick: () -> Unit,
) {
    val assistant = entry.assistant
    val defaultAssistantName = stringResource(R.string.assistant_page_default_assistant)
    val name = assistant.name.ifBlank { defaultAssistantName }
    val fallbackDescription = stringResource(R.string.home_character_fallback_description, name)
    val description = entry.description.ifBlank { fallbackDescription }

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = AppShapes.CardLarge,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .width(96.dp)
                    .height(128.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                HomeAvatarPortrait(name = name, avatar = assistant.avatar)
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (isCurrent || entry.tagNames.isNotEmpty()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (isCurrent) {
                            HomeTag(
                                text = stringResource(R.string.home_current_character),
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                        entry.tagNames.take(3).forEach { tag ->
                            val isNsfw = tag.equals("nsfw", ignoreCase = true)
                            HomeTag(
                                text = tag,
                                containerColor = if (isNsfw) {
                                    MaterialTheme.colorScheme.errorContainer
                                } else {
                                    MaterialTheme.colorScheme.tertiaryContainer
                                },
                                contentColor = if (isNsfw) {
                                    MaterialTheme.colorScheme.onErrorContainer
                                } else {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeAvatarPortrait(
    name: String,
    avatar: Avatar,
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        when (avatar) {
            is Avatar.Image -> {
                AsyncImage(
                    model = avatar.url,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            }

            is Avatar.Resource -> {
                AsyncImage(
                    model = avatar.id,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            }

            is Avatar.Emoji -> {
                Text(
                    text = avatar.content,
                    style = MaterialTheme.typography.displaySmall,
                    lineHeight = 1.em,
                )
            }

            is Avatar.Animated -> {
                AnimatedMarkAvatar(
                    shapeId = avatar.shape,
                    eyeType = avatar.eyeType,
                    colorHex = avatar.colorHex,
                    colorPreset = avatar.colorPreset,
                    eyeColorHex = avatar.eyeColorHex,
                    eyeShade = avatar.eyeShade,
                    isLoading = false,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp),
                )
            }

            is Avatar.Dummy -> {
                Text(
                    text = name.ifBlank { "A" }.take(1).uppercase(),
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun HomeTag(
    text: String,
    containerColor: Color,
    contentColor: Color,
) {
    Surface(
        shape = AppShapes.Tag,
        color = containerColor,
        contentColor = contentColor,
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun EmptySectionCard(text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = AppShapes.CardMedium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun Instant.toRelativeTime(): String {
    return DateUtils.getRelativeTimeSpanString(
        toEpochMilli(),
        System.currentTimeMillis(),
        DateUtils.MINUTE_IN_MILLIS,
    ).toString()
}
