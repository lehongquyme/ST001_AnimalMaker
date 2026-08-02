package com.tqascend.lionandfriends.maker.utils
import android.content.Context
import com.bumptech.glide.GlideBuilder
import com.bumptech.glide.annotation.GlideModule
import com.bumptech.glide.load.engine.cache.InternalCacheDiskCacheFactory
import com.bumptech.glide.load.engine.cache.LruResourceCache
import com.bumptech.glide.module.AppGlideModule

@GlideModule
class AppGlideModule : AppGlideModule() {
    override fun applyOptions(context: Context, builder: GlideBuilder) {
        // Memory cache: 50MB
        builder.setMemoryCache(LruResourceCache(50L * 1024 * 1024))
        // Keep the original CDN files as well as preview-size decodes. This
        // prevents re-downloading the same Git-hosted layers between screens.
        builder.setDiskCache(InternalCacheDiskCacheFactory(context, 500L * 1024 * 1024))
    }
}
