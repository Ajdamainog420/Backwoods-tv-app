
package app.opentv.ui.onboarding
import android.content.Context
import android.content.pm.ApplicationInfo
import app.opentv.data.db.OpenTvDatabase
import app.opentv.data.model.SourceKind
import app.opentv.data.remote.XtreamApi
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

object TestServerMigration {

    private val mutex = Mutex()
    
    fun isTestBuild(context: Context): Boolean =
        context.packageName == "com.backwoods.tv.migrationtest" &&
            (context.applicationInfo.flags and
                ApplicationInfo.FLAG_DEBUGGABLE) != 0

    
    fun authorizeTestAccount(
        context: Context,
        username: String
    ) {
        require(isTestBuild(context))
        require(username.isNotBlank())

        context.getSharedPreferences(
            "migration_test", Context.MODE_PRIVATE
        ).edit()
            .putString("test_username", username)
            .apply()
    }

    fun isTestAccount(
        context: Context,
        username: String?
    ): Boolean =
        isTestBuild(context) &&
        !username.isNullOrBlank() &&
        username == context.getSharedPreferences(
            "migration_test", Context.MODE_PRIVATE
        ).getString("test_username", null)

    private val approvedServers = setOf(
        "http://hungrylion.cyou:826",
        "http://test.hungrylion.cyou:826"
    )

    private val api = XtreamApi(
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .callTimeout(60, TimeUnit.SECONDS)
            .followRedirects(false)
            .followSslRedirects(false)
            .build()
    )

    suspend fun migrate(
    context: Context,
    database: OpenTvDatabase,
        sourceId: Long,
        targetUrl: String,
        testUsername: String
    ): Int = mutex.withLock {

        require(targetUrl in approvedServers)
        require(isTestBuild(context))
        require(isTestAccount(context, testUsername))

        val current = database.sources().byId(sourceId)
            ?: error("Saved account not found")

        require(current.kind == SourceKind.XTREAM)
        require(current.name == "Backwoods TV")
        require(current.url in approvedServers)
        require(current.username == testUsername)

        if (current.url == targetUrl) {
            return@withLock 0
        }

        val candidate = current.copy(url = targetUrl)

        api.verifyMigrationTarget(
            candidate,
            allowHttpTest = true
        )

        val existingChannels =
            database.channels().forSource(sourceId)

        val availableIds = api.liveStreams(candidate)
            .map { it.streamId }
            .toSet()

        check(existingChannels.isNotEmpty())
        check(availableIds.isNotEmpty())

        check(existingChannels.all {
            it.streamId in availableIds
        }) {
            "New server channel list does not match"
        }

        database.applyTestServerMigration(
            current,
            targetUrl
        )
    }
}
