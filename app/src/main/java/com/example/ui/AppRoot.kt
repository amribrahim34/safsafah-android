package com.example.ui

import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.core.push.PushLinks
import com.example.feature.onboarding.OnboardingScreen
import com.example.feature.onboarding.OnboardingStore

/** Shows onboarding first when it is due, then [main] on the screen the shopper chose. */
@Composable
fun AppRoot(store: OnboardingStore, main: @Composable (startScreen: Screen) -> Unit) {
    // A tapped notification goes straight to its link. Read before MainScreen consumes it.
    var onboarding by rememberSaveable {
        val fromLink = PushLinks.pending.value != null
        if (fromLink) store.markSeen()
        mutableStateOf(!fromLink && store.isDue())
    }
    // Not saved: it is for this first launch only, or every later rotation would reopen the quiz.
    var startOnQuiz by remember { mutableStateOf(false) }

    fun finish(quiz: Boolean) {
        store.markSeen()
        startOnQuiz = quiz
        onboarding = false
    }

    // A link that arrives while the pages are up ends them too.
    val link by PushLinks.pending.collectAsState()
    LaunchedEffect(link) { if (link != null && onboarding) finish(quiz = false) }

    if (onboarding) {
        OnboardingScreen(onStartQuiz = { finish(quiz = true) }, onBrowse = { finish(quiz = false) })
    } else {
        main(if (startOnQuiz) Screen.Quiz else Screen.Home)
    }
}
