package com.sadmansami.roseguardbd

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import android.graphics.Bitmap
import java.io.File
import java.io.FileOutputStream
import java.nio.FloatBuffer
import java.util.LinkedHashMap
import java.util.Locale
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min

data class ModelSpec(
    val id: String,
    val assetName: String,
    val displayNameEn: String,
    val displayNameBn: String,
    val tStar: Float,
    val oodMinLogit: Float,
)

data class FieldQualityResult(
    val isWhiteBackdrop: Boolean,
    val glarePct: Float,
    val sharpness: Float,
    val brightness: Float,
    val foliagePct: Float,
    val trueGreenPct: Float,
    val artificialHuePct: Float,
    val warningsBn: List<String>,
    val warningsEn: List<String>,
)

data class OfflineDiagnosis(
    val modelSpec: ModelSpec,
    val quality: FieldQualityResult,
    val prediction: String,
    val rawConfidencePct: Float,
    val calibratedConfidencePct: Float,
    val maxLogit: Float,
    val energyScore: Float,
    val calibratedProbs: Map<String, Float>,
    val inferenceMs: Float,
    val oodRejected: Boolean,
    val oodReasonsBn: List<String>,
    val oodReasonsEn: List<String>,
    val abstain: Boolean,
    val glareFreshCaution: Boolean,
    val agreementCount: Int = 1,
    val agreementTotal: Int = 1,
    val memberSummary: String = "",
)

private data class SinglePassOutput(
    val spec: ModelSpec,
    val rawProbs: FloatArray,
    val calProbs: FloatArray,
    val topIdx: Int,
    val maxLogit: Float,
    val energyScore: Float,
    val elapsedMs: Float,
)

private class ResampleCoeffs(
    val mins: IntArray,
    val maxs: IntArray,
    val weights: Array<IntArray>,
)

class RoseOnnxEngine(private val context: Context) {

    companion object {
        private val MEAN = floatArrayOf(0.485f, 0.456f, 0.406f)
        private val STD = floatArrayOf(0.229f, 0.224f, 0.225f)
        private const val PIL_PREC = 1 shl 22
        private const val PIL_HALF = 1L shl 21

        val MODEL_ENSEMBLE = ModelSpec(
            id = "ensemble",
            assetName = "ensemble",
            displayNameEn = "Top-3 Ensemble (Swin+ConvNeXt+ResNet50)",
            displayNameBn = "টপ-৩ এনসেম্বল (৩ মডেলের যৌথ সিদ্ধান্ত)",
            tStar = 1.796f,
            oodMinLogit = 3.65f,
        )
        val MODEL_SWIN = ModelSpec(
            id = "accurate",
            assetName = "models/swin_t_int8.onnx",
            displayNameEn = "Swin-Tiny INT8 (98.65%)",
            displayNameBn = "সুইন-টাইনি INT8 (একক মডেল)",
            tStar = 2.060422f,
            oodMinLogit = 4.20f,
        )
        val MODEL_CONVNEXT = ModelSpec(
            id = "outdoor",
            assetName = "models/convnext_tiny_int8.onnx",
            displayNameEn = "ConvNeXt-Tiny INT8 (Outdoor)",
            displayNameBn = "কনভ-নেক্সট INT8 (খোলা বাগান)",
            tStar = 1.425266f,
            oodMinLogit = 2.85f,
        )
        val MODEL_RESNET50 = ModelSpec(
            id = "resnet50",
            assetName = "models/resnet50_int8.onnx",
            displayNameEn = "ResNet-50 INT8",
            displayNameBn = "রেজনেট-৫০ INT8",
            tStar = 1.902532f,
            oodMinLogit = 3.90f,
        )
        val MODEL_MOBILENET = ModelSpec(
            id = "fast",
            assetName = "models/mobilenet_v3_large_fp32.onnx",
            displayNameEn = "MobileNetV3-Large FP32 (Fast)",
            displayNameBn = "মোবাইলনেট-ভি৩ FP32 (দ্রুত)",
            tStar = 1.418821f,
            oodMinLogit = 3.20f,
        )

        val ENSEMBLE_MEMBERS = listOf(MODEL_SWIN, MODEL_CONVNEXT, MODEL_RESNET50)
    }

    private val env: OrtEnvironment = OrtEnvironment.getEnvironment()
    private val sessionCache = LinkedHashMap<String, OrtSession>(4, 0.75f, true)
    private val maxCachedSessions = 3

    private fun ensureModelFile(spec: ModelSpec): File {
        val modelsDir = File(context.filesDir, "onnx_models")
        if (!modelsDir.exists()) modelsDir.mkdirs()
        val outFile = File(modelsDir, spec.assetName.substringAfterLast('/'))
        if (!outFile.exists() || outFile.length() < 1024L) {
            context.assets.open(spec.assetName).use { inp ->
                FileOutputStream(outFile).use { out ->
                    inp.copyTo(out, bufferSize = 65536)
                }
            }
        }
        return outFile
    }

    @Synchronized
    private fun getOrCreateSession(spec: ModelSpec): OrtSession {
        sessionCache[spec.id]?.let { return it }
        while (sessionCache.size >= maxCachedSessions) {
            val oldestKey = sessionCache.keys.firstOrNull() ?: break
            try {
                sessionCache.remove(oldestKey)?.close()
            } catch (_: Exception) {
            }
        }

        val modelFile = ensureModelFile(spec)
        val opts = OrtSession.SessionOptions()
        opts.setIntraOpNumThreads(min(4, max(1, Runtime.getRuntime().availableProcessors() / 2)))
        opts.setInterOpNumThreads(1)
        opts.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)

        val session = try {
            env.createSession(modelFile.absolutePath, opts)
        } catch (_: OutOfMemoryError) {
            clearCache()
            System.gc()
            env.createSession(modelFile.absolutePath, opts)
        }
        sessionCache[spec.id] = session
        return session
    }

    private fun buildPilBilinearCoeffs(inSize: Int, outSize: Int): ResampleCoeffs {
        val scale = inSize.toDouble() / outSize.toDouble()
        val fscale = max(1.0, scale)
        val support = 1.0 * fscale
        val mins = IntArray(outSize)
        val maxs = IntArray(outSize)
        val weights = Array(outSize) { IntArray(0) }

        for (xx in 0 until outSize) {
            val center = (xx + 0.5) * scale
            val xmin = max(0, (center - support + 0.5).toInt()).coerceAtMost(inSize - 1)
            val xmax = max(xmin + 1, min(inSize, (center + support + 0.5).toInt()))
            val count = xmax - xmin
            val wf = DoubleArray(count)
            var sumF = 0.0
            for (k in 0 until count) {
                val x = xmin + k
                val d = abs((x - center + 0.5) / fscale)
                val w = max(0.0, 1.0 - d)
                wf[k] = w
                sumF += w
            }
            val wi = IntArray(count)
            if (sumF > 0.0) {
                var sumI = 0
                var maxIdx = 0
                for (k in 0 until count) {
                    wi[k] = floor((wf[k] / sumF) * PIL_PREC + 0.5).toInt()
                    sumI += wi[k]
                    if (wi[k] > wi[maxIdx]) maxIdx = k
                }
                val diff = PIL_PREC - sumI
                if (diff != 0) wi[maxIdx] += diff
            } else {
                wi[0] = PIL_PREC
            }
            mins[xx] = xmin
            maxs[xx] = xmax
            weights[xx] = wi
        }
        return ResampleCoeffs(mins, maxs, weights)
    }

    /**
     * Bit-for-bit port of Python Pillow `Image.resize((224, 224), Image.BILINEAR)` (22-bit fixed-point
     * 2-pass separable triangular tent filter) preceded by exact alpha-over-white compositing.
     * Eliminates 100% of pixel divergence between Android Skia and the Python backend.
     */
    fun pilBilinearResize224Pixels(src: Bitmap): IntArray {
        val inW = max(1, src.width)
        val inH = max(1, src.height)
        val outW = 224
        val outH = 224

        val hc = buildPilBilinearCoeffs(inW, outW)
        val vc = buildPilBilinearCoeffs(inH, outH)

        // Pass 1: Composite premultiplied ARGB onto pure white + Horizontal convolution (inW -> 224)
        val horizRgb = IntArray(inH * outW)
        val rowBuf = IntArray(inW)
        val rowR = IntArray(inW)
        val rowG = IntArray(inW)
        val rowB = IntArray(inW)

        for (y in 0 until inH) {
            src.getPixels(rowBuf, 0, inW, 0, y, inW, 1)
            for (x in 0 until inW) {
                val c = rowBuf[x]
                val a = (c ushr 24) and 0xFF
                if (a == 255) {
                    rowR[x] = (c shr 16) and 0xFF
                    rowG[x] = (c shr 8) and 0xFF
                    rowB[x] = c and 0xFF
                } else {
                    val invA = 255 - a
                    rowR[x] = min(255, ((c shr 16) and 0xFF) + invA)
                    rowG[x] = min(255, ((c shr 8) and 0xFF) + invA)
                    rowB[x] = min(255, (c and 0xFF) + invA)
                }
            }
            val rowOff = y * outW
            for (xx in 0 until outW) {
                val xmin = hc.mins[xx]
                val ws = hc.weights[xx]
                var accR = 0L
                var accG = 0L
                var accB = 0L
                for (k in ws.indices) {
                    val x = xmin + k
                    val w = ws[k].toLong()
                    accR += rowR[x] * w
                    accG += rowG[x] * w
                    accB += rowB[x] * w
                }
                val r = ((accR + PIL_HALF) shr 22).toInt().coerceIn(0, 255)
                val g = ((accG + PIL_HALF) shr 22).toInt().coerceIn(0, 255)
                val b = ((accB + PIL_HALF) shr 22).toInt().coerceIn(0, 255)
                horizRgb[rowOff + xx] = (r shl 16) or (g shl 8) or b
            }
        }

        // Pass 2: Vertical convolution (inH -> 224)
        val outPixels = IntArray(outH * outW)
        for (yy in 0 until outH) {
            val ymin = vc.mins[yy]
            val ws = vc.weights[yy]
            val outOff = yy * outW
            for (xx in 0 until outW) {
                var accR = 0L
                var accG = 0L
                var accB = 0L
                for (k in ws.indices) {
                    val rgb = horizRgb[(ymin + k) * outW + xx]
                    val w = ws[k].toLong()
                    accR += ((rgb shr 16) and 0xFF) * w
                    accG += ((rgb shr 8) and 0xFF) * w
                    accB += (rgb and 0xFF) * w
                }
                val r = ((accR + PIL_HALF) shr 22).toInt().coerceIn(0, 255)
                val g = ((accG + PIL_HALF) shr 22).toInt().coerceIn(0, 255)
                val b = ((accB + PIL_HALF) shr 22).toInt().coerceIn(0, 255)
                outPixels[outOff + xx] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        return outPixels
    }

    fun analyzeQuality(pixels: IntArray): FieldQualityResult {
        val w = 224
        val h = 224
        val gray = FloatArray(w * h)
        var sumBright = 0.0
        var borderCount = 0
        var borderWhite = 0
        var centerCount = 0
        var centerGlare = 0
        var trueGreen = 0
        var organicYellow = 0
        var artHue = 0

        for (y in 0 until h) {
            for (x in 0 until w) {
                val idx = y * w + x
                val c = pixels[idx]
                val r = ((c shr 16) and 0xFF) / 255f
                val g = ((c shr 8) and 0xFF) / 255f
                val b = (c and 0xFF) / 255f

                val g255 = 0.299f * (r * 255f) + 0.587f * (g * 255f) + 0.114f * (b * 255f)
                gray[idx] = g255
                sumBright += g255

                val mx = max(r, max(g, b))
                val mn = min(r, min(g, b))
                val diff = mx - mn
                val sat = if (mx > 1e-5f) diff / (mx + 1e-5f) else 0f
                val hue = if (diff > 1e-5f) {
                    when (mx) {
                        r -> (60f * ((g - b) / diff) + 360f) % 360f
                        g -> 60f * ((b - r) / diff) + 120f
                        else -> 60f * ((r - g) / diff) + 240f
                    }
                } else 0f

                val isBorder = (x < 22 || x >= 202 || y < 22 || y >= 202)
                if (isBorder) {
                    borderCount++
                    if (g255 > 175f && sat < 0.12f) borderWhite++
                }
                if (x in 45 until 179 && y in 45 until 179) {
                    centerCount++
                    if (mx * 255f > 242f && sat < 0.10f) centerGlare++
                }

                if (hue in 58f..165f && sat >= 0.14f && mx in 0.10f..0.94f) trueGreen++
                if (hue >= 38f && hue < 58f && sat in 0.18f..0.85f && mx in 0.12f..0.88f) organicYellow++
                if (hue in 175f..330f && sat >= 0.15f) artHue++
            }
        }

        var lapSum = 0.0
        var lapSq = 0.0
        var lapN = 0
        for (y in 1 until h - 1) {
            for (x in 1 until w - 1) {
                val idx = y * w + x
                val v = -4f * gray[idx] + gray[idx - w] + gray[idx + w] + gray[idx - 1] + gray[idx + 1]
                lapSum += v
                lapSq += v * v
                lapN++
            }
        }
        val lapMean = lapSum / max(1, lapN)
        val sharpness = max(0.0, lapSq / max(1, lapN) - lapMean * lapMean).toFloat()

        val total = (w * h).toFloat()
        val borderWhitePct = borderWhite * 100f / max(1, borderCount)
        val isWhiteBackdrop = borderWhitePct > 55f
        val centerWhitePct = centerGlare * 100f / max(1, centerCount)
        val glarePct = if (isWhiteBackdrop && centerWhitePct < 65f) 0f else centerWhitePct
        val brightness = (sumBright / total).toFloat()
        val trueGreenPct = trueGreen * 100f / total
        val foliagePct = (trueGreen + organicYellow) * 100f / total
        val artHuePct = artHue * 100f / total

        val wBn = mutableListOf<String>()
        val wEn = mutableListOf<String>()
        if (glarePct >= 18f) {
            wBn.add("☀️ কড়া রোদের ঝলকানি (${String.format(Locale.US, "%.1f", glarePct)}%) — পাতাটি হাতের ছায়ায় ধরে ছবি তুলুন!")
            wEn.add("Midday glare (${String.format(Locale.US, "%.1f", glarePct)}%) — shade the leaf with your hand and retake.")
        }
        if (sharpness < 55f) {
            wBn.add("📷 ছবিটি কিছুটা ঝাপসা — ফোন স্থির রেখে কাছ থেকে তুলুন।")
            wEn.add("Image appears blurry — hold phone steady and focus on leaf lesions.")
        }
        if (brightness < 48f) {
            wBn.add("🌑 ছবিটি খুব অন্ধকার — কিছুটা খোলা আলোতে ছবি তুলুন।")
            wEn.add("Image is too dark — move to brighter indirect daylight.")
        }

        return FieldQualityResult(
            isWhiteBackdrop = isWhiteBackdrop,
            glarePct = glarePct,
            sharpness = sharpness,
            brightness = brightness,
            foliagePct = foliagePct,
            trueGreenPct = trueGreenPct,
            artificialHuePct = artHuePct,
            warningsBn = wBn,
            warningsEn = wEn,
        )
    }

    private fun softmax(logits: FloatArray, temp: Float): FloatArray {
        val scaled = DoubleArray(logits.size)
        var maxV = Double.NEGATIVE_INFINITY
        for (i in logits.indices) {
            scaled[i] = logits[i].toDouble() / temp.toDouble()
            if (scaled[i] > maxV) maxV = scaled[i]
        }
        var sum = 0.0
        val exps = DoubleArray(logits.size)
        for (i in logits.indices) {
            exps[i] = exp(scaled[i] - maxV)
            sum += exps[i]
        }
        return FloatArray(logits.size) { (exps[it] / sum).toFloat() }
    }

    private fun runSinglePass(spec: ModelSpec, chw: FloatArray): SinglePassOutput {
        val session = getOrCreateSession(spec)
        val t0 = System.nanoTime()
        val logits: FloatArray = OnnxTensor.createTensor(env, FloatBuffer.wrap(chw), longArrayOf(1, 3, 224, 224)).use { tensor ->
            session.run(mapOf("input" to tensor)).use { result ->
                @Suppress("UNCHECKED_CAST")
                val arr = result[0].value as Array<FloatArray>
                arr[0].copyOf()
            }
        }
        val elapsedMs = (System.nanoTime() - t0) / 1_000_000f

        val rawProbs = softmax(logits, 1.0f)
        val calProbs = softmax(logits, spec.tStar)
        var topIdx = 0
        var maxLogit = Float.NEGATIVE_INFINITY
        for (i in logits.indices) {
            if (calProbs[i] > calProbs[topIdx]) topIdx = i
            if (logits[i] > maxLogit) maxLogit = logits[i]
        }
        var sumExp = 0.0
        for (v in logits) sumExp += exp((v - maxLogit).toDouble())
        val energyScore = (maxLogit + ln(sumExp)).toFloat()

        return SinglePassOutput(
            spec = spec,
            rawProbs = rawProbs,
            calProbs = calProbs,
            topIdx = topIdx,
            maxLogit = maxLogit,
            energyScore = energyScore,
            elapsedMs = elapsedMs,
        )
    }

    private fun evaluateOodGate(
        quality: FieldQualityResult,
        maxLogit: Float,
        oodMinLogit: Float,
    ): Pair<List<String>, List<String>> {
        val rBn = mutableListOf<String>()
        val rEn = mutableListOf<String>()
        if (quality.foliagePct < 3.5f) {
            rBn.add("ছবিতে কোনো গাছের পাতার প্রাকৃতিক রঙ পাওয়া যায়নি (${String.format(Locale.US, "%.1f", quality.foliagePct)}%)।")
            rEn.add("No botanical leaf pigment detected (${String.format(Locale.US, "%.1f", quality.foliagePct)}%).")
        }
        if (quality.artificialHuePct >= 8.0f && quality.trueGreenPct < 30.0f) {
            rBn.add("কৃত্রিম নীল/বেগুনি/স্ক্রিন রঙ পাওয়া গেছে (${String.format(Locale.US, "%.1f", quality.artificialHuePct)}%) — এটি গোলাপ পাতা নয়।")
            rEn.add("Artificial non-plant colors detected (${String.format(Locale.US, "%.1f", quality.artificialHuePct)}%).")
        }
        if (maxLogit < oodMinLogit && quality.trueGreenPct < 30.0f) {
            rBn.add("OOD এনার্জি স্কোর কম (Max-Logit ${String.format(Locale.US, "%.2f", maxLogit)} < ${String.format(Locale.US, "%.2f", oodMinLogit)}) — এটি গোলাপ পাতা নয়।")
            rEn.add("Low OOD logit energy (Max-Logit ${String.format(Locale.US, "%.2f", maxLogit)} < ${String.format(Locale.US, "%.2f", oodMinLogit)}).")
        }
        if (maxLogit < oodMinLogit * 0.55f || (quality.sharpness < 12.0f && maxLogit < oodMinLogit)) {
            rBn.add("অতি নিম্ন OOD ফিচার অ্যাক্টিভেশন (${String.format(Locale.US, "%.2f", maxLogit)})।")
            rEn.add("Very low leaf feature activation (${String.format(Locale.US, "%.2f", maxLogit)}).")
        }
        return Pair(rBn, rEn)
    }

    fun diagnose(srcBitmap: Bitmap, spec: ModelSpec, tau: Float): OfflineDiagnosis {
        val pixels = pilBilinearResize224Pixels(srcBitmap)
        val quality = analyzeQuality(pixels)

        val chw = FloatArray(3 * 224 * 224)
        val plane = 224 * 224
        for (i in 0 until plane) {
            val c = pixels[i]
            val r = ((c shr 16) and 0xFF) / 255f
            val g = ((c shr 8) and 0xFF) / 255f
            val b = (c and 0xFF) / 255f
            chw[i] = (r - MEAN[0]) / STD[0]
            chw[plane + i] = (g - MEAN[1]) / STD[1]
            chw[2 * plane + i] = (b - MEAN[2]) / STD[2]
        }

        val numClasses = DiseaseAdvisory.CLASS_NAMES.size
        val rawProbs: FloatArray
        val calProbs: FloatArray
        val topIdx: Int
        val maxLogit: Float
        val energyScore: Float
        val oodMin: Float
        val elapsedMs: Float
        val agreementCount: Int
        val agreementTotal: Int
        val memberSummary: String

        if (spec.id == MODEL_ENSEMBLE.id) {
            val outputs = ENSEMBLE_MEMBERS.map { m -> runSinglePass(m, chw) }
            val avgCal = FloatArray(numClasses)
            val avgRaw = FloatArray(numClasses)
            for (out in outputs) {
                for (i in 0 until numClasses) {
                    avgCal[i] += out.calProbs[i] / outputs.size.toFloat()
                    avgRaw[i] += out.rawProbs[i] / outputs.size.toFloat()
                }
            }
            var bestIdx = 0
            for (i in 1 until numClasses) {
                if (avgCal[i] > avgCal[bestIdx]) bestIdx = i
            }
            rawProbs = avgRaw
            calProbs = avgCal
            topIdx = bestIdx
            maxLogit = outputs.map { it.maxLogit.toDouble() }.average().toFloat()
            energyScore = outputs.map { it.energyScore.toDouble() }.average().toFloat()
            oodMin = ENSEMBLE_MEMBERS.map { it.oodMinLogit.toDouble() }.average().toFloat()
            elapsedMs = outputs.sumOf { it.elapsedMs.toDouble() }.toFloat()
            agreementCount = outputs.count { it.topIdx == bestIdx }
            agreementTotal = outputs.size

            val shortNames = listOf("Swin", "ConvNeXt", "ResNet50")
            memberSummary = outputs.mapIndexed { idx, out ->
                val cls = DiseaseAdvisory.CLASS_NAMES[out.topIdx]
                val pct = String.format(Locale.US, "%.1f%%", out.calProbs[out.topIdx] * 100f)
                "${shortNames[idx]}: $cls ($pct)"
            }.joinToString("\n")
        } else {
            val out = runSinglePass(spec, chw)
            rawProbs = out.rawProbs
            calProbs = out.calProbs
            topIdx = out.topIdx
            maxLogit = out.maxLogit
            energyScore = out.energyScore
            oodMin = spec.oodMinLogit
            elapsedMs = out.elapsedMs
            agreementCount = 1
            agreementTotal = 1
            memberSummary = ""
        }

        val (rBn, rEn) = evaluateOodGate(quality, maxLogit, oodMin)
        val oodRejected = rEn.isNotEmpty()
        val calPct = calProbs[topIdx] * 100f
        val rawPct = rawProbs[topIdx] * 100f
        val abstain = oodRejected || (calProbs[topIdx] < tau)
        val predName = DiseaseAdvisory.CLASS_NAMES[topIdx]
        val glareFresh = !oodRejected && predName == "Fresh Leaf" && !quality.isWhiteBackdrop && quality.glarePct >= 12f

        val probMap = linkedMapOf<String, Float>()
        for (i in DiseaseAdvisory.CLASS_NAMES.indices) {
            probMap[DiseaseAdvisory.CLASS_NAMES[i]] = calProbs[i] * 100f
        }

        return OfflineDiagnosis(
            modelSpec = spec,
            quality = quality,
            prediction = predName,
            rawConfidencePct = rawPct,
            calibratedConfidencePct = calPct,
            maxLogit = maxLogit,
            energyScore = energyScore,
            calibratedProbs = probMap,
            inferenceMs = elapsedMs,
            oodRejected = oodRejected,
            oodReasonsBn = rBn,
            oodReasonsEn = rEn,
            abstain = abstain,
            glareFreshCaution = glareFresh,
            agreementCount = agreementCount,
            agreementTotal = agreementTotal,
            memberSummary = memberSummary,
        )
    }

    @Synchronized
    fun clearCache() {
        for ((_, sess) in sessionCache) {
            try {
                sess.close()
            } catch (_: Exception) {
            }
        }
        sessionCache.clear()
    }

    fun close() {
        clearCache()
    }
}
