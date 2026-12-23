package ru.gohasoft.wanderingtable.feature.main.screen.about

import android.content.res.Configuration
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.dropUnlessResumed
import kotlinx.serialization.Serializable
import ru.gohasoft.wanderingtable.core.presentation.navigation.screen.compose.ComposableScreen
import ru.gohasoft.wanderingtable.core.presentation.viewmodel.MviContent
import ru.gohasoft.wanderingtable.core.uikit.components.appbar.BackTopBar
import ru.gohasoft.wanderingtable.core.uikit.theme.WanderingTableSpacing
import ru.gohasoft.wanderingtable.core.uikit.theme.WanderingTableTheme
import ru.gohasoft.wanderingtable.feature.main.R
import ru.gohasoft.wanderingtable.core.uikit.R as UiKitR

@Serializable
internal data object AboutAppScreen : ComposableScreen() {
    @Composable
    override fun Content() {
        MviContent(hiltViewModel<AboutAppViewModel>()) { state ->
            AboutAppContent(state, ::onEvent)
        }
    }
}

@Composable
internal fun AboutAppContent(
    state: AboutAppState,
    onEvent: (AboutAppEvent) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
    ) {
        BackTopBar(
            onBack = dropUnlessResumed { onEvent(AboutAppEvent.OnBackClick) },
            title = stringResource(R.string.about_app_title),
            backContentDescription = stringResource(R.string.main_action_back),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(WanderingTableSpacing.l),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier.widthIn(max = 360.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val context = LocalContext.current
                val size = 112.dp
                val pixels = with(LocalDensity.current) { size.roundToPx() }
                // The launcher resource is an adaptive drawable, which painterResource cannot load.
                val icon = remember(context, pixels) {
                    requireNotNull(context.getDrawable(UiKitR.mipmap.ic_launcher))
                        .toBitmap(pixels, pixels)
                        .asImageBitmap()
                }
                Image(
                    bitmap = icon,
                    contentDescription = stringResource(R.string.about_app_icon),
                    modifier = Modifier.size(size),
                )
                Spacer(Modifier.height(WanderingTableSpacing.l))
                Text(
                    text = stringResource(R.string.about_app_version, state.versionName),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(WanderingTableSpacing.m))
                Text(
                    text = stringResource(R.string.about_app_description),
                    style = MaterialTheme.typography.bodyLarge,
                    lineHeight = 22.sp,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Preview(name = "Light")
@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, locale = "ru")
@Composable
private fun AboutAppPreview() {
    WanderingTableTheme {
        AboutAppContent(AboutAppState(versionName = "0.0.1")) {}
    }
}
