/* RoseGuard BD — Interactive Bilingual Farmer + Beyond-Q1 Scientific Lab Frontend */

let currentLang = "bn";
let currentView = "farmer";
let currentMode = "ensemble"; // Default: Calibrated Top-3 Soft-Voting Ensemble (Swin+ConvNeXt+ResNet50, 98.60%); MobileNetV3-L for Live Camera Preview!
let currentTau = 0.75;
let currentBlob = null;
let originalBlob = null;
let isCropped = false;
let currentFilename = "leaf.jpg";
let lastResult = null;
let samplesCache = [];
let liveStream = null;
let liveTimer = null;
let liveBusy = false;

// Interactive Cropper state (normalized [0..1] square/rect coordinates in image pixel space)
let cropImg = null;
let cropRect = { x: 0.15, y: 0.15, size: 0.65 }; // x, y in display canvas px; initialized on open
let cropDragMode = null; // "move" | "nw" | "ne" | "sw" | "se"
let cropDragStart = null;

const UI_TEXT = {
  bn: {
    brandTitle: "গোলাপ-রক্ষক BD (RoseGuard)",
    brandSub: "বাংলাদেশের গোলাপ চাষিদের জন্য ক্যালিব্রেটেড ONNX AI স্ক্রিনিং",
    btnViewFarmer: "👨‍🌾 কৃষক মোড",
    btnViewLab: "🔬 গবেষক ল্যাব",
    heroHeadline: "সাভার, বিরুলিয়া ও যশোরের গোলাপ বাগানের জন্য — লিকেজ-অডিটেড ও সেফটি-গেটেড AI স্ক্রিনিং",
    heroNote: "ONNX Runtime 1.32 • গ্যালারি ছবির জন্য Top-3 Ensemble (ডিফল্ট) এবং লাইভ ক্যামেরা প্রিভিউয়ে MobileNetV3 • কড়া রোদের ঝলকানি গার্ডসহ",
    btnApkDownload: "📱 অফলাইন Android APK ডাউনলোড (v1.1)",
    captureTitle: "১. গোলাপ পাতার ছবি দিন",
    shadeTipBadge: "☀️ হাতের ছায়ায় তুলুন",
    dropMainText: "পাতার ছবি তুলুন বা এখানে টেনে ছেড়ে দিন",
    dropSubText: "১টি পাতা মাঝখানে স্পষ্ট রাখুন • গ্যালারি ছবি Top-3 Ensemble দিয়ে এবং লাইভ ক্যামেরা MobileNetV3 দিয়ে স্ক্যান হয়",
    btnLiveTxt: "লাইভ ক্যামেরা",
    btnCamTxt: "ছবি তুলুন",
    btnGalTxt: "গ্যালারি",
    btnOpenCrop: "✂️ পাতা / দাগ ক্রপ করুন",
    btnResetCrop: "↩️ আসল ছবি",
    cropHintTxt: "✂️ বক্সটি টেনে পাতা বা রোগের দাগের ওপর বসান এবং সাইজ ছোট-বড় করুন",
    cropSizeLbl: "🔍 ক্রপ সাইজ:",
    btnApplyCrop: "✅ ক্রপ ও পরীক্ষা করুন",
    btnCancelCrop: "✖ বাতিল",
    demoLabel: "🧪 অথবা সাথে সাথে পরীক্ষা করুন (আসল ৭ ক্লাস + বিরুলিয়া বাগানের ছবি):",
    modeLabel: "২. AI স্ক্রিনিং মোড বেছে নিন:",
    mFastTitle: "⚡ লাইভ প্রিভিউ মোড",
    mAccTitle: "🎯 নিখুঁত একক মডেল",
    mOutTitle: "☀️ খোলা বাগান",
    mEnsTitle: "🏆 যৌথ সিদ্ধান্ত (Top-3 ডিফল্ট)",
    tauLabel: "🛡️ সেফটি অ্যাবস্টেনশন গেট (τ থ্রেশহোল্ড)",
    btnAnalyzeTxt: "🔍 পাতা পরীক্ষা করুন",
    diaryTitle: "📓 আমার গোলাপ বাগানের ডায়েরি (অফলাইন)",
    btnClearDiary: "মুছুন",
    emptyTitle: "রোগ পরীক্ষার ফলাফল এখানে দেখাবে",
    emptyDesc: "বাম দিক থেকে আপনার বাগানের গোলাপ পাতার ছবি তুলুন অথবা নিচের যেকোনো আসল ডেমো পাতায় ট্যাপ করে সাথে সাথে পরীক্ষা দেখুন।",
    qualTitle: "☀️ মাঠের ছবির মান ও রোদ পরীক্ষা (Field Quality Guard)",
    qGlareLbl: "রোদের ঝলকানি",
    qBlurLbl: "ফোকাস / শার্পনেস",
    qLeafLbl: "সবুজ পাতা",
    qSpeedLbl: "AI সময়",
    btnVoice: "🔊 বাংলায় শুনুন",
    btnQuickXAI: "🔬 কোথায় রোগ দেখল?",
    confLabel: "ক্যালিব্রেটেড নিশ্চয়তা (T* Scaled)",
    stepsTitle: "✅ এখনই করণীয় (বিনা খরচে প্রাথমিক ব্যবস্থা)",
    daeTitle: "🏛️ DAE / কৃষি অফিস অনুমোদিত পরামর্শ:",
    btnSaveDiary: "📓 ডায়েরিতে সেভ করুন",
    btnCallDae: "📞 কৃষি কল সেন্টার (১৬১২৩)",
    probSummary: "📊 ৭টি ক্লাসের সম্পূর্ণ ক্যালিব্রেটেড প্রোবাবিলিটি দেখুন",
    quickXaiTitle: "🔬 AI পাতার কোন জায়গায় রোগ দেখেছে (Live XAI)",
    xaiOpacityLbl: "হিটম্যাপ স্বচ্ছতা (Opacity):",
  },
  en: {
    brandTitle: "RoseGuard BD",
    brandSub: "Calibrated ONNX Research Prototype for Bangladesh Rose Nurseries",
    btnViewFarmer: "👨‍🌾 Farmer Mode",
    btnViewLab: "🔬 Researcher Lab",
    heroHeadline: "Built for Savar, Birulia & Jashore Nurseries — Leakage-Audited & Safety-Gated AI Screening",
    heroNote: "ONNX Runtime 1.32 • Top-3 Calibrated Ensemble (Default) for Gallery & MobileNetV3 for Live Preview • Midday Sun Glare Guard",
    btnApkDownload: "📱 Download Offline Android APK (v1.1)",
    captureTitle: "1. Capture or Upload Rose Leaf",
    shadeTipBadge: "☀️ Shade leaf from direct sun",
    dropMainText: "Take a photo or drag & drop a leaf image here",
    dropSubText: "Keep 1 leaf centered • Gallery uploads use Top-3 Ensemble (98.60%); Live Camera Preview uses MobileNetV3 FP32",
    btnLiveTxt: "Live Camera",
    btnCamTxt: "Take Photo",
    btnGalTxt: "Gallery",
    btnOpenCrop: "✂️ Crop Leaf / Spot",
    btnResetCrop: "↩️ Original Photo",
    cropHintTxt: "✂️ Drag the box onto a single leaf or lesion spot, or resize with corners / slider",
    cropSizeLbl: "🔍 Crop Size:",
    btnApplyCrop: "✅ Apply Crop & Diagnose",
    btnCancelCrop: "✖ Cancel",
    demoLabel: "🧪 Or test instantly with real leaves (7 classes + Birulia outdoor field photos):",
    modeLabel: "2. Select AI Inference Mode:",
    mFastTitle: "⚡ Live Preview Mode",
    mAccTitle: "🎯 Single Swin-Tiny",
    mOutTitle: "☀️ Outdoor Robust",
    mEnsTitle: "🏆 Top-3 Ensemble (Default)",
    tauLabel: "🛡️ Selective Abstention Safety Gate (τ)",
    btnAnalyzeTxt: "🔍 Diagnose Rose Leaf",
    diaryTitle: "📓 Offline Nursery Field Diary",
    btnClearDiary: "Clear",
    emptyTitle: "Diagnosis & Care Advisory Will Appear Here",
    emptyDesc: "Capture a leaf photo on the left or tap any real sample leaf to run calibrated ONNX screening instantly.",
    qualTitle: "☀️ Field Image Quality & Sun Glare Guard",
    qGlareLbl: "Sun Glare",
    qBlurLbl: "Sharpness",
    qLeafLbl: "Leaf Area",
    qSpeedLbl: "Latency",
    btnVoice: "🔊 Listen (Bangla)",
    btnQuickXAI: "🔬 Show Lesion XAI",
    confLabel: "Calibrated Confidence (Temperature T*)",
    stepsTitle: "✅ Immediate Non-Chemical Action Steps",
    daeTitle: "🏛️ DAE / Agronomist-Aligned Guidance:",
    btnSaveDiary: "📓 Save to Diary",
    btnCallDae: "📞 Krishi Hotline (16123)",
    probSummary: "📊 View All 7-Class Calibrated Probabilities",
    quickXaiTitle: "🔬 Live Lesion Attention Heatmap (Gaussian σ=15 Saliency)",
    xaiOpacityLbl: "Heatmap Opacity:",
  },
};

function setLang(lang) {
  currentLang = lang;
  document.documentElement.lang = lang;
  document.getElementById("btnLangBn").classList.toggle("active", lang === "bn");
  document.getElementById("btnLangEn").classList.toggle("active", lang === "en");
  const dict = UI_TEXT[lang];
  Object.entries(dict).forEach(([id, txt]) => {
    const el = document.getElementById(id);
    if (el) el.textContent = txt;
  });
  renderSamples();
  if (lastResult) renderDiagnosis(lastResult);
  renderDiary();
}

function setView(view) {
  currentView = view;
  document.getElementById("btnViewFarmer").classList.toggle("active", view === "farmer");
  document.getElementById("btnViewLab").classList.toggle("active", view === "lab");
  document.getElementById("labSection").classList.toggle("hidden", view !== "lab");
  if (view === "lab") {
    loadAdaptationStats();
    loadPaperMetrics();
    loadModelStamps();
    if (currentBlob) runCompareAll();
  }
}

function setLabTab(tab) {
  document.querySelectorAll(".lab-tab").forEach((b) => b.classList.toggle("active", b.dataset.tab === tab));
  ["compare", "adapt", "paper", "stamps"].forEach((t) => {
    document.getElementById(`tab-${t}`).classList.toggle("hidden", t !== tab);
  });
}

function selectMode(mode) {
  currentMode = mode;
  document.querySelectorAll(".mode-btn").forEach((b) => b.classList.toggle("active", b.dataset.mode === mode));
  if (currentBlob && lastResult) runDiagnosis();
}

function onTauChange(val) {
  currentTau = parseFloat(val);
  document.getElementById("tauVal").textContent = `${currentTau.toFixed(2)} (${Math.round(currentTau * 100)}%)`;
  if (lastResult) {
    const confRatio = lastResult.inference.calibrated_confidence / 100.0;
    lastResult.safety_gate.tau = currentTau;
    lastResult.safety_gate.abstain = confRatio < currentTau;
    lastResult.safety_gate.decision_bn = lastResult.safety_gate.abstain
      ? "⚠️ নিশ্চিত নই — ছায়ায় আবার ছবি তুলুন বা ১৬১২৩-এ কথা বলুন"
      : "🟢 নিশ্চিত ডায়াগনোসিস";
    lastResult.safety_gate.decision_en = lastResult.safety_gate.abstain
      ? "UNCERTAIN (ABSTAIN) — Retake in shade or consult DAE agronomist (16123)"
      : "CONFIDENT DIAGNOSIS";
    renderDiagnosis(lastResult);
  }
}

/* Client-side 98% Mobile-Data Saver: compresses 5-10 MB phone camera photos to crisp <=768px JPEG (~60 KB)
   right on the farmer's Android phone before uploading — 15x faster on rural Bangladeshi 3G/weak 4G! */
async function compressForMobileUpload(blob) {
  if (!blob || blob.size < 180 * 1024) return blob;
  try {
    const img = await new Promise((resolve, reject) => {
      const i = new Image();
      i.onload = () => resolve(i);
      i.onerror = reject;
      i.src = URL.createObjectURL(blob);
    });
    const maxSide = 768;
    const scale = Math.min(1.0, maxSide / Math.max(img.naturalWidth, img.naturalHeight));
    const w = Math.max(224, Math.round(img.naturalWidth * scale));
    const h = Math.max(224, Math.round(img.naturalHeight * scale));
    const c = document.createElement("canvas");
    c.width = w;
    c.height = h;
    const ctx = c.getContext("2d");
    ctx.fillStyle = "#ffffff";
    ctx.fillRect(0, 0, w, h);
    ctx.drawImage(img, 0, 0, w, h);
    const out = await new Promise((res) => c.toBlob(res, "image/jpeg", 0.88));
    return out && out.size < blob.size ? out : blob;
  } catch {
    return blob;
  }
}

async function loadImageFile(fileObj, filename, keepOriginal = false) {
  stopLiveCamera();
  cancelCropper(true);
  const optimized = keepOriginal ? fileObj : await compressForMobileUpload(fileObj);
  currentBlob = optimized;
  if (!keepOriginal) {
    originalBlob = optimized;
    isCropped = false;
  }
  currentFilename = filename || fileObj.name || "leaf.jpg";
  const url = URL.createObjectURL(optimized);
  document.getElementById("previewImg").src = url;
  document.getElementById("xaiBaseImg").src = url;
  document.getElementById("previewBox").classList.add("has-img");
  document.getElementById("dropHint").classList.add("hidden");
  document.getElementById("cropActionBar").classList.remove("hidden");
  document.getElementById("btnResetCrop").classList.toggle("hidden", !isCropped);
  document.getElementById("btnAnalyze").disabled = false;
  document.getElementById("quickXaiPanel").classList.add("hidden");
  // Gallery / single-photo uploads automatically upgrade from Live Preview (fast) to Calibrated Top-3 Ensemble!
  if (currentMode === "fast") {
    currentMode = "ensemble";
    document.querySelectorAll(".mode-btn").forEach((b) => b.classList.toggle("active", b.dataset.mode === "ensemble"));
  }
  runDiagnosis();
}

/* ============================================================================
   INTERACTIVE TOUCH + MOUSE LEAF / LESION CROPPER (Zero Dependencies)
   ============================================================================ */
function openCropper() {
  const srcBlob = originalBlob || currentBlob;
  if (!srcBlob) return;
  const img = new Image();
  img.onload = () => {
    cropImg = img;
    const canvas = document.getElementById("cropCanvas");
    const maxW = Math.min(440, Math.max(240, document.getElementById("dropzone").clientWidth - 28));
    const maxH = 300;
    const scale = Math.min(maxW / img.naturalWidth, maxH / img.naturalHeight, 1.0);
    canvas.width = Math.max(120, Math.round(img.naturalWidth * scale));
    canvas.height = Math.max(120, Math.round(img.naturalHeight * scale));

    const minDim = Math.min(canvas.width, canvas.height);
    const sz = Math.round(minDim * 0.65);
    cropRect = {
      x: Math.round((canvas.width - sz) / 2),
      y: Math.round((canvas.height - sz) / 2),
      size: sz,
    };
    document.getElementById("cropSizeSlider").value = 65;
    document.getElementById("cropSizeVal").textContent = "65%";
    document.getElementById("previewBox").classList.remove("has-img");
    document.getElementById("cropActionBar").classList.add("hidden");
    document.getElementById("cropperWrap").classList.remove("hidden");
    drawCropper();
  };
  img.src = URL.createObjectURL(srcBlob);
}

function clampCropRect() {
  const c = document.getElementById("cropCanvas");
  const minDim = Math.min(c.width, c.height);
  cropRect.size = Math.max(Math.round(minDim * 0.22), Math.min(minDim, Math.round(cropRect.size)));
  cropRect.x = Math.max(0, Math.min(c.width - cropRect.size, Math.round(cropRect.x)));
  cropRect.y = Math.max(0, Math.min(c.height - cropRect.size, Math.round(cropRect.y)));
}

function drawCropper() {
  if (!cropImg) return;
  const c = document.getElementById("cropCanvas");
  const ctx = c.getContext("2d");
  clampCropRect();
  ctx.clearRect(0, 0, c.width, c.height);
  ctx.drawImage(cropImg, 0, 0, c.width, c.height);

  // Dim outside crop square
  ctx.fillStyle = "rgba(8, 22, 16, 0.58)";
  ctx.fillRect(0, 0, c.width, cropRect.y);
  ctx.fillRect(0, cropRect.y + cropRect.size, c.width, c.height - (cropRect.y + cropRect.size));
  ctx.fillRect(0, cropRect.y, cropRect.x, cropRect.size);
  ctx.fillRect(cropRect.x + cropRect.size, cropRect.y, c.width - (cropRect.x + cropRect.size), cropRect.size);

  // Rule-of-thirds subtle grid inside crop box
  ctx.strokeStyle = "rgba(255, 255, 255, 0.38)";
  ctx.lineWidth = 1;
  for (let i = 1; i <= 2; i++) {
    const gx = cropRect.x + (cropRect.size * i) / 3;
    const gy = cropRect.y + (cropRect.size * i) / 3;
    ctx.beginPath(); ctx.moveTo(gx, cropRect.y); ctx.lineTo(gx, cropRect.y + cropRect.size); ctx.stroke();
    ctx.beginPath(); ctx.moveTo(cropRect.x, gy); ctx.lineTo(cropRect.x + cropRect.size, gy); ctx.stroke();
  }

  // Bright emerald-white crop border + 4 touch-friendly corner handles
  ctx.strokeStyle = "#4ade80";
  ctx.lineWidth = 2.5;
  ctx.strokeRect(cropRect.x, cropRect.y, cropRect.size, cropRect.size);

  const hs = 12;
  ctx.fillStyle = "#ffffff";
  ctx.strokeStyle = "#0f4c3a";
  ctx.lineWidth = 2;
  const corners = [
    [cropRect.x, cropRect.y],
    [cropRect.x + cropRect.size, cropRect.y],
    [cropRect.x, cropRect.y + cropRect.size],
    [cropRect.x + cropRect.size, cropRect.y + cropRect.size],
  ];
  corners.forEach(([cx, cy]) => {
    ctx.beginPath();
    ctx.arc(cx, cy, hs / 2, 0, Math.PI * 2);
    ctx.fill();
    ctx.stroke();
  });
}

function onCropSizeSlide(pctVal) {
  const pct = parseInt(pctVal, 10);
  document.getElementById("cropSizeVal").textContent = `${pct}%`;
  const c = document.getElementById("cropCanvas");
  const minDim = Math.min(c.width, c.height);
  const centerX = cropRect.x + cropRect.size / 2;
  const centerY = cropRect.y + cropRect.size / 2;
  cropRect.size = Math.round((minDim * pct) / 100);
  cropRect.x = Math.round(centerX - cropRect.size / 2);
  cropRect.y = Math.round(centerY - cropRect.size / 2);
  drawCropper();
}

function cancelCropper(silent = false) {
  document.getElementById("cropperWrap").classList.add("hidden");
  if (!silent && currentBlob) {
    document.getElementById("previewBox").classList.add("has-img");
    document.getElementById("cropActionBar").classList.remove("hidden");
  }
}

async function applyCropAndAnalyze() {
  if (!cropImg) return;
  const c = document.getElementById("cropCanvas");
  const scaleX = cropImg.naturalWidth / c.width;
  const scaleY = cropImg.naturalHeight / c.height;
  const sx = Math.max(0, Math.round(cropRect.x * scaleX));
  const sy = Math.max(0, Math.round(cropRect.y * scaleY));
  const sw = Math.min(cropImg.naturalWidth - sx, Math.round(cropRect.size * scaleX));
  const sh = Math.min(cropImg.naturalHeight - sy, Math.round(cropRect.size * scaleY));

  const outSize = Math.max(224, Math.min(640, Math.max(sw, sh)));
  const off = document.createElement("canvas");
  off.width = outSize;
  off.height = outSize;
  off.getContext("2d").drawImage(cropImg, sx, sy, sw, sh, 0, 0, outSize, outSize);

  const croppedBlob = await new Promise((res) => off.toBlob(res, "image/jpeg", 0.94));
  isCropped = true;
  loadImageFile(croppedBlob, "cropped_" + currentFilename.replace(/^cropped_/, ""), true);
}

function resetOriginalCrop() {
  if (!originalBlob) return;
  isCropped = false;
  loadImageFile(originalBlob, currentFilename.replace(/^cropped_/, ""), false);
}

function initCropperEvents() {
  const c = document.getElementById("cropCanvas");
  if (!c) return;
  const getPt = (e) => {
    const r = c.getBoundingClientRect();
    return { x: ((e.clientX - r.left) * c.width) / r.width, y: ((e.clientY - r.top) * c.height) / r.height };
  };

  c.addEventListener("pointerdown", (e) => {
    if (!cropImg) return;
    c.setPointerCapture(e.pointerId);
    const p = getPt(e);
    const hit = 20;
    const dist = (ax, ay) => Math.hypot(p.x - ax, p.y - ay);
    if (dist(cropRect.x, cropRect.y) < hit) cropDragMode = "nw";
    else if (dist(cropRect.x + cropRect.size, cropRect.y) < hit) cropDragMode = "ne";
    else if (dist(cropRect.x, cropRect.y + cropRect.size) < hit) cropDragMode = "sw";
    else if (dist(cropRect.x + cropRect.size, cropRect.y + cropRect.size) < hit) cropDragMode = "se";
    else if (p.x >= cropRect.x && p.x <= cropRect.x + cropRect.size && p.y >= cropRect.y && p.y <= cropRect.y + cropRect.size) {
      cropDragMode = "move";
    } else {
      // Tap outside box -> recenter crop box right where the farmer tapped!
      cropRect.x = p.x - cropRect.size / 2;
      cropRect.y = p.y - cropRect.size / 2;
      cropDragMode = "move";
      drawCropper();
    }
    cropDragStart = { px: p.x, py: p.y, orig: { ...cropRect } };
  });

  c.addEventListener("pointermove", (e) => {
    if (!cropDragMode || !cropDragStart) return;
    const p = getPt(e);
    const dx = p.x - cropDragStart.px;
    const dy = p.y - cropDragStart.py;
    const o = cropDragStart.orig;

    if (cropDragMode === "move") {
      cropRect.x = o.x + dx;
      cropRect.y = o.y + dy;
    } else if (cropDragMode === "se") {
      cropRect.size = o.size + Math.max(dx, dy);
    } else if (cropDragMode === "nw") {
      const delta = Math.max(-dx, -dy);
      cropRect.size = o.size + delta;
      cropRect.x = o.x + (o.size - cropRect.size);
      cropRect.y = o.y + (o.size - cropRect.size);
    } else if (cropDragMode === "ne") {
      const delta = Math.max(dx, -dy);
      cropRect.size = o.size + delta;
      cropRect.y = o.y + (o.size - cropRect.size);
    } else if (cropDragMode === "sw") {
      const delta = Math.max(-dx, dy);
      cropRect.size = o.size + delta;
      cropRect.x = o.x + (o.size - cropRect.size);
    }
    drawCropper();
    const minDim = Math.min(c.width, c.height);
    const pct = Math.round((cropRect.size / minDim) * 100);
    document.getElementById("cropSizeSlider").value = pct;
    document.getElementById("cropSizeVal").textContent = `${pct}%`;
  });

  const endDrag = () => { cropDragMode = null; cropDragStart = null; };
  c.addEventListener("pointerup", endDrag);
  c.addEventListener("pointercancel", endDrag);
}

/* Live Camera Preview Mode: Uses MobileNetV3-Large FP32 continuously, then locks frame for Swin-Tiny INT8 confirmation! */
async function startLiveCamera() {
  if (!navigator.mediaDevices || !navigator.mediaDevices.getUserMedia) {
    document.getElementById("cameraInput").click();
    return;
  }
  try {
    liveStream = await navigator.mediaDevices.getUserMedia({
      video: { facingMode: { ideal: "environment" }, width: { ideal: 640 }, height: { ideal: 480 } },
      audio: false,
    });
    const vid = document.getElementById("liveVideo");
    vid.srcObject = liveStream;
    document.getElementById("liveCamWrap").classList.remove("hidden");
    document.getElementById("previewBox").classList.remove("has-img");
    document.getElementById("cropActionBar").classList.add("hidden");
    document.getElementById("cropperWrap").classList.add("hidden");
    document.getElementById("dropHint").classList.add("hidden");
    // Switch indicator to MobileNetV3 Live Preview mode!
    currentMode = "fast";
    document.querySelectorAll(".mode-btn").forEach((b) => b.classList.toggle("active", b.dataset.mode === "fast"));

    liveTimer = setInterval(async () => {
      if (liveBusy || !liveStream || vid.readyState < 2) return;
      liveBusy = true;
      try {
        const c = document.createElement("canvas");
        c.width = 256;
        c.height = 256;
        const ctx = c.getContext("2d");
        const s = Math.min(vid.videoWidth, vid.videoHeight);
        ctx.drawImage(vid, (vid.videoWidth - s) / 2, (vid.videoHeight - s) / 2, s, s, 0, 0, 256, 256);
        const blob = await new Promise((res) => c.toBlob(res, "image/jpeg", 0.85));
        const fd = new FormData();
        fd.append("file", blob, "live_frame.jpg");
        fd.append("mode", "fast"); // Strictly MobileNetV3-Large FP32 during live camera preview!
        fd.append("tau", currentTau.toFixed(2));
        const resp = await fetch("/api/predict", { method: "POST", body: fd });
        if (resp.ok) {
          const data = await resp.json();
          const pill = document.getElementById("liveStatusPill");
          if (data.ood_gate && data.ood_gate.ood_rejected) {
            pill.className = "badge danger";
            pill.textContent = currentLang === "bn" ? "🚫 পাতা শনাক্ত হয়নি — গোলাপ পাতার দিকে ধরুন" : "🚫 No rose leaf detected — aim at a leaf";
          } else if (data.safety_gate.abstain) {
            pill.className = "badge amber";
            pill.textContent = currentLang === "bn"
              ? `⚡ MobileNetV3 প্রিভিউ: অনিশ্চিত (${data.inference.calibrated_confidence}%) — স্থির ও ছায়ায় ধরুন`
              : `⚡ MobileNetV3 Preview: Uncertain (${data.inference.calibrated_confidence}%) — hold steady in shade`;
          } else {
            pill.className = "badge safe";
            pill.textContent = `⚡ MobileNetV3 প্রিভিউ: ${currentLang === "bn" ? data.advisory.name_bn : data.advisory.name_en} (${data.inference.calibrated_confidence}%) • ${data.inference.latency_ms} ms`;
          }
        }
      } catch (_) {}
      liveBusy = false;
    }, 1400);
  } catch (err) {
    document.getElementById("cameraInput").click();
  }
}

async function captureLiveForDeepConfirm() {
  const vid = document.getElementById("liveVideo");
  if (!liveStream || vid.readyState < 2) return;
  const c = document.createElement("canvas");
  c.width = vid.videoWidth || 640;
  c.height = vid.videoHeight || 480;
  c.getContext("2d").drawImage(vid, 0, 0, c.width, c.height);
  const blob = await new Promise((res) => c.toBlob(res, "image/jpeg", 0.92));
  stopLiveCamera();
  // Automatically switch to Calibrated Top-3 Ensemble for final confirmation!
  currentMode = "ensemble";
  document.querySelectorAll(".mode-btn").forEach((b) => b.classList.toggle("active", b.dataset.mode === "ensemble"));
  loadImageFile(blob, "live_capture.jpg");
}

function stopLiveCamera() {
  if (liveTimer) { clearInterval(liveTimer); liveTimer = null; }
  if (liveStream) {
    liveStream.getTracks().forEach((t) => t.stop());
    liveStream = null;
  }
  const wrap = document.getElementById("liveCamWrap");
  if (wrap) wrap.classList.add("hidden");
}

async function selectSample(sample) {
  const res = await fetch(`/samples/${sample.file}`);
  const blob = await res.blob();
  loadImageFile(blob, sample.file);
}

function renderSamples() {
  const strip = document.getElementById("samplesStrip");
  strip.innerHTML = "";
  samplesCache.forEach((s) => {
    const div = document.createElement("button");
    div.type = "button";
    div.className = `sample-chip ${s.type === "field" ? "field" : ""}`;
    div.innerHTML = `<img src="/samples/${s.file}" alt="${s.label}" loading="lazy" /><small>${
      currentLang === "bn" ? s.label_bn : (s.type === "field" ? "☀️ " : "") + s.label
    }</small>`;
    div.onclick = () => selectSample(s);
    strip.appendChild(div);
  });
}

async function runDiagnosis() {
  if (!currentBlob) return;
  const btn = document.getElementById("btnAnalyze");
  const txt = document.getElementById("btnAnalyzeTxt");
  btn.disabled = true;
  txt.innerHTML = `<span class="loader"></span> ${currentLang === "bn" ? "বিশ্লেষণ চলছে..." : "Screening leaf..."}`;

  try {
    const fd = new FormData();
    fd.append("file", currentBlob, currentFilename);
    fd.append("mode", currentMode);
    fd.append("tau", currentTau.toFixed(2));
    const res = await fetch("/api/predict", { method: "POST", body: fd });
    if (!res.ok) throw new Error(await res.text());
    lastResult = await res.json();
    renderDiagnosis(lastResult);
    if (currentView === "lab") runCompareAll();
  } catch (err) {
    alert("Error running ONNX model: " + err.message);
  } finally {
    btn.disabled = false;
    txt.textContent = UI_TEXT[currentLang].btnAnalyzeTxt;
  }
}

function renderDiagnosis(data) {
  document.getElementById("emptyResultCard").classList.add("hidden");
  document.getElementById("resultCard").classList.remove("hidden");

  const { quality, inference, safety_gate, advisory } = data;
  const bn = currentLang === "bn";

  // Quality strip
  document.getElementById("sceneBadge").textContent = bn ? quality.scene_label_bn : quality.scene_label_en;
  document.getElementById("qGlareVal").textContent = `${quality.glare_pct}%`;
  document.getElementById("qBlurVal").textContent = quality.sharpness >= 55 ? `${quality.sharpness} ✓` : `${quality.sharpness} !`;
  document.getElementById("qLeafVal").textContent = `${quality.foliage_pct}%`;
  document.getElementById("qSpeedVal").textContent = `${inference.latency_ms} ms`;

  const warnDiv = document.getElementById("qualityWarnings");
  warnDiv.innerHTML = "";
  const warns = bn ? quality.warnings_bn : quality.warnings_en;
  warns.forEach((w) => {
    const el = document.createElement("div");
    el.className = "alert-box alert-warn";
    el.textContent = w;
    warnDiv.appendChild(el);
  });

  // Main Result Hero (Handle Open-Set Non-Leaf / OOD Rejection FIRST!)
  const hero = document.getElementById("resultHero");
  const ood = data.ood_gate || { ood_rejected: false, reasons_bn: [], reasons_en: [], max_logit: 0, ood_threshold: 0 };
  const isOod = !!ood.ood_rejected;
  const isHealthy = !isOod && inference.prediction === "Fresh Leaf";
  hero.className = "result-hero " + (isOod ? "disease" : safety_gate.abstain ? "abstain" : isHealthy ? "healthy" : "disease");

  const pill = document.getElementById("safetyPill");
  pill.className = "badge " + (isOod ? "danger" : safety_gate.abstain ? "amber" : isHealthy ? "safe" : "rose");
  pill.textContent = bn ? safety_gate.decision_bn : safety_gate.decision_en;

  if (isOod) {
    document.getElementById("predDiseaseName").textContent = bn
      ? "এটি গোলাপ পাতার ছবি নয়!"
      : "Not a Rose Leaf (Non-Leaf Image)";
    document.getElementById("predPathogen").textContent = bn
      ? `ওপেন-সেট OOD গার্ড সক্রিয় • Max-Logit: ${ood.max_logit} (সীমা ${ood.ood_threshold}) • কৃত্রিম রঙ: ${quality.artificial_hue_pct || 0}%`
      : `Open-Set OOD Guard Triggered • Max-Logit: ${ood.max_logit} (min ${ood.ood_threshold}) • Artificial hue: ${quality.artificial_hue_pct || 0}%`;
    document.getElementById("confValue").textContent = bn ? "প্রত্যাখ্যাত (OOD)" : "Rejected (OOD)";
    const fill = document.getElementById("confBarFill");
    fill.style.width = "100%";
    fill.style.background = "#b91c1c";
    document.getElementById("confMetaRow").innerHTML = `
      <span>Closed-set Softmax (${inference.prediction} ${inference.calibrated_confidence.toFixed(1)}%) <b>suppressed by OOD Gate</b></span>
      <span>Energy: <b>${ood.energy_score}</b></span>
    `;

    const absBox = document.getElementById("abstainBox");
    absBox.className = "alert-box alert-danger";
    absBox.classList.remove("hidden");
    const reasons = (bn ? ood.reasons_bn : ood.reasons_en).join(" ");
    absBox.innerHTML = bn
      ? `🚫 <strong>ভুয়া রোগ দেখানো বন্ধ করা হয়েছে:</strong> ${reasons} অনুগ্রহ করে ল্যাপটপ, স্ক্রিনশট বা অন্য বস্তুর বদলে <strong>একটি আসল গোলাপ পাতার স্পষ্ট ক্লোজ-আপ ছবি</strong> দিন।`
      : `🚫 <strong>False Diagnosis Blocked:</strong> ${reasons} Standard 7-class classifiers force non-leaf photos (laptops, screenshots, faces) into a disease class — our OOD Energy + Botanical Chroma Guard blocked this. Please upload a clear single rose leaf photo.`;

    document.getElementById("viralBox").classList.add("hidden");
    document.getElementById("advisorySection").classList.add("hidden");
  } else if (safety_gate.abstain) {
    // Safety-First Abstention: NEVER display a big bold disease name or spray advice when uncertain (< tau)!
    document.getElementById("advisorySection").classList.add("hidden");
    document.getElementById("viralBox").classList.add("hidden");
    document.getElementById("predDiseaseName").textContent = bn
      ? "নিশ্চিত হওয়া যায়নি — আবার ছবি তুলুন"
      : "Uncertain — Please Retake Photo";
    document.getElementById("predPathogen").textContent = bn
      ? `কনফিডেন্স থ্রেশহোল্ড τ=${Math.round(safety_gate.tau * 100)}%-এর নিচে • ${inference.model_name_bn}`
      : `Calibrated confidence below safety gate τ=${Math.round(safety_gate.tau * 100)}% • ${inference.model_name}`;

    const conf = inference.calibrated_confidence;
    document.getElementById("confValue").textContent = `${conf.toFixed(2)}%`;
    const fill = document.getElementById("confBarFill");
    fill.style.width = `${Math.min(100, conf)}%`;
    fill.style.background = "#d97706";
    document.getElementById("confMetaRow").innerHTML = `
      <span>Raw: ${inference.raw_confidence.toFixed(2)}% → Calibrated (T*=${inference.t_star}): <b>${conf.toFixed(2)}%</b> • Max-Logit: ${ood.max_logit}</span>
      <span>Realme 10 Est: <b>${inference.realme_ms} ms</b></span>
    `;

    const absBox = document.getElementById("abstainBox");
    absBox.className = "alert-box alert-warn";
    absBox.classList.remove("hidden");
    absBox.innerHTML = bn
      ? `⚠️ <strong>নিরাপত্তা গেট সক্রিয় (${conf.toFixed(1)}% &lt; τ=${Math.round(safety_gate.tau * 100)}%):</strong> ভুল রোগ বা ভুল 'সুস্থ' বলা ঠেকাতে কোনো রোগের নাম বা ওষুধ দেখানো হয়নি। অনুগ্রহ করে ১টি পাতা হাতের ছায়ায় ধরে স্পষ্ট ছবি তুলুন অথবা <strong>১৬১২৩</strong> কৃষি কল সেন্টারে কথা বলুন।`
      : `⚠️ <strong>Selective Abstention Active (${conf.toFixed(1)}% &lt; τ=${Math.round(safety_gate.tau * 100)}%):</strong> Disease name &amp; spray steps are intentionally withheld to prevent false-healthy or wrong-spray mistakes. Shade one single leaf and retake, or call DAE Hotline <strong>16123</strong>.`;
  } else {
    document.getElementById("advisorySection").classList.remove("hidden");
    document.getElementById("predDiseaseName").textContent = bn ? advisory.name_bn : advisory.name_en;
    document.getElementById("predPathogen").textContent = `${bn ? advisory.pathogen_bn : advisory.pathogen_en} • ${
      bn ? inference.model_name_bn : inference.model_name
    }`;

    const conf = inference.calibrated_confidence;
    document.getElementById("confValue").textContent = `${conf.toFixed(2)}%`;
    const fill = document.getElementById("confBarFill");
    fill.style.width = `${Math.min(100, conf)}%`;
    fill.style.background = isHealthy ? "#15803d" : "#b83b5e";

    document.getElementById("confMetaRow").innerHTML = `
      <span>Raw: ${inference.raw_confidence.toFixed(2)}% → Calibrated (T*=${inference.t_star}): <b>${conf.toFixed(2)}%</b> • Max-Logit: ${ood.max_logit}</span>
      <span>Realme 10 Est: <b>${inference.realme_ms} ms</b></span>
    `;

    const absBox = document.getElementById("abstainBox");
    absBox.className = "alert-box alert-warn";
    if (safety_gate.glare_fresh_caution) {
      absBox.classList.remove("hidden");
      absBox.innerHTML = bn
        ? `☀️ <strong>কড়া রোদ সতর্কতা:</strong> খোলা রোদের ঝলকানিতে পাউডারি মিলডিউ অনেক সময় সুস্থ পাতার মতো দেখায়। নিশ্চিত হতে হাতের ছায়ায় আরেকবার স্ক্যান করুন।`
        : `☀️ <strong>Midday Glare Caution:</strong> Thin white Powdery Mildew can look like sun glare on healthy leaves outdoors. Shade the leaf and rescan to confirm.`;
    } else {
      absBox.classList.add("hidden");
    }

    // Viral no-fungicide alert on Rose Mosaic
    const viralBox = document.getElementById("viralBox");
    if (inference.prediction === "Rose Mosaic") {
      viralBox.classList.remove("hidden");
      viralBox.innerHTML = bn
        ? "🚫 <strong>টাকা বাঁচান — কোনো ছত্রাকনাশক স্প্রে করবেন না!</strong> রোজ মোজাইক একটি ভাইরাস রোগ; কোনো স্প্রে দিয়ে ভাইরাস সারে না।"
        : "🚫 <strong>Save Your Money — Do NOT Spray Fungicides!</strong> Rose Mosaic is viral and cannot be cured by chemical sprays.";
    } else {
      viralBox.classList.add("hidden");
    }

    // Care Advisory
    document.getElementById("spreadRiskText").textContent = bn ? advisory.spread_risk_bn : advisory.spread_risk_en;
    const list = document.getElementById("careStepsList");
    list.innerHTML = "";
    (bn ? advisory.immediate_steps_bn : advisory.immediate_steps_en).forEach((step, idx) => {
      const li = document.createElement("li");
      li.innerHTML = `<span class="care-num">${idx + 1}</span><span>${step}</span>`;
      list.appendChild(li);
    });
    document.getElementById("daeGuidanceText").textContent = bn ? advisory.dae_guidance_bn : advisory.dae_guidance_en;
    document.getElementById("chemWarnText").textContent = "🛡️ " + (bn ? advisory.chemical_warning_bn : advisory.chemical_warning_en);
  }

  // Sync Adaptation dropdown default
  const adaptSel = document.getElementById("adaptLabel");
  if (adaptSel) adaptSel.value = inference.prediction;

  // 7-class probability bars
  const pBox = document.getElementById("probBarsContainer");
  pBox.innerHTML = "";
  const entries = Object.entries(inference.calibrated_probs).sort((a, b) => b[1] - a[1]);
  entries.forEach(([cls, pct]) => {
    const isTop = cls === inference.prediction;
    const row = document.createElement("div");
    row.className = "prob-row";
    row.innerHTML = `
      <span style="font-weight:${isTop ? 700 : 500};">${cls}</span>
      <div class="bar-track" style="height:8px;"><div class="bar-fill" style="width:${pct}%; background:${isTop ? "var(--emerald)" : "#9cb8a8"};"></div></div>
      <strong style="text-align:right;">${pct.toFixed(1)}%</strong>
    `;
    pBox.appendChild(row);
  });
}

function speakBangla() {
  if (!lastResult) return;
  if (!("speechSynthesis" in window)) {
    alert("Your browser does not support voice synthesis.");
    return;
  }
  window.speechSynthesis.cancel();
  const text = lastResult.safety_gate.ood_rejected
    ? "সতর্কতা! এটি গোলাপ পাতার ছবি নয়। অনুগ্রহ করে একটি আসল গোলাপ পাতার স্পষ্ট ছবি তুলুন।"
    : lastResult.safety_gate.abstain
    ? "সতর্কতা! মডেলটি এই ছবিতে পুরোপুরি নিশ্চিত হতে পারেনি। অনুগ্রহ করে পাতাটি হাতের ছায়ায় ধরে আবার স্পষ্ট করে ছবি তুলুন, অথবা ১৬১২৩ কৃষি কল সেন্টারে যোগাযোগ করুন।"
    : lastResult.advisory.voice_bn;
  const utter = new SpeechSynthesisUtterance(text);
  const voices = window.speechSynthesis.getVoices();
  const bnVoice = voices.find((v) => v.lang.toLowerCase().startsWith("bn"));
  if (bnVoice) utter.voice = bnVoice;
  utter.lang = bnVoice ? bnVoice.lang : "bn-BD";
  utter.rate = 0.96;
  window.speechSynthesis.speak(utter);
}

async function loadLiveXAI() {
  if (!currentBlob) return;
  const btn = document.getElementById("btnQuickXAI");
  const oldTxt = btn.textContent;
  btn.disabled = true;
  btn.textContent = "⏳ XAI...";
  try {
    const fd = new FormData();
    fd.append("file", currentBlob, currentFilename);
    if (lastResult) fd.append("target_class", lastResult.inference.prediction);
    const res = await fetch("/api/explain", { method: "POST", body: fd });
    const xai = await res.json();
    document.getElementById("quickXaiPanel").classList.remove("hidden");
    document.getElementById("xaiOverlayImg").src = xai.overlay_png;
    document.getElementById("quickXaiMeta").textContent = `${xai.compute_ms} ms • σ=15 Blur`;
    document.getElementById("xaiDelDrop").textContent = `-${xai.top20_deletion_drop_pct}%`;
    document.getElementById("xaiBorderE").textContent = `${xai.outer_10pct_border_energy_pct}%`;
    document.getElementById("xaiCornerE").textContent = `${xai.top_left_corner_energy_pct}%`;
    document.getElementById("xaiExplainText").textContent =
      currentLang === "bn"
        ? `লাল-হলুদ অংশগুলো দেখে AI '${xai.target_class}' শনাক্ত করেছে। এই ২০% জায়গা ঝাপসা করলে কনফিডেন্স ${xai.base_confidence_pct}% থেকে কমে ${xai.after_top20_deletion_pct}% হয় (প্রকৃত রোগের দাগে ফোকাসের প্রমাণ!)।`
        : `Warm red/yellow regions drove the '${xai.target_class}' prediction. Blurring those top 20% pixels drops confidence from ${xai.base_confidence_pct}% to ${xai.after_top20_deletion_pct}% (live deletion faithfulness proof).`;
  } finally {
    btn.disabled = false;
    btn.textContent = oldTxt;
  }
}

async function runCompareAll() {
  if (!currentBlob) return;
  const btn = document.getElementById("btnCompareAll");
  btn.disabled = true;
  btn.textContent = "⏳ Running 4 Models + Ensemble...";
  try {
    const fd = new FormData();
    fd.append("file", currentBlob, currentFilename);
    fd.append("tau", currentTau.toFixed(2));
    const res = await fetch("/api/compare", { method: "POST", body: fd });
    const data = await res.json();

    const cons = document.getElementById("compareConsensus");
    cons.classList.remove("hidden");
    cons.className = "alert-box " + (data.consensus.agree >= 3 ? "alert-safe" : "alert-warn");
    cons.innerHTML = `<strong>Cross-Family Consensus (${data.consensus.agree}/${data.consensus.total} architectures agree):</strong> ${data.consensus.label} (${data.consensus.label_bn})`;

    const tbody = document.getElementById("compareTableBody");
    tbody.innerHTML = "";
    data.models.forEach((m) => {
      const tr = document.createElement("tr");
      if (m.model_id === "ensemble") tr.style.background = "#edf7f2";
      tr.innerHTML = `
        <td><strong>${m.model_name}</strong></td>
        <td>${m.family}</td>
        <td>${m.size_mb} MB</td>
        <td><b>${m.latency_ms} ms</b></td>
        <td>${m.realme_ms} ms</td>
        <td><strong>${m.prediction}</strong></td>
        <td>${m.raw_confidence.toFixed(2)}%</td>
        <td><b>${m.calibrated_confidence.toFixed(2)}%</b></td>
        <td><span class="badge ${m.abstain ? "amber" : "safe"}">${m.abstain ? "ABSTAIN" : "PASS"}</span></td>
      `;
      tbody.appendChild(tr);
    });
  } finally {
    btn.disabled = false;
    btn.textContent = "⚡ Run All 5 Live on Current Leaf";
  }
}

/* Offline Field Diary (localStorage) + Automatic Outbreak Alert */
function getDiary() {
  try { return JSON.parse(localStorage.getItem("roseguard_diary_v1") || "[]"); } catch { return []; }
}

function saveToDiary() {
  if (!lastResult) return;
  const plot = document.getElementById("plotNameInput").value.trim() || (currentLang === "bn" ? "বিরুলিয়া বেড-১" : "Birulia Bed-1");
  const list = getDiary();
  list.unshift({
    ts: new Date().toLocaleString(),
    plot,
    disease: lastResult.inference.prediction,
    disease_bn: lastResult.advisory.name_bn,
    conf: lastResult.inference.calibrated_confidence,
    abstain: lastResult.safety_gate.abstain,
  });
  localStorage.setItem("roseguard_diary_v1", JSON.stringify(list.slice(0, 30)));
  renderDiary();
}

function clearDiary() {
  localStorage.removeItem("roseguard_diary_v1");
  renderDiary();
}

function renderDiary() {
  const list = getDiary();
  const box = document.getElementById("diaryList");
  const alertEl = document.getElementById("outbreakAlert");
  if (!list.length) {
    alertEl.classList.add("hidden");
    box.textContent =
      currentLang === "bn"
        ? "এখনো কোনো স্ক্যান সংরক্ষণ করা হয়নি। রোগ শনাক্ত করার পর “ডায়েরিতে সেভ করুন” চাপুন।"
        : "No field scans logged yet. Run a diagnosis and click 'Save to Diary'.";
    return;
  }

  // Check outbreak alert: >=2 contagious fungal cases in same plot!
  const fungal = new Set(["Black Spot", "Downy Mildew", "Powdery Mildew", "Rose Rust"]);
  const plotCounts = {};
  list.forEach((item) => {
    if (fungal.has(item.disease) && !item.abstain) {
      plotCounts[item.plot] = (plotCounts[item.plot] || 0) + 1;
    }
  });
  const hotPlot = Object.entries(plotCounts).find(([, c]) => c >= 2);
  if (hotPlot) {
    alertEl.classList.remove("hidden");
    alertEl.innerHTML =
      currentLang === "bn"
        ? `🚨 <strong>বাগান ছড়িয়ে পড়ার সতর্কতা!</strong> "${hotPlot[0]}"-এ ${hotPlot[1]}টি ছত্রাকজনিত পাতা ধরা পড়েছে — আজই পুরো বেড পরীক্ষা করুন ও ১৬১২৩-এ পরামর্শ নিন!`
        : `🚨 <strong>Nursery Outbreak Alert:</strong> ${hotPlot[1]} contagious fungal cases logged in "${hotPlot[0]}" — scout the entire bed today!`;
  } else {
    alertEl.classList.add("hidden");
  }

  box.innerHTML = list
    .map(
      (item) => `
      <div class="diary-item">
        <div>
          <strong>${currentLang === "bn" ? item.disease_bn : item.disease}</strong>
          <div style="font-size:0.74rem; color:var(--muted);">📍 ${item.plot} • ${item.ts}</div>
        </div>
        <span class="badge ${item.abstain ? "amber" : item.disease === "Fresh Leaf" ? "safe" : "rose"}">
          ${item.abstain ? "ABSTAIN" : item.conf.toFixed(1) + "%"}
        </span>
      </div>`
    )
    .join("");
}

/* Cross-Site Adaptation Collector */
async function submitAdaptationSample() {
  if (!currentBlob) {
    alert("Please upload or select a rose leaf image first.");
    return;
  }
  const fd = new FormData();
  fd.append("file", currentBlob, currentFilename);
  fd.append("confirmed_label", document.getElementById("adaptLabel").value);
  fd.append("predicted_label", lastResult ? lastResult.inference.prediction : "");
  fd.append("nursery_location", document.getElementById("adaptSite").value);
  fd.append("notes", document.getElementById("adaptNotes").value);

  const res = await fetch("/api/feedback", { method: "POST", body: fd });
  const data = await res.json();
  const msg = document.getElementById("adaptFeedbackMsg");
  msg.style.color = data.status === "saved" ? "var(--safe)" : "var(--amber)";
  msg.textContent = currentLang === "bn" ? data.message_bn : data.message_en;
  renderAdaptationStats(data.stats);
}

async function loadAdaptationStats() {
  const res = await fetch("/api/feedback/stats");
  renderAdaptationStats(await res.json());
}

function renderAdaptationStats(stats) {
  const pct20 = Math.min(100, (stats.total_queued / stats.targets.tier_20pct_recommended) * 100);
  document.getElementById("adaptStatsBox").innerHTML = `
    <div style="margin-bottom:8px;">
      <strong>Collected Unique Field Leaves (SHA-256 Verified):</strong>
      <span style="font-size:1.15rem; color:var(--emerald-dark); font-weight:800;"> ${stats.total_queued} / ${stats.targets.tier_20pct_recommended}</span>
    </div>
    <div class="bar-track" style="margin-bottom:6px;"><div class="bar-fill" style="width:${pct20}%; background:var(--emerald);"></div></div>
    <div style="font-size:0.75rem; color:var(--muted); margin-bottom:10px;">
      Milestones: 5% = 155 (FH% warning) • 10% = 312 • <strong>20% = 629 (Recommended + 420 Replay Buffer)</strong>
    </div>
    <div style="display:flex; gap:6px; flex-wrap:wrap;">
      ${Object.entries(stats.by_class)
        .map(([k, v]) => `<span class="badge">${k}: ${v}</span>`)
        .join("")}
    </div>
  `;
}

/* Paper Telemetry Charts */
let paperLoaded = false;
async function loadPaperMetrics() {
  if (paperLoaded) return;
  paperLoaded = true;
  const res = await fetch("/api/paper-metrics");
  const pm = await res.json();

  const accEl = document.getElementById("chartAccuracy");
  accEl.innerHTML = pm.models_benchmark
    .map(
      (m) => `
    <div class="chart-row">
      <div><strong>${m.name}</strong><div style="font-size:0.68rem; color:var(--muted);">${m.forgetting} pp forget</div></div>
      <div class="multi-bar">
        <div class="mini-bar-wrap"><div class="mini-bar" style="width:${m.internal}%; background:#0F4C3A;"></div><span>${m.internal}%</span></div>
        <div class="mini-bar-wrap"><div class="mini-bar" style="width:${m.ext284}%; background:#B83B5E;"></div><span>${m.ext284}%</span></div>
        <div class="mini-bar-wrap"><div class="mini-bar" style="width:${m.extc2_20pct}%; background:#2563EB;"></div><span>${m.extc2_20pct}%</span></div>
      </div>
    </div>`
    )
    .join("");

  const latEl = document.getElementById("chartLatency");
  latEl.innerHTML = pm.models_benchmark
    .filter((m) => m.fp32_ms !== null)
    .map((m) => {
      const w1 = (m.fp32_ms / 260) * 100;
      const w2 = (m.int8_ms / 260) * 100;
      const faster = m.int8_ms < m.fp32_ms;
      return `
      <div class="chart-row">
        <div><strong>${m.name}</strong><div style="font-size:0.68rem; color:${faster ? "var(--safe)" : "var(--danger)"};">${
        faster ? (m.fp32_ms / m.int8_ms).toFixed(2) + "× faster" : (m.int8_ms / m.fp32_ms).toFixed(2) + "× slower"
      }</div></div>
        <div class="multi-bar">
          <div class="mini-bar-wrap"><div class="mini-bar" style="width:${w1}%; background:#0F4C3A;"></div><span>${m.fp32_ms} ms</span></div>
          <div class="mini-bar-wrap"><div class="mini-bar" style="width:${w2}%; background:#D97706;"></div><span>${m.int8_ms} ms</span></div>
        </div>
      </div>`;
    })
    .join("");
}

let stampsLoaded = false;
async function loadModelStamps() {
  if (stampsLoaded) return;
  stampsLoaded = true;
  const res = await fetch("/api/model-stamps");
  const stamps = await res.json();
  document.getElementById("stampsContainer").innerHTML = stamps
    .map(
      (s) => `
    <div style="background:var(--surface-soft); border-radius:11px; padding:11px 13px; margin-bottom:10px; font-size:0.8rem;">
      <div style="display:flex; justify-content:space-between; flex-wrap:wrap; gap:6px;">
        <strong>🔐 ${s.file} (${s.size_mb} MB)</strong>
        <span class="badge safe">SHA-256: ${s.sha256_short}...</span>
      </div>
      <div style="color:var(--emerald-dark); margin-top:4px;"><b>Domain:</b> ${s.domain}</div>
      <div style="margin-top:2px;"><b>DocString:</b> ${s.doc_string}</div>
    </div>`
    )
    .join("");
}

/* Init & Event Listeners */
window.addEventListener("DOMContentLoaded", async () => {
  if ("serviceWorker" in navigator) {
    navigator.serviceWorker.register("/sw.js").catch(() => {});
  }

  const dz = document.getElementById("dropzone");
  ["dragenter", "dragover"].forEach((ev) =>
    dz.addEventListener(ev, (e) => {
      e.preventDefault();
      dz.classList.add("dragover");
    })
  );
  ["dragleave", "drop"].forEach((ev) =>
    dz.addEventListener(ev, (e) => {
      e.preventDefault();
      dz.classList.remove("dragover");
    })
  );
  dz.addEventListener("drop", (e) => {
    const f = e.dataTransfer.files[0];
    if (f) loadImageFile(f, f.name);
  });

  ["cameraInput", "galleryInput"].forEach((id) => {
    document.getElementById(id).addEventListener("change", (e) => {
      const f = e.target.files[0];
      if (f) loadImageFile(f, f.name);
    });
  });

  try {
    const [hRes, sRes] = await Promise.all([fetch("/api/health"), fetch("/api/samples")]);
    const h = await hRes.json();
    document.getElementById("ortStatusBadge").textContent = `● ONNX Runtime ${h.ort_version} Live`;
    samplesCache = await sRes.json();
    renderSamples();
  } catch (e) {
    document.getElementById("ortStatusBadge").textContent = "● Offline Cache";
  }

  renderDiary();
  initCropperEvents();
});
