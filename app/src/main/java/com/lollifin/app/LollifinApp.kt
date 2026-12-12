package com.lollifin.app

import android.app.Application
import android.graphics.Bitmap
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.lollifin.app.data.cache.AppDiskCache
import com.lollifin.app.data.network.AppNetworkClient
import com.lollifin.app.data.preferences.UserPreferencesRepository

class LollifinApp : Application(), ImageLoaderFactory {
    lateinit var preferencesRepository: UserPreferencesRepository
        private set

    override fun onCreate() {
        super.onCreate()
        AppNetworkClient.init(applicationContext)
        AppDiskCache.init(applicationContext)
        preferencesRepository = UserPreferencesRepository(applicationContext)
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .okHttpClient { AppNetworkClient.imageOkHttpClient }
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizeBytes(250L * 1024 * 1024)
                    .build()
            }
            .respectCacheHeaders(false)
            .bitmapConfig(Bitmap.Config.HARDWARE)
            .crossfade(false)
            .build()
    }
}

