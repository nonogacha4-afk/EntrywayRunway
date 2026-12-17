package com.entryway.runway.media

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.graphics.Bitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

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

internal data class EncodedSam2Embeddings(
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
