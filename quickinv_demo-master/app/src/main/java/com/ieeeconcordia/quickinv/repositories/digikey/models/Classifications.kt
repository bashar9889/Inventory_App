package com.ieeeconcordia.quickinv.repositories.digikey.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Classifications(
    @SerialName("ReachStatus") val reachStatus: String = "",
    @SerialName("RohsStatus") val rohsStatus: String = "",
    @SerialName("MoistureSensitivityLevel") val moistureSensitivityLevel: String = "",
    @SerialName("ExportControlClassNumber") val exportControlClassNumber: String = "",
    @SerialName("HtsusCode") val htsusCode: String = "",
)
