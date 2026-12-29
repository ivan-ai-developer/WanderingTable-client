package ru.gohasoft.wanderingtable.feature.main.components

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import ru.gohasoft.wanderingtable.domain.remoteui.model.RemoteUiVariant

@Composable
internal fun newsVariant(id: String?): RemoteUiVariant? {
    if (id.isNullOrBlank() || id == RemoteUiVariant.SUPPORT) return null
    return RemoteUiVariant(id, LocalConfiguration.current.locales[0].toLanguageTag(), isSystemInDarkTheme())
}
