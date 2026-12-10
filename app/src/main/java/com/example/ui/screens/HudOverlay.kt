package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.WorldConstants
import com.example.model.GameSettings
import com.example.model.GraphicsQuality
import com.example.model.HudSnapshot
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.LumaCyan
import com.example.ui.theme.LumaElectricBlue
import com.example.ui.theme.LumaGold
import com.example.ui.theme.LumaGreen
import com.example.ui.theme.LumaPanelDark
import com.example.ui.theme.LumaRed
import com.example.ui.theme.LumaSlate
import com.example.ui.theme.TekoFont
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun HudOverlay(
    snapshot: HudSnapshot,
    onJoystickMove: (Float, Float) -> Unit,
    onSprintChange: (Boolean) -> Unit,
    onCrouchChange: (Boolean) -> Unit,
    onAimChange: (Boolean) -> Unit,
    onShootChange: (Boolean) -> Unit,
    onSwimUpChange: (Boolean) -> Unit,
    onDiveDownChange: (Boolean) -> Unit,
    onJump: () -> Unit,
    onPunch: () -> Unit,
    onCarToggle: () -> Unit,
    onInteract: () -> Unit,
    onReload: () -> Unit,
    onHorn: () -> Unit,
    onHandsUp: () -> Unit,
    onBribe: () -> Unit,
    onOpenWeaponWheel: () -> Unit,
    onOpenMap: () -> Unit,
    onOpenPhone: () -> Unit,
    onCycleRadio: () -> Unit,
    onCycleWeather: () -> Unit,
    onUpdateSettings: (GameSettings) -> Unit,
    onAdvanceDialogue: () -> Unit,
    onOpenMainMenu: () -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .testTag("hud_overlay")
    ) {
        val compactHeight = maxHeight < 420.dp

        // Underwater vignette when diving
        if (snapshot.isSubmerged) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color.Transparent, Color(0x660284C7), Color(0xAA0C4A6E))
                        )
                    )
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            // 1. TOP-LEFT STATUS HUD
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .widthIn(max = 265.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    color = LumaPanelDark,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "LUMA V · DOM",
                                color = Color.White,
                                fontFamily = TekoFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                            Text(
                                text = "$${snapshot.money}",
                                color = LumaGreen,
                                fontFamily = JetBrainsMonoFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }

                        // Health bar
                        LinearProgressIndicator(
                            progress = { (snapshot.health.toFloat() / snapshot.maxHealth.toFloat()).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = if (snapshot.health < 30) LumaRed else LumaGreen,
                            trackColor = Color.White.copy(alpha = 0.14f)
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = onOpenWeaponWheel,
                                color = Color.White.copy(alpha = 0.1f),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.testTag("hud_weapon_badge")
                            ) {
                                Text(
                                    text = if (snapshot.equippedWeapon.isMelee) {
                                        snapshot.equippedWeapon.displayName
                                    } else {
                                        "${snapshot.equippedWeapon.displayName} ${snapshot.magAmmo}/${snapshot.reserveAmmo}"
                                    },
                                    color = LumaGold,
                                    fontFamily = JetBrainsMonoFont,
                                    fontSize = 10.sp,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }

                            if (!snapshot.equippedWeapon.isMelee) {
                                Surface(
                                    onClick = onReload,
                                    color = LumaElectricBlue.copy(alpha = 0.25f),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.testTag("hud_reload_button")
                                ) {
                                    Text(
                                        text = "RLD",
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            Surface(
                                onClick = onCycleWeather,
                                color = Color.White.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.testTag("hud_weather_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                ) {
                                    Icon(
                                        Icons.Default.WbSunny,
                                        contentDescription = "Weather",
                                        tint = LumaGold,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = "${formatClock(snapshot.gameHour)} ${snapshot.weather.take(3).uppercase()}",
                                        color = Color.White,
                                        fontSize = 9.sp
                                    )
                                }
                            }
                        }

                        if (snapshot.isSwimming) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("O2 ${snapshot.depthLabel}", color = LumaCyan, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Text("${(snapshot.oxygenPct * 100).roundToInt()}%", color = LumaCyan, fontSize = 9.sp)
                            }
                            LinearProgressIndicator(
                                progress = { snapshot.oxygenPct },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = if (snapshot.oxygenPct < 0.28f) LumaRed else LumaCyan,
                                trackColor = Color.White.copy(alpha = 0.14f)
                            )
                        }

                        Spacer(modifier = Modifier.height(3.dp))

                        Text(
                            text = snapshot.missionHudText,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Wanted Stars Pill
                Surface(
                    color = if (snapshot.wantedStars > 0) Color(0xD97F1D1D) else LumaPanelDark,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (snapshot.wantedStars > 0) LumaRed else Color.White.copy(alpha = 0.12f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        for (i in 1..5) {
                            Icon(
                                Icons.Default.Star,
                                contentDescription = null,
                                tint = if (i <= snapshot.wantedStars) LumaGold else Color.White.copy(alpha = 0.18f),
                                modifier = Modifier.size(12.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = snapshot.wantedLabel,
                            color = if (snapshot.wantedStars > 0) Color.White else LumaSlate,
                            fontFamily = JetBrainsMonoFont,
                            fontSize = 9.sp
                        )
                    }
                }

                // L1 / L2 Shoulder Controls
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HoldShoulderButton(
                        label = if (snapshot.inCar) "L1 HORN" else "L1 AIM",
                        active = snapshot.isAiming,
                        testTag = "shoulder_l1",
                        onTap = { if (snapshot.inCar) onHorn() },
                        onHeldChange = { if (!snapshot.inCar) onAimChange(it) }
                    )
                    HoldShoulderButton(
                        label = if (snapshot.inCar) "L2 BRK" else "L2 DUCK",
                        active = snapshot.isCrouching,
                        testTag = "shoulder_l2",
                        onHeldChange = onCrouchChange
                    )
                }
            }

            // 2. TOP-CENTER FPS & GRAPHICS TELEMETRY
            Column(
                modifier = Modifier.align(Alignment.TopCenter),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    color = LumaPanelDark,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${snapshot.fps} FPS · ${snapshot.ramLabel}",
                            color = LumaGreen,
                            fontFamily = JetBrainsMonoFont,
                            fontSize = 10.sp
                        )
                        GraphicsQuality.entries.forEach { q ->
                            val selected = snapshot.settings.quality == q
                            Text(
                                text = q.label.take(3),
                                color = if (selected) Color.Black else LumaSlate,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .background(if (selected) LumaGold else Color.Transparent, RoundedCornerShape(4.dp))
                                    .clickable { onUpdateSettings(snapshot.settings.copy(quality = q)) }
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = snapshot.missionBannerVisible, enter = fadeIn(), exit = fadeOut()) {
                    Surface(
                        color = Color(0xE60B1120),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.5.dp, if (snapshot.missionBannerPassed) LumaGreen else LumaGold),
                        modifier = Modifier.widthIn(max = 360.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(snapshot.missionBannerTag, color = LumaGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text(snapshot.missionBannerTitle, color = Color.White, fontFamily = TekoFont, fontSize = 22.sp)
                            Text(snapshot.missionBannerSub, color = LumaSlate, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            // 3. TOP-RIGHT MINIMAP + R1/R2
            Column(
                modifier = Modifier.align(Alignment.TopEnd),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    onClick = onOpenMap,
                    color = LumaPanelDark,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.5.dp, LumaElectricBlue.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .size(width = if (compactHeight) 136.dp else 156.dp, height = if (compactHeight) 96.dp else 112.dp)
                        .testTag("hud_minimap_card")
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        MinimapCanvas(snapshot = snapshot, modifier = Modifier.fillMaxSize())
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .background(Color(0x99020617))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = snapshot.streetName,
                                color = Color.White,
                                fontSize = 9.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text("MAP", color = LumaGold, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HoldShoulderButton(
                        label = "R1 RUN",
                        active = snapshot.isSprinting,
                        testTag = "shoulder_r1",
                        onHeldChange = onSprintChange
                    )
                    Surface(
                        onClick = onOpenWeaponWheel,
                        color = LumaPanelDark,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, LumaGold.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("shoulder_r2_weapons")
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
                            Text("R2 WEAP", color = LumaGold, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }

            // Toast notification above dock
            AnimatedVisibility(
                visible = !snapshot.toastMessage.isNullOrBlank(),
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = if (snapshot.dialogueActive) 136.dp else 64.dp)
            ) {
                Surface(
                    color = Color(0xE60F172A),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, LumaGold.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = snapshot.toastMessage.orEmpty(),
                        color = LumaGold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }

            // 4. BOTTOM-LEFT VIRTUAL JOYSTICK
            VirtualJoystick(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 6.dp, bottom = 6.dp),
                onMove = onJoystickMove
            )

            // 5. BOTTOM-CENTER DIALOGUE OR DOCK
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = 460.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (snapshot.isCheckpointNearby) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onHandsUp,
                            colors = ButtonDefaults.buttonColors(containerColor = LumaElectricBlue),
                            modifier = Modifier
                                .height(42.dp)
                                .testTag("checkpoint_handsup_button"),
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) {
                            Text("HANDS UP", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = onBribe,
                            colors = ButtonDefaults.buttonColors(containerColor = LumaGold, contentColor = Color.Black),
                            modifier = Modifier
                                .height(42.dp)
                                .testTag("checkpoint_bribe_button"),
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) {
                            Text("BRIBE $150", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }

                snapshot.interactPrompt?.let { prompt ->
                    Button(
                        onClick = onInteract,
                        colors = ButtonDefaults.buttonColors(containerColor = LumaGold, contentColor = Color.Black),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .height(44.dp)
                            .testTag("hud_interact_button"),
                        contentPadding = PaddingValues(horizontal = 16.dp)
                    ) {
                        Text(prompt, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }

                if (snapshot.dialogueActive) {
                    Surface(
                        onClick = onAdvanceDialogue,
                        color = Color(0xEE0B1120),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, Color(snapshot.dialoguePortraitColor)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("hud_dialogue_box")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .background(Color(snapshot.dialoguePortraitColor), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = snapshot.dialogueSpeaker.take(1),
                                    color = Color.Black,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 18.sp
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = snapshot.dialogueSpeaker,
                                    color = Color(snapshot.dialoguePortraitColor),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 11.sp
                                )
                                Text(
                                    text = snapshot.dialogueText,
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp
                                )
                            }
                            Text("NEXT ▸", color = LumaGold, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    }
                }

                // Bottom Utility Dock
                Surface(
                    color = LumaPanelDark,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DockChip(
                            icon = Icons.Default.PhoneAndroid,
                            label = if (snapshot.phoneUnreadCount > 0) "PHONE (${snapshot.phoneUnreadCount})" else "PHONE",
                            highlight = snapshot.incomingCall != null,
                            testTag = "dock_phone_button",
                            onClick = onOpenPhone
                        )
                        DockChip(
                            icon = Icons.Default.Radio,
                            label = snapshot.radioStationName,
                            highlight = snapshot.radioIndex >= 0,
                            testTag = "dock_radio_button",
                            onClick = onCycleRadio
                        )
                        DockChip(
                            icon = Icons.Default.Map,
                            label = "MISSIONS",
                            highlight = false,
                            testTag = "dock_missions_button",
                            onClick = onOpenMap
                        )
                        DockChip(
                            icon = Icons.Default.Menu,
                            label = "MENU",
                            highlight = false,
                            testTag = "dock_menu_button",
                            onClick = onOpenMainMenu
                        )
                    }
                }
            }

            // 6. BOTTOM-RIGHT PS2 ACTION PAD & SWIM CONTROLS
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 6.dp, bottom = 6.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (snapshot.isSwimming) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HoldShoulderButton(
                            label = "SWIM UP",
                            active = false,
                            testTag = "swim_up_button",
                            onHeldChange = onSwimUpChange
                        )
                        HoldShoulderButton(
                            label = "DIVE ▼",
                            active = snapshot.isDiving,
                            testTag = "dive_down_button",
                            onHeldChange = onDiveDownChange
                        )
                    }
                }

                Ps2ActionPad(
                    inCar = snapshot.inCar,
                    onJump = onJump,
                    onPunch = onPunch,
                    onCarToggle = onCarToggle,
                    onShootChange = onShootChange
                )
            }
        }
    }
}

@Composable
private fun HoldShoulderButton(
    label: String,
    active: Boolean,
    testTag: String,
    onTap: () -> Unit = {},
    onHeldChange: (Boolean) -> Unit
) {
    Surface(
        color = if (active) LumaGold else LumaPanelDark,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, if (active) Color.White else Color.White.copy(alpha = 0.2f)),
        modifier = Modifier
            .height(34.dp)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        onHeldChange(true)
                        onTap()
                        tryAwaitRelease()
                        onHeldChange(false)
                    }
                )
            }
            .testTag(testTag)
    ) {
        Box(modifier = Modifier.padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
            Text(
                text = label,
                color = if (active) Color.Black else Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun DockChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    highlight: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = if (highlight) LumaGold else Color.White.copy(alpha = 0.08f),
        shape = RoundedCornerShape(999.dp),
        modifier = Modifier
            .height(36.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                icon,
                contentDescription = label,
                tint = if (highlight) Color.Black else Color.White,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                color = if (highlight) Color.Black else Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun VirtualJoystick(
    modifier: Modifier = Modifier,
    onMove: (Float, Float) -> Unit
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    val radiusPx = 110f

    Box(
        modifier = modifier
            .size(116.dp)
            .background(Color(0x550B1120), CircleShape)
            .border(1.5.dp, Color.White.copy(alpha = 0.25f), CircleShape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val center = Offset(size.width / 2f, size.height / 2f)
                    fun update(pos: Offset) {
                        val delta = pos - center
                        val dist = hypot(delta.x, delta.y)
                        val clamped = if (dist > radiusPx) {
                            Offset(delta.x / dist * radiusPx, delta.y / dist * radiusPx)
                        } else delta
                        knobOffset = clamped
                        onMove(clamped.x / radiusPx, clamped.y / radiusPx)
                    }
                    update(down.position)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        change.consume()
                        update(change.position)
                    }
                    knobOffset = Offset.Zero
                    onMove(0f, 0f)
                }
            }
            .testTag("virtual_joystick"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(knobOffset.x.roundToInt(), knobOffset.y.roundToInt()) }
                .size(48.dp)
                .background(LumaGold.copy(alpha = 0.85f), CircleShape)
                .border(2.dp, Color.White, CircleShape)
        )
    }
}

@Composable
private fun Ps2ActionPad(
    inCar: Boolean,
    onJump: () -> Unit,
    onPunch: () -> Unit,
    onCarToggle: () -> Unit,
    onShootChange: (Boolean) -> Unit
) {
    Box(
        modifier = Modifier
            .size(144.dp)
            .testTag("ps2_action_pad")
    ) {
        // Top: Triangle (Jump)
        ActionCircleButton(
            label = "△",
            sub = "JMP",
            color = Color(0xFF10B981),
            modifier = Modifier.align(Alignment.TopCenter),
            testTag = "ps2_jump_button",
            onClick = onJump
        )
        // Left: Square (Punch)
        ActionCircleButton(
            label = "□",
            sub = "HIT",
            color = Color(0xFFEC4899),
            modifier = Modifier.align(Alignment.CenterStart),
            testTag = "ps2_punch_button",
            onClick = onPunch
        )
        // Right: Circle (Hold to Shoot)
        Surface(
            color = Color(0xD9EF4444),
            shape = CircleShape,
            border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.7f)),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .size(50.dp)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            onShootChange(true)
                            tryAwaitRelease()
                            onShootChange(false)
                        }
                    )
                }
                .testTag("ps2_shoot_button")
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("○", color = Color.White, fontWeight = FontWeight.Black, fontSize = 15.sp, lineHeight = 15.sp)
                Text("FIRE", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
            }
        }
        // Bottom: Cross (Enter/Exit Car)
        ActionCircleButton(
            label = if (inCar) "OUT" else "✕",
            sub = "CAR",
            color = Color(0xFF3B82F6),
            modifier = Modifier.align(Alignment.BottomCenter),
            testTag = "ps2_car_button",
            onClick = onCarToggle
        )
    }
}

@Composable
private fun ActionCircleButton(
    label: String,
    sub: String,
    color: Color,
    modifier: Modifier = Modifier,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = color.copy(alpha = 0.86f),
        shape = CircleShape,
        border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.65f)),
        modifier = modifier
            .size(48.dp)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(label, color = Color.White, fontWeight = FontWeight.Black, fontSize = 14.sp, lineHeight = 14.sp)
            Text(sub, color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun MinimapCanvas(snapshot: HudSnapshot, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        drawRect(Color(0xFF142419))
        val scale = 0.45f
        fun toMini(wx: Float, wz: Float): Offset {
            return Offset(
                x = size.width / 2f + (wx - snapshot.playerX) * scale,
                y = size.height / 2f + (wz - snapshot.playerZ) * scale
            )
        }

        // Ocean zone
        val oceanLeft = toMini(WorldConstants.OCEAN_WATER_START_X, -500f).x
        val oceanRight = toMini(WorldConstants.OCEAN_WATER_END_X, 500f).x
        if (oceanRight > 0f && oceanLeft < size.width) {
            drawRect(
                color = Color(0xFF0369A1),
                topLeft = Offset(oceanLeft.coerceAtLeast(0f), 0f),
                size = Size((oceanRight - oceanLeft).coerceAtLeast(1f), size.height)
            )
        }

        // Main East-West Boulevard & Ocean Highway
        val roadY = toMini(snapshot.playerX, 0f).y
        if (roadY in -12f..(size.height + 12f)) {
            drawLine(
                color = Color(0xFF334155),
                start = Offset(0f, roadY),
                end = Offset(size.width, roadY),
                strokeWidth = 9f
            )
        }

        // GPS Route
        if (snapshot.gpsRoutePoints.size >= 2) {
            val path = Path()
            snapshot.gpsRoutePoints.forEachIndexed { idx, (rx, rz) ->
                val p = toMini(rx, rz)
                if (idx == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
            }
            drawPath(path = path, color = LumaGold, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.5f))
        }

        // NPC & police blips
        snapshot.minimapBlips.forEach { b ->
            val p = toMini(b.x, b.z)
            if (p.x in 0f..size.width && p.y in 0f..size.height) {
                drawCircle(Color(b.colorHex), radius = 3.5f, center = p)
            }
        }

        // Mission / Waypoint target
        val tx = snapshot.waypointX ?: snapshot.missionTargetX
        val tz = snapshot.waypointZ ?: snapshot.missionTargetZ
        if (tx != null && tz != null) {
            val tp = toMini(tx, tz)
            val clamped = Offset(
                tp.x.coerceIn(6f, size.width - 6f),
                tp.y.coerceIn(6f, size.height - 6f)
            )
            drawCircle(LumaGold, radius = 5.5f, center = clamped)
        }

        // Player arrow at center
        rotate(degrees = -snapshot.playerYaw * (180f / PI.toFloat()), pivot = Offset(size.width / 2f, size.height / 2f)) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val arrow = Path().apply {
                moveTo(cx, cy - 7f)
                lineTo(cx - 5f, cy + 5f)
                lineTo(cx, cy + 2f)
                lineTo(cx + 5f, cy + 5f)
                close()
            }
            drawPath(arrow, color = Color.White)
        }
    }
}

private fun formatClock(hour: Float): String {
    val h = (hour.toInt() % 24).toString().padStart(2, '0')
    val m = (((hour % 1f) * 60f).toInt()).toString().padStart(2, '0')
    return "$h:$m"
}
