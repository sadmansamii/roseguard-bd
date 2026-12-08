"""
RoseGuard BD — FastAPI Backend Serving Real ONNX Inference, Live XAI,
Cross-Site Adaptation Feedback Queue (SHA-256 Deduplicated), and Mobile-First PWA.
"""

import csv
import datetime
import hashlib
import io
import json
import os
import sys
import zipfile
from typing import Optional

from fastapi import FastAPI, File, Form, HTTPException, UploadFile
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import FileResponse, StreamingResponse
from fastapi.staticfiles import StaticFiles

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from advisory_bd import BD_HOTLINE, CLASS_NAMES, DISEASE_ADVISORY, PAPER_METRICS
from engine import (
    BASE_DIR,
    MODEL_REGISTRY,
    analyze_field_quality,
    compute_xai_heatmap,
    decode_and_composite_rgb,
    evaluate_ood_leaf_gate,
    preprocess_pil,
    read_onnx_binary_stamps,
    run_ensemble,
    run_single_model,
)

FRONTEND_DIR = os.path.join(BASE_DIR, "frontend")
SAMPLES_DIR = os.path.join(FRONTEND_DIR, "samples")
ADAPT_DIR = os.path.join(BASE_DIR, "adaptation_queue")
ADAPT_IMG_DIR = os.path.join(ADAPT_DIR, "images")
ADAPT_CSV = os.path.join(ADAPT_DIR, "adaptation_manifest.csv")
os.makedirs(ADAPT_IMG_DIR, exist_ok=True)

app = FastAPI(
    title="RoseGuard BD — Beyond-Q1 Rose Leaf Disease Screening Platform",
    version="1.0.0",
    description="Offline-ready, leakage-audited, calibrated ONNX rose leaf screening built for Bangladeshi farmers.",
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_methods=["*"],
    allow_headers=["*"],
)


def _read_adapt_rows():
    if not os.path.exists(ADAPT_CSV):
        return []
    with open(ADAPT_CSV, "r", encoding="utf-8", newline="") as f:
        return list(csv.DictReader(f))


@app.get("/api/health")
def health():
    return {
        "status": "ok",
        "app": "RoseGuard BD",
        "ort_version": __import__("onnxruntime").__version__,
        "models_available": list(MODEL_REGISTRY.keys()) + ["ensemble"],
        "hotline": BD_HOTLINE,
    }


@app.get("/api/samples")
def list_samples():
    """Built-in real rose leaf test samples (7 clean classes + 2 real Birulia outdoor Ext-284 photos)."""
    catalog = [
        {"file": "lab_black_spot.jpg", "label": "Black Spot", "label_bn": "কালো দাগ (ল্যাব)", "type": "lab"},
        {"file": "lab_downy_mildew.jpg", "label": "Downy Mildew", "label_bn": "ডাউনি মিলডিউ (ল্যাব)", "type": "lab"},
        {"file": "lab_fresh_leaf.jpg", "label": "Fresh Leaf", "label_bn": "সুস্থ পাতা (ল্যাব)", "type": "lab"},
        {"file": "lab_insect_hole.jpg", "label": "Insect Hole", "label_bn": "পোকার ছিদ্র (ল্যাব)", "type": "lab"},
        {"file": "lab_powdery_mildew.jpg", "label": "Powdery Mildew", "label_bn": "পাউডারি মিলডিউ (ল্যাব)", "type": "lab"},
        {"file": "lab_rose_mosaic.jpg", "label": "Rose Mosaic", "label_bn": "রোজ মোজাইক (ল্যাব)", "type": "lab"},
        {"file": "lab_rose_rust.jpg", "label": "Rose Rust", "label_bn": "রোজ রাস্ট (ল্যাব)", "type": "lab"},
        {"file": "field_birulia_downy.jpg", "label": "Downy Mildew", "label_bn": "☀️ বিরুলিয়া বাগান — ডাউনি মিলডিউ", "type": "field"},
        {"file": "field_birulia_powdery.jpg", "label": "Powdery Mildew", "label_bn": "☀️ বিরুলিয়া বাগান — পাউডারি মিলডিউ (রোদ)", "type": "field"},
    ]
    return [c for c in catalog if os.path.exists(os.path.join(SAMPLES_DIR, c["file"]))]


@app.post("/api/predict")
async def predict(
    file: UploadFile = File(...),
    mode: str = Form("ensemble"),
    tau: float = Form(0.75),
):
    raw_bytes = await file.read()
    if not raw_bytes:
        raise HTTPException(status_code=400, detail="Empty image upload.")
    try:
        img_rgb = decode_and_composite_rgb(raw_bytes)
    except Exception as e:
        raise HTTPException(status_code=400, detail=f"Invalid image file: {e}")

    quality = analyze_field_quality(img_rgb)
    x_tensor = preprocess_pil(img_rgb)

    if mode == "ensemble":
        res = run_ensemble(x_tensor)
    elif mode in MODEL_REGISTRY:
        res = {k: v for k, v in run_single_model(mode, x_tensor).items() if not k.startswith("_")}
    else:
        raise HTTPException(status_code=400, detail=f"Unsupported mode: {mode}")

    tau_clamped = max(0.0, min(0.99, float(tau)))
    ood_gate = evaluate_ood_leaf_gate(quality, res)
    conf_ratio = res["calibrated_confidence"] / 100.0
    abstain = ood_gate["ood_rejected"] or (conf_ratio < tau_clamped)

    # Extra Bangladeshi midday glare safety warning if outdoor glare + Fresh Leaf!
    glare_fresh_caution = (
        (not ood_gate["ood_rejected"])
        and res["prediction"] == "Fresh Leaf"
        and quality["scene_type"] == "natural_field_outdoor"
        and quality["glare_pct"] >= 12.0
    )

    if ood_gate["ood_rejected"]:
        decision_bn = "🚫 এটি গোলাপ পাতার ছবি নয় (OOD নন-লিফ ব্লক)"
        decision_en = "NOT A ROSE LEAF — Rejected by Open-Set OOD Guard"
    elif abstain:
        decision_bn = "⚠️ নিশ্চিত নই — ছায়ায় আবার ছবি তুলুন বা ১৬১২৩-এ কথা বলুন"
        decision_en = "UNCERTAIN (ABSTAIN) — Retake in shade or consult DAE agronomist (16123)"
    elif glare_fresh_caution:
        decision_bn = "🟡 রোদের ঝলকানি — ছায়ায় যাচাই করুন"
        decision_en = "SUN GLARE CAUTION — Verify in shade"
    else:
        decision_bn = "🟢 নিশ্চিত ডায়াগনোসিস"
        decision_en = "CONFIDENT DIAGNOSIS"

    advisory = DISEASE_ADVISORY[res["prediction"]]
    return {
        "image_sha256": hashlib.sha256(raw_bytes).hexdigest()[:16],
        "quality": quality,
        "inference": res,
        "ood_gate": ood_gate,
        "safety_gate": {
            "tau": tau_clamped,
            "abstain": abstain,
            "ood_rejected": ood_gate["ood_rejected"],
            "glare_fresh_caution": glare_fresh_caution,
            "decision_bn": decision_bn,
            "decision_en": decision_en,
        },
        "advisory": advisory,
        "hotline": BD_HOTLINE,
    }


@app.post("/api/compare")
async def compare_all(
    file: UploadFile = File(...),
    tau: float = Form(0.85),
):
    """Runs Fast (MobileNetV3), Accurate (Swin-Tiny INT8), Outdoor (ConvNeXt-Tiny INT8), ResNet-50 INT8, and Top-3 Ensemble side-by-side!"""
    raw_bytes = await file.read()
    try:
        img_rgb = decode_and_composite_rgb(raw_bytes)
    except Exception as e:
        raise HTTPException(status_code=400, detail=f"Invalid image: {e}")

    quality = analyze_field_quality(img_rgb)
    x_tensor = preprocess_pil(img_rgb)
    tau_clamped = max(0.0, min(0.99, float(tau)))

    fast_res = {k: v for k, v in run_single_model("fast", x_tensor).items() if not k.startswith("_")}
    ens_res = run_ensemble(x_tensor)
    rows = [fast_res] + ens_res["members"] + [{k: v for k, v in ens_res.items() if k != "members"}]

    for r in rows:
        ood_r = evaluate_ood_leaf_gate(quality, r)
        r["ood_rejected"] = ood_r["ood_rejected"]
        r["abstain"] = ood_r["ood_rejected"] or ((r["calibrated_confidence"] / 100.0) < tau_clamped)

    preds = [r["prediction"] for r in rows[:4]]
    consensus_label = max(set(preds), key=preds.count)
    consensus_count = preds.count(consensus_label)

    return {
        "quality": quality,
        "tau": tau_clamped,
        "consensus": {
            "label": consensus_label,
            "label_bn": DISEASE_ADVISORY[consensus_label]["name_bn"],
            "agree": consensus_count,
            "total": 4,
        },
        "models": rows,
        "advisory": DISEASE_ADVISORY[ens_res["prediction"]],
    }


@app.post("/api/explain")
async def explain(
    file: UploadFile = File(...),
    target_class: Optional[str] = Form(None),
):
    raw_bytes = await file.read()
    try:
        img_rgb = decode_and_composite_rgb(raw_bytes)
    except Exception as e:
        raise HTTPException(status_code=400, detail=f"Invalid image: {e}")

    t_idx = CLASS_NAMES.index(target_class) if (target_class in CLASS_NAMES) else None
    return compute_xai_heatmap(img_rgb, target_idx=t_idx)


@app.post("/api/feedback")
async def save_adaptation_sample(
    file: UploadFile = File(...),
    confirmed_label: str = Form(...),
    predicted_label: str = Form(""),
    nursery_location: str = Form("Birulia / Savar"),
    notes: str = Form(""),
):
    """
    Operationalizes our paper's Cross-Site Domain Adaptation Loop (5%=155 / 10%=312 / 20%=629 target leaves)
    with built-in SHA-256 duplicate protection so no duplicate leaves ever leak into site adaptation!
    """
    if confirmed_label not in CLASS_NAMES:
        raise HTTPException(status_code=400, detail=f"Invalid class label: {confirmed_label}")
    raw_bytes = await file.read()
    sha = hashlib.sha256(raw_bytes).hexdigest()

    existing = _read_adapt_rows()
    if any(r["sha256"] == sha for r in existing):
        return {
            "status": "duplicate_blocked",
            "message_bn": "এই ছবিটি ইতিমধ্যেই অ্যাডাপ্টেশন কিউতে আছে (SHA-256 ডুপ্লিকেট প্রোটেকশন)!",
            "message_en": "Duplicate blocked by SHA-256 leakage guard — this exact leaf is already queued.",
            "stats": get_feedback_stats(),
        }

    img_rgb = decode_and_composite_rgb(raw_bytes)
    ts = datetime.datetime.now().strftime("%Y%m%d_%H%M%S")
    safe_cls = confirmed_label.replace(" ", "_")
    fname = f"{ts}__{safe_cls}__{sha[:10]}.jpg"
    img_rgb.save(os.path.join(ADAPT_IMG_DIR, fname), "JPEG", quality=92)

    file_exists = os.path.exists(ADAPT_CSV)
    with open(ADAPT_CSV, "a", encoding="utf-8", newline="") as f:
        writer = csv.DictWriter(
            f,
            fieldnames=["timestamp", "filename", "sha256", "confirmed_label", "predicted_label", "nursery_location", "notes"],
        )
        if not file_exists:
            writer.writeheader()
        writer.writerow({
            "timestamp": datetime.datetime.now().isoformat(timespec="seconds"),
            "filename": fname,
            "sha256": sha,
            "confirmed_label": confirmed_label,
            "predicted_label": predicted_label,
            "nursery_location": nursery_location.strip() or "Birulia / Savar",
            "notes": notes.strip(),
        })

    return {
        "status": "saved",
        "filename": fname,
        "sha256": sha[:16],
        "message_bn": f"নতুন বাগানের ছবি ({confirmed_label}) অ্যাডাপ্টেশন কিউতে সংরক্ষিত হয়েছে!",
        "message_en": f"Saved verified field leaf ({confirmed_label}) to cross-site adaptation queue.",
        "stats": get_feedback_stats(),
    }


@app.get("/api/feedback/stats")
def get_feedback_stats():
    rows = _read_adapt_rows()
    by_class = {c: 0 for c in CLASS_NAMES}
    for r in rows:
        if r["confirmed_label"] in by_class:
            by_class[r["confirmed_label"]] += 1
    total = len(rows)
    return {
        "total_queued": total,
        "targets": {"tier_5pct": 155, "tier_10pct": 312, "tier_20pct_recommended": 629},
        "replay_buffer_size": 420,
        "by_class": by_class,
        "recent": rows[-8:][::-1],
    }


@app.get("/api/feedback/export")
def export_feedback_zip():
    rows = _read_adapt_rows()
    buf = io.BytesIO()
    with zipfile.ZipFile(buf, "w", zipfile.ZIP_DEFLATED) as zf:
        if os.path.exists(ADAPT_CSV):
            zf.write(ADAPT_CSV, "adaptation_manifest.csv")
        for r in rows:
            p = os.path.join(ADAPT_IMG_DIR, r["filename"])
            if os.path.exists(p):
                zf.write(p, f"images/{r['filename']}")
        zf.writestr(
            "README_ADAPTATION.txt",
            "RoseGuard BD Cross-Site Adaptation Bundle\n"
            "Mix with 420-image primary replay buffer (60 leaves/class) before fine-tuning.\n"
            "Recommended minimum target budget: 629 leaves (20% tier) to avoid 5% FH% spike.\n",
        )
    buf.seek(0)
    return StreamingResponse(
        buf,
        media_type="application/zip",
        headers={"Content-Disposition": "attachment; filename=RoseGuard_BD_Site_Adaptation_Bundle.zip"},
    )


@app.get("/api/paper-metrics")
def paper_metrics():
    return PAPER_METRICS


@app.get("/api/model-stamps")
def model_stamps():
    return read_onnx_binary_stamps()


# Serve PWA static files cleanly
app.mount("/samples", StaticFiles(directory=SAMPLES_DIR), name="samples")
app.mount("/static", StaticFiles(directory=FRONTEND_DIR), name="static")


@app.get("/")
def index():
    return FileResponse(os.path.join(FRONTEND_DIR, "index.html"))


@app.get("/manifest.json")
def manifest():
    return FileResponse(os.path.join(FRONTEND_DIR, "manifest.json"), media_type="application/manifest+json")


@app.get("/sw.js")
def service_worker():
    return FileResponse(os.path.join(FRONTEND_DIR, "sw.js"), media_type="application/javascript")
