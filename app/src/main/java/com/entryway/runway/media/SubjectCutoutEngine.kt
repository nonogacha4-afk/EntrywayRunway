package com.entryway.runway.media

import ai.onnxruntime.OnnxJavaType
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import ai.onnxruntime.TensorInfo
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import com.google.android.gms.common.moduleinstall.ModuleInstall
import com.google.android.gms.common.moduleinstall.ModuleInstallRequest
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentation
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

enum class CutoutMode(val label: String) {
    QUALITY("품질누끼"),
    ULTRA("초정밀"),
    SPEED("속도누끼")
}

data class ManualEraseStroke(
    val points: List<Pair<Float, Float>>, // normalized (0f..1f, 0f..1f)
    val radiusFraction: Float             // relative to min(width, height)
)

enum class SmartStrokeMode {
    POSITIVE,
    NEGATIVE
}

data class SmartTouchStroke(
    val mode: SmartStrokeMode,
    val points: List<Pair<Float, Float>> // normalized (0f..1f, 0f..1f)
)

data class DetectedSubjectItem(
    val index: Int,
    val previewBitmap: Bitmap,
    val confidenceMask: FloatArray,
    val startX: Int,
    val startY: Int,
    val width: Int,
    val height: Int
)

private data class EncodedSam2Embeddings(
    val emb0: FloatArray,
    val emb0Shape: LongArray,
    val emb1: FloatArray,
    val emb1Shape: LongArray,
    val emb2: FloatArray,
    val emb2Shape: LongArray
)

/**
 * Stateful Meta SAM 2.1 Hiera-Tiny INT8 interactive segmentation session:
 * runs the image encoder once (`openSam2Session`) then closes the encoder to keep RAM low (~16MB embeddings),
 * and runs the lightweight mask decoder (~8.9MB) on every tap/point prompt.
 */
class Sam2CutoutSession(
    val workingBitmap: Bitmap,
    private val env: OrtEnvironment,
    private val decoderSession: OrtSession,
    private val emb0: FloatArray,
    private val emb0Shape: LongArray,
    private val emb1: FloatArray,
    private val emb1Shape: LongArray,
    private val emb2: FloatArray,
    private val emb2Shape: LongArray
) : AutoCloseable {
    private val mutex = Mutex()

    suspend fun segmentPoints(strokes: List<SmartTouchStroke>): Result<FloatArray> = withContext(Dispatchers.Default) {
        mutex.withLock {
            runCatching {
                val sampled = mutableListOf<Pair<Pair<Float, Float>, Long>>()
                for (stroke in strokes) {
                    if (stroke.points.isEmpty()) continue
                    val label = if (stroke.mode == SmartStrokeMode.POSITIVE) 1L else 0L
                    if (stroke.points.size == 1) {
                        sampled.add(stroke.points[0] to label)
                    } else {
                        val stepCount = min(5, stroke.points.size)
                        for (k in 0 until stepCount) {
                            val idx = ((k.toFloat() / max(1, stepCount - 1)) * (stroke.points.size - 1)).roundToInt()
                            sampled.add(stroke.points[idx] to label)
                        }
                    }
                }
                if (sampled.isEmpty()) {
                    throw IllegalArgumentException("터치나 선 표시가 비어 있어요.")
                }

                val n = sampled.size
                val coordsBuf = ByteBuffer.allocateDirect(n * 2 * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
                val labelsBuf = ByteBuffer.allocateDirect(n * 8).order(ByteOrder.nativeOrder()).asLongBuffer()
                for ((pt, lbl) in sampled) {
                    coordsBuf.put(pt.first.coerceIn(0f, 1f) * 1024f)
                    coordsBuf.put(pt.second.coerceIn(0f, 1f) * 1024f)
                    labelsBuf.put(lbl)
                }
                coordsBuf.rewind()
                labelsBuf.rewind()

                val e0Buf = ByteBuffer.allocateDirect(emb0.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
                    put(emb0); rewind()
                }
                val e1Buf = ByteBuffer.allocateDirect(emb1.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
                    put(emb1); rewind()
                }
                val e2Buf = ByteBuffer.allocateDirect(emb2.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
                    put(emb2); rewind()
                }
                val emptyBoxBuf = ByteBuffer.allocateDirect(0).order(ByteOrder.nativeOrder()).asFloatBuffer()

                val tPoints = OnnxTensor.createTensor(env, coordsBuf, longArrayOf(1L, 1L, n.toLong(), 2L))
                val tLabels = OnnxTensor.createTensor(env, labelsBuf, longArrayOf(1L, 1L, n.toLong()))
                val tEmb0 = OnnxTensor.createTensor(env, e0Buf, emb0Shape)
                val tEmb1 = OnnxTensor.createTensor(env, e1Buf, emb1Shape)
                val tEmb2 = OnnxTensor.createTensor(env, e2Buf, emb2Shape)
                val tBoxes = if ("input_boxes" in decoderSession.inputNames) {
                    OnnxTensor.createTensor(env, emptyBoxBuf, longArrayOf(1L, 0L, 4L))
                } else null

                try {
                    val inputs = buildMap<String, OnnxTensor> {
                        put("input_points", tPoints)
                        put("input_labels", tLabels)
                        tBoxes?.let { put("input_boxes", it) }
                        put("image_embeddings.0", tEmb0)
                        put("image_embeddings.1", tEmb1)
                        put("image_embeddings.2", tEmb2)
                    }
                    decoderSession.run(inputs).use { results ->
                        val iouTensor = (results.get("iou_scores").orElse(null) ?: results.get(0)) as OnnxTensor
                        val masksTensor = (results.get("pred_masks").orElse(null) ?: results.get(1)) as OnnxTensor
                        val maskShape = masksTensor.info.shape
                        val maskW = maskShape.last().toInt().coerceAtLeast(1)
                        val maskH = maskShape[maskShape.size - 2].toInt().coerceAtLeast(1)
                        val numMasks = if (maskShape.size >= 3) maskShape[maskShape.size - 3].toInt().coerceAtLeast(1) else 1

                        val iouBuf = iouTensor.floatBuffer
                        var bestIdx = 0
                        var bestIou = -Float.MAX_VALUE
                        val iouCount = min(numMasks, iouBuf.remaining())
                        for (i in 0 until iouCount) {
                            val v = iouBuf.get(i)
                            if (v > bestIou) {
                                bestIou = v
                                bestIdx = i
                            }
                        }

                        val maskBuf = masksTensor.floatBuffer
                        val planeSize = maskW * maskH
                        val offset = bestIdx * planeSize
                        val matte = FloatArray(planeSize)
                        val totalRem = maskBuf.remaining()
                        for (i in 0 until planeSize) {
                            val idx = offset + i
                            if (idx >= totalRem) break
                            val logit = maskBuf.get(idx).coerceIn(-12f, 12f)
                            matte[i] = 1f / (1f + exp(-logit))
                        }

                        if (!matte.any { it > 0.45f }) {
                            throw IllegalStateException("먼저 '+ 추가'로 남길 아이나 옷 위를 한 번 콕 찍어주세요.")
                        }
                        matte
                    }
                } finally {
                    runCatching { tPoints.close() }
                    runCatching { tLabels.close() }
                    runCatching { tBoxes?.close() }
                    runCatching { tEmb0.close() }
                    runCatching { tEmb1.close() }
                    runCatching { tEmb2.close() }
                }
            }
        }
    }

    override fun close() {
        runCatching { decoderSession.close() }
    }
}

/**
 * Memory-safe on-device foreground matting engine supporting:
 * - QUALITY (`CutoutMode.QUALITY`): BRIA RMBG-1.4 INT8 ONNX (~42.3 MB)
 * - ULTRA (`CutoutMode.ULTRA`): BiRefNet-Lite FP16 ONNX (~109 MB, MIT, 512x512 RAM-safe)
 * - SPEED (`CutoutMode.SPEED`): Google ML Kit Subject Segmentation (~0.3s GPU/NPU)
 */
object SubjectCutoutEngine {

    private const val MODEL_URL =
        "https://huggingface.co/briaai/RMBG-1.4/resolve/main/onnx/model_quantized.onnx"
    private const val MODEL_DIR = "models"
    private const val MODEL_FILE_NAME = "rmbg_1_4_quantized.onnx"
    private const val BIREFNET_URL =
        "https://huggingface.co/onnx-community/BiRefNet_lite-ONNX/resolve/main/onnx/model_fp16.onnx"
    private const val BIREFNET_FILE_NAME = "birefnet_lite_fp16.onnx"
    private const val LEGACY_MAGICTOUCH_FILE = "interactive_segmentation.task"
    private const val MIN_VALID_MODEL_BYTES = 35_000_000L
    private const val MIN_VALID_BIREFNET_BYTES = 95_000_000L
    private const val BIREFNET_INPUT_SIZE = 512

    private const val SAM21_SUBDIR = "sam21_tiny"
    private const val SAM21_BASE_URL =
        "https://huggingface.co/onnx-community/sam2.1-hiera-tiny-ONNX/resolve/main/onnx"
    private const val SAM21_ENC_ONNX = "vision_encoder_fp16.onnx"
    private const val SAM21_ENC_DATA = "vision_encoder_fp16.onnx_data"
    private const val SAM21_DEC_ONNX = "prompt_encoder_mask_decoder_fp16.onnx"
    private const val SAM21_DEC_DATA = "prompt_encoder_mask_decoder_fp16.onnx_data"
    private const val SAM21_INPUT_SIZE = 1024
    const val SAM21_MASK_SIZE = 256

    private const val MODEL_INPUT_SIZE = 1024
    private const val MAX_OUTPUT_DIMENSION = 1080

    // Official BRIA RMBG-1.4 preprocessor_config.json: rescale (1/255), mean=0.5, std=1.0
    private const val NORM_MEAN = 0.5f

    // Warm paper-sticker border color (#FFFDF9)
    private const val STICKER_R = 255
    private const val STICKER_G = 253
    private const val STICKER_B = 249

    private val downloadMutex = Mutex()
    private val inferenceMutex = Mutex()

    fun modelFile(context: Context): File =
        File(File(context.filesDir, MODEL_DIR), MODEL_FILE_NAME)

    fun biRefNetModelFile(context: Context): File =
        File(File(context.filesDir, MODEL_DIR), BIREFNET_FILE_NAME)

    fun isModelDownloaded(context: Context): Boolean {
        val file = modelFile(context)
        return file.exists() && file.length() >= MIN_VALID_MODEL_BYTES
    }

    fun isBiRefNetDownloaded(context: Context): Boolean {
        val file = biRefNetModelFile(context)
        return file.exists() && file.length() >= MIN_VALID_BIREFNET_BYTES
    }

    fun isModelDownloadedForMode(context: Context, mode: CutoutMode): Boolean = when (mode) {
        CutoutMode.QUALITY -> isModelDownloaded(context)
        CutoutMode.ULTRA -> isBiRefNetDownloaded(context)
        CutoutMode.SPEED -> true
    }

    suspend fun ensureModelDownloaded(
        context: Context,
        onProgress: (Float) -> Unit = {}
    ): File = withContext(Dispatchers.IO) {
        downloadMutex.withLock {
            downloadFileWithProgress(
                url = MODEL_URL,
                target = modelFile(context),
                minBytes = MIN_VALID_MODEL_BYTES,
                label = "RMBG-1.4",
                onProgress = onProgress
            )
        }
    }

    suspend fun ensureBiRefNetDownloaded(
        context: Context,
        onProgress: (Float) -> Unit = {}
    ): File = withContext(Dispatchers.IO) {
        downloadMutex.withLock {
            downloadFileWithProgress(
                url = BIREFNET_URL,
                target = biRefNetModelFile(context),
                minBytes = MIN_VALID_BIREFNET_BYTES,
                label = "BiRefNet-Lite",
                onProgress = onProgress
            )
        }
    }

    suspend fun ensureSam21Downloaded(
        context: Context,
        onProgress: (Float) -> Unit = {}
    ): Pair<File, File> = withContext(Dispatchers.IO) {
        downloadMutex.withLock {
            val modelsDir = File(context.filesDir, MODEL_DIR)
            File(modelsDir, LEGACY_MAGICTOUCH_FILE).takeIf { it.exists() }?.delete()
            File(modelsDir, "$LEGACY_MAGICTOUCH_FILE.part").takeIf { it.exists() }?.delete()

            val samDir = File(modelsDir, SAM21_SUBDIR)
            // Clean up legacy INT8 weights (ConvInteger unsupported on Android ARM64 CPU)
            listOf(
                "vision_encoder_int8.onnx",
                "vision_encoder_int8.onnx_data",
                "prompt_encoder_mask_decoder_int8.onnx",
                "prompt_encoder_mask_decoder_int8.onnx_data"
            ).forEach { oldName ->
                File(samDir, oldName).takeIf { it.exists() }?.delete()
                File(samDir, "$oldName.part").takeIf { it.exists() }?.delete()
            }

            val specs = listOf(
                Triple(SAM21_ENC_ONNX, 200_000L, 0.00f to 0.005f),
                Triple(SAM21_ENC_DATA, 60_000_000L, 0.005f to 0.86f),
                Triple(SAM21_DEC_ONNX, 150_000L, 0.86f to 0.865f),
                Triple(SAM21_DEC_DATA, 8_000_000L, 0.865f to 1.00f)
            )
            val readyAll = specs.all { (name, minBytes, _) ->
                val f = File(samDir, name)
                f.exists() && f.length() >= minBytes
            }
            if (readyAll) {
                onProgress(1f)
                return@withLock File(samDir, SAM21_ENC_ONNX) to File(samDir, SAM21_DEC_ONNX)
            }

            for ((name, minBytes, range) in specs) {
                val target = File(samDir, name)
                val (startP, endP) = range
                downloadFileWithProgress(
                    url = "$SAM21_BASE_URL/$name",
                    target = target,
                    minBytes = minBytes,
                    label = "SAM 2.1",
                    onProgress = { p ->
                        onProgress((startP + (endP - startP) * p).coerceIn(0f, 0.99f))
                    }
                )
            }
            onProgress(1f)
            File(samDir, SAM21_ENC_ONNX) to File(samDir, SAM21_DEC_ONNX)
        }
    }

    private fun downloadFileWithProgress(
        url: String,
        target: File,
        minBytes: Long,
        label: String,
        onProgress: (Float) -> Unit
    ): File {
        if (target.exists() && target.length() >= minBytes) {
            onProgress(1f)
            return target
        }

        target.parentFile?.mkdirs()
        val partFile = File(target.parentFile, "${target.name}.part")
        if (partFile.exists()) {
            partFile.delete()
        }

        onProgress(0f)
        val conn = openFollowingRedirects(url)
        try {
            val contentLength = conn.contentLengthLong
            var downloaded = 0L
            var lastReported = -1f

            BufferedInputStream(conn.inputStream, 64 * 1024).use { input ->
                FileOutputStream(partFile).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (contentLength > 0L) {
                            val progress = (downloaded.toFloat() / contentLength.toFloat()).coerceIn(0f, 0.99f)
                            if (progress - lastReported >= 0.015f) {
                                lastReported = progress
                                onProgress(progress)
                            }
                        }
                    }
                    output.fd.sync()
                }
            }
        } finally {
            conn.disconnect()
        }

        if (!partFile.exists() || partFile.length() < minBytes) {
            partFile.delete()
            throw IllegalStateException("$label 모델 다운로드가 불완전합니다.")
        }
        if (target.exists()) {
            target.delete()
        }
        if (!partFile.renameTo(target)) {
            partFile.copyTo(target, overwrite = true)
            partFile.delete()
        }
        onProgress(1f)
        return target
    }

    suspend fun extractForegroundCutout(
        context: Context,
        source: Bitmap,
        addStickerBorder: Boolean = true,
        refinePass: Boolean = false,
        mode: CutoutMode = CutoutMode.QUALITY,
        onModelProgress: (Float) -> Unit = {}
    ): Result<Bitmap> = withContext(Dispatchers.Default) {
        runCatching {
            val working = scaleDownIfNeeded(source, MAX_OUTPUT_DIMENSION)
            val inferInput = if (refinePass) prepareRefineInput(working) else working
            try {
                if (mode == CutoutMode.SPEED) {
                    runGoogleSubjectSegmentation(
                        context = context,
                        working = working,
                        inferInput = inferInput,
                        addStickerBorder = addStickerBorder,
                        refinePass = refinePass
                    )
                } else if (mode == CutoutMode.ULTRA) {
                    val model = ensureBiRefNetDownloaded(context, onModelProgress)
                    val (rawMatte, outW, outH) = inferenceMutex.withLock {
                        val env = OrtEnvironment.getEnvironment()
                        val opts = OrtSession.SessionOptions().apply {
                            setIntraOpNumThreads(2)
                            setInterOpNumThreads(1)
                            setOptimizationLevel(OrtSession.SessionOptions.OptLevel.BASIC_OPT)
                            setCPUArenaAllocator(false)
                            setMemoryPatternOptimization(false)
                        }
                        opts.use { sessionOpts ->
                            env.createSession(model.absolutePath, sessionOpts).use { session ->
                                runBiRefNetInference(env, session, inferInput)
                            }
                        }
                    }
                    buildCutoutBitmap(
                        source = working,
                        matte = rawMatte,
                        matteW = outW,
                        matteH = outH,
                        addStickerBorder = addStickerBorder,
                        refinePass = refinePass
                    )
                } else {
                    val model = ensureModelDownloaded(context, onModelProgress)
                    val rawMatte = inferenceMutex.withLock {
                        val env = OrtEnvironment.getEnvironment()
                        val opts = OrtSession.SessionOptions().apply {
                            setIntraOpNumThreads(2)
                            setInterOpNumThreads(1)
                            setOptimizationLevel(OrtSession.SessionOptions.OptLevel.BASIC_OPT)
                            setCPUArenaAllocator(false)
                            setMemoryPatternOptimization(false)
                        }
                        // Close session immediately after each cutout so native RAM never accumulates
                        opts.use { sessionOpts ->
                            env.createSession(model.absolutePath, sessionOpts).use { session ->
                                runRmbgInference(env, session, inferInput)
                            }
                        }
                    }
                    buildCutoutBitmap(
                        source = working,
                        matte = rawMatte,
                        matteW = MODEL_INPUT_SIZE,
                        matteH = MODEL_INPUT_SIZE,
                        addStickerBorder = addStickerBorder,
                        refinePass = refinePass
                    )
                }
            } finally {
                if (inferInput !== working && !inferInput.isRecycled) {
                    inferInput.recycle()
                }
                if (working !== source && !working.isRecycled) {
                    working.recycle()
                }
            }
        }
    }

    private suspend fun runGoogleSubjectSegmentation(
        context: Context,
        working: Bitmap,
        inferInput: Bitmap,
        addStickerBorder: Boolean,
        refinePass: Boolean
    ): Bitmap {
        val options = SubjectSegmenterOptions.Builder()
            .enableForegroundConfidenceMask()
            .build()
        val segmenter = SubjectSegmentation.getClient(options)
        try {
            runCatching {
                val installClient = ModuleInstall.getClient(context)
                val avail = installClient.areModulesAvailable(segmenter).await()
                if (!avail.areModulesAvailable()) {
                    installClient.installModules(
                        ModuleInstallRequest.newBuilder().addApi(segmenter).build()
                    ).await()
                }
            }
            val result = segmenter.process(InputImage.fromBitmap(inferInput, 0)).await()
            val maskBuf = result.foregroundConfidenceMask
                ?: throw IllegalStateException("구글 고속 누끼 마스크를 생성하지 못했습니다.")
            val w = working.width
            val h = working.height
            val total = w * h
            val matte = FloatArray(total)
            maskBuf.rewind()
            val count = min(total, maskBuf.remaining())
            for (i in 0 until count) {
                matte[i] = maskBuf.get()
            }
            return buildCutoutBitmap(
                source = working,
                matte = matte,
                matteW = w,
                matteH = h,
                addStickerBorder = addStickerBorder,
                refinePass = refinePass
            )
        } finally {
            segmenter.close()
        }
    }

    private fun prepareRefineInput(source: Bitmap): Bitmap {
        val w = source.width
        val h = source.height
        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)
        for (i in pixels.indices) {
            val c = pixels[i]
            val a = (c ushr 24) and 0xFF
            if (a >= 254) {
                pixels[i] = c or (0xFF shl 24)
            } else if (a == 0) {
                pixels[i] = Color.WHITE
            } else {
                val t = a / 255f
                val r = (((c ushr 16) and 0xFF) * t + 255f * (1f - t)).roundToInt().coerceIn(0, 255)
                val g = (((c ushr 8) and 0xFF) * t + 255f * (1f - t)).roundToInt().coerceIn(0, 255)
                val b = ((c and 0xFF) * t + 255f * (1f - t)).roundToInt().coerceIn(0, 255)
                pixels[i] = Color.rgb(r, g, b)
            }
        }
        return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun runRmbgInference(
        env: OrtEnvironment,
        session: OrtSession,
        working: Bitmap
    ): FloatArray {
        val resized = if (working.width == MODEL_INPUT_SIZE && working.height == MODEL_INPUT_SIZE) {
            working
        } else {
            Bitmap.createScaledBitmap(working, MODEL_INPUT_SIZE, MODEL_INPUT_SIZE, true)
        }

        val pixels = IntArray(MODEL_INPUT_SIZE * MODEL_INPUT_SIZE)
        resized.getPixels(pixels, 0, MODEL_INPUT_SIZE, 0, 0, MODEL_INPUT_SIZE, MODEL_INPUT_SIZE)
        if (resized !== working && !resized.isRecycled) {
            resized.recycle()
        }

        val inputName = session.inputNames.firstOrNull()
            ?: throw IllegalStateException("ONNX 입력 텐서를 찾을 수 없습니다.")
        val inputType = (session.inputInfo[inputName]?.info as? TensorInfo)?.type
            ?: OnnxJavaType.FLOAT

        val inputTensor = createInputTensor(env, pixels, inputType)
        return inputTensor.use { tensor ->
            session.run(mapOf(inputName to tensor)).use { results ->
                val outTensor = results.get(0) as? OnnxTensor
                    ?: throw IllegalStateException("ONNX 출력 텐서 형식이 올바르지 않습니다.")
                extractNormalizedMatte(outTensor)
            }
        }
    }

    private fun runBiRefNetInference(
        env: OrtEnvironment,
        session: OrtSession,
        working: Bitmap
    ): Triple<FloatArray, Int, Int> {
        val inputName = session.inputNames.firstOrNull()
            ?: throw IllegalStateException("BiRefNet 입력 텐서를 찾을 수 없습니다.")
        val inInfo = session.inputInfo[inputName]?.info as? TensorInfo
        val inType = inInfo?.type ?: OnnxJavaType.FLOAT
        val inShape = inInfo?.shape
        val inH = inShape?.getOrNull(2)?.toInt()?.takeIf { it > 0 } ?: BIREFNET_INPUT_SIZE
        val inW = inShape?.getOrNull(3)?.toInt()?.takeIf { it > 0 } ?: BIREFNET_INPUT_SIZE

        val resized = if (working.width == inW && working.height == inH) {
            working
        } else {
            Bitmap.createScaledBitmap(working, inW, inH, true)
        }
        val pixels = IntArray(inW * inH)
        resized.getPixels(pixels, 0, inW, 0, 0, inW, inH)
        if (resized !== working && !resized.isRecycled) {
            resized.recycle()
        }

        val planeSize = inW * inH
        val shape = longArrayOf(1L, 3L, inH.toLong(), inW.toLong())
        val meanR = 0.485f
        val meanG = 0.456f
        val meanB = 0.406f
        val stdR = 0.229f
        val stdG = 0.224f
        val stdB = 0.225f

        val inputTensor = if (inType == OnnxJavaType.FLOAT16) {
            val byteBuffer = ByteBuffer.allocateDirect(3 * planeSize * 2)
                .order(ByteOrder.nativeOrder())
            val shortBuffer = byteBuffer.asShortBuffer()
            for (i in 0 until planeSize) {
                val c = pixels[i]
                val r = (((c ushr 16) and 0xFF) / 255f - meanR) / stdR
                val g = (((c ushr 8) and 0xFF) / 255f - meanG) / stdG
                val b = ((c and 0xFF) / 255f - meanB) / stdB
                shortBuffer.put(i, floatToHalf(r))
                shortBuffer.put(planeSize + i, floatToHalf(g))
                shortBuffer.put(planeSize * 2 + i, floatToHalf(b))
            }
            byteBuffer.rewind()
            OnnxTensor.createTensor(env, byteBuffer, shape, OnnxJavaType.FLOAT16)
        } else {
            val byteBuffer = ByteBuffer.allocateDirect(3 * planeSize * 4)
                .order(ByteOrder.nativeOrder())
            val floatBuffer = byteBuffer.asFloatBuffer()
            for (i in 0 until planeSize) {
                val c = pixels[i]
                val r = (((c ushr 16) and 0xFF) / 255f - meanR) / stdR
                val g = (((c ushr 8) and 0xFF) / 255f - meanG) / stdG
                val b = ((c and 0xFF) / 255f - meanB) / stdB
                floatBuffer.put(i, r)
                floatBuffer.put(planeSize + i, g)
                floatBuffer.put(planeSize * 2 + i, b)
            }
            OnnxTensor.createTensor(env, floatBuffer, shape)
        }

        return inputTensor.use { tensor ->
            session.run(mapOf(inputName to tensor)).use { results ->
                val outIdx = max(0, results.size() - 1)
                val outTensor = results.get(outIdx) as? OnnxTensor
                    ?: throw IllegalStateException("BiRefNet 출력 텐서 형식이 올바르지 않습니다.")
                val outShape = (outTensor.info as? TensorInfo)?.shape
                val outH = outShape?.getOrNull(outShape.size - 2)?.toInt()?.takeIf { it > 0 } ?: inH
                val outW = outShape?.getOrNull(outShape.size - 1)?.toInt()?.takeIf { it > 0 } ?: inW
                val total = outW * outH
                val outType = (outTensor.info as? TensorInfo)?.type ?: OnnxJavaType.FLOAT
                val raw = FloatArray(total)

                var minVal = Float.POSITIVE_INFINITY
                var maxVal = Float.NEGATIVE_INFINITY
                if (outType == OnnxJavaType.FLOAT16) {
                    val sb = outTensor.byteBuffer.order(ByteOrder.nativeOrder()).asShortBuffer()
                    val count = min(total, sb.remaining())
                    for (i in 0 until count) {
                        val v = halfToFloat(sb.get(i))
                        raw[i] = v
                        if (v < minVal) minVal = v
                        if (v > maxVal) maxVal = v
                    }
                } else {
                    val fb = outTensor.floatBuffer
                    val count = min(total, fb.remaining())
                    for (i in 0 until count) {
                        val v = fb.get(i)
                        raw[i] = v
                        if (v < minVal) minVal = v
                        if (v > maxVal) maxVal = v
                    }
                }

                if (minVal < -0.05f || maxVal > 1.05f) {
                    for (i in 0 until total) {
                        val sig = 1f / (1f + exp(-raw[i].coerceIn(-20f, 20f)))
                        raw[i] = ((sig - 0.02f) / 0.96f).coerceIn(0f, 1f)
                    }
                } else {
                    val span = maxVal - minVal
                    if (span > 1e-5f) {
                        for (i in 0 until total) {
                            raw[i] = ((raw[i] - minVal) / span).coerceIn(0f, 1f)
                        }
                    } else {
                        for (i in 0 until total) {
                            raw[i] = raw[i].coerceIn(0f, 1f)
                        }
                    }
                }
                Triple(raw, outW, outH)
            }
        }
    }

    private fun createInputTensor(
        env: OrtEnvironment,
        pixels: IntArray,
        inputType: OnnxJavaType
    ): OnnxTensor {
        val planeSize = MODEL_INPUT_SIZE * MODEL_INPUT_SIZE
        val shape = longArrayOf(1L, 3L, MODEL_INPUT_SIZE.toLong(), MODEL_INPUT_SIZE.toLong())

        return if (inputType == OnnxJavaType.FLOAT16) {
            val byteBuffer = ByteBuffer.allocateDirect(3 * planeSize * 2)
                .order(ByteOrder.nativeOrder())
            val shortBuffer = byteBuffer.asShortBuffer()
            for (i in 0 until planeSize) {
                val c = pixels[i]
                val r = ((c ushr 16) and 0xFF) / 255f - NORM_MEAN
                val g = ((c ushr 8) and 0xFF) / 255f - NORM_MEAN
                val b = (c and 0xFF) / 255f - NORM_MEAN
                shortBuffer.put(i, floatToHalf(r))
                shortBuffer.put(planeSize + i, floatToHalf(g))
                shortBuffer.put(planeSize * 2 + i, floatToHalf(b))
            }
            byteBuffer.rewind()
            OnnxTensor.createTensor(env, byteBuffer, shape, OnnxJavaType.FLOAT16)
        } else {
            val byteBuffer = ByteBuffer.allocateDirect(3 * planeSize * 4)
                .order(ByteOrder.nativeOrder())
            val floatBuffer = byteBuffer.asFloatBuffer()
            for (i in 0 until planeSize) {
                val c = pixels[i]
                val r = ((c ushr 16) and 0xFF) / 255f - NORM_MEAN
                val g = ((c ushr 8) and 0xFF) / 255f - NORM_MEAN
                val b = (c and 0xFF) / 255f - NORM_MEAN
                floatBuffer.put(i, r)
                floatBuffer.put(planeSize + i, g)
                floatBuffer.put(planeSize * 2 + i, b)
            }
            OnnxTensor.createTensor(env, floatBuffer, shape)
        }
    }

    private fun extractNormalizedMatte(outTensor: OnnxTensor): FloatArray {
        val total = MODEL_INPUT_SIZE * MODEL_INPUT_SIZE
        val outType = (outTensor.info as? TensorInfo)?.type ?: OnnxJavaType.FLOAT
        val raw = FloatArray(total)

        var minVal = Float.POSITIVE_INFINITY
        var maxVal = Float.NEGATIVE_INFINITY

        if (outType == OnnxJavaType.FLOAT16) {
            val sb = outTensor.byteBuffer.order(ByteOrder.nativeOrder()).asShortBuffer()
            val count = min(total, sb.remaining())
            for (i in 0 until count) {
                val v = halfToFloat(sb.get(i))
                raw[i] = v
                if (v < minVal) minVal = v
                if (v > maxVal) maxVal = v
            }
        } else {
            val fb = outTensor.floatBuffer
            val count = min(total, fb.remaining())
            for (i in 0 until count) {
                val v = fb.get(i)
                raw[i] = v
                if (v < minVal) minVal = v
                if (v > maxVal) maxVal = v
            }
        }

        // Official RMBG-1.4 min-max post-processing normalization
        val span = maxVal - minVal
        if (span > 1e-5f) {
            for (i in 0 until total) {
                raw[i] = ((raw[i] - minVal) / span).coerceIn(0f, 1f)
            }
        } else {
            for (i in 0 until total) {
                raw[i] = raw[i].coerceIn(0f, 1f)
            }
        }
        return raw
    }

    private fun buildCutoutBitmap(
        source: Bitmap,
        matte: FloatArray,
        matteW: Int,
        matteH: Int,
        addStickerBorder: Boolean,
        refinePass: Boolean = false
    ): Bitmap {
        val w = source.width
        val h = source.height
        val srcPixels = IntArray(w * h)
        source.getPixels(srcPixels, 0, w, 0, 0, w, h)

        val fgAlpha = IntArray(w * h)
        var fgPixelCount = 0
        var minX = w
        var minY = h
        var maxX = -1
        var maxY = -1

        val scaleX = (matteW - 1).toFloat() / max(1, w - 1)
        val scaleY = (matteH - 1).toFloat() / max(1, h - 1)
        val edge0 = if (refinePass) 0.36f else 0.25f
        val edge1 = if (refinePass) 0.76f else 0.70f

        for (y in 0 until h) {
            val sy = y * scaleY
            val y0 = sy.toInt().coerceIn(0, matteH - 1)
            val y1 = min(y0 + 1, matteH - 1)
            val wy = sy - y0
            val row0 = y0 * matteW
            val row1 = y1 * matteW

            for (x in 0 until w) {
                val sx = x * scaleX
                val x0 = sx.toInt().coerceIn(0, matteW - 1)
                val x1 = min(x0 + 1, matteW - 1)
                val wx = sx - x0

                val p00 = matte[row0 + x0]
                val p10 = matte[row0 + x1]
                val p01 = matte[row1 + x0]
                val p11 = matte[row1 + x1]

                val top = p00 + (p10 - p00) * wx
                val bottom = p01 + (p11 - p01) * wx
                val prob = top + (bottom - top) * wy

                val idx = y * w + x
                val prevA = if (refinePass) ((srcPixels[idx] ushr 24) and 0xFF) else 255
                val clean = smoothstep(edge0, edge1, prob)
                val a = min(prevA, (clean * 255f).roundToInt().coerceIn(0, 255))
                fgAlpha[idx] = a

                if (a > 24) {
                    if (a > 128) fgPixelCount++
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }

        if (fgPixelCount < (w * h * 0.002f).toInt().coerceAtLeast(32) || maxX < minX || maxY < minY) {
            throw IllegalStateException("인물이나 옷 피사체를 찾지 못했습니다. 정면에서 전신이 잘 보이게 다시 촬영해 주세요.")
        }

        val fgW = maxX - minX + 1
        val fgH = maxY - minY + 1
        val borderPx = if (addStickerBorder) {
            (min(fgW, fgH) * 0.022f).roundToInt().coerceIn(8, 22)
        } else {
            0
        }
        val pad = borderPx + 10

        val cropLeft = max(0, minX - pad)
        val cropTop = max(0, minY - pad)
        val cropRight = min(w - 1, maxX + pad)
        val cropBottom = min(h - 1, maxY + pad)

        val outW = cropRight - cropLeft + 1
        val outH = cropBottom - cropTop + 1

        val extraLeft = max(0, pad - (minX - cropLeft))
        val extraTop = max(0, pad - (minY - cropTop))
        val extraRight = max(0, pad - (cropRight - maxX))
        val extraBottom = max(0, pad - (cropBottom - maxY))

        val finalW = outW + extraLeft + extraRight
        val finalH = outH + extraTop + extraBottom
        val cropSrc = IntArray(finalW * finalH)
        val cropAlpha = IntArray(finalW * finalH)

        for (y in 0 until outH) {
            val srcRow = (cropTop + y) * w + cropLeft
            val dstRow = (extraTop + y) * finalW + extraLeft
            System.arraycopy(srcPixels, srcRow, cropSrc, dstRow, outW)
            System.arraycopy(fgAlpha, srcRow, cropAlpha, dstRow, outW)
        }

        val outPixels = IntArray(finalW * finalH)
        if (!addStickerBorder) {
            for (i in outPixels.indices) {
                val a = cropAlpha[i]
                if (a > 0) {
                    outPixels[i] = (cropSrc[i] and 0x00FFFFFF) or (a shl 24)
                }
            }
            return Bitmap.createBitmap(outPixels, finalW, finalH, Bitmap.Config.ARGB_8888)
        }

        val distSq = computeEuclideanDistanceSq(cropAlpha, finalW, finalH, threshold = 160)
        val outerEdge = borderPx.toFloat() + 1.0f
        val innerEdge = max(0f, borderPx.toFloat() - 1.1f)

        for (i in outPixels.indices) {
            val fa = cropAlpha[i]
            val dSq = distSq[i]
            val borderAlpha = if (dSq == 0f) {
                255
            } else if (dSq <= outerEdge * outerEdge) {
                val dist = sqrt(dSq)
                (smoothstep(outerEdge, innerEdge, dist) * 255f).roundToInt().coerceIn(0, 255)
            } else {
                0
            }

            if (borderAlpha == 0 && fa == 0) continue

            if (fa >= 254) {
                outPixels[i] = cropSrc[i] or (0xFF shl 24)
            } else if (fa == 0) {
                outPixels[i] = Color.argb(borderAlpha, STICKER_R, STICKER_G, STICKER_B)
            } else {
                val c = cropSrc[i]
                val sr = (c ushr 16) and 0xFF
                val sg = (c ushr 8) and 0xFF
                val sb = c and 0xFF
                val t = fa / 255f
                val outR = (sr * t + STICKER_R * (1f - t)).roundToInt().coerceIn(0, 255)
                val outG = (sg * t + STICKER_G * (1f - t)).roundToInt().coerceIn(0, 255)
                val outB = (sb * t + STICKER_B * (1f - t)).roundToInt().coerceIn(0, 255)
                val outA = max(borderAlpha, fa)
                outPixels[i] = Color.argb(outA, outR, outG, outB)
            }
        }

        return Bitmap.createBitmap(outPixels, finalW, finalH, Bitmap.Config.ARGB_8888)
    }

    private fun computeEuclideanDistanceSq(
        alpha: IntArray,
        w: Int,
        h: Int,
        threshold: Int
    ): FloatArray {
        val inf = 1e12f
        val d = FloatArray(w * h) { i -> if (alpha[i] >= threshold) 0f else inf }

        val maxDim = max(w, h)
        val v = IntArray(maxDim)
        val z = FloatArray(maxDim + 1)
        val f = FloatArray(maxDim)

        for (x in 0 until w) {
            for (y in 0 until h) {
                f[y] = d[y * w + x]
            }
            edt1d(f, h, v, z)
            for (y in 0 until h) {
                d[y * w + x] = f[y]
            }
        }

        for (y in 0 until h) {
            val offset = y * w
            for (x in 0 until w) {
                f[x] = d[offset + x]
            }
            edt1d(f, w, v, z)
            for (x in 0 until w) {
                d[offset + x] = f[x]
            }
        }
        return d
    }

    private fun edt1d(f: FloatArray, n: Int, v: IntArray, z: FloatArray) {
        var k = 0
        v[0] = 0
        z[0] = Float.NEGATIVE_INFINITY
        z[1] = Float.POSITIVE_INFINITY

        for (q in 1 until n) {
            var s: Float
            while (true) {
                val r = v[k]
                s = ((f[q] + q * q) - (f[r] + r * r)) / (2f * (q - r))
                if (s > z[k]) break
                k--
                if (k < 0) {
                    k = 0
                    break
                }
            }
            k++
            v[k] = q
            z[k] = s
            z[k + 1] = Float.POSITIVE_INFINITY
        }

        val src = f.copyOf(n)
        var idx = 0
        for (q in 0 until n) {
            while (z[idx + 1] < q) {
                idx++
            }
            val r = v[idx]
            val delta = (q - r).toFloat()
            f[q] = min(1e12f, delta * delta + src[r])
        }
    }

    private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
        if (edge0 == edge1) return if (x >= edge1) 1f else 0f
        val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val longest = max(w, h)
        if (longest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / longest.toFloat()
        val targetW = max(1, (w * ratio).roundToInt())
        val targetH = max(1, (h * ratio).roundToInt())
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    private fun openFollowingRedirects(startUrl: String): HttpURLConnection {
        var currentUrl = startUrl
        repeat(6) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 20_000
                readTimeout = 30_000
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", "EntrywayRunway/1.0.6 (Android)")
            }
            conn.connect()
            val code = conn.responseCode
            if (code in listOf(301, 302, 303, 307, 308)) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) {
                    throw IllegalStateException("모델 다운로드 리다이렉트 경로가 비어 있습니다.")
                }
                currentUrl = URL(URL(currentUrl), location).toString()
            } else if (code in 200..299) {
                return conn
            } else {
                conn.disconnect()
                throw IllegalStateException("모델 다운로드 실패 (HTTP $code)")
            }
        }
        throw IllegalStateException("모델 다운로드 리다이렉트 한도를 초과했습니다.")
    }

    private fun floatToHalf(value: Float): Short {
        val bits = java.lang.Float.floatToRawIntBits(value)
        val sign = (bits ushr 16) and 0x8000
        var valBits = (bits and 0x7FFFFFFF) + 0x1000
        if (valBits >= 0x47800000) {
            return if ((bits and 0x7FFFFFFF) >= 0x47800000) {
                if (valBits < 0x7F800000) (sign or 0x7C00).toShort()
                else (sign or 0x7C00 or ((bits and 0x007FFFFF) ushr 13)).toShort()
            } else {
                (sign or 0x7BFF).toShort()
            }
        }
        if (valBits >= 0x38800000) {
            return (sign or ((valBits - 0x38000000) ushr 13)).toShort()
        }
        if (valBits < 0x33000000) {
            return sign.toShort()
        }
        valBits = (bits and 0x7FFFFFFF) ushr 23
        return (sign or ((((bits and 0x7FFFFF) or 0x800000) + (0x800000 ushr (valBits - 102))) ushr (126 - valBits))).toShort()
    }

    private fun halfToFloat(half: Short): Float {
        val h = half.toInt() and 0xFFFF
        var mant = h and 0x03FF
        var exp = h and 0x7C00
        if (exp == 0x7C00) {
            exp = 0x3FC00
        } else if (exp != 0) {
            exp += 0x1C000
            if (mant == 0 && exp > 0x1C400) {
                return java.lang.Float.intBitsToFloat(((h and 0x8000) shl 16) or (exp shl 13) or 0x3FF)
            }
        } else if (mant != 0) {
            exp = 0x1C400
            do {
                mant = mant shl 1
                exp -= 0x400
            } while ((mant and 0x400) == 0)
            mant = mant and 0x3FF
        }
        return java.lang.Float.intBitsToFloat(((h and 0x8000) shl 16) or ((exp or mant) shl 13))
    }

    /**
     * Erases user-brushed regions from an existing cutout bitmap and crops tightly around remaining foreground.
     */
    suspend fun applyManualEraseStrokes(
        source: Bitmap,
        strokes: List<ManualEraseStroke>
    ): Result<Bitmap> = withContext(Dispatchers.Default) {
        runCatching {
            if (strokes.isEmpty()) return@runCatching source

            val argbSource = if (source.config == Bitmap.Config.ARGB_8888) {
                source
            } else {
                source.copy(Bitmap.Config.ARGB_8888, false)
            }
            val w = argbSource.width
            val h = argbSource.height
            val total = w * h
            val srcPixels = IntArray(total)
            argbSource.getPixels(srcPixels, 0, w, 0, 0, w, h)
            if (argbSource !== source) argbSource.recycle()

            val maskBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(maskBmp)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            val minDim = min(w, h).toFloat()

            for (stroke in strokes) {
                if (stroke.points.isEmpty()) continue
                val radiusPx = (stroke.radiusFraction * minDim).coerceAtLeast(4f)
                if (stroke.points.size == 1) {
                    paint.style = Paint.Style.FILL
                    val p = stroke.points[0]
                    canvas.drawCircle(p.first * w, p.second * h, radiusPx, paint)
                } else {
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = radiusPx * 2f
                    val path = Path()
                    val first = stroke.points[0]
                    path.moveTo(first.first * w, first.second * h)
                    for (i in 1 until stroke.points.size) {
                        val pt = stroke.points[i]
                        path.lineTo(pt.first * w, pt.second * h)
                    }
                    canvas.drawPath(path, paint)
                }
            }

            val maskPixels = IntArray(total)
            maskBmp.getPixels(maskPixels, 0, w, 0, 0, w, h)
            maskBmp.recycle()

            val outPixels = IntArray(total)
            var fgPixelCount = 0
            var minX = w
            var minY = h
            var maxX = -1
            var maxY = -1

            for (i in 0 until total) {
                val eraseA = (maskPixels[i] ushr 24) and 0xFF
                val oldA = (srcPixels[i] ushr 24) and 0xFF
                val newA = if (eraseA == 0) oldA else ((oldA * (255 - eraseA)) / 255).coerceIn(0, 255)
                outPixels[i] = if (newA == 0) 0 else (srcPixels[i] and 0x00FFFFFF) or (newA shl 24)

                if (newA > 16) {
                    if (newA > 128) fgPixelCount++
                    val x = i % w
                    val y = i / w
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }

            if (fgPixelCount < 32 || maxX < minX || maxY < minY) {
                throw IllegalStateException("남은 피사체가 너무 적어요. 지울 부분만 살짝 표시해 주세요.")
            }

            val pad = 12
            val cropLeft = max(0, minX - pad)
            val cropTop = max(0, minY - pad)
            val cropRight = min(w - 1, maxX + pad)
            val cropBottom = min(h - 1, maxY + pad)
            val cropW = cropRight - cropLeft + 1
            val cropH = cropBottom - cropTop + 1

            val croppedPixels = IntArray(cropW * cropH)
            for (y in 0 until cropH) {
                System.arraycopy(
                    outPixels,
                    (cropTop + y) * w + cropLeft,
                    croppedPixels,
                    y * cropW,
                    cropW
                )
            }

            Bitmap.createBitmap(croppedPixels, cropW, cropH, Bitmap.Config.ARGB_8888)
        }
    }

    /**
     * Opens a stateful Meta SAM 2.1 Hiera-Tiny INT8 ONNX session:
     * runs encoder once, stores lightweight embeddings (~16MB), closes encoder immediately,
     * and keeps the decoder (~8.9MB) ready for interactive taps.
     */
    suspend fun openSam2Session(
        context: Context,
        source: Bitmap,
        onModelProgress: (Float) -> Unit = {}
    ): Result<Sam2CutoutSession> = withContext(Dispatchers.Default) {
        runCatching {
            val (encFile, decFile) = ensureSam21Downloaded(context, onModelProgress)
            val scaled = scaleDownIfNeeded(source, MAX_OUTPUT_DIMENSION)
            val working = if (scaled.config == Bitmap.Config.ARGB_8888) {
                scaled
            } else {
                scaled.copy(Bitmap.Config.ARGB_8888, false).also {
                    if (scaled !== source && !scaled.isRecycled) scaled.recycle()
                }
            }

            val resized = if (working.width == SAM21_INPUT_SIZE && working.height == SAM21_INPUT_SIZE) {
                working
            } else {
                Bitmap.createScaledBitmap(working, SAM21_INPUT_SIZE, SAM21_INPUT_SIZE, true)
            }
            val planeSize = SAM21_INPUT_SIZE * SAM21_INPUT_SIZE
            val pixels = IntArray(planeSize)
            resized.getPixels(pixels, 0, SAM21_INPUT_SIZE, 0, 0, SAM21_INPUT_SIZE, SAM21_INPUT_SIZE)
            if (resized !== working && !resized.isRecycled) resized.recycle()

            val env = OrtEnvironment.getEnvironment()
            val encOpts = OrtSession.SessionOptions().apply {
                setIntraOpNumThreads(2)
                setInterOpNumThreads(1)
                setOptimizationLevel(OrtSession.SessionOptions.OptLevel.BASIC_OPT)
                setCPUArenaAllocator(false)
                setMemoryPatternOptimization(false)
            }

            val (emb0, emb0Shape, emb1, emb1Shape, emb2, emb2Shape) = inferenceMutex.withLock {
                encOpts.use { opts ->
                    env.createSession(encFile.absolutePath, opts).use { encSession ->
                        val mean = floatArrayOf(0.485f, 0.456f, 0.406f)
                        val std = floatArrayOf(0.229f, 0.224f, 0.225f)
                        val byteBuf = ByteBuffer.allocateDirect(3 * planeSize * 4).order(ByteOrder.nativeOrder())
                        val fb = byteBuf.asFloatBuffer()
                        for (i in 0 until planeSize) {
                            val r = ((pixels[i] ushr 16) and 0xFF) / 255f
                            fb.put(i, (r - mean[0]) / std[0])
                        }
                        for (i in 0 until planeSize) {
                            val g = ((pixels[i] ushr 8) and 0xFF) / 255f
                            fb.put(planeSize + i, (g - mean[1]) / std[1])
                        }
                        for (i in 0 until planeSize) {
                            val b = (pixels[i] and 0xFF) / 255f
                            fb.put(2 * planeSize + i, (b - mean[2]) / std[2])
                        }
                        fb.rewind()

                        val inputName = encSession.inputNames.firstOrNull() ?: "pixel_values"
                        val inputShape = longArrayOf(1L, 3L, SAM21_INPUT_SIZE.toLong(), SAM21_INPUT_SIZE.toLong())
                        OnnxTensor.createTensor(env, fb, inputShape).use { inputTensor ->
                            encSession.run(mapOf(inputName to inputTensor)).use { results ->
                                fun readEmb(name: String, idx: Int): Pair<FloatArray, LongArray> {
                                    val t = (results.get(name).orElse(null) ?: results.get(idx)) as OnnxTensor
                                    val shape = t.info.shape
                                    val b = t.floatBuffer
                                    val arr = FloatArray(b.remaining())
                                    b.get(arr)
                                    return arr to shape
                                }
                                val (a0, s0) = readEmb("image_embeddings.0", 0)
                                val (a1, s1) = readEmb("image_embeddings.1", 1)
                                val (a2, s2) = readEmb("image_embeddings.2", 2)
                                EncodedSam2Embeddings(a0, s0, a1, s1, a2, s2)
                            }
                        }
                    }
                }
            }

            val decOpts = OrtSession.SessionOptions().apply {
                setIntraOpNumThreads(2)
                setInterOpNumThreads(1)
                setOptimizationLevel(OrtSession.SessionOptions.OptLevel.BASIC_OPT)
                setCPUArenaAllocator(false)
                setMemoryPatternOptimization(false)
            }
            val decSession = decOpts.use { opts ->
                env.createSession(decFile.absolutePath, opts)
            }
            Sam2CutoutSession(
                workingBitmap = working,
                env = env,
                decoderSession = decSession,
                emb0 = emb0,
                emb0Shape = emb0Shape,
                emb1 = emb1,
                emb1Shape = emb1Shape,
                emb2 = emb2,
                emb2Shape = emb2Shape
            )
        }
    }

    suspend fun applyEraseStrokesToMatte(
        matte: FloatArray,
        matteW: Int,
        matteH: Int,
        eraseStrokes: List<ManualEraseStroke>
    ): FloatArray = withContext(Dispatchers.Default) {
        if (eraseStrokes.isEmpty()) return@withContext matte
        val maskBmp = Bitmap.createBitmap(matteW, matteH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(maskBmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val minDim = min(matteW, matteH).toFloat()
        for (stroke in eraseStrokes) {
            if (stroke.points.isEmpty()) continue
            val radiusPx = (stroke.radiusFraction * minDim).coerceAtLeast(2f)
            if (stroke.points.size == 1) {
                paint.style = Paint.Style.FILL
                canvas.drawCircle(stroke.points[0].first * matteW, stroke.points[0].second * matteH, radiusPx, paint)
            } else {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = radiusPx * 2f
                val path = Path().apply {
                    moveTo(stroke.points[0].first * matteW, stroke.points[0].second * matteH)
                    for (i in 1 until stroke.points.size) {
                        lineTo(stroke.points[i].first * matteW, stroke.points[i].second * matteH)
                    }
                }
                canvas.drawPath(path, paint)
            }
        }
        val maskPixels = IntArray(matteW * matteH)
        maskBmp.getPixels(maskPixels, 0, matteW, 0, 0, matteW, matteH)
        maskBmp.recycle()

        val out = FloatArray(matte.size)
        for (i in out.indices) {
            val eraseA = ((maskPixels[i] ushr 24) and 0xFF) / 255f
            out[i] = (matte[i] * (1f - eraseA)).coerceIn(0f, 1f)
        }
        out
    }

    suspend fun buildCutoutFromMatte(
        source: Bitmap,
        matte: FloatArray,
        matteW: Int,
        matteH: Int,
        addStickerBorder: Boolean
    ): Result<Bitmap> = withContext(Dispatchers.Default) {
        runCatching {
            val working = scaleDownIfNeeded(source, MAX_OUTPUT_DIMENSION)
            buildCutoutBitmap(
                source = working,
                matte = matte,
                matteW = matteW,
                matteH = matteH,
                addStickerBorder = addStickerBorder,
                refinePass = false
            )
        }
    }

    /**
     * Uses Google ML Kit Subject Segmentation multiple-subjects mode to isolate individual people/objects.
     */
    suspend fun detectMultipleSubjects(
        context: Context,
        source: Bitmap
    ): Result<List<DetectedSubjectItem>> = withContext(Dispatchers.Default) {
        runCatching {
            val working = scaleDownIfNeeded(source, MAX_OUTPUT_DIMENSION)
            val subjectResultOptions = SubjectSegmenterOptions.SubjectResultOptions.Builder()
                .enableSubjectBitmap()
                .enableConfidenceMask()
                .build()
            val options = SubjectSegmenterOptions.Builder()
                .enableMultipleSubjects(subjectResultOptions)
                .build()
            val segmenter = SubjectSegmentation.getClient(options)
            try {
                runCatching {
                    val installClient = ModuleInstall.getClient(context)
                    val avail = installClient.areModulesAvailable(segmenter).await()
                    if (!avail.areModulesAvailable()) {
                        installClient.installModules(
                            ModuleInstallRequest.newBuilder().addApi(segmenter).build()
                        ).await()
                    }
                }
                val result = segmenter.process(InputImage.fromBitmap(working, 0)).await()
                val items = result.subjects.mapIndexedNotNull { idx, subj ->
                    val preview = subj.bitmap ?: return@mapIndexedNotNull null
                    val maskBuf = subj.confidenceMask ?: return@mapIndexedNotNull null
                    val sw = subj.width.coerceAtLeast(1)
                    val sh = subj.height.coerceAtLeast(1)
                    val total = sw * sh
                    val mask = FloatArray(total)
                    maskBuf.rewind()
                    val count = min(total, maskBuf.remaining())
                    for (i in 0 until count) {
                        mask[i] = maskBuf.get().coerceIn(0f, 1f)
                    }
                    DetectedSubjectItem(
                        index = idx,
                        previewBitmap = preview,
                        confidenceMask = mask,
                        startX = subj.startX,
                        startY = subj.startY,
                        width = sw,
                        height = sh
                    )
                }.sortedByDescending { it.width * it.height }
                items
            } finally {
                segmenter.close()
            }
        }
    }

    suspend fun buildCutoutFromSelectedSubjects(
        source: Bitmap,
        subjects: List<DetectedSubjectItem>,
        selectedIndices: Set<Int>,
        addStickerBorder: Boolean
    ): Result<Bitmap> = withContext(Dispatchers.Default) {
        runCatching {
            val chosen = subjects.filter { it.index in selectedIndices }
            if (chosen.isEmpty()) {
                throw IllegalArgumentException("최소 1개의 피사체를 선택해 주세요.")
            }
            val working = scaleDownIfNeeded(source, MAX_OUTPUT_DIMENSION)
            val w = working.width
            val h = working.height
            val combinedMatte = FloatArray(w * h)
            for (subj in chosen) {
                for (sy in 0 until subj.height) {
                    val dy = subj.startY + sy
                    if (dy !in 0 until h) continue
                    val srcRow = sy * subj.width
                    val dstRow = dy * w
                    for (sx in 0 until subj.width) {
                        val dx = subj.startX + sx
                        if (dx !in 0 until w) continue
                        val prob = subj.confidenceMask[srcRow + sx]
                        val dstIdx = dstRow + dx
                        if (prob > combinedMatte[dstIdx]) {
                            combinedMatte[dstIdx] = prob
                        }
                    }
                }
            }
            buildCutoutBitmap(
                source = working,
                matte = combinedMatte,
                matteW = w,
                matteH = h,
                addStickerBorder = addStickerBorder,
                refinePass = false
            )
        }
    }
}
