# RoseGuard BD (গোলাপ-রক্ষক) — Calibrated ONNX Rose Leaf Disease Screening Platform

**Live Web App:** https://roseguard-bd.onrender.com/  
**Direct Offline Android APK (v1.3, 158 MB, 100% Offline):** [Download RoseGuard_BD_Offline.apk](https://github.com/sadmansamii/roseguard-bd/releases/latest/download/RoseGuard_BD_Offline.apk)  
**DIU CSE FYDP 2026 Research Archive:** https://github.com/sadmansamii/rose-leaf-disease-fydp

**Lead Researcher & Principal System Developer:** Sadman Sami (`0242310005101921`, Dept. of CSE, Daffodil International University)  
**Team Member:** Md Ashiqur Rahman (`0242310005101226`, Dept. of CSE, Daffodil International University)  
**Supervisors:** Mayen Uddin Mojumdar (Supervisor) & Md. Sadekur Rahman (Co-Supervisor), Dept. of CSE, DIU

---

## Overview

Built for **Bangladeshi commercial rose nurseries (Birulia–Sadullahpur in Savar [Golap Gram], and Jashore)** while operationalizing every verified scientific contribution from our DIU CSE FYDP 2026 thesis:

1. **Dual Synchronized Deployments (Live Web App + 100% Offline Native Android APK v1.3):**
   - **Web App (`FastAPI` + `ONNX Runtime 1.32.0`):** Deployed live at [roseguard-bd.onrender.com](https://roseguard-bd.onrender.com/) with a clean minimalist **Scan** view and an interactive **Researcher Lab** view.
   - **100% Offline Native Android APK (`Kotlin` + `ONNX Runtime Android 1.32.0`, `v1.3`, `158 MB`):** Runs all embedded quantized INT8 and FP32 models completely offline on-device (airplane-mode ready) with zero cloud dependency.
2. **Calibrated Top-3 Soft-Voting Ensemble (Default) + Single-Model Switching:**
   - Defaults on both Web and Android APK to our verified **Calibrated Top-3 Soft-Voting Ensemble** (`Swin-Tiny INT8` + `ConvNeXt-Tiny INT8` + `ResNet-50 INT8`, `80.77 MB` total) using validation-fitted scalar temperature scaling (`T* = 2.06 / 1.43 / 1.90`) and live `3/3` cross-family agreement reporting.
   - Also supports one-tap single-model switching, including **`MobileNetV3-Large FP32`** (`13.22 MB`, `28.12 ms` / `35.6 FPS` on Realme 10) for ultra-fast preview.
3. **100% Bit-Exact Web ↔ Android APK Preprocessing Parity:**
   - The native Android inference engine implements Python Pillow's exact **22-bit fixed-point two-pass triangular bilinear resampler** (`Image.BILINEAR`), strict `sRGB` color-space decoding, full 8-mode EXIF orientation handling, and pre-resize alpha compositing—eliminating pixel drift between server and smartphone predictions.
4. **Minimalist Bilingual Field UX (`EN` / `বাংলা`) & Safety Guardrails:**
   - **English-first minimalist interface** with a **1-tap concise `বাংলা` toggle**, **interactive touch leaf cropper**, **offline Bangla voice read-out (TTS)**, **DAE-aligned non-chemical first-response guidance**, **Rose Mosaic viral no-spray warning**, **one-tap Bangladesh Krishi Call Center (`16123`)**, and a **local Nursery Scan Diary**.
   - **Open-Set OOD Non-Leaf Gatekeeper + Selective Abstention (`τ`, default `0.75`):** Flags non-leaf frames and low-confidence uncertain photos instead of emitting hazardous false-healthy calls, paired with a real-time **midday sunlight glare & sharpness check**.
5. **On-Demand Causal Lesion XAI & Researcher Lab:**
   - Computes live **`σ = 15` Gaussian-blur deletion saliency heatmaps** highlighting exact lesion attention along with border/corner energy telemetry, plus interactive multi-model comparison, SHA-256 duplicate-guarded cross-site adaptation collection, verified Realme 10 benchmarks, and cryptographic ONNX binary stamps.

---

## Embedded Verified ONNX Models (`ONNX Runtime 1.32.0`, Opset 17)

| Model | Family | Disk Size | Realme 10 4T Latency | Role in RoseGuard BD |
|---|---|---:|---:|---|
| **Calibrated Top-3 Ensemble** (`Swin-T` + `ConvNeXt-T` + `ResNet-50` INT8) | Multi-Family Soft-Voting | `80.77 MB` | `485.53 ms` | **Default High-Accuracy Mode** (`98.60%` internal, `3/3` consensus) |
| **Swin-Tiny (`INT8`)** | Hierarchical Vision Transformer | `29.85 MB` | `126.89 ms` (`7.9 FPS`) | Top single-model internal accuracy (`98.33%`) |
| **ConvNeXt-Tiny (`INT8`)** | Modern Depthwise ConvNet | `27.32 MB` | `246.80 ms` (`4.1 FPS`) | Best zero-shot outdoor (`64.08%`) & adapted (`89.50%`) transfer |
| **ResNet-50 (`INT8`)** | Classic Residual CNN | `23.60 MB` | `111.84 ms` (`8.9 FPS`) | `2.16×` dense INT8 ARM64 speedup; cleanest Grad-CAM borders |
| **MobileNetV3-Large (`FP32`)** | Lightweight Edge CNN | `13.22 MB` | **`28.12 ms` (`35.6 FPS`)** | Ultra-fast live preview mode |

---

## Install & Run Locally

### Android Offline APK (No Internet Required)
1. Download [`RoseGuard_BD_Offline.apk`](https://github.com/sadmansamii/roseguard-bd/releases/latest/download/RoseGuard_BD_Offline.apk) (`v1.3`, `158 MB`).
2. Uninstall any older preview build (`v1.0`–`v1.2`), tap the APK on your Android phone (`Android 7.0+ / API 24+`), and install.

### Local Web Server (Python 3.10+)
```bash
pip install -r requirements.txt
uvicorn backend.app:app --host 0.0.0.0 --port 7860
```
Open `http://localhost:7860` in your browser.
