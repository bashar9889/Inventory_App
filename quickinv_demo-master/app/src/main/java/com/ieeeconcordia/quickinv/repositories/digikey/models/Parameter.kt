package com.ieeeconcordia.quickinv.repositories.digikey.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Parameter(
    @SerialName("ParameterId") val parameterId: Int = 0,
    @SerialName("ParameterText") val parameterText: String = "",
    @SerialName("ParameterType") val parameterType: ParameterType = ParameterType.NONE,
    @SerialName("ValueId") val valueId: String = "",
    @SerialName("ValueText") val valueText: String = "",
)

@Serializable
enum class ParameterType(val value: String) {
    NONE("None"), // does not exist in the DIGIKEY API
    @SerialName("String") STRING("String"),
    @SerialName("Integer") INTEGER("Integer"),
    @SerialName("Double") DOUBLE("Double"),
    @SerialName("UnitOfMeasure") UNIT_OF_MEASURE("UnitOfMeasure"),
    @SerialName("CoupleUnitOfMeasure") COUPLED_UNIT_OF_MEASURE("CoupledUnitOfMeasure"),
    @SerialName("RangeUnitOfMeasure") RANGE_UNIT_OF_MEASURE("RangeUnitOfMeasure"),
}