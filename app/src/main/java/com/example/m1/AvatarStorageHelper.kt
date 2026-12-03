package com.example.m1

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.widget.ImageView
import androidx.core.content.FileProvider
import com.example.m1.db.MetroDatabaseHelper
import java.io.File
import java.io.FileOutputStream

/**
 * Persists and loads Passenger and Admin profile avatar images in internal app storage,
 * storing the saved file path in SQLite (MetroDatabaseHelper).
 */
object AvatarStorageHelper {

    private const val PREF_PASSENGER_AVATAR = "passenger_avatar_path"
    private const val KEY_ADMIN_AVATAR = "admin_avatar_path"
    private const val MAX_AVATAR_PX = 512

    fun createTempCameraUri(context: Context, prefix: String = "avatar"): Uri {
        val cacheDir = File(context.cacheDir, "camera").apply { mkdirs() }
        val tempFile = File(cacheDir, "${prefix}_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            tempFile
        )
    }

    fun savePassengerAvatarFromUri(context: Context, uri: Uri): Boolean {
        val path = saveScaledImage(context, uri, "passenger_avatar.jpg") ?: return false
        MetroDatabaseHelper.getInstance(context).setPassengerPref(PREF_PASSENGER_AVATAR, path)
        return true
    }

    fun saveAdminAvatarFromUri(context: Context, uri: Uri): Boolean {
        val path = saveScaledImage(context, uri, "admin_avatar.jpg") ?: return false
        MetroDatabaseHelper.getInstance(context).setAdminSetting(KEY_ADMIN_AVATAR, path)
        return true
    }

    fun resetPassengerAvatar(context: Context) {
        MetroDatabaseHelper.getInstance(context).setPassengerPref(PREF_PASSENGER_AVATAR, "")
        File(File(context.filesDir, "avatars"), "passenger_avatar.jpg").delete()
    }

    fun resetAdminAvatar(context: Context) {
        MetroDatabaseHelper.getInstance(context).setAdminSetting(KEY_ADMIN_AVATAR, "")
        File(File(context.filesDir, "avatars"), "admin_avatar.jpg").delete()
    }

    fun loadPassengerAvatar(context: Context, imageView: ImageView?) {
        imageView ?: return
        val path = MetroDatabaseHelper.getInstance(context)
            .getPassengerPref(PREF_PASSENGER_AVATAR, "")
        loadPathIntoView(path, imageView)
    }

    fun loadAdminAvatar(context: Context, imageView: ImageView?) {
        imageView ?: return
        val path = MetroDatabaseHelper.getInstance(context)
            .getAdminSetting(KEY_ADMIN_AVATAR, "")
        loadPathIntoView(path, imageView)
    }

    private fun loadPathIntoView(path: String, imageView: ImageView) {
        if (path.isNotBlank()) {
            val file = File(path)
            if (file.exists()) {
                val bitmap = BitmapFactory.decodeFile(file.absolutePath)
                if (bitmap != null) {
                    imageView.setImageBitmap(bitmap)
                    return
                }
            }
        }
        imageView.setImageResource(R.drawable.user_avatar)
    }

    private fun saveScaledImage(context: Context, uri: Uri, outputFileName: String): String? {
        return try {
            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOptions)
            }

            if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) return null

            var sampleSize = 1
            while (
                boundsOptions.outWidth / sampleSize > MAX_AVATAR_PX * 2 ||
                boundsOptions.outHeight / sampleSize > MAX_AVATAR_PX * 2
            ) {
                sampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            } ?: return null

            val rotationDegrees = readExifRotation(context, uri)
            val oriented = if (rotationDegrees != 0f) {
                val matrix = Matrix().apply { postRotate(rotationDegrees) }
                Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else {
                decoded
            }

            val scaled = scaleDownToFit(oriented, MAX_AVATAR_PX)
            if (scaled !== oriented) oriented.recycle()

            val avatarsDir = File(context.filesDir, "avatars").apply { mkdirs() }
            val outFile = File(avatarsDir, outputFileName)
            FileOutputStream(outFile).use { fos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 90, fos)
            }
            scaled.recycle()
            outFile.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun readExifRotation(context: Context, uri: Uri): Float {
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                when (exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        } catch (_: Exception) {
            0f
        }
    }

    private fun scaleDownToFit(bitmap: Bitmap, maxDim: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= maxDim && height <= maxDim) return bitmap

        val ratio = minOf(maxDim.toFloat() / width, maxDim.toFloat() / height)
        val newW = (width * ratio).toInt().coerceAtLeast(1)
        val newH = (height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }
}
