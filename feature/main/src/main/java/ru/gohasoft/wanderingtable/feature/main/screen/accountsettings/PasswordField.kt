package ru.gohasoft.wanderingtable.feature.main.screen.accountsettings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.input.KeyboardType
import ru.gohasoft.wanderingtable.core.uikit.components.field.LabeledTextField
import ru.gohasoft.wanderingtable.core.uikit.theme.WanderingTableSpacing

@Composable
internal fun PasswordField(
    label: String,
    value: String,
    error: String?,
    enabled: Boolean,
    hint: String? = null,
    onValueChange: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(WanderingTableSpacing.xs)) {
        LabeledTextField(
            label = label,
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            keyboardType = KeyboardType.Password,
        )
        (error ?: hint)?.let { message ->
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = if (error == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
            )
        }
    }
}
