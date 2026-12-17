package io.github.mashirojkb.pickupcode.util

import android.app.RecoverableSecurityException
import android.content.ContentUris
import android.content.Context
import android.content.IntentSender
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.MediaStore
import io.github.hzkitty.RapidOCR
import io.github.hzkitty.entity.OcrConfig
import io.github.hzkitty.entity.ParamConfig
import io.github.hzkitty.entity.RecResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * 单个 OCR 识别文本框（用于纯 Kotlin 视觉行序重组与 JVM 单元测试）
 */
internal data class OcrTextBlock(
    val text: String,
    val left: Double,
    val centerY: Double,
    val height: Double,
    val confidence: Float
)

data class ScreenshotOcrResult(
    val text: String,
    val elapsedMillis: Long,
    val blockCount: Int
)

sealed interface ScreenshotDeleteOutcome {
    data object DeletedDirectly : ScreenshotDeleteOutcome
    data class RequiresConfirmation(val intentSender: IntentSender) : ScreenshotDeleteOutcome
    data object UnsupportedSource : ScreenshotDeleteOutcome
}

/**
 * 纯本地离线截图文字识别引擎（基于 RapidOCR / PP-OCRv4 ONNX Runtime）：
 * - 懒加载单实例：冷启动零耗时，仅在首次识别截图时初始化引擎；
 * - 零联网权限、零相册存储权限：仅通过系统 PickVisualMedia 或 ACTION_SEND 提供的单张 Uri 读取图片；
 * - 长边自适应缩放至 1600px 以内，兼顾极速推理与小字号商品备注清晰度；
 * - 按视觉行序重组左右分栏文本框（如「取件码 | J2-3-4126」），直接无缝衔接 PickupMessageParser。
 */
object ScreenshotOcrHelper {

    // 针对手机竖屏物流截图深度调优：解码长边封顶 1080px，Det 按长边 960px 推理（较默认按短边 736 放大提速约 3x）
    private const val MAX_IMAGE_EDGE_PX = 1080
    private const val DET_MAX_SIDE_LEN = 960
    private const val REC_BATCH_SIZE = 6
    private const val MIN_BLOCK_CONFIDENCE = 0.45f
    private const val SAME_LINE_Y_TOLERANCE_RATIO = 0.55

    private val warmupScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val engineMutex = Mutex()
    @Volatile
    private var engineInstance: RapidOCR? = null

    private val fastRunParam: ParamConfig = ParamConfig().apply {
        useDet = true
        useCls = false
        useRec = true
        returnWordBox = false
    }

    private fun buildFastOcrConfig(): OcrConfig {
        val optimalThreads = Runtime.getRuntime().availableProcessors().coerceIn(2, 4)
        return OcrConfig().apply {
            global.apply {
                useDet = true
                // 手机 App 截图均为正向水平排版，关闭 180° 方向分类器跳过整套 Cls 推理
                useCls = false
                useRec = true
                maxSideLen = MAX_IMAGE_EDGE_PX
                returnWordBox = false
                intraOpNumThreads = optimalThreads
                interOpNumThreads = 1
            }
            det.apply {
                // 默认 limitType="min" 会将竖屏长截图放大至 1600+px；改为 "max"+960 像素量直降 ~66%
                limitType = "max"
                limitSideLen = DET_MAX_SIDE_LEN
                useDilation = false
                intraOpNumThreads = optimalThreads
                interOpNumThreads = 1
            }
            rec.apply {
                // 默认 batch=1 逐框串行调用 ONNX；改为 6 批量并行显著减少 JNI 与推理开销
                recBatchNum = REC_BATCH_SIZE
                intraOpNumThreads = optimalThreads
                interOpNumThreads = 1
            }
        }
    }

    private suspend fun getOrCreateEngine(appContext: Context): RapidOCR {
        engineInstance?.let { return it }
        return engineMutex.withLock {
            engineInstance ?: RapidOCR.create(appContext, buildFastOcrConfig()).also {
                engineInstance = it
            }
        }
    }

    /**
     * 在用户进入「截图识别」界面挑图期间后台静默预热模型，将首次加载延迟隐藏在选图间隙中。
     */
    fun warmupAsync(context: Context) {
        if (engineInstance != null) return
        val appContext = context.applicationContext
        warmupScope.launch {
            runCatching { getOrCreateEngine(appContext) }
        }
    }

    suspend fun recognizeFromUri(
        context: Context,
        imageUri: Uri
    ): ScreenshotOcrResult = withContext(Dispatchers.Default) {
        val appContext = context.applicationContext
        val startNs = System.nanoTime()
        val bitmap = decodeScaledSoftwareBitmap(appContext, imageUri)
        try {
            val ocrResult = engineMutex.withLock {
                val engine = engineInstance ?: RapidOCR.create(appContext, buildFastOcrConfig()).also {
                    engineInstance = it
                }
                engine.run(bitmap, fastRunParam)
            }
            val recList = ocrResult?.recRes.orEmpty()
            val blocks = recList.mapNotNull(::toTextBlock)
            val assembled = assembleBlocksToText(blocks).ifBlank {
                ocrResult?.strRes.orEmpty().trim()
            }
            val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
            ScreenshotOcrResult(
                text = assembled,
                elapsedMillis = elapsedMs,
                blockCount = blocks.size
            )
        } finally {
            if (!bitmap.isRecycled) {
                bitmap.recycle()
            }
        }
    }

    private fun decodeScaledSoftwareBitmap(context: Context, imageUri: Uri): Bitmap {
        val source = ImageDecoder.createSource(context.contentResolver, imageUri)
        return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            // ONNX / OpenCV 无法直接读取 GPU HARDWARE Bitmap，必须强制软件解码
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.isMutableRequired = true
            val width = info.size.width
            val height = info.size.height
            val longestEdge = max(width, height)
            if (longestEdge > MAX_IMAGE_EDGE_PX && width > 0 && height > 0) {
                val scale = MAX_IMAGE_EDGE_PX.toDouble() / longestEdge.toDouble()
                val targetW = (width * scale).roundToInt().coerceAtLeast(1)
                val targetH = (height * scale).roundToInt().coerceAtLeast(1)
                decoder.setTargetSize(targetW, targetH)
            }
        }
    }

    private fun toTextBlock(rec: RecResult): OcrTextBlock? {
        val cleaned = rec.text?.trim().orEmpty()
        if (cleaned.isEmpty()) return null
        val points = rec.dtBoxes
        if (points == null || points.isEmpty()) {
            return OcrTextBlock(
                text = cleaned,
                left = 0.0,
                centerY = 0.0,
                height = 24.0,
                confidence = rec.confidence
            )
        }
        var minX = Double.POSITIVE_INFINITY
        var minY = Double.POSITIVE_INFINITY
        var maxY = Double.NEGATIVE_INFINITY
        for (pt in points) {
            if (pt == null) continue
            if (pt.x < minX) minX = pt.x
            if (pt.y < minY) minY = pt.y
            if (pt.y > maxY) maxY = pt.y
        }
        if (!minX.isFinite() || !minY.isFinite() || !maxY.isFinite()) {
            return OcrTextBlock(
                text = cleaned,
                left = 0.0,
                centerY = 0.0,
                height = 24.0,
                confidence = rec.confidence
            )
        }
        val boxHeight = (maxY - minY).coerceAtLeast(12.0)
        return OcrTextBlock(
            text = cleaned,
            left = minX,
            centerY = (minY + maxY) * 0.5,
            height = boxHeight,
            confidence = rec.confidence
        )
    }

    /**
     * 将 OCR 识别出的分散文本框按视觉阅读顺序（从上到下、同行从左到右）重组为连续文本，
     * 使「取件码」与同行右侧码值（如「J2-3-4126」）连成一行，直接命中 PickupMessageParser 策略 A。
     */
    internal fun assembleBlocksToText(blocks: List<OcrTextBlock>): String {
        val filtered = blocks.filter { it.text.isNotBlank() && it.confidence >= MIN_BLOCK_CONFIDENCE }
        if (filtered.isEmpty()) return ""

        val sortedByY = filtered.sortedWith(compareBy<OcrTextBlock> { it.centerY }.thenBy { it.left })
        val lines = mutableListOf<MutableList<OcrTextBlock>>()

        for (block in sortedByY) {
            val currentLine = lines.lastOrNull()
            if (currentLine == null) {
                lines.add(mutableListOf(block))
                continue
            }
            val lineAvgY = currentLine.map { it.centerY }.average()
            val lineAvgHeight = currentLine.map { it.height }.average().coerceAtLeast(12.0)
            val threshold = max(lineAvgHeight, block.height) * SAME_LINE_Y_TOLERANCE_RATIO
            if (abs(block.centerY - lineAvgY) <= threshold) {
                currentLine.add(block)
            } else {
                lines.add(mutableListOf(block))
            }
        }

        return lines.joinToString("\n") { line ->
            line.sortedBy { it.left }
                .joinToString(" ") { it.text.trim() }
        }.trim()
    }

    /**
     * 将 PickVisualMedia / 标准 MediaStore / MediaDocuments Uri 映射为可交给 MediaStore.createDeleteRequest 的实体 Uri。
     * - Photo Picker 返回形如 content://media/picker/0/.../media/<id>，需转为 content://media/external/images/media/<id>；
     * - 系统相册分享常见标准 MediaStore Uri 直接沿用；
     * - 文件管理器常见 com.android.providers.media.documents/document/image:<id> 解析出 id 映射。
     */
    internal fun resolveDeletableMediaStoreUri(context: Context, sourceUri: Uri): Uri? {
        if (sourceUri.scheme != "content") return null
        val authority = sourceUri.authority.orEmpty()
        val path = sourceUri.path.orEmpty()

        // 1. 已经是标准 MediaStore 媒体 Uri（非 picker 临时路径）
        if (authority == "media" && !path.contains("picker")) {
            return sourceUri
        }

        // 2. Android 13+ 系统 Photo Picker Uri（picker / picker_get_content）
        if (authority == "media" && path.contains("picker")) {
            val mediaId = sourceUri.lastPathSegment?.toLongOrNull() ?: return null
            return ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, mediaId)
        }

        // 3. 系统文件选择器 MediaDocumentsProvider Uri（image:<id>）
        if (authority == "com.android.providers.media.documents" && DocumentsContract.isDocumentUri(context, sourceUri)) {
            val docId = runCatching { DocumentsContract.getDocumentId(sourceUri) }.getOrNull().orEmpty()
            val parts = docId.split(":")
            if (parts.size == 2 && parts[0] == "image") {
                val mediaId = parts[1].toLongOrNull() ?: return null
                return ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, mediaId)
            }
        }

        return null
    }

    /**
     * 零存储权限请求系统删除识别后的原截图：
     * - Android 11+ (API 30+)：调用 MediaStore.createDeleteRequest 生成系统一次性删除确认弹窗；
     * - Android 10 (API 29)：尝试直接删除，遇 RecoverableSecurityException 返回系统授权 IntentSender。
     */
    fun prepareDeleteOriginalImage(context: Context, sourceUri: Uri): ScreenshotDeleteOutcome {
        val mediaUri = resolveDeletableMediaStoreUri(context, sourceUri)
            ?: return ScreenshotDeleteOutcome.UnsupportedSource
        val resolver = context.contentResolver
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                val pendingIntent = MediaStore.createDeleteRequest(resolver, listOf(mediaUri))
                ScreenshotDeleteOutcome.RequiresConfirmation(pendingIntent.intentSender)
            }.getOrElse {
                ScreenshotDeleteOutcome.UnsupportedSource
            }
        } else {
            try {
                val rows = resolver.delete(mediaUri, null, null)
                if (rows > 0) {
                    ScreenshotDeleteOutcome.DeletedDirectly
                } else {
                    ScreenshotDeleteOutcome.UnsupportedSource
                }
            } catch (rse: RecoverableSecurityException) {
                ScreenshotDeleteOutcome.RequiresConfirmation(rse.userAction.actionIntent.intentSender)
            } catch (_: Exception) {
                ScreenshotDeleteOutcome.UnsupportedSource
            }
        }
    }
}
