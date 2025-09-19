package com.ieeeconcordia.quickinv.repositories.digikey.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ProductVariation(
    @SerialName("DigiKeyProductNumber") val digiKeyProductNumber: String = "",
    @SerialName("PackageType") val packageType: PackageType = PackageType(),
    @SerialName("StandardPricing") val standardPricing: List<PriceBreak> = listOf(),
    @SerialName("MyPricing") val myPricing: List<PriceBreak> = listOf(),
    @SerialName("MarketPlace") val marketPlace: Boolean = false,
    @SerialName("TariffActive") val tariffActive: Boolean = false,
    @SerialName("Supplier") val supplier: Supplier = Supplier(),
    @SerialName("QuantityAvailableforPackageType") val quantityAvailableforPackageType: Int = 0,
    @SerialName("MaxQuantityForDistribution") val maxQuantityForDistribution: Int = 0,
    @SerialName("MinimumOrderQuantity") val minimumOrderQuantity: Int = 0,
    @SerialName("StandardPackage") val standardPackage: Int = 0,
    @SerialName("DigiReelFee") val digiReelFee: Float = 0f,
)
