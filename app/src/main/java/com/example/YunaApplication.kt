package com.example

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache

/**
 * App-wide cache configuration.
 *
 * Firestore's persistent local cache serves database-backed screens across app
 * restarts; Coil's shared image loader caches remote images in memory and on disk.
 */
class YunaApplication : Application(), ImageLoaderFactory {
    val mediaCache: SimpleCache by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        SimpleCache(
            cacheDir.resolve("yuna_media_cache"),
            LeastRecentlyUsedCacheEvictor(MEDIA_DISK_CACHE_SIZE_BYTES),
            StandaloneDatabaseProvider(this)
        )
    }
    override fun onCreate() {
        super.onCreate()

        // Configure the default Firestore database before repositories create it.
        val firestore = FirebaseFirestore.getInstance()
        firestore.firestoreSettings = FirebaseFirestoreSettings.Builder()
            .setPersistenceEnabled(true)
            .setCacheSizeBytes(FIRESTORE_CACHE_SIZE_BYTES)
            .build()
    }

    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.20)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("yuna_image_cache"))
                    .maxSizeBytes(IMAGE_DISK_CACHE_SIZE_BYTES)
                    .build()
            }
            .respectCacheHeaders(false)
            .build()

    private companion object {
        const val FIRESTORE_CACHE_SIZE_BYTES = 256L * 1024L * 1024L
        const val IMAGE_DISK_CACHE_SIZE_BYTES = 256L * 1024L * 1024L
        const val MEDIA_DISK_CACHE_SIZE_BYTES = 512L * 1024L * 1024L
    }
}
