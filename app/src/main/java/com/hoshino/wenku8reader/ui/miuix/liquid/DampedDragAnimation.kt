// Adapted from the SukiSU-Ultra / compose-miuix-ui tab indicator (Apache-2.0).
package com.hoshino.wenku8reader.ui.miuix.liquid

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import com.hoshino.wenku8reader.ui.components.ReaderMotion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** The position follows the finger during a drag. Only release and tab taps need a spring. */
internal class DampedDragAnimation(
    private val scope: CoroutineScope,
    initialValue: Float,
    private val lastIndex: Int,
    private val reduced: () -> Boolean,
    private val toTabDelta: (Float) -> Float,
    private val selectedIndex: () -> Int,
    private val onSelected: (Int) -> Unit,
) {
    private val position = Animatable(initialValue, 0.001f)
    private val press = Animatable(0f, 0.001f)
    private var draggedValue by mutableStateOf<Float?>(null)
    private var dragging = false
    private var target = initialValue
    private var settleJob: Job? = null

    val value: Float get() = draggedValue ?: position.value
    val pressProgress: Float get() = if (reduced()) 0f else press.value

    val modifier: Modifier = Modifier.pointerInput(Unit) {
        detectHorizontalDragGestures(
            onDragStart = {
                dragging = true
                settleJob?.cancel()
                draggedValue = value
                setPressed(true)
            },
            onDragEnd = {
                finishDrag(commit = true)
            },
            onDragCancel = {
                finishDrag(commit = false)
            },
            onHorizontalDrag = { _, delta ->
                draggedValue = (value + toTabDelta(delta)).coerceIn(0f, lastIndex.toFloat())
            },
        )
    }

    fun moveTo(index: Int) {
        if (dragging) return
        val next = index.toFloat().coerceIn(0f, lastIndex.toFloat())
        if (target == next && draggedValue == null && (settleJob?.isActive == true || position.value == next)) return
        target = next
        settleJob?.cancel()
        settleJob = scope.launch {
            draggedValue?.let { position.snapTo(it) }
            draggedValue = null
            if (reduced()) position.snapTo(next) else position.animateTo(next, ReaderMotion.settle())
        }
    }

    private fun finishDrag(commit: Boolean) {
        dragging = false
        val index = if (commit) kotlin.math.round(value).toInt() else selectedIndex()
        moveTo(index)
        setPressed(false)
        if (commit && index != selectedIndex()) onSelected(index)
    }

    private fun setPressed(pressed: Boolean) {
        scope.launch {
            if (reduced()) press.snapTo(0f)
            else press.animateTo(if (pressed) 1f else 0f, ReaderMotion.press(pressed))
        }
    }
}
