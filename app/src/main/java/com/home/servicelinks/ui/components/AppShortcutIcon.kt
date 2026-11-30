package com.home.servicelinks.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Small in-memory cache so icons are decoded once, off the main thread, at display size. */
private object IconCache {
    val lru = LruCache<String, ImageBitmap>(96)
}

private fun decodeCustomIcon(path: String, px: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    var sample = 1
    while (bounds.outWidth / (sample * 2) >= px && bounds.outHeight / (sample * 2) >= px) sample *= 2
    return BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
}

/**
 * Squircle app icon used in the Apps list and the app editor preview.
 * Preset vectors render immediately; launcher icons and custom images are
 * loaded lazily on a background thread and cached.
 */
@Composable
fun AppShortcutIcon(
    packageName: String,
    customIconUri: String?,
    presetName: String?,
    modifier: Modifier = Modifier,
    boxSize: Dp = 46.dp,
    cornerRadius: Dp = 16.dp,
    glyphSize: Dp = 26.dp,
    imageSize: Dp = 38.dp
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val px = with(density) { imageSize.roundToPx() }
    val glyphTint = MaterialTheme.colorScheme.onSecondaryContainer

    Box(
        modifier = modifier
            .size(boxSize)
            .clip(RoundedCornerShape(cornerRadius))
            .background(MaterialTheme.colorScheme.secondaryContainer),
        contentAlignment = Alignment.Center
    ) {
        val vector = if (customIconUri == null) vectorForAppIconName(presetName) else null

        if (vector != null) {
            Icon(vector, null, Modifier.size(glyphSize), tint = glyphTint)
        } else {
            val bitmap by produceState<ImageBitmap?>(null, packageName, customIconUri, presetName, px) {
                if (customIconUri == null && presetName != null) { value = null; return@produceState }
                val key = if (customIconUri != null) "file:$customIconUri:$px" else "app:$packageName:$px"
                val cached = IconCache.lru.get(key)
                if (cached != null) { value = cached; return@produceState }
                value = withContext(Dispatchers.IO) {
                    runCatching {
                        val bmp: Bitmap? = if (customIconUri != null) {
                            decodeCustomIcon(customIconUri, px)
                        } else {
                            val d = context.packageManager.getApplicationIcon(packageName)
                            Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888).also {
                                d.setBounds(0, 0, px, px)
                                d.draw(Canvas(it))
                            }
                        }
                        bmp?.asImageBitmap()?.also { IconCache.lru.put(key, it) }
                    }.getOrNull()
                }
            }
            val img = bitmap
            if (img != null) {
                Image(bitmap = img, contentDescription = null, modifier = Modifier.size(imageSize))
            } else {
                Icon(Icons.Default.Android, null, Modifier.size(glyphSize), tint = glyphTint)
            }
        }
    }
}
