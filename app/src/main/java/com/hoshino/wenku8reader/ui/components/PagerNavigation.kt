package com.hoshino.wenku8reader.ui.components

import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.job
import kotlinx.coroutines.launch

/** Tab taps use the pager's default mutation priority so a finger can take over. */
class MainPagerState(
    val pagerState: PagerState,
    private val coroutineScope: CoroutineScope,
    private val reduceMotion: () -> Boolean,
) {
    var selectedPage by mutableIntStateOf(pagerState.currentPage)
        private set

    var isNavigating by mutableStateOf(false)
        private set

    private var navJob: Job? = null

    fun animateToPage(targetIndex: Int) {
        if (targetIndex == selectedPage) return
        if (targetIndex !in 0 until pagerState.pageCount) return

        navJob?.cancel()

        selectedPage = targetIndex
        isNavigating = true

        val job = coroutineScope.launch(start = CoroutineStart.LAZY) {
            val myJob = coroutineContext.job
            try {
                if (reduceMotion()) pagerState.scrollToPage(targetIndex)
                else pagerState.animateScrollToPage(targetIndex, animationSpec = ReaderMotion.settle())
            } finally {
                if (navJob == myJob) {
                    isNavigating = false
                    if (pagerState.currentPage != targetIndex) {
                        selectedPage = pagerState.currentPage
                    }
                }
            }
        }
        navJob = job
        job.start()
    }

    fun syncPage() {
        if (!isNavigating && selectedPage != pagerState.currentPage) {
            selectedPage = pagerState.currentPage
        }
    }
}

@Composable
fun rememberMainPagerState(
    pagerState: PagerState,
    coroutineScope: CoroutineScope = rememberCoroutineScope(),
): MainPagerState {
    val reduceMotion = rememberUpdatedState(LocalReduceMotion.current)
    return remember(pagerState, coroutineScope) {
        MainPagerState(pagerState, coroutineScope) { reduceMotion.value }
    }
}
