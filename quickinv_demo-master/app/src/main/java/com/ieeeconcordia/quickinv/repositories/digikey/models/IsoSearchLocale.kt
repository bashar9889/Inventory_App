package com.ieeeconcordia.quickinv.repositories.digikey.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class IsoSearchLocale(
    @SerialName("Site") val site: String = "",
    @SerialName("Language") val language: String = "",
    @SerialName("Currency") val currency: String = "",
)
