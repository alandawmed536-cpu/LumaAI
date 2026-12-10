package com.example.model

enum class WeaponId(
    val displayName: String,
    val tag: String,
    val isMelee: Boolean,
    val damage: Int,
    val fireRate: Float,
    val magSize: Int,
    val reloadSec: Float,
    val range: Float,
    val bulletSpeed: Float,
    val pellets: Int,
    val spread: Float,
    val price: Int
) {
    FISTS("Fists", "Melee", true, 28, 0.42f, 0, 0f, 2.5f, 0f, 1, 0f, 0),
    BAT("Bat", "Heavy Melee", true, 55, 0.48f, 0, 0f, 3.0f, 0f, 1, 0f, 45),
    PISTOL("Pistol", "9mm · 15", false, 34, 0.25f, 15, 1.05f, 60f, 62f, 1, 0.015f, 100),
    DEAGLE("Deagle", ".50 · 7", false, 64, 0.36f, 7, 1.25f, 68f, 74f, 1, 0.01f, 180),
    SMG("SMG", "MP5 · 32", false, 22, 0.09f, 32, 1.25f, 54f, 64f, 1, 0.036f, 220),
    SHOTGUN("Shotgun", "12G · 8", false, 24, 0.68f, 8, 1.5f, 34f, 58f, 5, 0.09f, 260),
    M16A1("M16A1", "5.56 · 30", false, 40, 0.12f, 30, 1.4f, 80f, 76f, 1, 0.018f, 300),
    AK47("AK-47", "7.62 · 30", false, 44, 0.13f, 30, 1.45f, 82f, 74f, 1, 0.022f, 250),
    ARX160("ARX-160", "Tac · 35", false, 46, 0.10f, 35, 1.35f, 86f, 80f, 1, 0.013f, 380),
    SNIPER("Sniper", ".338 · 5", false, 135, 0.92f, 5, 1.85f, 145f, 120f, 1, 0.002f, 450)
}

data class VehicleSpec(
    val type: String,
    val name: String,
    val maxSpeed: Float,
    val colorHex: Int,
    val isMotorcycle: Boolean = false,
    val isCrane: Boolean = false,
    val defaultX: Float = 0f,
    val defaultZ: Float = 0f,
    val defaultYaw: Float = 0f
)

val VEHICLE_CATALOG = listOf(
    VehicleSpec("bmw", "BMW 3-Series", 31f, 0x2563EB, defaultX = -1192f, defaultZ = -6f, defaultYaw = 1.57f),
    VehicleSpec("alfa", "Alfa Romeo GTAM", 39f, 0xB91C1C, defaultX = 456f, defaultZ = 28f, defaultYaw = 0f),
    VehicleSpec("car_taxi", "Crown Vic Taxi", 33.5f, 0xFACC15, defaultX = -13.5f, defaultZ = 42f, defaultYaw = 0f),
    VehicleSpec("car_grua", "Utility Crane Truck", 23.5f, 0xEAB308, isCrane = true, defaultX = 13.5f, defaultZ = 16f, defaultYaw = 3.14f),
    VehicleSpec("moto_street", "Street Motorcycle", 40.5f, 0xEF4444, isMotorcycle = true, defaultX = -13.5f, defaultZ = -36f, defaultYaw = 0f),
    VehicleSpec("moto_ducati", "Ducati Super Sports", 46.5f, 0xDC2626, isMotorcycle = true, defaultX = 13.5f, defaultZ = 36f, defaultYaw = 3.14f),
    VehicleSpec("moto_szh2i2", "SZH2i2 Superbike", 47.5f, 0x0EA5E9, isMotorcycle = true, defaultX = -13.5f, defaultZ = 62f, defaultYaw = 0f),
    VehicleSpec("car_mclaren_f1", "McLaren F1 1993", 48f, 0xF97316, defaultX = -13.5f, defaultZ = 128f, defaultYaw = 0f),
    VehicleSpec("car_countach", "Lamborghini Countach", 47f, 0xF8FAFC, defaultX = -25f, defaultZ = 146f, defaultYaw = 1.57f),
    VehicleSpec("car_challenger", "Dodge Challenger Hellcat", 47.5f, 0xDC2626, defaultX = -13.5f, defaultZ = -16f, defaultYaw = 0f),
    VehicleSpec("car_nio_ep9", "NIO EP9 Hypercar", 46.5f, 0x2563EB, defaultX = 13.5f, defaultZ = 124f, defaultYaw = 3.14f),
    VehicleSpec("car_bugatti", "Bugatti Atlantic", 46f, 0x1E3A8A, defaultX = 13.5f, defaultZ = 68f, defaultYaw = 3.14f),
    VehicleSpec("car_inferno", "Inferno Exotic", 45f, 0xEA580C, defaultX = -13.5f, defaultZ = -64f, defaultYaw = 0f),
    VehicleSpec("car_v12_goblin", "V12 Goblin", 44f, 0x16A34A, defaultX = 13.5f, defaultZ = -84f, defaultYaw = 3.14f),
    VehicleSpec("car_caspita", "Jiotto Caspita F1", 42f, 0xFACC15, defaultX = -13.5f, defaultZ = 74f, defaultYaw = 0f),
    VehicleSpec("car_classic", "Classic Sedan", 31f, 0xDC2626, defaultX = -28f, defaultZ = 16f, defaultYaw = 1.57f),
    VehicleSpec("car_toon", "Retro Cruiser", 29.5f, 0xEC4899, defaultX = 28f, defaultZ = -14f, defaultYaw = -1.57f),
    VehicleSpec("car_nfx", "NFX Coupe", 38f, 0x0EA5E9, defaultX = -68f, defaultZ = 14f, defaultYaw = 1.57f),
    VehicleSpec("car_suv", "City SUV", 30f, 0x334155, defaultX = 68f, defaultZ = 14f, defaultYaw = -1.57f)
)

enum class MissionType {
    STORY_MOIRA,
    STORY_YENNEFER,
    STORY_TARGETS,
    STORY_M4,
    STORY_M5,
    STORY_CATALINA,
    STORY_ROBOTS,
    STORY_SWAT,
    STORY_FINAL4V4,
    REACH,
    TAXI_RUN,
    CRANE_JOB,
    MOTO_RUN,
    SURVIVE_WANTED,
    KILL_SQUAD,
    DIVE_SALVAGE
}

data class StoryMission(
    val id: Int,
    val act: String,
    val type: MissionType,
    val title: String,
    val objective: String,
    val rewardText: String,
    val rewardMoney: Int,
    val targetX: Float,
    val targetZ: Float,
    val count: Int = 0,
    val durationSec: Float = 0f,
    val stars: Int = 0,
    val role: String = "mafia",
    val unlockWeapon: WeaponId? = null
)

data class PhoneContact(
    val id: String,
    val name: String,
    val role: String,
    val badge: String,
    val colorHex: Long
)

data class PhoneMessage(
    val from: String,
    val time: String,
    val text: String
)

data class RadioStation(
    val id: Int,
    val name: String,
    val genre: String,
    val notesHz: FloatArray,
    val bpmMs: Long
)

enum class GraphicsQuality(val label: String) {
    LOW("LOW"),
    MEDIUM("MEDIUM"),
    HIGH("HIGH")
}

data class GameSettings(
    val quality: GraphicsQuality = GraphicsQuality.MEDIUM,
    val fpsCap: Int = 60,
    val soundEnabled: Boolean = true,
    val rainEnabled: Boolean = true,
    val shadowsEnabled: Boolean = true
)

enum class ScreenPhase {
    LOGO_INTRO,
    MAIN_MENU,
    LOADING,
    PLAYING
}

enum class PhoneApp {
    HOME,
    INCOMING,
    CONTACTS,
    MESSAGES,
    GARAGE,
    CAMERA,
    MUSIC
}

data class IncomingCall(
    val callerId: String,
    val callerName: String,
    val callerRole: String,
    val lines: List<DialogueLine>,
    val onAnswerAction: String = ""
)

data class DialogueLine(
    val speaker: String,
    val gesture: String,
    val text: String
)

enum class InteriorType(val displayName: String, val doorX: Float, val doorZ: Float, val accentHex: Int) {
    HOME("Dom's Safe House", -34f, 40f, 0x38BDF8),
    CLOTHES("Yennefer's Boutique", 38f, -42f, 0xA855F7),
    GUN_SHOP("Ammu-Luma Gun Shop", -78f, 38f, 0x4ADE80),
    FOOD_SHOP("Burger & Grill", 88f, 38f, 0xF97316),
    GYM("Power Street Gym", -120f, -46f, 0xEAB308),
    MANSION("Gold King Mansion", 40f, -92f, 0xFACC15),
    POLICE_STATION("Luma Police Dept", -50f, 110f, 0x2563EB)
}

data class MinimapBlip(
    val x: Float,
    val z: Float,
    val colorHex: Long,
    val radius: Float = 3.5f
)

data class HudSnapshot(
    val phase: ScreenPhase = ScreenPhase.LOGO_INTRO,
    val logoProgress: Float = 0f,
    val logoTypedTitle: String = "",
    val logoShowSub: Boolean = false,
    val loadingProgress: Float = 0f,
    val loadingStage: String = "Initializing Engine...",
    val loadingTip: String = "",
    val hasSavedStory: Boolean = false,
    val freeRoamMode: Boolean = false,
    val settingsOpen: Boolean = false,
    val settings: GameSettings = GameSettings(),
    val money: Int = 638,
    val health: Int = 100,
    val maxHealth: Int = 100,
    val equippedWeapon: WeaponId = WeaponId.FISTS,
    val magAmmo: Int = 0,
    val reserveAmmo: Int = 0,
    val ownedWeapons: Set<WeaponId> = setOf(WeaponId.FISTS, WeaponId.BAT),
    val weaponAmmoMap: Map<WeaponId, Int> = emptyMap(),
    val actionStatus: String = "Ready",
    val inCar: Boolean = false,
    val activeCarName: String = "",
    val carSpeedKmh: Int = 0,
    val isSwimming: Boolean = false,
    val isDiving: Boolean = false,
    val isSubmerged: Boolean = false,
    val oxygenPct: Float = 1f,
    val depthLabel: String = "SURFACE",
    val wantedStars: Int = 0,
    val wantedLabel: String = "NO WANTED",
    val isCheckpointNearby: Boolean = false,
    val gameHour: Float = 16.65f,
    val dayCount: Int = 1,
    val weather: String = "sunny",
    val streetName: String = "Luma Village Road",
    val districtName: String = "Luma Village · West 1000km",
    val playerX: Float = -1200f,
    val playerZ: Float = 0f,
    val playerYaw: Float = 1.57f,
    val fps: Int = 60,
    val ramLabel: String = "RAM: 0.4GB / 8GB",
    val currentMissionIndex: Int = 0,
    val missionsDone: Set<Int> = emptySet(),
    val missionHudText: String = "Mission 1/84: Village to City",
    val missionTargetX: Float? = -28f,
    val missionTargetZ: Float? = 36f,
    val waypointX: Float? = null,
    val waypointZ: Float? = null,
    val gpsRoutePoints: List<Pair<Float, Float>> = emptyList(),
    val minimapBlips: List<MinimapBlip> = emptyList(),
    val interactPrompt: String? = null,
    val toastMessage: String? = null,
    val missionBannerVisible: Boolean = false,
    val missionBannerTag: String = "",
    val missionBannerTitle: String = "",
    val missionBannerSub: String = "",
    val missionBannerPassed: Boolean = false,
    val fadeCaption: String? = null,
    val fadeVisible: Boolean = false,
    val dialogueActive: Boolean = false,
    val dialogueSpeaker: String = "",
    val dialogueText: String = "",
    val dialoguePortraitColor: Long = 0xFFFACC15,
    val weaponWheelOpen: Boolean = false,
    val mapOpen: Boolean = false,
    val phoneOpen: Boolean = false,
    val phoneApp: PhoneApp = PhoneApp.HOME,
    val phoneMessages: List<PhoneMessage> = emptyList(),
    val phoneUnreadCount: Int = 1,
    val incomingCall: IncomingCall? = null,
    val radioIndex: Int = -1,
    val radioStationName: String = "OFF",
    val titleRank: String = "Village Rookie",
    val mafiaRespect: Int = 0,
    val galleryPaths: List<String> = emptyList(),
    val insideHouse: InteriorType? = null,
    val ownedProperties: Set<InteriorType> = emptySet(),
    val prisonSecondsLeft: Int = 0,
    val isAiming: Boolean = false,
    val isCrouching: Boolean = false,
    val isSprinting: Boolean = false,
    val contrabandCount: Int = 0,
    val gymLevel: Int = 0
)
