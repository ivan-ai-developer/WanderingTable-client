package ru.gohasoft.wanderingtable.feature.main.deeplink

import dagger.hilt.android.scopes.ActivityRetainedScoped
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import ru.gohasoft.wanderingtable.domain.game.model.event.GameEvent

/** A single-use handoff for online-only details. Participant data never enters saved state. */
@ActivityRetainedScoped
internal class EventLinkDetails @Inject constructor() {
    private val pending = MutableStateFlow<GameEvent?>(null)
    val updates = pending.asStateFlow()

    fun offer(event: GameEvent) {
        pending.value = event
    }

    fun take(id: String): GameEvent? {
        val event = pending.value?.takeIf { it.id == id } ?: return null
        return event.takeIf { pending.compareAndSet(event, null) }
    }
}
