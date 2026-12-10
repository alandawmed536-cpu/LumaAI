package com.example.engine

import com.example.model.InteriorType
import com.example.model.WeaponId

data class CarEntity(
    val id: Int,
    val type: String,
    val name: String,
    var x: Float,
    var y: Float,
    var z: Float,
    var yaw: Float,
    var speed: Float = 0f,
    val maxSpeed: Float,
    var colorHex: Int,
    val isMotorcycle: Boolean = false,
    val isCrane: Boolean = false,
    val isTraffic: Boolean = false,
    var trafficAxis: String = "z",
    var trafficDir: Float = 1f,
    var trafficSpeed: Float = 11f,
    var wheelSpin: Float = 0f,
    var steerAngle: Float = 0f,
    var trunkContraband: Boolean = false,
    var isCatalinaEscapeCar: Boolean = false
)

enum class NpcRole {
    STORY,
    CIVILIAN,
    POLICE,
    SWAT,
    MAFIA,
    ROBOT,
    TARGET
}

data class NpcEntity(
    val id: Int,
    val role: NpcRole,
    val storyId: String = "",
    val name: String = "",
    var x: Float,
    var y: Float,
    var z: Float,
    var yaw: Float = 0f,
    var hp: Int = 100,
    var maxHp: Int = 100,
    var shirtHex: Int,
    var pantsHex: Int = 0x1E293B,
    var dead: Boolean = false,
    var respawnTimer: Float = 0f,
    var walkPhase: Float = 0f,
    var patrolDir: Float = 1f,
    val spawnX: Float = x,
    val spawnZ: Float = z,
    var shootCooldown: Float = 1.2f,
    var isMissionHostile: Boolean = false,
    var isBoss: Boolean = false,
    var active: Boolean = true
)

data class BulletEntity(
    var x: Float,
    var y: Float,
    var z: Float,
    val vx: Float,
    val vy: Float,
    val vz: Float,
    val fromPlayer: Boolean,
    val damage: Int,
    var life: Float = 1.8f
)

data class ExplosionFx(
    val x: Float,
    val y: Float,
    val z: Float,
    var age: Float = 0f,
    val duration: Float = 0.65f,
    val maxRadius: Float = 4.2f
)

data class InteriorHotspot(
    val id: String,
    val label: String,
    val x: Float,
    val z: Float
)

class SimInputState {
    @Volatile var joyX: Float = 0f
    @Volatile var joyY: Float = 0f
    @Volatile var sprintHeld: Boolean = false
    @Volatile var crouchHeld: Boolean = false
    @Volatile var aimHeld: Boolean = false
    @Volatile var shootHeld: Boolean = false
    @Volatile var swimUpHeld: Boolean = false
    @Volatile var diveDownHeld: Boolean = false
    @Volatile var cameraYawOffset: Float = 0f
    @Volatile var cameraPitchOffset: Float = 0f

    @Volatile var jumpQueued: Boolean = false
    @Volatile var punchQueued: Boolean = false
    @Volatile var carToggleQueued: Boolean = false
    @Volatile var interactQueued: Boolean = false
    @Volatile var reloadQueued: Boolean = false
    @Volatile var hornQueued: Boolean = false
    @Volatile var handsUpQueued: Boolean = false
    @Volatile var bribeQueued: Boolean = false
}

val SHIRT_OUTFIT_COLORS = intArrayOf(0xF8FAFC, 0x2563EB, 0xDC2626, 0x16A34A, 0x9333EA, 0xFACC15, 0x0F172A)
val PANTS_OUTFIT_COLORS = intArrayOf(0x1E293B, 0x0F172A, 0x334155, 0x1D4ED8, 0x713F12)
val SHOE_OUTFIT_COLORS = intArrayOf(0xF8FAFC, 0x111827, 0xDC2626, 0xFACC15)
val HAIR_OUTFIT_COLORS = intArrayOf(0x111827, 0x451A03, 0xFACC15, 0x94A3B8, 0xDC2626)

data class PlayerRuntimeState(
    var x: Float = WorldConstants.VILLAGE_CENTER_X,
    var y: Float = 0f,
    var z: Float = 0f,
    var yaw: Float = 1.5708f,
    var velY: Float = 0f,
    var isGrounded: Boolean = true,
    var walkPhase: Float = 0f,
    var money: Int = 638,
    var health: Int = 100,
    var maxHealth: Int = 100,
    var equippedWeapon: WeaponId = WeaponId.FISTS,
    val ownedWeapons: MutableSet<WeaponId> = mutableSetOf(WeaponId.FISTS, WeaponId.BAT),
    val magAmmo: MutableMap<WeaponId, Int> = mutableMapOf(
        WeaponId.PISTOL to 15,
        WeaponId.DEAGLE to 7,
        WeaponId.SMG to 32,
        WeaponId.SHOTGUN to 8,
        WeaponId.M16A1 to 30,
        WeaponId.AK47 to 30,
        WeaponId.ARX160 to 35,
        WeaponId.SNIPER to 5
    ),
    var reserveAmmo: Int = 0,
    var shootCooldown: Float = 0f,
    var reloadTimer: Float = 0f,
    var punchAnimTimer: Float = 0f,
    var inCar: CarEntity? = null,
    var isSwimming: Boolean = false,
    var isDiving: Boolean = false,
    var diveDepth: Float = 0f,
    var oxygen: Float = 100f,
    var drownAcc: Float = 0f,
    var insideHouse: InteriorType? = null,
    var entryReturnX: Float = 0f,
    var entryReturnZ: Float = 0f,
    var clothesColorIndex: Int = 0,
    var pantsColorIndex: Int = 0,
    var shoeColorIndex: Int = 0,
    var hairStyleIndex: Int = 0,
    var tattooIndex: Int = 0,
    var gymLevel: Int = 0,
    val ownedProperties: MutableSet<InteriorType> = mutableSetOf(),
    var mansionUnlocked: Boolean = false,
    var contrabandCount: Int = 0,
    var prisonRemainingSec: Float = 0f
)
