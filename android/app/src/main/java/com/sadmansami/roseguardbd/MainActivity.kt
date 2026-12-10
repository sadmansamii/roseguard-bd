package com.sadmansami.roseguardbd

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ColorSpace
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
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

    private var isBangla = false // Clean English default; 1-tap toggle to concise Bangla!
    private var selectedSpec: ModelSpec = RoseOnnxEngine.MODEL_ENSEMBLE
    private var currentTau = 0.75f
    private var runCounter = 0
    private var originalBitmap: Bitmap? = null
    private var activeBitmap: Bitmap? = null
    private var isCropped = false
    private var lastDiagnosis: OfflineDiagnosis? = null
    private var pendingCameraFile: File? = null

    // UI Views
    private lateinit var mainScroll: ScrollView
    private lateinit var tvBrandTitle: TextView
    private lateinit var tvOfflinePill: TextView
    private lateinit var btnLangToggle: MaterialButton
    private lateinit var tvPageTitle: TextView
    private lateinit var tvPageSub: TextView

    private lateinit var ivLeafPreview: ImageView
    private lateinit var layoutCropper: LinearLayout
    private lateinit var tvCropHint: TextView
    private lateinit var tvCropSizeLbl: TextView
    private lateinit var cropOverlay: CropOverlayView
    private lateinit var seekCropSize: SeekBar
    private lateinit var tvCropPct: TextView
    private lateinit var btnApplyCrop: MaterialButton
    private lateinit var btnCancelCrop: MaterialButton
    private lateinit var layoutCropActions: LinearLayout
    private lateinit var btnOpenCrop: MaterialButton
    private lateinit var btnResetCrop: MaterialButton
    private lateinit var btnCamera: MaterialButton
    private lateinit var btnGallery: MaterialButton
    private lateinit var tvDemoLabel: TextView
    private lateinit var layoutDemoSamples: LinearLayout
    private lateinit var btnToggleSettings: MaterialButton
    private lateinit var layoutSettingsBody: LinearLayout
    private lateinit var btnModelEnsemble: MaterialButton
    private lateinit var btnModelSwin: MaterialButton
    private lateinit var btnModelConvNext: MaterialButton
    private lateinit var btnModelMobile: MaterialButton
    private lateinit var tvTauLabel: TextView
    private lateinit var tvTauValue: TextView
    private lateinit var seekTau: SeekBar
    private lateinit var progressAnalyze: ProgressBar

    private lateinit var cardResult: MaterialCardView
    private lateinit var tvQualityWarnings: TextView
    private lateinit var layoutResultHero: LinearLayout
    private lateinit var tvSafetyBadge: TextView
    private lateinit var tvQuickMeta: TextView
    private lateinit var tvDiseaseTitle: TextView
    private lateinit var tvDiseaseSub: TextView
    private lateinit var tvConfLabel: TextView
    private lateinit var tvConfPct: TextView
    private lateinit var barConfidence: ProgressBar
    private lateinit var btnSpeakVoice: MaterialButton
    private lateinit var tvSpecialAlert: TextView
    private lateinit var btnCropFromAbstain: MaterialButton
    private lateinit var layoutAdvisory: LinearLayout
    private lateinit var tvStepsHeader: TextView
    private lateinit var tvSpreadRisk: TextView
    private lateinit var tvStepsBody: TextView
    private lateinit var btnCallDae: MaterialButton
    private lateinit var btnSaveDiary: MaterialButton
    private lateinit var btnToggleProbs: MaterialButton
    private lateinit var tvAllProbs: TextView
    private lateinit var btnToggleQuality: MaterialButton
    private lateinit var layoutQualityBody: LinearLayout
    private lateinit var tvQualitySummary: TextView
    private lateinit var tvConfMetrics: TextView
    private lateinit var tvDaeBox: TextView

    private lateinit var btnToggleDiary: MaterialButton
    private lateinit var layoutDiaryBody: LinearLayout
    private lateinit var tvOutbreakAlert: TextView
    private lateinit var etPlotName: EditText
    private lateinit var btnClearDiary: MaterialButton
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
        updateModelButtonsUI()
        applyLanguageUI()
        renderDiary()
    }

    private fun bindViews() {
        mainScroll = findViewById(R.id.mainScroll)
        tvBrandTitle = findViewById(R.id.tvBrandTitle)
        tvOfflinePill = findViewById(R.id.tvOfflinePill)
        btnLangToggle = findViewById(R.id.btnLangToggle)
        tvPageTitle = findViewById(R.id.tvPageTitle)
        tvPageSub = findViewById(R.id.tvPageSub)

        ivLeafPreview = findViewById(R.id.ivLeafPreview)
        layoutCropper = findViewById(R.id.layoutCropper)
        tvCropHint = findViewById(R.id.tvCropHint)
        tvCropSizeLbl = findViewById(R.id.tvCropSizeLbl)
        cropOverlay = findViewById(R.id.cropOverlay)
        seekCropSize = findViewById(R.id.seekCropSize)
        tvCropPct = findViewById(R.id.tvCropPct)
        btnApplyCrop = findViewById(R.id.btnApplyCrop)
        btnCancelCrop = findViewById(R.id.btnCancelCrop)
        layoutCropActions = findViewById(R.id.layoutCropActions)
        btnOpenCrop = findViewById(R.id.btnOpenCrop)
        btnResetCrop = findViewById(R.id.btnResetCrop)
        btnCamera = findViewById(R.id.btnCamera)
        btnGallery = findViewById(R.id.btnGallery)
        tvDemoLabel = findViewById(R.id.tvDemoLabel)
        layoutDemoSamples = findViewById(R.id.layoutDemoSamples)
        btnToggleSettings = findViewById(R.id.btnToggleSettings)
        layoutSettingsBody = findViewById(R.id.layoutSettingsBody)
        btnModelEnsemble = findViewById(R.id.btnModelEnsemble)
        btnModelSwin = findViewById(R.id.btnModelSwin)
        btnModelConvNext = findViewById(R.id.btnModelConvNext)
        btnModelMobile = findViewById(R.id.btnModelMobile)
        tvTauLabel = findViewById(R.id.tvTauLabel)
        tvTauValue = findViewById(R.id.tvTauValue)
        seekTau = findViewById(R.id.seekTau)
        progressAnalyze = findViewById(R.id.progressAnalyze)

        cardResult = findViewById(R.id.cardResult)
        tvQualityWarnings = findViewById(R.id.tvQualityWarnings)
        layoutResultHero = findViewById(R.id.layoutResultHero)
        tvSafetyBadge = findViewById(R.id.tvSafetyBadge)
        tvQuickMeta = findViewById(R.id.tvQuickMeta)
        tvDiseaseTitle = findViewById(R.id.tvDiseaseTitle)
        tvDiseaseSub = findViewById(R.id.tvDiseaseSub)
        tvConfLabel = findViewById(R.id.tvConfLabel)
        tvConfPct = findViewById(R.id.tvConfPct)
        barConfidence = findViewById(R.id.barConfidence)
        btnSpeakVoice = findViewById(R.id.btnSpeakVoice)
        tvSpecialAlert = findViewById(R.id.tvSpecialAlert)
        btnCropFromAbstain = findViewById(R.id.btnCropFromAbstain)
        layoutAdvisory = findViewById(R.id.layoutAdvisory)
        tvStepsHeader = findViewById(R.id.tvStepsHeader)
        tvSpreadRisk = findViewById(R.id.tvSpreadRisk)
        tvStepsBody = findViewById(R.id.tvStepsBody)
        btnCallDae = findViewById(R.id.btnCallDae)
        btnSaveDiary = findViewById(R.id.btnSaveDiary)
        btnToggleProbs = findViewById(R.id.btnToggleProbs)
        tvAllProbs = findViewById(R.id.tvAllProbs)
        btnToggleQuality = findViewById(R.id.btnToggleQuality)
        layoutQualityBody = findViewById(R.id.layoutQualityBody)
        tvQualitySummary = findViewById(R.id.tvQualitySummary)
        tvConfMetrics = findViewById(R.id.tvConfMetrics)
        tvDaeBox = findViewById(R.id.tvDaeBox)

        btnToggleDiary = findViewById(R.id.btnToggleDiary)
        layoutDiaryBody = findViewById(R.id.layoutDiaryBody)
        tvOutbreakAlert = findViewById(R.id.tvOutbreakAlert)
        etPlotName = findViewById(R.id.etPlotName)
        btnClearDiary = findViewById(R.id.btnClearDiary)
        tvDiaryBody = findViewById(R.id.tvDiaryBody)
    }

    private fun openCropperUI() {
        val bmp = originalBitmap ?: activeBitmap ?: return
        ivLeafPreview.visibility = View.GONE
        layoutCropActions.visibility = View.GONE
        layoutCropper.visibility = View.VISIBLE
        cropOverlay.setBitmap(bmp)
        seekCropSize.progress = 43 // 25 + 43 = 68%
        tvCropPct.text = "68%"
        mainScroll.smoothScrollTo(0, 0)
    }

    private fun setupListeners() {
        btnLangToggle.setOnClickListener {
            isBangla = !isBangla
            applyLanguageUI()
            lastDiagnosis?.let { renderDiagnosis(it) }
            renderDiary()
        }

        btnCallDae.setOnClickListener {
            startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:16123")))
        }

        btnCamera.setOnClickListener {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                launchCameraInternal()
            } else {
                permissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }
        btnGallery.setOnClickListener { galleryLauncher.launch("image/*") }

        btnOpenCrop.setOnClickListener { openCropperUI() }
        btnCropFromAbstain.setOnClickListener { openCropperUI() }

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

        btnApplyCrop.setOnClickListener {
            val cropped = cropOverlay.extractCroppedBitmap()
            layoutCropper.visibility = View.GONE
            if (cropped != null) setNewLeafBitmap(cropped, isCropResult = true)
        }

        btnCancelCrop.setOnClickListener {
            layoutCropper.visibility = View.GONE
            ivLeafPreview.visibility = View.VISIBLE
            layoutCropActions.visibility = View.VISIBLE
        }

        btnResetCrop.setOnClickListener {
            originalBitmap?.let { setNewLeafBitmap(it, isCropResult = false) }
        }

        btnToggleSettings.setOnClickListener {
            layoutSettingsBody.visibility = if (layoutSettingsBody.visibility == View.VISIBLE) View.GONE else View.VISIBLE
            updateSettingsSummary()
        }

        btnModelEnsemble.setOnClickListener { switchModel(RoseOnnxEngine.MODEL_ENSEMBLE) }
        btnModelSwin.setOnClickListener { switchModel(RoseOnnxEngine.MODEL_SWIN) }
        btnModelConvNext.setOnClickListener { switchModel(RoseOnnxEngine.MODEL_CONVNEXT) }
        btnModelMobile.setOnClickListener { switchModel(RoseOnnxEngine.MODEL_MOBILENET) }

        seekTau.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                currentTau = p / 100f
                tvTauValue.text = "${String.format(Locale.US, "%.2f", currentTau)} ($p%)"
                updateSettingsSummary()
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
            val plot = etPlotName.text.toString().trim().ifEmpty { "Bed-1" }
            diary.add(plot, adv.nameEn, adv.nameBn, d.calibratedConfidencePct)
            renderDiary()
            Toast.makeText(this, if (isBangla) "লগে সেভ হয়েছে" else "Saved to log", Toast.LENGTH_SHORT).show()
        }

        btnClearDiary.setOnClickListener {
            diary.clear()
            renderDiary()
        }

        btnToggleProbs.setOnClickListener {
            tvAllProbs.visibility = if (tvAllProbs.visibility == View.VISIBLE) View.GONE else View.VISIBLE
        }

        btnToggleQuality.setOnClickListener {
            layoutQualityBody.visibility = if (layoutQualityBody.visibility == View.VISIBLE) View.GONE else View.VISIBLE
        }

        btnToggleDiary.setOnClickListener {
            layoutDiaryBody.visibility = if (layoutDiaryBody.visibility == View.VISIBLE) View.GONE else View.VISIBLE
            updateDiaryHeader()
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
        opts.inSampleSize = computeSampleSize(opts.outWidth, opts.outHeight, 2048)
        opts.inJustDecodeBounds = false
        opts.inScaled = false
        opts.inPreferredConfig = Bitmap.Config.ARGB_8888
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            opts.inPreferredColorSpace = ColorSpace.get(ColorSpace.Named.SRGB)
        }
        val raw = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return null
        val exif = ExifInterface(file.absolutePath)
        val m = Matrix()
        when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> m.setScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> m.setRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> {
                m.setRotate(180f)
                m.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                m.setRotate(90f)
                m.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_90 -> m.setRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                m.setRotate(-90f)
                m.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_270 -> m.setRotate(270f)
            else -> return raw
        }
        val oriented = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true)
        if (oriented != raw) raw.recycle()
        return oriented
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
            Triple("samples/lab_black_spot.jpg", "Black Spot", "কালো দাগ"),
            Triple("samples/lab_downy_mildew.jpg", "Downy", "ডাউনি"),
            Triple("samples/lab_fresh_leaf.jpg", "Fresh", "সুস্থ"),
            Triple("samples/lab_insect_hole.jpg", "Insect", "পোকা"),
            Triple("samples/lab_powdery_mildew.jpg", "Powdery", "পাউডারি"),
            Triple("samples/lab_rose_mosaic.jpg", "Mosaic", "মোজাইক"),
            Triple("samples/lab_rose_rust.jpg", "Rust", "রাস্ট"),
        )
        layoutDemoSamples.removeAllViews()
        val d = resources.displayMetrics.density
        for ((assetPath, labelEn, labelBn) in demos) {
            try {
                val assetOpts = BitmapFactory.Options().apply {
                    inScaled = false
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        inPreferredColorSpace = ColorSpace.get(ColorSpace.Named.SRGB)
                    }
                }
                val bmp = assets.open(assetPath).use { BitmapFactory.decodeStream(it, null, assetOpts) } ?: continue
                val box = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER_HORIZONTAL
                    setPadding((4 * d).toInt(), (4 * d).toInt(), (4 * d).toInt(), (4 * d).toInt())
                    setBackgroundColor(ContextCompat.getColor(this@MainActivity, R.color.surface_soft))
                    val lp = LinearLayout.LayoutParams((72 * d).toInt(), LinearLayout.LayoutParams.WRAP_CONTENT)
                    lp.marginEnd = (8 * d).toInt()
                    layoutParams = lp
                    setOnClickListener { setNewLeafBitmap(bmp, isCropResult = false) }
                }
                val iv = ImageView(this).apply {
                    setImageBitmap(bmp)
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, (48 * d).toInt())
                }
                val tv = TextView(this).apply {
                    text = if (isBangla) labelBn else labelEn
                    textSize = 10.5f
                    gravity = Gravity.CENTER
                    setPadding(0, (3 * d).toInt(), 0, 0)
                    setTextColor(ContextCompat.getColor(this@MainActivity, R.color.text_primary))
                }
                box.addView(iv)
                box.addView(tv)
                layoutDemoSamples.addView(box)
            } catch (_: Exception) {
            }
        }
    }

    private fun shortModelName(spec: ModelSpec): String {
        return when (spec.id) {
            RoseOnnxEngine.MODEL_ENSEMBLE.id -> if (isBangla) "Top-3 এনসেম্বল" else "Top-3 Ensemble"
            RoseOnnxEngine.MODEL_SWIN.id -> "Swin-Tiny"
            RoseOnnxEngine.MODEL_CONVNEXT.id -> "ConvNeXt"
            else -> "MobileNetV3"
        }
    }

    private fun updateSettingsSummary() {
        val open = layoutSettingsBody.visibility == View.VISIBLE
        val arrow = if (open) "▴" else "▾"
        val prefix = if (isBangla) "⚙️ মডেল ও সেটিংস" else "⚙️ Model & Threshold"
        btnToggleSettings.text = "$prefix · ${shortModelName(selectedSpec)} · τ = ${String.format(Locale.US, "%.2f", currentTau)}  $arrow"
    }

    private fun updateDiaryHeader() {
        val count = diary.getAll().size
        val open = layoutDiaryBody.visibility == View.VISIBLE
        val arrow = if (open) "▴" else "▾"
        val title = if (isBangla) "📓 বাগানের লগ" else "📓 Field Scan Log"
        btnToggleDiary.text = "$title ($count)  $arrow"
    }

    private fun switchModel(spec: ModelSpec) {
        selectedSpec = spec
        updateModelButtonsUI()
        updateSettingsSummary()
        activeBitmap?.let { runOfflineDiagnosis(it) }
    }

    private fun updateModelButtonsUI() {
        val em = ContextCompat.getColor(this, R.color.emerald)
        val white = ContextCompat.getColor(this, android.R.color.white)
        val textP = ContextCompat.getColor(this, R.color.text_primary)
        val soft = ContextCompat.getColor(this, R.color.surface_soft)

        fun styleBtn(btn: MaterialButton, active: Boolean) {
            btn.setBackgroundColor(if (active) em else soft)
            btn.setTextColor(if (active) white else textP)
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

        // Glare/blur warning only when relevant & not OOD
        val warns = if (isBangla) q.warningsBn else q.warningsEn
        if (warns.isNotEmpty() && !d.oodRejected) {
            tvQualityWarnings.visibility = View.VISIBLE
            tvQualityWarnings.text = warns.first()
        } else {
            tvQualityWarnings.visibility = View.GONE
        }

        val adv = DiseaseAdvisory.MAP[d.prediction]!!
        barConfidence.progress = d.calibratedConfidencePct.toInt().coerceIn(0, 100)
        val agreePart = if (d.agreementTotal > 1) " · ${d.agreementCount}/${d.agreementTotal}" else ""
        tvQuickMeta.text = "${shortModelName(d.modelSpec)}$agreePart · ${d.inferenceMs.toInt()} ms"

        val calLabel = if (d.agreementTotal > 1) "Per-model T*" else "T*=${String.format(Locale.US, "%.2f", d.modelSpec.tStar)}"
        tvQualitySummary.text = if (isBangla) {
            "ঝলকানি: ${String.format(Locale.US, "%.1f", q.glarePct)}% · ফোকাস: ${q.sharpness.toInt()} · পাতা: ${String.format(Locale.US, "%.1f", q.foliagePct)}% · ${String.format(Locale.US, "%.1f", fps)} FPS"
        } else {
            "Glare: ${String.format(Locale.US, "%.1f", q.glarePct)}% · Sharpness: ${q.sharpness.toInt()} · Leaf: ${String.format(Locale.US, "%.1f", q.foliagePct)}% · ${String.format(Locale.US, "%.1f", fps)} FPS"
        }
        tvConfMetrics.text = "Raw: ${String.format(Locale.US, "%.1f", d.rawConfidencePct)}% → Calibrated ($calLabel): ${String.format(Locale.US, "%.1f", d.calibratedConfidencePct)}% · Max-Logit: ${String.format(Locale.US, "%.2f", d.maxLogit)}"

        if (d.oodRejected) {
            layoutResultHero.setBackgroundColor(ContextCompat.getColor(this, R.color.danger_soft))
            tvSafetyBadge.text = if (isBangla) "গোলাপ পাতা নয়" else "Not a Rose Leaf"
            tvSafetyBadge.setTextColor(ContextCompat.getColor(this, R.color.danger))
            tvDiseaseTitle.text = if (isBangla) "গোলাপ পাতা পাওয়া যায়নি" else "No Rose Leaf Detected"
            tvDiseaseSub.text = if (isBangla) "ওপেন-সেট OOD ফিল্টার সক্রিয়" else "Blocked by Open-Set OOD Gate"
            tvConfPct.text = "OOD"
            tvSpecialAlert.visibility = View.VISIBLE
            tvSpecialAlert.setBackgroundColor(ContextCompat.getColor(this, R.color.danger_soft))
            tvSpecialAlert.setTextColor(ContextCompat.getColor(this, R.color.danger))
            tvSpecialAlert.text = if (isBangla) {
                "অনুগ্রহ করে ১টি আসল গোলাপ পাতার স্পষ্ট ছবি দিন।"
            } else {
                "Please capture or upload a clear photo of a single rose leaf."
            }
            btnCropFromAbstain.visibility = View.GONE
            layoutAdvisory.visibility = View.GONE
            tvDaeBox.text = ""
        } else if (d.abstain) {
            layoutResultHero.setBackgroundColor(ContextCompat.getColor(this, R.color.amber_soft))
            tvSafetyBadge.text = if (isBangla) "নিশ্চিত নয়" else "Uncertain"
            tvSafetyBadge.setTextColor(ContextCompat.getColor(this, R.color.amber))
            tvDiseaseTitle.text = if (isBangla) "আবার চেষ্টা করুন" else "Uncertain — Retake or Crop"
            tvDiseaseSub.text = if (isBangla) {
                "নিশ্চয়তা ${String.format(Locale.US, "%.0f", currentTau * 100)}%-এর নিচে"
            } else {
                "Confidence below ${String.format(Locale.US, "%.0f", currentTau * 100)}% safety threshold"
            }
            tvConfPct.text = "${String.format(Locale.US, "%.1f", d.calibratedConfidencePct)}%"
            tvSpecialAlert.visibility = View.VISIBLE
            tvSpecialAlert.setBackgroundColor(ContextCompat.getColor(this, R.color.amber_soft))
            tvSpecialAlert.setTextColor(ContextCompat.getColor(this, R.color.amber))
            tvSpecialAlert.text = if (isBangla) {
                "ভুল রোগ বলা ঠেকাতে ফলাফল স্থগিত রাখা হয়েছে। নিচের বাটনে চাপ দিয়ে শুধু ১টি পাতা ক্রপ করুন।"
            } else {
                "Result withheld to prevent misdiagnosis. Crop tightly onto 1 single leaf or retake in shade."
            }
            btnCropFromAbstain.visibility = View.VISIBLE
            layoutAdvisory.visibility = View.GONE
            tvDaeBox.text = ""
        } else {
            val isHealthy = d.prediction == "Fresh Leaf"
            layoutResultHero.setBackgroundColor(
                ContextCompat.getColor(this, if (isHealthy) R.color.safe_soft else R.color.rose_soft)
            )
            tvSafetyBadge.text = if (isBangla) (if (isHealthy) "সুস্থ" else "শনাক্ত হয়েছে") else (if (isHealthy) "Healthy" else "Detected")
            tvSafetyBadge.setTextColor(ContextCompat.getColor(this, if (isHealthy) R.color.safe else R.color.rose))
            tvDiseaseTitle.text = if (isBangla) adv.nameBn else adv.nameEn
            tvDiseaseSub.text = if (isBangla) adv.pathogenBn else adv.pathogenEn
            tvConfPct.text = "${String.format(Locale.US, "%.1f", d.calibratedConfidencePct)}%"
            btnCropFromAbstain.visibility = View.GONE

            if (d.prediction == "Rose Mosaic") {
                tvSpecialAlert.visibility = View.VISIBLE
                tvSpecialAlert.setBackgroundColor(ContextCompat.getColor(this, R.color.danger_soft))
                tvSpecialAlert.setTextColor(ContextCompat.getColor(this, R.color.danger))
                tvSpecialAlert.text = if (isBangla) {
                    "🚫 ভাইরাস রোগ — কোনো ছত্রাকনাশক স্প্রে করবেন না।"
                } else {
                    "🚫 Viral infection — do not spray fungicides (no spray cures viruses)."
                }
            } else if (d.glareFreshCaution) {
                tvSpecialAlert.visibility = View.VISIBLE
                tvSpecialAlert.setBackgroundColor(ContextCompat.getColor(this, R.color.amber_soft))
                tvSpecialAlert.setTextColor(ContextCompat.getColor(this, R.color.amber))
                tvSpecialAlert.text = if (isBangla) {
                    "☀️ কড়া রোদে পাউডারি মিলডিউ ঢেকে যেতে পারে — ছায়ায় আরেকবার যাচাই করুন।"
                } else {
                    "☀️ Bright glare detected — shade the leaf and rescan to confirm."
                }
            } else {
                tvSpecialAlert.visibility = View.GONE
            }

            layoutAdvisory.visibility = View.VISIBLE
            tvSpreadRisk.text = (if (isBangla) adv.spreadRiskBn else adv.spreadRiskEn).substringBefore("—").trim()
            val steps = (if (isBangla) adv.stepsBn else adv.stepsEn).take(3)
            tvStepsBody.text = steps.mapIndexed { idx, s -> "${idx + 1}. $s" }.joinToString("\n\n")
            tvDaeBox.text = if (isBangla) "DAE: ${adv.daeBn}" else "DAE: ${adv.daeEn}"
        }

        // Populate 3-model votes + 7-class probabilities
        val sb = StringBuilder()
        if (d.memberSummary.isNotEmpty()) {
            sb.append(if (isBangla) "── ৩টি মডেলের ভোট ──\n" else "── 3-Model Votes ──\n")
            sb.append(d.memberSummary).append("\n\n")
            sb.append(if (isBangla) "── ক্যালিব্রেটেড প্রোবাবিলিটি ──\n" else "── Calibrated Probabilities ──\n")
        }
        d.calibratedProbs.entries.sortedByDescending { it.value }.forEach { (cls, pct) ->
            sb.append(String.format(Locale.US, "%-16s : %5.1f%%\n", cls, pct))
        }
        tvAllProbs.text = sb.toString().trimEnd()
    }

    private fun speakCurrentDiagnosis() {
        val d = lastDiagnosis ?: return
        if (!ttsReady) {
            Toast.makeText(this, "Initializing voice...", Toast.LENGTH_SHORT).show()
            return
        }
        val speech = when {
            d.oodRejected -> "সতর্কতা! এটি গোলাপ পাতার ছবি নয়। একটি আসল গোলাপ পাতার ছবি দিন।"
            d.abstain -> "মডেলটি নিশ্চিত নয়। পাতাটি ক্রপ করে বা ছায়ায় ধরে আবার ছবি তুলুন।"
            else -> DiseaseAdvisory.MAP[d.prediction]?.voiceBn ?: ""
        }
        tts?.speak(speech, TextToSpeech.QUEUE_FLUSH, null, "roseguard_tts")
    }

    private fun renderDiary() {
        updateDiaryHeader()
        val outbreak = diary.findOutbreakPlot()
        if (outbreak != null) {
            tvOutbreakAlert.visibility = View.VISIBLE
            tvOutbreakAlert.text = if (isBangla) {
                "🚨 সতর্কতা: \"${outbreak.first}\"-এ ${outbreak.second}টি ছত্রাকজনিত পাতা পাওয়া গেছে!"
            } else {
                "🚨 Outbreak Alert: ${outbreak.second} fungal cases logged in \"${outbreak.first}\" — inspect bed today."
            }
        } else {
            tvOutbreakAlert.visibility = View.GONE
        }

        val items = diary.getAll()
        if (items.isEmpty()) {
            tvDiaryBody.text = if (isBangla) "কোনো স্ক্যান সেভ করা হয়নি।" else "No scans saved yet."
        } else {
            tvDiaryBody.text = items.joinToString("\n") { e ->
                "• ${if (isBangla) e.diseaseBn else e.diseaseEn} (${String.format(Locale.US, "%.1f", e.confidencePct)}%) — ${e.plot} · ${e.timestamp}"
            }
        }
    }

    private fun applyLanguageUI() {
        btnLangToggle.text = if (isBangla) "EN" else "বাংলা"
        tvBrandTitle.text = if (isBangla) "গোলাপ-রক্ষক BD" else "RoseGuard BD"
        tvOfflinePill.text = if (isBangla) "● অফলাইন" else "● Offline"
        tvPageTitle.text = if (isBangla) "গোলাপ পাতার রোগ নির্ণয়" else "Rose Leaf Screening"
        tvPageSub.text = if (isBangla) "ক্যালিব্রেটেড Top-3 AI · ১০০% অফলাইন" else "Calibrated Top-3 ONNX Ensemble · 100% Offline"
        btnCamera.text = if (isBangla) "📷 ছবি তুলুন" else "📷 Take Photo"
        btnGallery.text = if (isBangla) "🖼️ গ্যালারি" else "🖼️ Gallery"
        btnOpenCrop.text = if (isBangla) "✂️ পাতা ক্রপ করুন" else "✂️ Crop Leaf"
        btnResetCrop.text = if (isBangla) "↩️ আসল" else "↩️ Original"
        tvCropHint.text = if (isBangla) "বক্সটি ১টি পাতার ওপর বসান" else "Drag box onto a single leaf or spot"
        tvCropSizeLbl.text = if (isBangla) "সাইজ" else "Size"
        btnApplyCrop.text = if (isBangla) "ক্রপ ও পরীক্ষা" else "Apply Crop"
        btnCancelCrop.text = if (isBangla) "বাতিল" else "Cancel"
        tvDemoLabel.text = if (isBangla) "ডেমো পাতা দিয়ে দেখুন" else "TRY A SAMPLE"
        btnModelEnsemble.text = if (isBangla) "🏆 Top-3" else "🏆 Top-3"
        tvTauLabel.text = if (isBangla) "সেফটি গেট (τ)" else "Safety Gate (τ)"
        tvConfLabel.text = if (isBangla) "ক্যালিব্রেটেড নিশ্চয়তা" else "Calibrated Confidence"
        btnSpeakVoice.text = if (isBangla) "🔊 বাংলায় শুনুন" else "🔊 Voice (বাংলা)"
        btnCropFromAbstain.text = if (isBangla) "✂️ ১টি পাতা ক্রপ করে আবার দেখুন" else "✂️ Crop Onto 1 Leaf & Rescan"
        tvStepsHeader.text = if (isBangla) "করণীয়" else "Recommended Actions"
        btnCallDae.text = if (isBangla) "🏛️ DAE হটলাইন: ১৬১২৩" else "🏛️ DAE Hotline: 16123"
        btnSaveDiary.text = if (isBangla) "📓 সেভ" else "📓 Save"
        btnToggleProbs.text = if (isBangla) "📊 ৭ ক্লাসের প্রোবাবিলিটি ও ভোট  ▾" else "📊 Class Probabilities & Model Votes  ▾"
        btnToggleQuality.text = if (isBangla) "☀️ ছবির মান ও বিস্তারিত  ▾" else "☀️ Image Quality & Calibration Metrics  ▾"
        etPlotName.hint = if (isBangla) "বেডের নাম (যেমন: বেড-১)" else "Plot / bed name (e.g. Bed-1)"
        btnClearDiary.text = if (isBangla) "মুছুন" else "Clear"
        updateSettingsSummary()
        updateDiaryHeader()
        populateDemoSamples()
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
