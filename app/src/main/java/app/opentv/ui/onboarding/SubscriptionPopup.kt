
package app.opentv.ui.onboarding

import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.*
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.opentv.core.ServiceLocator
import app.opentv.data.model.Source
import app.opentv.data.model.SourceKind
import kotlinx.coroutines.CancellationException
import java.text.DateFormat
import java.util.Date
import kotlin.math.ceil

@Composable
fun SubscriptionPopup(
    source: Source?,
    canShow: Boolean = true
) {
    val context = LocalContext.current

    var dismissed by rememberSaveable(source?.id) {
        mutableStateOf(false)
    }

    var loaded by remember(source) {
        mutableStateOf(false)
    }

    var expiration by remember(source) {
        mutableStateOf<Long?>(null)
    }

    LaunchedEffect(source, dismissed) {
        if (source == null ||
            source.kind != SourceKind.XTREAM ||
            dismissed
        ) return@LaunchedEffect

        try {
            expiration = ServiceLocator.get(context)
                .sourceRepository
                .accountExpiration(source)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            expiration = null
        }

        loaded = true
    }

    if (!loaded || dismissed || !canShow) return

    val expiry = expiration
    val remaining = expiry?.let {
        ceil(
            (it - System.currentTimeMillis()) /
                86400000.0
        ).toLong().coerceAtLeast(0L)
    }

    val statusColor = when {
        remaining == null -> Color.Gray
        remaining <= 3 -> Color(0xFFEF4444)
        remaining <= 7 -> Color(0xFFEAB308)
        else -> Color(0xFF22C55E)
    }

    AlertDialog(
        onDismissRequest = { dismissed = true },
        title = {
            Text(
                "BACKWOODS TV",
                color = Color(0xFFEF4444)
            )
        },
        text = {
            Column(
                horizontalAlignment =
                    Alignment.CenterHorizontally,
                verticalArrangement =
                    Arrangement.spacedBy(12.dp)
            ) {
                Text("Welcome Back!")

                Text("Subscription expires")

                Text(
                    text = expiry?.let {
                        DateFormat.getDateInstance(
                            DateFormat.LONG
                        ).format(Date(it))
                    } ?: "Date unavailable",
                    style = MaterialTheme.typography.headlineSmall
                )

                Text(
                    text = when {
                        remaining == null ->
                            "Unable to confirm expiration"
                        expiry <= System.currentTimeMillis() ->
                            "Subscription expired"
                        remaining == 1L ->
                            "1 day remaining"
                        else ->
                            "$remaining days remaining"
                    },
                    color = statusColor
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { dismissed = true }
            ) {
                Text("CONTINUE WATCHING")
            }
        }
    )
}
