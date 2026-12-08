package com.sadmansami.roseguardbd

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

class MainActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private lateinit var engine: RoseOnnxEngine
    private lateinit var diary: NurseryDiaryStore
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    private var isBangla = true
    private var selectedSpec: ModelSpec = RoseOnnxEngine.MODEL_ENSEMBLE
    private var currentTau = 0.75f
    private var runCounter = 0
    private var originalBitmap: Bitmap? = null
    private var activeBitmap: Bitmap? = null
    private var isCropped = false
    private var lastDiagnosis: OfflineDiagnosis? = null
    private var pendingCameraFile: File? = null

    // UI Views
    private lateinit var tvBrandTitle: TextView
    private lateinit var tvBrandSub: TextView
    private lateinit var btnLangToggle: MaterialButton
    private lateinit var tvOfflineBadge: TextView
    private lateinit var tvStep1: TextView
    private lateinit var ivLeafPreview: ImageView
    private lateinit var layoutCropper: LinearLayout
    private lateinit var cropOverlay: CropOverlayView
    private lateinit var seekCropSize: SeekBar
    private lateinit var tvCropPct: TextView
    private lateinit var layoutCropActions: LinearLayout
    private lateinit var btnOpenCrop: MaterialButton
    private lateinit var btnResetCrop: MaterialButton
    private lateinit var btnCamera: MaterialButton
    private lateinit var btnGallery: MaterialButton
    private lateinit var tvDemoLabel: TextView
    private lateinit var layoutDemoSamples: LinearLayout
    private lateinit var tvModelLabel: TextView
    private lateinit var btnModelEnsemble: MaterialButton
    private lateinit var btnModelSwin: MaterialButton
    private lateinit var btnModelConvNext: MaterialButton
    private lateinit var btnModelMobile: MaterialButton
    private lateinit var tvTauLabel: TextView
    private lateinit var tvTauValue: TextView
    private lateinit var seekTau: SeekBar
    private lateinit var progressAnalyze: ProgressBar

    private lateinit var cardResult: MaterialCardView
    private lateinit var tvQualitySummary: TextView
    private lateinit var tvQualityWarnings: TextView
    private lateinit var layoutResultHero: LinearLayout
    private lateinit var tvSafetyBadge: TextView
    private lateinit var tvDiseaseTitle: TextView
    private lateinit var tvDiseaseSub: TextView
    private lateinit var barConfidence: ProgressBar
    private lateinit var tvConfMetrics: TextView
    private lateinit var btnSpeakVoice: MaterialButton
    private lateinit var tvSpecialAlert: TextView
    private lateinit var layoutAdvisory: LinearLayout
    private lateinit var tvStepsHeader: TextView
    private lateinit var tvSpreadRisk: TextView
    private lateinit var tvStepsBody: TextView
    private lateinit var tvDaeBox: TextView
    private lateinit var etPlotName: EditText
    private lateinit var btnSaveDiary: MaterialButton
    private lateinit var btnCallDae: MaterialButton
    private lateinit var btnToggleProbs: MaterialButton
    private lateinit var tvAllProbs: TextView

    private lateinit var tvDiaryTitle: TextView
    private lateinit var tvOutbreakAlert: TextView
    private lateinit var tvDiaryBody: TextView

    private val cameraLauncher = registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success) {
            pendingCameraFile?.let { file ->
                val bmp = decodeCorrectlyOriented(file)
                if (bmp != null) setNewLeafBitmap(bmp, isCropResult = false)
            }
        }
    }

    private val permissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) launchCameraInternal()
        else Toast.makeText(this, "Camera permission required", Toast.LENGTH_SHORT).show()
    }

    private val galleryLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            val bmp = decodeFromUri(uri)
            if (bmp != null) setNewLeafBitmap(bmp, isCropResult = false)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        engine = RoseOnnxEngine(applicationContext)
        diary = NurseryDiaryStore(applicationContext)
        tts = TextToSpeech(this, this)

        bindViews()
        setupListeners()
        populateDemoSamples()
        updateModelButtonsUI()
        applyLanguageUI()
        renderDiary()
    }

    private fun bindViews() {
        tvBrandTitle = findViewById(R.id.tvBrandTitle)
        tvBrandSub = findViewById(R.id.tvBrandSub)
        btnLangToggle = findViewById(R.id.btnLangToggle)
        tvOfflineBadge = findViewById(R.id.tvOfflineBadge)
        tvStep1 = findViewById(R.id.tvStep1)
        ivLeafPreview = findViewById(R.id.ivLeafPreview)
        layoutCropper = findViewById(R.id.layoutCropper)
        cropOverlay = findViewById(R.id.cropOverlay)
        seekCropSize = findViewById(R.id.seekCropSize)
        tvCropPct = findViewById(R.id.tvCropPct)
        layoutCropActions = findViewById(R.id.layoutCropActions)
        btnOpenCrop = findViewById(R.id.btnOpenCrop)
        btnResetCrop = findViewById(R.id.btnResetCrop)
        btnCamera = findViewById(R.id.btnCamera)
        btnGallery = findViewById(R.id.btnGallery)
        tvDemoLabel = findViewById(R.id.tvDemoLabel)
        layoutDemoSamples = findViewById(R.id.layoutDemoSamples)
        tvModelLabel = findViewById(R.id.tvModelLabel)
        btnModelEnsemble = findViewById(R.id.btnModelEnsemble)
        btnModelSwin = findViewById(R.id.btnModelSwin)
        btnModelConvNext = findViewById(R.id.btnModelConvNext)
        btnModelMobile = findViewById(R.id.btnModelMobile)
        tvTauLabel = findViewById(R.id.tvTauLabel)
        tvTauValue = findViewById(R.id.tvTauValue)
        seekTau = findViewById(R.id.seekTau)
        progressAnalyze = findViewById(R.id.progressAnalyze)

        cardResult = findViewById(R.id.cardResult)
        tvQualitySummary = findViewById(R.id.tvQualitySummary)
        tvQualityWarnings = findViewById(R.id.tvQualityWarnings)
        layoutResultHero = findViewById(R.id.layoutResultHero)
        tvSafetyBadge = findViewById(R.id.tvSafetyBadge)
        tvDiseaseTitle = findViewById(R.id.tvDiseaseTitle)
        tvDiseaseSub = findViewById(R.id.tvDiseaseSub)
        barConfidence = findViewById(R.id.barConfidence)
        tvConfMetrics = findViewById(R.id.tvConfMetrics)
        btnSpeakVoice = findViewById(R.id.btnSpeakVoice)
        tvSpecialAlert = findViewById(R.id.tvSpecialAlert)
        layoutAdvisory = findViewById(R.id.layoutAdvisory)
        tvStepsHeader = findViewById(R.id.tvStepsHeader)
        tvSpreadRisk = findViewById(R.id.tvSpreadRisk)
        tvStepsBody = findViewById(R.id.tvStepsBody)
        tvDaeBox = findViewById(R.id.tvDaeBox)
        etPlotName = findViewById(R.id.etPlotName)
        btnSaveDiary = findViewById(R.id.btnSaveDiary)
        btnCallDae = findViewById(R.id.btnCallDae)
        btnToggleProbs = findViewById(R.id.btnToggleProbs)
        tvAllProbs = findViewById(R.id.tvAllProbs)

        tvDiaryTitle = findViewById(R.id.tvDiaryTitle)
        tvOutbreakAlert = findViewById(R.id.tvOutbreakAlert)
        tvDiaryBody = findViewById(R.id.tvDiaryBody)
    }

    private fun setupListeners() {
        btnLangToggle.setOnClickListener {
            isBangla = !isBangla
            applyLanguageUI()
            lastDiagnosis?.let { renderDiagnosis(it) }
            renderDiary()
        }

        val dialAction = View.OnClickListener {
            startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:16123")))
        }
        findViewById<MaterialButton>(R.id.btnTopHotline).setOnClickListener(dialAction)
        btnCallDae.setOnClickListener(dialAction)

        btnCamera.setOnClickListener {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                launchCameraInternal()
            } else {
                permissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }
        btnGallery.setOnClickListener { galleryLauncher.launch("image/*") }

        btnOpenCrop.setOnClickListener {
            val bmp = originalBitmap ?: activeBitmap ?: return@setOnClickListener
            ivLeafPreview.visibility = View.GONE
            layoutCropActions.visibility = View.GONE
            layoutCropper.visibility = View.VISIBLE
            cropOverlay.setBitmap(bmp)
            seekCropSize.progress = 43 // 25 + 43 = 68%
            tvCropPct.text = "68%"
        }

        cropOverlay.onSizePercentChanged = { pct ->
            seekCropSize.progress = (pct - 25).coerceIn(0, 75)
            tvCropPct.text = "$pct%"
        }

        seekCropSize.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                val pct = 25 + progress
                tvCropPct.text = "$pct%"
                if (fromUser) cropOverlay.setCropSizePercent(pct)
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })

        findViewById<MaterialButton>(R.id.btnApplyCrop).setOnClickListener {
            val cropped = cropOverlay.extractCroppedBitmap()
            layoutCropper.visibility = View.GONE
            if (cropped != null) setNewLeafBitmap(cropped, isCropResult = true)
        }

        findViewById<MaterialButton>(R.id.btnCancelCrop).setOnClickListener {
            layoutCropper.visibility = View.GONE
            ivLeafPreview.visibility = View.VISIBLE
            layoutCropActions.visibility = View.VISIBLE
        }

        btnResetCrop.setOnClickListener {
            originalBitmap?.let { setNewLeafBitmap(it, isCropResult = false) }
        }

        btnModelEnsemble.setOnClickListener { switchModel(RoseOnnxEngine.MODEL_ENSEMBLE) }
        btnModelSwin.setOnClickListener { switchModel(RoseOnnxEngine.MODEL_SWIN) }
        btnModelConvNext.setOnClickListener { switchModel(RoseOnnxEngine.MODEL_CONVNEXT) }
        btnModelMobile.setOnClickListener { switchModel(RoseOnnxEngine.MODEL_MOBILENET) }

        seekTau.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                currentTau = p / 100f
                tvTauValue.text = "${String.format(Locale.US, "%.2f", currentTau)} ($p%)"
                lastDiagnosis?.let { d ->
                    val updated = d.copy(abstain = d.oodRejected || (d.calibratedConfidencePct / 100f) < currentTau)
                    lastDiagnosis = updated
                    renderDiagnosis(updated)
                }
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })

        btnSpeakVoice.setOnClickListener { speakCurrentDiagnosis() }

        btnSaveDiary.setOnClickListener {
            val d = lastDiagnosis ?: return@setOnClickListener
            val adv = DiseaseAdvisory.MAP[d.prediction] ?: return@setOnClickListener
            val plot = etPlotName.text.toString().trim().ifEmpty {
                if (isBangla) "বিরুলিয়া বেড-১" else "Birulia Bed-1"
            }
            diary.add(plot, adv.nameEn, adv.nameBn, d.calibratedConfidencePct)
            renderDiary()
            Toast.makeText(this, if (isBangla) "ডায়েরিতে সংরক্ষিত হয়েছে!" else "Saved to field diary!", Toast.LENGTH_SHORT).show()
        }

        findViewById<MaterialButton>(R.id.btnClearDiary).setOnClickListener {
            diary.clear()
            renderDiary()
        }

        btnToggleProbs.setOnClickListener {
            tvAllProbs.visibility = if (tvAllProbs.visibility == View.VISIBLE) View.GONE else View.VISIBLE
        }
    }

    private fun launchCameraInternal() {
        val f = File(cacheDir, "rose_capture_${System.currentTimeMillis()}.jpg")
        pendingCameraFile = f
        val uri = FileProvider.getUriForFile(this, "${packageName}.fileprovider", f)
        cameraLauncher.launch(uri)
    }

    private fun decodeCorrectlyOriented(file: File): Bitmap? {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, opts)
        opts.inSampleSize = computeSampleSize(opts.outWidth, opts.outHeight, 1024)
        opts.inJustDecodeBounds = false
        val raw = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return null
        val exif = ExifInterface(file.absolutePath)
        val rot = when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        return if (rot != 0f) {
            val m = Matrix().apply { postRotate(rot) }
            Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true)
        } else raw
    }

    private fun decodeFromUri(uri: Uri): Bitmap? {
        return try {
            val tmp = File(cacheDir, "gallery_tmp.jpg")
            contentResolver.openInputStream(uri)?.use { inp -> tmp.outputStream().use { inp.copyTo(it) } }
            decodeCorrectlyOriented(tmp)
        } catch (_: Exception) {
            null
        }
    }

    private fun computeSampleSize(w: Int, h: Int, maxDim: Int): Int {
        var s = 1
        while (w / s > maxDim * 2 || h / s > maxDim * 2) s *= 2
        return s
    }

    private fun populateDemoSamples() {
        val demos = listOf(
            "samples/lab_black_spot.jpg" to "কালো দাগ",
            "samples/lab_downy_mildew.jpg" to "ডাউনি",
            "samples/lab_fresh_leaf.jpg" to "সুস্থ পাতা",
            "samples/lab_insect_hole.jpg" to "পোকার ছিদ্র",
            "samples/lab_rose_rust.jpg" to "রোজ রাস্ট",
            "samples/field_birulia_downy.jpg" to "☀️ বিরুলিয়া",
        )
        layoutDemoSamples.removeAllViews()
        for ((assetPath, label) in demos) {
            try {
                val bmp = assets.open(assetPath).use { BitmapFactory.decodeStream(it) } ?: continue
                val box = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER_HORIZONTAL
                    setPadding(8, 6, 8, 6)
                    setBackgroundColor(ContextCompat.getColor(this@MainActivity, R.color.surface_soft))
                    val lp = LinearLayout.LayoutParams(
                        (82 * resources.displayMetrics.density).toInt(),
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    )
                    lp.marginEnd = (8 * resources.displayMetrics.density).toInt()
                    layoutParams = lp
                    setOnClickListener { setNewLeafBitmap(bmp, isCropResult = false) }
                }
                val iv = ImageView(this).apply {
                    setImageBitmap(bmp)
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        (56 * resources.displayMetrics.density).toInt()
                    )
                }
                val tv = TextView(this).apply {
                    text = label
                    textSize = 11f
                    gravity = Gravity.CENTER
                    setTextColor(ContextCompat.getColor(this@MainActivity, R.color.text_primary))
                }
                box.addView(iv)
                box.addView(tv)
                layoutDemoSamples.addView(box)
            } catch (_: Exception) {
            }
        }
    }

    private fun switchModel(spec: ModelSpec) {
        selectedSpec = spec
        updateModelButtonsUI()
        activeBitmap?.let { runOfflineDiagnosis(it) }
    }

    private fun updateModelButtonsUI() {
        val em = ContextCompat.getColor(this, R.color.emerald)
        val white = ContextCompat.getColor(this, android.R.color.white)
        val emDark = ContextCompat.getColor(this, R.color.emerald_dark)
        val soft = ContextCompat.getColor(this, R.color.surface_soft)

        fun styleBtn(btn: MaterialButton, active: Boolean) {
            btn.setBackgroundColor(if (active) em else soft)
            btn.setTextColor(if (active) white else emDark)
        }
        styleBtn(btnModelEnsemble, selectedSpec.id == RoseOnnxEngine.MODEL_ENSEMBLE.id)
        styleBtn(btnModelSwin, selectedSpec.id == RoseOnnxEngine.MODEL_SWIN.id)
        styleBtn(btnModelConvNext, selectedSpec.id == RoseOnnxEngine.MODEL_CONVNEXT.id)
        styleBtn(btnModelMobile, selectedSpec.id == RoseOnnxEngine.MODEL_MOBILENET.id)
    }

    private fun setNewLeafBitmap(bmp: Bitmap, isCropResult: Boolean) {
        if (!isCropResult) {
            originalBitmap = bmp
            isCropped = false
        } else {
            isCropped = true
        }
        activeBitmap = bmp
        layoutCropper.visibility = View.GONE
        ivLeafPreview.setImageBitmap(bmp)
        ivLeafPreview.visibility = View.VISIBLE
        layoutCropActions.visibility = View.VISIBLE
        btnResetCrop.visibility = if (isCropped) View.VISIBLE else View.GONE
        runOfflineDiagnosis(bmp)
    }

    private fun runOfflineDiagnosis(bmp: Bitmap) {
        val myRun = ++runCounter
        val spec = selectedSpec
        progressAnalyze.visibility = View.VISIBLE
        scope.launch {
            val result = withContext(Dispatchers.Default) {
                engine.diagnose(bmp, spec, currentTau)
            }
            if (myRun != runCounter) return@launch
            progressAnalyze.visibility = View.GONE
            lastDiagnosis = result
            renderDiagnosis(result)
        }
    }

    private fun renderDiagnosis(d: OfflineDiagnosis) {
        cardResult.visibility = View.VISIBLE
        val q = d.quality
        val fps = if (d.inferenceMs > 0f) 1000f / d.inferenceMs else 0f

        tvQualitySummary.text = if (isBangla) {
            "☀️ ঝলকানি: ${String.format("%.1f", q.glarePct)}%  •  📷 ফোকাস: ${q.sharpness.toInt()}  •  🌿 পাতা: ${String.format("%.1f", q.foliagePct)}%  •  ⚡ ${String.format("%.1f", d.inferenceMs)} ms (${String.format("%.1f", fps)} FPS)"
        } else {
            "☀️ Glare: ${String.format("%.1f", q.glarePct)}%  •  📷 Sharp: ${q.sharpness.toInt()}  •  🌿 Leaf: ${String.format("%.1f", q.foliagePct)}%  •  ⚡ ${String.format("%.1f", d.inferenceMs)} ms (${String.format("%.1f", fps)} FPS)"
        }

        val warns = if (isBangla) q.warningsBn else q.warningsEn
        if (warns.isNotEmpty()) {
            tvQualityWarnings.visibility = View.VISIBLE
            tvQualityWarnings.text = warns.joinToString("\n")
        } else {
            tvQualityWarnings.visibility = View.GONE
        }

        val adv = DiseaseAdvisory.MAP[d.prediction]!!
        barConfidence.progress = d.calibratedConfidencePct.toInt().coerceIn(0, 100)
        val agreeSuffix = if (d.agreementTotal > 1) {
            if (isBangla) " • ${d.agreementCount}/${d.agreementTotal} একমত" else " • ${d.agreementCount}/${d.agreementTotal} agree"
        } else ""
        val calLabel = if (d.agreementTotal > 1) "Per-model T*" else "T*=${String.format(Locale.US, "%.2f", d.modelSpec.tStar)}"
        val logitLabel = if (d.agreementTotal > 1) "Avg Max-Logit" else "Max-Logit"

        if (d.oodRejected) {
            layoutResultHero.setBackgroundColor(ContextCompat.getColor(this, R.color.danger_soft))
            tvSafetyBadge.text = if (isBangla) "🚫 এটি গোলাপ পাতার ছবি নয় (OOD ব্লক)" else "🚫 NOT A ROSE LEAF (OOD BLOCKED)"
            tvSafetyBadge.setTextColor(ContextCompat.getColor(this, R.color.danger))
            tvDiseaseTitle.text = if (isBangla) "এটি গোলাপ পাতার ছবি নয়!" else "Not a Rose Leaf!"
            tvDiseaseSub.text = "$logitLabel: ${String.format(Locale.US, "%.2f", d.maxLogit)} (min ${String.format(Locale.US, "%.2f", d.modelSpec.oodMinLogit)}) • ${if (isBangla) d.modelSpec.displayNameBn else d.modelSpec.displayNameEn}"
            tvConfMetrics.text = "Closed-set Softmax (${d.prediction} ${String.format(Locale.US, "%.1f", d.calibratedConfidencePct)}%) suppressed by OOD Gate"
            tvSpecialAlert.visibility = View.VISIBLE
            tvSpecialAlert.setBackgroundColor(ContextCompat.getColor(this, R.color.danger_soft))
            tvSpecialAlert.setTextColor(ContextCompat.getColor(this, R.color.danger))
            tvSpecialAlert.text = (if (isBangla) d.oodReasonsBn else d.oodReasonsEn).joinToString(" ") +
                if (isBangla) " অনুগ্রহ করে ১টি আসল গোলাপ পাতার স্পষ্ট ছবি তুলুন।" else " Please capture a single real rose leaf."
            layoutAdvisory.visibility = View.GONE
        } else if (d.abstain) {
            layoutResultHero.setBackgroundColor(ContextCompat.getColor(this, R.color.amber_soft))
            tvSafetyBadge.text = if (isBangla) "⚠️ নিশ্চিত নই — আবার ছবি তুলুন বা ১৬১২৩-এ কল করুন" else "⚠️ UNCERTAIN (ABSTAIN) — Retake in shade"
            tvSafetyBadge.setTextColor(ContextCompat.getColor(this, R.color.amber))
            tvDiseaseTitle.text = if (isBangla) "নিশ্চিত হওয়া যায়নি — আবার তুলুন" else "Uncertain — Please Retake"
            tvDiseaseSub.text = "${if (isBangla) d.modelSpec.displayNameBn else d.modelSpec.displayNameEn}$agreeSuffix • τ=${String.format(Locale.US, "%.0f", currentTau * 100)}%"
            tvConfMetrics.text = "Raw: ${String.format(Locale.US, "%.1f", d.rawConfidencePct)}% → Calibrated ($calLabel): ${String.format(Locale.US, "%.2f", d.calibratedConfidencePct)}% • $logitLabel: ${String.format(Locale.US, "%.2f", d.maxLogit)}"
            tvSpecialAlert.visibility = View.VISIBLE
            tvSpecialAlert.setBackgroundColor(ContextCompat.getColor(this, R.color.amber_soft))
            tvSpecialAlert.setTextColor(ContextCompat.getColor(this, R.color.amber))
            tvSpecialAlert.text = if (isBangla) {
                "⚠️ ভুল রোগ বা ভুল 'সুস্থ' বলা ঠেকাতে কোনো রোগের নাম বা ওষুধ দেখানো হয়নি। 💡 টিপস: ছবিতে একাধিক পাতা বা হাত থাকলে উপরের '✂️ পাতা / দাগ ক্রপ করুন' বাটনে চাপ দিয়ে শুধু ১টি আক্রান্ত পাতা ক্রপ করুন!"
            } else {
                "⚠️ Disease label and treatment withheld (< τ) to prevent dangerous mistakes. 💡 Tip: If the photo shows multiple leaves or a hand/background, tap '✂️ Crop Leaf / Spot' above to crop onto 1 single leaf!"
            }
            layoutAdvisory.visibility = View.GONE
        } else {
            val isHealthy = d.prediction == "Fresh Leaf"
            layoutResultHero.setBackgroundColor(
                ContextCompat.getColor(this, if (isHealthy) R.color.safe_soft else R.color.rose_soft)
            )
            tvSafetyBadge.text = if (isBangla) "🟢 নিশ্চিত অফলাইন ডায়াগনোসিস" else "🟢 CONFIDENT OFFLINE DIAGNOSIS"
            tvSafetyBadge.setTextColor(ContextCompat.getColor(this, if (isHealthy) R.color.safe else R.color.rose))
            tvDiseaseTitle.text = if (isBangla) adv.nameBn else adv.nameEn
            tvDiseaseSub.text = "${if (isBangla) adv.pathogenBn else adv.pathogenEn} • ${if (isBangla) d.modelSpec.displayNameBn else d.modelSpec.displayNameEn}$agreeSuffix"
            tvConfMetrics.text = "Raw: ${String.format(Locale.US, "%.1f", d.rawConfidencePct)}% → Calibrated ($calLabel): ${String.format(Locale.US, "%.2f", d.calibratedConfidencePct)}% • $logitLabel: ${String.format(Locale.US, "%.2f", d.maxLogit)}"

            if (d.prediction == "Rose Mosaic") {
                tvSpecialAlert.visibility = View.VISIBLE
                tvSpecialAlert.setBackgroundColor(ContextCompat.getColor(this, R.color.danger_soft))
                tvSpecialAlert.setTextColor(ContextCompat.getColor(this, R.color.danger))
                tvSpecialAlert.text = if (isBangla) {
                    "🚫 টাকা বাঁচান — কোনো ছত্রাকনাশক স্প্রে করবেন না! রোজ মোজাইক ভাইরাস কোনো স্প্রে-তে সারে না।"
                } else {
                    "🚫 Save Your Money — Do NOT Spray Fungicides! Rose Mosaic is viral and cannot be cured by sprays."
                }
            } else if (d.glareFreshCaution) {
                tvSpecialAlert.visibility = View.VISIBLE
                tvSpecialAlert.setBackgroundColor(ContextCompat.getColor(this, R.color.amber_soft))
                tvSpecialAlert.setTextColor(ContextCompat.getColor(this, R.color.amber))
                tvSpecialAlert.text = if (isBangla) {
                    "☀️ কড়া রোদ সতর্কতা: রোদের ঝলকানিতে পাউডারি মিলডিউ সুস্থ পাতার মতো দেখাতে পারে — হাতের ছায়ায় আরেকবার যাচাই করুন।"
                } else {
                    "☀️ Midday Glare Caution: Faint Powdery Mildew can look like glare outdoors — verify in shade."
                }
            } else {
                tvSpecialAlert.visibility = View.GONE
            }

            layoutAdvisory.visibility = View.VISIBLE
            tvSpreadRisk.text = if (isBangla) adv.spreadRiskBn else adv.spreadRiskEn
            val steps = if (isBangla) adv.stepsBn else adv.stepsEn
            tvStepsBody.text = steps.mapIndexed { idx, s -> "${idx + 1}. $s" }.joinToString("\n\n")
            tvDaeBox.text = (if (isBangla) "🏛️ DAE পরামর্শ:\n${adv.daeBn}\n\n🛡️ ${adv.chemWarnBn}" else "🏛️ DAE Guidance:\n${adv.daeEn}\n\n🛡️ ${adv.chemWarnEn}")
        }

        // Populate member votes (if Top-3 Ensemble) + 7-class probabilities
        val sb = StringBuilder()
        if (d.memberSummary.isNotEmpty()) {
            sb.append(if (isBangla) "── ৩টি মডেলের আলাদা ভোট ──\n" else "── 3-Model Votes ──\n")
            sb.append(d.memberSummary).append("\n\n")
            sb.append(if (isBangla) "── যৌথ ক্যালিব্রেটেড প্রোবাবিলিটি ──\n" else "── Calibrated Ensemble Probs ──\n")
        }
        d.calibratedProbs.entries.sortedByDescending { it.value }.forEach { (cls, pct) ->
            sb.append(String.format(Locale.US, "%-16s : %5.1f%%\n", cls, pct))
        }
        tvAllProbs.text = sb.toString().trimEnd()
    }

    private fun speakCurrentDiagnosis() {
        val d = lastDiagnosis ?: return
        if (!ttsReady) {
            Toast.makeText(this, "Offline TTS engine initializing...", Toast.LENGTH_SHORT).show()
            return
        }
        val speech = when {
            d.oodRejected -> "সতর্কতা! এটি গোলাপ পাতার ছবি নয়। অনুগ্রহ করে একটি আসল গোলাপ পাতার ছবি তুলুন।"
            d.abstain -> "সতর্কতা! মডেলটি পুরোপুরি নিশ্চিত নয়। অনুগ্রহ করে পাতাটি হাতের ছায়ায় ধরে আবার স্পষ্ট ছবি তুলুন অথবা ১৬১২৩ কৃষি কল সেন্টারে কল করুন।"
            else -> DiseaseAdvisory.MAP[d.prediction]?.voiceBn ?: ""
        }
        tts?.speak(speech, TextToSpeech.QUEUE_FLUSH, null, "roseguard_tts")
    }

    private fun renderDiary() {
        val outbreak = diary.findOutbreakPlot()
        if (outbreak != null) {
            tvOutbreakAlert.visibility = View.VISIBLE
            tvOutbreakAlert.text = if (isBangla) {
                "🚨 বাগান ছড়িয়ে পড়ার সতর্কতা! \"${outbreak.first}\"-এ ${outbreak.second}টি ছত্রাকজনিত পাতা পাওয়া গেছে — আজই পুরো বেড পরীক্ষা করুন ও ১৬১২৩-এ পরামর্শ নিন!"
            } else {
                "🚨 Nursery Outbreak Alert: ${outbreak.second} contagious fungal leaves logged in \"${outbreak.first}\" — scout the entire bed today!"
            }
        } else {
            tvOutbreakAlert.visibility = View.GONE
        }

        val items = diary.getAll()
        if (items.isEmpty()) {
            tvDiaryBody.text = if (isBangla) "এখনো কোনো স্ক্যান সংরক্ষিত নেই। পরীক্ষার পর 'ডায়েরিতে সেভ' চাপুন।" else "No scans saved yet. Run a diagnosis and tap 'Save to Diary'."
        } else {
            tvDiaryBody.text = items.joinToString("\n") { e ->
                "• ${if (isBangla) e.diseaseBn else e.diseaseEn} (${String.format("%.1f", e.confidencePct)}%) — 📍 ${e.plot} (${e.timestamp})"
            }
        }
    }

    private fun applyLanguageUI() {
        btnLangToggle.text = if (isBangla) "EN" else "বাংলা"
        tvBrandTitle.text = if (isBangla) "গোলাপ-রক্ষক BD (অফলাইন)" else "RoseGuard BD (Offline)"
        tvBrandSub.text = if (isBangla) "১০০% অফলাইন ONNX AI • ইন্টারনেট ছাড়াই চলে" else "100% Offline Native ONNX AI • Airplane-Mode Ready"
        tvOfflineBadge.text = if (isBangla) {
            "● ১০০% অফলাইন ONNX Runtime 1.32 • সাভার, বিরুলিয়া ও যশোরের গোলাপ চাষিদের জন্য"
        } else {
            "● 100% Offline ONNX Runtime 1.32 ARM64 • Built for Bangladesh Rose Nurseries"
        }
        tvStep1.text = if (isBangla) "১. গোলাপ পাতার ছবি তুলুন (☀️ হাতের ছায়ায়)" else "1. Capture or Pick Rose Leaf (☀️ Shade from sun)"
        btnCamera.text = if (isBangla) "📷 ক্যামেরায় পাতার ছবি তুলুন" else "📷 Take Rose Leaf Photo"
        btnGallery.text = if (isBangla) "🖼️ গ্যালারি থেকে ছবি দিন" else "🖼️ Choose From Gallery"
        btnOpenCrop.text = if (isBangla) "✂️ পাতা / দাগ ক্রপ করুন" else "✂️ Crop Leaf / Spot"
        btnResetCrop.text = if (isBangla) "↩️ আসল" else "↩️ Reset"
        tvDemoLabel.text = if (isBangla) "🧪 অথবা অফলাইনে আসল ডেমো পাতা দিয়ে পরীক্ষা করুন:" else "🧪 Or test offline with built-in real leaves:"
        tvModelLabel.text = if (isBangla) "২. অফলাইন AI মডেল বেছে নিন:" else "2. Select Offline On-Device Model:"
        btnModelEnsemble.text = if (isBangla) "🏆 Top-3 (ডিফল্ট)" else "🏆 Top-3 (Default)"
        tvTauLabel.text = if (isBangla) "🛡️ সেফটি অ্যাবস্টেনশন গেট (τ)" else "🛡️ Safety Abstention Gate (τ)"
        btnSpeakVoice.text = if (isBangla) "🔊 বাংলায় শুনুন (অফলাইন ভয়েস)" else "🔊 Listen Aloud (Bangla Voice)"
        tvStepsHeader.text = if (isBangla) "✅ এখনই করণীয় (বিনা খরচে প্রাথমিক ব্যবস্থা):" else "✅ Immediate Non-Chemical Action Steps:"
        btnSaveDiary.text = if (isBangla) "📓 ডায়েরিতে সেভ" else "📓 Save to Diary"
        btnCallDae.text = if (isBangla) "📞 ১৬১২৩ কল" else "📞 Call 16123"
        tvDiaryTitle.text = if (isBangla) "📓 বাগানের অফলাইন ডায়েরি" else "📓 Offline Nursery Field Diary"
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val res = tts?.setLanguage(Locale("bn", "BD"))
            if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts?.setLanguage(Locale("bn", "IN"))
            }
            tts?.setSpeechRate(0.95f)
            ttsReady = true
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        engine.clearCache()
    }

    override fun onDestroy() {
        scope.cancel()
        tts?.stop()
        tts?.shutdown()
        engine.close()
        super.onDestroy()
    }
}
