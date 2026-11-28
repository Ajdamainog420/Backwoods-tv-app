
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

object RemoteConfigManager {

    private const val CONFIG_URL =
        "https://backwoods-tv-panel-1.onrender.com/api/config"

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .callTimeout(15, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    suspend fun fetch(): RemoteConfig =
        withContext(Dispatchers.IO) {

            val request = Request.Builder()
                .url(CONFIG_URL)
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
                val url = server.toHttpUrlOrNull()
                    ?: error("Invalid server address")

                require(url.username.isEmpty())
                require(url.password.isEmpty())
                require(url.query == null)
                require(url.fragment == null)

                require(
                    url.isHttps ||
                    (
                        url.host == "hungrylion.cyou" &&
                        url.port == 826
                    )
                ) {
                    "Unapproved server address"
                }

                RemoteConfig(
                    serverUrl = server.trimEnd('/'),
                    announcement = json.getString("announcement"),
                    maintenance = json.getBoolean("maintenance")
                )
            }
        }
}
