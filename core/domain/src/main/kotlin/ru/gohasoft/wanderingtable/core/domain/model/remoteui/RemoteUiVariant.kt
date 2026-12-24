package ru.gohasoft.wanderingtable.core.domain.model.remoteui

/** A logical document. The account and HTTP validator are owned by the data layer. */
data class RemoteUiVariant(
    val id: String,
    val language: String,
    val dark: Boolean,
) {
    companion object {
        const val SUPPORT = "support"
        const val MAX_BYTES = 1024 * 1024
    }
}
