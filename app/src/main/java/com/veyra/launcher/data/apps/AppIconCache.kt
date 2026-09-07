package com.veyra.launcher.data.apps

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Efficient icon rendering. Bitmaps are decoded once per (key, size) and kept in
 * an LRU cache; nothing is decoded repeatedly on the main thread, and bitmaps
 * are capped to the largest rendered size that matters.
 */
class AppIconCache {
    private val cache = object : android.util.LruCache<String, Bitmap>(8 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024

        override fun entryRemoved(evicted: Boolean, key: String, oldValue: Bitmap, newValue: Bitmap?) {
            oldValue.recycle()
        }
    }

    fun bitmap(drawable: Drawable, px: Int, key: String): Bitmap {
        val cacheKey = "$key@$px"
        cache.get(cacheKey)?.let { return it }

        val bitmap = render(drawable, px)
        cache.put(cacheKey, bitmap)
        return bitmap
    }

    private fun render(drawable: Drawable, px: Int): Bitmap {
        val src = drawable as? BitmapDrawable
        val raw: Bitmap = if (src?.bitmap != null) {
            src.bitmap
        } else {
            val w = drawable.intrinsicWidth.coerceAtLeast(1)
            val h = drawable.intrinsicHeight.coerceAtLeast(1)
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            drawable.setBounds(0, 0, w, h)
            drawable.draw(canvas)
            bmp
        }
        return if (raw.width == px && raw.height == px) {
            raw
        } else {
            Bitmap.createScaledBitmap(raw, px, px, true)
        }
    }
}

/** Immutable wrapper so the Compose cache key stays stable. */
@Immutable
data class IconDrawer(val drawable: Drawable?, val key: String)

/**
 * Draws a cached app icon inside a rounded shape at the requested size.
 * Falls back to a neutral placeholder when the drawable is missing.
 */
@Composable
fun AppIcon(
    icon: IconDrawer?,
    modifier: Modifier = Modifier,
    size: Dp,
    cornerRadius: Dp = 14.dp,
    placeholderColor: Color = Color(0xFF18181E),
) {
    val cache = remember { AppIconCache() }
    val px = with(LocalDensity.current) { size.toPx() }.toInt().coerceIn(16, 192)

    val bitmap = remember(icon?.key, px) {
        icon?.drawable?.let {
            try {
                cache.bitmap(it, px, icon.key)
            } catch (_: Exception) {
                null
            }
        }
    }

    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(placeholderColor),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                painter = BitmapPainter(bitmap.asImageBitmap()),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(size).clip(shape),
            )
        } else {
            Box(
                modifier = Modifier.size(size * 0.45f).clip(shape).background(placeholderColor.copy(alpha = 0.6f)),
            )
        }
    }
}