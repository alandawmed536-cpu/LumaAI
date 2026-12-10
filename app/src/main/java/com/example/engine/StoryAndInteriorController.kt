package com.example.engine

import com.example.audio.GameAudioEngine
import com.example.data.GameRepository
import com.example.data.defaultMessages
import com.example.model.*
import kotlin.math.hypot
import kotlin.math.roundToInt

class StoryAndInteriorController(
    private val sim: GameSimulation,
    private val repository: GameRepository,
    private val audio: GameAudioEngine
) {
    var currentMissionIndex = 0
    val missionsDone = mutableSetOf<Int>()
    var titleRank = "Village Rookie"
    var mafiaRespect = 0

    var mission3TargetsKilled = 0
    var mission4Kills = 0
    var mission5Timer = 0f
    var mission6RecoveredCar = false
    var mission7RobotsKilled = 0
    var mission8SwatKills = 0
    var mission9BossesKilled = 0
    var missionKillCount = 0
    var missionTimer = 0f

    // Banner
    var bannerTimer = 0f
    var bannerTag = ""
    var bannerTitle = ""
    var bannerSub = ""
    var bannerPassed = false

    // Dialogue
    var dialogueActive = false
    private var dialogueLines: List<DialogueLine> = emptyList()
    private var dialogueLineIdx = 0
    private var dialogueCharIdx = 0
    private var dialogueTypeTimer = 0f
    var dialogueSpeaker = ""
    var dialogueVisibleText = ""
    var dialogueColor: Long = 0xFFFACC15
    private var onDialogueFinish: (() -> Unit)? = null

    // Phone
    var phoneOpen = false
    var phoneApp = PhoneApp.HOME
    val messages = defaultMessages().toMutableList()
    var unreadCount = 1
    var incomingCall: IncomingCall? = null
    val galleryPaths = mutableListOf<String>()

    fun resetMissionRuntimeFlags() {
        currentMissionIndex = 0
        missionsDone.clear()
        titleRank = "Village Rookie"
        mafiaRespect = 0
        mission3TargetsKilled = 0
        mission4Kills = 0
        mission5Timer = 0f
        mission6RecoveredCar = false
        mission7RobotsKilled = 0
        mission8SwatKills = 0
        mission9BossesKilled = 0
        missionKillCount = 0
        missionTimer = 0f
        messages.clear()
        messages.addAll(defaultMessages())
        unreadCount = 1
    }

    fun showMissionBanner(tag: String, title: String, sub: String, passed: Boolean) {
        bannerTag = tag
        bannerTitle = title
        bannerSub = sub
        bannerPassed = passed
        bannerTimer = 3.8f
        audio.playSound("mission")
    }

    fun tickBanner(dt: Float) {
        if (bannerTimer > 0f) {
            bannerTimer = maxOf(0f, bannerTimer - dt)
        }
    }

    fun spawnStoryNpcs() {
        val defs = listOf(
            Triple("moira", "MOIRA", -28f to 36f) to 0xEC4899,
            Triple("tactical", "TACTICAL", -85f to -35f) to 0x16A34A,
            Triple("yennefer", "YENNEFER", 34f to -37f) to 0x9333EA,
            Triple("ahmed", "AHMED", 41.5f to -36.5f) to 0x0EA5E9,
            Triple("dave", "DAVE NORTON (FBI)", 112f to 332f) to 0x1D4ED8,
            Triple("catalina", "CATALINA", 460f to 28f) to 0xF97316,
            Triple("avon", "AVON HERTZ", 140f to 120f) to 0x06B6D4,
            Triple("claude", "CLAUDE", 1312f to -16f) to 0x111827,
            Triple("peter", "PETER DREYFUSS", 1348f to 18f) to 0x7F1D1D
        )
        defs.forEach { (info, color) ->
            val (id, name, pos) = info
            sim.npcs.add(
                NpcEntity(
                    id = sim.allocEntityId(),
                    role = NpcRole.STORY,
                    storyId = id,
                    name = name,
                    x = pos.first,
                    y = WorldMapBuilder.getGroundHeightAt(pos.first, pos.second),
                    z = pos.second,
                    shirtHex = color
                )
            )
        }
    }

    fun syncMissionEntities() {
        // Clear old temporary mission hostiles/targets
        sim.npcs.removeAll { it.isMissionHostile || it.role == NpcRole.TARGET }
        missionKillCount = 0
        missionTimer = 0f

        val m = STORY_MISSIONS.getOrNull(currentMissionIndex) ?: return
        when (m.type) {
            MissionType.STORY_TARGETS -> {
                for (i in 0 until 4) {
                    val tx = -94f + i * 6f
                    val tz = -52f
                    sim.npcs.add(
                        NpcEntity(
                            id = sim.allocEntityId(),
                            role = NpcRole.TARGET,
                            name = "Training Target ${i + 1}",
                            x = tx,
                            y = 0f,
                            z = tz,
                            hp = 40,
                            maxHp = 40,
                            shirtHex = 0xFACC15,
                            isMissionHostile = true
                        )
                    )
                }
            }
            MissionType.STORY_ROBOTS, MissionType.STORY_SWAT, MissionType.STORY_FINAL4V4, MissionType.KILL_SQUAD -> {
                val count = m.count.coerceAtLeast(3)
                val npcRole = when (m.role) {
                    "robot" -> NpcRole.ROBOT
                    "swat" -> NpcRole.SWAT
                    else -> NpcRole.MAFIA
                }
                val shirt = when (npcRole) {
                    NpcRole.ROBOT -> 0x06B6D4
                    NpcRole.SWAT -> 0x0F172A
                    else -> 0x7F1D1D
                }
                for (i in 0 until count) {
                    val ang = (i.toFloat() / count) * 6.28f
                    val sx = m.targetX + kotlin.math.cos(ang) * 10f
                    val sz = m.targetZ + kotlin.math.sin(ang) * 10f
                    sim.npcs.add(
                        NpcEntity(
                            id = sim.allocEntityId(),
                            role = npcRole,
                            name = if (m.type == MissionType.STORY_FINAL4V4 && i == 0) "Peter Dreyfuss" else m.title,
                            x = sx,
                            y = WorldMapBuilder.getGroundHeightAt(sx, sz),
                            z = sz,
                            hp = if (npcRole == NpcRole.SWAT || i == 0) 150 else 100,
                            maxHp = 150,
                            shirtHex = shirt,
                            isMissionHostile = true,
                            isBoss = m.type == MissionType.STORY_FINAL4V4
                        )
                    )
                }
            }
            MissionType.SURVIVE_WANTED -> {
                if (sim.wantedStars < m.stars) {
                    sim.addWantedCrime(m.stars, m.title)
                }
            }
            else -> Unit
        }
    }

    fun triggerMoiraOpeningCall() {
        triggerIncomingCall(
            IncomingCall(
                callerId = "moira",
                callerName = "Moira",
                callerRole = "Partner & Mission Lead",
                lines = listOf(
                    DialogueLine("MOIRA", "happy", "Dom! Luma Village is behind us. Drive 1000km East to Downtown (-28, 36)!"),
                    DialogueLine("DOM", "explain", "Starting with $638 and my BMW. On my way to meet you, Moira.")
                )
            )
        )
    }

    fun triggerIncomingCall(call: IncomingCall) {
        incomingCall = call
        phoneApp = PhoneApp.INCOMING
        phoneOpen = true
        audio.playSound("ring")
        sim.showToast("Incoming Call: ${call.callerName}!", 2.8f)
    }

    fun answerIncomingCall() {
        val c = incomingCall ?: return
        incomingCall = null
        phoneApp = PhoneApp.HOME
        phoneOpen = false
        if (c.lines.isNotEmpty()) startDialogue(c.lines)
    }

    fun declineIncomingCall() {
        incomingCall = null
        phoneApp = PhoneApp.HOME
    }

    fun interactWithStoryNpc(npc: NpcEntity) {
        when (npc.storyId) {
            "moira" -> {
                if (currentMissionIndex == 0 && 0 !in missionsDone) {
                    startDialogue(
                        listOf(
                            DialogueLine("MOIRA", "happy", "Dom! You survived the 1000km trip from the village! Good to see you."),
                            DialogueLine("DOM", "explain", "Started with $638, ready to build an empire in this city."),
                            DialogueLine("MOIRA", "explain", "First job: head to Yennefer's Clothes Shop across the road (38, -42) for fresh clothes and Mafia intel.")
                        )
                    ) { completeStoryMission(0) }
                } else {
                    startDialogue(
                        listOf(
                            DialogueLine("MOIRA", "happy", "Call me anytime on your phone, Dom. Tactical, Yennefer, and I have your back."),
                            DialogueLine("DOM", "explain", "Respect, Moira. Stay sharp.")
                        )
                    )
                }
            }
            "tactical" -> {
                if (currentMissionIndex == 2 && 2 !in missionsDone) {
                    startDialogue(
                        listOf(
                            DialogueLine("TACTICAL", "explain", "Dom! Moira told me you got heart. Time to learn real combat."),
                            DialogueLine("TACTICAL", "excited", "Take this Pistol and shoot all 4 moving targets behind me! Nail them and the M16A1 is yours."),
                            DialogueLine("DOM", "explain", "Give me the mag. Watch this.")
                        )
                    ) {
                        sim.player.ownedWeapons.add(WeaponId.PISTOL)
                        sim.player.equippedWeapon = WeaponId.PISTOL
                        sim.player.magAmmo[WeaponId.PISTOL] = WeaponId.PISTOL.magSize
                        sim.player.reserveAmmo += 45
                        mission3TargetsKilled = 0
                        syncMissionEntities()
                        sim.showToast("Tactical Drill: Shoot 4 moving targets!", 2.5f)
                    }
                } else {
                    startDialogue(listOf(DialogueLine("TACTICAL", "explain", "Keep your M16A1 and ARX-160 loaded, Dom.")))
                }
            }
            "yennefer" -> {
                startDialogue(
                    listOf(
                        DialogueLine("YENNEFER", "happy", "Step inside my boutique right behind me, Dom! Best outfits in town for $25."),
                        DialogueLine("DOM", "explain", "On my way in, Yennefer.")
                    )
                )
            }
            "ahmed" -> {
                startDialogue(
                    listOf(
                        DialogueLine("AHMED", "happy", "Buy an outfit inside Yennefer's Shop, Dom — I've got a 9mm Pistol + 42 bullets ready!"),
                        DialogueLine("DOM", "excited", "Appreciated, Ahmed!")
                    )
                )
            }
            "dave" -> {
                startDialogue(
                    listOf(
                        DialogueLine("DAVE NORTON (FBI)", "stop", "Dom Beasley... Keep your trunk clean at checkpoints — or carry $150."),
                        DialogueLine("DOM", "explain", "We'll see about that, Agent Norton.")
                    )
                )
            }
            "catalina" -> {
                if (currentMissionIndex == 5 && 5 !in missionsDone) {
                    startDialogue(
                        listOf(
                            DialogueLine("CATALINA", "angry", "Did you really think I was sharing the score with a village boy, Dom?"),
                            DialogueLine("DOM", "stop", "Catalina — what are you doing?!"),
                            DialogueLine("CATALINA", "angry", "I'm taking this Alfa Romeo GTAM! Try and stop me!")
                        )
                    ) {
                        sim.cars.firstOrNull { it.type == "alfa" }?.apply {
                            isCatalinaEscapeCar = true
                            x = 466f
                            z = 28f
                        }
                        mission6RecoveredCar = true
                        completeStoryMission(5)
                    }
                } else {
                    startDialogue(listOf(DialogueLine("CATALINA", "angry", "Stay out of my sight before things get ugly.")))
                }
            }
            "avon" -> {
                startDialogue(
                    listOf(
                        DialogueLine("AVON HERTZ", "explain", "Biological muscle is obsolete, Dom. My AI Security Units own this city now!"),
                        DialogueLine("DOM", "angry", "Let's see how your tin cans handle real firepower.")
                    )
                )
            }
            "claude" -> {
                startDialogue(listOf(DialogueLine("CLAUDE", "stop", "...(Silent stare — hand resting on pistol)...")))
            }
            "peter" -> {
                startDialogue(
                    listOf(
                        DialogueLine("PETER DREYFUSS", "angry", "This city belongs to the Mafia, kid. Cross me and you won't leave Neighbor City alive."),
                        DialogueLine("DOM", "explain", "Enjoy the throne while it lasts, Don.")
                    )
                )
            }
        }
    }

    fun checkMissionProgress(dt: Float) {
        if (sim.freeRoamMode || currentMissionIndex >= STORY_MISSIONS.size) return
        val m = STORY_MISSIONS[currentMissionIndex]
        val dist = hypot(m.targetX - sim.player.x, m.targetZ - sim.player.z)

        when (m.type) {
            MissionType.STORY_TARGETS -> {
                if (mission3TargetsKilled >= 4) completeStoryMission(currentMissionIndex)
            }
            MissionType.STORY_M4 -> {
                if (mission4Kills >= 3) completeStoryMission(currentMissionIndex)
            }
            MissionType.STORY_M5 -> {
                mission5Timer += dt
                if (mission5Timer >= 120f) completeStoryMission(currentMissionIndex)
            }
            MissionType.STORY_ROBOTS -> {
                if (mission7RobotsKilled >= 5) completeStoryMission(currentMissionIndex)
            }
            MissionType.STORY_SWAT -> {
                if (mission8SwatKills >= 5) completeStoryMission(currentMissionIndex)
            }
            MissionType.STORY_FINAL4V4 -> {
                if (mission9BossesKilled >= 4 || missionKillCount >= 4) completeStoryMission(currentMissionIndex)
            }
            MissionType.KILL_SQUAD -> {
                if (missionKillCount >= m.count) completeStoryMission(currentMissionIndex)
            }
            MissionType.SURVIVE_WANTED -> {
                missionTimer += dt
                if (missionTimer >= m.durationSec) {
                    sim.clearWantedLevel()
                    completeStoryMission(currentMissionIndex)
                }
            }
            MissionType.DIVE_SALVAGE -> {
                if (dist < 8f && sim.player.isSwimming && sim.player.diveDepth >= 1.5f) {
                    completeStoryMission(currentMissionIndex)
                }
            }
            MissionType.REACH, MissionType.TAXI_RUN, MissionType.CRANE_JOB, MissionType.MOTO_RUN -> {
                if (dist < 10f) completeStoryMission(currentMissionIndex)
            }
            MissionType.STORY_MOIRA, MissionType.STORY_YENNEFER, MissionType.STORY_CATALINA -> Unit
        }
    }

    fun completeStoryMission(idx: Int) {
        if (idx in missionsDone || idx >= STORY_MISSIONS.size) return
        missionsDone.add(idx)
        val m = STORY_MISSIONS[idx]
        sim.player.money += m.rewardMoney
        mafiaRespect += 25

        // Specific story unlocks
        when (m.id) {
            1 -> sim.player.ownedProperties.add(InteriorType.HOME)
            2 -> {
                sim.player.ownedWeapons.add(WeaponId.PISTOL)
                sim.player.equippedWeapon = WeaponId.PISTOL
                sim.player.magAmmo[WeaponId.PISTOL] = WeaponId.PISTOL.magSize
                sim.player.reserveAmmo += 42
            }
            3 -> {
                sim.player.ownedWeapons.add(WeaponId.M16A1)
                sim.player.equippedWeapon = WeaponId.M16A1
                sim.player.magAmmo[WeaponId.M16A1] = WeaponId.M16A1.magSize
                sim.player.reserveAmmo += 90
            }
            4 -> sim.player.ownedWeapons.add(WeaponId.BAT)
            6 -> {
                sim.player.ownedWeapons.add(WeaponId.SMG)
                sim.player.magAmmo[WeaponId.SMG] = WeaponId.SMG.magSize
                sim.player.reserveAmmo += 64
            }
            7 -> {
                sim.player.ownedWeapons.add(WeaponId.ARX160)
                sim.player.magAmmo[WeaponId.ARX160] = WeaponId.ARX160.magSize
                sim.player.reserveAmmo += 70
            }
            8 -> {
                sim.player.ownedWeapons.add(WeaponId.SNIPER)
                sim.player.magAmmo[WeaponId.SNIPER] = WeaponId.SNIPER.magSize
                sim.player.reserveAmmo += 20
            }
            10 -> sim.player.mansionUnlocked = true
            84 -> {
                sim.player.ownedWeapons.addAll(WeaponId.entries)
                sim.player.reserveAmmo += 500
            }
        }
        m.unlockWeapon?.let { w ->
            sim.player.ownedWeapons.add(w)
            sim.player.magAmmo[w] = w.magSize
            sim.player.reserveAmmo += w.magSize * 2
        }

        titleRank = when {
            missionsDone.size >= 84 -> "Emperor of Luma V"
            missionsDone.size >= 60 -> "Dual-City Kingpin"
            missionsDone.size >= 40 -> "Syndicate Boss"
            missionsDone.size >= 20 -> "Street Lieutenant"
            missionsDone.size >= 8 -> "City Underboss"
            else -> "Rising Enforcer"
        }

        showMissionBanner("MISSION PASSED", "M${m.id}: ${m.title.uppercase()}", "Reward: ${m.rewardText}", true)
        messages.add(0, PhoneMessage("Moira", formatGameClock(), "Nice work on ${m.title}! +$${m.rewardMoney}"))
        unreadCount += 1

        if (idx == currentMissionIndex) {
            currentMissionIndex += 1
        }
        syncMissionEntities()
        sim.saveNow()
    }

    fun jumpToMission(idx: Int) {
        if (idx !in STORY_MISSIONS.indices) return
        sim.freeRoamMode = false
        currentMissionIndex = idx
        val m = STORY_MISSIONS[idx]
        sim.player.insideHouse = null
        sim.player.inCar = null
        sim.player.x = m.targetX - 18f
        sim.player.z = m.targetZ - 18f
        sim.player.y = WorldMapBuilder.getGroundHeightAt(sim.player.x, sim.player.z)
        sim.mapOpen = false
        syncMissionEntities()
        showMissionBanner("MISSION ${m.id}", m.title.uppercase(), m.objective, false)
    }

    // -------------------------------------------------------------------------
    // DIALOGUE SYSTEM
    // -------------------------------------------------------------------------
    fun startDialogue(lines: List<DialogueLine>, onFinish: (() -> Unit)? = null) {
        if (lines.isEmpty()) return
        dialogueActive = true
        dialogueLines = lines
        dialogueLineIdx = 0
        dialogueCharIdx = 0
        dialogueTypeTimer = 0f
        onDialogueFinish = onFinish
        applyCurrentDialogueLine()
    }

    private fun applyCurrentDialogueLine() {
        val line = dialogueLines.getOrNull(dialogueLineIdx) ?: return
        dialogueSpeaker = line.speaker
        dialogueVisibleText = ""
        dialogueColor = when {
            "PETER" in line.speaker || "CLAUDE" in line.speaker || "CATALINA" in line.speaker -> 0xFFEF4444
            "DAVE" in line.speaker || "AVON" in line.speaker -> 0xFF3B82F6
            "TACTICAL" in line.speaker || "YENNEFER" in line.speaker -> 0xFF4ADE80
            "MOIRA" in line.speaker -> 0xFFEC4899
            else -> 0xFFFACC15
        }
        audio.speakLine(line.speaker, line.text, line.gesture)
    }

    fun tickDialogue(dt: Float) {
        if (!dialogueActive) return
        val line = dialogueLines.getOrNull(dialogueLineIdx) ?: return
        if (dialogueCharIdx < line.text.length) {
            dialogueTypeTimer += dt
            while (dialogueTypeTimer >= 0.032f && dialogueCharIdx < line.text.length) {
                dialogueTypeTimer -= 0.032f
                dialogueCharIdx += 1
            }
            dialogueVisibleText = line.text.substring(0, dialogueCharIdx)
        }
    }

    fun advanceDialogue() {
        if (!dialogueActive) return
        val line = dialogueLines.getOrNull(dialogueLineIdx)
        if (line != null && dialogueCharIdx < line.text.length) {
            dialogueCharIdx = line.text.length
            dialogueVisibleText = line.text
            return
        }
        dialogueLineIdx += 1
        if (dialogueLineIdx >= dialogueLines.size) {
            closeDialogue()
            val cb = onDialogueFinish
            onDialogueFinish = null
            cb?.invoke()
        } else {
            dialogueCharIdx = 0
            dialogueTypeTimer = 0f
            applyCurrentDialogueLine()
        }
    }

    fun closeDialogue() {
        dialogueActive = false
        audio.stopSpeech()
    }

    // -------------------------------------------------------------------------
    // INTERIORS & SHOPS
    // -------------------------------------------------------------------------
    fun enterHouseWithFade(type: InteriorType) {
        audio.playSound("pickup")
        sim.triggerFade(type.displayName, 260L) {
            sim.player.entryReturnX = sim.player.x
            sim.player.entryReturnZ = sim.player.z
            sim.player.insideHouse = type
            sim.player.inCar = null
            sim.player.x = 0f
            sim.player.z = 3.5f
            sim.player.y = 0f
            sim.player.yaw = 3.1416f
            sim.actionStatus = "Inside ${type.displayName}"
        }
    }

    fun exitHouseWithFade() {
        val house = sim.player.insideHouse ?: return
        audio.playSound("car")
        sim.triggerFade("Leaving ${house.displayName}", 200L) {
            sim.player.insideHouse = null
            sim.player.x = house.doorX
            sim.player.z = house.doorZ + 6.5f
            sim.player.y = WorldMapBuilder.getGroundHeightAt(sim.player.x, sim.player.z)
            sim.player.yaw = 0f
            sim.actionStatus = "Outside"
        }
    }

    fun releaseFromPrison(paidBail: Boolean) {
        sim.player.prisonRemainingSec = 0f
        sim.clearWantedLevel()
        sim.showToast(if (paidBail) "Bail Paid ($150)! Free to go." else "Sentence Complete! Released.", 2.2f)
        exitHouseWithFade()
    }

    fun getHotspotsForInterior(type: InteriorType): List<InteriorHotspot> {
        return when (type) {
            InteriorType.HOME -> listOf(
                InteriorHotspot("exit", "EXIT DOOR", 0f, 5.2f),
                InteriorHotspot("bed", "SLEEP IN BED (HEAL + RENT)", -3.8f, -3.2f),
                InteriorHotspot("tv", "WATCH TV", 3.8f, -3.2f),
                InteriorHotspot("talk_moira", "TALK TO MOIRA", 0f, -2.5f)
            )
            InteriorType.CLOTHES -> listOf(
                InteriorHotspot("exit", "EXIT BOUTIQUE", 0f, 5.2f),
                InteriorHotspot("buy_clothes", "BUY SHIRT ($25)", -3.5f, -1.5f),
                InteriorHotspot("buy_pants", "BUY PANTS ($20)", -1.2f, -3.2f),
                InteriorHotspot("buy_shoes", "BUY SHOES ($15)", 1.5f, -3.2f),
                InteriorHotspot("buy_hair", "HAIRCUT ($30)", 3.8f, -1.5f),
                InteriorHotspot("buy_tattoo", "STREET TATTOO ($45)", 3.8f, 1.5f),
                InteriorHotspot("buy_property", "BUY PROPERTY ($350)", -3.8f, 1.5f)
            )
            InteriorType.GUN_SHOP -> listOf(
                InteriorHotspot("exit", "EXIT GUN SHOP", 0f, 5.2f),
                InteriorHotspot("buy_ammo", "BUY 35 BULLETS ($10)", -4.2f, -1.2f),
                InteriorHotspot("buy_gun", "BUY PISTOL ($100)", -2.4f, -3.2f),
                InteriorHotspot("buy_deagle", "BUY DEAGLE ($180)", -0.6f, -3.2f),
                InteriorHotspot("buy_smg", "BUY SMG ($220)", 1.2f, -3.2f),
                InteriorHotspot("buy_shotgun", "BUY SHOTGUN ($260)", 3.0f, -3.2f),
                InteriorHotspot("buy_rifle", "BUY AK-47 ($250)", 4.4f, -1.2f),
                InteriorHotspot("buy_arx", "BUY ARX-160 ($380)", 4.4f, 1.2f),
                InteriorHotspot("buy_sniper", "BUY SNIPER ($450)", -4.2f, 1.2f)
            )
            InteriorType.FOOD_SHOP -> listOf(
                InteriorHotspot("exit", "EXIT BURGER GRILL", 0f, 5.2f),
                InteriorHotspot("buy_food", "EAT BURGER (+20 HP · $5)", 0f, -2.8f),
                InteriorHotspot("buy_property", "BUY BUSINESS ($350)", -3.8f, -1.2f)
            )
            InteriorType.GYM -> listOf(
                InteriorHotspot("exit", "EXIT GYM", 0f, 5.2f),
                InteriorHotspot("gym_workout", "WORKOUT (+10 MAX HP · $15)", 0f, -2.5f)
            )
            InteriorType.MANSION -> listOf(
                InteriorHotspot("exit", "EXIT MANSION", 0f, 5.2f),
                InteriorHotspot("mansion_safe", "CLAIM VAULT (+$150)", 0f, -3.2f),
                InteriorHotspot("bed", "SLEEP IN MASTER BED", -3.8f, -2.5f)
            )
            InteriorType.POLICE_STATION -> listOf(
                InteriorHotspot("exit", "EXIT POLICE HQ", 0f, 5.2f),
                InteriorHotspot("prison_bail", "PAY BAIL ($150)", 0f, -2.5f)
            )
        }
    }

    fun findNearestInteriorHotspot(): InteriorHotspot? {
        val type = sim.player.insideHouse ?: return null
        return getHotspotsForInterior(type)
            .filter { hypot(it.x - sim.player.x, it.z - sim.player.z) < 2.6f }
            .minByOrNull { hypot(it.x - sim.player.x, it.z - sim.player.z) }
    }

    fun handleInteriorInteraction() {
        val house = sim.player.insideHouse ?: return
        val hs = findNearestInteriorHotspot()
        if (hs == null) {
            sim.showToast("Walk near a counter, bed, or EXIT door", 1.6f)
            return
        }
        when (hs.id) {
            "exit" -> {
                if (sim.player.prisonRemainingSec > 0f) {
                    sim.showToast("Locked in cell! Pay $150 Bail or wait ${sim.player.prisonRemainingSec.roundToInt()}s", 1.8f)
                } else {
                    exitHouseWithFade()
                }
            }
            "prison_bail" -> {
                if (sim.player.money < 150) {
                    sim.showToast("Need $150 for Bail!", 1.8f)
                } else {
                    sim.player.money -= 150
                    releaseFromPrison(true)
                }
            }
            "talk_moira" -> {
                if (currentMissionIndex == 0 && 0 !in missionsDone) {
                    startDialogue(
                        listOf(
                            DialogueLine("MOIRA", "happy", "Dom! You made it all the way from the village!"),
                            DialogueLine("DOM", "explain", "1000km drive with $638 left. Ready to take over."),
                            DialogueLine("MOIRA", "explain", "Visit Yennefer's Clothes Shop across the street first!")
                        )
                    ) { completeStoryMission(0) }
                } else {
                    startDialogue(listOf(DialogueLine("MOIRA", "happy", "Stay safe out there, Dom!")))
                }
            }
            "bed" -> {
                val rent = sim.player.ownedProperties.size * 75
                audio.playSound("pickup")
                sim.triggerFade(if (rent > 0) "Good Morning! (+$$rent Rent)" else "Good Morning!", 750L) {
                    sim.player.health = sim.player.maxHealth
                    if (rent > 0) sim.player.money += rent
                    sim.gameHour = 7.5f
                    sim.dayCount += 1
                    sim.saveNow()
                }
            }
            "tv" -> {
                audio.playSound("pickup")
                sim.showToast("Watching Luma TV News!", 1.6f)
            }
            "mansion_safe" -> {
                sim.player.money += 150
                audio.playSound("pickup")
                sim.saveNow()
                sim.showToast("Collected Mansion Vault Income! (+$150)", 2.0f)
            }
            "buy_clothes", "buy_pants", "buy_shoes" -> {
                val cost = when (hs.id) {
                    "buy_clothes" -> 25
                    "buy_pants" -> 20
                    else -> 15
                }
                if (sim.player.money < cost) {
                    sim.showToast("Need $$cost!", 1.6f)
                    return
                }
                sim.player.money -= cost
                when (hs.id) {
                    "buy_clothes" -> sim.player.clothesColorIndex = (sim.player.clothesColorIndex + 1) % SHIRT_OUTFIT_COLORS.size
                    "buy_pants" -> sim.player.pantsColorIndex = (sim.player.pantsColorIndex + 1) % PANTS_OUTFIT_COLORS.size
                    else -> sim.player.shoeColorIndex = (sim.player.shoeColorIndex + 1) % SHOE_OUTFIT_COLORS.size
                }
                audio.playSound("pickup")
                sim.saveNow()
                sim.showToast("Equipped fresh outfit! (-$$cost)", 1.8f)
                if (currentMissionIndex == 1 && 1 !in missionsDone) {
                    startDialogue(
                        listOf(
                            DialogueLine("YENNEFER", "happy", "That outfit fits you well, Dom! Now you look like a city boss."),
                            DialogueLine("AHMED", "excited", "Take this 9mm Pistol and 42 bullets before you head to Tactical's yard!"),
                            DialogueLine("YENNEFER", "explain", "Tactical is waiting at (-85, -35) — he'll unlock the M16A1!")
                        )
                    ) { completeStoryMission(1) }
                }
            }
            "buy_hair" -> {
                if (sim.player.money < 30) {
                    sim.showToast("Need $30 for a haircut!", 1.6f)
                } else {
                    sim.player.money -= 30
                    sim.player.hairStyleIndex = (sim.player.hairStyleIndex + 1) % HAIR_OUTFIT_COLORS.size
                    audio.playSound("pickup")
                    sim.saveNow()
                    sim.showToast("Fresh Haircut! (-$30)", 1.8f)
                }
            }
            "buy_tattoo" -> {
                if (sim.player.money < 45) {
                    sim.showToast("Need $45 for a tattoo!", 1.6f)
                } else {
                    sim.player.money -= 45
                    sim.player.tattooIndex += 1
                    audio.playSound("pickup")
                    sim.saveNow()
                    sim.showToast("New Street Tattoo Inked! (-$45)", 1.8f)
                }
            }
            "gym_workout" -> {
                if (sim.player.money < 15) {
                    sim.showToast("Need $15 for Gym training!", 1.6f)
                } else {
                    sim.player.money -= 15
                    sim.player.gymLevel += 1
                    sim.player.maxHealth = minOf(150, sim.player.maxHealth + 10)
                    sim.player.health = sim.player.maxHealth
                    audio.playSound("pickup")
                    sim.saveNow()
                    sim.showToast("GYM LV ${sim.player.gymLevel}! Max HP: ${sim.player.maxHealth}", 2.0f)
                }
            }
            "buy_food" -> {
                if (sim.player.health >= sim.player.maxHealth) {
                    sim.showToast("Health already full!", 1.5f)
                } else if (sim.player.money < 5) {
                    sim.showToast("Need $5!", 1.5f)
                } else {
                    sim.player.money -= 5
                    sim.player.health = minOf(sim.player.maxHealth, sim.player.health + 20)
                    audio.playSound("pickup")
                    sim.saveNow()
                    sim.showToast("Ate Burger! +20 HP", 1.6f)
                }
            }
            "buy_property" -> {
                if (house in sim.player.ownedProperties) {
                    sim.showToast("Already owned! (+$75/day)", 1.7f)
                } else if (sim.player.money < 350) {
                    sim.showToast("Need $350 to buy this property!", 1.7f)
                } else {
                    sim.player.money -= 350
                    sim.player.ownedProperties.add(house)
                    audio.playSound("mission")
                    sim.saveNow()
                    sim.showToast("Bought ${house.displayName}! +$75/day", 2.2f)
                }
            }
            "buy_ammo" -> {
                if (sim.player.money < 10) {
                    sim.showToast("Need $10!", 1.6f)
                } else {
                    sim.player.money -= 10
                    sim.player.reserveAmmo += 35
                    audio.playSound("pickup")
                    sim.saveNow()
                    sim.showToast("Bought 35 Bullets! (-$10)", 1.7f)
                }
            }
            else -> {
                val weaponMap = mapOf(
                    "buy_gun" to (WeaponId.PISTOL to 24),
                    "buy_deagle" to (WeaponId.DEAGLE to 14),
                    "buy_smg" to (WeaponId.SMG to 64),
                    "buy_shotgun" to (WeaponId.SHOTGUN to 16),
                    "buy_rifle" to (WeaponId.AK47 to 45),
                    "buy_arx" to (WeaponId.ARX160 to 60),
                    "buy_sniper" to (WeaponId.SNIPER to 12)
                )
                val pair = weaponMap[hs.id] ?: return
                val (weapon, bonusAmmo) = pair
                if (sim.player.money < weapon.price) {
                    sim.showToast("Need $${weapon.price} for ${weapon.displayName}!", 1.8f)
                } else {
                    sim.player.money -= weapon.price
                    sim.player.ownedWeapons.add(weapon)
                    sim.player.equippedWeapon = weapon
                    sim.player.magAmmo[weapon] = weapon.magSize
                    sim.player.reserveAmmo += bonusAmmo
                    audio.playSound("pickup")
                    sim.saveNow()
                    sim.showToast("Bought ${weapon.displayName} + $bonusAmmo Ammo!", 2.1f)
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // SMARTPHONE ACTIONS
    // -------------------------------------------------------------------------
    fun callContact(contactId: String) {
        phoneOpen = false
        when (contactId) {
            "moira" -> {
                val curM = STORY_MISSIONS.getOrNull(currentMissionIndex)
                val msg = curM?.let { "Dom, M${it.id}: ${it.objective}. Follow the yellow GPS!" }
                    ?: "You own the whole city, Emperor Dom!"
                startDialogue(listOf(DialogueLine("MOIRA", "happy", msg), DialogueLine("DOM", "explain", "On it, Moira!")))
            }
            "tactical" -> startDialogue(listOf(DialogueLine("TACTICAL", "explain", "Training Yard is at (-85, -35). M16A1 & ARX-160 are unstoppable.")))
            "yennefer" -> startDialogue(listOf(DialogueLine("YENNEFER", "happy", "Come by my Boutique (38, -42) for fresh outfits and intel, Dom.")))
            "catalina" -> startDialogue(listOf(DialogueLine("CATALINA", "angry", "Meet me at East Pier (460, 28) if you want fast cars and danger.")))
            "avon" -> startDialogue(listOf(DialogueLine("AVON HERTZ", "explain", "My AI Tech Plaza (140, 120) is off limits.")))
            "peter" -> startDialogue(listOf(DialogueLine("PETER DREYFUSS", "angry", "Cross Ocean Highway into Neighbor City (1320, 0) if you dare.")))
            "dave" -> {
                if (sim.wantedStars > 0 && sim.player.money >= 150) {
                    sim.player.money -= 150
                    sim.clearWantedLevel()
                    if (currentMissionIndex == 4 && 4 !in missionsDone) completeStoryMission(4)
                    sim.saveNow()
                    startDialogue(listOf(DialogueLine("DAVE NORTON (FBI)", "explain", "Paid $150 quiet money. Police & SWAT are standing down!")))
                } else {
                    startDialogue(listOf(DialogueLine("DAVE NORTON (FBI)", "stop", "Stay clean at checkpoints! ($150 clears wanted stars).")))
                }
            }
            "smuggler" -> {
                if (sim.player.contrabandCount > 0 && sim.player.x > WorldConstants.NEIGHBOR_CITY_MIN_X - 40f) {
                    val payout = sim.player.contrabandCount * 220
                    sim.player.money += payout
                    sim.player.contrabandCount = 0
                    sim.player.inCar?.trunkContraband = false
                    audio.playSound("pickup")
                    sim.saveNow()
                    startDialogue(listOf(DialogueLine("SHADOW (SMUGGLER)", "happy", "Clean delivery past Dave's checkpoint! Here is +$$payout.")))
                } else if (sim.player.money >= 60) {
                    sim.player.money -= 60
                    sim.player.contrabandCount += 1
                    sim.player.inCar?.trunkContraband = true
                    audio.playSound("pickup")
                    sim.saveNow()
                    startDialogue(listOf(DialogueLine("SHADOW (SMUGGLER)", "explain", "Loaded contraband ($60). Cross Dave's checkpoint into Neighbor City & call me for +$220!")))
                } else {
                    startDialogue(listOf(DialogueLine("SHADOW (SMUGGLER)", "stop", "Need $60 for contraband pack.")))
                }
            }
        }
    }

    fun summonVehicle(spec: VehicleSpec) {
        if (sim.player.insideHouse != null) {
            sim.showToast("Go outside first to summon a vehicle!", 1.8f)
            return
        }
        val sx = sim.player.x + kotlin.math.sin(sim.player.yaw) * 4.8f
        val sz = sim.player.z + kotlin.math.cos(sim.player.yaw) * 4.8f
        val spawned = CarEntity(
            id = sim.allocEntityId(),
            type = spec.type,
            name = spec.name,
            x = sx,
            y = WorldMapBuilder.getGroundHeightAt(sx, sz),
            z = sz,
            yaw = sim.player.yaw,
            maxSpeed = spec.maxSpeed,
            colorHex = spec.colorHex,
            isMotorcycle = spec.isMotorcycle,
            isCrane = spec.isCrane
        )
        sim.cars.add(spawned)
        phoneOpen = false
        audio.playSound("car")
        sim.showToast("Summoned ${spec.name}!", 2.0f)
    }

    private fun formatGameClock(): String {
        val hh = (sim.gameHour.toInt() % 24).toString().padStart(2, '0')
        val mm = (((sim.gameHour % 1f) * 60f).toInt()).toString().padStart(2, '0')
        return "$hh:$mm"
    }
}
