package com.leking.lionandfriends.maker.data.datalocal.api

import com.leking.lionandfriends.maker.data.model.api.CharacterResponse
import com.leking.lionandfriends.maker.data.model.api.PartAPI
import retrofit2.Response
import retrofit2.http.GET

interface CatalogueApi {
    @GET("api/ST183_PrincessAvatarMaker")
    suspend fun getData(): Response<CharacterResponse>
}