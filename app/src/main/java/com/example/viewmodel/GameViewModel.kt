package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.GameAudioEngine
import com.example.data.GameRepository
import com.example.engine.GameSimulation
import com.example.engine.LumaGLRenderer
import com.example.model.GameSettings
import com.example.model.HudSnapshot
import com.example.model.PhoneApp
import com.example.model.RADIO_STATIONS
import com.example.model.VehicleSpec
import com.example.model.WeaponId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = GameRepository(application)
    private val audio = GameAudioEngine(application)
    val simulation = GameSimulation(repository, audio)

    val hudState: StateFlow<HudSnapshot> = simulation.hudSnapshot

    @Volatile
    var glRendererRef: LumaGLRenderer? = null

    fun onPhotoCaptured(bitmap: Bitmap) {
        viewModelScope.launch(Dispatchers.IO) {
            val savedPath = repository.saveCapturedPhoto(bitmap)
            bitmap.recycle()
            if (savedPath != null) {
                simulation.enqueueAction {
                    simulation.story.galleryPaths.add(0, savedPath)
                    if (simulation.story.galleryPaths.size > 16) {
                        simulation.story.galleryPaths.removeAt(simulation.story.galleryPaths.lastIndex)
                    }
                    audio.playSound("shutter")
                    simulation.showToast("Photo saved to Phone Gallery!", 2.0f)
                    simulation.saveNow()
                }
            }
        }
    }

    fun requestCameraCapture() {
        glRendererRef?.requestCapturePhoto = true
    }

    fun skipLogoIntro() = simulation.enqueueAction { simulation.skipLogoIntro() }

    fun startStoryMode(forceNew: Boolean) = simulation.enqueueAction {
        simulation.startStoryMode(forceNew)
    }

    fun startFreeRoam() = simulation.enqueueAction {
        simulation.startFreeRoam()
    }

    fun openMainMenu() = simulation.enqueueAction {
        simulation.openMainMenu()
    }

    fun toggleSettings(open: Boolean) = simulation.enqueueAction {
        simulation.settingsOpen = open
    }

    fun updateSettings(newSettings: GameSettings) = simulation.enqueueAction {
        simulation.updateSettings(newSettings)
    }

    fun setJoystick(x: Float, y: Float) {
        simulation.input.joyX = x.coerceIn(-1f, 1f)
        simulation.input.joyY = y.coerceIn(-1f, 1f)
    }

    fun setSprint(held: Boolean) {
        simulation.input.sprintHeld = held
    }

    fun setCrouch(held: Boolean) {
        simulation.input.crouchHeld = held
    }

    fun setAim(held: Boolean) {
        simulation.input.aimHeld = held
    }

    fun setShoot(held: Boolean) {
        simulation.input.shootHeld = held
    }

    fun setSwimUp(held: Boolean) {
        simulation.input.swimUpHeld = held
    }

    fun setDiveDown(held: Boolean) {
        simulation.input.diveDownHeld = held
    }

    fun queueJump() {
        simulation.input.jumpQueued = true
    }

    fun queuePunch() {
        simulation.input.punchQueued = true
    }

    fun queueCarToggle() {
        simulation.input.carToggleQueued = true
    }

    fun queueInteract() {
        simulation.input.interactQueued = true
    }

    fun queueReload() {
        simulation.input.reloadQueued = true
    }

    fun queueHorn() {
        simulation.input.hornQueued = true
    }

    fun queueHandsUp() {
        simulation.input.handsUpQueued = true
    }

    fun queueBribe() {
        simulation.input.bribeQueued = true
    }

    fun toggleWeaponWheel(open: Boolean) = simulation.enqueueAction {
        simulation.weaponWheelOpen = open
        if (open) {
            simulation.mapOpen = false
            simulation.story.phoneOpen = false
        }
    }

    fun equipWeapon(weapon: WeaponId) = simulation.enqueueAction {
        if (weapon in simulation.player.ownedWeapons) {
            simulation.player.equippedWeapon = weapon
            simulation.weaponWheelOpen = false
            audio.playSound("pickup")
            simulation.showToast("Equipped: ${weapon.displayName}", 1.4f)
            simulation.saveNow()
        } else {
            simulation.showToast("${weapon.displayName} Locked — Visit Gun Shop or Progress Story", 1.8f)
        }
    }

    fun toggleMap(open: Boolean) = simulation.enqueueAction {
        simulation.mapOpen = open
        if (open) {
            simulation.weaponWheelOpen = false
            simulation.story.phoneOpen = false
        }
    }

    fun setWaypoint(x: Float, z: Float) = simulation.enqueueAction {
        simulation.waypointX = x
        simulation.waypointZ = z
        audio.playSound("pickup")
        simulation.showToast("GPS Waypoint pinned (${x.toInt()}, ${z.toInt()})", 1.8f)
    }

    fun clearWaypoint() = simulation.enqueueAction {
        simulation.waypointX = null
        simulation.waypointZ = null
        simulation.showToast("GPS Pin cleared", 1.4f)
    }

    fun jumpToMission(index: Int) = simulation.enqueueAction {
        simulation.story.jumpToMission(index)
    }

    fun togglePhone(open: Boolean) = simulation.enqueueAction {
        simulation.story.phoneOpen = open
        if (open) {
            simulation.weaponWheelOpen = false
            simulation.mapOpen = false
            if (simulation.story.phoneApp == PhoneApp.MESSAGES) {
                simulation.story.unreadCount = 0
            }
        }
    }

    fun openPhoneApp(app: PhoneApp) = simulation.enqueueAction {
        simulation.story.phoneApp = app
        if (app == PhoneApp.MESSAGES) {
            simulation.story.unreadCount = 0
        }
    }

    fun callContact(contactId: String) = simulation.enqueueAction {
        simulation.story.callContact(contactId)
    }

    fun answerIncomingCall() = simulation.enqueueAction {
        simulation.story.answerIncomingCall()
    }

    fun declineIncomingCall() = simulation.enqueueAction {
        simulation.story.declineIncomingCall()
    }

    fun summonVehicle(spec: VehicleSpec) = simulation.enqueueAction {
        simulation.story.summonVehicle(spec)
    }

    fun cycleRadio() = simulation.enqueueAction {
        val next = if (simulation.radioIndex + 1 >= RADIO_STATIONS.size) -1 else simulation.radioIndex + 1
        simulation.radioIndex = next
        audio.setRadioStation(next)
        val label = RADIO_STATIONS.getOrNull(next)?.name ?: "RADIO OFF"
        simulation.showToast("Radio: $label", 1.6f)
    }

    fun selectRadioStation(index: Int) = simulation.enqueueAction {
        val clamped = if (index in RADIO_STATIONS.indices) index else -1
        simulation.radioIndex = clamped
        audio.setRadioStation(clamped)
        val label = RADIO_STATIONS.getOrNull(clamped)?.name ?: "RADIO OFF"
        simulation.showToast("Radio: $label", 1.6f)
    }

    fun cycleWeather() = simulation.enqueueAction {
        simulation.cycleWeather()
    }

    fun advanceDialogue() = simulation.enqueueAction {
        simulation.story.advanceDialogue()
    }

    fun handleBackPressed(): Boolean {
        val s = hudState.value
        return when {
            s.weaponWheelOpen -> {
                toggleWeaponWheel(false)
                true
            }
            s.mapOpen -> {
                toggleMap(false)
                true
            }
            s.phoneOpen -> {
                if (s.phoneApp != PhoneApp.HOME && s.phoneApp != PhoneApp.INCOMING) {
                    openPhoneApp(PhoneApp.HOME)
                } else {
                    togglePhone(false)
                }
                true
            }
            s.settingsOpen -> {
                toggleSettings(false)
                true
            }
            s.dialogueActive -> {
                advanceDialogue()
                true
            }
            else -> false
        }
    }

    override fun onCleared() {
        audio.release()
        super.onCleared()
    }
}
