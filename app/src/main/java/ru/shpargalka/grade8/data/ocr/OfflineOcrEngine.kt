package ru.shpargalka.grade8.data.ocr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import com.googlecode.tesseract.android.TessBaseAPI
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Offline Russian + Latin + formula OCR powered by Tesseract4Android (tessdata_fast rus+eng).
 * Images are decoded safely with downsampling, EXIF orientation correction, and grayscale contrast boost.
 */
object OfflineOcrEngine {

    private const val MAX_IMAGE_EDGE = 1800
    private const val ASSET_TESSDATA_DIR = "tessdata"
    private val MODEL_FILES = listOf("rus.traineddata", "eng.traineddata")
    private val ocrLock = Any()

    fun createCameraPhotoUri(context: Context): Uri {
        val dir = File(context.cacheDir, "ocr_photos").apply {
            if (!exists()) mkdirs()
        }
        cleanupOldPhotos(dir)
        val photoFile = File(dir, "task_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            photoFile
        )
    }

    suspend fun recognizeFromUri(context: Context, uri: Uri): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                synchronized(ocrLock) {
                    val dataRoot = ensureTessDataReady(context)
                    val bitmap = loadPreparedBitmap(context, uri)
                    val tess = TessBaseAPI()
                    try {
                        val initialized = tess.init(dataRoot.absolutePath, "rus+eng")
                        check(initialized) {
                            "Не удалось запустить офлайн-модуль распознавания текста"
                        }
                        tess.setPageSegMode(TessBaseAPI.PageSegMode.PSM_AUTO)
                        tess.setImage(bitmap)
                        val rawText = tess.getUTF8Text().orEmpty()
                        val cleaned = cleanRecognizedText(rawText)
                        require(cleaned.isNotEmpty()) {
                            "Текст на изображении не распознан. Попробуй сфотографировать ближе и при хорошем освещении."
                        }
                        cleaned
                    } finally {
                        tess.recycle()
                        bitmap.recycle()
                    }
                }
            }
        }

    private fun ensureTessDataReady(context: Context): File {
        val rootDir = File(context.filesDir, "tesseract")
        val tessDir = File(rootDir, ASSET_TESSDATA_DIR).apply {
            if (!exists()) mkdirs()
        }

        for (fileName in MODEL_FILES) {
            val targetFile = File(tessDir, fileName)
            if (targetFile.exists() && targetFile.length() > 100_000L) continue

            val tmpFile = File(tessDir, "$fileName.tmp")
            context.assets.open("$ASSET_TESSDATA_DIR/$fileName").use { input ->
                FileOutputStream(tmpFile).use { output ->
                    input.copyTo(output, bufferSize = 16 * 1024)
                }
            }
            if (targetFile.exists()) {
                targetFile.delete()
            }
            check(tmpFile.renameTo(targetFile)) {
                "Не удалось распаковать языковой словарь $fileName"
            }
        }
        return rootDir
    }

    private fun loadPreparedBitmap(context: Context, uri: Uri): Bitmap {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        } ?: error("Не удалось открыть выбранное изображение")

        val srcWidth = bounds.outWidth
        val srcHeight = bounds.outHeight
        require(srcWidth > 0 && srcHeight > 0) {
            "Файл не является корректным изображением"
        }

        var sampleSize = 1
        while ((srcWidth / sampleSize) > MAX_IMAGE_EDGE || (srcHeight / sampleSize) > MAX_IMAGE_EDGE) {
            sampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val sampledBitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        } ?: error("Не удалось декодировать изображение")

        val rotationDegrees = readExifRotation(context, uri)
        val oriented = applyExifOrientation(sampledBitmap, rotationDegrees)
        return enhanceForOcr(oriented)
    }

    private fun readExifRotation(context: Context, uri: Uri): Int {
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                when (exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270
                    else -> 0
                }
            } ?: 0
        } catch (_: Exception) {
            0
        }
    }

    private fun applyExifOrientation(source: Bitmap, degrees: Int): Bitmap {
        if (degrees == 0) return source
        val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
        val rotated = Bitmap.createBitmap(
            source,
            0,
            0,
            source.width,
            source.height,
            matrix,
            true
        )
        if (rotated !== source) {
            source.recycle()
        }
        return rotated
    }

    private fun enhanceForOcr(source: Bitmap): Bitmap {
        val output = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val contrast = 1.35f
        val translate = (-0.5f * contrast + 0.5f) * 255f

        val grayMatrix = ColorMatrix().apply { setSaturation(0f) }
        val contrastMatrix = ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, translate,
                0f, contrast, 0f, 0f, translate,
                0f, 0f, contrast, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
        grayMatrix.postConcat(contrastMatrix)

        val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(grayMatrix)
        }
        canvas.drawBitmap(source, 0f, 0f, paint)
        if (output !== source) {
            source.recycle()
        }
        return output
    }

    private fun cleanupOldPhotos(dir: File) {
        val cutoff = System.currentTimeMillis() - 60L * 60L * 1000L
        dir.listFiles()?.forEach { file ->
            if (file.lastModified() < cutoff) {
                file.delete()
            }
        }
    }

    internal fun cleanRecognizedText(raw: String): String {
        return raw
            .replace("-\r\n", "")
            .replace("-\n", "")
            .replace('\r', ' ')
            .replace('\n', ' ')
            .replace(Regex("""[|¦]"""), " ")
            .replace(Regex("""[ \t]{2,}"""), " ")
            .trim()
    }
}
