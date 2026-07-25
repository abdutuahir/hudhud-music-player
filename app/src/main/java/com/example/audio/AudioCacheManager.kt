package com.example.audio

import android.content.Context
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import java.io.File

@OptIn(UnstableApi::class)
object AudioCacheManager {
    private var simpleCache: SimpleCache? = null
    private const val MAX_CACHE_SIZE: Long = 250 * 1024 * 1024 // 250 MB

    @Synchronized
    fun getCache(context: Context): SimpleCache? {
        if (simpleCache == null) {
            try {
                val cacheDir = File(context.cacheDir, "media3_audio_cache")
                if (!cacheDir.exists()) {
                    cacheDir.mkdirs()
                }
                val evictor = LeastRecentlyUsedCacheEvictor(MAX_CACHE_SIZE)
                simpleCache = SimpleCache(cacheDir, evictor)
            } catch (e: Throwable) {
                Log.e("AudioCacheManager", "Failed to initialize SimpleCache: ${e.message}")
                simpleCache = null
            }
        }
        return simpleCache
    }

    fun createCacheDataSourceFactory(context: Context): DataSource.Factory {
        val httpDataSourceFactory = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(15000)
            .setReadTimeoutMs(15000)

        val upstreamFactory = DefaultDataSource.Factory(context, httpDataSourceFactory)

        val cache = try {
            getCache(context)
        } catch (e: Throwable) {
            null
        }

        return if (cache != null) {
            try {
                CacheDataSource.Factory()
                    .setCache(cache)
                    .setUpstreamDataSourceFactory(upstreamFactory)
                    .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
            } catch (e: Throwable) {
                upstreamFactory
            }
        } else {
            upstreamFactory
        }
    }

    fun getCacheSizeBytes(context: Context): Long {
        return try {
            getCache(context)?.cacheSpace ?: 0L
        } catch (e: Exception) {
            0L
        }
    }

    fun clearCache(context: Context): Boolean {
        return try {
            val cacheDir = File(context.cacheDir, "media3_audio_cache")
            simpleCache?.release()
            simpleCache = null
            if (cacheDir.exists()) {
                cacheDir.deleteRecursively()
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}

