package com.ieeeconcordia.quickinv.services.storage

/**
 * Gets the object path from a Firebase Storage URL.
 * @param url The Firebase Storage URL.
 * @return The object path.
 */
fun getObjectPathFromUrl(url: String): String {
    val urlSegments = url.split("?")[0].split("/")
    val objectPath = urlSegments.subList(7, urlSegments.size).joinToString("/")

    return objectPath.replace("%2F", "/")
}