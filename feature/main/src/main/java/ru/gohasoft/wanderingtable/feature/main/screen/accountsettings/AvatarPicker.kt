package ru.gohasoft.wanderingtable.feature.main.screen.accountsettings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.dropUnlessResumed
import coil3.compose.rememberAsyncImagePainter
import ru.gohasoft.wanderingtable.core.uikit.components.avatar.LargeProfileAvatar
import ru.gohasoft.wanderingtable.core.uikit.theme.WanderingTableSpacing
import ru.gohasoft.wanderingtable.feature.main.R

@Composable
internal fun AvatarPicker(
    name: String,
    initials: String,
    avatarUrl: String?,
    enabled: Boolean,
    onPhotoPicked: (String) -> Unit,
) {
    val picker = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        if (uri != null) onPhotoPicked(uri.toString())
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(WanderingTableSpacing.m),
    ) {
        LargeProfileAvatar(
            initials = initials,
            photo = avatarUrl?.let { rememberAsyncImagePainter(it) },
            modifier = Modifier.size(88.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            OutlinedButton(
                enabled = enabled,
                onClick = dropUnlessResumed {
                    picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly))
                },
            ) {
                Text(
                    text = stringResource(
                        if (avatarUrl == null) R.string.account_avatar_add else R.string.account_avatar_change
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}
