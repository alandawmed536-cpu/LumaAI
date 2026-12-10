package com.example.engine

import com.example.audio.GameAudioEngine
import com.example.data.GameRepository
import com.example.data.SavedProgress
import com.example.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.*
import kotlin.random.Random

class GameSimulation(
    private val repository: GameRepository,
    private val audio: GameAudioEngine
) {
    val input = SimInputState()
    val player = PlayerRuntimeState()
    val story = StoryAndInteriorController(this, repository, audio)

    val cars = mutableListOf<CarEntity>()
    val npcs = mutableListOf<NpcEntity>()
    val bullets = mutableListOf<BulletEntity>()
    val explosions = mutableListOf<ExplosionFx>()

    var settings: GameSettings = repository.loadSettings()
    var phase: ScreenPhase = ScreenPhase.LOGO_INTRO
    var freeRoamMode: Boolean = false
    var settingsOpen: Boolean = false

    // Logo intro & staged loading state
    private var logoTimer = 0f
    private var logoBoomPlayed = false
    private var loadingProgress = 0f
    private var loadingStageText = "Initializing World Engine..."
    private var loadingStageStep = 0
    private var loadingTargetFreeRoam = false
    private var loadingForceNew = false

    // Camera state
    var camX = -1208f
    var camY = 3.2f
    var camZ = 0f
    var camYaw = -1.5708f
    var camFov = 70f
    private var camShakeTimer = 0f

    // Environment & time
    var gameHour = 16.65f
    var dayCount = 1
    var weather = "sunny"
    private var weatherTimer = 110f
    var elapsedSec = 0f

    // Wanted system
    var wantedStars = 0
    var wantedHideTimer = 0f
    private var policeSpawnTimer = 0f

    // Map waypoint & UI overlays
    var waypointX: Float? = null
    var waypointZ: Float? = null
    var mapOpen = false
    var weaponWheelOpen = false
    var radioIndex = -1
    var interactPrompt: String? = null
    var toastMessage: String? = null
    private var toastTimer = 0f
    var actionStatus = "Ready"

    // Fade transition
    var fadeVisible = false
    var fadeCaption: String? = null
    private var fadeTimer = 0f
    private var fadeAction: (() -> Unit)? = null

    // FPS telemetry
    var currentFps = 60
    private var fpsFrames = 0
    private var fpsClockMs = System.currentTimeMillis()
    private var nextEntityId = 100
    private var lastSnapshotMs = 0L

    private val pendingActions = ConcurrentLinkedQueue<() -> Unit>()
    private val _hudSnapshot = MutableStateFlow(HudSnapshot())
    val hudSnapshot: StateFlow<HudSnapshot> = _hudSnapshot.asStateFlow()

    init {
        audio.soundEnabled = settings.soundEnabled
        // Pre-populate minimal downtown vehicles for Main Menu scenic backdrop
        spawnCatalogVehiclesOnly()
        publishSnapshot(force = true)
    }

    fun enqueueAction(action: () -> Unit) {
        pendingActions.add(action)
    }

    private fun drainPendingActions(): Boolean {
        var ran = false
        while (true) {
            val act = pendingActions.poll() ?: break
            act.invoke()
            ran = true
        }
        return ran
    }

    private fun publishSnapshot(force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (force || now - lastSnapshotMs >= 33L) {
            lastSnapshotMs = now
            _hudSnapshot.value = buildHudSnapshot()
        }
    }

    private fun spawnCatalogVehiclesOnly() {
        cars.clear()
        VEHICLE_CATALOG.forEach { spec ->
            cars.add(
                CarEntity(
                    id = nextEntityId++,
                    type = spec.type,
                    name = spec.name,
                    x = spec.defaultX,
                    y = WorldMapBuilder.getGroundHeightAt(spec.defaultX, spec.defaultZ),
                    z = spec.defaultZ,
                    yaw = spec.defaultYaw,
                    maxSpeed = spec.maxSpeed,
                    colorHex = spec.colorHex,
                    isMotorcycle = spec.isMotorcycle,
                    isCrane = spec.isCrane
                )
            )
        }
    }

    private fun spawnTrafficVehicles() {
        val trafficPalette = intArrayOf(0xDC2626, 0x2563EB, 0xFACC15, 0x16A34A, 0x64748B, 0xF8FAFC, 0xEA580C)
        for (i in 0 until 14) {
            val onZ = i % 2 == 0
            val dir = if (i % 4 < 2) 1f else -1f
            val tx = if (onZ) ((i % 3) - 1) * 240f + dir * 6.5f else -360f + i * 55f
            val tz = if (onZ) -240f + i * 38f else dir * 6.5f
            cars.add(
                CarEntity(
                    id = nextEntityId++,
                    type = if (i % 3 == 0) "car_taxi" else "car_classic",
                    name = if (i % 3 == 0) "City Taxi" else "Street Sedan",
                    x = tx,
                    y = WorldMapBuilder.getGroundHeightAt(tx, tz),
                    z = tz,
                    yaw = if (onZ) (if (dir > 0) 0f else PI.toFloat()) else (if (dir > 0) (PI / 2).toFloat() else (-PI / 2).toFloat()),
                    maxSpeed = 28f,
                    colorHex = trafficPalette[i % trafficPalette.size],
                    isTraffic = true,
                    trafficAxis = if (onZ) "z" else "x",
                    trafficDir = dir,
                    trafficSpeed = 11f + (i % 4) * 1.8f
                )
            )
        }
    }

    private fun spawnWorldNpcs() {
        npcs.clear()
        story.spawnStoryNpcs()

        val pedShirts = intArrayOf(0x3B82F6, 0xEC4899, 0x22C55E, 0xF59E0B, 0xA855F7, 0xE2E8F0)
        for (i in 0 until 22) {
            val px = if (i < 4) -1220f + i * 24f else -240f + (i * 47f % 480f)
            val pz = if (i < 4) (if (i % 2 == 0) 15f else -15f) else -200f + (i * 71f % 400f)
            npcs.add(
                NpcEntity(
                    id = nextEntityId++,
                    role = NpcRole.CIVILIAN,
                    name = "Citizen",
                    x = px,
                    y = 0f,
                    z = pz,
                    yaw = (i * 0.9f),
                    hp = 60,
                    maxHp = 60,
                    shirtHex = pedShirts[i % pedShirts.size]
                )
            )
        }

        for (i in 0 until 8) {
            val mx = 1220f + (i % 4) * 58f
            val mz = -80f + (i / 4) * 160f
            npcs.add(
                NpcEntity(
                    id = nextEntityId++,
                    role = NpcRole.MAFIA,
                    name = "Mafia Enforcer",
                    x = mx,
                    y = 0f,
                    z = mz,
                    hp = 110,
                    maxHp = 110,
                    shirtHex = 0x7F1D1D,
                    pantsHex = 0x090D16
                )
            )
        }

        val policeSpots = listOf(-45f to 105f, 120f to 16f, -180f to -16f, WorldConstants.CHECKPOINT_X to 8f, WorldConstants.CHECKPOINT_X to -8f)
        policeSpots.forEach { (px, pz) ->
            npcs.add(
                NpcEntity(
                    id = nextEntityId++,
                    role = NpcRole.POLICE,
                    name = "Police Officer",
                    x = px,
                    y = WorldMapBuilder.getGroundHeightAt(px, pz),
                    z = pz,
                    hp = 120,
                    maxHp = 120,
                    shirtHex = 0x1D4ED8,
                    pantsHex = 0x0F172A
                )
            )
        }
    }

    fun allocEntityId(): Int = nextEntityId++

    fun showToast(msg: String, durationSec: Float = 2.2f) {
        toastMessage = msg
        toastTimer = durationSec
    }

    fun triggerFade(caption: String?, holdMs: Long = 350L, onMid: () -> Unit) {
        fadeVisible = true
        fadeCaption = caption
        fadeTimer = (holdMs / 1000f) + 0.35f
        fadeAction = onMid
    }

    fun updateSettings(newSettings: GameSettings) {
        settings = newSettings
        audio.soundEnabled = newSettings.soundEnabled
        repository.saveSettings(newSettings)
    }

    fun cycleWeather() {
        weather = when (weather) {
            "sunny" -> "rainy"
            "rainy" -> "cloudy"
            else -> "sunny"
        }
        weatherTimer = 110f
        showToast("Weather: ${weather.uppercase()}", 1.6f)
    }

    fun startStoryMode(forceNew: Boolean) {
        loadingTargetFreeRoam = false
        loadingForceNew = forceNew
        beginStagedLoading()
    }

    fun startFreeRoam() {
        loadingTargetFreeRoam = true
        loadingForceNew = false
        beginStagedLoading()
    }

    private fun beginStagedLoading() {
        freeRoamMode = loadingTargetFreeRoam
        phase = ScreenPhase.LOADING
        settingsOpen = false
        mapOpen = false
        weaponWheelOpen = false
        loadingProgress = 0.04f
        loadingStageStep = 0
        loadingStageText = "Streaming Luma Village, Los Santos & Neighbor City..."
    }

    private fun stepLoading(dt: Float) {
        loadingProgress = (loadingProgress + dt * 0.45f).coerceAtMost(1f)
        when {
            loadingStageStep == 0 && loadingProgress >= 0.16f -> {
                loadingStageStep = 1
                bullets.clear()
                explosions.clear()
                // Force lazy city terrain & building blocks initialization
                WorldMapBuilder.buildings
                loadingStageText = "Building ${WorldMapBuilder.buildings.size} Skyscrapers, Shops & Pacific Seabed..."
            }
            loadingStageStep == 1 && loadingProgress >= 0.38f -> {
                loadingStageStep = 2
                WorldMapBuilder.trees
                WorldMapBuilder.lamps
                loadingStageText = "Spawning 19 Vehicles & Boulevard Traffic..."
                spawnCatalogVehiclesOnly()
                spawnTrafficVehicles()
            }
            loadingStageStep == 2 && loadingProgress >= 0.62f -> {
                loadingStageStep = 3
                loadingStageText = "Loading 84 Missions, Story Characters, Police & Mafia..."
                spawnWorldNpcs()
            }
            loadingStageStep == 3 && loadingProgress >= 0.84f -> {
                loadingStageStep = 4
                loadingStageText = "Calibrating GPS Router, Radio & Controls..."
                finalizeWorldEntry()
            }
            loadingStageStep >= 4 && loadingProgress >= 1f -> {
                finishLoadingTransition()
            }
        }
    }

    private fun finalizeWorldEntry() {
        freeRoamMode = loadingTargetFreeRoam
        if (!loadingTargetFreeRoam) {
            if (loadingForceNew || !repository.hasSavedStory()) {
                if (loadingForceNew) repository.clearStoryProgress()
                applySavedProgress(SavedProgress())
                player.x = WorldConstants.VILLAGE_CENTER_X
                player.z = 0f
                player.y = 0f
                player.yaw = 1.5708f
                player.inCar = null
                gameHour = 17.35f
                weather = "sunny"
                wantedStars = 0
                story.resetMissionRuntimeFlags()
                story.syncMissionEntities()
            } else {
                val saved = repository.loadProgress()
                applySavedProgress(saved)
                val m = STORY_MISSIONS.getOrNull(story.currentMissionIndex)
                if (m != null) {
                    player.x = if (story.currentMissionIndex == 0) WorldConstants.VILLAGE_CENTER_X else (m.targetX - 18f)
                    player.z = if (story.currentMissionIndex == 0) 0f else (m.targetZ - 18f)
                }
                player.y = WorldMapBuilder.getGroundHeightAt(player.x, player.z)
                story.syncMissionEntities()
            }
            saveNow()
        } else {
            val saved = if (repository.hasSavedStory()) repository.loadProgress() else SavedProgress(
                money = 2500,
                ownedWeapons = WeaponId.entries.toSet(),
                ammo = 240,
                equippedWeapon = WeaponId.ARX160
            )
            applySavedProgress(saved)
            if (!repository.hasSavedStory()) {
                player.money = 2500
                player.ownedWeapons.addAll(WeaponId.entries)
                player.reserveAmmo = 240
                player.equippedWeapon = WeaponId.M16A1
            }
            player.x = -18f
            player.z = 12f
            player.y = 0f
            player.inCar = null
        }
        camYaw = player.yaw + PI.toFloat()
        camX = player.x + sin(camYaw) * 5.8f
        camY = player.y + 2.8f
        camZ = player.z + cos(camYaw) * 5.8f
    }

    private fun finishLoadingTransition() {
        phase = ScreenPhase.PLAYING
        if (!freeRoamMode) {
            if (loadingForceNew || (story.currentMissionIndex == 0 && story.missionsDone.isEmpty())) {
                story.showMissionBanner("STORY · LUMA V", "MISSION 1: VILLAGE TO CITY", "Get in your BMW and drive East to Moira (-28, 36)", false)
                story.triggerMoiraOpeningCall()
            } else {
                showToast("Story Resumed · Mission ${story.currentMissionIndex + 1}/84", 2.2f)
            }
        } else {
            story.showMissionBanner("FREE ROAM", "LOS SANTOS & PACIFIC OPEN WORLD", "Explore 19 vehicles, 10 weapons, shops, ocean diving & Neighbor City", false)
        }
    }

    fun openMainMenu() {
        phase = ScreenPhase.MAIN_MENU
        settingsOpen = false
        mapOpen = false
        weaponWheelOpen = false
        story.phoneOpen = false
        story.closeDialogue()
        audio.stopSpeech()
    }

    fun skipLogoIntro() {
        if (phase == ScreenPhase.LOGO_INTRO) {
            phase = ScreenPhase.MAIN_MENU
        }
    }

    fun applySavedProgress(p: SavedProgress) {
        player.money = p.money
        player.maxHealth = p.maxHealth
        player.health = p.health
        player.ownedWeapons.clear()
        player.ownedWeapons.addAll(p.ownedWeapons)
        player.ownedWeapons.add(WeaponId.FISTS)
        player.ownedWeapons.add(WeaponId.BAT)
        p.magAmmo.forEach { (k, v) -> player.magAmmo[k] = v }
        player.equippedWeapon = if (p.equippedWeapon in player.ownedWeapons) p.equippedWeapon else WeaponId.FISTS
        player.reserveAmmo = p.ammo
        player.contrabandCount = p.contrabandCount
        player.clothesColorIndex = p.clothesColorIndex
        player.pantsColorIndex = p.pantsColorIndex
        player.shoeColorIndex = p.shoeColorIndex
        player.hairStyleIndex = p.hairStyleIndex
        player.tattooIndex = p.tattooIndex
        player.gymLevel = p.gymLevel
        player.ownedProperties.clear()
        player.ownedProperties.addAll(p.ownedProperties)
        player.mansionUnlocked = p.mansionUnlocked
        player.insideHouse = null
        player.prisonRemainingSec = 0f
        story.currentMissionIndex = p.currentMissionIndex
        story.missionsDone.clear()
        story.missionsDone.addAll(p.missionsDone)
        story.titleRank = p.titleRank
        story.mafiaRespect = p.mafiaRespect
        story.messages.clear()
        story.messages.addAll(p.messages)
        story.galleryPaths.clear()
        story.galleryPaths.addAll(p.galleryPaths)
        gameHour = p.gameHour
        dayCount = p.dayCount
        weather = p.weather
    }

    fun saveNow() {
        if (freeRoamMode && !repository.hasSavedStory()) return
        repository.saveProgress(
            SavedProgress(
                money = player.money,
                health = player.health,
                maxHealth = player.maxHealth,
                ownedWeapons = player.ownedWeapons.toSet(),
                magAmmo = player.magAmmo.toMap(),
                equippedWeapon = player.equippedWeapon,
                ammo = player.reserveAmmo,
                contrabandCount = player.contrabandCount,
                clothesColorIndex = player.clothesColorIndex,
                pantsColorIndex = player.pantsColorIndex,
                shoeColorIndex = player.shoeColorIndex,
                hairStyleIndex = player.hairStyleIndex,
                tattooIndex = player.tattooIndex,
                gymLevel = player.gymLevel,
                ownedProperties = player.ownedProperties.toSet(),
                mansionUnlocked = player.mansionUnlocked,
                currentMissionIndex = story.currentMissionIndex,
                missionsDone = story.missionsDone.toSet(),
                titleRank = story.titleRank,
                mafiaRespect = story.mafiaRespect,
                messages = story.messages.toList(),
                gameHour = gameHour,
                dayCount = dayCount,
                weather = weather,
                galleryPaths = story.galleryPaths.toList()
            )
        )
    }

    fun step(dtRaw: Float) {
        val actionsRan = drainPendingActions()
        val dt = dtRaw.coerceIn(0.001f, 0.05f)
        elapsedSec += dt
        updateFpsCounter()

        // Fade transition timing
        if (fadeVisible) {
            fadeTimer -= dt
            val act = fadeAction
            if (act != null && fadeTimer <= 0.35f) {
                fadeAction = null
                act.invoke()
            }
            if (fadeTimer <= 0f) {
                fadeVisible = false
                fadeCaption = null
            }
        }

        if (toastTimer > 0f) {
            toastTimer -= dt
            if (toastTimer <= 0f) toastMessage = null
        }

        if (phase == ScreenPhase.LOGO_INTRO) {
            logoTimer += dt
            if (!logoBoomPlayed && logoTimer >= 0.45f) {
                logoBoomPlayed = true
                audio.playSound("boom")
            }
            if (logoTimer >= 3.2f) {
                phase = ScreenPhase.MAIN_MENU
            }
            publishSnapshot(force = actionsRan)
            return
        }

        if (phase == ScreenPhase.LOADING) {
            stepLoading(dt)
            publishSnapshot(force = true)
            return
        }

        if (phase != ScreenPhase.PLAYING) {
            publishSnapshot(force = actionsRan)
            return
        }

        // Environment clock & weather
        gameHour += dt * 0.085f
        if (gameHour >= 24f) {
            gameHour -= 24f
            dayCount += 1
            val rent = player.ownedProperties.size * 75
            if (rent > 0) {
                player.money += rent
                showToast("New Day $dayCount! Property Rent +$$rent", 2.5f)
                saveNow()
            }
        }
        weatherTimer -= dt
        if (weatherTimer <= 0f) cycleWeather()

        if (camShakeTimer > 0f) camShakeTimer = maxOf(0f, camShakeTimer - dt)
        story.tickDialogue(dt)
        story.tickBanner(dt)

        if (mapOpen || weaponWheelOpen) {
            processQueuedButtonsWhilePaused()
            publishSnapshot(force = actionsRan)
            return
        }

        // Handle Prison countdown
        if (player.insideHouse == InteriorType.POLICE_STATION && player.prisonRemainingSec > 0f) {
            player.prisonRemainingSec = maxOf(0f, player.prisonRemainingSec - dt)
            actionStatus = "IN PRISON (${ceil(player.prisonRemainingSec).toInt()}s) · Bail $150"
            if (player.prisonRemainingSec <= 0f) {
                story.releaseFromPrison(paidBail = false)
            }
        }

        // Update player & vehicle physics
        if (player.insideHouse != null) {
            updateInsideRoom(dt)
        } else {
            updateOutdoorPlayerAndCar(dt)
            updateTrafficCars(dt)
            updateNpcsAndPolice(dt)
            updateBullets(dt)
            updateExplosions(dt)
            story.checkMissionProgress(dt)
        }

        updateCamera(dt)
        updateContextualPrompt()
        publishSnapshot(force = actionsRan)
    }

    private fun processQueuedButtonsWhilePaused() {
        input.jumpQueued = false
        input.punchQueued = false
        input.carToggleQueued = false
        input.interactQueued = false
        input.reloadQueued = false
        input.hornQueued = false
        input.handsUpQueued = false
        input.bribeQueued = false
    }

    private fun updateInsideRoom(dt: Float) {
        val moveX = input.joyX
        val moveY = input.joyY
        val mag = hypot(moveX, moveY)
        if (mag > 0.08f) {
            val spd = if (input.sprintHeld) 6.5f else 4.5f
            val moveYaw = camYaw + PI.toFloat()
            val fwdX = sin(moveYaw)
            val fwdZ = cos(moveYaw)
            val rightX = cos(moveYaw)
            val rightZ = -sin(moveYaw)
            val dx = (rightX * moveX - fwdX * moveY) * spd * dt
            val dz = (rightZ * moveX - fwdZ * moveY) * spd * dt
            player.x = (player.x + dx).coerceIn(-6.5f, 6.5f)
            player.z = (player.z + dz).coerceIn(-5.5f, 5.5f)
            player.yaw = atan2(dx, dz)
            player.walkPhase += dt * spd * 1.8f
        }
        player.y = 0f

        if (input.interactQueued) {
            input.interactQueued = false
            if (story.dialogueActive) {
                story.advanceDialogue()
            } else {
                story.handleInteriorInteraction()
            }
        }
        if (input.jumpQueued) {
            input.jumpQueued = false
        }
        if (input.carToggleQueued) {
            input.carToggleQueued = false
            story.exitHouseWithFade()
        }
    }

    private fun updateOutdoorPlayerAndCar(dt: Float) {
        if (input.hornQueued) {
            input.hornQueued = false
            if (player.inCar != null) audio.playSound("horn")
        }
        if (input.reloadQueued) {
            input.reloadQueued = false
            tryReloadWeapon()
        }
        if (input.handsUpQueued) {
            input.handsUpQueued = false
            handleCheckpointHandsUp()
        }
        if (input.bribeQueued) {
            input.bribeQueued = false
            handleCheckpointBribe()
        }
        if (input.interactQueued) {
            input.interactQueued = false
            if (story.dialogueActive) {
                story.advanceDialogue()
                return
            }
            if (!tryInteractOutdoor()) {
                // If near a car, also allow entering
                tryEnterOrExitCar()
            }
        }
        if (input.carToggleQueued) {
            input.carToggleQueued = false
            tryEnterOrExitCar()
        }

        val activeCar = player.inCar
        if (activeCar != null) {
            updateDrivingPhysics(activeCar, dt)
        } else {
            updateOnFootPhysics(dt)
        }
    }

    private fun updateDrivingPhysics(car: CarEntity, dt: Float) {
        val throttle = -input.joyY // Up on joystick = negative Y -> positive forward
        val steer = input.joyX
        val braking = input.crouchHeld
        val boost = if (input.sprintHeld) 1.18f else 1f
        val maxSpd = car.maxSpeed * boost

        if (braking) {
            car.speed *= maxOf(0f, 1f - 5.5f * dt)
        } else if (abs(throttle) > 0.08f) {
            val accel = if (throttle > 0f) 24f * boost else 18f
            car.speed += throttle * accel * dt
            car.speed = car.speed.coerceIn(-11.5f, maxSpd)
        } else {
            car.speed *= maxOf(0f, 1f - 1.8f * dt)
            if (abs(car.speed) < 0.15f) car.speed = 0f
        }

        val turnFactor = (abs(car.speed) / 8f).coerceIn(0.25f, 1f) * (if (car.speed >= -0.2f) 1f else -1f)
        if (abs(steer) > 0.06f && abs(car.speed) > 0.35f) {
            val turnRate = if (car.isMotorcycle) 2.9f else 2.25f
            car.yaw -= steer * turnRate * turnFactor * dt
        }
        car.steerAngle = -steer * 0.45f

        val nextX = (car.x + sin(car.yaw) * car.speed * dt).coerceIn(-1320f, 1680f)
        val nextZ = (car.z + cos(car.yaw) * car.speed * dt).coerceIn(-480f, 480f)

        // Prevent driving deep into ocean off the bridge
        if (WorldMapBuilder.isInOceanWater(nextX, nextZ)) {
            car.speed *= -0.25f
            showToast("Ocean ahead! Use Ocean Highway (Z = 0) or swim on foot", 1.8f)
        } else if (!collidesWithBuilding(nextX, nextZ, 2.1f)) {
            car.x = nextX
            car.z = nextZ
        } else {
            car.speed *= -0.35f
            camShakeTimer = 0.18f
        }

        car.y = WorldMapBuilder.getGroundHeightAt(car.x, car.z)
        car.wheelSpin += car.speed * dt * 2.4f

        // Sync player to car
        player.x = car.x
        player.y = car.y
        player.z = car.z
        player.yaw = car.yaw
        player.isSwimming = false
        player.isDiving = false
        actionStatus = "${car.name} · ${abs(car.speed * 3.6f).roundToInt()} km/h"

        if (car.isCatalinaEscapeCar && story.currentMissionIndex == 5 && !story.mission6RecoveredCar) {
            story.mission6RecoveredCar = true
            showToast("Alfa Romeo GTAM Recovered! Finish Catalina!", 2.5f)
        }
    }

    private fun updateOnFootPhysics(dt: Float) {
        val inWater = WorldMapBuilder.isInOceanWater(player.x, player.z)
        val seabedY = WorldMapBuilder.getSeabedHeightAt(player.x, player.z)
        val surfaceY = WorldConstants.WATER_SURFACE_Y

        val joyMag = hypot(input.joyX, input.joyY)
        val speed = when {
            inWater -> if (input.sprintHeld) 7.4f else 5.0f
            input.crouchHeld -> 3.4f
            input.sprintHeld -> 11.2f
            else -> 6.8f
        }

        if (joyMag > 0.08f) {
            val refYaw = camYaw + PI.toFloat()
            val fwdX = sin(refYaw)
            val fwdZ = cos(refYaw)
            val rightX = cos(refYaw)
            val rightZ = -sin(refYaw)
            val moveVecX = rightX * input.joyX - fwdX * input.joyY
            val moveVecZ = rightZ * input.joyX - fwdZ * input.joyY
            val norm = hypot(moveVecX, moveVecZ).coerceAtLeast(0.001f)
            val stepX = (moveVecX / norm) * minOf(1f, joyMag) * speed * dt
            val stepZ = (moveVecZ / norm) * minOf(1f, joyMag) * speed * dt

            val candX = (player.x + stepX).coerceIn(-1320f, 1680f)
            val candZ = (player.z + stepZ).coerceIn(-480f, 480f)
            if (!collidesWithBuilding(candX, player.z, 0.55f)) player.x = candX
            if (!collidesWithBuilding(player.x, candZ, 0.55f)) player.z = candZ

            val targetYaw = atan2(moveVecX, moveVecZ)
            player.yaw += shortestAngleDiff(player.yaw, targetYaw) * minOf(1f, 12f * dt)
            player.walkPhase += dt * speed * 1.45f
        }

        if (inWater) {
            player.isSwimming = true
            if (input.diveDownHeld) {
                player.isDiving = true
                player.y = maxOf(seabedY + 0.35f, player.y - 3.6f * dt)
            } else if (input.swimUpHeld || input.jumpQueued) {
                input.jumpQueued = false
                player.y = minOf(surfaceY, player.y + 4.2f * dt)
                if (player.y >= surfaceY - 0.15f) player.isDiving = false
            } else if (!player.isDiving) {
                player.y += (surfaceY - player.y) * minOf(1f, 5f * dt)
            }
            player.diveDepth = maxOf(0f, surfaceY - player.y)
            if (player.diveDepth > 0.25f) {
                player.oxygen = maxOf(0f, player.oxygen - 5.2f * dt)
                if (player.oxygen <= 0f) {
                    player.drownAcc += dt
                    if (player.drownAcc >= 0.7f) {
                        player.drownAcc = 0f
                        damagePlayer(8, "Out of O2! Swim UP!")
                    }
                }
            } else {
                player.oxygen = minOf(100f, player.oxygen + 24f * dt)
            }
            actionStatus = if (player.diveDepth > 0.3f) "Diving (${player.diveDepth.roundToInt()}m deep)" else "Swimming"
        } else {
            player.isSwimming = false
            player.isDiving = false
            player.diveDepth = 0f
            player.oxygen = minOf(100f, player.oxygen + 30f * dt)

            val groundY = WorldMapBuilder.getGroundHeightAt(player.x, player.z)
            if (input.jumpQueued && player.isGrounded) {
                input.jumpQueued = false
                player.velY = 9.2f
                player.isGrounded = false
            } else {
                input.jumpQueued = false
            }

            if (!player.isGrounded || player.y > groundY + 0.02f) {
                player.velY -= 22f * dt
                player.y += player.velY * dt
                if (player.y <= groundY) {
                    player.y = groundY
                    player.velY = 0f
                    player.isGrounded = true
                }
            } else {
                player.y = groundY
                player.isGrounded = true
            }
            actionStatus = when {
                input.aimHeld -> "Aiming ${player.equippedWeapon.displayName}"
                input.sprintHeld && joyMag > 0.1f -> "Sprinting"
                input.crouchHeld -> "Crouching"
                else -> "On Foot"
            }
        }

        // Combat: Shoot or Punch
        if (player.shootCooldown > 0f) player.shootCooldown -= dt
        if (player.punchAnimTimer > 0f) player.punchAnimTimer -= dt
        if (player.reloadTimer > 0f) {
            player.reloadTimer -= dt
            if (player.reloadTimer <= 0f) finishReload()
        }

        if (input.punchQueued) {
            input.punchQueued = false
            performMeleeAttack(WeaponId.FISTS)
        }
        if (input.shootHeld && !player.isSwimming) {
            performPrimaryAttack()
        }
    }

    private fun performPrimaryAttack() {
        val w = player.equippedWeapon
        if (w.isMelee) {
            performMeleeAttack(w)
            return
        }
        if (player.shootCooldown > 0f || player.reloadTimer > 0f) return
        val mag = player.magAmmo[w] ?: 0
        if (mag <= 0) {
            tryReloadWeapon()
            return
        }
        player.magAmmo[w] = mag - 1
        player.shootCooldown = w.fireRate
        audio.playSound(w.name.lowercase())
        camShakeTimer = 0.08f

        val aimYaw = if (input.aimHeld) camYaw + PI.toFloat() else player.yaw
        player.yaw = aimYaw

        repeat(w.pellets) {
            val spreadYaw = aimYaw + (Random.nextFloat() - 0.5f) * w.spread * 2f
            val vx = sin(spreadYaw) * w.bulletSpeed
            val vz = cos(spreadYaw) * w.bulletSpeed
            bullets.add(
                BulletEntity(
                    x = player.x + sin(aimYaw) * 0.7f,
                    y = player.y + 1.35f,
                    z = player.z + cos(aimYaw) * 0.7f,
                    vx = vx,
                    vy = 0f,
                    vz = vz,
                    fromPlayer = true,
                    damage = w.damage,
                    life = w.range / w.bulletSpeed
                )
            )
        }
    }

    private fun performMeleeAttack(w: WeaponId) {
        if (player.shootCooldown > 0f) return
        player.shootCooldown = w.fireRate
        player.punchAnimTimer = 0.25f
        audio.playSound(if (w == WeaponId.BAT) "bat" else "punch")

        val reach = w.range + player.gymLevel * 0.15f
        val hitNpc = npcs.firstOrNull { n ->
            !n.dead && n.active && n.role != NpcRole.STORY &&
                hypot(n.x - player.x, n.z - player.z) <= reach
        }
        if (hitNpc != null) {
            damageNpc(hitNpc, w.damage + player.gymLevel * 8)
        }
    }

    fun tryReloadWeapon() {
        val w = player.equippedWeapon
        if (w.isMelee || player.reloadTimer > 0f) return
        val curMag = player.magAmmo[w] ?: 0
        if (curMag >= w.magSize || player.reserveAmmo <= 0) return
        player.reloadTimer = w.reloadSec
        showToast("Reloading ${w.displayName}...", w.reloadSec)
    }

    private fun finishReload() {
        val w = player.equippedWeapon
        val curMag = player.magAmmo[w] ?: 0
        val need = (w.magSize - curMag).coerceAtMost(player.reserveAmmo)
        if (need > 0) {
            player.magAmmo[w] = curMag + need
            player.reserveAmmo -= need
        }
    }

    private fun tryEnterOrExitCar() {
        val cur = player.inCar
        if (cur != null) {
            val exitX = cur.x - cos(cur.yaw) * 2.3f
            val exitZ = cur.z + sin(cur.yaw) * 2.3f
            player.inCar = null
            player.x = exitX
            player.z = exitZ
            player.y = WorldMapBuilder.getGroundHeightAt(exitX, exitZ)
            audio.playSound("car")
            return
        }
        val nearest = cars.filter {
            hypot(it.x - player.x, it.z - player.z) < 4.4f
        }.minByOrNull { hypot(it.x - player.x, it.z - player.z) }

        if (nearest != null) {
            player.inCar = nearest
            if (nearest.isTraffic) {
                addWantedCrime(1, "Carjacked ${nearest.name}!")
            }
            audio.playSound("car")
            showToast("Driving ${nearest.name}", 1.5f)
        } else {
            showToast("No vehicle nearby", 1.2f)
        }
    }

    private fun tryInteractOutdoor(): Boolean {
        // 1. Check nearby Story NPC
        val nearNpc = npcs.firstOrNull {
            it.role == NpcRole.STORY && it.active && hypot(it.x - player.x, it.z - player.z) < 3.8f
        }
        if (nearNpc != null) {
            story.interactWithStoryNpc(nearNpc)
            return true
        }
        // 2. Check nearby enterable building door
        val nearBuilding = WorldMapBuilder.buildings.firstOrNull { b ->
            b.interiorType != null && hypot(b.x - player.x, (b.z + b.depth * 0.5f + 1.5f) - player.z) < 4.5f
        }
        if (nearBuilding?.interiorType != null) {
            val type = nearBuilding.interiorType
            if (type == InteriorType.MANSION && !player.mansionUnlocked) {
                if (player.money >= 800) {
                    player.money -= 800
                    player.mansionUnlocked = true
                    saveNow()
                    showToast("Bought Gold Mansion for $800!", 2.2f)
                    story.enterHouseWithFade(type)
                } else {
                    showToast("Mansion Locked! Need $800 or finish Mission 10", 2.2f)
                }
            } else {
                story.enterHouseWithFade(type)
            }
            return true
        }
        return false
    }

    fun addWantedCrime(starsToAdd: Int, reason: String) {
        wantedStars = (wantedStars + starsToAdd).coerceIn(1, 5)
        wantedHideTimer = 55f
        showToast("★$wantedStars WANTED: $reason", 2.2f)
    }

    fun clearWantedLevel() {
        wantedStars = 0
        wantedHideTimer = 0f
    }

    fun handleCheckpointHandsUp() {
        if (story.currentMissionIndex == 4 && 4 !in story.missionsDone) {
            clearWantedLevel()
            story.completeStoryMission(4)
            showToast("Surrendered peacefully at Dave's Checkpoint!", 2.2f)
        } else if (wantedStars > 0) {
            player.prisonRemainingSec = 15f
            clearWantedLevel()
            story.enterHouseWithFade(InteriorType.POLICE_STATION)
            showToast("Arrested! Wait 15s or pay $150 Bail", 2.2f)
        }
    }

    fun handleCheckpointBribe() {
        if (player.money < 150) {
            showToast("Need $150 to bribe Dave Norton!", 1.8f)
            return
        }
        player.money -= 150
        clearWantedLevel()
        if (story.currentMissionIndex == 4 && 4 !in story.missionsDone) {
            story.completeStoryMission(4)
        }
        saveNow()
        showToast("Bribed Police $150! Heat Cleared.", 2.0f)
    }

    private fun updateTrafficCars(dt: Float) {
        for (c in cars) {
            if (!c.isTraffic || c === player.inCar) continue
            val nx = c.x + (if (c.trafficAxis == "x") c.trafficDir * c.trafficSpeed * dt else 0f)
            val nz = c.z + (if (c.trafficAxis == "z") c.trafficDir * c.trafficSpeed * dt else 0f)
            if (WorldMapBuilder.isInOceanWater(nx, nz) || abs(nx) > 1550f || abs(nz) > 420f) {
                c.trafficDir *= -1f
                c.yaw += PI.toFloat()
            } else {
                c.x = nx
                c.z = nz
            }
            c.y = WorldMapBuilder.getGroundHeightAt(c.x, c.z)
            c.wheelSpin += c.trafficSpeed * dt * 2.2f
        }
    }

    private fun updateNpcsAndPolice(dt: Float) {
        // Wanted decay & dynamic Police / SWAT spawning
        if (wantedStars > 0) {
            wantedHideTimer -= dt
            if (wantedHideTimer <= 0f) {
                clearWantedLevel()
                showToast("Police Pursuit Evaded!", 2.0f)
            }
            policeSpawnTimer -= dt
            if (policeSpawnTimer <= 0f) {
                policeSpawnTimer = 6.5f
                val activeCops = npcs.count { !it.dead && (it.role == NpcRole.POLICE || it.role == NpcRole.SWAT) }
                if (activeCops < wantedStars * 2 + 2) {
                    val ang = Random.nextFloat() * 6.28f
                    val sx = (player.x + cos(ang) * 34f).coerceIn(-1280f, 1620f)
                    val sz = (player.z + sin(ang) * 34f).coerceIn(-420f, 420f)
                    if (!WorldMapBuilder.isInOceanWater(sx, sz)) {
                        val isSwat = wantedStars >= 4
                        npcs.add(
                            NpcEntity(
                                id = nextEntityId++,
                                role = if (isSwat) NpcRole.SWAT else NpcRole.POLICE,
                                name = if (isSwat) "SWAT Tactical" else "Luma Police",
                                x = sx,
                                y = WorldMapBuilder.getGroundHeightAt(sx, sz),
                                z = sz,
                                hp = if (isSwat) 160 else 110,
                                maxHp = if (isSwat) 160 else 110,
                                shirtHex = if (isSwat) 0x0F172A else 0x1D4ED8
                            )
                        )
                    }
                }
            }
        }

        for (n in npcs) {
            if (!n.active) continue
            if (n.dead) {
                if (n.role == NpcRole.CIVILIAN || n.role == NpcRole.MAFIA) {
                    n.respawnTimer -= dt
                    if (n.respawnTimer <= 0f) {
                        n.dead = false
                        n.hp = n.maxHp
                        n.x = n.spawnX
                        n.z = n.spawnZ
                    }
                }
                continue
            }

            val dist = hypot(player.x - n.x, player.z - n.z)
            val isHostile = when (n.role) {
                NpcRole.MAFIA -> n.isMissionHostile || WorldMapBuilder.isInNeighborCity(player.x, player.z)
                NpcRole.ROBOT, NpcRole.SWAT -> true
                NpcRole.POLICE -> wantedStars > 0
                else -> false
            }

            if (isHostile && dist < 58f) {
                val dx = player.x - n.x
                val dz = player.z - n.z
                n.yaw = atan2(dx, dz)
                if (dist > 11f) {
                    val spd = if (n.role == NpcRole.ROBOT) 5.4f else 4.6f
                    n.x += (dx / dist) * spd * dt
                    n.z += (dz / dist) * spd * dt
                    n.walkPhase += dt * 7f
                }
                n.shootCooldown -= dt
                if (n.shootCooldown <= 0f && dist < 44f) {
                    n.shootCooldown = if (n.role == NpcRole.SWAT || n.role == NpcRole.ROBOT) 0.95f else 1.45f
                    val bSpd = 38f
                    bullets.add(
                        BulletEntity(
                            x = n.x + sin(n.yaw) * 0.7f,
                            y = n.y + 1.3f,
                            z = n.z + cos(n.yaw) * 0.7f,
                            vx = (dx / dist) * bSpd,
                            vy = 0f,
                            vz = (dz / dist) * bSpd,
                            fromPlayer = false,
                            damage = if (n.role == NpcRole.SWAT) 10 else 6,
                            life = 1.4f
                        )
                    )
                    audio.playSound("shoot")
                }
            } else if (n.role == NpcRole.CIVILIAN) {
                val spd = 1.7f
                n.z += n.patrolDir * spd * dt
                if (abs(n.z - n.spawnZ) > 18f) n.patrolDir *= -1f
                n.yaw = if (n.patrolDir > 0) 0f else PI.toFloat()
                n.walkPhase += dt * 4f
            } else if (n.role == NpcRole.TARGET) {
                n.x = n.spawnX + sin(elapsedSec * 1.4f + n.id) * 5.5f
            }
            n.y = WorldMapBuilder.getGroundHeightAt(n.x, n.z)
        }
    }

    private fun updateBullets(dt: Float) {
        val iter = bullets.iterator()
        while (iter.hasNext()) {
            val b = iter.next()
            b.x += b.vx * dt
            b.y += b.vy * dt
            b.z += b.vz * dt
            b.life -= dt
            if (b.life <= 0f || collidesWithBuilding(b.x, b.z, 0.25f)) {
                iter.remove()
                continue
            }
            if (b.fromPlayer) {
                val hit = npcs.firstOrNull { n ->
                    !n.dead && n.active && n.role != NpcRole.STORY &&
                        hypot(n.x - b.x, n.z - b.z) < 1.25f
                }
                if (hit != null) {
                    damageNpc(hit, b.damage)
                    iter.remove()
                }
            } else if (player.insideHouse == null) {
                val pDist = hypot(player.x - b.x, player.z - b.z)
                if (pDist < (if (player.inCar != null) 1.7f else 0.9f)) {
                    damagePlayer(b.damage, "Under Fire!")
                    iter.remove()
                }
            }
        }
    }

    private fun damageNpc(n: NpcEntity, dmg: Int) {
        n.hp -= dmg
        if (n.hp > 0) return
        n.dead = true
        n.respawnTimer = 28f
        explosions.add(ExplosionFx(n.x, n.y + 0.9f, n.z, duration = 0.45f, maxRadius = 1.8f))
        audio.playSound("pickup")

        when (n.role) {
            NpcRole.CIVILIAN -> {
                player.money += 25
                addWantedCrime(1, "Street Assault (+$25)")
            }
            NpcRole.POLICE, NpcRole.SWAT -> {
                player.money += 75
                addWantedCrime(1, "Officer Down (+$75)")
                if (n.role == NpcRole.SWAT && story.currentMissionIndex == 7) {
                    story.mission8SwatKills += 1
                }
                if (n.isMissionHostile) story.missionKillCount += 1
            }
            NpcRole.MAFIA -> {
                player.money += 60
                story.mafiaRespect += 10
                if (story.currentMissionIndex == 3) story.mission4Kills += 1
                if (story.currentMissionIndex == 8 && n.isBoss) story.mission9BossesKilled += 1
                if (n.isMissionHostile) story.missionKillCount += 1
                showToast("Mafia Defeated! +$60", 1.5f)
            }
            NpcRole.ROBOT -> {
                player.money += 95
                if (story.currentMissionIndex == 6) story.mission7RobotsKilled += 1
                if (n.isMissionHostile) story.missionKillCount += 1
                explosions.add(ExplosionFx(n.x, n.y + 1.0f, n.z))
                audio.playSound("explosion")
            }
            NpcRole.TARGET -> {
                story.mission3TargetsKilled += 1
                showToast("Target Hit! (${story.mission3TargetsKilled}/4)", 1.5f)
            }
            NpcRole.STORY -> Unit
        }
    }

    private fun damagePlayer(dmg: Int, reason: String) {
        val effectiveDmg = if (player.inCar != null) maxOf(2, dmg / 2) else dmg
        player.health -= effectiveDmg
        if (player.health <= 0) {
            player.health = player.maxHealth
            player.inCar = null
            clearWantedLevel()
            val fee = minOf(player.money, 100)
            player.money -= fee
            triggerFade("WASTED · Hospital Recovery (-$$fee)", 700L) {
                player.x = -30f
                player.z = 52f
                player.y = 0f
                player.oxygen = 100f
            }
        } else if (Random.nextFloat() < 0.2f) {
            showToast(reason, 1.1f)
        }
    }

    private fun updateExplosions(dt: Float) {
        val it = explosions.iterator()
        while (it.hasNext()) {
            val e = it.next()
            e.age += dt
            if (e.age >= e.duration) it.remove()
        }
    }

    private fun updateCamera(dt: Float) {
        val targetX = player.x
        val targetZ = player.z
        val targetY = if (player.inCar != null) player.y + 1.45f else player.y + if (input.crouchHeld) 1.05f else 1.55f

        val desiredYaw = when {
            player.insideHouse != null -> player.yaw + PI.toFloat()
            player.inCar != null -> player.inCar!!.yaw + PI.toFloat() + input.cameraYawOffset
            else -> player.yaw + PI.toFloat() + input.cameraYawOffset
        }
        camYaw += shortestAngleDiff(camYaw, desiredYaw) * minOf(1f, 6.2f * dt)

        val dist = when {
            player.insideHouse != null -> 3.2f
            player.inCar != null -> 8.8f
            input.aimHeld -> 3.4f
            else -> 5.8f
        }
        val height = when {
            player.insideHouse != null -> 2.1f
            player.inCar != null -> 3.6f
            player.isDiving -> 1.1f
            else -> 2.6f
        } + input.cameraPitchOffset.coerceIn(-1.2f, 2.2f)

        val wantX = targetX + sin(camYaw) * dist
        val wantZ = targetZ + cos(camYaw) * dist
        val wantY = maxOf(
            if (player.isDiving) WorldMapBuilder.getSeabedHeightAt(wantX, wantZ) + 0.5f else 0.9f,
            targetY + height - 1.0f
        )

        val lerpFactor = 1f - exp(-9.5f * dt)
        camX += (wantX - camX) * lerpFactor
        camY += (wantY - camY) * lerpFactor
        camZ += (wantZ - camZ) * lerpFactor

        if (camShakeTimer > 0f) {
            camX += (Random.nextFloat() - 0.5f) * 0.25f
            camY += (Random.nextFloat() - 0.5f) * 0.25f
        }

        val targetFov = if (player.equippedWeapon == WeaponId.SNIPER && input.aimHeld) 44f else 70f
        camFov += (targetFov - camFov) * minOf(1f, 10f * dt)
    }

    private fun updateContextualPrompt() {
        if (player.insideHouse != null) {
            val hs = story.findNearestInteriorHotspot()
            interactPrompt = hs?.label
            return
        }
        val nearNpc = npcs.firstOrNull {
            it.role == NpcRole.STORY && it.active && hypot(it.x - player.x, it.z - player.z) < 3.8f
        }
        if (nearNpc != null) {
            interactPrompt = "TALK: ${nearNpc.name}"
            return
        }
        val nearDoor = WorldMapBuilder.buildings.firstOrNull { b ->
            b.interiorType != null && hypot(b.x - player.x, (b.z + b.depth * 0.5f + 1.5f) - player.z) < 4.5f
        }
        if (nearDoor?.interiorType != null) {
            interactPrompt = "ENTER ${nearDoor.interiorType.displayName.uppercase()}"
            return
        }
        val nearCar = if (player.inCar == null) {
            cars.firstOrNull { hypot(it.x - player.x, it.z - player.z) < 4.2f }
        } else null
        interactPrompt = nearCar?.let { "DRIVE ${it.name.uppercase()}" }
    }

    private fun collidesWithBuilding(x: Float, z: Float, radius: Float): Boolean {
        for (b in WorldMapBuilder.buildings) {
            val hw = b.width * 0.5f + radius
            val hd = b.depth * 0.5f + radius
            if (x in (b.x - hw)..(b.x + hw) && z in (b.z - hd)..(b.z + hd)) {
                return true
            }
        }
        return false
    }

    fun shortestAngleDiff(from: Float, to: Float): Float {
        var diff = (to - from) % (2f * PI.toFloat())
        if (diff > PI.toFloat()) diff -= 2f * PI.toFloat()
        if (diff < -PI.toFloat()) diff += 2f * PI.toFloat()
        return diff
    }

    private fun updateFpsCounter() {
        fpsFrames += 1
        val now = System.currentTimeMillis()
        val span = now - fpsClockMs
        if (span >= 500L) {
            currentFps = ((fpsFrames * 1000L) / span).toInt().coerceIn(1, settings.fpsCap)
            fpsFrames = 0
            fpsClockMs = now
        }
    }

    fun buildHudSnapshot(): HudSnapshot {
        val activeMission = if (!freeRoamMode) STORY_MISSIONS.getOrNull(story.currentMissionIndex) else null
        val targetX = waypointX ?: activeMission?.targetX
        val targetZ = waypointZ ?: activeMission?.targetZ
        val route = if (targetX != null && targetZ != null && player.insideHouse == null) {
            WorldMapBuilder.buildRoadGpsRoute(player.x, player.z, targetX, targetZ)
        } else emptyList()

        val (street, district) = if (player.insideHouse != null) {
            player.insideHouse!!.displayName to "Interior"
        } else {
            WorldMapBuilder.getStreetAndDistrict(player.x, player.z)
        }

        val blips = mutableListOf<MinimapBlip>()
        for (n in npcs) {
            if (n.dead || !n.active) continue
            val col = when (n.role) {
                NpcRole.STORY -> 0xFF38BDF8
                NpcRole.POLICE, NpcRole.SWAT -> 0xFF3B82F6
                NpcRole.MAFIA, NpcRole.ROBOT -> 0xFFEF4444
                NpcRole.TARGET -> 0xFFFACC15
                NpcRole.CIVILIAN -> continue
            }
            blips.add(MinimapBlip(n.x, n.z, col))
        }

        val wantedLbl = when (wantedStars) {
            0 -> "NO WANTED"
            1 -> "1★ PATROL"
            2 -> "2★ CHASE"
            3 -> "3★ ARMED UNIT"
            4 -> "4★ SWAT RAID"
            else -> "5★ MAX LOCKDOWN"
        }

        val missionHudTxt = when {
            freeRoamMode -> "FREE ROAM · ${cars.size} Vehicles · 10 Weapons"
            activeMission == null -> "EMPEROR OF LUMA V (84/84) · +$${player.ownedProperties.size * 75}/day"
            else -> {
                val distM = hypot(activeMission.targetX - player.x, activeMission.targetZ - player.z).roundToInt()
                val suffix = when (activeMission.type) {
                    MissionType.STORY_TARGETS -> " (${story.mission3TargetsKilled}/4 targets)"
                    MissionType.STORY_M4 -> " (${story.mission4Kills}/3 Mafia)"
                    MissionType.STORY_M5 -> " (${maxOf(0, ceil(120f - story.mission5Timer).toInt())}s or Bribe $150)"
                    MissionType.STORY_ROBOTS -> " (${story.mission7RobotsKilled}/5 Robots)"
                    MissionType.STORY_SWAT -> " (${story.mission8SwatKills}/5 SWAT)"
                    MissionType.STORY_FINAL4V4 -> " (${story.mission9BossesKilled}/4 Bosses)"
                    MissionType.KILL_SQUAD -> " (${story.missionKillCount}/${activeMission.count} Hostiles)"
                    MissionType.SURVIVE_WANTED -> " (${maxOf(0, ceil(activeMission.durationSec - story.missionTimer).toInt())}s)"
                    else -> " (${distM}m)"
                }
                "M${activeMission.id}/84: ${activeMission.title}$suffix"
            }
        }

        val fullBrand = "LUMA VIXING"
        val logoTyped = when {
            logoTimer < 0.8f -> ""
            else -> fullBrand.take(((logoTimer - 0.8f) * 14f).toInt().coerceIn(0, fullBrand.length))
        }

        val usedMb = ((Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / (1024 * 1024)).coerceAtLeast(180)
        val ramTxt = "RAM: ${String.format("%.2f", usedMb / 1024f)}GB / 8GB"

        val nearCheckpoint = abs(player.x - WorldConstants.CHECKPOINT_X) < 32f && abs(player.z) < 24f

        val loadingTips = listOf(
            "Drive 1000km East from Luma Village to reach Los Santos Downtown and meet Moira.",
            "Hold DIVE in the Pacific Ocean to search the -11m seabed for sunken salvage.",
            "Visit Yennefer's Boutique, Gun Shop, Gym, Burger Grill & Gold Mansion inside the city.",
            "Call Shadow on your Smartphone for contraband runs past Dave Norton's checkpoint.",
            "Tap R2 WEAP or press TAB anytime to open the 10-Weapon Wheel."
        )
        val tipIdx = ((elapsedSec / 2.2f).toInt()) % loadingTips.size

        return HudSnapshot(
            phase = phase,
            logoProgress = (logoTimer / 0.7f).coerceIn(0f, 1f),
            logoTypedTitle = logoTyped,
            logoShowSub = logoTimer > 1.8f,
            loadingProgress = loadingProgress,
            loadingStage = loadingStageText,
            loadingTip = loadingTips[tipIdx],
            hasSavedStory = repository.hasSavedStory(),
            freeRoamMode = freeRoamMode,
            settingsOpen = settingsOpen,
            settings = settings,
            money = player.money,
            health = player.health,
            maxHealth = player.maxHealth,
            equippedWeapon = player.equippedWeapon,
            magAmmo = player.magAmmo[player.equippedWeapon] ?: 0,
            reserveAmmo = player.reserveAmmo,
            ownedWeapons = player.ownedWeapons.toSet(),
            weaponAmmoMap = player.magAmmo.toMap(),
            actionStatus = actionStatus,
            inCar = player.inCar != null,
            activeCarName = player.inCar?.name ?: "",
            carSpeedKmh = player.inCar?.let { abs(it.speed * 3.6f).roundToInt() } ?: 0,
            isSwimming = player.isSwimming,
            isDiving = player.isDiving,
            isSubmerged = player.isSwimming && player.diveDepth > 0.35f,
            oxygenPct = (player.oxygen / 100f).coerceIn(0f, 1f),
            depthLabel = if (player.diveDepth > 0.35f) "-${player.diveDepth.roundToInt()}m" else "SURFACE",
            wantedStars = wantedStars,
            wantedLabel = wantedLbl,
            isCheckpointNearby = nearCheckpoint || (story.currentMissionIndex == 4 && wantedStars > 0),
            gameHour = gameHour,
            dayCount = dayCount,
            weather = weather,
            streetName = street,
            districtName = district,
            playerX = player.x,
            playerZ = player.z,
            playerYaw = player.yaw,
            fps = currentFps,
            ramLabel = ramTxt,
            currentMissionIndex = story.currentMissionIndex,
            missionsDone = story.missionsDone.toSet(),
            missionHudText = missionHudTxt,
            missionTargetX = activeMission?.targetX,
            missionTargetZ = activeMission?.targetZ,
            waypointX = waypointX,
            waypointZ = waypointZ,
            gpsRoutePoints = route,
            minimapBlips = blips,
            interactPrompt = interactPrompt,
            toastMessage = toastMessage,
            missionBannerVisible = story.bannerTimer > 0f,
            missionBannerTag = story.bannerTag,
            missionBannerTitle = story.bannerTitle,
            missionBannerSub = story.bannerSub,
            missionBannerPassed = story.bannerPassed,
            fadeCaption = fadeCaption,
            fadeVisible = fadeVisible,
            dialogueActive = story.dialogueActive,
            dialogueSpeaker = story.dialogueSpeaker,
            dialogueText = story.dialogueVisibleText,
            dialoguePortraitColor = story.dialogueColor,
            weaponWheelOpen = weaponWheelOpen,
            mapOpen = mapOpen,
            phoneOpen = story.phoneOpen,
            phoneApp = story.phoneApp,
            phoneMessages = story.messages.toList(),
            phoneUnreadCount = story.unreadCount,
            incomingCall = story.incomingCall,
            radioIndex = radioIndex,
            radioStationName = RADIO_STATIONS.getOrNull(radioIndex)?.name ?: "OFF",
            titleRank = story.titleRank,
            mafiaRespect = story.mafiaRespect,
            galleryPaths = story.galleryPaths.toList(),
            insideHouse = player.insideHouse,
            ownedProperties = player.ownedProperties.toSet(),
            prisonSecondsLeft = ceil(player.prisonRemainingSec).toInt(),
            isAiming = input.aimHeld,
            isCrouching = input.crouchHeld,
            isSprinting = input.sprintHeld,
            contrabandCount = player.contrabandCount,
            gymLevel = player.gymLevel
        )
    }
}
