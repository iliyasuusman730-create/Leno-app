package com.example

import android.app.Application
import android.content.Context
import android.net.Uri
import android.util.Base64
import android.util.Log
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.DataSource
import coil.decode.ImageSource
import coil.fetch.FetchResult
import coil.fetch.Fetcher
import coil.fetch.SourceResult
import coil.request.Options
import com.example.util.NotificationHelper
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.launch
import okio.Buffer
import java.util.concurrent.Executor

class LenoApplication : Application(), ImageLoaderFactory {
    companion object {
        private const val TAG = "FirebaseStartup"
        var instance: LenoApplication? = null
            private set

        private val appInitScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val firestoreCallbackExecutor: Executor = Dispatchers.IO.asExecutor()

        @Volatile
        var configuredFirestoreDatabaseId: String? = null
            private set

        fun resolveFirestoreDatabaseId(context: Context? = instance): String? {
            configuredFirestoreDatabaseId?.let { if (it.isNotBlank()) return it }
            val ctx = context?.applicationContext ?: instance ?: return null
            return try {
                val id = ctx.getString(R.string.firestore_database_id).trim()
                if (id.isNotBlank()) {
                    configuredFirestoreDatabaseId = id
                    id
                } else {
                    null
                }
            } catch (_: Throwable) {
                null
            }
        }

        fun getFirestoreInstance(context: Context? = instance): FirebaseFirestore? {
            return try {
                ensureFirebaseInitialized(context)
                val dbId = resolveFirestoreDatabaseId(context)
                if (!dbId.isNullOrBlank()) {
                    FirebaseFirestore.getInstance(dbId)
                } else {
                    null
                }
            } catch (e: Throwable) {
                Log.w(TAG, "Firestore instance unavailable: ${e.message}")
                null
            }
        }

        fun ensureFirebaseInitialized(context: Context? = null) {
            val ctx = context ?: instance ?: return
            try {
                if (FirebaseApp.getApps(ctx).isEmpty()) {
                    FirebaseApp.initializeApp(ctx)
                }
                resolveFirestoreDatabaseId(ctx)
            } catch (e: Throwable) {
                Log.w(TAG, "Firebase startup notice: ${e.message}")
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        appInitScope.launch {
            try {
                NotificationHelper.createNotificationChannels(this@LenoApplication)
            } catch (e: Exception) {
                Log.w(TAG, "Notification channels notice: ${e.message}")
            }
            try {
                com.example.util.LessonProgressManager.init(this@LenoApplication)
            } catch (_: Exception) {}
            try {
                ensureFirebaseInitialized(this@LenoApplication)
                val app = FirebaseApp.getApps(this@LenoApplication).firstOrNull()
                val dbId = resolveFirestoreDatabaseId(this@LenoApplication)
                val currentUser = try { FirebaseAuth.getInstance().currentUser } catch (_: Throwable) { null }
                Log.i(TAG, "Firebase initialized: app=${app?.name}, databaseId=$dbId, authUid=${currentUser?.uid ?: "none"}")
            } catch (e: Exception) {
                Log.w(TAG, "initFirebase notice: ${e.message}")
            }
        }
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .components {
                add(DataUriFetcher.Factory())
            }
            .crossfade(true)
            .build()
    }
}

private class DataUriFetcher(
    private val dataUri: Uri,
    private val options: Options
) : Fetcher {
    override suspend fun fetch(): FetchResult {
        val raw = dataUri.toString()
        val commaIdx = raw.indexOf(',')
        if (commaIdx <= 4) {
            error("Invalid data URI")
        }
        val header = raw.substring(5, commaIdx)
        val mimeType = header.substringBefore(';').trim().ifBlank { "image/jpeg" }
        val payload = raw.substring(commaIdx + 1)
        val bytes = if (header.contains(";base64", ignoreCase = true)) {
            Base64.decode(payload, Base64.DEFAULT)
        } else {
            Uri.decode(payload).toByteArray(Charsets.UTF_8)
        }
        val buffer = Buffer().write(bytes)
        return SourceResult(
            source = ImageSource(source = buffer, context = options.context),
            mimeType = mimeType,
            dataSource = DataSource.MEMORY
        )
    }

    class Factory : Fetcher.Factory<Uri> {
        override fun create(data: Uri, options: Options, imageLoader: ImageLoader): Fetcher? {
            if (!data.scheme.equals("data", ignoreCase = true)) return null
            return DataUriFetcher(data, options)
        }
    }
}
