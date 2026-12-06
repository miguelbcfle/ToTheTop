package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.domain.BadgeCategory
import com.example.domain.BadgeId
import com.example.ui.components.paintedDrawableRes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders high-resolution styled vintage collector badge cards (Gold Sunburst for Streaks,
 * Crimson Shatter for Streak Breakers, Midnight Vault for Nowhere Land Vault) and supports
 * zero-permission MediaStore downloads and FileProvider native ShareSheet sharing.
 */
object BadgeCardExporter {

    private const val CARD_WIDTH = 1080
    private const val CARD_HEIGHT = 1350

    suspend fun downloadBadgeCard(
        context: Context,
        badge: BadgeId,
        contextHeader: String,
        songLine: String?
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = renderCollectorCardBitmap(context, badge, contextHeader, songLine)
            try {
                val fileName = "top_of_the_slide_${badge.id}_${System.currentTimeMillis()}.png"
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(
                            MediaStore.Images.Media.RELATIVE_PATH,
                            "${Environment.DIRECTORY_PICTURES}/TopOfTheSlide"
                        )
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                }
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("Could not create image entry in gallery.")
                resolver.openOutputStream(uri)?.use { out ->
                    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                        error("Could not compress badge image.")
                    }
                } ?: error("Could not open gallery output stream.")

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val done = ContentValues().apply {
                        put(MediaStore.Images.Media.IS_PENDING, 0)
                    }
                    resolver.update(uri, done, null, null)
                }
                "Saved to Pictures/TopOfTheSlide"
            } finally {
                bitmap.recycle()
            }
        }
    }

    suspend fun shareBadgeCard(
        context: Context,
        badge: BadgeId,
        contextHeader: String,
        songLine: String?
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = renderCollectorCardBitmap(context, badge, contextHeader, songLine)
            val shareFile = try {
                val dir = File(context.cacheDir, "shared_badges").apply { mkdirs() }
                val file = File(dir, "badge_${badge.id}.png")
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                file
            } finally {
                bitmap.recycle()
            }

            val authority = "${context.packageName}.fileprovider"
            val contentUri = FileProvider.getUriForFile(context, authority, shareFile)
            val shareText = buildString {
                append(contextHeader)
                append("\n\"")
                append(badge.phrase)
                append("\"")
                if (!songLine.isNullOrBlank()) {
                    append("\n")
                    append(songLine)
                }
                append("\n— The Top of the Slide")
            }

            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, contentUri)
                putExtra(Intent.EXTRA_TEXT, shareText)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(sendIntent, "Share Collector Badge").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            withContext(Dispatchers.Main) {
                context.startActivity(chooser)
            }
        }
    }

    private fun renderCollectorCardBitmap(
        context: Context,
        badge: BadgeId,
        contextHeader: String,
        songLine: String?
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(CARD_WIDTH, CARD_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val isBreaker = badge.category == BadgeCategory.STREAK_BREAKER_POOL
        val isVault = badge.category == BadgeCategory.NOWHERE_LAND_VAULT_POOL

        val bgTop = when {
            isBreaker -> 0xFF280B10.toInt()
            isVault -> 0xFF0C1528.toInt()
            else -> 0xFF22170D.toInt()
        }
        val bgMid = when {
            isBreaker -> 0xFF17070A.toInt()
            isVault -> 0xFF080E1B.toInt()
            else -> 0xFF140D07.toInt()
        }
        val bgBot = when {
            isBreaker -> 0xFF0E0406.toInt()
            isVault -> 0xFF060A14.toInt()
            else -> 0xFF0D0804.toInt()
        }
        val accentBright = when {
            isBreaker -> 0xFFFF6E6E.toInt()
            isVault -> 0xFF8DB4F0.toInt()
            else -> 0xFFF3DC9B.toInt()
        }
        val accentMid = when {
            isBreaker -> 0xFFC73843.toInt()
            isVault -> 0xFF4A6FA5.toInt()
            else -> 0xFFCFA557.toInt()
        }
        val rimGold = 0xFFD9B266.toInt()
        val rimDeep = 0xFF7B5723.toInt()
        val parchment = 0xFFF4E7CA.toInt()

        // 1. Background vertical gradient
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, CARD_HEIGHT.toFloat(),
                intArrayOf(bgTop, bgMid, bgBot),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, CARD_WIDTH.toFloat(), CARD_HEIGHT.toFloat(), bgPaint)

        // 2. Category-specific backdrop geometry behind the medallion
        val cx = CARD_WIDTH / 2f
        val cy = 540f

        val auraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, 420f,
                intArrayOf(
                    (accentBright and 0x00FFFFFF) or 0x55000000,
                    (accentMid and 0x00FFFFFF) or 0x22000000,
                    0x00000000
                ),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, 420f, auraPaint)

        when {
            isBreaker -> {
                // Crimson Shatter radial fracture spikes
                val rayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0x55FF5252
                    style = Paint.Style.FILL
                }
                val spikes = 16
                for (i in 0 until spikes) {
                    val a0 = (i * (360.0 / spikes)) * PI / 180.0
                    val a1 = a0 + 0.08
                    val a2 = a0 - 0.08
                    val outerR = if (i % 2 == 0) 440f else 355f
                    val path = Path().apply {
                        moveTo(cx + cos(a0).toFloat() * 140f, cy + sin(a0).toFloat() * 140f)
                        lineTo(cx + cos(a1).toFloat() * outerR, cy + sin(a1).toFloat() * outerR)
                        lineTo(cx + cos(a2).toFloat() * (outerR * 0.92f), cy + sin(a2).toFloat() * (outerR * 0.92f))
                        close()
                    }
                    canvas.drawPath(path, rayPaint)
                }
            }
            isVault -> {
                // Midnight Vault concentric safe-dial rings & tick marks
                val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 3f
                    color = 0x558DB4F0
                }
                canvas.drawCircle(cx, cy, 352f, ringPaint)
                canvas.drawCircle(cx, cy, 392f, ringPaint)
                val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    strokeWidth = 4f
                    color = 0x66D9B266
                }
                for (i in 0 until 24) {
                    val rad = (i * 15.0) * PI / 180.0
                    val r0 = 352f
                    val r1 = if (i % 3 == 0) 392f else 374f
                    canvas.drawLine(
                        cx + cos(rad).toFloat() * r0,
                        cy + sin(rad).toFloat() * r0,
                        cx + cos(rad).toFloat() * r1,
                        cy + sin(rad).toFloat() * r1,
                        tickPaint
                    )
                }
            }
            else -> {
                // Gold Sunburst rotating fairground beams
                val beamPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0x33F3DC9B
                    style = Paint.Style.FILL
                }
                val rays = 14
                for (i in 0 until rays) {
                    val a0 = (i * (360.0 / rays)) * PI / 180.0
                    val spread = 0.09
                    val path = Path().apply {
                        moveTo(cx, cy)
                        lineTo(cx + cos(a0 - spread).toFloat() * 445f, cy + sin(a0 - spread).toFloat() * 445f)
                        lineTo(cx + cos(a0 + spread).toFloat() * 445f, cy + sin(a0 + spread).toFloat() * 445f)
                        close()
                    }
                    canvas.drawPath(path, beamPaint)
                }
            }
        }

        // 3. Double vintage brass frame & corner rivets
        val outerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 8f
            shader = LinearGradient(
                44f, 44f, CARD_WIDTH - 44f, CARD_HEIGHT - 44f,
                intArrayOf(rimGold, accentMid, rimDeep, rimGold),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(RectF(44f, 44f, CARD_WIDTH - 44f, CARD_HEIGHT - 44f), 36f, 36f, outerBorder)

        val innerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = (accentBright and 0x00FFFFFF) or 0x77000000
        }
        canvas.drawRoundRect(RectF(62f, 62f, CARD_WIDTH - 62f, CARD_HEIGHT - 62f), 26f, 26f, innerBorder)

        val rivetPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = rimGold }
        val rivetCoords = listOf(
            84f to 84f,
            CARD_WIDTH - 84f to 84f,
            84f to CARD_HEIGHT - 84f,
            CARD_WIDTH - 84f to CARD_HEIGHT - 84f
        )
        rivetCoords.forEach { (rx, ry) ->
            canvas.drawCircle(rx, ry, 8f, rivetPaint)
        }

        val serifTypeface = try {
            val base = ResourcesCompat.getFont(context, R.font.playfair_display) ?: Typeface.SERIF
            Typeface.create(base, Typeface.BOLD)
        } catch (_: Exception) {
            Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val sansTypeface = try {
            val base = ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) ?: Typeface.SANS_SERIF
            Typeface.create(base, Typeface.BOLD)
        } catch (_: Exception) {
            Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        // 4. Context Header Pill above medallion
        val headerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentBright
            textSize = 36f
            typeface = sansTypeface
            letterSpacing = 0.08f
            textAlign = Paint.Align.CENTER
        }
        val pillRect = RectF(130f, 108f, CARD_WIDTH - 130f, 184f)
        val pillFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = when {
                isBreaker -> 0xCC45121B.toInt()
                isVault -> 0xCC162642.toInt()
                else -> 0xCC352414.toInt()
            }
        }
        val pillStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = accentBright
        }
        canvas.drawRoundRect(pillRect, 38f, 38f, pillFill)
        canvas.drawRoundRect(pillRect, 38f, 38f, pillStroke)
        canvas.drawText(
            contextHeader.uppercase(),
            cx,
            pillRect.centerY() + 13f,
            headerPaint
        )

        // 5. Crisp High-Resolution Engraved Brass Medallion
        val medallionBitmap = BitmapFactory.decodeResource(context.resources, badge.paintedDrawableRes())
        if (medallionBitmap != null) {
            val medalSize = 620
            val left = (CARD_WIDTH - medalSize) / 2
            val top = (cy - medalSize / 2f).toInt()
            val dst = Rect(left, top, left + medalSize, top + medalSize)
            val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(medallionBitmap, null, dst, bmpPaint)
            medallionBitmap.recycle()
        }

        // 6. Celebration Phrase directly below the medallion (NO redundant badge name!)
        val phraseTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = parchment
            textSize = 44f
            typeface = serifTypeface
        }
        val phraseWidth = CARD_WIDTH - 190
        val phraseLayout = StaticLayout.Builder
            .obtain("\"${badge.phrase}\"", 0, badge.phrase.length + 2, phraseTextPaint, phraseWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(10f, 1f)
            .setMaxLines(4)
            .build()

        canvas.save()
        canvas.translate(95f, 895f)
        phraseLayout.draw(canvas)
        canvas.restore()

        // 7. Song Line & Collector Footer
        val songText = songLine?.takeIf { it.isNotBlank() } ?: "Official Beatles Track · ${badge.previewSongTitle}"
        val songPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentBright
            textSize = 30f
            typeface = sansTypeface
        }
        val songLayout = StaticLayout.Builder
            .obtain(songText, 0, songText.length, songPaint, CARD_WIDTH - 200)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(6f, 1f)
            .setMaxLines(2)
            .build()
        canvas.save()
        canvas.translate(100f, 1110f)
        songLayout.draw(canvas)
        canvas.restore()

        val footerLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = (rimGold and 0x00FFFFFF) or 0x77000000
            strokeWidth = 2f
        }
        canvas.drawLine(180f, 1228f, CARD_WIDTH - 180f, 1228f, footerLinePaint)

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xB8F4E7CA.toInt()
            textSize = 24f
            typeface = sansTypeface
            letterSpacing = 0.14f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("THE TOP OF THE SLIDE · COLLECTOR EDITION", cx, 1270f, footerPaint)

        return bitmap
    }
}
