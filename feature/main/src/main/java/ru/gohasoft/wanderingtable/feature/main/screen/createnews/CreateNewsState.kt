package ru.gohasoft.wanderingtable.feature.main.screen.createnews

import ru.gohasoft.wanderingtable.core.presentation.utils.resource.TextResource

internal data class CreateNewsState(
    val isEditing: Boolean = false,
    val isLoading: Boolean = false,
    val loadError: TextResource? = null,
    val title: String = "",
    val content: String = "",
    val originalImageUrl: String? = null,
    val imageUri: String? = null,
    val removeImage: Boolean = false,
    val isSubmitting: Boolean = false,
    val formError: TextResource? = null,
) {
    val image: String? get() = if (removeImage) null else imageUri ?: originalImageUrl
}
