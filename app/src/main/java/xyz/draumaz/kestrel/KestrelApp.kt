package xyz.draumaz.kestrel

import android.app.Application
import coil3.EventListener
import coil3.ImageLoader
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.disk.directory
import coil3.gif.AnimatedImageDecoder
import coil3.memory.MemoryCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import coil3.video.VideoFrameDecoder
import xyz.draumaz.kestrel.core.Analytics
import xyz.draumaz.kestrel.core.net.Http
import xyz.draumaz.kestrel.ui.ButtonHaptics

class KestrelApp : Application(), SingletonImageLoader.Factory {
    override fun onCreate() {
        super.onCreate()
        appInstance = AppContainer(this)
        app.settings.reload()
        app.start()
        app.session.reload()

        // Before the first Compose view exists, so every window gets hooked.
        ButtonHaptics.install()

        Analytics.init(this)
        // Background inbox notifications (opt-in).
        app.inbox.onAppStart()
    }

    /** One image pipeline: shared OkHttp pool, big memory + disk caches, GIF + video frames. */
    override fun newImageLoader(context: android.content.Context): ImageLoader =
        ImageLoader.Builder(context)
            .components {
                add(OkHttpNetworkFetcherFactory(callFactory = { Http.client }))
                add(AnimatedImageDecoder.Factory())
                add(VideoFrameDecoder.Factory())
            }
            .memoryCache { MemoryCache.Builder().maxSizePercent(context, 0.25).build() }
            .diskCache {
                // Settings → Image cache size (read once: the loader is built once).
                DiskCache.Builder().directory(context.cacheDir.resolve("image_cache"))
                    .maxSizeBytes(app.settings.value.imageCacheMb.toLong() shl 20).build()
            }
            .crossfade(true)
            // Anonymous error stats: only which kind of host an image failed on.
            .eventListener(object : EventListener() {
                override fun onError(request: ImageRequest, result: ErrorResult) {
                    val url = request.data as? String ?: return
                    if (result.throwable is java.util.concurrent.CancellationException) return
                    Analytics.mediaError(url.toHttpUrlOrNull()?.host, "image")
                }
            })
            .build()
}
