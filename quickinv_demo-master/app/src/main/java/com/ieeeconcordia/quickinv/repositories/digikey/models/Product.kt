package com.ieeeconcordia.quickinv.repositories.digikey.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Product(
    @SerialName("Description") val description: ProductDescription = ProductDescription(),
    @SerialName("Manufacturer") val manufacturer: Manufacturer = Manufacturer(),
    @SerialName("ManufacturerProductNumber") val manufacturerProductNumber: String = "",
    @SerialName("UnitPrice") val unitPrice: Float = 0.0f,
    @SerialName("ProductUrl") val productUrl: String = "",
    @SerialName("DatasheetUrl") val datasheetUrl: String = "",
    @SerialName("PhotoUrl") val photoUrl: String = "",
    @SerialName("ProductVariations") val productVariations: List<ProductVariation> = listOf(),
    @SerialName("QuantityAvailable") val quantityAvailable: Int = 0,
    @SerialName("ProductStatus") val productStatus: ProductStatus = ProductStatus(),
    @SerialName("BackOrderNotAllowed") val backOrderNotAllowed: Boolean = false,
    @SerialName("NormallyStocking") val normallyStocking: Boolean = false,
    @SerialName("Discontinued") val discontinued: Boolean = false,
    @SerialName("EndOfLife") val endOfLife: Boolean = false,
    @SerialName("Ncnr") val ncnr: Boolean = false,
    @SerialName("PrimaryVideoUrl") val primaryVideoUrl: String = "",
    @SerialName("Parameters") val parameters: List<Parameter> = listOf(),
    @SerialName("BaseProductNumber") val baseProductNumber: BaseProduct = BaseProduct(),
    @SerialName("Category") val category: Category = Category(),
    @SerialName("DateLastBuyChance") val dateLastBuyChance: String = "",
    @SerialName("ManufacturerLeadWeeks") val manufacturerLeadWeeks: String = "",
    @SerialName("ManufacturerPublicQuantity") val manufacturerPublicQuantity: Int = 0,
    @SerialName("Series") val series: Series = Series(),
    @SerialName("ShippingInfo") val shippingInfo: String = "",
    @SerialName("Classifications") val classifications: Classifications = Classifications(),
)