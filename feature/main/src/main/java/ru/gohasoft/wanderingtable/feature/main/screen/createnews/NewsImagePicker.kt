package ru.gohasoft.wanderingtable.feature.main.screen.createnews

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.dropUnlessResumed
import ru.gohasoft.wanderingtable.core.uikit.theme.WanderingTableSpacing
import ru.gohasoft.wanderingtable.feature.main.R
import ru.gohasoft.wanderingtable.feature.main.components.NewsImage

@Composable
internal fun NewsImagePicker(
    image: String?,
    enabled: Boolean,
    onEvent: (CreateNewsEvent) -> Unit,
) {
    val picker = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        if (uri != null) onEvent(CreateNewsEvent.OnImageSelected(uri.toString()))
    }

    Column(verticalArrangement = Arrangement.spacedBy(WanderingTableSpacing.s)) {
        NewsImage(source = image, showPreviewError = true)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(WanderingTableSpacing.s),
        ) {
            OutlinedButton(
                modifier = Modifier.weight(1f),
                enabled = enabled,
                onClick = dropUnlessResumed {
                    picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly))
                },
            ) {
                Text(
                    text = stringResource(
                        if (image == null) R.string.news_image_add else R.string.news_image_change
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            if (image != null) {
                IconButton(
                    enabled = enabled,
                    onClick = { onEvent(CreateNewsEvent.OnRemoveImageClick) },
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = stringResource(R.string.news_image_remove),
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}
