package com.soniclabo.dofcam.data.exif

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.exifinterface.media.ExifInterface
import com.soniclabo.dofcam.data.model.LabelData
import com.soniclabo.dofcam.data.model.LabelType
import com.soniclabo.dofcam.data.model.StoreType
import org.json.JSONObject

/**
 * Helper class for reading LabelData from EXIF metadata.
 * Uses the UserComment tag to store JSON-encoded label data.
 */
object ExifDataHelper {

    private const val TAG = "ExifDataHelper"

    // Custom prefix to identify our data in UserComment
    private const val DATA_PREFIX = "LabelScanner:"

    /**
     * Read LabelData from image EXIF metadata.
     * Returns null if no data found or parsing fails.
     */
    fun readLabelData(context: Context, uri: Uri): LabelData? {
        return try {
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                val exif = ExifInterface(inputStream)
                val userComment = exif.getAttribute(ExifInterface.TAG_USER_COMMENT)

                if (userComment != null && userComment.startsWith(DATA_PREFIX)) {
                    val jsonStr = userComment.removePrefix(DATA_PREFIX)
                    parseLabelDataFromJson(jsonStr)
                } else {
                    null
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to read EXIF data", e)
            null
        }
    }

    private fun parseLabelDataFromJson(jsonStr: String): LabelData? {
        return try {
            val json = JSONObject(jsonStr)
            LabelData(
                productName = json.optString("productName", ""),
                maker = json.optString("maker", ""),
                modelNumber = json.optString("modelNumber", ""),
                price = json.optString("price", ""),
                labelType = try {
                    LabelType.valueOf(json.optString("labelType", "UNKNOWN"))
                } catch (e: Exception) {
                    LabelType.UNKNOWN
                },
                storeType = try {
                    StoreType.valueOf(json.optString("storeType", "UNKNOWN"))
                } catch (e: Exception) {
                    StoreType.UNKNOWN
                },
                rawOcrText = ""
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse JSON: $jsonStr", e)
            null
        }
    }
}
