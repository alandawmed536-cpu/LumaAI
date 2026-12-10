package com.example

import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.engine.LumaGLSurfaceView
import com.example.model.ScreenPhase
import com.example.ui.screens.FadeOverlay
import com.example.ui.screens.FullMapAndMissionsScreen
import com.example.ui.screens.HudOverlay
import com.example.ui.screens.LoadingScreen
import com.example.ui.screens.LogoIntroScreen
import com.example.ui.screens.MainMenuOverlay
import com.example.ui.screens.SmartphoneOverlay
import com.example.ui.screens.WeaponWheelOverlay
import com.example.ui.theme.Luma8Theme
import com.example.viewmodel.GameViewModel

class MainActivity : ComponentActivity() {

    private val gameViewModel: GameViewModel by viewModels()
    private val pressedKeys = mutableSetOf<Int>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureImmersiveMode()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        setContent {
            Luma8Theme {
                LumaAppRoot(viewModel = gameViewModel)
            }
        }
    }

    private fun configureImmersiveMode() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        val snap = gameViewModel.hudState.value
        if (snap.phase == ScreenPhase.LOGO_INTRO) {
            gameViewModel.skipLogoIntro()
            return true
        }
        pressedKeys.add(keyCode)
        syncKeyboardAxes()

        if (event?.repeatCount == 0) {
            when (keyCode) {
                KeyEvent.KEYCODE_SPACE -> {
                    gameViewModel.queueJump()
                    gameViewModel.setSwimUp(true)
                }
                KeyEvent.KEYCODE_F -> gameViewModel.queueCarToggle()
                KeyEvent.KEYCODE_E, KeyEvent.KEYCODE_ENTER -> {
                    if (snap.dialogueActive) gameViewModel.advanceDialogue() else gameViewModel.queueInteract()
                }
                KeyEvent.KEYCODE_R -> gameViewModel.queueReload()
                KeyEvent.KEYCODE_H -> gameViewModel.queueHorn()
                KeyEvent.KEYCODE_M -> gameViewModel.toggleMap(!snap.mapOpen)
                KeyEvent.KEYCODE_P -> gameViewModel.togglePhone(!snap.phoneOpen)
                KeyEvent.KEYCODE_TAB -> gameViewModel.toggleWeaponWheel(!snap.weaponWheelOpen)
                KeyEvent.KEYCODE_K -> gameViewModel.queueHandsUp()
                KeyEvent.KEYCODE_B -> gameViewModel.queueBribe()
                KeyEvent.KEYCODE_J -> gameViewModel.setShoot(true)
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        pressedKeys.remove(keyCode)
        syncKeyboardAxes()
        when (keyCode) {
            KeyEvent.KEYCODE_SPACE -> gameViewModel.setSwimUp(false)
            KeyEvent.KEYCODE_J -> gameViewModel.setShoot(false)
        }
        return super.onKeyUp(keyCode, event)
    }

    private fun syncKeyboardAxes() {
        var x = 0f
        var y = 0f
        if (KeyEvent.KEYCODE_A in pressedKeys || KeyEvent.KEYCODE_DPAD_LEFT in pressedKeys) x -= 1f
        if (KeyEvent.KEYCODE_D in pressedKeys || KeyEvent.KEYCODE_DPAD_RIGHT in pressedKeys) x += 1f
        if (KeyEvent.KEYCODE_W in pressedKeys || KeyEvent.KEYCODE_DPAD_UP in pressedKeys) y -= 1f
        if (KeyEvent.KEYCODE_S in pressedKeys || KeyEvent.KEYCODE_DPAD_DOWN in pressedKeys) y += 1f
        gameViewModel.setJoystick(x, y)
        gameViewModel.setSprint(KeyEvent.KEYCODE_SHIFT_LEFT in pressedKeys || KeyEvent.KEYCODE_SHIFT_RIGHT in pressedKeys)
        val crouch = KeyEvent.KEYCODE_C in pressedKeys || KeyEvent.KEYCODE_CTRL_LEFT in pressedKeys
        gameViewModel.setCrouch(crouch)
        gameViewModel.setDiveDown(crouch)
    }
}

@Composable
private fun LumaAppRoot(viewModel: GameViewModel) {
    val snapshot by viewModel.hudState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    var glViewRef: LumaGLSurfaceView? = null

    BackHandler(enabled = snapshot.phase == ScreenPhase.PLAYING || snapshot.settingsOpen) {
        if (!viewModel.handleBackPressed() && snapshot.phase == ScreenPhase.PLAYING) {
            viewModel.openMainMenu()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                LumaGLSurfaceView(
                    context = ctx,
                    simulation = viewModel.simulation,
                    onPhotoCaptured = viewModel::onPhotoCaptured
                ).also { view ->
                    glViewRef = view
                    viewModel.glRendererRef = view.renderer
                }
            }
        )

        DisposableEffect(lifecycleOwner) {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> glViewRef?.onResume()
                    Lifecycle.Event.ON_PAUSE -> {
                        glViewRef?.onPause()
                        viewModel.simulation.enqueueAction { viewModel.simulation.saveNow() }
                    }
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
            }
        }

        when (snapshot.phase) {
            ScreenPhase.LOGO_INTRO -> {
                LogoIntroScreen(
                    snapshot = snapshot,
                    onSkip = viewModel::skipLogoIntro
                )
            }
            ScreenPhase.MAIN_MENU -> {
                MainMenuOverlay(
                    snapshot = snapshot,
                    onStartStory = viewModel::startStoryMode,
                    onStartFreeRoam = viewModel::startFreeRoam,
                    onToggleSettings = viewModel::toggleSettings,
                    onUpdateSettings = viewModel::updateSettings
                )
            }
            ScreenPhase.LOADING -> {
                LoadingScreen(snapshot = snapshot)
            }
            ScreenPhase.PLAYING -> {
                HudOverlay(
                    snapshot = snapshot,
                    onJoystickMove = viewModel::setJoystick,
                    onSprintChange = viewModel::setSprint,
                    onCrouchChange = viewModel::setCrouch,
                    onAimChange = viewModel::setAim,
                    onShootChange = viewModel::setShoot,
                    onSwimUpChange = viewModel::setSwimUp,
                    onDiveDownChange = viewModel::setDiveDown,
                    onJump = viewModel::queueJump,
                    onPunch = viewModel::queuePunch,
                    onCarToggle = viewModel::queueCarToggle,
                    onInteract = viewModel::queueInteract,
                    onReload = viewModel::queueReload,
                    onHorn = viewModel::queueHorn,
                    onHandsUp = viewModel::queueHandsUp,
                    onBribe = viewModel::queueBribe,
                    onOpenWeaponWheel = { viewModel.toggleWeaponWheel(true) },
                    onOpenMap = { viewModel.toggleMap(true) },
                    onOpenPhone = { viewModel.togglePhone(true) },
                    onCycleRadio = viewModel::cycleRadio,
                    onCycleWeather = viewModel::cycleWeather,
                    onUpdateSettings = viewModel::updateSettings,
                    onAdvanceDialogue = viewModel::advanceDialogue,
                    onOpenMainMenu = viewModel::openMainMenu
                )

                if (snapshot.weaponWheelOpen) {
                    WeaponWheelOverlay(
                        snapshot = snapshot,
                        onSelectWeapon = viewModel::equipWeapon,
                        onClose = { viewModel.toggleWeaponWheel(false) }
                    )
                }

                if (snapshot.mapOpen) {
                    FullMapAndMissionsScreen(
                        snapshot = snapshot,
                        onSetWaypoint = viewModel::setWaypoint,
                        onClearWaypoint = viewModel::clearWaypoint,
                        onJumpToMission = viewModel::jumpToMission,
                        onOpenMainMenu = viewModel::openMainMenu,
                        onClose = { viewModel.toggleMap(false) }
                    )
                }

                if (snapshot.phoneOpen) {
                    SmartphoneOverlay(
                        snapshot = snapshot,
                        onOpenApp = viewModel::openPhoneApp,
                        onCallContact = viewModel::callContact,
                        onAnswerCall = viewModel::answerIncomingCall,
                        onDeclineCall = viewModel::declineIncomingCall,
                        onSummonVehicle = viewModel::summonVehicle,
                        onCapturePhoto = viewModel::requestCameraCapture,
                        onSelectRadio = viewModel::selectRadioStation,
                        onOpenMap = { viewModel.toggleMap(true) },
                        onCycleWeather = viewModel::cycleWeather,
                        onOpenMainMenu = viewModel::openMainMenu,
                        onClose = { viewModel.togglePhone(false) }
                    )
                }
            }
        }

        FadeOverlay(
            visible = snapshot.fadeVisible,
            caption = snapshot.fadeCaption
        )
    }
}
