package com.hoshino.wenku8reader.ui.components

import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay

/** App-owned motion for both styles. Compose applies the system animator scale to these specs. */
internal object ReaderMotion {
    const val ImageFadeMillis = 150
    private const val BusyDelayMillis = 150L
    private val easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    fun <T> feedback() = tween<T>(120, easing = easing)
    fun <T> enter() = tween<T>(180, easing = easing)
    fun <T> exit() = tween<T>(120, easing = easing)
    fun <T> settle() = spring<T>(dampingRatio = 1f, stiffness = 500f)
    fun <T> press(pressed: Boolean) = tween<T>(if (pressed) 85 else 145, easing = easing)

    // Keep the old content only long enough to acknowledge the replacement. Reserve
    // layout space for small switches at the call site; don't animate whole lists.
    fun <T> AnimatedContentTransitionScope<T>.replace(): ContentTransform =
        (fadeIn(enter()) togetherWith fadeOut(exit())).using(null)

    fun panelEnter(offset: Int = 0): EnterTransition =
        fadeIn(enter()) + if (offset == 0) EnterTransition.None else slideInVertically(enter()) { offset }

    fun panelExit(offset: Int = 0): ExitTransition =
        fadeOut(exit()) + if (offset == 0) ExitTransition.None else slideOutVertically(exit()) { offset }

    @Composable
    fun busy(loading: Boolean): Boolean {
        val visible = remember(loading) { mutableStateOf(false) }
        LaunchedEffect(loading) {
            if (loading) {
                delay(BusyDelayMillis)
                visible.value = true
            }
        }
        return visible.value
    }
}

internal val LocalReduceMotion = compositionLocalOf { false }

/** Also expose the system preference to Coil and rendering effects outside Compose animation. */
@Composable
internal fun rememberReduceMotion(): State<Boolean> {
    val resolver = LocalContext.current.contentResolver
    val setting = Settings.Global.ANIMATOR_DURATION_SCALE
    fun disabled() = Settings.Global.getFloat(resolver, setting, 1f) == 0f
    val reduced = remember(resolver) { mutableStateOf(disabled()) }
    DisposableEffect(resolver) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                reduced.value = disabled()
            }
        }
        resolver.registerContentObserver(Settings.Global.getUriFor(setting), false, observer)
        reduced.value = disabled()
        onDispose { resolver.unregisterContentObserver(observer) }
    }
    return reduced
}
