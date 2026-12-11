package com.egypt.radio.data.remote

import com.egypt.radio.data.model.Station
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

interface RadioBrowserApi {
    @GET("json/stations/bycountry/egypt")
    suspend fun getEgyptStations(
        @Query("limit") limit: Int = 100,
        @Query("hidebroken") hideBroken: Boolean = true,
        @Query("order") order: String = "votes",
        @Query("reverse") reverse: Boolean = true
    ): Response<List<Station>>
}
