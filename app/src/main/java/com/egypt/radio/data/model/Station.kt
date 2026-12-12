package com.egypt.radio.data.model

import com.google.gson.annotations.SerializedName

/**
 * Station as returned by the public Radio Browser directory.
 * Only publicly listed fields are used; see NOTICE.md for attribution.
 */
data class Station(
    @SerializedName("stationuuid") val stationUuid: String = "",
    @SerializedName("name") val name: String = "",
    @SerializedName("url") val url: String = "",
    @SerializedName("url_resolved") val urlResolved: String = "",
    @SerializedName("favicon") val favicon: String = "",
    @SerializedName("tags") val tags: String = "",
    @SerializedName("country") val country: String = "",
    @SerializedName("countrycode") val countryCode: String = "",
    @SerializedName("language") val language: String = "",
    @SerializedName("codec") val codec: String = "",
    @SerializedName("bitrate") val bitrate: Int = 0,
    @SerializedName("votes") val votes: Int = 0,
    @SerializedName("clickcount") val clickCount: Int = 0
) {
    /** Playable URL, preferring the server-resolved redirect target. */
    val playableUrl: String get() = urlResolved.ifBlank { url }
}
