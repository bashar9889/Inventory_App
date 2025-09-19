package com.ieeeconcordia.quickinv.repositories.digikey.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Category(
    @SerialName("CategoryId") val categoryId: Int = 0,
    @SerialName("ParentId") val parentId: Int = 0,
    @SerialName("Name") val name: String = "",
    @SerialName("ProductCount") val productCount: Int = 0,
    @SerialName("NewProductCount") val newProductCount: Int = 0,
    @SerialName("ImageUrl") val imageUrl: String = "",
    @SerialName("SeoDescription") val seoDescription: String = "",
    @SerialName("ChildCategories") val childCategories: List<Category> = listOf(),
)
