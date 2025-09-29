package com.telemetry.lab.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * Simple UI elements to make UI work visible:
 * - AnimatedCounter: a smoothly animating counter
 * - AutoScrollingList: a continuously scrolling list of messages
 */
@Composable
fun AnimatedCounter(
    modifier: Modifier = Modifier,
    start: Int = 0,
    step: Int = 1,
    intervalMs: Long = 50,
) {
    var value by remember { mutableStateOf(start) }

    // Smoothly animate toward value for visible motion
    val animated by animateFloatAsState(
        targetValue = value.toFloat(),
        animationSpec = tween(durationMillis = intervalMs.toInt(), easing = LinearEasing),
        label = "animatedCounter"
    )

    LaunchedEffect(Unit) {
        while (true) {
            delay(intervalMs)
            value += step
        }
    }

    Text(
        text = animated.toInt().toString(),
        style = MaterialTheme.typography.displaySmall,
        modifier = modifier
    )
}

@Composable
fun AutoScrollingList(
    modifier: Modifier = Modifier,
    messages: List<String> = List(30) { i -> "UI event #${i + 1}" },
    itemIntervalMs: Long = 60,
) {
    val state = rememberLazyListState()

    // Build a long list by repeating messages so it feels continuous
    val repeated = remember(messages) { List(100) { messages }.flatten() }

    LaunchedEffect(Unit) {
        var target = 0
        while (true) {
            delay(itemIntervalMs)
            target += 1
            // Loop back to keep it continuous
            val index = target % repeated.size
            state.animateScrollToItem(index)
        }
    }

    LazyColumn(
        modifier = modifier,
        state = state,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        itemsIndexed(repeated, key = { idx, _ -> idx }) { _, item ->
            Text(
                text = item,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    .fillMaxWidth()
            )
        }
    }
}
