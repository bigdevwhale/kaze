package app.kaze

import android.app.Application
import android.content.Context
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

internal fun Rhythm.encode() = JSONObject().put("name",name).put("art",art).put("cycles",cycles)
    .apply {
        if(guidedHof) put("hof",JSONArray(hof.map { row ->
            JSONObject().put("breaths",row.breaths).put("in",row.inhale).put("out",row.exhale)
                .put("retention",row.retention).put("open",row.open).put("recoveryIn",row.recoveryIn)
                .put("recoveryHold",row.recoveryHold).put("recoveryOut",row.recoveryOut).put("rest",row.rest)
        }))
    }
    .put("motif",animation.motif.name).put("palette",animation.palette).put("turn",animation.turn)
    .put("ink",JSONArray(animation.ink)).put("petals",animation.petals)
    .put("seconds",JSONArray(seconds)).put("mode",mode.name).put("ratios",JSONArray(ratios))
    .put("guide",guide.name).put("step",step).put("scale",scaleAll).put("id",id).put("rows",JSONArray(rows)).put("description",description)

internal fun JSONObject.rhythm(): Rhythm {
    val rounds=optJSONArray("hof")
    val hof=if(rounds==null || rounds.length()!=getInt("cycles") || rounds.length()>12) emptyList()
        else List(rounds.length()) { i ->
            with(rounds.getJSONObject(i)) {
                HofRound(getInt("breaths"),getDouble("in"),getDouble("out"),getInt("retention"),
                    getBoolean("open"),getDouble("recoveryIn"),getInt("recoveryHold"),getDouble("recoveryOut"),getInt("rest"))
            }
        }
    val r = getJSONArray("rows")
    val ink=optJSONArray("ink")
    val motif=Motif.entries.find { it.name==optString("motif") } ?: motifFor(getInt("art"))
    val style=AnimationStyle(motif,optInt("palette",0).coerceIn(0,4),optInt("turn",1).coerceIn(-1,1),
        List((ink?.length() ?: 0).coerceAtMost(192)) { ink!!.optInt(it).coerceIn(0,1000) },optInt("petals",8).coerceIn(3,16))
    return Rhythm(getString("name"),getInt("art"),getInt("cycles"),
        List(4){getJSONArray("seconds").getDouble(it)},optString("description"),Mode.valueOf(getString("mode")),
        List(4){getJSONArray("ratios").getDouble(it)},getDouble("step"),getBoolean("scale"),getString("id"),List(r.length()){r.getInt(it)},Guide.valueOf(optString("guide","SIMPLE")),style,hof)
}

data class Entry(val date:Long, val practice:Rhythm, val time:Long, val mood:String = "") {
    fun json() = JSONObject().put("date",date).put("practice",practice.encode()).put("time",time).put("mood",mood)
}

data class Bookmark(val practice:Rhythm,val round:Int,val spent:Long)

enum class Page { HOME, CATALOG, EDITOR, JOURNEY, JOURNAL, SETTINGS, DETAILS, SESSION, FINISH }

class Store(app:Application): AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("wind",Context.MODE_PRIVATE)
    val tips = TipBook(prefs.getStringSet("seenTips",emptySet()).orEmpty(),prefs.getBoolean("tipsEnabled",true)) { seen,on ->
        prefs.edit().putStringSet("seenTips",seen).putBoolean("tipsEnabled",on).apply()
    }
    private fun <T> read(key:String, decode:(JSONObject)->T):List<T> {
        val array = JSONArray(prefs.getString(key,"[]"))
        return List(array.length()){ decode(array.getJSONObject(it)) }
    }
    var saved by mutableStateOf(read("saved"){ it.rhythm() })
    var history by mutableStateOf(read("history"){ Entry(it.getLong("date"),it.getJSONObject("practice").rhythm(),it.getLong("time"),it.getString("mood")) })
    var hearts by mutableStateOf(prefs.getStringSet("hearts",emptySet()).orEmpty())
    var sounds by mutableStateOf(prefs.getBoolean("sound",true))
    var haptic by mutableStateOf(prefs.getBoolean("vibrate",false))
    var bpm by mutableIntStateOf(prefs.getInt("bpm",60))
    var previousTempo by mutableIntStateOf(prefs.getInt("previousTempo",60))
    var scene by mutableIntStateOf(prefs.getInt("scene",-1))
    var woodblock by mutableStateOf(prefs.getBoolean("woodblock",true))
    var motion by mutableStateOf(prefs.getBoolean("motion",false))
    var visuals by mutableStateOf(prefs.getString("visuals",null) ?: if(prefs.getBoolean("lotus",true)) "auto" else "ring")
    var intention by mutableStateOf(prefs.getString("intention",null)?.let(Intention::valueOf))
    var garden by mutableStateOf(List(2){prefs.getInt("spot$it",if(it==0) 0 else -1)})
    var spot by mutableIntStateOf(0)
    var gardenTab by mutableStateOf(true)
    var bookmark by mutableStateOf(prefs.getString("bookmark",null)?.let {
        val b=JSONObject(it)
        Bookmark(b.getJSONObject("practice").rhythm(),b.getInt("round"),b.getLong("spent"))
    })
    var startIndex=0
    var resumeRequested=false
    var templatePicker by mutableStateOf(false)
    var sourceName by mutableStateOf("")
    var page by mutableStateOf(Page.HOME)
    var origin by mutableStateOf(Page.HOME)
    var selected by mutableStateOf(lake)
    var draft by mutableStateOf(lake)
    private var original by mutableStateOf(lake)
    var draftMix by mutableStateOf(Mix())
    private var originalMix by mutableStateOf(Mix())
    val modified get() = draft!=original || draftMix!=originalMix
    private val mixes=mutableStateMapOf<String,Mix>()
    fun mix(r:Rhythm):Mix = mixes[r.key()] ?: Mix.read(prefs.getString("mix."+r.key(),null))
    fun setMix(r:Rhythm,value:Mix) {
        mixes[r.key()]=value
        prefs.edit().putString("mix."+r.key(),value.encode()).apply()
    }
    var festivals by mutableStateOf(prefs.getStringSet("festivals",emptySet()).orEmpty())
    fun markFestival(season:Season) {
        festivals=festivals+season.name
        prefs.edit().putStringSet("festivals",festivals).apply()
    }
    fun markMood(entry:Entry,mood:String) {
        val index=history.indexOf(entry)
        if(index<0) return
        history=history.toMutableList().apply { set(index,entry.copy(mood=mood)) }
        saveLog()
    }
    var confirmDiscard by mutableStateOf(false)
    var search by mutableStateOf(false)
    var beforeEdit by mutableStateOf(Page.HOME)
    var warning by mutableStateOf(false)
    var elapsed = 0L
    var paused by mutableStateOf(false)
    var filter by mutableStateOf("Все")
    var query by mutableStateOf("")
    fun persist() {
        prefs.edit().putString("intention",intention?.name)
            .putInt("spot0",garden[0]).putInt("spot1",garden[1]).putBoolean("sound",sounds).putBoolean("vibrate",haptic).putInt("bpm",bpm).putInt("previousTempo",previousTempo)
            .putInt("scene",scene).putBoolean("motion",motion).putString("visuals",visuals)
            .putBoolean("woodblock",woodblock).putStringSet("hearts",hearts).apply()
    }
    fun open(r:Rhythm) {
        resumeRequested=false
        origin = page
        selected = r
        page = Page.DETAILS
    }
    fun catalog(tag:String="Все") {
        search=false
        query=""
        filter=tag
        page=Page.CATALOG
    }
    fun toggleHeart(r:Rhythm) {
        hearts=if(r.key() in hearts) hearts-r.key() else hearts+r.key()
        persist()
    }
    fun removeSelected() {
        val r=selected
        if(r.id.isBlank() || r !in saved) return
        saved=saved-r
        mixes.remove(r.key())
        prefs.edit().remove("mix."+r.key()).apply()
        hearts=hearts-r.key()
        persist()
        persistSaved()
        if(bookmark?.practice?.id==r.id) forgetBookmark()
        back()
    }
    fun edit(r:Rhythm?=null,asCopy:Boolean=false) {
        if(page!=Page.EDITOR) beforeEdit=page
        sourceName=if(asCopy) r?.name.orEmpty() else ""
        draft=when {
            r==null -> Rhythm("Мой ритм",freeCover(saved,null),6,listOf(4.0,0.0,4.0,0.0))
            asCopy -> r.customCopy().copy(art=freeCover(saved,r.art))
            else -> r
        }
        if(draft.id.isEmpty()) {
            val base=draft.name
            var n=2
            while(saved.any {it.name==draft.name}) {
                draft=draft.copy(name=base.take(32)+" "+n++)
            }
        }
        original=draft
        draftMix=r?.let { mix(it) } ?: Mix()
        originalMix=draftMix
        confirmDiscard=false
        templatePicker=false
        page = Page.EDITOR
    }
    private fun persistSaved() {
        prefs.edit().putString("saved",JSONArray(saved.map { it.encode() }).toString()).apply()
    }
    fun save() {
        if(draft.problem()!=null) return
        confirmDiscard=false
        val r = draft.copy(id=draft.id.ifEmpty { UUID.randomUUID().toString() },name=draft.name.trim())
        saved = listOf(r)+saved.filterNot { it.id==r.id }
        setMix(r,draftMix)
        persistSaved()
        search=false
        selected = r
        origin=Page.CATALOG
        filter="Мои"
        query=""
        page=Page.DETAILS
    }
    fun checkpoint(round:Int,spent:Long) {
        if(selected.mode!=Mode.BREATH) return
        bookmark=Bookmark(selected,round,spent)
        prefs.edit().putString("bookmark",JSONObject().put("practice",selected.encode())
            .put("round",round).put("spent",spent).toString()).apply()
    }
    fun forgetBookmark() {
        bookmark=null
        prefs.edit().remove("bookmark").apply()
    }
    fun begin(r:Rhythm,resume:Bookmark?=null) {
        resumeRequested=false
        selected=r
        warning=false
        startIndex=r.resumeIndex(resume?.round ?: 0)
        elapsed=resume?.spent ?: 0L
        paused=false
        page=Page.SESSION
    }
    fun finish() {
        if(bookmark?.practice==selected) forgetBookmark()
        history=listOf(Entry(System.currentTimeMillis(),selected,elapsed))+history
        saveLog()
        page=Page.FINISH
    }
    fun saveLog() {
        prefs.edit().putString("history",JSONArray(history.map { it.json() }).toString()).apply()
    }
    fun back() {
        if(page==Page.EDITOR && modified) {
            confirmDiscard=true
            return
        }
        if(page==Page.CATALOG && search) {
            search=false
            query=""
            return
        }
        resumeRequested=false
        templatePicker=false
        warning=false
        page = when(page) {
            Page.DETAILS -> origin
            Page.EDITOR -> beforeEdit
            Page.SESSION -> Page.DETAILS
            else -> Page.HOME
        }
    }
}
