package com.example.data

import android.content.Context
import android.graphics.Bitmap
import com.example.model.GameSettings
import com.example.model.GraphicsQuality
import com.example.model.InteriorType
import com.example.model.PhoneMessage
import com.example.model.WeaponId
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

data class SavedProgress(
    val money: Int = 638,
    val health: Int = 100,
    val maxHealth: Int = 100,
    val ownedWeapons: Set<WeaponId> = setOf(WeaponId.FISTS, WeaponId.BAT),
    val magAmmo: Map<WeaponId, Int> = emptyMap(),
    val equippedWeapon: WeaponId = WeaponId.FISTS,
    val ammo: Int = 0,
    val contrabandCount: Int = 0,
    val clothesColorIndex: Int = 0,
    val pantsColorIndex: Int = 0,
    val shoeColorIndex: Int = 0,
    val hairStyleIndex: Int = 0,
    val tattooIndex: Int = 0,
    val gymLevel: Int = 0,
    val ownedProperties: Set<InteriorType> = emptySet(),
    val mansionUnlocked: Boolean = false,
    val currentMissionIndex: Int = 0,
    val missionsDone: Set<Int> = emptySet(),
    val titleRank: String = "Village Rookie",
    val mafiaRespect: Int = 0,
    val messages: List<PhoneMessage> = defaultMessages(),
    val gameHour: Float = 16.65f,
    val dayCount: Int = 1,
    val weather: String = "sunny",
    val galleryPaths: List<String> = emptyList()
)

fun defaultMessages(): List<PhoneMessage> = listOf(
    PhoneMessage("Moira", "08:15", "Dom! Drive 1000km East from Luma Village to Downtown (-28, 36). I'll meet you there!"),
    PhoneMessage("Yennefer", "08:20", "Fresh jackets & city intel ready at Yennefer's Clothes Shop (38, -42).")
)

class GameRepository(context: Context) {
    private val prefs = context.getSharedPreferences("luma8_save_prefs", Context.MODE_PRIVATE)
    private val galleryDir = File(context.filesDir, "phone_gallery").apply { mkdirs() }

    fun hasSavedStory(): Boolean = prefs.contains("story_save_json")

    fun loadSettings(): GameSettings {
        val qStr = prefs.getString("gfx_quality", GraphicsQuality.MEDIUM.name) ?: GraphicsQuality.MEDIUM.name
        val quality = runCatching { GraphicsQuality.valueOf(qStr) }.getOrDefault(GraphicsQuality.MEDIUM)
        val fps = prefs.getInt("fps_cap", 60).takeIf { it in listOf(30, 45, 60, 120) } ?: 60
        return GameSettings(
            quality = quality,
            fpsCap = fps,
            soundEnabled = prefs.getBoolean("sound_on", true),
            rainEnabled = prefs.getBoolean("rain_on", quality != GraphicsQuality.LOW),
            shadowsEnabled = prefs.getBoolean("shadows_on", quality != GraphicsQuality.LOW)
        )
    }

    fun saveSettings(settings: GameSettings) {
        prefs.edit()
            .putString("gfx_quality", settings.quality.name)
            .putInt("fps_cap", settings.fpsCap)
            .putBoolean("sound_on", settings.soundEnabled)
            .putBoolean("rain_on", settings.rainEnabled)
            .putBoolean("shadows_on", settings.shadowsEnabled)
            .apply()
    }

    fun saveProgress(progress: SavedProgress) {
        val json = JSONObject().apply {
            put("money", progress.money)
            put("health", progress.health)
            put("maxHealth", progress.maxHealth)
            put("equippedWeapon", progress.equippedWeapon.name)
            put("ammo", progress.ammo)
            put("contrabandCount", progress.contrabandCount)
            put("clothesColorIndex", progress.clothesColorIndex)
            put("pantsColorIndex", progress.pantsColorIndex)
            put("shoeColorIndex", progress.shoeColorIndex)
            put("hairStyleIndex", progress.hairStyleIndex)
            put("tattooIndex", progress.tattooIndex)
            put("gymLevel", progress.gymLevel)
            put("mansionUnlocked", progress.mansionUnlocked)
            put("currentMissionIndex", progress.currentMissionIndex)
            put("titleRank", progress.titleRank)
            put("mafiaRespect", progress.mafiaRespect)
            put("gameHour", progress.gameHour.toDouble())
            put("dayCount", progress.dayCount)
            put("weather", progress.weather)

            put("ownedWeapons", JSONArray(progress.ownedWeapons.map { it.name }))
            val magObj = JSONObject()
            progress.magAmmo.forEach { (k, v) -> magObj.put(k.name, v) }
            put("magAmmo", magObj)
            put("ownedProperties", JSONArray(progress.ownedProperties.map { it.name }))
            put("missionsDone", JSONArray(progress.missionsDone.toList()))
            put("galleryPaths", JSONArray(progress.galleryPaths))

            val msgsArr = JSONArray()
            progress.messages.take(16).forEach { m ->
                msgsArr.put(JSONObject().apply {
                    put("from", m.from)
                    put("time", m.time)
                    put("text", m.text)
                })
            }
            put("messages", msgsArr)
        }
        prefs.edit().putString("story_save_json", json.toString()).apply()
    }

    fun loadProgress(): SavedProgress {
        val raw = prefs.getString("story_save_json", null) ?: return SavedProgress()
        return runCatching {
            val j = JSONObject(raw)
            val ownedW = mutableSetOf(WeaponId.FISTS, WeaponId.BAT)
            j.optJSONArray("ownedWeapons")?.let { arr ->
                for (i in 0 until arr.length()) {
                    runCatching { WeaponId.valueOf(arr.getString(i)) }.getOrNull()?.let { ownedW.add(it) }
                }
            }
            val magMap = mutableMapOf<WeaponId, Int>()
            j.optJSONObject("magAmmo")?.let { obj ->
                obj.keys().forEach { k ->
                    runCatching { WeaponId.valueOf(k) }.getOrNull()?.let { w ->
                        magMap[w] = obj.optInt(k, w.magSize)
                    }
                }
            }
            val props = mutableSetOf<InteriorType>()
            j.optJSONArray("ownedProperties")?.let { arr ->
                for (i in 0 until arr.length()) {
                    runCatching { InteriorType.valueOf(arr.getString(i)) }.getOrNull()?.let { props.add(it) }
                }
            }
            val done = mutableSetOf<Int>()
            j.optJSONArray("missionsDone")?.let { arr ->
                for (i in 0 until arr.length()) done.add(arr.optInt(i))
            }
            val gallery = mutableListOf<String>()
            j.optJSONArray("galleryPaths")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val p = arr.optString(i)
                    if (p.isNotEmpty() && File(p).exists()) gallery.add(p)
                }
            }
            val msgs = mutableListOf<PhoneMessage>()
            j.optJSONArray("messages")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val m = arr.getJSONObject(i)
                    msgs.add(PhoneMessage(m.optString("from"), m.optString("time"), m.optString("text")))
                }
            }
            val eq = runCatching { WeaponId.valueOf(j.optString("equippedWeapon", "FISTS")) }.getOrDefault(WeaponId.FISTS)
            SavedProgress(
                money = j.optInt("money", 638),
                health = j.optInt("health", 100).coerceIn(20, 150),
                maxHealth = j.optInt("maxHealth", 100).coerceIn(100, 150),
                ownedWeapons = ownedW,
                magAmmo = magMap,
                equippedWeapon = eq,
                ammo = j.optInt("ammo", 0),
                contrabandCount = j.optInt("contrabandCount", 0),
                clothesColorIndex = j.optInt("clothesColorIndex", 0),
                pantsColorIndex = j.optInt("pantsColorIndex", 0),
                shoeColorIndex = j.optInt("shoeColorIndex", 0),
                hairStyleIndex = j.optInt("hairStyleIndex", 0),
                tattooIndex = j.optInt("tattooIndex", 0),
                gymLevel = j.optInt("gymLevel", 0),
                ownedProperties = props,
                mansionUnlocked = j.optBoolean("mansionUnlocked", false),
                currentMissionIndex = j.optInt("currentMissionIndex", 0).coerceIn(0, 84),
                missionsDone = done,
                titleRank = j.optString("titleRank", "Village Rookie"),
                mafiaRespect = j.optInt("mafiaRespect", 0),
                messages = if (msgs.isEmpty()) defaultMessages() else msgs,
                gameHour = j.optDouble("gameHour", 16.65).toFloat(),
                dayCount = j.optInt("dayCount", 1),
                weather = j.optString("weather", "sunny"),
                galleryPaths = gallery
            )
        }.getOrDefault(SavedProgress())
    }

    fun clearStoryProgress() {
        prefs.edit().remove("story_save_json").apply()
    }

    fun saveCapturedPhoto(bitmap: Bitmap): String? {
        return runCatching {
            val file = File(galleryDir, "luma_shot_${System.currentTimeMillis()}.jpg")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
            }
            file.absolutePath
        }.getOrNull()
    }
}
