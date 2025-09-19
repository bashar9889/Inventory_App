package com.ieeeconcordia.quickinv.services.storage.tests

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import com.ieeeconcordia.quickinv.services.FirebaseEmulatorConnectionSettings
import com.ieeeconcordia.quickinv.services.storage.StorageService
import com.ieeeconcordia.quickinv.services.storage.getObjectPathFromUrl
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.trySendBlocking

private const val TAG = "StorageService::Test"

private val channel = Channel<Uri?>()
private var mediaPickerLauncher: ActivityResultLauncher<Intent>? = null

private var uploadUrl: String? = null

fun setupStorageSvcTest(activity: ComponentActivity) {
    /*mediaPicker = activity.registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) {
            channel.trySendBlocking(null)
            return@registerForActivityResult
        }

        val flag = Intent.FLAG_GRANT_READ_URI_PERMISSION
        activity.baseContext.contentResolver.takePersistableUriPermission(uri, flag)

        channel.trySendBlocking(uri)
    }*/
    mediaPickerLauncher = activity.registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.data == null) {
            channel.trySendBlocking(null)
            return@registerForActivityResult
        }

        val uri = result.data!!.data!!

        val flag = Intent.FLAG_GRANT_READ_URI_PERMISSION
        activity.baseContext.contentResolver.takePersistableUriPermission(uri, flag)

        channel.trySendBlocking(uri)
    }
}

/**
 * First test for the StorageService.
 */
suspend fun testStorageSvc(callingContext: Context) {
    Log.v(TAG, "Starting StorageService test...")

    Log.v(TAG, "Initializing StorageService...")
    StorageService.instance.init(FirebaseEmulatorConnectionSettings("10.0.2.2", 9199))
    Log.v(TAG, "Current StorageService settings: " + StorageService.instance.toString())

    if (mediaPickerLauncher == null) {
        Log.v(TAG, "Attempted to test StorageService without calling setupStorageSvcTest() first")
        return
    }

    // build intent for document picker
    val contentType = "image/*"
    val pickerIntent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
        type = contentType
        addCategory(Intent.CATEGORY_OPENABLE)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    // launch picker
    mediaPickerLauncher!!.launch(pickerIntent)

    // wait for result
    val uri = channel.receive()

    if (uri == null) {
        Log.v(TAG, "No URI received")
        return
    }

    // get stream from URI (using Android's content resolver, otherwise we get a FileNotFoundException
    val selectedFileStream = callingContext.contentResolver.openInputStream(uri)

    Log.v(TAG, "Received URI: $uri")

    // upload stream
    val uploadResult = StorageService.instance.uploadStream(selectedFileStream!!, contentType = "image/png")
    selectedFileStream.close()

    if (uploadResult.isFailure) {
        Log.v(TAG, "Upload failed: ${uploadResult.exceptionOrNull()}")
        return
    }

    uploadUrl = uploadResult.getOrNull()?.second
    val hash = uploadResult.getOrNull()?.first

    Log.v(TAG, "Uploaded URI: $uri at url: $uploadUrl with hash: $hash")
}

/**
 * Second test for the StorageService.
 */
suspend fun testStorageSvcDownload() {
    Log.v(TAG, "Starting StorageService test...")

    Log.v(TAG, "Initializing StorageService...")
    StorageService.instance.init(FirebaseEmulatorConnectionSettings("10.0.2.2", 9199))
    Log.v(TAG, "Current StorageService settings: " + StorageService.instance.toString())

    if (uploadUrl == null) {
        Log.v(TAG, "Attempted to test StorageService without calling testStorageSvc() first")
        return
    }

    val downloadResult = StorageService.instance.downloadToByteArray(getObjectPathFromUrl(uploadUrl!!))
    if (downloadResult.isFailure) {
        Log.v(TAG, "Download failed: ${downloadResult.exceptionOrNull()}")
        return
    }

    Log.v(TAG, "Downloaded file with size: ${downloadResult.getOrNull()!!.size} bytes")
}

/**
 * Third test for the StorageService.
 */
suspend fun testStorageSvcDelete() {
    Log.v(TAG, "Starting StorageService test...")

    Log.v(TAG, "Initializing StorageService...")
    StorageService.instance.init(FirebaseEmulatorConnectionSettings("10.0.2.2", 9199))
    Log.v(TAG, "Current StorageService settings: " + StorageService.instance.toString())

    if (uploadUrl == null) {
        Log.v(TAG, "Attempted to test StorageService without calling testStorageSvc() first")
        return
    }

    val deleteResult = StorageService.instance.delete(getObjectPathFromUrl(uploadUrl!!))
    if (deleteResult.isFailure) {
        Log.v(TAG, "Delete failed: ${deleteResult.exceptionOrNull()}")
        return
    }

    Log.v(TAG, "Deleted file at url: $uploadUrl")
    uploadUrl = null
}
