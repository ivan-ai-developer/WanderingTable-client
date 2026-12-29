package ru.gohasoft.wanderingtable.feature.main.deeplink

import dagger.hilt.android.scopes.ActivityRetainedScoped
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow

/** NewRoot may reuse the shell and its saved tab. Also select Home in the shell itself. */
@ActivityRetainedScoped
internal class HomeTabRequests @Inject constructor() {
    private val requests = Channel<Unit>(Channel.CONFLATED)
    val selections = requests.receiveAsFlow()

    fun selectHome() {
        requests.trySend(Unit)
    }
}
