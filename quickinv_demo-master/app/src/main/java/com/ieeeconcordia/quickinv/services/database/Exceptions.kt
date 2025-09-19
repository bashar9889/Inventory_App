package com.ieeeconcordia.quickinv.services.database

/**
 * Exception thrown when a document already exists in the database.
 */
class AlreadyExistsException(message: String) : Exception(message)

/**
 * Exception thrown when a document does not exist in the database.
 */
class DoesNotExistException(message: String) : Exception(message)

/**
 * Exception thrown when a document is missing an ID.
 */
class MissingIdException(message: String) : Exception(message)

/**
 * Exception thrown when a document has an ID when it shouldn't.
 */
class RedundantIdException(message: String) : Exception(message)