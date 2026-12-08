---
title: RoseGuard BD
emoji: 🌹
colorFrom: green
colorTo: pink
sdk: docker
app_port: 7860
short_description: Calibrated on-device AI rose leaf screening for BD farmers
---

# RoseGuard BD (গোলাপ-রক্ষক) — Calibrated ONNX Rose Leaf Disease Screening Platform

**App Developer & Lead Researcher:** Sadman Sami (`0242310005101921`, Dept. of CSE, Daffodil International University)  
**DIU CSE FYDP 2026 Research Repository:** https://github.com/sadmansamii/rose-leaf-disease-fydp

---

## Why This Implementation Goes Beyond Q1 Research

Built directly for **Bangladeshi rose nurseries (Savar, Birulia / Golap Gram, Sadullahpur, Jashore)** while operationalizing every core scientific contribution from our thesis & Springer CIS 40747 manuscript:

1. **Bangla-First Outdoor Farmer Mode (`👨‍🌾 কৃষক মোড`) + Instant English Switch:**
   - Huge touch-friendly camera/upload buttons (`capture="environment"` on mobile), high-contrast outdoor readability, **🔊 One-Tap Bangla Voice Read-Out**, **DAE-aligned non-chemical & spray guidance**, **Rose Mosaic Viral No-Spray Money-Saving Warning**, **One-Tap Bangladesh Krishi Call Center (`16123`)**, and an **Offline Field Diary (`localStorage`)** with automatic **Nursery Outbreak Alerts**.
2. **Real-Time Midday Sunlight Glare & Blur Guard:**
   - Directly targets our paper's #1 outdoor failure discovery (`Powdery Mildew 0.00` recall under harsh midday sun glare): measures specular glare %, Laplacian sharpness, exposure, and leaf foliage ratio before diagnosis and prompts farmers in Bangla to shade the leaf with their hand.
3. **Live Multi-Model Pareto Engine (`ONNX Runtime`) + Temperature Calibration (`T*`) + Selective Abstention (`τ`):**
   - Runs **4 real stamped ONNX Opset 17 models** (`MobileNetV3-Large FP32`, `Swin-Tiny INT8`, `ConvNeXt-Tiny INT8`, `ResNet-50 INT8`) plus our **Calibrated Top-3 Soft-Voting Ensemble** (`Swin-Tiny + ConvNeXt-Tiny + ResNet-50`) with verified validation-fitted `T*` and interactive `τ` abstention (`0.00 → 0.98`).
4. **Live Model-Faithful XAI Lesion Heatmap (`Gaussian σ=15` Deletion Saliency):**
   - Computes a real-time lesion attention heatmap in `~350 ms` on CPU using our paper's exact `σ=15` Gaussian-blur baseline, displaying live **Top-20% Deletion Confidence Drop %**, **Outer-10% Border Energy %**, and **Top-Left `(0,0)` Corner Energy %**.
5. **Cross-Site Field Adaptation Feedback Loop (`5%=155 / 10%=312 / 20%=629`):**
   - Collects agronomist-verified nursery photos with **SHA-256 duplicate blocking** and 1-click ZIP+CSV export ready for replay-buffered (`420`-image) cross-site fine-tuning.
6. **Verified Paper Telemetry & Embedded ONNX Binary Authorship Stamps:**
   - Interactive Lab charts for Internal vs. Outdoor vs. 20%-Adapted accuracy, Realme 10 FP32 vs. INT8 hardware latency discovery, Causal `Conv2d zeros → reflect` corner elimination (`75.10% → 0.00%`), Leakage Audit (`99.75%` RoseLeafSet overlap), and cryptographic binary authorship stamps.
