package com.newjourney.feature.onboarding

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.newjourney.core.designsystem.component.MinTouchTarget
import com.newjourney.core.designsystem.component.PrimaryButton
import com.newjourney.core.designsystem.component.SecondaryButton
import com.newjourney.core.designsystem.living.rememberReduceMotion
import kotlinx.serialization.Serializable

/** One page of the explanation: an illustration, a title and a short text. */
private data class IntroPage(@StringRes val title: Int, @StringRes val body: Int)

private val IntroPages = listOf(
    IntroPage(R.string.intro_1_title, R.string.intro_1_body),
    IntroPage(R.string.intro_2_title, R.string.intro_2_body),
    IntroPage(R.string.intro_3_title, R.string.intro_3_body),
    IntroPage(R.string.intro_4_title, R.string.intro_4_body),
)

/**
 * What meditation is, what it can do, how to do it and how to begin, in four short pages.
 * Next and Previous buttons, a swipe, or the system Back move between pages; [onFinish] runs
 * from the last page's main button, labelled [finishLabel]. [lastPageExtra] shows under it.
 */
@Composable
fun MeditationIntro(
    finishLabel: String,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
    lastPageExtra: (@Composable () -> Unit)? = null,
) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    val last = IntroPages.lastIndex
    val reduceMotion = rememberReduceMotion()
    val swipe = with(LocalDensity.current) { 56.dp.toPx() }

    // Back steps through the pages before it leaves them.
    BackHandler(enabled = page > 0) { page-- }

    Column(
        modifier.pointerInput(Unit) {
            var dragged = 0f
            detectHorizontalDragGestures(
                onDragStart = { dragged = 0f },
                onHorizontalDrag = { _, amount -> dragged += amount },
                onDragEnd = {
                    if (dragged < -swipe && page < last) page++
                    if (dragged > swipe && page > 0) page--
                },
            )
        },
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        AnimatedContent(
            targetState = page,
            transitionSpec = {
                if (reduceMotion) {
                    fadeIn(tween(150)) togetherWith fadeOut(tween(150))
                } else {
                    val forward = targetState > initialState
                    (slideInHorizontally(tween(380)) { w -> if (forward) w / 5 else -w / 5 } + fadeIn(tween(380))) togetherWith
                        (slideOutHorizontally(tween(300)) { w -> if (forward) -w / 5 else w / 5 } + fadeOut(tween(250)))
                }
            },
            label = "intro page",
        ) { shown ->
            val content = IntroPages[shown]
            Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                IntroIllustration(page = shown, modifier = Modifier.fillMaxWidth())
                Column(
                    Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        stringResource(content.title),
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        stringResource(content.body),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Where you are: four dots, and Previous once there is a page to go back to.
        Row(Modifier.fillMaxWidth().heightIn(min = MinTouchTarget), verticalAlignment = Alignment.CenterVertically) {
            if (page > 0) {
                TextButton(onClick = { page-- }, modifier = Modifier.heightIn(min = MinTouchTarget)) {
                    Text(stringResource(R.string.intro_previous), style = MaterialTheme.typography.titleSmall, maxLines = 1, softWrap = false)
                }
            }
            Spacer(Modifier.weight(1f))
            val pageLabel = stringResource(R.string.intro_page, page + 1, IntroPages.size)
            Row(
                Modifier.semantics(mergeDescendants = true) { contentDescription = pageLabel },
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IntroPages.indices.forEach { i ->
                    Box(
                        Modifier
                            .size(if (i == page) 10.dp else 8.dp)
                            .background(
                                if (i == page) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                CircleShape,
                            ),
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            PrimaryButton(
                text = if (page == last) finishLabel else stringResource(R.string.intro_next),
                onClick = { if (page == last) onFinish() else page++ },
            )
            if (page == last) lastPageExtra?.invoke()
        }
    }
}

/** The explanation on its own, opened from Profile ("What is meditation?"). */
@Serializable
data object MeditationIntroRoute

fun NavGraphBuilder.meditationIntroScreen(
    onClose: () -> Unit,
    /** Starts a first timer session of this length. */
    onStartMeditation: (minutes: Int) -> Unit,
) {
    composable<MeditationIntroRoute> {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            TextButton(onClick = onClose, modifier = Modifier.heightIn(min = MinTouchTarget)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                Text(
                    stringResource(R.string.onboarding_back),
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
            MeditationIntro(
                finishLabel = stringResource(R.string.onboarding_first_begin, FIRST_MINUTES),
                onFinish = { onStartMeditation(FIRST_MINUTES) },
                lastPageExtra = {
                    SecondaryButton(
                        text = stringResource(R.string.intro_close),
                        onClick = onClose,
                        modifier = Modifier.fillMaxWidth(),
                    )
                },
            )
        }
    }
}

/** The length the explanation recommends for a first time. */
private const val FIRST_MINUTES = 5
