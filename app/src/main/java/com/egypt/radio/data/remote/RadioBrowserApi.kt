package com.egypt.radio.data.remote

import com.egypt.radio.data.model.Station
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Public, free, open-source radio directory — https://www.radio-browser.info
 *
 * The API is community-run and asks integrators to:
 *  * identify the client with a meaningful User-Agent (done in [RetrofitClient]),
 *  * keep request volume modest (done: in-memory cache + single search call),
 *  * not hammer the server (no polling, no background sync).
 */
interface RadioBrowserApi {

    @GET("json/stations/bycountrycodeexact/EG")
    suspend fun getEgyptStations(
        @Query("limit") limit: Int = 200,
        @Query("hidebroken") hideBroken: Boolean = true,
        @Query("order") order: String = "clickcount",
        @Query("reverse") reverse: Boolean = true
    ): Response<List<Station>>

    @GET("json/stations/search")
    suspend fun searchStations(
        @Query("name") name: String,
        @Query("limit") limit: Int = 60,
        @Query("hidebroken") hideBroken: Boolean = true,
        @Query("order") order: String = "clickcount",
        @Query("reverse") reverse: Boolean = true
    ): Response<List<Station>>

    /**
     * Radio Browser asks clients to report a "click" when a stream is actually
     * played so that vote/click ordering stays fair. This is a lightweight,
     * anonymous counter — it sends no device or user information.
     */
    @GET("json/url/{stationUuid}")
    suspend fun registerClick(@Path("stationUuid") stationUuid: String): Response<Any>
}
