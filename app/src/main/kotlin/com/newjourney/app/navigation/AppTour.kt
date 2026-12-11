package com.newjourney.app.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateRectAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.newjourney.app.R
import com.newjourney.core.datastore.UserSettingsRepository
import com.newjourney.core.designsystem.component.MinTouchTarget
import com.newjourney.core.designsystem.component.TourTargets
import com.newjourney.core.designsystem.living.rememberReduceMotion
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.roundToInt

/** Whether the short tour of the app still has to be shown; null while settings load. */
@HiltViewModel
class AppTourViewModel @Inject constructor(
    private val settings: UserSettingsRepository,
) : ViewModel() {
    val done: StateFlow<Boolean?> = settings.appTourDone
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Seen to the end or skipped: not shown again on its own. */
    fun finish() {
        viewModelScope.launch { settings.setAppTourDone(true) }
    }

    /** From Profile: show the tour again on Home. */
    fun replay() {
        viewModelScope.launch { settings.setAppTourDone(false) }
    }
}

/** One stop of the tour: the element it points at (see tourTarget) and what it says. */
data class TourStep(val target: String, val title: String, val body: String)

/** The stops, in order: what to do first on Home, then each tab. */
@Composable
fun appTourSteps(): List<TourStep> = listOf(
    TourStep("home_start", stringResource(R.string.tour_start_title), stringResource(R.string.tour_start_body)),
    TourStep("tab_explore", stringResource(R.string.tour_explore_title), stringResource(R.string.tour_explore_body)),
    TourStep("tab_meditate", stringResource(R.string.tour_meditate_title), stringResource(R.string.tour_meditate_body)),
    TourStep("tab_journal", stringResource(R.string.tour_journal_title), stringResource(R.string.tour_journal_body)),
    TourStep("tab_profile", stringResource(R.string.tour_profile_title), stringResource(R.string.tour_profile_body)),
)

/**
 * A soft dark veil over the app with a lit window around one element at a time, and a card that
 * explains it. Next, Skip and Back (the system button) all work; taps outside the card do nothing,
 * so the app is never changed by accident during the tour.
 */
@Composable
fun AppTour(steps: List<TourStep>, targets: TourTargets, onFinish: () -> Unit) {
    var index by rememberSaveable { mutableIntStateOf(0) }
    val step = steps.getOrNull(index) ?: return
    val density = LocalDensity.current
    val reduceMotion = rememberReduceMotion()

    var origin by remember { mutableStateOf(Offset.Zero) }
    var cardHeight by remember { mutableIntStateOf(0) }

    BackHandler { if (index > 0) index-- else onFinish() }

    val margin = with(density) { 8.dp.toPx() }
    val target = targets.bounds[step.target]?.translate(-origin)?.inflate(margin)
    // The lit window glides from one stop to the next; with reduced motion it simply moves.
    val window by animateRectAsState(
        targetValue = target ?: Rect.Zero,
        animationSpec = tween(if (reduceMotion) 0 else 450),
        label = "tour window",
    )
    val veil = Color(0xFF0A1220).copy(alpha = 0.62f)

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .onGloballyPositioned { origin = it.positionInRoot() }
            // Swallows taps, so nothing behind the veil is pressed by accident.
            .pointerInput(Unit) { detectTapGestures { } }
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawBehind {
                drawRect(veil)
                if (target != null) {
                    val radius = 20.dp.toPx()
                    drawRoundRect(
                        color = Color.Black,
                        topLeft = window.topLeft,
                        size = window.size,
                        cornerRadius = CornerRadius(radius, radius),
                        blendMode = BlendMode.Clear,
                    )
                }
            }
            .semantics { paneTitle = step.title },
    ) {
        val screenHeight = with(density) { maxHeight.toPx() }
        val gap = with(density) { 16.dp.toPx() }
        // Below the element when it sits in the top half, above it otherwise (the tabs at the bottom).
        val y: Float = when {
            target == null -> (screenHeight - cardHeight) / 2f
            target.center.y < screenHeight / 2f -> target.bottom + gap
            else -> target.top - gap - cardHeight
        }.coerceIn(gap, (screenHeight - cardHeight - gap).coerceAtLeast(gap))

        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 6.dp,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset { IntOffset(0, y.roundToInt()) }
                .padding(horizontal = 20.dp)
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .onSizeChanged { cardHeight = it.height },
        ) {
            Column(
                Modifier.padding(start = 24.dp, end = 16.dp, top = 20.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    stringResource(R.string.tour_count, index + 1, steps.size),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                // Read out again by screen readers at every step.
                Column(
                    Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(step.title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        step.body,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(end = 8.dp),
                    )
                }
                Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    val last = index == steps.lastIndex
                    if (!last) {
                        TextButton(onClick = onFinish, modifier = Modifier.heightIn(min = MinTouchTarget)) {
                            Text(stringResource(R.string.tour_skip), style = MaterialTheme.typography.titleSmall, maxLines = 1, softWrap = false)
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Button(
                        onClick = { if (last) onFinish() else index++ },
                        modifier = Modifier.heightIn(min = MinTouchTarget),
                    ) {
                        Text(
                            stringResource(if (last) R.string.tour_done else R.string.tour_next),
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }
}
