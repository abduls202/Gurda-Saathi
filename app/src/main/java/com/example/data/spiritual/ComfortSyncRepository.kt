package com.example.data.spiritual

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class ComfortSyncState(
    val verses: List<QuranicComfortVerse> = ComfortContent.quranicVerses,
    val stories: List<ProphetTrialStory> = ComfortContent.prophetStories,
    val duas: List<HealingDua> = ComfortContent.healingDuas,
    val isOnline: Boolean = false,
    val isSyncing: Boolean = false,
    val lastSyncedMillis: Long = 0L,
    val syncStatusMessage: String = "Offline library ready",
)

object ComfortSyncRepository {
    private const val PREFS_NAME = "comfort_online_cache"
    private const val KEY_VERSES = "cached_verses_json"
    private const val KEY_STORIES = "cached_stories_json"
    private const val KEY_DUAS = "cached_duas_json"
    private const val KEY_LAST_SYNCED = "last_synced_ms"
    private const val KEY_ROTATION = "sync_rotation"

    private data class RemoteVerseSpec(
        val id: String,
        val ayahRef: String,
        val surahRef: String,
        val theme: String,
        val transliteration: String,
        val reflection: String,
    )

    private data class RemoteDuaSpec(
        val id: String,
        val ayahRef: String,
        val title: String,
        val occasion: String,
        val transliteration: String,
    )

    private data class RemoteProphetSpec(
        val id: String,
        val ayahRef: String,
        val prophetName: String,
        val title: String,
        val quranRef: String,
        val trialSummary: String,
        val patienceLesson: String,
    )

    private val remoteVersePool = listOf(
        RemoteVerseSpec(
            id = "online_yunus_57",
            ayahRef = "10:57",
            surahRef = "Surah Yunus (10:57)",
            theme = "Healing for What Is in the Chest",
            transliteration = "Qad ja'atkum maw'izatum mir-Rabbikum wa shifa'ul-lima fis-sudur",
            reflection = "Even when physical recovery takes time, Allah's words heal worry, fear, and heaviness in the heart.",
        ),
        RemoteVerseSpec(
            id = "online_raad_28",
            ayahRef = "13:28",
            surahRef = "Surah Ar-Ra'd (13:28)",
            theme = "Hearts Find Rest in Remembering Allah",
            transliteration = "Ala bi-dhikrillahi tatma'innul-qulub",
            reflection = "During long dialysis hours, quiet dhikr steadies your heart rate, calms anxiety, and anchors the mind.",
        ),
        RemoteVerseSpec(
            id = "online_talaq_2_3",
            ayahRef = "65:3",
            surahRef = "Surah At-Talaq (65:3)",
            theme = "Whoever Relies on Allah — He Is Sufficient",
            transliteration = "Wa man yatawakkal 'alallahi fahuwa hasbuh",
            reflection = "Entrusting your lab reports, hospital bills, and tomorrow's session to Allah lifts the weight off your shoulders.",
        ),
        RemoteVerseSpec(
            id = "online_baqarah_155",
            ayahRef = "2:155",
            surahRef = "Surah Al-Baqarah (2:155)",
            theme = "Glad Tidings for the Patient",
            transliteration = "Wa bashshiris-sabireen",
            reflection = "Every test of health is temporary; Allah sends glad tidings specifically to those who persevere with patience.",
        ),
        RemoteVerseSpec(
            id = "online_nahl_69",
            ayahRef = "16:69",
            surahRef = "Surah An-Nahl (16:69)",
            theme = "Signs of Healing in Creation",
            transliteration = "Fihi shifa'ul-lin-nas",
            reflection = "Every medicine and natural remedy that brings relief works solely by the permission and wisdom of the Creator.",
        ),
        RemoteVerseSpec(
            id = "online_shuaara_80",
            ayahRef = "26:80",
            surahRef = "Surah Ash-Shu'ara (26:80)",
            theme = "Allah Is the True Healer",
            transliteration = "Wa idha maridtu fahuwa yashfeen",
            reflection = "Doctors, machines, and prescriptions are tools, while complete Shifa flows directly from Allah's mercy.",
        ),
        RemoteVerseSpec(
            id = "online_sharh_5",
            ayahRef = "94:5",
            surahRef = "Surah Ash-Sharh (94:5)",
            theme = "With Hardship Comes Ease",
            transliteration = "Fa-inna ma'al-'usri yusra",
            reflection = "Relief is woven alongside every hardship — look for the small mercies in family care and peaceful moments today.",
        ),
        RemoteVerseSpec(
            id = "online_baqarah_286",
            ayahRef = "2:286",
            surahRef = "Surah Al-Baqarah (2:286)",
            theme = "Mercy Matched to Your Strength",
            transliteration = "La yukallifullahu nafsan illa wus'aha",
            reflection = "Allah knows your exact stamina during each treatment and rewards every ounce of endurance.",
        ),
    )

    private val remoteDuaPool = listOf(
        RemoteDuaSpec(
            id = "online_dua_ayyub",
            ayahRef = "21:83",
            title = "Dua of Prophet Ayyub (AS) in Illness",
            occasion = "Quranic Prayer for Physical Relief & Mercy",
            transliteration = "Anni massaniya ad-durru wa Anta Arhamur-Rahimeen",
        ),
        RemoteDuaSpec(
            id = "online_dua_yunus",
            ayahRef = "21:87",
            title = "Dua of Prophet Yunus (AS) in Distress",
            occasion = "During Anxiety, Fatigue & Tough Dialysis Days",
            transliteration = "La ilaha illa Anta Subhanaka inni kuntu minaz-zalimin",
        ),
        RemoteDuaSpec(
            id = "online_dua_musa",
            ayahRef = "28:24",
            title = "Dua of Prophet Musa (AS) for Every Good",
            occasion = "Asking Allah for Relief, Provision & Strength",
            transliteration = "Rabbi inni lima anzalta ilayya min khayrin faqir",
        ),
        RemoteDuaSpec(
            id = "online_dua_rabbana",
            ayahRef = "2:201",
            title = "Comprehensive Dua for Goodness & Well-Being",
            occasion = "Daily Morning & Evening Supplication",
            transliteration = "Rabbana atina fid-dunya hasanatan wa fil-akhirati hasanah",
        ),
    )

    private val remoteProphetPool = listOf(
        RemoteProphetSpec(
            id = "online_yusuf_sabr",
            ayahRef = "12:86",
            prophetName = "Prophet Yaqub & Yusuf (AS)",
            title = "Pouring Out Grief Only to Allah",
            quranRef = "Surah Yusuf (12:86)",
            trialSummary = "Prophet Yaqub (AS) endured decades of separation and physical exhaustion until he lost his sight, yet remained tender and hopeful.",
            patienceLesson = "Sharing your deepest fears directly with Allah brings quiet relief even before external circumstances change.",
        ),
        RemoteProphetSpec(
            id = "online_muhammad_ease",
            ayahRef = "94:6",
            prophetName = "Prophet Muhammad (SAW)",
            title = "Reassurance in Seasons of Deep Exhaustion",
            quranRef = "Surah Ash-Sharh (94:5–6)",
            trialSummary = "Even the final Messenger (SAW) faced periods of intense physical strain, grief, and social hardship before relief arrived.",
            patienceLesson = "Allah revealed 'Indeed, with hardship comes ease' twice so the heart remembers that one hardship can never defeat two mercies.",
        ),
        RemoteProphetSpec(
            id = "online_ayyub_mercy",
            ayahRef = "38:42",
            prophetName = "Prophet Ayyub (AS)",
            title = "The Healing Spring of Mercy",
            quranRef = "Surah Sad (38:41–44)",
            trialSummary = "After prolonged illness, Prophet Ayyub (AS) turned solely to Allah with humility and gratitude.",
            patienceLesson = "Allah answered by creating a cool, refreshing spring for bathing and drinking — symbolizing hope, renewal, and complete restoration.",
        ),
    )

    fun isNetworkConnected(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    fun loadCachedState(context: Context): ComfortSyncState {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lastSynced = prefs.getLong(KEY_LAST_SYNCED, 0L)
        val cachedVerses = decodeVerses(prefs.getString(KEY_VERSES, null))
        val cachedStories = decodeStories(prefs.getString(KEY_STORIES, null))
        val cachedDuas = decodeDuas(prefs.getString(KEY_DUAS, null))
        val online = isNetworkConnected(context)

        return ComfortSyncState(
            verses = mergeVerses(cachedVerses, ComfortContent.quranicVerses),
            stories = mergeStories(cachedStories, ComfortContent.prophetStories),
            duas = mergeDuas(cachedDuas, ComfortContent.healingDuas),
            isOnline = online,
            lastSyncedMillis = lastSynced,
            syncStatusMessage = when {
                lastSynced > 0L && online -> "Connected • Tap New Insights to update"
                lastSynced > 0L -> "Offline • Showing latest synced cache"
                online -> "Connected • Tap New Insights to fetch online"
                else -> "Offline library ready"
            },
        )
    }

    suspend fun syncOnlineContent(context: Context): ComfortSyncState = withContext(Dispatchers.IO) {
        val online = isNetworkConnected(context)
        if (!online) {
            return@withContext loadCachedState(context).copy(
                isOnline = false,
                syncStatusMessage = "Offline • Showing cached verses & duas",
            )
        }

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val rotation = prefs.getInt(KEY_ROTATION, 0)

        // Pick a fresh rotating batch of verses, stories, and healing duas on each sync
        val verseBatch = rotateWindow(remoteVersePool, rotation, 4)
        val duaBatch = rotateWindow(remoteDuaPool, rotation, 3)
        val storyBatch = rotateWindow(remoteProphetPool, rotation, 2)

        val fetchedVerses = verseBatch.mapNotNull { spec ->
            fetchAyahEditions(spec.ayahRef)?.let { (arabic, sahih, yusufAli) ->
                QuranicComfortVerse(
                    id = spec.id,
                    surahRef = spec.surahRef,
                    theme = spec.theme,
                    arabic = arabic,
                    transliteration = spec.transliteration,
                    translation = "\"$sahih\"",
                    reflection = "${spec.reflection}\n\nInsight (Tafsir note): $yusufAli",
                )
            }
        }

        val fetchedStories = storyBatch.mapNotNull { spec ->
            fetchAyahEditions(spec.ayahRef)?.let { (_, sahih, _) ->
                ProphetTrialStory(
                    id = spec.id,
                    prophetName = spec.prophetName,
                    title = spec.title,
                    quranRef = spec.quranRef,
                    trialSummary = spec.trialSummary,
                    patienceLesson = spec.patienceLesson,
                    keyDuaOrVerse = "\"$sahih\" (${spec.quranRef})",
                )
            }
        }

        val fetchedDuas = duaBatch.mapNotNull { spec ->
            fetchAyahEditions(spec.ayahRef)?.let { (arabic, sahih, _) ->
                HealingDua(
                    id = spec.id,
                    title = spec.title,
                    occasion = spec.occasion,
                    arabic = arabic,
                    transliteration = spec.transliteration,
                    translation = sahih,
                )
            }
        }

        if (fetchedVerses.isNotEmpty() || fetchedStories.isNotEmpty() || fetchedDuas.isNotEmpty()) {
            val now = System.currentTimeMillis()
            prefs.edit()
                .putString(KEY_VERSES, encodeVerses(fetchedVerses))
                .putString(KEY_STORIES, encodeStories(fetchedStories))
                .putString(KEY_DUAS, encodeDuas(fetchedDuas))
                .putLong(KEY_LAST_SYNCED, now)
                .putInt(KEY_ROTATION, rotation + 1)
                .apply()

            return@withContext ComfortSyncState(
                verses = mergeVerses(fetchedVerses, ComfortContent.quranicVerses),
                stories = mergeStories(fetchedStories, ComfortContent.prophetStories),
                duas = mergeDuas(fetchedDuas, ComfortContent.healingDuas),
                isOnline = true,
                lastSyncedMillis = now,
                syncStatusMessage = "Live synced ${fetchedVerses.size + fetchedStories.size + fetchedDuas.size} fresh insights from Quran API",
            )
        }

        loadCachedState(context).copy(
            isOnline = true,
            syncStatusMessage = "Showing saved verses (server temporarily unreachable)",
        )
    }

    private fun <T> rotateWindow(list: List<T>, offset: Int, count: Int): List<T> {
        if (list.isEmpty()) return emptyList()
        val n = list.size
        return (0 until count.coerceAtMost(n)).map { i -> list[(offset + i) % n] }
    }

    private fun fetchAyahEditions(ayahRef: String): Triple<String, String, String>? {
        return try {
            val url = URL("https://api.alquran.cloud/v1/ayah/$ayahRef/editions/quran-uthmani,en.sahih,en.yusufali")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 7000
                readTimeout = 7000
                requestMethod = "GET"
            }
            if (conn.responseCode != 200) return null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            val json = JSONObject(body)
            val arr = json.optJSONArray("data") ?: return null
            if (arr.length() < 3) return null
            val arabic = arr.getJSONObject(0).optString("text")
            val sahih = arr.getJSONObject(1).optString("text")
            val yusuf = arr.getJSONObject(2).optString("text")
            if (arabic.isBlank() || sahih.isBlank()) null else Triple(arabic, sahih, yusuf)
        } catch (_: Exception) {
            null
        }
    }

    private fun mergeVerses(fresh: List<QuranicComfortVerse>, base: List<QuranicComfortVerse>): List<QuranicComfortVerse> {
        val seen = HashSet<String>()
        val result = ArrayList<QuranicComfortVerse>(fresh.size + base.size)
        for (item in fresh + base) {
            if (seen.add(item.id)) result.add(item)
        }
        return result
    }

    private fun mergeStories(fresh: List<ProphetTrialStory>, base: List<ProphetTrialStory>): List<ProphetTrialStory> {
        val seen = HashSet<String>()
        val result = ArrayList<ProphetTrialStory>(fresh.size + base.size)
        for (item in fresh + base) {
            if (seen.add(item.id)) result.add(item)
        }
        return result
    }

    private fun mergeDuas(fresh: List<HealingDua>, base: List<HealingDua>): List<HealingDua> {
        val seen = HashSet<String>()
        val result = ArrayList<HealingDua>(fresh.size + base.size)
        for (item in fresh + base) {
            if (seen.add(item.id)) result.add(item)
        }
        return result
    }

    private fun encodeVerses(list: List<QuranicComfortVerse>): String = JSONArray().apply {
        list.forEach {
            put(JSONObject().apply {
                put("id", it.id)
                put("surahRef", it.surahRef)
                put("theme", it.theme)
                put("arabic", it.arabic)
                put("transliteration", it.transliteration)
                put("translation", it.translation)
                put("reflection", it.reflection)
            })
        }
    }.toString()

    private fun decodeVerses(raw: String?): List<QuranicComfortVerse> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                QuranicComfortVerse(
                    id = o.getString("id"),
                    surahRef = o.getString("surahRef"),
                    theme = o.getString("theme"),
                    arabic = o.getString("arabic"),
                    transliteration = o.getString("transliteration"),
                    translation = o.getString("translation"),
                    reflection = o.getString("reflection"),
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeStories(list: List<ProphetTrialStory>): String = JSONArray().apply {
        list.forEach {
            put(JSONObject().apply {
                put("id", it.id)
                put("prophetName", it.prophetName)
                put("title", it.title)
                put("quranRef", it.quranRef)
                put("trialSummary", it.trialSummary)
                put("patienceLesson", it.patienceLesson)
                put("keyDuaOrVerse", it.keyDuaOrVerse)
            })
        }
    }.toString()

    private fun decodeStories(raw: String?): List<ProphetTrialStory> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                ProphetTrialStory(
                    id = o.getString("id"),
                    prophetName = o.getString("prophetName"),
                    title = o.getString("title"),
                    quranRef = o.getString("quranRef"),
                    trialSummary = o.getString("trialSummary"),
                    patienceLesson = o.getString("patienceLesson"),
                    keyDuaOrVerse = o.getString("keyDuaOrVerse"),
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeDuas(list: List<HealingDua>): String = JSONArray().apply {
        list.forEach {
            put(JSONObject().apply {
                put("id", it.id)
                put("title", it.title)
                put("occasion", it.occasion)
                put("arabic", it.arabic)
                put("transliteration", it.transliteration)
                put("translation", it.translation)
            })
        }
    }.toString()

    private fun decodeDuas(raw: String?): List<HealingDua> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                HealingDua(
                    id = o.getString("id"),
                    title = o.getString("title"),
                    occasion = o.getString("occasion"),
                    arabic = o.getString("arabic"),
                    transliteration = o.getString("transliteration"),
                    translation = o.getString("translation"),
                )
            }
        }.getOrDefault(emptyList())
    }
}
