package com.ieeeconcordia.quickinv.repositories

import android.content.Context
import com.ieeeconcordia.quickinv.services.database.models.Component

/**
 * An abstract class representing a repository for an external service. This class should be extended by any repository for an external service.
 * @param context The context used to initialize the repository and execute any other operations.
 */
abstract class ExternalComponentRepository(context: Context) {
    /**
     * True if the repository is authorized & connected to the external service, false otherwise: ready to use.
     * Call [connect] to authorize the repository & set this to true.
     */
    open val isReady: Boolean = false

    /**
     * The context used to initialize the repository and execute any other operations.
     */
    protected var currentContext: Context = context

    /**
     * Connects to the external service. Can be called multiple times to re-authorize the repository, but keep in mind that it will disconnect & dispose of any resources before reconnecting.
     * @return A successful [Result] if successful (duh), or an error if not.
     */
    abstract suspend fun connect(): Result<Unit>

    /**
     * Disconnects from the external service & disposes of any resources. Should be called when the given context is destroyed (i.e. activity destroyed/paused).
     * @return True if the repository was disposed successfully on this call, false otherwise. If the repository has already been disposed, returns false.
     */
    abstract fun disconnect(): Boolean

    /**
     * Gets a component by its part number from the external service.
     * @param partNumber The part number of the component to get.
     * @return A [Result] containing a pair with the component first & the external's service specific object, if successful, or an error if not.
     */
    abstract suspend fun getComponentByPartNumber(partNumber: String): Result<Pair<Component, *>>
}