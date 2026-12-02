
package app.opentv.ui.onboarding

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class RemoteConfig(
    val serverUrl: String,
    val announcement: String,
    val maintenance: Boolean
)

private const val CONFIG_URL =
    "https://backwoods-tv-panel.ajnchelle2016.workers.dev/api/config"

private const val TEST_CONFIG_URL =
    "https://backwoods-tv-panel.ajnchelle2016.workers.dev/api/test-config"

    private const val TEST_CONFIG_URL =
        "https://backwoods-tv-panel-1.onrender.com/api/test-config"

    private const val TEST_SERVER_URL =
        "http://test.hungrylion.cyou:826"

    private val approvedHosts = setOf(
        "hungrylion.cyou"
    )

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .callTimeout(15, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    fun validateServerUrl(server: String): String {

        val url = server.trim().toHttpUrlOrNull()
            ?: error("Invalid server address")

        require(url.host in approvedHosts) {
            "Unapproved server hostname"
        }

        require(url.username.isEmpty())
        require(url.password.isEmpty())
        require(url.query == null)
        require(url.fragment == null)
        require(url.encodedPath == "/")

        require(
            (url.isHttps && url.port == 443) ||
            (
                url.scheme == "http" &&
                url.host == "hungrylion.cyou" &&
                url.port == 826
            )
        ) {
            "Unapproved server connection"
        }

        return url.toString().trimEnd('/')
    }

    suspend fun fetch(): RemoteConfig =
        fetchFrom(CONFIG_URL, false)

    suspend fun fetchTest(): RemoteConfig =
        fetchFrom(TEST_CONFIG_URL, true)

    private suspend fun fetchFrom(
        configUrl: String,
        testMode: Boolean
    ): RemoteConfig =
        withContext(Dispatchers.IO) {

            val request = Request.Builder()
                .url(configUrl)
                .header("Cache-Control", "no-cache")
                .get()
                .build()

            client.newCall(request).execute().use { response ->

                if (!response.isSuccessful) {
                    error("Unable to connect to Backwoods TV")
                }

                val body = response.body?.string()
                    ?: error("Empty configuration")

                val json = JSONObject(body)

                val server = json.getString("server_url")
                    .trim()
                    .trimEnd('/')

                val validatedServer =
                    if (testMode && server == TEST_SERVER_URL) {
                        TEST_SERVER_URL
                    } else {
                        validateServerUrl(server)
                    }

                RemoteConfig(
                    serverUrl = validatedServer,
                    announcement = json.getString("announcement"),
                    maintenance = json.getBoolean("maintenance")
                )
            }
        }
}
