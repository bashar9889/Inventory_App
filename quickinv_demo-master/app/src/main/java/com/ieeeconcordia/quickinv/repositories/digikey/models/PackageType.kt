package com.ieeeconcordia.quickinv.repositories.digikey.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PackageType(
    @SerialName("Id") val id: Int = 0,
    @SerialName("Name") val name: String = "",
)
