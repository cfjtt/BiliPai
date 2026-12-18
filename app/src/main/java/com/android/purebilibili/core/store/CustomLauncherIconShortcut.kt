package com.android.purebilibili.core.store

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import android.os.Build
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.android.purebilibili.MainActivity
import com.android.purebilibili.R
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

private const val CUSTOM_LAUNCHER_ICON_FILE = "custom_launcher_icon.png"
private const val CUSTOM_LAUNCHER_SHORTCUT_ID = "bilipai_custom_launcher_icon"
private const val CUSTOM_LAUNCHER_ICON_DECODE_EDGE = 1024
private const val CUSTOM_LAUNCHER_ICON_OUTPUT_EDGE = 512

enum class CustomLauncherShortcutResult {
    NO_SAVED_IMAGE,
    PIN_REQUESTED,
    UPDATE_REQUESTED,
    NOT_SUPPORTED,
    FAILED,
}

/**
 * Imports a user-selected image into app-private storage.
 *
 * No broad storage permission is needed: the picker grants temporary access to the
 * selected URI, and the app stores its own normalized PNG copy for future shortcut updates.
 */
suspend fun saveCustomLauncherIcon(context: Context, uri: Uri): Boolean =
    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        var source: Bitmap? = null
        var normalized: Bitmap? = null
        val tempFile = File(context.filesDir, "$CUSTOM_LAUNCHER_ICON_FILE.tmp")
        try {
            val decodedSource = decodeCustomLauncherIconSource(context, uri)
                ?: return@withContext false
            source = decodedSource
            val normalizedBitmap = centerCropCustomLauncherIcon(decodedSource)
            normalized = normalizedBitmap
            FileOutputStream(tempFile).use { output ->
                if (!normalizedBitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                    return@withContext false
                }
                output.fd.sync()
            }
            val destination = File(context.filesDir, CUSTOM_LAUNCHER_ICON_FILE)
            if (!tempFile.renameTo(destination)) {
                tempFile.copyTo(destination, overwrite = true)
                tempFile.delete()
            }
            true
        } catch (_: Exception) {
            tempFile.delete()
            false
        } finally {
            tempFile.delete()
            source?.recycle()
            normalized?.recycle()
        }
    }

/** Loads the already-normalized local image for the settings-page preview. */
fun loadCustomLauncherIconPreview(context: Context): Bitmap? {
    val file = File(context.filesDir, CUSTOM_LAUNCHER_ICON_FILE)
    if (!file.isFile || file.length() <= 0L) return null
    return BitmapFactory.decodeFile(file.absolutePath)
}

/**
 * Creates or updates a pinned home-screen shortcut that launches the existing MainActivity.
 *
 * Android does not expose an API for replacing an installed package's manifest launcher icon
 * with an arbitrary runtime bitmap. A pinned shortcut is the supported user-approved route.
 */
suspend fun applyCustomLauncherIconShortcut(context: Context): CustomLauncherShortcutResult =
    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val iconFile = File(context.filesDir, CUSTOM_LAUNCHER_ICON_FILE)
        if (!iconFile.isFile || iconFile.length() <= 0L) {
            return@withContext CustomLauncherShortcutResult.NO_SAVED_IMAGE
        }

        val bitmap = BitmapFactory.decodeFile(iconFile.absolutePath)
            ?: return@withContext CustomLauncherShortcutResult.FAILED
        try {
            if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context) &&
                ShortcutManagerCompat.getShortcuts(context, ShortcutManagerCompat.FLAG_MATCH_PINNED).none { it.id == CUSTOM_LAUNCHER_SHORTCUT_ID }
            ) {
                return@withContext CustomLauncherShortcutResult.NOT_SUPPORTED
            }

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                action = Intent.ACTION_MAIN
                addCategory(Intent.CATEGORY_LAUNCHER)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            val shortcut = ShortcutInfoCompat.Builder(context, CUSTOM_LAUNCHER_SHORTCUT_ID)
                .setShortLabel(context.getString(R.string.app_name))
                .setLongLabel(context.getString(R.string.icon_custom_shortcut_long_label))
                .setIcon(IconCompat.createWithAdaptiveBitmap(bitmap))
                .setIntent(launchIntent)
                .build()

            val alreadyPinned = ShortcutManagerCompat.getShortcuts(context, ShortcutManagerCompat.FLAG_MATCH_PINNED)
                .any { it.id == CUSTOM_LAUNCHER_SHORTCUT_ID }
            if (alreadyPinned) {
                if (ShortcutManagerCompat.updateShortcuts(context, listOf(shortcut))) {
                    CustomLauncherShortcutResult.UPDATE_REQUESTED
                } else {
                    CustomLauncherShortcutResult.FAILED
                }
            } else {
                if (ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)) {
                    CustomLauncherShortcutResult.PIN_REQUESTED
                } else {
                    CustomLauncherShortcutResult.FAILED
                }
            }
        } catch (_: Exception) {
            CustomLauncherShortcutResult.FAILED
        } finally {
            bitmap.recycle()
        }
    }

private fun decodeCustomLauncherIconSource(context: Context, uri: Uri): Bitmap? {
    val resolver = context.contentResolver
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val source = ImageDecoder.createSource(resolver, uri)
        return ImageDecoder.decodeBitmap(source) { decoder, imageInfo, _ ->
            val width = imageInfo.size.width.coerceAtLeast(1)
            val height = imageInfo.size.height.coerceAtLeast(1)
            val scale = minOf(
                1f,
                CUSTOM_LAUNCHER_ICON_DECODE_EDGE.toFloat() / maxOf(width, height),
            )
            decoder.setTargetSize(
                (width * scale).roundToInt().coerceAtLeast(1),
                (height * scale).roundToInt().coerceAtLeast(1),
            )
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
    }

    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    var sampleSize = 1
    while (
        maxOf(bounds.outWidth / sampleSize, bounds.outHeight / sampleSize) >
        CUSTOM_LAUNCHER_ICON_DECODE_EDGE
    ) {
        sampleSize *= 2
    }
    val options = BitmapFactory.Options().apply {
        inSampleSize = sampleSize
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    return resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
}

private fun centerCropCustomLauncherIcon(source: Bitmap): Bitmap {
    val edge = CUSTOM_LAUNCHER_ICON_OUTPUT_EDGE
    val output = Bitmap.createBitmap(edge, edge, Bitmap.Config.ARGB_8888)
    val scale = maxOf(edge.toFloat() / source.width, edge.toFloat() / source.height)
    val scaledWidth = source.width * scale
    val scaledHeight = source.height * scale
    val left = (edge - scaledWidth) / 2f
    val top = (edge - scaledHeight) / 2f
    Canvas(output).drawBitmap(
        source,
        null,
        RectF(left, top, left + scaledWidth, top + scaledHeight),
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG),
    )
    return output
}
