
/*
 * Backwoods TV remote configuration state.
 * Licensed under the GNU General Public License v3.0 or later.
 */
package app.opentv.ui.onboarding

import androidx.compose.runtime.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

data class BackwoodsPanelState(
    val config: RemoteConfig? = null,
    val unavailable: Boolean = false
)

@Composable
fun rememberBackwoodsPanelState(
    lifecycle: Lifecycle,
    enabled: Boolean
): BackwoodsPanelState {

    var state by remember {
        mutableStateOf(BackwoodsPanelState())
    }

    LaunchedEffect(lifecycle, enabled) {

        if (!enabled) {
            state = BackwoodsPanelState()
            return@LaunchedEffect
        }

        lifecycle.repeatOnLifecycle(
            Lifecycle.State.STARTED
        ) {
            while (true) {
                try {
                    val config = RemoteConfigManager.fetch()

                    state = BackwoodsPanelState(
                        config = config,
                        unavailable = false
                    )

                } catch (e: CancellationException) {
                    throw e

                } catch (e: Exception) {
                    state = state.copy(
                        unavailable = true
                    )
                }

                delay(60_000L)
            }
        }
    }

    return state
}
