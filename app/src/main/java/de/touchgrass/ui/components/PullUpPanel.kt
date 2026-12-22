package de.touchgrass.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private val HandleHeight = 40.dp
private val HandleWidth = 112.dp
private const val DragThreshold = 0.15f

/** Negative Geschwindigkeit heißt nach oben. */
fun panelOpensAfterDrag(wasOpen: Boolean, fraction: Float, velocity: Float, flingVelocity: Float): Boolean = when {
    abs(velocity) > flingVelocity -> velocity < 0
    wasOpen -> fraction > 1f - DragThreshold
    else -> fraction >= DragThreshold
}

/** Legt [panel] unter einen Griff am unteren Rand. Tippen oder Ziehen am Griff schiebt es über [content] und wieder zurück. */
@Composable
fun PullUpPanel(
    open: Boolean,
    onOpenChange: (Boolean) -> Unit,
    openLabel: String,
    closeLabel: String,
    panel: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    val fraction = remember { Animatable(if (open) 1f else 0f) }
    val scope = rememberCoroutineScope()
    val showPanel by remember { derivedStateOf { fraction.value > 0f } }
    LaunchedEffect(open) { fraction.animateTo(if (open) 1f else 0f) }
    BackHandler(enabled = open) { onOpenChange(false) }

    BoxWithConstraints(Modifier.fillMaxSize().clipToBounds()) {
        val density = LocalDensity.current
        val travel = with(density) { (maxHeight - HandleHeight).toPx() }.coerceAtLeast(1f)
        val flingVelocity = with(density) { 400.dp.toPx() }
        val handle = with(density) { Size(HandleWidth.toPx(), HandleHeight.toPx()) }
        val tolerance = with(density) { 16.dp.toPx() }
        val centerX = constraints.maxWidth / 2f
        var dragging by remember { mutableStateOf(false) }
        // snapTo läuft erst im nächsten Frame, beim Loslassen zählt aber die letzte Position des Fingers.
        var dragFraction by remember { mutableFloatStateOf(0f) }

        var downOnHandle by remember { mutableStateOf(false) }
        // Wie weit der Finger von Aufsetzen bis Loslassen kam: Die Schritte beim Ziehen lassen das letzte Stück aus.
        var fingerTravel by remember { mutableFloatStateOf(0f) }
        var fractionAtStart by remember { mutableFloatStateOf(0f) }

        // Das Ziehen misst dieser feste Rahmen, weil sich der Griff mit dem Finger bewegt.
        Box(
            Modifier
                .fillMaxSize()
                // onDragStarted nennt erst die Stelle, an der das Ziehen erkannt wird. Bei einem schnellen Wisch liegt sie schon neben dem Griff.
                .pointerInput(travel) {
                    awaitEachGesture {
                        val first = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        val down = first.position
                        val top = (1f - fraction.value) * travel
                        downOnHandle = abs(down.x - centerX) <= handle.width / 2 && down.y in (top - tolerance)..(top + handle.height + tolerance)
                        do {
                            val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == first.id } ?: break
                            fingerTravel = down.y - change.position.y
                        } while (change.pressed)
                    }
                }
                .draggable(
                    state = rememberDraggableState { delta ->
                        if (dragging) {
                            dragFraction = (dragFraction - delta / travel).coerceIn(0f, 1f)
                            val target = dragFraction
                            scope.launch { fraction.snapTo(target) }
                        }
                    },
                    orientation = Orientation.Vertical,
                    onDragStarted = {
                        dragFraction = fraction.value
                        fractionAtStart = fraction.value
                        dragging = downOnHandle
                    },
                    onDragStopped = { velocity ->
                        if (dragging) {
                            dragging = false
                            val released = (fractionAtStart + fingerTravel / travel).coerceIn(0f, 1f)
                            val opens = panelOpensAfterDrag(open, released, velocity, flingVelocity)
                            onOpenChange(opens)
                            scope.launch { fraction.animateTo(if (opens) 1f else 0f) }
                        }
                    },
                ),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(bottom = HandleHeight)
                    .graphicsLayer { alpha = 1f - fraction.value }
                    .then(if (open) Modifier.clearAndSetSemantics {} else Modifier),
            ) { content() }

            Column(
                modifier = Modifier.fillMaxSize().offset { IntOffset(0, ((1f - fraction.value) * travel).roundToInt()) },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                    modifier = Modifier
                        .size(HandleWidth, HandleHeight)
                        .clickable(role = Role.Button) { onOpenChange(!open) }
                        .semantics { contentDescription = if (open) closeLabel else openLabel },
                ) {
                    Box(contentAlignment = Alignment.Center) { Chevron { fraction.value } }
                }
                Surface(color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth().weight(1f)) {
                    if (showPanel) panel()
                }
            }
        }
    }
}

/** Zeigt bei 0 nach oben und bei 1 nach unten. */
@Composable
private fun Chevron(fraction: () -> Float) {
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    Canvas(Modifier.size(24.dp, 10.dp)) {
        val tip = size.height * fraction()
        val ends = size.height - tip
        val middle = Offset(size.width / 2, tip)
        drawLine(color, Offset(0f, ends), middle, strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
        drawLine(color, middle, Offset(size.width, ends), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
    }
}
