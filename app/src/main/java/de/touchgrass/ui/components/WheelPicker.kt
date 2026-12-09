package de.touchgrass.ui.components

import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val RowHeight = 64.dp
private const val LOOPS = 1000

/**
 * Endloses Scrollrad für die Zahlen 0 bis [count] − 1. Gewählt ist die Zahl in der mittleren von drei Zeilen.
 * TalkBack sieht statt der einzelnen Zeilen einen Schieberegler namens [label]: Wischen nach oben oder unten stellt um eins weiter.
 */
@Composable
fun WheelPicker(count: Int, initial: Int, label: String, onChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = wheelStartIndex(initial, count))
    val rowHeightPx = with(LocalDensity.current) { RowHeight.roundToPx() }
    val selected by remember(listState, count, rowHeightPx) {
        derivedStateOf { wheelValueAt(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset, rowHeightPx, count) }
    }
    val currentOnChange by rememberUpdatedState(onChange)
    LaunchedEffect(listState, count, rowHeightPx) { snapshotFlow { selected }.collect { currentOnChange(it) } }
    val scope = rememberCoroutineScope()
    val current = selected

    Box(
        modifier.clearAndSetSemantics {
            contentDescription = label
            stateDescription = twoDigits(current)
            progressBarRangeInfo = ProgressBarRangeInfo(current.toFloat(), 0f..(count - 1).toFloat(), steps = (count - 2).coerceAtLeast(0))
            setProgress { target ->
                val index = wheelScrollTarget(
                    target.roundToInt(),
                    listState.firstVisibleItemIndex,
                    listState.firstVisibleItemScrollOffset,
                    rowHeightPx,
                    count,
                )
                scope.launch { listState.scrollToItem(index) }
                true
            }
        },
    ) {
        LazyColumn(
            state = listState,
            flingBehavior = rememberSnapFlingBehavior(listState, SnapPosition.Center),
            modifier = Modifier.height(RowHeight * 3).width(96.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            items(wheelRowCount(count)) { index ->
                val value = index.mod(count)
                Box(Modifier.height(RowHeight), contentAlignment = Alignment.Center) {
                    Text(
                        twoDigits(value),
                        style = MaterialTheme.typography.displayMedium,
                        modifier = Modifier.alpha(if (value == selected) 1f else 0.3f),
                    )
                }
            }
        }
    }
}

private fun twoDigits(value: Int): String = value.toString().padStart(2, '0')

internal fun wheelRowCount(count: Int): Int = count * LOOPS

internal fun wheelStartIndex(value: Int, count: Int): Int = count * (LOOPS / 2) + value - 1

internal fun wheelValueAt(firstVisibleIndex: Int, firstVisibleOffset: Int, rowHeight: Int, count: Int): Int =
    (firstVisibleIndex + 1 + halfRowStep(firstVisibleOffset, rowHeight)).mod(count)

internal fun wheelScrollTarget(target: Int, firstVisibleIndex: Int, firstVisibleOffset: Int, rowHeight: Int, count: Int): Int =
    firstVisibleIndex + halfRowStep(firstVisibleOffset, rowHeight) + target.mod(count) -
        wheelValueAt(firstVisibleIndex, firstVisibleOffset, rowHeight, count)

private fun halfRowStep(firstVisibleOffset: Int, rowHeight: Int): Int =
    if (rowHeight > 0 && firstVisibleOffset * 2 >= rowHeight) 1 else 0
