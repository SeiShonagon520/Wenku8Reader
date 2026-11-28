package com.hoshino.wenku8reader.ui.bookcase

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.hoshino.wenku8reader.ui.components.LocalReduceMotion
import com.hoshino.wenku8reader.ui.components.ReaderMotion

@Composable
internal fun BookcaseViewSwitcher(
    mode: BookcaseViewMode,
    itemCount: Int,
    modifier: Modifier = Modifier,
    content: @Composable (BookcaseViewMode) -> Unit,
) {
    val skipMotion = LocalReduceMotion.current || itemCount > 60
    AnimatedContent(
        targetState = mode,
        transitionSpec = {
            if (skipMotion) (EnterTransition.None togetherWith ExitTransition.None).using(null)
            else with(ReaderMotion) { replace() }
        },
        modifier = modifier,
        label = "bookcaseLayout",
    ) { content(it) }
}
