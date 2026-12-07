package com.leicamod.camera.camera

import android.content.ContentResolver
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.exifinterface.media.ExifInterface
import com.leicamod.camera.exif.CapturedExifMetadata
import com.leicamod.camera.exif.ExifMetadataExtractor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SavedMediaResult(
    val uri: Uri,
    val displayName: String
)

object MediaStoreSaver {

    private const val ALBUM_FOLDER = "LeicaMod"

    suspend fun saveBitmapToGallery(
        context: Context,
        bitmap: Bitmap,
        filePrefix: String = "LEICA",
        sourceExifPath: String? = null,
        enrichedMetadata: CapturedExifMetadata? = null,
        quality: Int = 96
    ): Result<SavedMediaResult> = withContext(Dispatchers.IO) {
        runCatching {
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())
            val displayName = "${filePrefix}_$timestamp.jpg"

            val tempOut = File(context.cacheDir, "export_$displayName")
            FileOutputStream(tempOut).use { fos ->
                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, quality, fos)) {
                    error("Không thể nén ảnh JPEG")
                }
            }

            if (sourceExifPath != null) {
                copySafeExifTags(sourceExifPath, tempOut.absolutePath)
            }
            if (enrichedMetadata != null) {
                ExifMetadataExtractor.writeEnrichedExifAttributes(tempOut.absolutePath, enrichedMetadata)
            }

            val savedUri = writeJpegFileToMediaStore(
                context = context,
                jpegFile = tempOut,
                displayName = displayName
            )
            tempOut.delete()
            SavedMediaResult(uri = savedUri, displayName = displayName)
        }
    }

    private fun writeJpegFileToMediaStore(
        context: Context,
        jpegFile: File,
        displayName: String
    ): Uri {
        val resolver: ContentResolver = context.contentResolver
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    "${Environment.DIRECTORY_PICTURES}/$ALBUM_FOLDER"
                )
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("MediaStore không tạo được bản ghi ảnh")

            try {
                resolver.openOutputStream(uri)?.use { out ->
                    jpegFile.inputStream().use { input -> input.copyTo(out) }
                } ?: error("Không mở được OutputStream của MediaStore")

                val doneValues = ContentValues().apply {
                    put(MediaStore.Images.Media.IS_PENDING, 0)
                }
                resolver.update(uri, doneValues, null, null)
                return uri
            } catch (t: Throwable) {
                resolver.delete(uri, null, null)
                throw t
            }
        } else {
            @Suppress("DEPRECATION")
            val picturesDir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                ALBUM_FOLDER
            )
            if (!picturesDir.exists()) picturesDir.mkdirs()
            val target = File(picturesDir, displayName)
            jpegFile.copyTo(target, overwrite = true)
            MediaScannerConnection.scanFile(
                context,
                arrayOf(target.absolutePath),
                arrayOf("image/jpeg"),
                null
            )
            return Uri.fromFile(target)
        }
    }

    suspend fun findLatestPhotoUri(context: Context): Uri? = withContext(Dispatchers.IO) {
        runCatching {
            val projection = arrayOf(MediaStore.Images.Media._ID)
            val sortOrder = "${MediaStore.Images.Media.DATE_ADDED} DESC"
            context.contentResolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                sortOrder
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val id = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID))
                    ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)
                } else {
                    null
                }
            }
        }.getOrNull()
    }

    private fun copySafeExifTags(sourcePath: String, destPath: String) {
        runCatching {
            val src = ExifInterface(sourcePath)
            val dst = ExifInterface(destPath)
            val tags = listOf(
                ExifInterface.TAG_MAKE,
                ExifInterface.TAG_MODEL,
                ExifInterface.TAG_F_NUMBER,
                ExifInterface.TAG_APERTURE_VALUE,
                ExifInterface.TAG_EXPOSURE_TIME,
                ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY,
                ExifInterface.TAG_FOCAL_LENGTH,
                ExifInterface.TAG_FOCAL_LENGTH_IN_35MM_FILM,
                ExifInterface.TAG_EXPOSURE_BIAS_VALUE,
                ExifInterface.TAG_DATETIME,
                ExifInterface.TAG_DATETIME_ORIGINAL,
                ExifInterface.TAG_WHITE_BALANCE,
                ExifInterface.TAG_FLASH,
                ExifInterface.TAG_SOFTWARE
            )
            for (tag in tags) {
                src.getAttribute(tag)?.let { dst.setAttribute(tag, it) }
            }
            dst.setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL.toString())
            dst.saveAttributes()
        }
    }
}
