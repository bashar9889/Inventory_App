package com.ieeeconcordia.quickinv.repositories.digikey.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PriceBreak(
    @SerialName("BreakQuantity") val breakQuantity: Int = 0,
    @SerialName("UnitPrice") val unitPrice: Float = 0f,
    @SerialName("TotalPrice") val totalPrice: Float = 0f,
)
