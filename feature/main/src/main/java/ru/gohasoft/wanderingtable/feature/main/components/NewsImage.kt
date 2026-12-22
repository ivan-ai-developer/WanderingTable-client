package ru.gohasoft.wanderingtable.feature.main.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImagePainter
import coil3.compose.rememberAsyncImagePainter
import coil3.request.ImageRequest
import ru.gohasoft.wanderingtable.core.uikit.components.placeholder.ImageShimmer
import ru.gohasoft.wanderingtable.core.uikit.theme.WanderingTableRadius
import ru.gohasoft.wanderingtable.feature.main.R

/** The same image loader handles picker URIs and versioned public URLs. */
@Composable
internal fun NewsImage(
    source: String?,
    modifier: Modifier = Modifier,
    thumbnail: Boolean = false,
    showPreviewError: Boolean = false,
) {
    if (source.isNullOrBlank()) return

    key(source) {
        val context = LocalContext.current
        val request = remember(context, thumbnail) {
            ImageRequest.Builder(context)
                .data(source)
                .size(if (thumbnail) 800 else 1600)
                .build()
        }
        val painter = rememberAsyncImagePainter(request)
        val state by painter.state.collectAsStateWithLifecycle()
        val bounds = modifier
            .fillMaxWidth()
            .aspectRatio(if (thumbnail) 2f else 16f / 9f)
            .clip(RoundedCornerShape(WanderingTableRadius.m))
        when (state) {
            is AsyncImagePainter.State.Empty, is AsyncImagePainter.State.Loading -> ImageShimmer(bounds)
            is AsyncImagePainter.State.Success -> Image(
                painter = painter,
                contentDescription = stringResource(R.string.news_image_description),
                contentScale = if (thumbnail) ContentScale.Crop else ContentScale.Fit,
                modifier = bounds,
            )
            is AsyncImagePainter.State.Error -> if (showPreviewError) {
                Text(
                    text = stringResource(R.string.news_image_preview_error),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}
