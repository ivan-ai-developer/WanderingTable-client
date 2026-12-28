package ru.gohasoft.wanderingtable.feature.main.screen.newsdetail

import ru.gohasoft.wanderingtable.core.domain.model.remoteui.RemoteUiVariant
import ru.gohasoft.wanderingtable.core.remotecompose.RemoteDocumentSource

import ru.gohasoft.wanderingtable.core.presentation.utils.resource.TextResource
import ru.gohasoft.wanderingtable.feature.main.model.NewsItemUi

internal data class NewsDetailState(
    val isLoading: Boolean = true,
    val news: NewsItemUi? = null,
    val variant: RemoteUiVariant? = null,
    val source: RemoteDocumentSource? = null,
    val canEdit: Boolean = false,
    val error: TextResource? = null,
)
