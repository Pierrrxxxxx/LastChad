package me.rerere.rikkahub.ui.components.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import me.rerere.rikkahub.R
import java.util.Calendar

@Composable
fun Greeting(
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.headlineMedium,
    assistant: me.rerere.rikkahub.data.model.Assistant? = null
) {
    // Pick one greeting per time window, and keep it stable while this screen is shown.
    val greeting = rememberGreetingMessage()

    // Animate greeting text when the greeting or assistant changes
    AnimatedContent(
        targetState = greeting,
        transitionSpec = {
            fadeIn(spring(dampingRatio = 0.6f, stiffness = 400f)) togetherWith fadeOut(spring(dampingRatio = 0.6f, stiffness = 400f))
        },
        label = "greeting_animation",
        modifier = modifier
    ) { greetingText ->
        Text(
            text = greetingText,
            style = style,
        )
    }
}

@Composable
private fun rememberGreetingMessage(): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val greetingRes = remember(hour) { greetingCandidates(hour).random() }
    return stringResource(id = greetingRes)
}

private fun greetingCandidates(hour: Int): List<Int> = when (hour) {
    in 5..7 -> listOf(
        R.string.greeting_early_morning,
        R.string.greeting_early_morning_alt_1,
        R.string.greeting_early_morning_alt_2,
    )
    in 8..11 -> listOf(
        R.string.menu_page_morning_greeting,
        R.string.greeting_morning_alt_1,
        R.string.greeting_morning_alt_2,
    )
    in 12..13 -> listOf(
        R.string.greeting_lunch_alt_1,
        R.string.greeting_lunch_alt_2,
        R.string.greeting_lunch_alt_3,
    )
    in 14..17 -> listOf(
        R.string.menu_page_afternoon_greeting,
        R.string.greeting_afternoon_alt_1,
        R.string.greeting_afternoon_alt_2,
    )
    in 18..20 -> listOf(
        R.string.menu_page_evening_greeting,
        R.string.greeting_evening_alt_1,
        R.string.greeting_evening_alt_2,
    )
    in 21..22 -> listOf(
        R.string.greeting_late_evening,
        R.string.greeting_late_evening_alt_1,
        R.string.greeting_late_evening_alt_2,
    )
    in 23..23, in 0..1 -> listOf(
        R.string.menu_page_night_greeting,
        R.string.greeting_night_alt_1,
        R.string.greeting_night_alt_2,
    )
    else -> listOf(
        R.string.greeting_early_hours,
        R.string.greeting_early_hours_alt_1,
        R.string.greeting_early_hours_alt_2,
    )
}
