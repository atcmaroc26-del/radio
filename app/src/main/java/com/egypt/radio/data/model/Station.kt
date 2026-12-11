package com.egypt.radio.data.model

import com.google.gson.annotations.SerializedName

data class Station(
    @SerializedName("name") val name: String,
    @SerializedName("favicon") val favicon: String,
    @SerializedName("url_resolved") val urlResolved: String,
    @SerializedName("stationuuid") val stationUuid: String,
    @SerializedName("tags") val tags: String
)
