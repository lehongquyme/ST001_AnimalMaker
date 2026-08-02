package com.tqascend.lionandfriends.maker.data.usecase

import android.content.Context
import android.util.Log
import com.bumptech.glide.Glide
import com.bumptech.glide.Priority
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.tqascend.lionandfriends.maker.data.datalocal.api.ApiResult
import com.tqascend.lionandfriends.maker.data.datalocal.api.RemoteDataSource
import com.tqascend.lionandfriends.maker.data.datalocal.manager.AppDataManager
import com.tqascend.lionandfriends.maker.data.model.custom.CustomModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GetCatalogueUseCase @Inject constructor(
    private val remoteDataSource: RemoteDataSource,
    private val appDataManager: AppDataManager,
    @ApplicationContext private val context: Context
) {
    companion object { private const val TAG = "GetCatalogueUseCase" }

    suspend operator fun invoke(): Result<List<CustomModel>> = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "🌐 Fetching catalogue...")
            when (val result = remoteDataSource.fetchTemplates()) {
                is ApiResult.Success -> {
                    Log.d(TAG, "✅ API ${result.data.size} templates")
                    appDataManager.prependOnlineTemplates(result.data)

                    // Schedule only the first visible avatars. Do not block API/data
                    // delivery while every remote image is downloaded from GitHub.
                    preloadFirstAvatars(result.data)

                    Result.success(result.data)
                }
                is ApiResult.Error -> {
                    Log.e(TAG, "❌ API error: ${result.message}")
                    Result.failure(Exception(result.message))
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ error: ${e.message}", e)
            Result.failure(e)
        }
    }

    private fun preloadFirstAvatars(templates: List<CustomModel>) {
        templates.asSequence()
            .filter { it.avatar.isNotEmpty() }
            .take(8)
            .forEach { model ->
                Glide.with(context)
                    .load(model.avatar)
                    .diskCacheStrategy(DiskCacheStrategy.ALL)
                    .centerCrop()
                    .priority(Priority.HIGH)
                    .preload(256, 256)
            }
    }
}
