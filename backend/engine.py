"""
RoseGuard BD — Real ONNX Runtime Inference Engine, Field Quality Guard & Live XAI Saliency.
Runs our exact stamped ONNX Opset 17 models with verified Temperature Scaling (T*),
Calibrated Top-3 Soft-Voting Ensemble, Bangladeshi midday glare/blur protection, and
Gaussian-blur (sigma=15) faithfulness saliency heatmaps.
"""

import base64
import gc
import hashlib
import io
import os
import time
from collections import OrderedDict
from typing import Dict, List, Tuple

import numpy as np
import onnxruntime as ort
from PIL import Image, ImageFilter, ImageOps

from advisory_bd import CLASS_NAMES

BASE_DIR = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
MODELS_DIR = os.path.join(BASE_DIR, "models")

IMAGENET_MEAN = np.array([0.485, 0.456, 0.406], dtype=np.float32)
IMAGENET_STD = np.array([0.229, 0.224, 0.225], dtype=np.float32)

MODEL_REGISTRY = {
    "fast": {
        "id": "fast",
        "file": "mobilenet_v3_large_fp32.onnx",
        "name": "MobileNetV3-Large (FP32)",
        "name_bn": "মোবাইলনেট-ভি৩ (দ্রুত স্ক্যান)",
        "family": "Lightweight Edge CNN",
        "size_mb": 13.22,
        "params_m": 3.47,
        "t_star": 1.418821,
        "ood_max_logit_min": 3.20,
        "realme_ms": 28.12,
        "realme_fps": 35.6,
        "internal_acc": 98.13,
        "role_en": "Real-time mobile preview & ultra-fast screening",
        "role_bn": "দ্রুত লাইভ স্ক্যান ও হালকা ফোনের জন্য সেরা",
    },
    "accurate": {
        "id": "accurate",
        "file": "swin_t_int8.onnx",
        "name": "Swin-Tiny (INT8)",
        "name_bn": "সুইন-টাইনি (সর্বোচ্চ ইন্টারনাল একুরেসি)",
        "family": "Vision Transformer",
        "size_mb": 29.85,
        "params_m": 27.92,
        "t_star": 2.060422,
        "ood_max_logit_min": 4.20,
        "realme_ms": 126.89,
        "realme_fps": 7.9,
        "internal_acc": 98.33,
        "role_en": "Highest single-model clean accuracy (seed-42: 98.65%)",
        "role_bn": "একক মডেলে সর্বোচ্চ নিখুঁত ডায়াগনোসিস (৯৮.৬৫%)",
    },
    "outdoor": {
        "id": "outdoor",
        "file": "convnext_tiny_int8.onnx",
        "name": "ConvNeXt-Tiny (INT8)",
        "name_bn": "কনভ-নেক্সট টাইনি (বাইরের বাগান ও আলোয় সেরা)",
        "family": "Modern ConvNet",
        "size_mb": 27.33,
        "params_m": 28.22,
        "t_star": 1.425266,
        "ood_max_logit_min": 2.85,
        "realme_ms": 246.80,
        "realme_fps": 4.1,
        "internal_acc": 97.93,
        "role_en": "Best outdoor zero-shot (64.08%) & cross-site adaptation (89.50%, -1.33 pp forgetting)",
        "role_bn": "খোলা রোদের বাগান ও নতুন নার্সারির জন্য সবচেয়ে মজবুত",
    },
    "resnet50": {
        "id": "resnet50",
        "file": "resnet50_int8.onnx",
        "name": "ResNet-50 (INT8)",
        "name_bn": "রেজনেট-৫০ (ক্লাসিক সিএনএন)",
        "family": "Classic CNN",
        "size_mb": 23.60,
        "params_m": 24.56,
        "t_star": 1.902532,
        "ood_max_logit_min": 3.90,
        "realme_ms": 111.84,
        "realme_fps": 8.9,
        "internal_acc": 98.08,
        "role_en": "2.16x ARM64 INT8 speedup & cleanest Grad-CAM borders (0.1499)",
        "role_bn": "পরিষ্কার গ্র্যাড-ক্যাম বর্ডার ও এনসেম্বল সদস্য",
    },
}

ENSEMBLE_MEMBERS = ["accurate", "outdoor", "resnet50"]  # Exact paper Top-3: Swin-Tiny + ConvNeXt-Tiny + ResNet-50!

# Low-RAM LRU cache: keeps peak RAM safely under Render's 512 MB free tier!
# Set MAX_CACHED_SESSIONS=4 on machines with >= 2 GB RAM for instant multi-model switching.
MAX_CACHED_SESSIONS = max(1, int(os.getenv("MAX_CACHED_SESSIONS", "1")))
_SESSIONS: "OrderedDict[str, ort.InferenceSession]" = OrderedDict()


def get_session(model_key: str) -> ort.InferenceSession:
    if model_key not in MODEL_REGISTRY:
        raise ValueError(f"Unknown model key: {model_key}")
    if model_key in _SESSIONS:
        _SESSIONS.move_to_end(model_key)
        return _SESSIONS[model_key]

    while len(_SESSIONS) >= MAX_CACHED_SESSIONS:
        _, old_sess = _SESSIONS.popitem(last=False)
        del old_sess
        gc.collect()

    model_path = os.path.join(MODELS_DIR, MODEL_REGISTRY[model_key]["file"])
    opts = ort.SessionOptions()
    opts.intra_op_num_threads = max(1, min(2, os.cpu_count() or 2))
    opts.inter_op_num_threads = 1
    opts.enable_mem_pattern = False
    opts.enable_cpu_mem_arena = False
    opts.graph_optimization_level = ort.GraphOptimizationLevel.ORT_ENABLE_BASIC
    sess = ort.InferenceSession(
        model_path, sess_options=opts, providers=["CPUExecutionProvider"]
    )
    _SESSIONS[model_key] = sess
    return sess


def decode_and_composite_rgb(image_bytes: bytes) -> Image.Image:
    """
    Exact Ext-C2 paper preprocessing: fix EXIF orientation and alpha-composite
    transparent RGBA PNGs onto a pure white RGB canvas to prevent black halo artifacts.
    """
    img = Image.open(io.BytesIO(image_bytes))
    img = ImageOps.exif_transpose(img)
    if img.mode in ("RGBA", "LA") or (img.mode == "P" and "transparency" in img.info):
        bg = Image.new("RGB", img.size, (255, 255, 255))
        rgba = img.convert("RGBA")
        bg.paste(rgba, mask=rgba.split()[-1])
        return bg
    return img.convert("RGB")


def preprocess_pil(img_rgb: Image.Image) -> np.ndarray:
    resized = img_rgb.resize((224, 224), Image.BILINEAR)
    arr = np.asarray(resized, dtype=np.float32) / 255.0
    arr = (arr - IMAGENET_MEAN) / IMAGENET_STD
    return np.transpose(arr, (2, 0, 1))[None, ...].astype(np.float32)


def softmax_np(logits: np.ndarray, temperature: float = 1.0) -> np.ndarray:
    scaled = logits.astype(np.float64) / float(temperature)
    scaled -= np.max(scaled)
    exps = np.exp(scaled)
    return (exps / np.sum(exps)).astype(np.float32)


def analyze_field_quality(img_rgb: Image.Image) -> Dict:
    """
    Bangladeshi Field Image Quality Guard derived directly from our Ext-284 midday outdoor failure analysis:
    1. Specular midday sun glare check (high-luminance near-white pixels inside central leaf region)
    2. Hand-shake blur check (2D Laplacian variance)
    3. Brightness/exposure & organic foliage color check
    """
    small = img_rgb.resize((224, 224), Image.BILINEAR)
    arr = np.asarray(small, dtype=np.float32)  # [224, 224, 3] in 0..255
    gray = 0.299 * arr[:, :, 0] + 0.587 * arr[:, :, 1] + 0.114 * arr[:, :, 2]

    # 1. Center crop (60%x60%) specular glare (prevents false alarm on clean white lab paper borders!)
    h, w = 224, 224
    c_arr = arr[45:179, 45:179, :]
    c_max = np.max(c_arr, axis=2)
    c_min = np.min(c_arr, axis=2)
    c_sat = (c_max - c_min) / (c_max + 1e-5)
    # Also check outer border whiteness/uniform gray paper to distinguish studio paper vs outdoor field
    border_mask = np.ones((h, w), dtype=bool)
    border_mask[22:202, 22:202] = False
    b_max = np.max(arr[border_mask], axis=1)
    b_min = np.min(arr[border_mask], axis=1)
    b_sat = (b_max - b_min) / (b_max + 1e-5)
    border_white_pct = float(np.mean((gray[border_mask] > 175.0) & (b_sat < 0.12)) * 100.0)
    is_white_backdrop = border_white_pct > 55.0

    # Specular sun glare inside the leaf crop: very bright (>240) and washed-out low saturation (<0.12)
    # Exclude pure studio paper pixels if white backdrop by measuring transition glare or non-background ratio
    center_white_pct = float(np.mean((c_max > 242.0) & (c_sat < 0.10)) * 100.0)
    effective_glare_pct = 0.0 if (is_white_backdrop and center_white_pct < 65.0) else center_white_pct

    # 2. Fast NumPy 2D Laplacian variance for hand-shake blur detection
    lap = (
        -4.0 * gray[1:-1, 1:-1]
        + gray[:-2, 1:-1]
        + gray[2:, 1:-1]
        + gray[1:-1, :-2]
        + gray[1:-1, 2:]
    )
    sharpness = float(np.var(lap))

    # 3. Mean brightness & HSV botanical chroma analysis (separates genuine leaf pigments from laptops/screens/selfies!)
    brightness = float(np.mean(gray))
    arr01 = arr / 255.0
    r0, g0, b0 = arr01[:, :, 0], arr01[:, :, 1], arr01[:, :, 2]
    mx = np.max(arr01, axis=2)
    mn = np.min(arr01, axis=2)
    diff = mx - mn
    sat = np.where(mx > 1e-5, diff / (mx + 1e-5), 0.0)
    hue = np.zeros_like(mx)
    m_nz = diff > 1e-5
    mr = m_nz & (mx == r0)
    mg = m_nz & (mx == g0)
    mb = m_nz & (mx == b0)
    hue[mr] = (60.0 * ((g0[mr] - b0[mr]) / diff[mr]) + 360.0) % 360.0
    hue[mg] = 60.0 * ((b0[mg] - r0[mg]) / diff[mg]) + 120.0
    hue[mb] = 60.0 * ((r0[mb] - g0[mb]) / diff[mb]) + 240.0

    # Genuine plant chlorophyll green (Hue 58..165 deg) + organic diseased yellow-olive (Hue 38..58 deg; excludes orange fur/skin!)
    true_green_pct = float(np.mean((hue >= 58.0) & (hue <= 165.0) & (sat >= 0.14) & (mx >= 0.10) & (mx <= 0.94)) * 100.0)
    organic_yellow_pct = float(np.mean((hue >= 38.0) & (hue < 58.0) & (sat >= 0.18) & (sat <= 0.85) & (mx >= 0.12) & (mx <= 0.88)) * 100.0)
    foliage_pct = true_green_pct + organic_yellow_pct

    # Artificial non-plant hues (blue/cyan/purple/magenta screens, keyboards, clothes — ~0% on real rose leaves!)
    artificial_hue_pct = float(np.mean((hue >= 175.0) & (hue <= 330.0) & (sat >= 0.15)) * 100.0)

    # Top & bottom dark letterbox / phone UI screenshot bars
    tb_strip = np.concatenate([mx[:38, :], mx[-38:, :]], axis=0)
    letterbox_black_pct = float(np.mean(tb_strip < 0.07) * 100.0)

    warnings_bn: List[str] = []
    warnings_en: List[str] = []
    status = "GOOD"

    if effective_glare_pct >= 18.0:
        status = "WARNING"
        warnings_bn.append(
            f"☀️ কড়া রোদের ঝলকানি ধরা পড়েছে ({effective_glare_pct:.1f}%) — সাদা ঝলকানিতে পাউডারি মিলডিউ ভুল হতে পারে। পাতাটি হাতের ছায়ায় ধরে ছবি তুলুন!"
        )
        warnings_en.append(
            f"Midday specular glare detected ({effective_glare_pct:.1f}%) — sun glare can mask Powdery Mildew. Shade the leaf with your hand and retake."
        )

    if sharpness < 55.0:
        status = "WARNING"
        warnings_bn.append(
            f"📷 ছবিটি কিছুটা ঝাপসা (Sharpness: {sharpness:.0f}) — ফোন স্থির রেখে পাতার কাছ থেকে ফোকাস করে তুলুন।"
        )
        warnings_en.append(
            f"Image appears slightly blurry (sharpness {sharpness:.0f}) — hold smartphone steady and refocus on leaf spots."
        )

    if brightness < 48.0:
        status = "WARNING"
        warnings_bn.append("🌑 ছবিটি খুব অন্ধকার — কিছুটা খোলা আলোতে ছবি তুলুন।")
        warnings_en.append("Image is underexposed / too dark — move to brighter indirect daylight.")

    if foliage_pct < 8.0:
        status = "WARNING"
        warnings_bn.append("🌿 ছবিতে সবুজ পাতা খুব কম দেখা যাচ্ছে — পাতাটি ফ্রেমের মাঝখানে বড় করে ধরুন।")
        warnings_en.append("Very little leaf foliage detected — center a single rose leaf clearly in frame.")

    return {
        "status": status,
        "scene_type": "studio_white_backdrop" if is_white_backdrop else "natural_field_outdoor",
        "scene_label_bn": "ল্যাব / সাদা ব্যাকগ্রাউন্ড" if is_white_backdrop else "খোলা বাগান / প্রাকৃতিক আলো",
        "scene_label_en": "Clean / White Backdrop" if is_white_backdrop else "Outdoor Natural Field",
        "glare_pct": round(effective_glare_pct, 1),
        "sharpness": round(sharpness, 1),
        "brightness": round(brightness, 1),
        "foliage_pct": round(foliage_pct, 1),
        "true_green_pct": round(true_green_pct, 1),
        "artificial_hue_pct": round(artificial_hue_pct, 1),
        "letterbox_black_pct": round(letterbox_black_pct, 1),
        "warnings_bn": warnings_bn,
        "warnings_en": warnings_en,
    }


def evaluate_ood_leaf_gate(quality: Dict, inference: Dict) -> Dict:
    """
    Open-Set / Out-of-Distribution (OOD) Non-Leaf Gatekeeper combining:
      1. Botanical HSV chlorophyll/leaf chroma + artificial-hue screen/object detector
      2. Per-model Max-Logit & Energy-Based OOD score (Liu et al., NeurIPS 2020)
    Protects real handheld outdoor leaves (even with fingers/sky/clothes in background)
    while cleanly blocking laptops, kittens, selfies, screenshots, and solid walls!
    """
    max_logit = float(inference.get("max_logit", 0.0))
    ood_min = float(inference.get("ood_max_logit_min", 3.20))
    energy = float(inference.get("energy_score", max_logit))
    botanical = float(quality.get("foliage_pct", 0.0))
    true_green = float(quality.get("true_green_pct", 0.0))
    art_hue = float(quality.get("artificial_hue_pct", 0.0))
    sharpness = float(quality.get("sharpness", 100.0))

    reasons_bn: List[str] = []
    reasons_en: List[str] = []

    # Rule A: Zero genuine plant pigment (grey/skin/blue/UI/docs/pets without foliage)
    if botanical < 3.5:
        reasons_bn.append(f"ছবিতে কোনো গাছের পাতার সবুজ বা প্রাকৃতিক রঙ পাওয়া যায়নি ({botanical:.1f}%)।")
        reasons_en.append(f"No botanical leaf pigment detected ({botanical:.1f}% foliage chroma).")

    # Rule B: Artificial non-plant spectrum ONLY when green leaf is NOT dominant (protects fingers/sky/clothes behind a real leaf!)
    if art_hue >= 8.0 and true_green < 30.0:
        reasons_bn.append(f"কৃত্রিম নীল/বেগুনি/স্ক্রিন রঙ শনাক্ত হয়েছে ({art_hue:.1f}%) — এটি গোলাপ পাতা নয়।")
        reasons_en.append(f"Artificial non-plant colors detected ({art_hue:.1f}% blue/cyan/purple spectrum).")

    # Rule C: Low OOD logit energy when green leaf is NOT dominant (blocks kittens, laptops, screenshots, faces)
    if max_logit < ood_min and true_green < 30.0:
        reasons_bn.append(
            f"OOD এনার্জি স্কোর অনেক কম (Max-Logit {max_logit:.2f} < {ood_min:.2f}) — মডেল এটিকে গোলাপ পাতা হিসেবে চিনতে পারেনি।"
        )
        reasons_en.append(
            f"Low OOD logit energy (Max-Logit {max_logit:.2f} < {ood_min:.2f}) — outside the 7-class rose leaf distribution."
        )

    # Rule D: Extreme low logit floor or flat textureless surface (catches green walls/screens without blocking real textured outdoor leaves)
    if max_logit < ood_min * 0.55 or (sharpness < 12.0 and max_logit < ood_min):
        reasons_bn.append(
            f"অতি নিম্ন OOD ফিচার অ্যাক্টিভেশন ({max_logit:.2f}) — ছবিটি গোলাপ পাতার মতো নয়।"
        )
        reasons_en.append(
            f"Very low leaf feature activation ({max_logit:.2f} << {ood_min:.2f}) — non-leaf / OOD input."
        )

    is_not_leaf = len(reasons_en) > 0
    return {
        "is_rose_leaf": not is_not_leaf,
        "ood_rejected": is_not_leaf,
        "max_logit": round(max_logit, 2),
        "ood_threshold": round(ood_min, 2),
        "energy_score": round(energy, 2),
        "reasons_bn": reasons_bn,
        "reasons_en": reasons_en,
    }


def run_single_model(model_key: str, x_tensor: np.ndarray) -> Dict:
    meta = MODEL_REGISTRY[model_key]
    sess = get_session(model_key)
    t0 = time.perf_counter()
    logits = sess.run(["logits"], {"input": x_tensor})[0][0]
    elapsed_ms = (time.perf_counter() - t0) * 1000.0

    raw_probs = softmax_np(logits, temperature=1.0)
    cal_probs = softmax_np(logits, temperature=meta["t_star"])
    top_idx = int(np.argmax(cal_probs))
    max_logit = float(np.max(logits))
    shifted = logits.astype(np.float64) - max_logit
    energy_score = float(max_logit + np.log(np.sum(np.exp(shifted))))

    return {
        "model_id": model_key,
        "model_name": meta["name"],
        "model_name_bn": meta["name_bn"],
        "family": meta["family"],
        "size_mb": meta["size_mb"],
        "t_star": meta["t_star"],
        "max_logit": round(max_logit, 3),
        "energy_score": round(energy_score, 3),
        "ood_max_logit_min": meta["ood_max_logit_min"],
        "latency_ms": round(elapsed_ms, 2),
        "realme_ms": meta["realme_ms"],
        "prediction": CLASS_NAMES[top_idx],
        "prediction_idx": top_idx,
        "raw_confidence": round(float(raw_probs[top_idx]) * 100.0, 2),
        "calibrated_confidence": round(float(cal_probs[top_idx]) * 100.0, 2),
        "raw_probs": {CLASS_NAMES[i]: round(float(raw_probs[i]) * 100.0, 2) for i in range(len(CLASS_NAMES))},
        "calibrated_probs": {CLASS_NAMES[i]: round(float(cal_probs[i]) * 100.0, 2) for i in range(len(CLASS_NAMES))},
        "_cal_vec": cal_probs,
        "_raw_vec": raw_probs,
    }


def run_ensemble(x_tensor: np.ndarray) -> Dict:
    """Calibrated Top-3 Soft-Voting Ensemble: Swin-Tiny + ConvNeXt-Tiny + ResNet-50."""
    member_results = [run_single_model(k, x_tensor) for k in ENSEMBLE_MEMBERS]
    total_ms = sum(r["latency_ms"] for r in member_results)
    avg_cal = np.mean([r["_cal_vec"] for r in member_results], axis=0)
    avg_raw = np.mean([r["_raw_vec"] for r in member_results], axis=0)
    top_idx = int(np.argmax(avg_cal))
    votes = [r["prediction"] for r in member_results]
    agreement = votes.count(CLASS_NAMES[top_idx])

    clean_members = [{k: v for k, v in r.items() if not k.startswith("_")} for r in member_results]
    avg_max_logit = float(np.mean([r["max_logit"] for r in member_results]))
    avg_energy = float(np.mean([r["energy_score"] for r in member_results]))
    avg_ood_min = float(np.mean([r["ood_max_logit_min"] for r in member_results]))
    return {
        "model_id": "ensemble",
        "model_name": "Calibrated Top-3 Ensemble (Swin + ConvNeXt + ResNet-50)",
        "model_name_bn": "টপ-৩ ক্যালিব্রেটেড এনসেম্বল (৩ ফ্যামিলির যৌথ সিদ্ধান্ত)",
        "family": "Multi-Family Soft-Voting Ensemble",
        "size_mb": round(sum(MODEL_REGISTRY[k]["size_mb"] for k in ENSEMBLE_MEMBERS), 2),
        "t_star": "Per-model T* (2.06 / 1.43 / 1.90)",
        "max_logit": round(avg_max_logit, 3),
        "energy_score": round(avg_energy, 3),
        "ood_max_logit_min": round(avg_ood_min, 2),
        "latency_ms": round(total_ms, 2),
        "realme_ms": round(sum(MODEL_REGISTRY[k]["realme_ms"] for k in ENSEMBLE_MEMBERS), 2),
        "prediction": CLASS_NAMES[top_idx],
        "prediction_idx": top_idx,
        "raw_confidence": round(float(avg_raw[top_idx]) * 100.0, 2),
        "calibrated_confidence": round(float(avg_cal[top_idx]) * 100.0, 2),
        "raw_probs": {CLASS_NAMES[i]: round(float(avg_raw[i]) * 100.0, 2) for i in range(len(CLASS_NAMES))},
        "calibrated_probs": {CLASS_NAMES[i]: round(float(avg_cal[i]) * 100.0, 2) for i in range(len(CLASS_NAMES))},
        "agreement_count": agreement,
        "agreement_total": len(ENSEMBLE_MEMBERS),
        "members": clean_members,
    }


def _jet_rgb(val: np.ndarray) -> np.ndarray:
    """Smooth scientific thermal colormap (deep blue -> emerald -> amber -> crimson)."""
    v = np.clip(val, 0.0, 1.0)
    r = np.clip(1.5 - np.abs(4.0 * v - 3.0), 0.0, 1.0)
    g = np.clip(1.5 - np.abs(4.0 * v - 2.0), 0.0, 1.0)
    b = np.clip(1.5 - np.abs(4.0 * v - 1.0), 0.0, 1.0)
    return (np.stack([r, g, b], axis=-1) * 255.0).astype(np.uint8)


def compute_xai_heatmap(img_rgb: Image.Image, target_idx: int = None) -> Dict:
    """
    Live Model-Faithful Gaussian-Blur (sigma=15) Occlusion Saliency Heatmap on MobileNetV3-Large FP32
    (matching our paper's exact Gaussian-blurred deletion baseline + Border & Top-Left Corner Energy audit!).
    """
    t0 = time.perf_counter()
    base_img = img_rgb.resize((224, 224), Image.BILINEAR)
    blur_img = base_img.filter(ImageFilter.GaussianBlur(radius=15))

    base_arr = np.asarray(base_img, dtype=np.float32) / 255.0
    blur_arr = np.asarray(blur_img, dtype=np.float32) / 255.0

    def to_tensor(a01: np.ndarray) -> np.ndarray:
        norm = (a01 - IMAGENET_MEAN) / IMAGENET_STD
        return np.transpose(norm, (2, 0, 1))[None, ...].astype(np.float32)

    sess = get_session("fast")
    t_star = MODEL_REGISTRY["fast"]["t_star"]
    base_logits = sess.run(["logits"], {"input": to_tensor(base_arr)})[0][0]
    base_probs = softmax_np(base_logits, t_star)
    if target_idx is None:
        target_idx = int(np.argmax(base_probs))
    base_conf = float(base_probs[target_idx])

    # 5x5 overlapping smooth Gaussian masks (25 passes -> 2x faster on Render free CPU while keeping silky bicubic resolution!)
    grid = 5
    yy, xx = np.mgrid[0:224, 0:224].astype(np.float32)
    centers = np.linspace(22.0, 202.0, grid)
    sigma_mask = 32.0
    sal_grid = np.zeros((grid, grid), dtype=np.float32)

    for gi, cy in enumerate(centers):
        for gj, cx in enumerate(centers):
            dist2 = (yy - cy) ** 2 + (xx - cx) ** 2
            mask = np.exp(-dist2 / (2.0 * sigma_mask * sigma_mask))[:, :, None]
            occluded = base_arr * (1.0 - mask) + blur_arr * mask
            logits = sess.run(["logits"], {"input": to_tensor(occluded)})[0][0]
            prob = float(softmax_np(logits, t_star)[target_idx])
            sal_grid[gi, gj] = max(0.0, base_conf - prob)

    # Upsample cleanly to 224x224
    s_max = float(np.max(sal_grid))
    s_norm_grid = (sal_grid / s_max) if s_max > 1e-6 else np.zeros_like(sal_grid)
    sal_pil = Image.fromarray((s_norm_grid * 255.0).astype(np.uint8), mode="L").resize(
        (224, 224), Image.BICUBIC
    )
    sal_map = np.asarray(sal_pil, dtype=np.float32) / 255.0
    sal_sum = float(np.sum(sal_map)) + 1e-8

    # Exact Paper Quantitative XAI Spatial Audit Metrics!
    # 1. Outer-10% Border Energy (22px frame on 224x224)
    border_mask = np.ones((224, 224), dtype=bool)
    border_mask[22:202, 22:202] = False
    outer_border_pct = float(np.sum(sal_map[border_mask]) / sal_sum * 100.0)

    # 2. Top-Left (0,0) Corner Energy (15%x15% = 34x34 quadrant — our causal Conv2d benchmark!)
    tl_corner_pct = float(np.sum(sal_map[:34, :34]) / sal_sum * 100.0)

    # 3. Live Top-20% Deletion Faithfulness Drop (exact Gaussian sigma=15 deletion check!)
    thresh_20 = float(np.percentile(sal_map, 80.0))
    del_mask = (sal_map >= thresh_20).astype(np.float32)[:, :, None]
    del_img = base_arr * (1.0 - del_mask) + blur_arr * del_mask
    del_logits = sess.run(["logits"], {"input": to_tensor(del_img)})[0][0]
    del_conf = float(softmax_np(del_logits, t_star)[target_idx])
    deletion_drop_pct = max(0.0, (base_conf - del_conf) * 100.0)

    # Create clean blended overlay PNG (only paint warm colors where saliency > 0.15 so leaf stays sharp!)
    heat_rgb = _jet_rgb(sal_map)
    alpha = np.clip((sal_map - 0.12) / 0.88, 0.0, 1.0) * 0.62
    alpha = alpha[:, :, None]
    orig_u8 = np.asarray(base_img, dtype=np.float32)
    blended = (orig_u8 * (1.0 - alpha) + heat_rgb.astype(np.float32) * alpha).clip(0, 255).astype(np.uint8)

    buf_overlay = io.BytesIO()
    Image.fromarray(blended).save(buf_overlay, format="PNG")
    overlay_b64 = "data:image/png;base64," + base64.b64encode(buf_overlay.getvalue()).decode("ascii")

    buf_raw = io.BytesIO()
    Image.fromarray(heat_rgb).save(buf_raw, format="PNG")
    heatmap_b64 = "data:image/png;base64," + base64.b64encode(buf_raw.getvalue()).decode("ascii")

    elapsed_ms = (time.perf_counter() - t0) * 1000.0
    return {
        "method": "Gaussian-Blur (sigma=15) Faithful Deletion Saliency (MobileNetV3-Large FP32)",
        "target_class": CLASS_NAMES[target_idx],
        "base_confidence_pct": round(base_conf * 100.0, 2),
        "after_top20_deletion_pct": round(del_conf * 100.0, 2),
        "top20_deletion_drop_pct": round(deletion_drop_pct, 2),
        "outer_10pct_border_energy_pct": round(outer_border_pct, 2),
        "top_left_corner_energy_pct": round(tl_corner_pct, 2),
        "compute_ms": round(elapsed_ms, 1),
        "overlay_png": overlay_b64,
        "heatmap_png": heatmap_b64,
    }


def read_onnx_binary_stamps() -> List[Dict]:
    """Reads our embedded protobuf authorship stamps directly from all installed ONNX files."""
    def parse_fields(data: bytes):
        i, n, out = 0, len(data), []
        while i < n:
            shift, key = 0, 0
            while True:
                b = data[i]; i += 1
                key |= (b & 0x7F) << shift
                if not (b & 0x80): break
                shift += 7
            fn, wt = key >> 3, key & 7
            if wt == 0:
                shift, val = 0, 0
                while True:
                    b = data[i]; i += 1
                    val |= (b & 0x7F) << shift
                    if not (b & 0x80): break
                    shift += 7
                out.append((fn, wt, val))
            elif wt == 1:
                out.append((fn, wt, data[i:i+8])); i += 8
            elif wt == 2:
                shift, l = 0, 0
                while True:
                    b = data[i]; i += 1
                    l |= (b & 0x7F) << shift
                    if not (b & 0x80): break
                    shift += 7
                out.append((fn, wt, data[i:i+l])); i += l
            elif wt == 5:
                out.append((fn, wt, data[i:i+4])); i += 4
        return out

    results = []
    for k, meta in MODEL_REGISTRY.items():
        path = os.path.join(MODELS_DIR, meta["file"])
        if not os.path.exists(path):
            continue
        raw = open(path, "rb").read()
        fields = parse_fields(raw)
        doc_str = ""
        domain = ""
        props = {}
        for fn, wt, val in fields:
            if fn == 4:
                domain = val.decode("utf-8", errors="replace")
            elif fn == 6:
                doc_str = val.decode("utf-8", errors="replace")
            elif fn == 14:
                kv = {f2: v2.decode("utf-8", errors="replace") for f2, _, v2 in parse_fields(val)}
                props[kv.get(1, "")] = kv.get(2, "")
        results.append({
            "id": k,
            "file": meta["file"],
            "size_mb": round(len(raw) / 1048576.0, 2),
            "sha256_short": hashlib.sha256(raw).hexdigest()[:16],
            "domain": domain,
            "doc_string": doc_str,
            "metadata_props": props,
        })
    return results
