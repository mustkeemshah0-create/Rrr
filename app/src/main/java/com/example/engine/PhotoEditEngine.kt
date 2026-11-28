package com.example.engine

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.AspectRatioPreset
import com.example.data.model.LutPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

data class PhotoEditState(
    val lut: LutPreset = LutPreset.ORIGINAL,
    val brightness: Float = 0f,     // -0.4..0.4
    val contrast: Float = 1f,       // 0.5..2.0
    val saturation: Float = 1f,     // 0..2.0
    val temperature: Float = 0f,    // -0.4..0.4
    val vignette: Float = 0f,       // 0..1
    val blurRadius: Int = 0,        // 0..14
    val rotationDegrees: Int = 0,
    val flipHorizontal: Boolean = false,
    val cropRatio: AspectRatioPreset? = null,
    val removeBackground: Boolean = false,
    val bgReplacementHex: Int = Color.rgb(14, 22, 40),
    val overlayText: String = "",
    val overlayFontKey: String = "bebas",
    val overlayColor: Int = Color.WHITE,
    val stickerText: String = ""
)

object PhotoEditEngine {

    suspend fun loadBitmapFromUri(context: Context, uri: Uri, maxDim: Int = 1440): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            var sample = 1
            while (opts.outWidth / sample > maxDim || opts.outHeight / sample > maxDim) sample *= 2
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
        }.getOrNull()
    }

    fun loadDrawableBitmap(context: Context, drawableRes: Int, maxDim: Int = 1280): Bitmap {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, drawableRes, opts)
        var sample = 1
        while (opts.outWidth / sample > maxDim || opts.outHeight / sample > maxDim) sample *= 2
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeResource(context.resources, drawableRes, decodeOpts)
    }

    suspend fun renderEditedBitmap(
        context: Context,
        source: Bitmap,
        state: PhotoEditState
    ): Bitmap = withContext(Dispatchers.Default) {
        // 1. Rotate & Flip
        val matrix = Matrix()
        if (state.rotationDegrees != 0) matrix.postRotate(state.rotationDegrees.toFloat())
        if (state.flipHorizontal) matrix.postScale(-1f, 1f)
        var current = if (!matrix.isIdentity) {
            Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
        } else {
            source.copy(Bitmap.Config.ARGB_8888, true)
        }

        // 2. Crop to aspect ratio if selected
        state.cropRatio?.let { ratio ->
            val targetAspect = ratio.widthRatio.toFloat() / ratio.heightRatio.toFloat()
            val curAspect = current.width.toFloat() / current.height.toFloat()
            val cropW: Int
            val cropH: Int
            if (curAspect > targetAspect) {
                cropH = current.height
                cropW = (cropH * targetAspect).toInt().coerceIn(1, current.width)
            } else {
                cropW = current.width
                cropH = (cropW / targetAspect).toInt().coerceIn(1, current.height)
            }
            val startX = (current.width - cropW) / 2
            val startY = (current.height - cropH) / 2
            val cropped = Bitmap.createBitmap(current, startX, startY, cropW, cropH)
            if (cropped !== current) current.recycle()
            current = cropped
        }

        // 3. Optional subject cutout + background replacement (edge-seeded color distance mask)
        if (state.removeBackground) {
            val replaced = replaceBackgroundByBorderKey(current, state.bgReplacementHex)
            current.recycle()
            current = replaced
        }

        // 4. Optional real box blur
        if (state.blurRadius > 0) {
            val blurred = fastBoxBlur(current, state.blurRadius.coerceIn(1, 16))
            current.recycle()
            current = blurred
        }

        // 5. Color Matrix (LUT + Brightness + Contrast + Saturation + Temperature)
        val out = Bitmap.createBitmap(current.width, current.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.colorFilter = ColorMatrixColorFilter(buildColorMatrix(state))
        canvas.drawBitmap(current, 0f, 0f, paint)
        current.recycle()
        paint.colorFilter = null

        // 6. Vignette
        if (state.vignette > 0.02f) {
            val radius = max(out.width, out.height) * 0.72f
            paint.shader = RadialGradient(
                out.width / 2f,
                out.height / 2f,
                radius,
                intArrayOf(Color.TRANSPARENT, Color.argb((state.vignette * 210).toInt().coerceIn(0, 220), 0, 0, 0)),
                floatArrayOf(0.45f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, out.width.toFloat(), out.height.toFloat(), paint)
            paint.shader = null
        }

        // 7. Text & Sticker overlays
        if (state.overlayText.isNotBlank()) {
            drawStyledText(
                context = context,
                canvas = canvas,
                text = state.overlayText,
                fontKey = state.overlayFontKey,
                textColor = state.overlayColor,
                centerY = out.height * 0.80f,
                sizePx = out.height * 0.095f
            )
        }
        if (state.stickerText.isNotBlank()) {
            val sp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = out.height * 0.14f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(state.stickerText, out.width * 0.82f, out.height * 0.22f, sp)
        }
        out
    }

    fun buildColorMatrix(state: PhotoEditState): ColorMatrix {
        val lut = state.lut
        val brightness = (lut.brightness + state.brightness).coerceIn(-0.6f, 0.6f) * 255f
        val contrast = (lut.contrast * state.contrast).coerceIn(0.3f, 2.5f)
        val saturation = (lut.saturation * state.saturation).coerceIn(0f, 2.5f)
        val temp = (lut.temperature + state.temperature).coerceIn(-0.6f, 0.6f)

        val cm = ColorMatrix()
        val satMatrix = ColorMatrix().apply { setSaturation(saturation) }
        cm.postConcat(satMatrix)

        val translate = (-0.5f * contrast + 0.5f) * 255f + brightness
        val rGain = 1f + max(0f, temp * 0.35f)
        val bGain = 1f + max(0f, -temp * 0.35f)
        val grade = ColorMatrix(
            floatArrayOf(
                contrast * rGain, 0f, 0f, 0f, translate,
                0f, contrast, 0f, 0f, translate,
                0f, 0f, contrast * bGain, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
        cm.postConcat(grade)
        return cm
    }

    suspend fun renderCollage(bitmaps: List<Bitmap>, width: Int = 1080, height: Int = 1080): Bitmap =
        withContext(Dispatchers.Default) {
            val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            canvas.drawColor(Color.rgb(11, 13, 18))
            if (bitmaps.isEmpty()) return@withContext out

            val gap = 14f
            val slots: List<RectF> = when (bitmaps.size) {
                1 -> listOf(RectF(gap, gap, width - gap, height - gap))
                2 -> listOf(
                    RectF(gap, gap, width / 2f - gap / 2f, height - gap),
                    RectF(width / 2f + gap / 2f, gap, width - gap, height - gap)
                )
                3 -> listOf(
                    RectF(gap, gap, width / 2f - gap / 2f, height - gap),
                    RectF(width / 2f + gap / 2f, gap, width - gap, height / 2f - gap / 2f),
                    RectF(width / 2f + gap / 2f, height / 2f + gap / 2f, width - gap, height - gap)
                )
                else -> listOf(
                    RectF(gap, gap, width / 2f - gap / 2f, height / 2f - gap / 2f),
                    RectF(width / 2f + gap / 2f, gap, width - gap, height / 2f - gap / 2f),
                    RectF(gap, height / 2f + gap / 2f, width / 2f - gap / 2f, height - gap),
                    RectF(width / 2f + gap / 2f, height / 2f + gap / 2f, width - gap, height - gap)
                )
            }

            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            slots.forEachIndexed { idx, dst ->
                val bmp = bitmaps[idx % bitmaps.size]
                val src = centerCropRect(bmp.width, bmp.height, dst.width() / dst.height())
                canvas.drawBitmap(bmp, src, dst, paint)
            }
            out
        }

    /**
     * Renders a crisp 1280x720 YouTube Thumbnail PNG with backdrop, gradient scrim, headline, badge & border.
     */
    suspend fun renderYouTubeThumbnail(
        context: Context,
        backdrop: Bitmap,
        headline: String,
        subHeadline: String,
        badgeText: String,
        accentColor: Int,
        fontKey: String
    ): Bitmap = withContext(Dispatchers.Default) {
        val w = 1280
        val h = 720
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        val src = centerCropRect(backdrop.width, backdrop.height, w.toFloat() / h.toFloat())
        canvas.drawBitmap(backdrop, src, RectF(0f, 0f, w.toFloat(), h.toFloat()), paint)

        // Cinematic side scrim for high readability
        paint.shader = LinearGradient(
            0f, 0f, w * 0.85f, h.toFloat(),
            intArrayOf(Color.argb(215, 11, 13, 18), Color.argb(70, 11, 13, 18), Color.TRANSPARENT),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        paint.shader = null

        // Badge pill
        if (badgeText.isNotBlank()) {
            paint.color = accentColor
            canvas.drawRoundRect(RectF(64f, 64f, 340f, 136f), 20f, 20f, paint)
            paint.color = Color.WHITE
            paint.textSize = 42f
            paint.isFakeBoldText = true
            paint.textAlign = Paint.Align.CENTER
            canvas.drawText(badgeText.uppercase(), 202f, 115f, paint)
        }

        // Main bold headline
        drawStyledText(
            context = context,
            canvas = canvas,
            text = headline.ifBlank { "PRO VIDEO EDIT" },
            fontKey = fontKey,
            textColor = Color.WHITE,
            centerY = h * 0.56f,
            sizePx = 112f
        )

        // Subheadline pill
        if (subHeadline.isNotBlank()) {
            drawStyledText(
                context = context,
                canvas = canvas,
                text = subHeadline,
                fontKey = if (subHeadline.any { it in '\u0900'..'\u097F' }) "hindi" else "space",
                textColor = accentColor,
                centerY = h * 0.78f,
                sizePx = 54f
            )
        }

        // Subtle outer neon frame
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 10f
        paint.color = accentColor
        canvas.drawRect(5f, 5f, w - 5f, h - 5f, paint)
        out
    }

    fun saveBitmapToAppStorage(context: Context, bitmap: Bitmap, prefix: String = "photo"): File {
        val dir = File(context.filesDir, "photos").apply { mkdirs() }
        val file = File(dir, "${prefix}_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 95, it) }
        return file
    }

    fun saveBitmapToGallery(context: Context, bitmap: Bitmap, displayName: String): Uri? {
        return runCatching {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "$displayName.png")
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/ProCutStudio")
                }
            }
            val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            if (uri != null) {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
                }
            }
            uri
        }.getOrNull()
    }

    private fun drawStyledText(
        context: Context,
        canvas: Canvas,
        text: String,
        fontKey: String,
        textColor: Int,
        centerY: Float,
        sizePx: Float
    ) {
        val typeface = resolveTypeface(context, fontKey)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = sizePx
            textAlign = Paint.Align.CENTER
            style = Paint.Style.STROKE
            strokeWidth = sizePx * 0.08f
            color = Color.argb(220, 8, 10, 16)
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = sizePx
            textAlign = Paint.Align.CENTER
            color = textColor
            setShadowLayer(12f, 4f, 6f, Color.argb(180, 0, 0, 0))
        }
        val cx = canvas.width / 2f
        canvas.drawText(text, cx, centerY, strokePaint)
        canvas.drawText(text, cx, centerY, fillPaint)
    }

    private fun resolveTypeface(context: Context, fontKey: String): Typeface {
        val res = when (fontKey) {
            "bebas" -> R.font.bebas_neue
            "hindi" -> R.font.noto_sans_devanagari
            "mono" -> R.font.jetbrains_mono
            else -> R.font.space_grotesk
        }
        return runCatching { ResourcesCompat.getFont(context, res) }.getOrNull() ?: Typeface.DEFAULT_BOLD
    }

    private fun replaceBackgroundByBorderKey(source: Bitmap, replacementColor: Int): Bitmap {
        val w = source.width
        val h = source.height
        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)

        // Estimate background color from 4 corners
        val corners = intArrayOf(pixels[0], pixels[w - 1], pixels[(h - 1) * w], pixels[w * h - 1])
        val bgR = corners.map { Color.red(it) }.average().toInt()
        val bgG = corners.map { Color.green(it) }.average().toInt()
        val bgB = corners.map { Color.blue(it) }.average().toInt()

        for (y in 0 until h) {
            for (x in 0 until w) {
                val idx = y * w + x
                val c = pixels[idx]
                val dist = abs(Color.red(c) - bgR) + abs(Color.green(c) - bgG) + abs(Color.blue(c) - bgB)
                val edgeWeight = min(min(x, w - 1 - x), min(y, h - 1 - y)).toFloat() / (min(w, h) * 0.25f)
                val threshold = if (edgeWeight < 1f) 115 else 68
                if (dist < threshold) {
                    pixels[idx] = replacementColor
                }
            }
        }
        return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun fastBoxBlur(src: Bitmap, radius: Int): Bitmap {
        // Downscale -> blur -> upscale for fast real-time mobile performance
        val scale = 0.25f
        val sw = max(4, (src.width * scale).toInt())
        val sh = max(4, (src.height * scale).toInt())
        val small = Bitmap.createScaledBitmap(src, sw, sh, true)
        val pixels = IntArray(sw * sh)
        small.getPixels(pixels, 0, sw, 0, 0, sw, sh)
        val temp = IntArray(sw * sh)
        val r = radius.coerceIn(1, 8)

        for (y in 0 until sh) {
            for (x in 0 until sw) {
                var sr = 0; var sg = 0; var sb = 0; var cnt = 0
                for (dx in -r..r) {
                    val nx = (x + dx).coerceIn(0, sw - 1)
                    val p = pixels[y * sw + nx]
                    sr += (p shr 16) and 0xFF
                    sg += (p shr 8) and 0xFF
                    sb += p and 0xFF
                    cnt++
                }
                temp[y * sw + x] = Color.rgb(sr / cnt, sg / cnt, sb / cnt)
            }
        }
        for (x in 0 until sw) {
            for (y in 0 until sh) {
                var sr = 0; var sg = 0; var sb = 0; var cnt = 0
                for (dy in -r..r) {
                    val ny = (y + dy).coerceIn(0, sh - 1)
                    val p = temp[ny * sw + x]
                    sr += (p shr 16) and 0xFF
                    sg += (p shr 8) and 0xFF
                    sb += p and 0xFF
                    cnt++
                }
                pixels[y * sw + x] = Color.rgb(sr / cnt, sg / cnt, sb / cnt)
            }
        }
        small.setPixels(pixels, 0, sw, 0, 0, sw, sh)
        val restored = Bitmap.createScaledBitmap(small, src.width, src.height, true)
        small.recycle()
        return restored
    }

    private fun centerCropRect(srcW: Int, srcH: Int, targetAspect: Float): Rect {
        val cur = srcW.toFloat() / srcH.toFloat()
        return if (cur > targetAspect) {
            val newW = (srcH * targetAspect).toInt()
            val left = (srcW - newW) / 2
            Rect(left, 0, left + newW, srcH)
        } else {
            val newH = (srcW / targetAspect).toInt()
            val top = (srcH - newH) / 2
            Rect(0, top, srcW, top + newH)
        }
    }
}
