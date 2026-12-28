package ru.gohasoft.wanderingtable.deeplink

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityRetainedComponent
import dagger.hilt.android.scopes.ActivityRetainedScoped
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import ru.gohasoft.wanderingtable.core.deeplink.DeepLink
import ru.gohasoft.wanderingtable.core.deeplink.DeepLinkRequest
import ru.gohasoft.wanderingtable.core.domain.exception.AppException
import ru.gohasoft.wanderingtable.core.domain.exception.UnknownException
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.BackTo
import ru.gohasoft.wanderingtable.core.presentation.navigation.command.ShowSnackbar
import ru.gohasoft.wanderingtable.core.presentation.navigation.deeplink.DeepLinkHandler
import ru.gohasoft.wanderingtable.core.presentation.navigation.deeplink.DeepLinkManager
import ru.gohasoft.wanderingtable.core.presentation.navigation.deeplink.DeepLinkResult
import ru.gohasoft.wanderingtable.core.presentation.navigation.deeplink.DeepLinkState
import ru.gohasoft.wanderingtable.core.presentation.navigation.router.Router
import ru.gohasoft.wanderingtable.core.presentation.navigation.screen.compose.ComposableScreen
import ru.gohasoft.wanderingtable.core.presentation.utils.snackbarConfig

@Module
@InstallIn(ActivityRetainedComponent::class)
internal interface DeepLinkModule {
    @Binds
    fun bindManager(manager: DefaultDeepLinkManager): DeepLinkManager
}

/** One inbox per activity, shared by its entry ViewModels and the root session gate. */
@ActivityRetainedScoped
internal class DefaultDeepLinkManager @Inject constructor(
    private val router: Router,
    private val handlers: Map<Class<*>, @JvmSuppressWildcards DeepLinkHandler<*>>,
) : DeepLinkManager {
    private val pending = MutableStateFlow<DeepLinkRequest?>(null)
    val requests = pending.asStateFlow()
    private val status = MutableStateFlow(DeepLinkState.IDLE)
    override val state = status.asStateFlow()

    override fun open(request: DeepLinkRequest) {
        if (pending.value?.requestId == request.requestId) return
        status.value = DeepLinkState.WAITING_FOR_SESSION
        pending.value = request
    }

    fun pause() {
        if (pending.value != null) status.value = DeepLinkState.WAITING_FOR_SESSION
    }

    /** Runs in the gate's cancellable scope, only while the signed-in root is mounted. */
    suspend fun process(request: DeepLinkRequest, current: StateFlow<ComposableScreen?>): Boolean {
        status.value = DeepLinkState.PROCESSING
        val result = try {
            request.deepLink?.let { resolve(it) } ?: DeepLinkResult.Completed
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: AppException) {
            DeepLinkResult.Failed(error)
        } catch (error: Exception) {
            DeepLinkResult.Failed(UnknownException(error.message ?: "Deep link failed"))
        }
        currentCoroutineContext().ensureActive()
        if (pending.value != request) return false
        when (result) {
            is DeepLinkResult.Execute -> {
                val arrived = result.arrived
                // An already visible detail needs no pop. Compound actions still have side effects.
                val singlePop = result.commands.singleOrNull() as? BackTo
                if (singlePop == null || current.value?.let(singlePop::matches) != true) {
                    router.execute(*result.commands)
                }
                if (arrived != null) current.first { it != null && arrived(it) }
            }
            is DeepLinkResult.Failed -> router.execute(ShowSnackbar(result.error.snackbarConfig))
            DeepLinkResult.Completed -> Unit
        }
        if (!pending.compareAndSet(request, null)) return false
        status.value = DeepLinkState.IDLE
        return result !is DeepLinkResult.Failed
    }

    @Suppress("UNCHECKED_CAST") // @ClassKey uniquely binds the exact link type to its typed handler.
    private suspend fun <T : DeepLink> resolve(link: T): DeepLinkResult {
        val handler = handlers[link.javaClass] as? DeepLinkHandler<T>
            ?: return DeepLinkResult.Failed(UnknownException("Unsupported deep link"))
        return handler.handle(link)
    }
}
