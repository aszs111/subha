package com.adel.subha.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import com.adel.subha.audio.VoiceStore
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject

/** ذكر واحد: نصه، وهدفه (٠ = بلا حد)، وعدده الحالي، ومجموعه الكلي. */
data class Dhikr(
    val id: Long,
    val text: String,
    val target: Int,
    val count: Int = 0,
    val total: Long = 0,
    val bead: String = "olive",
    val today: Int = 0,
    val day: Long = 0,
    /** فضل الذكر (نص حر)؛ للأذكار الافتراضية يُملأ من الصحيحين. */
    val fadl: String = "",
)

/** نتيجة التسبيحة الواحدة. */
enum class Tick { NORMAL, REACHED }

private data class Seed(val text: String, val target: Int, val bead: String)

private val DEFAULTS = listOf(
    Seed("سُبْحَانَ اللهِ", 33, "olive"),
    Seed("الْحَمْدُ لِلّٰهِ", 33, "olive"),
    Seed("اللهُ أَكْبَرُ", 33, "olive"),
    Seed("سُبْحَانَ اللهِ وَبِحَمْدِهِ", 100, "yusr"),
    Seed("أَسْتَغْفِرُ اللهَ", 100, "amber"),
    Seed("لَا إِلٰهَ إِلَّا اللهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ", 100, "turquoise"),
    Seed("اللَّهُمَّ صَلِّ عَلَى نَبِيِّنَا مُحَمَّدٍ", 100, "agate"),
)

private fun seedList() = DEFAULTS.mapIndexed { i, d -> Dhikr(i + 1L, d.text, d.target, bead = d.bead, fadl = Fadl.of(d.text)) }

private fun todayEpoch(): Long = java.time.LocalDate.now().toEpochDay()

/** حالة التطبيق كلها، تُحفظ في SharedPreferences عند كل تغيير. */
class AppState private constructor(context: Context) {
    companion object {
        @Volatile private var inst: AppState? = null
        /** نسخة واحدة يتشاركها التطبيق وخدمة العدّ بأزرار الصوت. */
        fun get(context: Context): AppState = inst ?: synchronized(this) { inst ?: AppState(context.applicationContext).also { inst = it } }
    }
    private val prefs = context.getSharedPreferences("subha", Context.MODE_PRIVATE)

    val adhkar = mutableStateListOf<Dhikr>()
    var currentId by mutableStateOf(0L); private set
    var sound by mutableStateOf(prefs.getBoolean("sound", true)); private set
    var vibrate by mutableStateOf(prefs.getBoolean("vibrate", true)); private set
    var keepOn by mutableStateOf(prefs.getBoolean("keepOn", true)); private set
    var autoNext by mutableStateOf(prefs.getBoolean("autoNext", true)); private set
    var voiceSensitivity by mutableStateOf(prefs.getFloat("voiceSens2", 0.75f)); private set
    /** ٠ متساهل .. ١ صارم في تمييز لفظ الذكر. */
    var matchStrict by mutableStateOf(prefs.getFloat("matchStrict", 0.5f)); private set
    /** بصمات الصوت المسجّلة؛ voiceRev يتغيّر عند كل حفظ أو حذف. */
    val voices = VoiceStore(context)
    var voiceRev by mutableIntStateOf(0); private set
    /** التلميحات: لا تظهر إن اختار المستخدم ذلك؛ وتظهر مرة في كل تشغيل حتى يختار. */
    var tipsOff by mutableStateOf(prefs.getBoolean("tipsOff", false)); private set
    var tipsPending by mutableStateOf(!prefs.getBoolean("tipsOff", false))
    fun closeTips(never: Boolean) {
        tipsPending = false
        if (never) { tipsOff = true; prefs.edit().putBoolean("tipsOff", true).apply() }
    }
    fun replayTips() { tipsOff = false; prefs.edit().putBoolean("tipsOff", false).apply(); tipsPending = true }
    /** العدّ بزرَّي الصوت ولو كانت الشاشة مطفأة. */
    var volumeKeys by mutableStateOf(prefs.getBoolean("volKeys", false)); private set
    fun changeVolumeKeys(v: Boolean) { volumeKeys = v; prefs.edit().putBoolean("volKeys", v).apply() }
    var sway by mutableStateOf(prefs.getBoolean("sway", true)); private set
    var volume by mutableStateOf(prefs.getFloat("volume", 0.8f)); private set
    var background by mutableStateOf(prefs.getString("bg", "black") ?: "black"); private set

    init {
        val raw = prefs.getString("adhkar2", null)
        if (raw == null) {
            adhkar.addAll(seedList())
        } else {
            runCatching {
                val a = JSONArray(raw)
                for (i in 0 until a.length()) {
                    val o = a.getJSONObject(i)
                    adhkar.add(
                        Dhikr(
                            o.getLong("id"), o.getString("t"), o.optInt("g", 0), o.optInt("c", 0), o.optLong("s", 0),
                            o.optString("b", "olive"), o.optInt("td", 0), o.optLong("dy", 0),
                            if (o.has("f")) o.getString("f") else Fadl.of(o.getString("t")),
                        )
                    )
                }
            }
            if (adhkar.isEmpty()) adhkar.addAll(seedList())
        }
        currentId = prefs.getLong("current", adhkar.first().id)
        if (adhkar.none { it.id == currentId }) currentId = adhkar.first().id
        saveList()
    }

    val current: Dhikr get() = adhkar.firstOrNull { it.id == currentId } ?: adhkar.first()

    private fun saveList() {
        val a = JSONArray()
        adhkar.forEach { d ->
            a.put(JSONObject().put("id", d.id).put("t", d.text).put("g", d.target).put("c", d.count).put("s", d.total)
                .put("b", d.bead).put("td", d.today).put("dy", d.day).put("f", d.fadl))
        }
        prefs.edit().putString("adhkar2", a.toString()).putLong("current", currentId).apply()
    }

    private fun replace(d: Dhikr) {
        val i = adhkar.indexOfFirst { it.id == d.id }
        if (i >= 0) adhkar[i] = d
        saveList()
    }

    /** خرزة سقطت: زد العدد. */
    fun tick(): Tick {
        val d = current
        val td = todayEpoch()
        val n = d.copy(count = d.count + 1, total = d.total + 1, today = (if (d.day == td) d.today else 0) + 1, day = td)
        replace(n)
        return if (n.target > 0 && n.count == n.target) Tick.REACHED else Tick.NORMAL
    }

    /** الانتقال إلى الذكر التالي في القائمة (للورد المتتابع) وبدء عدّه من الصفر. */
    /** عدد اليوم لهذا الذكر (يُصفَّر مع بداية يوم جديد). */
    fun todayOf(d: Dhikr): Int = if (d.day == todayEpoch()) d.today else 0

    fun goNext(step: Int = 1) {
        if (adhkar.size < 2) return
        val i = adhkar.indexOfFirst { it.id == currentId }
        val next = adhkar[((i + step) % adhkar.size + adhkar.size) % adhkar.size]
        currentId = next.id
        replace(next.copy(count = 0))
    }

    /** تنقّل يدوي بين الأذكار دون تصفير. */
    fun browse(step: Int) {
        if (adhkar.size < 2) return
        val i = adhkar.indexOfFirst { it.id == currentId }
        currentId = adhkar[((i + step) % adhkar.size + adhkar.size) % adhkar.size].id
        saveList()
    }

    /** آخر تصفير (للتراجع عنه): رقم الذكر والعدد قبله. */
    private var lastReset: Pair<Long, Int>? = null

    fun reset(): Int {
        val d = current
        if (d.count > 0) lastReset = d.id to d.count
        replace(d.copy(count = 0))
        return d.count
    }

    /** التراجع: يُرجع آخر تصفير إن كان، وإلا يُنقص خرزة واحدة. يرجع true إن تغيّر شيء. */
    fun undo(): Boolean {
        val d = current
        val r = lastReset
        if (r != null && r.first == d.id && d.count == 0) {
            lastReset = null; replace(d.copy(count = r.second)); return true
        }
        lastReset = null
        if (d.count <= 0) return false
        val td = todayEpoch()
        replace(d.copy(count = d.count - 1, total = (d.total - 1).coerceAtLeast(0),
            today = if (d.day == td) (d.today - 1).coerceAtLeast(0) else d.today))
        return true
    }

    fun restoreCount(n: Int) = replace(current.copy(count = n))

    fun select(id: Long) { currentId = id; saveList() }

    // ===== حفظ موضع الوقوف: ذكر وعدده، ليُستأنف منه لاحقًا =====
    data class Saved(val id: Long, val count: Int, val at: Long)

    val saved = mutableStateListOf<Saved>().apply {
        runCatching {
            val a = JSONArray(prefs.getString("saved", "[]"))
            for (i in 0 until a.length()) { val o = a.getJSONObject(i); add(Saved(o.getLong("id"), o.getInt("c"), o.getLong("at"))) }
        }
    }

    private fun saveSaved() {
        val a = JSONArray()
        saved.forEach { a.put(JSONObject().put("id", it.id).put("c", it.count).put("at", it.at)) }
        prefs.edit().putString("saved", a.toString()).apply()
    }

    /** يحفظ الذكر الحالي وعدده (يحل محل حفظ سابق للذكر نفسه، ويصير أولًا). */
    fun saveCurrent(): Saved? {
        val d = current
        if (d.count <= 0) return null
        val s = Saved(d.id, d.count, System.currentTimeMillis())
        saved.removeAll { it.id == d.id }
        saved.add(0, s)
        saveSaved()
        return s
    }

    /** يستأنف ذكرًا محفوظًا: يختاره ويعيد عدده ويجعله بلا حد، ثم يزيله من المحفوظات. */
    fun resume(s: Saved) {
        val d = adhkar.firstOrNull { it.id == s.id } ?: run { removeSaved(s); return }
        currentId = d.id
        replace(d.copy(count = s.count, target = 0))
        removeSaved(s)
    }

    fun removeSaved(s: Saved) { saved.removeAll { it.id == s.id }; saveSaved() }

    fun add(text: String, target: Int, fadl: String = "") {
        val id = (adhkar.maxOfOrNull { it.id } ?: 0L) + 1
        adhkar.add(Dhikr(id, text.trim(), target, bead = current.bead, fadl = fadl.trim().ifEmpty { Fadl.of(text) }))
        saveList()
    }

    fun update(id: Long, text: String, target: Int, fadl: String) {
        val d = adhkar.firstOrNull { it.id == id } ?: return
        replace(d.copy(text = text.trim(), target = target, fadl = fadl.trim()))
    }

    fun setTarget(target: Int) = replace(current.copy(target = target))

    fun delete(id: Long) {
        if (adhkar.size <= 1) return
        adhkar.removeAll { it.id == id }
        if (saved.removeAll { it.id == id }) saveSaved()
        voices.delete(id); voiceRev++
        if (currentId == id) currentId = adhkar.first().id
        saveList()
    }

    fun move(id: Long, delta: Int) {
        val i = adhkar.indexOfFirst { it.id == id }
        val j = i + delta
        if (i < 0 || j !in adhkar.indices) return
        val d = adhkar.removeAt(i)
        adhkar.add(j, d)
        saveList()
    }

    fun clearTotal(id: Long) {
        val d = adhkar.firstOrNull { it.id == id } ?: return
        replace(d.copy(total = 0))
    }

    fun changeSound(v: Boolean) { sound = v; prefs.edit().putBoolean("sound", v).apply() }
    fun changeVibrate(v: Boolean) { vibrate = v; prefs.edit().putBoolean("vibrate", v).apply() }
    fun changeKeepOn(v: Boolean) { keepOn = v; prefs.edit().putBoolean("keepOn", v).apply() }
    fun changeAutoNext(v: Boolean) { autoNext = v; prefs.edit().putBoolean("autoNext", v).apply() }
    fun setBead(style: String, all: Boolean = false) {
        if (all) {
            for (i in adhkar.indices) adhkar[i] = adhkar[i].copy(bead = style)
            saveList()
        } else replace(current.copy(bead = style))
    }
    fun changeVoiceSensitivity(v: Float) { voiceSensitivity = v; prefs.edit().putFloat("voiceSens2", v).apply() }
    fun changeMatchStrict(v: Float) { matchStrict = v; prefs.edit().putFloat("matchStrict", v).apply() }
    /** حدّ القبول في المطابقة: من ١٫٣٨ (متساهل) إلى ١٫١٠ (صارم). */
    val strictValue: Float get() = 1.38f - 0.28f * matchStrict
    fun saveVoice(id: Long, templates: List<Array<FloatArray>>, durMs: Float) { voices.save(id, templates, durMs); voiceRev++ }
    fun deleteVoice(id: Long) { voices.delete(id); voiceRev++ }
    fun changeSway(v: Boolean) { sway = v; prefs.edit().putBoolean("sway", v).apply() }
    fun changeVolume(v: Float) { volume = v; prefs.edit().putFloat("volume", v).apply() }
    fun changeBackground(v: String) { background = v; prefs.edit().putString("bg", v).apply() }
}

/** أرقام عربية مشرقية: ١٢٣ */
fun Number.ar(): String = toString().map { c -> if (c in '0'..'9') '٠' + (c - '0') else c }.joinToString("")
