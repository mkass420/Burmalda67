package com.example.burmalda67.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.AtomicFile
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.IOException
import java.io.InputStream

class AvatarStore(context: Context) {
    private val app = context.applicationContext
    private val avatar = AtomicFile(File(app.filesDir, "avatar.jpg"))

    fun read(): Bitmap? = try {
        avatar.openRead().use { BitmapFactory.decodeStream(it) }
    } catch (_: IOException) {
        null
    }

    fun save(uri: Uri): Bitmap = save {
        app.contentResolver.openInputStream(uri) ?: throw IOException("Cannot open image")
    }

    fun save(file: File): Bitmap = save { file.inputStream() }

    private fun save(open: () -> InputStream): Bitmap {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open().use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw IOException("Invalid image")
        val largest = maxOf(bounds.outWidth, bounds.outHeight)
        var sample = 1
        while (largest / sample > 1024) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val bitmap = open().use { BitmapFactory.decodeStream(it, null, options) }
            ?: throw IOException("Cannot decode image")
        val exif = try {
            open().use { ExifInterface(it) }
        } catch (_: IOException) {
            null
        }
        val scale = (512f / maxOf(bitmap.width, bitmap.height)).coerceAtMost(1f)
        val matrix = Matrix().apply {
            if (exif?.isFlipped == true) postScale(-1f, 1f)
            postRotate(exif?.rotationDegrees?.toFloat() ?: 0f)
            postScale(scale, scale)
        }
        val resized = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        val output = avatar.startWrite()
        try {
            if (!resized.compress(Bitmap.CompressFormat.JPEG, 90, output)) {
                throw IOException("Cannot encode image")
            }
            avatar.finishWrite(output)
        } catch (failure: Exception) {
            avatar.failWrite(output)
            throw failure
        }
        return resized
    }
}
