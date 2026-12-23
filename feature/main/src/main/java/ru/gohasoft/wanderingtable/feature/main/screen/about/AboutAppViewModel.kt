package ru.gohasoft.wanderingtable.feature.main.screen.about

import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.Back
import ru.gohasoft.wanderingtable.core.presentation.navigation.router.Router
import ru.gohasoft.wanderingtable.core.presentation.viewmodel.MviViewModel
import ru.gohasoft.wanderingtable.feature.main.AppVersionName

@HiltViewModel
internal class AboutAppViewModel @Inject constructor(
    private val router: Router,
    @AppVersionName versionName: String,
) : MviViewModel<AboutAppState, AboutAppEvent, Unit>() {

    override val state = MutableStateFlow(AboutAppState(versionName)).asStateFlow()

    override fun onEvent(event: AboutAppEvent) {
        when (event) {
            AboutAppEvent.OnBackClick -> router.execute(Back())
        }
    }
}
