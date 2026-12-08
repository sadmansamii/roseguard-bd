package com.sadmansami.roseguardbd

data class AdvisoryInfo(
    val key: String,
    val nameBn: String,
    val nameEn: String,
    val pathogenBn: String,
    val pathogenEn: String,
    val severity: String, // "healthy" | "moderate" | "high" | "critical"
    val spreadRiskBn: String,
    val spreadRiskEn: String,
    val voiceBn: String,
    val stepsBn: List<String>,
    val stepsEn: List<String>,
    val daeBn: String,
    val daeEn: String,
    val chemWarnBn: String,
    val chemWarnEn: String,
)

object DiseaseAdvisory {
    val CLASS_NAMES = arrayOf(
        "Black Spot",      // 0
        "Downy Mildew",    // 1
        "Fresh Leaf",      // 2
        "Insect Hole",     // 3
        "Powdery Mildew",  // 4
        "Rose Mosaic",     // 5
        "Rose Rust",       // 6
    )

    val CONTAGIOUS_FUNGAL = setOf("Black Spot", "Downy Mildew", "Powdery Mildew", "Rose Rust")

    val MAP: Map<String, AdvisoryInfo> = mapOf(
        "Black Spot" to AdvisoryInfo(
            key = "Black Spot",
            nameBn = "কালো দাগ রোগ (ব্ল্যাক স্পট)",
            nameEn = "Black Spot",
            pathogenBn = "ছত্রাক (Diplocarpon rosae)",
            pathogenEn = "Fungal (Diplocarpon rosae)",
            severity = "high",
            spreadRiskBn = "উচ্চ ঝুঁকি — বর্ষা ও শিশিরে দ্রুত ছড়ায়",
            spreadRiskEn = "High risk — spreads rapidly with rain splash and morning dew",
            voiceBn = "সতর্কতা! পাতায় কালো দাগ রোগ বা ব্ল্যাক স্পট শনাক্ত হয়েছে। এটি ছত্রাকজনিত রোগ। এখনই আক্রান্ত পাতা ও নিচে ঝরে পড়া পাতা কুড়িয়ে বাগানের বাইরে সরিয়ে ফেলুন। সন্ধ্যার বদলে সকালে গাছের গোড়ায় পানি দিন এবং প্রয়োজনে ১৬১২৩ কৃষি কল সেন্টারের পরামর্শ নিন।",
            stepsBn = listOf(
                "আক্রান্ত পাতা ও গাছের নিচে ঝরে পড়া পাতা এখনই কুড়িয়ে বাগান থেকে দূরে পুড়িয়ে বা মাটিতে পুঁতে ফেলুন।",
                "বিকেল বা সন্ধ্যায় পাতা ভিজিয়ে পানি দেবেন না — সবসময় সকালে সরাসরি গাছের গোড়ায় সেচ দিন।",
                "ছাঁটাইয়ের কাঁচি ব্যবহারের আগে ও পরে ডেটল বা সাবান-পানি দিয়ে জীবাণুমুক্ত করুন।",
                "আক্রান্ত গাছের চারপাশে বাতাস চলাচলের জন্য ঘন ডালপালা হালকা করে ছাঁটাই করুন।",
            ),
            stepsEn = listOf(
                "Prune infected leaves and collect fallen leaves around the base; dispose away from the bed.",
                "Water at the root zone in the early morning — avoid evening overhead irrigation.",
                "Sanitize pruning shears between plants to prevent spore spread.",
                "Thin overcrowded inner stems to improve nursery airflow.",
            ),
            daeBn = "বেশি ছড়ালে স্থানীয় উপসহকারী কৃষি কর্মকর্তা (SAAO) বা কৃষি কল সেন্টার (১৬১২৩)-এর পরামর্শে DAE অনুমোদিত ছত্রাকনাশক (যেমন ম্যানকোজেব বা অ্যাজোক্সিস্ট্রবিন গ্রুপ) সঠিক মাত্রায় বিকেলে প্রয়োগ করুন।",
            daeEn = "Consult your local DAE Upazila Agriculture Officer (SAAO) or dial 16123 for registered protective fungicides (e.g., Mancozeb or Azoxystrobin class) per label dose.",
            chemWarnBn = "স্প্রে করার সময় মাস্ক ও গ্লাভস পরুন, কড়া দুপুরের রোদে ও পুকুরের পাশে স্প্রে করবেন না।",
            chemWarnEn = "Wear mask and gloves; never spray in peak midday sun or near water bodies.",
        ),
        "Downy Mildew" to AdvisoryInfo(
            key = "Downy Mildew",
            nameBn = "ডাউনি মিলডিউ",
            nameEn = "Downy Mildew",
            pathogenBn = "ছত্রাকসদৃশ (Peronospora sparsa)",
            pathogenEn = "Oomycete / Water Mold (Peronospora sparsa)",
            severity = "critical",
            spreadRiskBn = "অতি উচ্চ ঝুঁকি — আর্দ্র ও মেঘলা আবহাওয়ায় ৪৮–৭২ ঘণ্টায় ছড়ায়",
            spreadRiskEn = "Very high risk — spreads explosively in humid overcast weather",
            voiceBn = "জরুরি সতর্কতা! পাতায় ডাউনি মিলডিউ শনাক্ত হয়েছে। এটি ভেজা আবহাওয়ায় খুব দ্রুত পুরো গোলাপ বাগানে ছড়ায়। এখনই আক্রান্ত ডাল ও পাতা কেটে বাগানের বাইরে সরান, পাতায় পানি ছিটানো বন্ধ করুন এবং দ্রুত ১৬১২৩ কৃষি কল সেন্টারে যোগাযোগ করুন।",
            stepsBn = listOf(
                "আক্রান্ত পাতা ও ডগা দ্রুত কেটে পলিথিনে ভরে বাগানের বাইরে ধ্বংস করুন (ঝাঁকাবেন না)।",
                "আগামী কয়েক দিন পাতার ওপর পানি ছিটানো সম্পূর্ণ বন্ধ রাখুন এবং জলাবদ্ধতা দূর করুন।",
                "আশেপাশের সুস্থ গাছগুলো প্রতিদিন সকালে পরীক্ষা করুন।",
            ),
            stepsEn = listOf(
                "Bag and remove infected shoots immediately without shaking spores onto neighboring bushes.",
                "Stop all overhead misting/watering and ensure rapid bed drainage.",
                "Inspect adjacent rose rows daily after dew-heavy mornings or rain.",
            ),
            daeBn = "ডাউনি মিলডিউ সাধারণ ছত্রাকনাশকে কমে না — দ্রুত SAAO বা ১৬১২৩-এর পরামর্শে DAE অনুমোদিত উমাইসিট-বিরোধী ওষুধ (যেমন মেটালাক্সিল+ম্যানকোজেব বা ডাইমেথোমর্ফ গ্রুপ) সঠিক মাত্রায় প্রয়োগ করুন।",
            daeEn = "Consult DAE/16123 promptly for targeted oomycete fungicides (e.g., Metalaxyl+Mancozeb or Dimethomorph class) per label directions.",
            chemWarnBn = "একই গ্রুপের ওষুধ বারবার দেবেন না। সবসময় মাস্ক ও গ্লাভস পরুন।",
            chemWarnEn = "Rotate fungicide groups per agronomist advice; always wear PPE.",
        ),
        "Fresh Leaf" to AdvisoryInfo(
            key = "Fresh Leaf",
            nameBn = "সুস্থ পাতা (ফ্রেশ লিফ)",
            nameEn = "Fresh Leaf (Healthy)",
            pathogenBn = "কোনো রোগ শনাক্ত হয়নি",
            pathogenEn = "No Disease Detected",
            severity = "healthy",
            spreadRiskBn = "নিরাপদ — নিয়মিত পর্যবেক্ষণ চালিয়ে যান",
            spreadRiskEn = "Safe — continue routine scouting",
            voiceBn = "সুখবর! পাতাটি সুস্থ আছে, কোনো রোগ শনাক্ত হয়নি। অযথা ওষুধ ছিটিয়ে টাকা নষ্ট করবেন না। তবে কড়া রোদে ছবি তুলে থাকলে ছায়ায় ধরে আরেকবার পরীক্ষা করুন।",
            stepsBn = listOf(
                "অপ্রয়োজনীয় কীটনাশক বা ছত্রাকনাশক স্প্রে করা থেকে বিরত থাকুন — খরচ ও পরিবেশ দুইই বাঁচবে।",
                "সপ্তাহে অন্তত ২ দিন সকালে পাতার উপরের ও নিচের পিঠ ঘুরে দেখুন।",
                "কড়া দুপুরের রোদে ছবি তুলে থাকলে পাতাটি হাতের ছায়ায় ধরে আরেকবার যাচাই করুন।",
            ),
            stepsEn = listOf(
                "Avoid unnecessary chemical sprays to protect farm profit, soil, and workers.",
                "Scout both upper and lower leaf surfaces twice a week.",
                "If captured under harsh midday sun glare, shade the leaf and rescan to confirm.",
            ),
            daeBn = "সুষম জৈব সার, সকালের গোড়ায় সেচ ও আগাছা পরিষ্কার রাখাই সুস্থ গোলাপ বাগানের মূল চাবিকাঠি।",
            daeEn = "Maintain balanced organic nutrition, morning root-zone irrigation, and weed-free beds.",
            chemWarnBn = "সুস্থ গাছে অযথা রাসায়নিক স্প্রে করবেন না।",
            chemWarnEn = "No chemical treatment needed.",
        ),
        "Insect Hole" to AdvisoryInfo(
            key = "Insect Hole",
            nameBn = "পোকার ছিদ্র (ইনসেক্ট হোল)",
            nameEn = "Insect Hole (Pest Damage)",
            pathogenBn = "পাতাখেকো পোকা (বিটল / লেদা পোকা / স-ফ্লাই)",
            pathogenEn = "Chewing Pest (Chafer Beetle / Caterpillar / Sawfly)",
            severity = "moderate",
            spreadRiskBn = "মাঝারি ঝুঁকি — পাতা ও কুঁড়ি খেয়ে ফুলের বাজারমূল্য কমায়",
            spreadRiskEn = "Moderate risk — chewing pests damage leaves and marketable rose buds",
            voiceBn = "পাতায় পোকার ছিদ্র বা ইনসেক্ট হোল শনাক্ত হয়েছে। ভোরবেলা বা সন্ধ্যার পর পাতার নিচের পিঠে পোকা বা ডিম খুঁজে সরান। প্রথমে জৈব নিম তেল স্প্রে করতে পারেন; ছত্রাকনাশক দেবেন না, এটি পোকার আক্রমণ।",
            stepsBn = listOf(
                "ভোরবেলা ও সন্ধ্যার পর পাতার নিচের পিঠ ও কুঁড়িতে পোকা ও ডিম খুঁজে হাত দিয়ে নষ্ট করুন।",
                "জৈব সমাধান: প্রতি লিটার পানিতে ৩–৫ মি.লি. খাঁটি নিম তেল + সামান্য তরল সাবান মিশিয়ে বিকেলে পাতার নিচে স্প্রে করুন।",
                "বাগানে হলুদ আঠালো ফাঁদ (Yellow Sticky Trap) ব্যবহার করুন।",
                "ছত্রাকনাশক দেবেন না — এটি ছত্রাক নয়, পোকার আক্রমণ!",
            ),
            stepsEn = listOf(
                "Inspect leaf undersides and tender buds at dawn/dusk; hand-pick beetles, larvae, and eggs.",
                "Organic IPM first step: Spray emulsified Neem oil (3-5 mL/L water) on undersides in late afternoon.",
                "Install yellow sticky traps and clear nearby weeds.",
                "Do NOT apply fungicides — this is insect feeding damage, not a fungal disease.",
            ),
            daeBn = "আক্রমণ ব্যাপক হলে স্থানীয় SAAO বা ১৬১২৩-এর পরামর্শে DAE অনুমোদিত নিরাপদ কীটনাশক বিকেলে প্রয়োগ করুন।",
            daeEn = "For heavy outbreaks, consult DAE/16123 for registered IPM insecticides applied in late afternoon.",
            chemWarnBn = "ফুল ফোটার সময় সকালে বিষাক্ত কীটনাশক দেবেন না (মৌমাছি মারা যায়)।",
            chemWarnEn = "Avoid morning spraying during bee foraging; follow full label PPE.",
        ),
        "Powdery Mildew" to AdvisoryInfo(
            key = "Powdery Mildew",
            nameBn = "পাউডারি মিলডিউ (সাদা গুঁড়া রোগ)",
            nameEn = "Powdery Mildew",
            pathogenBn = "ছত্রাক (Podosphaera pannosa)",
            pathogenEn = "Fungal (Podosphaera pannosa)",
            severity = "high",
            spreadRiskBn = "উচ্চ ঝুঁকি — শুষ্ক দিন ও ঠান্ডা রাতে দ্রুত কুঁড়িতে ছড়ায়",
            spreadRiskEn = "High risk — thrives in warm dry days with humid nights, deforming buds",
            voiceBn = "সতর্কতা! পাতায় পাউডারি মিলডিউ বা সাদা গুঁড়া রোগ শনাক্ত হয়েছে। আক্রান্ত কচি ডগা ছাঁটাই করুন, অতিরিক্ত ইউরিয়া সার দেওয়া কমান এবং ১৬১২৩-এর পরামর্শে অনুমোদিত সালফার বা ছত্রাকনাশক বিকেলে স্প্রে করুন।",
            stepsBn = listOf(
                "বেশি সাদা গুঁড়া পড়া কচি ডগা ও পাতা সাবধানে কেটে বাগানের বাইরে সরিয়ে ফেলুন।",
                "অতিরিক্ত ইউরিয়া সার দেওয়া সাময়িকভাবে কমান।",
                "গাছের মাঝে পর্যাপ্ত সূর্যের আলো ও বাতাস চলাচল নিশ্চিত করুন।",
            ),
            stepsEn = listOf(
                "Prune heavily coated tender tips and buds gently and remove off-site.",
                "Avoid excess nitrogen/urea fertilizer temporarily.",
                "Ensure open spacing, sunlight, and airflow between nursery rows.",
            ),
            daeBn = "DAE বা ১৬১২৩-এর পরামর্শে অনুমোদিত সালফার-ভিত্তিক বা ট্রায়াজোল গ্রুপের ছত্রাকনাশক বিকেলে ঠান্ডা আবহাওয়ায় প্রয়োগ করুন।",
            daeEn = "Consult DAE/16123 for wettable sulfur or registered triazole fungicides applied in cool late afternoon.",
            chemWarnBn = "তাপমাত্রা ৩২°সে-এর বেশি থাকলে সালফার স্প্রে করবেন না (পাতা পুড়ে যেতে পারে)।",
            chemWarnEn = "Never spray sulfur above 32°C (causes leaf scorch); always wear PPE.",
        ),
        "Rose Mosaic" to AdvisoryInfo(
            key = "Rose Mosaic",
            nameBn = "রোজ মোজাইক (ভাইরাস রোগ)",
            nameEn = "Rose Mosaic Virus (RMV)",
            pathogenBn = "ভাইরাস (PNRSV / ApMV)",
            pathogenEn = "Viral Complex (PNRSV / ApMV)",
            severity = "critical",
            spreadRiskBn = "স্থায়ী সংক্রমণ — কলম (Grafting) ও জীবাণুযুক্ত কাঁচির মাধ্যমে ছড়ায়",
            spreadRiskEn = "Permanent systemic infection — spreads via infected grafting budwood and shears",
            voiceBn = "গুরুত্বপূর্ণ সতর্কতা! এটি রোজ মোজাইক ভাইরাস রোগ। দয়া করে কোনো ছত্রাকনাশক বা কীটনাশক কিনে টাকা নষ্ট করবেন না — কোনো স্প্রে দিয়ে ভাইরাস ভালো হয় না। এই গাছ থেকে কখনো কলম বা চারা তৈরি করবেন না।",
            stepsBn = listOf(
                "অতি জরুরি: কোনো ছত্রাকনাশক বা কীটনাশক স্প্রে করে টাকা নষ্ট করবেন না — ভাইরাস স্প্রে-তে সারে না!",
                "এই আক্রান্ত গাছ থেকে কখনোই কলম (Grafting) বা নতুন চারা তৈরি করবেন না।",
                "আক্রান্ত গাছে কাঁচি ব্যবহারের পর ব্লিচ বা স্পিরিট দিয়ে জীবাণুমুক্ত করুন।",
                "গাছ দুর্বল হলে ধীরে ধীরে সুস্থ সার্টিফায়েড চারা দিয়ে প্রতিস্থাপন করুন।",
            ),
            stepsEn = listOf(
                "DO NOT waste money on fungicides or insecticides — no spray cures Rose Mosaic Virus.",
                "NEVER take cuttings or grafting budwood from an infected mother bush.",
                "Disinfect pruning shears with bleach/alcohol immediately after touching infected plants.",
                "Replace severely stunted plants gradually with certified virus-free nursery stock.",
            ),
            daeBn = "সঠিক চারা ও কলম ব্যবস্থাপনার জন্য স্থানীয় হর্টিকালচার সেন্টার বা ১৬১২৩-এ যোগাযোগ করুন।",
            daeEn = "Source certified virus-indexed rootstock via local DAE Horticulture Centers or call 16123.",
            chemWarnBn = "ভাইরাস রোগে রাসায়নিক স্প্রে সম্পূর্ণ অকার্যকর ও অর্থের অপচয়।",
            chemWarnEn = "Chemical sprays are completely ineffective against plant viruses.",
        ),
        "Rose Rust" to AdvisoryInfo(
            key = "Rose Rust",
            nameBn = "রোজ রাস্ট (মরিচা রোগ)",
            nameEn = "Rose Rust",
            pathogenBn = "ছত্রাক (Phragmidium spp.)",
            pathogenEn = "Fungal (Phragmidium spp.)",
            severity = "high",
            spreadRiskBn = "উচ্চ ঝুঁকি — বাতাসে কমলা মরিচা-গুঁড়া দ্রুত পাশের গাছে ছড়ায়",
            spreadRiskEn = "High risk — orange pustules under leaves disperse rapidly in wind",
            voiceBn = "সতর্কতা! পাতায় রোজ রাস্ট বা মরিচা রোগ শনাক্ত হয়েছে। আক্রান্ত পাতা সাবধানে কেটে বাগানের বাইরে পুড়িয়ে ফেলুন, সকালে গোড়ায় পানি দিন এবং ১৬১২৩-এর পরামর্শে পাতার নিচের পিঠ ভিজিয়ে ছত্রাকনাশক স্প্রে করুন।",
            stepsBn = listOf(
                "আক্রান্ত পাতা ও ঝরা পাতা সাবধানে তুলে বাগানের বাইরে পুড়িয়ে ফেলুন (কম্পোস্ট বানাবেন না!)।",
                "পাতা ভিজিয়ে সেচ দেবেন না — সকালে সরাসরি গোড়ায় পানি দিন।",
                "পাতার নিচের পিঠ নিয়মিত পরীক্ষা করুন এবং বাতাস চলাচল বাড়ান।",
            ),
            stepsEn = listOf(
                "Remove infected and fallen leaves immediately and destroy off-site (never compost).",
                "Switch strictly to morning root-zone watering so leaves dry rapidly.",
                "Inspect leaf undersides weekly and thin dense canopy.",
            ),
            daeBn = "ব্যাপক আক্রমণে স্থানীয় SAAO বা ১৬১২৩-এর পরামর্শে DAE অনুমোদিত ছত্রাকনাশক (প্রোপিকোনাজল বা ম্যানকোজেব গ্রুপ) পাতার নিচের পিঠ ভিজিয়ে বিকেলে স্প্রে করুন।",
            daeEn = "Consult DAE/16123 for registered rust fungicides (Propiconazole or Mancozeb class), covering leaf undersides.",
            chemWarnBn = "মাস্ক-গ্লাভস পরুন এবং পাতার নিচের পিঠে ভালোভাবে স্প্রে নিশ্চিত করুন।",
            chemWarnEn = "Wear PPE and ensure thorough underside coverage without exceeding label dose.",
        ),
    )
}
