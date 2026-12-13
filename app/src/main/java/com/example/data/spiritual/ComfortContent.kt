package com.example.data.spiritual

data class QuranicComfortVerse(
    val id: String,
    val surahRef: String,
    val theme: String,
    val arabic: String,
    val transliteration: String,
    val translation: String,
    val reflection: String,
)

data class ProphetTrialStory(
    val id: String,
    val prophetName: String,
    val title: String,
    val quranRef: String,
    val trialSummary: String,
    val patienceLesson: String,
    val keyDuaOrVerse: String,
)

data class HealingDua(
    val id: String,
    val title: String,
    val occasion: String,
    val arabic: String,
    val transliteration: String,
    val translation: String,
)

object ComfortContent {
    val quranicVerses = listOf(
        QuranicComfortVerse(
            id = "shuaara_80",
            surahRef = "Surah Ash-Shu'ara (26:80)",
            theme = "Allah is the True Healer",
            arabic = "وَإِذَا مَرِضْتُ فَهُوَ يَشْفِينِ",
            transliteration = "Wa idha maridtu fahuwa yashfeen",
            translation = "\"And when I am ill, it is He who cures me.\"",
            reflection = "Medicines, dialysis machines, and doctors are means placed in your path, while ultimate healing (Shifa) and strength come directly from Allah's mercy.",
        ),
        QuranicComfortVerse(
            id = "sharh_5_6",
            surahRef = "Surah Ash-Sharh (94:5–6)",
            theme = "Ease Accompanies Hardship",
            arabic = "فَإِنَّ مَعَ الْعُسْرِ يُسْرًا ۝ إِنَّ مَعَ الْعُسْرِ يُسْرًا",
            transliteration = "Fa-inna ma'al-'usri yusra. Inna ma'al-'usri yusra.",
            translation = "\"For indeed, with hardship will be ease. Indeed, with hardship will be ease.\"",
            reflection = "Allah promises ease not only after difficulty, but alongside it — in the warmth of family, moments of calm during dialysis, and unseen strength in your heart.",
        ),
        QuranicComfortVerse(
            id = "baqarah_286",
            surahRef = "Surah Al-Baqarah (2:286)",
            theme = "Mercy Beyond What You Bear",
            arabic = "لَا يُكَلِّفُ اللَّهُ نَفْسًا إِلَّا وُسْعَهَا",
            transliteration = "La yukallifullahu nafsan illa wus'aha",
            translation = "\"Allah does not burden a soul beyond that it can bear.\"",
            reflection = "Every needle prick, fluid restriction, and long session is known to Allah, who measured your capacity and surrounds you with reward for every patient breath.",
        ),
        QuranicComfortVerse(
            id = "anbiya_83_84",
            surahRef = "Surah Al-Anbiya (21:83–84)",
            theme = "The Prayer of Prophet Ayyub (AS)",
            arabic = "أَنِّي مَسَّنِيَ الضُّرُّ وَأَنتَ أَرْحَمُ الرَّاحِمِينَ",
            transliteration = "Anni massaniya ad-durru wa Anta Arhamur-Rahimeen",
            translation = "\"Indeed, adversity has touched me, and You are the Most Merciful of the merciful.\"",
            reflection = "Notice the gentleness and etiquette of this prayer: Prophet Ayyub (AS) simply placed his pain before Allah's boundless mercy — and Allah answered him.",
        ),
        QuranicComfortVerse(
            id = "zumar_53",
            surahRef = "Surah Az-Zumar (39:53)",
            theme = "Never Despair of Allah's Mercy",
            arabic = "لَا تَقْنَطُوا مِن رَّحْمَةِ اللَّهِ ۚ إِنَّ اللَّهَ يَغْفِرُ الذُّنُوبَ جَمِيعًا ۚ إِنَّهُ هُوَ الْغَفُورُ الرَّحِيمُ",
            transliteration = "La taqnatu min rahmatillah; innallaha yaghfirudh-dhunuba jamee'a",
            translation = "\"Do not despair of the mercy of Allah. Indeed, Allah forgives all sins. Indeed, it is He who is the Forgiving, the Merciful.\"",
            reflection = "Illness never means Allah has turned away from you; in authentic Prophetic teachings, every ache and fatigue is a means of mercy, purification, and elevation.",
        ),
        QuranicComfortVerse(
            id = "baqarah_153",
            surahRef = "Surah Al-Baqarah (2:153)",
            theme = "Strength Through Patience & Prayer",
            arabic = "يَا أَيُّهَا الَّذِينَ آمَنُوا اسْتَعِينُوا بِالصَّبْرِ وَالصَّلَاةِ ۚ إِنَّ اللَّهَ مَعَ الصَّابِرِينَ",
            transliteration = "Ya ayyuhalladhina amanu-sta'inu bis-sabri was-salah; innallaha ma'as-sabireen",
            translation = "\"O you who have believed, seek help through patience and prayer. Indeed, Allah is with the patient.\"",
            reflection = "You are never alone in the dialysis chair: Allah declares His special closeness ('Ma'iyyah') with those who endure with quiet patience.",
        ),
        QuranicComfortVerse(
            id = "isra_82",
            surahRef = "Surah Al-Isra (17:82)",
            theme = "Healing & Mercy for the Believers",
            arabic = "وَنُنَزِّلُ مِنَ الْقُرْآنِ مَا هُوَ شِفَاءٌ وَرَحْمَةٌ لِّلْمُؤْمِنِينَ",
            transliteration = "Wa nunazzilu minal-Qur'ani ma huwa shifa'un wa rahmatul-lil-mu'mineen",
            translation = "\"And We send down of the Quran that which is healing and mercy for the believers.\"",
            reflection = "Listening to or reciting even a few verses during treatment brings tranquility to the heart and steadiness to the mind.",
        ),
    )

    val prophetStories = listOf(
        ProphetTrialStory(
            id = "ayyub",
            prophetName = "Prophet Ayyub (AS)",
            title = "Patience Through Long Physical Illness",
            quranRef = "Surah Al-Anbiya 21:83–84 & Surah Sad 38:41–44",
            trialSummary = "Prophet Ayyub (AS) once enjoyed abundant health, family, and wealth. He was tested for years with severe bodily illness, loss of wealth, and isolation, yet his tongue remained constant in remembering and thanking Allah.",
            patienceLesson = "He never complained against Allah's wisdom. When his hardship reached its peak, he turned with humble words calling upon Allah as the Most Merciful of the merciful. Allah commanded him to strike the ground, bringing forth a cool spring to wash and drink — restoring his health and multiplying his blessings.",
            keyDuaOrVerse = "Rabbi anni massaniya ad-durru wa Anta Arhamur-Rahimeen — 'My Lord, adversity has touched me, and You are the Most Merciful of the merciful.'",
        ),
        ProphetTrialStory(
            id = "yaqub",
            prophetName = "Prophet Yaqub (AS)",
            title = "Sabrun Jameel (Beautiful Patience) in Prolonged Grief",
            quranRef = "Surah Yusuf 12:18, 12:83–87",
            trialSummary = "Separated from his beloved son Yusuf (AS) for decades, Prophet Yaqub (AS) wept until his eyes lost their sight from sorrow, enduring years of uncertainty and physical weakness.",
            patienceLesson = "Even when others thought his hope had faded, he held onto 'Sabrun Jameel' — patience without bitterness — and taught his family: 'Never despair of Allah's soothing mercy.' In Allah's timing, his sight was restored and his family was reunited.",
            keyDuaOrVerse = "Innama ashku baththi wa huzni ilallah — 'I only complain of my suffering and my grief to Allah.' (12:86)",
        ),
        ProphetTrialStory(
            id = "yunus",
            prophetName = "Prophet Yunus (AS)",
            title = "Calling Out From the Deepest Darkness",
            quranRef = "Surah Al-Anbiya 21:87–88",
            trialSummary = "Surrounded by three layers of darkness — the night, the deep sea, and the belly of the whale — Prophet Yunus (AS) faced complete physical confinement where no human help could reach him.",
            patienceLesson = "In that hopeless space, he turned inward with honesty, glorification of Allah, and humility. Allah immediately responded and saved him — and promised in the very next verse: 'And thus do We save the believers.'",
            keyDuaOrVerse = "La ilaha illa Anta Subhanaka inni kuntu minaz-zalimin — 'There is no deity except You; exalted are You. Indeed, I have been of the wrongdoers.'",
        ),
        ProphetTrialStory(
            id = "ibrahim",
            prophetName = "Prophet Ibrahim (AS)",
            title = "Unshakeable Trust in the Creator Who Heals",
            quranRef = "Surah Ash-Shu'ara 26:78–80 & Al-Anbiya 21:69",
            trialSummary = "Prophet Ibrahim (AS) stood alone against an entire society and was cast into a blazing fire. He attributed every blessing to Allah while humbly attributing sickness to human fragility and cure solely to Allah.",
            patienceLesson = "When the fire was meant to destroy him, Allah commanded: 'O fire, be coolness and peace upon Ibrahim.' Allah can transform any harsh circumstance or medical trial into safety and peace.",
            keyDuaOrVerse = "Hasbunallahu wa ni'mal wakeel — 'Sufficient for us is Allah, and He is the best Disposer of affairs.'",
        ),
        ProphetTrialStory(
            id = "musa",
            prophetName = "Prophet Musa (AS)",
            title = "Turning to Allah in Exhaustion & Need",
            quranRef = "Surah Al-Qasas 28:24",
            trialSummary = "Fleeing across the desert exhausted, hungry, and without shelter or family nearby, Prophet Musa (AS) still paused to help two strangers water their flock before sitting quietly in the shade.",
            patienceLesson = "Exhausted and vulnerable, he raised a short, deeply sincere prayer acknowledging his complete need for Allah's goodness — and Allah immediately opened doors of shelter, sustenance, and companionship.",
            keyDuaOrVerse = "Rabbi inni lima anzalta ilayya min khayrin faqir — 'My Lord, indeed I am, for whatever good You send down to me, in need.'",
        ),
    )

    val healingDuas = listOf(
        HealingDua(
            id = "dua_shifa",
            title = "Prophetic Dua for Complete Healing",
            occasion = "Before or during dialysis sessions & medicine times",
            arabic = "أَذْهِبِ الْبَأْسَ رَبَّ النَّاسِ، اشْفِ وَأَنْتَ الشَّافِي، لَا شِفَاءَ إِلَّا شِفَاؤُكَ، شِفَاءً لَا يُغَادِرُ سَقَمًا",
            transliteration = "Adhhibil-ba'sa Rabban-nas, ishfi wa Antash-Shafi, la shifa'a illa shifa'uka, shifa'an la yughadiru saqama.",
            translation = "Remove the hardship, Lord of mankind. Heal, for You are the Healer. There is no healing except Your healing — a healing that leaves behind no illness.",
        ),
        HealingDua(
            id = "dua_afiyah",
            title = "Dua for Well-Being (Afiyah)",
            occasion = "Morning & evening daily protection",
            arabic = "اللَّهُمَّ عَافِنِي فِي بَدَنِي، اللَّهُمَّ عَافِنِي فِي سَمْعِي، اللَّهُمَّ عَافِنِي فِي بَصَرِي",
            transliteration = "Allahumma 'afini fi badani, Allahumma 'afini fi sam'i, Allahumma 'afini fi basari.",
            translation = "O Allah, grant well-being to my body. O Allah, grant well-being to my hearing. O Allah, grant well-being to my sight.",
        ),
        HealingDua(
            id = "dua_pain",
            title = "When Feeling Pain or Fatigue",
            occasion = "Place hand on the area of discomfort, say Bismillah 3x, then recite 7x",
            arabic = "أَعُوذُ بِاللَّهِ وَقُدْرَتِهِ مِنْ شَرِّ مَا أَجِدُ وَأُحَاذِرُ",
            transliteration = "A'udhu billahi wa qudratihi min sharri ma ajidu wa uhadhir.",
            translation = "I seek refuge in Allah and His power from the harm of what I feel and what I fear.",
        ),
    )
}
