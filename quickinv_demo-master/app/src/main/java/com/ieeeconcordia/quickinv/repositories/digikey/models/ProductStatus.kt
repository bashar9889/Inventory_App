package com.ieeeconcordia.quickinv.repositories.digikey.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ProductStatus(
    @SerialName("Id") val id: Int = 0,
    @SerialName("Status") val status: String = "",
)
