package com.ieeeconcordia.quickinv.repositories.digikey.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ProductDescription(
    @SerialName("ProductDescription") val productDescription: String = "",
    @SerialName("DetailedDescription") val detailedDescription: String = "",
)
