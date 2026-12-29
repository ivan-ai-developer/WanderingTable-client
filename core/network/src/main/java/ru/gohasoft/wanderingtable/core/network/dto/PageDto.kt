package ru.gohasoft.wanderingtable.core.network.dto

import kotlinx.serialization.Serializable

/** The envelope every list endpoint returns. */
@Serializable
data class PageDto<T>(
    val content: List<T> = emptyList(),
    val page: Int = 0,
    val size: Int = 0,
    val totalElements: Int = 0,
    val totalPages: Int = 0,
)
