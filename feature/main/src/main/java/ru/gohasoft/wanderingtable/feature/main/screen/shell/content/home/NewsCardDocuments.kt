package ru.gohasoft.wanderingtable.feature.main.screen.shell.content.home

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import ru.gohasoft.wanderingtable.core.domain.model.remoteui.RemoteUiVariant
import ru.gohasoft.wanderingtable.core.domain.repository.RemoteUiRepository
import ru.gohasoft.wanderingtable.core.remotecompose.RemoteDocumentSource
import ru.gohasoft.wanderingtable.feature.main.components.NewsDocumentState
import ru.gohasoft.wanderingtable.feature.main.components.toNewsDocumentState

/** Owned by HomeViewModel. Several lazy rows can use one component at the same time. */
internal class NewsCardDocuments(
    private val scope: CoroutineScope,
    private val repository: RemoteUiRepository,
    private val render: (RemoteUiVariant, NewsDocumentState?) -> Unit,
) {
    private val jobs = mutableMapOf<RemoteUiVariant, Job>()
    private val visible = mutableMapOf<RemoteUiVariant, Int>()
    private val recent = linkedSetOf<RemoteUiVariant>()

    fun show(variant: RemoteUiVariant) {
        visible[variant] = visible.getOrDefault(variant, 0) + 1
        recent.remove(variant)
        if (variant !in jobs) load(variant)
    }

    fun hide(variant: RemoteUiVariant) {
        val count = visible[variant] ?: return
        if (count > 1) {
            visible[variant] = count - 1
            return
        }
        visible.remove(variant)
        // Keep a short scroll-back window, including failures, independently of feed pagination.
        recent.add(variant)
        if (recent.size > MAX_RECENT) {
            val oldest = recent.first()
            recent.remove(oldest)
            jobs.remove(oldest)?.cancel()
            render(oldest, null)
        }
    }

    fun refresh() {
        jobs.values.forEach { it.cancel() }
        jobs.clear()
        recent.forEach { render(it, null) }
        recent.clear()
        visible.keys.forEach(::load)
    }

    private fun load(variant: RemoteUiVariant) {
        jobs[variant] = scope.launch {
            repository.getDocument(variant, RemoteDocumentSource.Companion::decode).collect { result ->
                render(variant, result.toNewsDocumentState())
            }
        }
    }

    private companion object {
        const val MAX_RECENT = 4
    }
}
