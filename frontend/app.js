/* RoseGuard BD — Clean Minimalist English-First UI + Optional Concise Bangla Toggle */

let currentLang = "en"; // Clean English default for academic & general users; 1-click বাংলা toggle!
let currentView = "farmer";
let currentMode = "ensemble"; // Calibrated Top-3 Soft-Voting Ensemble default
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

let cropImg = null;
let cropRect = { x: 0.15, y: 0.15, size: 0.65 };
let cropDragMode = null;
let cropDragStart = null;

const MODE_LABELS = {
  en: { ensemble: "Top-3 Ensemble", accurate: "Swin-Tiny", outdoor: "ConvNeXt", fast: "MobileNetV3" },
  bn: { ensemble: "Top-3 এনসেম্বল", accurate: "Swin-Tiny", outdoor: "ConvNeXt", fast: "MobileNetV3" },
};

const UI_TEXT = {
  en: {
    brandTitle: "RoseGuard BD",
    btnViewFarmer: "Scan",
    btnViewLab: "Lab",
    btnApkDownload: "📱 Android APK",
    pageTitle: "Rose Leaf Disease Screening",
    pageSub: "Calibrated Top-3 ONNX Ensemble · Best with one clear leaf in frame",
    dropMainText: "Upload or capture a rose leaf",
    dropSubText: "Drop an image here or use the buttons below",
    btnCamTxt: "📷 Take Photo",
    btnGalTxt: "🖼️ Gallery",
    btnLiveTxt: "📹 Live",
    btnLockLive: "Capture & Analyze",
    btnStopLive: "Close",
    btnOpenCrop: "✂️ Crop Leaf",
    btnResetCrop: "↩️ Original",
    cropHintTxt: "Drag box onto a single leaf or spot",
    cropSizeLbl: "Size",
    btnApplyCrop: "Apply Crop",
    btnCancelCrop: "Cancel",
    demoLabel: "Try a sample",
    btnAnalyzeTxt: "Diagnose Leaf",
    mEnsTitle: "🏆 Top-3 Ensemble",
    mAccTitle: "🎯 Swin-Tiny",
    mOutTitle: "☀️ ConvNeXt",
    mFastTitle: "⚡ MobileNetV3",
    tauLabel: "Safety Gate (τ)",
    emptyTitle: "Ready to analyze",
    emptyDesc: "Upload a rose leaf photo or tap a sample to view diagnosis and care steps.",
    confLabel: "Calibrated Confidence",
    btnQuickXAI: "🔬 Lesion XAI",
    btnVoice: "🔊 Voice (বাংলা)",
    quickXaiTitle: "Lesion Attention (XAI)",
    xaiOpacityLbl: "Opacity",
    stepsTitle: "Recommended Actions",
    btnSaveDiary: "📓 Save",
    probSummary: "📊 Class Probabilities (7 classes)",
    qualSummary: "☀️ Image Quality & Calibration Metrics",
    qGlareLbl: "Glare",
    qBlurLbl: "Sharpness",
    qLeafLbl: "Leaf Area",
    qSpeedLbl: "Latency",
    diaryTitle: "📓 Field Scan Log",
    btnClearDiary: "Clear",
    labMainTitle: "🔬 Researcher Lab & Benchmarks",
  },
  bn: {
    brandTitle: "গোলাপ-রক্ষক BD",
    btnViewFarmer: "স্ক্যান",
    btnViewLab: "ল্যাব",
    btnApkDownload: "📱 অফলাইন APK",
    pageTitle: "গোলাপ পাতার রোগ নির্ণয়",
    pageSub: "ক্যালিব্রেটেড Top-3 AI · ১টি স্পষ্ট পাতার ছবি দিন",
    dropMainText: "গোলাপ পাতার ছবি দিন",
    dropSubText: "ক্যামেরা বা গ্যালারি থেকে পাতার ছবি বাছুন",
    btnCamTxt: "📷 ছবি তুলুন",
    btnGalTxt: "🖼️ গ্যালারি",
    btnLiveTxt: "📹 লাইভ",
    btnLockLive: "ছবি লক ও পরীক্ষা",
    btnStopLive: "বন্ধ করুন",
    btnOpenCrop: "✂️ পাতা ক্রপ করুন",
    btnResetCrop: "↩️ আসল ছবি",
    cropHintTxt: "বক্সটি ১টি পাতার ওপর বসান",
    cropSizeLbl: "সাইজ",
    btnApplyCrop: "ক্রপ ও পরীক্ষা",
    btnCancelCrop: "বাতিল",
    demoLabel: "ডেমো পাতা দিয়ে দেখুন",
    btnAnalyzeTxt: "পাতা পরীক্ষা করুন",
    mEnsTitle: "🏆 Top-3 এনসেম্বল",
    mAccTitle: "🎯 Swin-Tiny",
    mOutTitle: "☀️ ConvNeXt",
    mFastTitle: "⚡ MobileNetV3",
    tauLabel: "সেফটি গেট (τ)",
    emptyTitle: "ফলাফল এখানে দেখাবে",
    emptyDesc: "বাম দিক থেকে পাতার ছবি দিন বা যেকোনো ডেমো পাতায় চাপুন।",
    confLabel: "ক্যালিব্রেটেড নিশ্চয়তা",
    btnQuickXAI: "🔬 রোগের জায়গা",
    btnVoice: "🔊 বাংলায় শুনুন",
    quickXaiTitle: "রোগের জায়গা (XAI)",
    xaiOpacityLbl: "স্বচ্ছতা",
    stepsTitle: "করণীয়",
    btnSaveDiary: "📓 সেভ",
    probSummary: "📊 ৭ ক্লাসের প্রোবাবিলিটি",
    qualSummary: "☀️ ছবির মান ও বিস্তারিত",
    qGlareLbl: "রোদের ঝলকানি",
    qBlurLbl: "ফোকাস",
    qLeafLbl: "সবুজ পাতা",
    qSpeedLbl: "সময়",
    diaryTitle: "📓 বাগানের লগ",
    btnClearDiary: "মুছুন",
    labMainTitle: "🔬 গবেষক ল্যাব ও বেঞ্চমার্ক",
  },
};

function updateSettingsSummary() {
  const mLabel = MODE_LABELS[currentLang][currentMode] || currentMode;
  const prefix = currentLang === "bn" ? "⚙️ মডেল ও সেটিংস" : "⚙️ Model & Threshold";
  const el = document.getElementById("settingsSummary");
  if (el) el.textContent = `${prefix} · ${mLabel} · τ = ${currentTau.toFixed(2)}`;
}

function setLang(lang) {
  currentLang = lang;
  document.documentElement.lang = lang;
  document.getElementById("btnLangEn").classList.toggle("active", lang === "en");
  document.getElementById("btnLangBn").classList.toggle("active", lang === "bn");
  const dict = UI_TEXT[lang];
  Object.entries(dict).forEach(([id, txt]) => {
    const el = document.getElementById(id);
    if (el) el.textContent = txt;
  });
  const daeLine = document.getElementById("daeShortLine");
  if (daeLine) {
    daeLine.innerHTML =
      lang === "bn"
        ? `🏛️ কৃষি পরামর্শ: DAE হটলাইন <a href="tel:16123"><strong>১৬১২৩</strong></a>`
        : `🏛️ Need help? DAE Hotline <a href="tel:16123"><strong>16123</strong></a>`;
  }
  updateSettingsSummary();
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
    document.getElementById("labSection").scrollIntoView({ behavior: "smooth", block: "start" });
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
  updateSettingsSummary();
  if (currentBlob && lastResult) runDiagnosis();
}

function onTauChange(val) {
  currentTau = parseFloat(val);
  document.getElementById("tauVal").textContent = `${currentTau.toFixed(2)} (${Math.round(currentTau * 100)}%)`;
  updateSettingsSummary();
  if (lastResult) {
    const oodRej = !!(lastResult.ood_gate && lastResult.ood_gate.ood_rejected);
    const confRatio = lastResult.inference.calibrated_confidence / 100.0;
    lastResult.safety_gate.tau = currentTau;
    lastResult.safety_gate.abstain = oodRej || confRatio < currentTau;
    renderDiagnosis(lastResult);
  }
}

/* Preserve exact raw bytes for all normal photos (<= 4 MB) so Python PIL & Android APK v1.3 match bit-for-bit;
   only downscale huge > 4 MB raw camera files using high-quality antialiased smoothing. */
async function compressForMobileUpload(blob) {
  if (!blob || blob.size <= 4 * 1024 * 1024) return blob;
  try {
    const img = await new Promise((resolve, reject) => {
      const i = new Image();
      i.onload = () => resolve(i);
      i.onerror = reject;
      i.src = URL.createObjectURL(blob);
    });
    const maxSide = 1600;
    const scale = Math.min(1.0, maxSide / Math.max(img.naturalWidth, img.naturalHeight));
    const w = Math.max(224, Math.round(img.naturalWidth * scale));
    const h = Math.max(224, Math.round(img.naturalHeight * scale));
    const c = document.createElement("canvas");
    c.width = w;
    c.height = h;
    const ctx = c.getContext("2d");
    ctx.imageSmoothingEnabled = true;
    ctx.imageSmoothingQuality = "high";
    ctx.fillStyle = "#ffffff";
    ctx.fillRect(0, 0, w, h);
    ctx.drawImage(img, 0, 0, w, h);
    const out = await new Promise((res) => c.toBlob(res, "image/jpeg", 0.95));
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
  if (currentMode === "fast") {
    currentMode = "ensemble";
    document.querySelectorAll(".mode-btn").forEach((b) => b.classList.toggle("active", b.dataset.mode === "ensemble"));
    updateSettingsSummary();
  }
  runDiagnosis();
}

/* Interactive Touch + Mouse Leaf Cropper */
function openCropper() {
  const srcBlob = originalBlob || currentBlob;
  if (!srcBlob) return;
  const img = new Image();
  img.onload = () => {
    cropImg = img;
    const canvas = document.getElementById("cropCanvas");
    const maxW = Math.min(420, Math.max(220, document.getElementById("dropzone").clientWidth - 28));
    const maxH = 280;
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

  ctx.fillStyle = "rgba(8, 22, 16, 0.56)";
  ctx.fillRect(0, 0, c.width, cropRect.y);
  ctx.fillRect(0, cropRect.y + cropRect.size, c.width, c.height - (cropRect.y + cropRect.size));
  ctx.fillRect(0, cropRect.y, cropRect.x, cropRect.size);
  ctx.fillRect(cropRect.x + cropRect.size, cropRect.y, c.width - (cropRect.x + cropRect.size), cropRect.size);

  ctx.strokeStyle = "rgba(255, 255, 255, 0.35)";
  ctx.lineWidth = 1;
  for (let i = 1; i <= 2; i++) {
    const gx = cropRect.x + (cropRect.size * i) / 3;
    const gy = cropRect.y + (cropRect.size * i) / 3;
    ctx.beginPath(); ctx.moveTo(gx, cropRect.y); ctx.lineTo(gx, cropRect.y + cropRect.size); ctx.stroke();
    ctx.beginPath(); ctx.moveTo(cropRect.x, gy); ctx.lineTo(cropRect.x + cropRect.size, gy); ctx.stroke();
  }

  ctx.strokeStyle = "#34d399";
  ctx.lineWidth = 2.5;
  ctx.strokeRect(cropRect.x, cropRect.y, cropRect.size, cropRect.size);

  ctx.fillStyle = "#ffffff";
  ctx.strokeStyle = "#0f5c45";
  ctx.lineWidth = 2;
  [
    [cropRect.x, cropRect.y],
    [cropRect.x + cropRect.size, cropRect.y],
    [cropRect.x, cropRect.y + cropRect.size],
    [cropRect.x + cropRect.size, cropRect.y + cropRect.size],
  ].forEach(([cx, cy]) => {
    ctx.beginPath();
    ctx.arc(cx, cy, 6, 0, Math.PI * 2);
    ctx.fill();
    ctx.stroke();
  });
}

function onCropSizeSlide(pctVal) {
  const pct = parseInt(pctVal, 10);
  document.getElementById("cropSizeVal").textContent = `${pct}%`;
  const c = document.getElementById("cropCanvas");
  const minDim = Math.min(c.width, c.height);
  const cx = cropRect.x + cropRect.size / 2;
  const cy = cropRect.y + cropRect.size / 2;
  cropRect.size = Math.round((minDim * pct) / 100);
  cropRect.x = Math.round(cx - cropRect.size / 2);
  cropRect.y = Math.round(cy - cropRect.size / 2);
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

  const scaleCap = Math.min(1.0, 1600 / Math.max(1, sw, sh));
  const outW = Math.max(1, Math.round(sw * scaleCap));
  const outH = Math.max(1, Math.round(sh * scaleCap));
  const off = document.createElement("canvas");
  off.width = outW;
  off.height = outH;
  const octx = off.getContext("2d");
  octx.imageSmoothingEnabled = true;
  octx.imageSmoothingQuality = "high";
  octx.drawImage(cropImg, sx, sy, sw, sh, 0, 0, outW, outH);

  const croppedBlob = await new Promise((res) => off.toBlob(res, "image/png"));
  isCropped = true;
  loadImageFile(croppedBlob, "cropped_" + currentFilename.replace(/^cropped_/, "").replace(/\.\w+$/, ".png"), true);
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
      const d = Math.max(-dx, -dy);
      cropRect.size = o.size + d;
      cropRect.x = o.x + (o.size - cropRect.size);
      cropRect.y = o.y + (o.size - cropRect.size);
    } else if (cropDragMode === "ne") {
      const d = Math.max(dx, -dy);
      cropRect.size = o.size + d;
      cropRect.y = o.y + (o.size - cropRect.size);
    } else if (cropDragMode === "sw") {
      const d = Math.max(-dx, dy);
      cropRect.size = o.size + d;
      cropRect.x = o.x + (o.size - cropRect.size);
    }
    drawCropper();
    const pct = Math.round((cropRect.size / Math.min(c.width, c.height)) * 100);
    document.getElementById("cropSizeSlider").value = pct;
    document.getElementById("cropSizeVal").textContent = `${pct}%`;
  });

  const endDrag = () => { cropDragMode = null; cropDragStart = null; };
  c.addEventListener("pointerup", endDrag);
  c.addEventListener("pointercancel", endDrag);
}

/* Live Camera Preview (MobileNetV3 -> Top-3 Ensemble handoff) */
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
        fd.append("mode", "fast");
        fd.append("tau", currentTau.toFixed(2));
        const resp = await fetch("/api/predict", { method: "POST", body: fd });
        if (resp.ok) {
          const data = await resp.json();
          const pill = document.getElementById("liveStatusPill");
          if (data.ood_gate && data.ood_gate.ood_rejected) {
            pill.className = "pill pill-danger";
            pill.textContent = currentLang === "bn" ? "পাতা শনাক্ত হয়নি" : "No rose leaf detected";
          } else if (data.safety_gate.abstain) {
            pill.className = "pill pill-amber";
            pill.textContent = `Uncertain (${data.inference.calibrated_confidence.toFixed(0)}%)`;
          } else {
            pill.className = "pill pill-safe";
            pill.textContent = `${currentLang === "bn" ? data.advisory.name_bn : data.advisory.name_en} (${data.inference.calibrated_confidence.toFixed(0)}%)`;
          }
        }
      } catch (_) {}
      liveBusy = false;
    }, 1400);
  } catch {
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
  currentMode = "ensemble";
  document.querySelectorAll(".mode-btn").forEach((b) => b.classList.toggle("active", b.dataset.mode === "ensemble"));
  updateSettingsSummary();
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
  const res = await fetch(`/samples/${sample.file}?v=14`, { cache: "no-cache" });
  const blob = await res.blob();
  loadImageFile(blob, sample.file);
}

function renderSamples() {
  const strip = document.getElementById("samplesStrip");
  strip.innerHTML = "";
  samplesCache.forEach((s) => {
    const btn = document.createElement("button");
    btn.type = "button";
    btn.className = "sample-chip";
    const shortEn = s.label.replace("Leaf", "").replace("Birulia ", "").trim();
    const shortBn = s.label_bn.replace("বিরুলিয়া ", "").trim();
    btn.innerHTML = `<img src="/samples/${s.file}?v=14" alt="${s.label}" loading="lazy" /><small>${
      currentLang === "bn" ? shortBn : shortEn
    }</small>`;
    btn.onclick = () => selectSample(s);
    strip.appendChild(btn);
  });
}

async function runDiagnosis() {
  if (!currentBlob) return;
  const btn = document.getElementById("btnAnalyze");
  const txt = document.getElementById("btnAnalyzeTxt");
  btn.disabled = true;
  txt.innerHTML = `<span class="loader"></span> ${currentLang === "bn" ? "পরীক্ষা চলছে..." : "Analyzing..."}`;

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
    alert("Analysis error: " + err.message);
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
  const ood = data.ood_gate || { ood_rejected: false, reasons_bn: [], reasons_en: [], max_logit: 0, ood_threshold: 0 };
  const isOod = !!ood.ood_rejected;
  const isHealthy = !isOod && inference.prediction === "Fresh Leaf";

  // Quality metrics inside collapsed accordion
  document.getElementById("qGlareVal").textContent = `${quality.glare_pct}%`;
  document.getElementById("qBlurVal").textContent = `${Math.round(quality.sharpness)}`;
  document.getElementById("qLeafVal").textContent = `${quality.foliage_pct}%`;
  document.getElementById("qSpeedVal").textContent = `${Math.round(inference.latency_ms)} ms`;

  // Only show a compact warning banner if there is an actual glare/blur problem
  const warnDiv = document.getElementById("qualityWarnings");
  warnDiv.innerHTML = "";
  const warns = bn ? quality.warnings_bn : quality.warnings_en;
  if (warns.length > 0 && !isOod) {
    const el = document.createElement("div");
    el.className = "callout callout-warn";
    el.textContent = warns[0];
    warnDiv.appendChild(el);
  }

  // Hero state
  const hero = document.getElementById("resultHero");
  hero.className = "result-hero " + (isOod ? "ood" : safety_gate.abstain ? "abstain" : isHealthy ? "healthy" : "disease");

  const pill = document.getElementById("safetyPill");
  const mShort = MODE_LABELS[currentLang][inference.model_id] || inference.model_name;
  const agreeTxt = inference.agreement_total ? ` · ${inference.agreement_count}/${inference.agreement_total}` : "";
  document.getElementById("resultQuickMeta").textContent = `${mShort}${agreeTxt} · ${Math.round(inference.latency_ms)} ms`;

  const absBox = document.getElementById("abstainBox");
  const viralBox = document.getElementById("viralBox");
  const advSec = document.getElementById("advisorySection");
  const fill = document.getElementById("confBarFill");

  if (isOod) {
    pill.className = "pill pill-danger";
    pill.textContent = bn ? "গোলাপ পাতা নয়" : "Not a Rose Leaf";
    document.getElementById("predDiseaseName").textContent = bn ? "গোলাপ পাতা পাওয়া যায়নি" : "No Rose Leaf Detected";
    document.getElementById("predPathogen").textContent = bn
      ? "ওপেন-সেট OOD ফিল্টার সক্রিয়"
      : "Blocked by Open-Set OOD Gate";
    document.getElementById("confValue").textContent = "OOD";
    fill.style.width = "100%";
    fill.style.background = "#b91c1c";
    document.getElementById("confMetaRow").textContent = `Max-Logit: ${ood.max_logit} (min ${ood.ood_threshold}) · Closed-set prediction suppressed`;

    absBox.className = "callout callout-danger";
    absBox.classList.remove("hidden");
    absBox.textContent = bn
      ? "অনুগ্রহ করে ১টি আসল গোলাপ পাতার স্পষ্ট ছবি দিন।"
      : "Please upload a clear photo of a single rose leaf.";
    viralBox.classList.add("hidden");
    advSec.classList.add("hidden");
  } else if (safety_gate.abstain) {
    pill.className = "pill pill-amber";
    pill.textContent = bn ? "নিশ্চিত নয়" : "Uncertain";
    document.getElementById("predDiseaseName").textContent = bn ? "আবার চেষ্টা করুন" : "Uncertain — Retake or Crop";
    document.getElementById("predPathogen").textContent = bn
      ? `নিশ্চয়তা ${Math.round(safety_gate.tau * 100)}%-এর নিচে`
      : `Confidence below ${Math.round(safety_gate.tau * 100)}% safety threshold`;

    const conf = inference.calibrated_confidence;
    document.getElementById("confValue").textContent = `${conf.toFixed(1)}%`;
    fill.style.width = `${Math.min(100, conf)}%`;
    fill.style.background = "#d97706";
    document.getElementById("confMetaRow").textContent = `Raw: ${inference.raw_confidence.toFixed(1)}% → Calibrated: ${conf.toFixed(1)}% · Max-Logit: ${ood.max_logit}`;

    absBox.className = "callout callout-warn";
    absBox.classList.remove("hidden");
    absBox.innerHTML = bn
      ? `ভুল রোগ বলা ঠেকাতে ফলাফল স্থগিত রাখা হয়েছে। <button type="button" class="btn btn-outline btn-xs" style="margin-left:6px;" onclick="openCropper()">✂️ ১টি পাতা ক্রপ করুন</button>`
      : `Result withheld to prevent misdiagnosis. Crop onto one single leaf or retake in shade. <button type="button" class="btn btn-outline btn-xs" style="margin-left:6px;" onclick="openCropper()">✂️ Crop 1 Leaf</button>`;
    viralBox.classList.add("hidden");
    advSec.classList.add("hidden");
  } else {
    pill.className = "pill " + (isHealthy ? "pill-safe" : "pill-rose");
    pill.textContent = bn ? (isHealthy ? "সুস্থ" : "শনাক্ত হয়েছে") : (isHealthy ? "Healthy" : "Detected");
    document.getElementById("predDiseaseName").textContent = bn ? advisory.name_bn : advisory.name_en;
    document.getElementById("predPathogen").textContent = bn ? advisory.pathogen_bn : advisory.pathogen_en;

    const conf = inference.calibrated_confidence;
    document.getElementById("confValue").textContent = `${conf.toFixed(1)}%`;
    fill.style.width = `${Math.min(100, conf)}%`;
    fill.style.background = isHealthy ? "#15803d" : "#b83b5e";
    document.getElementById("confMetaRow").textContent = `Raw: ${inference.raw_confidence.toFixed(1)}% → Calibrated: ${conf.toFixed(1)}% · Max-Logit: ${ood.max_logit} · Realme 10: ${inference.realme_ms} ms`;

    if (safety_gate.glare_fresh_caution) {
      absBox.className = "callout callout-warn";
      absBox.classList.remove("hidden");
      absBox.textContent = bn
        ? "☀️ কড়া রোদে পাউডারি মিলডিউ ঢেকে যেতে পারে — ছায়ায় আরেকবার যাচাই করুন।"
        : "☀️ Bright glare detected — shade the leaf and rescan to rule out faint Powdery Mildew.";
    } else {
      absBox.classList.add("hidden");
    }

    if (inference.prediction === "Rose Mosaic") {
      viralBox.classList.remove("hidden");
      viralBox.textContent = bn
        ? "🚫 ভাইরাস রোগ — কোনো ছত্রাকনাশক স্প্রে করবেন না।"
        : "🚫 Viral infection — do not spray fungicides (no spray cures viruses).";
    } else {
      viralBox.classList.add("hidden");
    }

    // Show max 3 clean care steps (keeps card concise and readable!)
    advSec.classList.remove("hidden");
    document.getElementById("spreadRiskText").textContent = (bn ? advisory.spread_risk_bn : advisory.spread_risk_en).split("—")[0].trim();
    const list = document.getElementById("careStepsList");
    list.innerHTML = "";
    const steps = (bn ? advisory.immediate_steps_bn : advisory.immediate_steps_en).slice(0, 3);
    steps.forEach((step, idx) => {
      const li = document.createElement("li");
      li.innerHTML = `<span class="care-num">${idx + 1}</span><span>${step}</span>`;
      list.appendChild(li);
    });
    document.getElementById("daeGuidanceText").textContent = bn ? advisory.dae_guidance_bn : advisory.dae_guidance_en;
  }

  const adaptSel = document.getElementById("adaptLabel");
  if (adaptSel) adaptSel.value = inference.prediction;

  // 7-class probability bars
  const pBox = document.getElementById("probBarsContainer");
  pBox.innerHTML = "";
  Object.entries(inference.calibrated_probs)
    .sort((a, b) => b[1] - a[1])
    .forEach(([cls, pct]) => {
      const isTop = cls === inference.prediction;
      const row = document.createElement("div");
      row.className = "prob-row";
      row.innerHTML = `
        <span style="font-weight:${isTop ? 700 : 500};">${cls}</span>
        <div class="bar-track" style="height:6px;"><div class="bar-fill" style="width:${pct}%; background:${isTop ? "var(--emerald)" : "#b6c7be"};"></div></div>
        <strong style="text-align:right;">${pct.toFixed(1)}%</strong>
      `;
      pBox.appendChild(row);
    });
}

function speakBangla() {
  if (!lastResult || !("speechSynthesis" in window)) return;
  window.speechSynthesis.cancel();
  const text = lastResult.safety_gate.ood_rejected
    ? "সতর্কতা! এটি গোলাপ পাতার ছবি নয়। একটি আসল গোলাপ পাতার ছবি দিন।"
    : lastResult.safety_gate.abstain
    ? "মডেলটি নিশ্চিত নয়। পাতাটি ক্রপ করে বা ছায়ায় ধরে আবার ছবি তুলুন।"
    : lastResult.advisory.voice_bn;
  const utter = new SpeechSynthesisUtterance(text);
  const bnVoice = window.speechSynthesis.getVoices().find((v) => v.lang.toLowerCase().startsWith("bn"));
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
    document.getElementById("quickXaiMeta").textContent = `${xai.compute_ms} ms`;
    document.getElementById("xaiDelDrop").textContent = `-${xai.top20_deletion_drop_pct}%`;
    document.getElementById("xaiBorderE").textContent = `${xai.outer_10pct_border_energy_pct}%`;
    document.getElementById("xaiCornerE").textContent = `${xai.top_left_corner_energy_pct}%`;
    document.getElementById("xaiExplainText").textContent =
      currentLang === "bn"
        ? `লাল-হলুদ অংশ দেখে '${xai.target_class}' শনাক্ত হয়েছে (টপ-২০% ঝাপসা করলে কনফিডেন্স -${xai.top20_deletion_drop_pct}% কমে)।`
        : `Highlighted pixels drove '${xai.target_class}' (blurring top 20% drops confidence by ${xai.top20_deletion_drop_pct}%).`;
  } finally {
    btn.disabled = false;
    btn.textContent = oldTxt;
  }
}

async function runCompareAll() {
  if (!currentBlob) return;
  const btn = document.getElementById("btnCompareAll");
  btn.disabled = true;
  btn.textContent = "Running...";
  try {
    const fd = new FormData();
    fd.append("file", currentBlob, currentFilename);
    fd.append("tau", currentTau.toFixed(2));
    const res = await fetch("/api/compare", { method: "POST", body: fd });
    const data = await res.json();

    const cons = document.getElementById("compareConsensus");
    cons.classList.remove("hidden");
    cons.className = "callout " + (data.consensus.agree >= 3 ? "callout-safe" : "callout-warn");
    cons.innerHTML = `<strong>Consensus (${data.consensus.agree}/${data.consensus.total}):</strong> ${data.consensus.label}`;

    const tbody = document.getElementById("compareTableBody");
    tbody.innerHTML = "";
    data.models.forEach((m) => {
      const tr = document.createElement("tr");
      if (m.model_id === "ensemble") tr.style.background = "#eef7f2";
      const badgeCls = m.ood_rejected ? "pill-danger" : m.abstain ? "pill-amber" : "pill-safe";
      const badgeTxt = m.ood_rejected ? "OOD" : m.abstain ? "ABSTAIN" : "PASS";
      tr.innerHTML = `
        <td><strong>${m.model_name}</strong></td>
        <td>${m.family}</td>
        <td>${m.size_mb} MB</td>
        <td>${Math.round(m.latency_ms)} ms</td>
        <td>${m.realme_ms} ms</td>
        <td><strong>${m.prediction}</strong></td>
        <td>${m.raw_confidence.toFixed(1)}%</td>
        <td><strong>${m.calibrated_confidence.toFixed(1)}%</strong></td>
        <td><span class="pill ${badgeCls}">${badgeTxt}</span></td>
      `;
      tbody.appendChild(tr);
    });
  } finally {
    btn.disabled = false;
    btn.textContent = "Run All Models";
  }
}

/* Field Scan Log (localStorage) */
function getDiary() {
  try { return JSON.parse(localStorage.getItem("roseguard_diary_v1") || "[]"); } catch { return []; }
}

function quickSaveDiary() {
  if (!lastResult) return;
  const plot = document.getElementById("plotNameInput").value.trim() || "Bed-1";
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
  const btn = document.getElementById("btnSaveDiary");
  btn.textContent = currentLang === "bn" ? "✓ সেভ হয়েছে" : "✓ Saved";
  setTimeout(() => { btn.textContent = UI_TEXT[currentLang].btnSaveDiary; }, 1400);
}

function clearDiary() {
  localStorage.removeItem("roseguard_diary_v1");
  renderDiary();
}

function renderDiary() {
  const list = getDiary();
  const countPill = document.getElementById("diaryCountPill");
  if (countPill) countPill.textContent = String(list.length);
  const box = document.getElementById("diaryList");
  const alertEl = document.getElementById("outbreakAlert");
  if (!list.length) {
    alertEl.classList.add("hidden");
    box.textContent = currentLang === "bn" ? "কোনো স্ক্যান সেভ করা হয়নি।" : "No scans saved yet.";
    return;
  }

  const fungal = new Set(["Black Spot", "Downy Mildew", "Powdery Mildew", "Rose Rust"]);
  const plotCounts = {};
  list.forEach((item) => {
    if (fungal.has(item.disease) && !item.abstain) plotCounts[item.plot] = (plotCounts[item.plot] || 0) + 1;
  });
  const hotPlot = Object.entries(plotCounts).find(([, c]) => c >= 2);
  if (hotPlot) {
    alertEl.classList.remove("hidden");
    alertEl.textContent =
      currentLang === "bn"
        ? `🚨 সতর্কতা: "${hotPlot[0]}"-এ ${hotPlot[1]}টি ছত্রাকজনিত পাতা পাওয়া গেছে!`
        : `🚨 Outbreak Alert: ${hotPlot[1]} fungal cases logged in "${hotPlot[0]}" — inspect bed today.`;
  } else {
    alertEl.classList.add("hidden");
  }

  box.innerHTML = list
    .map(
      (item) => `
      <div class="diary-item">
        <div>
          <strong>${currentLang === "bn" ? item.disease_bn : item.disease}</strong>
          <div style="font-size:0.74rem; color:var(--muted);">${item.plot} · ${item.ts}</div>
        </div>
        <span class="pill ${item.abstain ? "pill-amber" : item.disease === "Fresh Leaf" ? "pill-safe" : "pill-rose"}">
          ${item.abstain ? "ABSTAIN" : item.conf.toFixed(1) + "%"}
        </span>
      </div>`
    )
    .join("");
}

/* Cross-Site Adaptation Collector */
async function submitAdaptationSample() {
  if (!currentBlob) {
    alert("Upload or select a rose leaf image first.");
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
      Unique Leaves: <strong style="font-size:1.05rem;">${stats.total_queued} / ${stats.targets.tier_20pct_recommended}</strong>
    </div>
    <div class="bar-track" style="margin-bottom:8px;"><div class="bar-fill" style="width:${pct20}%; background:var(--emerald);"></div></div>
    <div style="font-size:0.75rem; color:var(--muted); margin-bottom:10px;">
      Milestones: 5% (155) · 10% (312) · <strong>20% (629 recommended)</strong>
    </div>
    <div style="display:flex; gap:6px; flex-wrap:wrap;">
      ${Object.entries(stats.by_class).map(([k, v]) => `<span class="pill pill-neutral">${k}: ${v}</span>`).join("")}
    </div>
  `;
}

/* Paper Benchmarks & ONNX Stamps */
let paperLoaded = false;
async function loadPaperMetrics() {
  if (paperLoaded) return;
  paperLoaded = true;
  const res = await fetch("/api/paper-metrics");
  const pm = await res.json();

  document.getElementById("chartAccuracy").innerHTML = pm.models_benchmark
    .map(
      (m) => `
    <div class="chart-row">
      <div><strong>${m.name}</strong><div style="font-size:0.68rem; color:var(--muted);">${m.forgetting} pp</div></div>
      <div class="multi-bar">
        <div class="mini-bar-wrap"><div class="mini-bar" style="width:${m.internal}%; background:#0F4C3A;"></div><span>${m.internal}%</span></div>
        <div class="mini-bar-wrap"><div class="mini-bar" style="width:${m.ext284}%; background:#B83B5E;"></div><span>${m.ext284}%</span></div>
        <div class="mini-bar-wrap"><div class="mini-bar" style="width:${m.extc2_20pct}%; background:#2563EB;"></div><span>${m.extc2_20pct}%</span></div>
      </div>
    </div>`
    )
    .join("");

  document.getElementById("chartLatency").innerHTML = pm.models_benchmark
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
    <div class="sub-panel" style="margin-bottom:10px; font-size:0.8rem;">
      <div style="display:flex; justify-content:space-between; flex-wrap:wrap; gap:6px;">
        <strong>🔐 ${s.file} (${s.size_mb} MB)</strong>
        <span class="pill pill-safe">SHA-256: ${s.sha256_short}...</span>
      </div>
      <div style="color:var(--muted); margin-top:4px;"><b>Domain:</b> ${s.domain}</div>
      <div style="margin-top:2px;"><b>DocString:</b> ${s.doc_string}</div>
    </div>`
    )
    .join("");
}

/* Init */
window.addEventListener("DOMContentLoaded", async () => {
  if ("serviceWorker" in navigator) {
    navigator.serviceWorker.register("/sw.js").catch(() => {});
  }

  const dz = document.getElementById("dropzone");
  ["dragenter", "dragover"].forEach((ev) =>
    dz.addEventListener(ev, (e) => { e.preventDefault(); dz.classList.add("dragover"); })
  );
  ["dragleave", "drop"].forEach((ev) =>
    dz.addEventListener(ev, (e) => { e.preventDefault(); dz.classList.remove("dragover"); })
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
    document.getElementById("ortStatusBadge").textContent = `● ONNX ${h.ort_version}`;
    samplesCache = await sRes.json();
    renderSamples();
  } catch {
    document.getElementById("ortStatusBadge").textContent = "● Offline";
  }

  updateSettingsSummary();
  renderDiary();
  initCropperEvents();
});
