
/*
 * This file is part of OpenTV.
 * Copyright (C) 2026 The OpenTV Contributors
 * Licensed under the GNU General Public License v3.0 or later.
 * Modified for Backwoods TV.
 */
package app.opentv.ui.onboarding

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import app.opentv.R
import app.opentv.data.model.Source
import app.opentv.data.model.SourceKind
import app.opentv.ui.SourcesViewModel
import kotlinx.coroutines.CancellationException
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

@Composable
fun AddSourceScreen(
    viewModel: SourcesViewModel,
    onFinished: () -> Unit,
    editingSourceId: Long? = null,
) {
    val ui by viewModel.ui.collectAsState()

    val existing = remember(editingSourceId, ui.sources) {
        editingSourceId?.let { id ->
            ui.sources.firstOrNull { it.id == id }
        }
    }

    var username by remember(existing?.id) {
        mutableStateOf(existing?.username ?: "")
    }

    var password by remember(existing?.id) {
        mutableStateOf(existing?.password ?: "")
    }

    var config by remember {
        mutableStateOf<RemoteConfig?>(null)
    }

    var loading by remember { mutableStateOf(true) }
    var configError by remember {
        mutableStateOf<String?>(null)
    }

    var retry by remember { mutableStateOf(0) }

    LaunchedEffect(retry) {
        loading = true
        configError = null
        config = null

        try {
            val result = RemoteConfigManager.fetch()

            val url = result.serverUrl.toHttpUrlOrNull()
                ?: error("Invalid server")

            require(url.host == "hungrylion.cyou")

            require(url.isHttps || url.port == 826)

            config = result
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            configError =
                "Unable to connect to Backwoods TV. Please retry."
        } finally {
            loading = false
        }
    }

    fun draft(serverUrl: String): Source = (
        existing ?: Source(
            name = "Backwoods TV",
            kind = SourceKind.XTREAM,
            url = serverUrl
        )
    ).copy(
        name = "Backwoods TV",
        kind = SourceKind.XTREAM,
        url = serverUrl,
        username = username.trim(),
        password = password,
        macAddress = null
    )

    val canLogin =
        username.isNotBlank() &&
        password.isNotBlank() &&
        config != null &&
        config?.maintenance == false &&
        !loading &&
        !ui.syncing &&
        !ui.testing

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 420.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(R.drawable.backwoods_logo),
                contentDescription = "Backwoods TV",
                modifier = Modifier
                    .height(200.dp)
                    .fillMaxWidth()
            )

            Spacer(Modifier.height(16.dp))

            Text(
                text = "Welcome Back",
                style = MaterialTheme.typography.headlineMedium
            )

            Text(
                text = "Sign in to your account",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(16.dp))

            if (loading) {
                CircularProgressIndicator(
                    color = Color(0xFFC62828),
                    modifier = Modifier.size(28.dp)
                )

                Text("Connecting to Backwoods TV...")
            }

            configError?.let {
                Text(
                    text = it,
                    color = MaterialTheme.colorScheme.error
                )
            }

            config?.announcement
                ?.takeIf { it.isNotBlank() }
                ?.let {
                    Card(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = it,
                            modifier = Modifier.padding(16.dp)
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                }

            if (config?.maintenance == true) {
                Text(
                    text = "Maintenance in progress. Please try again later.",
                    color = Color(0xFFEF4444)
                )
            }

            Spacer(Modifier.height(16.dp))

            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                label = { Text("Username") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password") },
                singleLine = true,
                visualTransformation =
                    PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(24.dp))

            Button(
                onClick = {
                    config?.let { current ->
                        if (!current.maintenance) {
                            viewModel.saveAndSync(
                                draft(current.serverUrl)
                            ) { ok ->
                                if (ok) onFinished()
                            }
                        }
                    }
                },
                enabled = canLogin,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFC62828),
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                if (ui.syncing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("LOGIN")
                }
            }

            if (!loading && !ui.syncing) {
                TextButton(onClick = {
                    loading = true
                    config = null
                    retry++
                }) {
                    Text(
                        if (configError != null)
                            "Retry Connection"
                        else
                            "Refresh Configuration"
                    )
                }
            }

            ui.testError?.let {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = it,
                    color = MaterialTheme.colorScheme.error
                )
            }

            ui.syncMessage?.let {
                Spacer(Modifier.height(12.dp))
                Text(it)
            }

            Spacer(Modifier.height(24.dp))

            Text(
                text = "BACKWOODS TV",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}
