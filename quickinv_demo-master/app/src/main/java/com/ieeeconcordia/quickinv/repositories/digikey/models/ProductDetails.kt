package com.ieeeconcordia.quickinv.repositories.digikey.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ProductDetails(
    @SerialName("SearchLocaleUsed") val searchLocaleUsed: IsoSearchLocale = IsoSearchLocale(),
    @SerialName("Product") val product: Product = Product(),
)
