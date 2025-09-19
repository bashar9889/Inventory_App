package com.ieeeconcordia.quickinv.services.storage

import com.google.firebase.Firebase
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageMetadata
import com.google.firebase.storage.StorageReference
import com.google.firebase.storage.storage
import com.ieeeconcordia.quickinv.services.FirebaseEmulatorConnectionSettings
import kotlinx.coroutines.tasks.await
import java.io.InputStream
import java.security.MessageDigest

class StorageService private constructor(){
    private lateinit var storage: FirebaseStorage
    private lateinit var rootStorageReference: StorageReference

    var hasInit: Boolean = false
        private set
    var usesEmulator: Boolean = false
        private set

    companion object {
        var instance: StorageService
            //constructs the DatabaseService object and assigns the backing variable _instance to the newly created instance
            get() = _instance ?: synchronized(this) {
                return StorageService().also { _instance = it }
            }
            set(value) {
                _instance = value
            }

        @Volatile
        private var _instance: StorageService? = null

        private const val TAG: String = "StorageService"

        const val DEFAULT_PATH: String = "images"
        const val DEFAULT_CONTENT_TYPE: String = "image/png"
        val VALID_CONTENT_TYPES: Array<String> = arrayOf("image/png", "image/jpeg")
    }

    /**
     * Initializes the StorageService.
     * @param emulatorConnection The emulator connection settings. If null, the default Firebase storage will be used.
     * @return True if the StorageService was successfully initialized, false otherwise.
     */
    fun init(emulatorConnection: FirebaseEmulatorConnectionSettings? = null): Boolean {
        if (hasInit) return false

        storage = Firebase.storage

        if (emulatorConnection != null) {
            storage.useEmulator(emulatorConnection.host, emulatorConnection.port)

            usesEmulator = true
        }

        rootStorageReference = storage.reference

        hasInit = true

        return true
    }

    /**
     * Uploads a file to the storage service.
     * @param stream The stream to upload.
     * @param storagePath The path to store the file at (relative to the root).
     * @param contentType The content type of the file (mime).
     * @return A Result object containing the hash of the file and the download URL.
     */
    suspend fun uploadStream(stream: InputStream, storagePath: String = DEFAULT_PATH, contentType: String = DEFAULT_CONTENT_TYPE): Result<Pair<String, String>> {
        val fileByteArray = stream.readBytes()

        return uploadByteArray(fileByteArray, storagePath, contentType)
    }

    /**
     * Uploads a file to the storage service.
     * @param byteArray The byte array to upload.
     * @param storagePath The path to store the file at (relative to the root).
     * @param contentType The content type of the file (mime).
     * @return A Result object containing the hash of the file and the download URL.
     */
    suspend fun uploadByteArray(byteArray: ByteArray, storagePath: String = DEFAULT_PATH, contentType: String = DEFAULT_CONTENT_TYPE): Result<Pair<String, String>> {
        if (!hasInit) return Result.failure(Exception("$TAG has not been initialized."))
        if (contentType !in VALID_CONTENT_TYPES) return Result.failure(Exception("Invalid content type: $contentType"))

        // get hash of file contents
        val hash = byteArrayToHash(byteArray)
        val storageReference = rootStorageReference.child("$storagePath/$hash.png")

        // create metadata
        val metadata = StorageMetadata.Builder()
            .setContentType(contentType)
            .build()

        // upload file & get download URL
        val upload = storageReference.putBytes(byteArray, metadata).await()
        val downloadUrl = upload.storage.downloadUrl.await().toString()

        return Result.success(hash to downloadUrl)
    }

    /**
     * Downloads a file from the storage service.
     * @param objectPath The path to the file (relative to the root).
     * @return A Result object containing the file as a byte array.
     */
    suspend fun downloadToByteArray(objectPath: String): Result<ByteArray> {
        if (!hasInit) return Result.failure(Exception("$TAG has not been initialized."))

        val storageReference = rootStorageReference.child(objectPath)

        val downloadBytes = storageReference.getBytes(Long.MAX_VALUE).await()
        if (downloadBytes.isEmpty()) return Result.failure(Exception("Downloaded file is empty"))

        return Result.success(downloadBytes)
    }

    /**
     * Deletes a file from the storage service.
     * @param storagePath The path to the file (relative to the root).
     * @return A Result object containing the file as a byte array if successful.
     */
    suspend fun delete(storagePath: String): Result<Unit> {
        if (!hasInit) return Result.failure(Exception("$TAG has not been initialized."))

        val storageReference = rootStorageReference.child(storagePath)

        storageReference.delete().await()

        return Result.success(Unit)
    }

    /**
     * Converts a byte array to a SHA-256 hash.
     * @param array The byte array to convert.
     * @return The SHA-256 hash as a string.
     */
    fun byteArrayToHash(array: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val hash = digest.digest(array)

        return hash.fold("") { str, it -> str + "%02x".format(it) }
    }

    override fun toString(): String {
        return "StorageService(hasInit=$hasInit, usesEmulator=$usesEmulator)"
    }
}