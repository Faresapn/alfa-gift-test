package com.andro.androiddeveloperatalfagift

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.request.crossfade
import dagger.hilt.android.HiltAndroidApp
import okio.Path.Companion.toOkioPath

@HiltAndroidApp
class MoviesApp : Application(), SingletonImageLoader.Factory {

    /** A generous disk cache keeps posters visible when the app is opened offline. */
    override fun newImageLoader(context: PlatformContext): ImageLoader = ImageLoader.Builder(context)
        .crossfade(220)
        .memoryCache { MemoryCache.Builder().maxSizePercent(context, 0.25).build() }
        .diskCache {
            DiskCache.Builder()
                .directory(context.cacheDir.resolve("posters").toOkioPath())
                .maxSizeBytes(250L * 1024 * 1024)
                .build()
        }
        .build()
}
