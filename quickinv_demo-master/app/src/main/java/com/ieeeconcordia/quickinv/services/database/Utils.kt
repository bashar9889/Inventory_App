package com.ieeeconcordia.quickinv.services.database

import kotlin.reflect.KClass

/**
 * Returns a map of valid KClasses and their string representations.
 * @param classAsKey Whether to return the string representation of the KClass or the KClass itself as the key.
 * @return The map of valid KClasses and their string representations.
 */
fun getValidKClasses(classAsKey: Boolean = true): Map<*, *> {
    return if (classAsKey) mapOf(
        String::class to "string",
        Int::class to "int",
        Float::class to "float",
        Boolean::class to "boolean"
    ) else mapOf(
        "string" to String::class,
        "int" to Int::class,
        "float" to Float::class,
        "boolean" to Boolean::class
    )
}

/**
 * Returns a KClass from its string representation.
 * @param stringType The string representation of the KClass.
 * @return The KClass.
 */
fun getKClassFromStringType(stringType: String): KClass<*> {
    return when (stringType.trim().lowercase()) {
        "string" -> String::class
        "int" -> Int::class
        "float" -> Float::class
        "boolean" -> Boolean::class
        else -> Any::class
    }
}