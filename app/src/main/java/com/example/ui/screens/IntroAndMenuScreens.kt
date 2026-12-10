package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GameSettings
import com.example.model.GraphicsQuality
import com.example.model.HudSnapshot
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.LumaCardDark
import com.example.ui.theme.LumaCyan
import com.example.ui.theme.LumaElectricBlue
import com.example.ui.theme.LumaGold
import com.example.ui.theme.LumaPanelDark
import com.example.ui.theme.LumaSlate
import com.example.ui.theme.TekoFont
import kotlin.math.roundToInt

@Composable
fun LogoIntroScreen(
    snapshot: HudSnapshot,
    onSkip: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onSkip
            )
            .testTag("logo_intro_screen"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(24.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(104.dp)
                    .scale(0.65f + snapshot.logoProgress * 0.35f)
                    .background(LumaElectricBlue, RoundedCornerShape(14.dp))
                    .border(2.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "L",
                    color = Color.Black,
                    fontFamily = TekoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 72.sp,
                    lineHeight = 72.sp
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = snapshot.logoTypedTitle.ifEmpty { " " },
                color = Color.White,
                fontFamily = TekoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 36.sp,
                letterSpacing = 6.sp,
                textAlign = TextAlign.Center
            )

            AnimatedVisibility(
                visible = snapshot.logoShowSub,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Text(
                    text = "OPEN WORLD ENGINE · TAP TO SKIP",
                    color = LumaSlate,
                    style = MaterialTheme.typography.labelMedium,
                    letterSpacing = 2.sp,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}

@Composable
fun MainMenuOverlay(
    snapshot: HudSnapshot,
    onStartStory: (Boolean) -> Unit,
    onStartFreeRoam: () -> Unit,
    onToggleSettings: (Boolean) -> Unit,
    onUpdateSettings: (GameSettings) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xD9050A14),
                        Color(0xB8091224),
                        Color(0xEC030712)
                    )
                )
            )
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .testTag("main_menu_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 880.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Hero Title & Actions
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "LOS SANTOS · DUAL CITY · 84 MISSIONS",
                    color = LumaGold,
                    style = MaterialTheme.typography.labelMedium,
                    letterSpacing = 2.sp
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "LUMA V",
                        color = Color.White,
                        fontFamily = TekoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 54.sp,
                        lineHeight = 52.sp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "DOM EDITION",
                        color = LumaElectricBlue,
                        fontFamily = TekoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
                Text(
                    text = "Drive 1000km from Luma Village to Neighbor City, dive deep in the Pacific Ocean, wield 10 weapons, and conquer all 9 Story Acts.",
                    color = LumaSlate,
                    style = MaterialTheme.typography.bodyMedium
                )

                Spacer(modifier = Modifier.height(6.dp))

                Button(
                    onClick = { onStartStory(false) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("menu_story_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LumaGold,
                        contentColor = Color(0xFF0B1120)
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (snapshot.hasSavedStory) "CONTINUE STORY (M${snapshot.currentMissionIndex + 1}/84)" else "STORY MODE · PLAY",
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                if (snapshot.hasSavedStory) {
                    OutlinedButton(
                        onClick = { onStartStory(true) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("menu_new_story_button"),
                        border = BorderStroke(1.dp, LumaGold.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = LumaGold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("NEW STORY (REPLAY FROM M1)", color = LumaGold, fontWeight = FontWeight.Bold)
                    }
                }

                Button(
                    onClick = onStartFreeRoam,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("menu_free_roam_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LumaElectricBlue,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Explore, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("FREE ROAM · 19 VEHICLES · 10 WEAPONS", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = { onToggleSettings(!snapshot.settingsOpen) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("menu_settings_button"),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Settings, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (snapshot.settingsOpen) "HIDE SETTINGS" else "GRAPHICS & AUDIO SETTINGS",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Right Settings or Feature Card
            Surface(
                modifier = Modifier
                    .weight(0.95f)
                    .verticalScroll(rememberScrollState()),
                color = LumaPanelDark,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
            ) {
                if (snapshot.settingsOpen) {
                    SettingsPanelContent(
                        settings = snapshot.settings,
                        onUpdateSettings = onUpdateSettings
                    )
                } else {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "WORLD OVERVIEW",
                            color = LumaCyan,
                            style = MaterialTheme.typography.labelMedium,
                            letterSpacing = 1.5.sp
                        )
                        FeatureLine("Map Scale", "Luma Village (-1200) → Downtown → Ocean Hwy → Neighbor City")
                        FeatureLine("19 Vehicles", "BMW, Alfa GTAM, McLaren F1, Countach, Ducati, Crane & Taxi")
                        FeatureLine("10 Weapons", "Fists, Bat, Pistol, Deagle, SMG, Shotgun, M16A1, AK-47, ARX-160, Sniper")
                        FeatureLine("7 Interiors", "Safe House, Yennefer Boutique, Gun Shop, Burger, Gym, Mansion, PD")
                        FeatureLine("Ocean Diving", "Surface swim & deep -11m seabed salvage with O2 meter")
                    }
                }
            }
        }
    }
}

@Composable
private fun FeatureLine(title: String, detail: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(LumaCardDark.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(title, color = LumaGold, style = MaterialTheme.typography.labelMedium)
        Text(detail, color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodyMedium, fontSize = 12.sp)
    }
}

@Composable
private fun SettingsPanelContent(
    settings: GameSettings,
    onUpdateSettings: (GameSettings) -> Unit
) {
    Column(
        modifier = Modifier.padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "ENGINE SETTINGS",
            color = LumaGold,
            style = MaterialTheme.typography.headlineMedium
        )

        Text("Graphics Preset", color = LumaSlate, style = MaterialTheme.typography.labelMedium)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GraphicsQuality.entries.forEach { q ->
                val selected = settings.quality == q
                OutlinedButton(
                    onClick = { onUpdateSettings(settings.copy(quality = q)) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("settings_quality_${q.name.lowercase()}"),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (selected) LumaElectricBlue else Color.Transparent,
                        contentColor = Color.White
                    ),
                    border = BorderStroke(1.dp, if (selected) LumaElectricBlue else Color.White.copy(alpha = 0.25f))
                ) {
                    Text(q.label, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Text("Target FPS Cap", color = LumaSlate, style = MaterialTheme.typography.labelMedium)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(30, 45, 60, 120).forEach { cap ->
                val selected = settings.fpsCap == cap
                OutlinedButton(
                    onClick = { onUpdateSettings(settings.copy(fpsCap = cap)) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("settings_fps_$cap"),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (selected) LumaGold else Color.Transparent,
                        contentColor = if (selected) Color.Black else Color.White
                    ),
                    border = BorderStroke(1.dp, if (selected) LumaGold else Color.White.copy(alpha = 0.25f))
                ) {
                    Text("$cap", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        SettingsToggleRow(
            label = "Sound Effects, TTS Voices & Radio",
            checked = settings.soundEnabled,
            testTag = "settings_sound_switch"
        ) { onUpdateSettings(settings.copy(soundEnabled = it)) }

        SettingsToggleRow(
            label = "Dynamic Weather Rain Streaks",
            checked = settings.rainEnabled,
            testTag = "settings_rain_switch"
        ) { onUpdateSettings(settings.copy(rainEnabled = it)) }

        SettingsToggleRow(
            label = "Near Shadow Detail",
            checked = settings.shadowsEnabled,
            testTag = "settings_shadows_switch"
        ) { onUpdateSettings(settings.copy(shadowsEnabled = it)) }
    }
}

@Composable
private fun SettingsToggleRow(
    label: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(LumaCardDark.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = Color.White, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.Black,
                checkedTrackColor = LumaGold
            )
        )
    }
}

@Composable
fun LoadingScreen(snapshot: HudSnapshot) {
    val pct = (snapshot.loadingProgress * 100f).roundToInt().coerceIn(0, 100)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF030712),
                        Color(0xFF0A1428),
                        Color(0xFF02040A)
                    )
                )
            )
            .safeDrawingPadding()
            .padding(24.dp)
            .testTag("loading_screen")
    ) {
        // Stylized Los Santos & Pacific Skyline silhouette in background
        Canvas(modifier = Modifier.fillMaxSize()) {
            val heights = floatArrayOf(0.24f, 0.36f, 0.18f, 0.48f, 0.31f, 0.56f, 0.28f, 0.42f, 0.62f, 0.34f, 0.22f, 0.45f, 0.29f, 0.38f)
            val barW = size.width / heights.size
            heights.forEachIndexed { i, hFrac ->
                val bh = size.height * hFrac
                val x = i * barW
                drawRect(
                    color = if (i % 3 == 0) Color(0xFF0F1E38) else Color(0xFF0B1424),
                    topLeft = Offset(x, size.height - bh),
                    size = Size(barW + 2f, bh)
                )
                drawRect(
                    color = LumaElectricBlue.copy(alpha = 0.25f),
                    topLeft = Offset(x + barW * 0.22f, size.height - bh + 18f),
                    size = Size(barW * 0.5f, 4f)
                )
            }
            // Horizon ocean reflection glow
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, LumaElectricBlue.copy(alpha = 0.16f)),
                    startY = size.height * 0.65f,
                    endY = size.height
                )
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .widthIn(max = 620.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .background(LumaElectricBlue, RoundedCornerShape(12.dp))
                        .border(1.5.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("L", color = Color.Black, fontFamily = TekoFont, fontWeight = FontWeight.Bold, fontSize = 38.sp)
                }
                Column {
                    Text(
                        text = if (snapshot.freeRoamMode) "LOADING FREE ROAM WORLD" else "LOADING STORY · LUMA V",
                        color = LumaGold,
                        style = MaterialTheme.typography.labelMedium,
                        letterSpacing = 2.sp
                    )
                    Text(
                        text = "LOS SANTOS · PACIFIC · NEIGHBOR CITY",
                        color = Color.White,
                        fontFamily = TekoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 32.sp,
                        lineHeight = 32.sp
                    )
                }
            }

            Surface(
                color = LumaPanelDark,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = snapshot.loadingStage,
                            color = Color.White,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "$pct%",
                            color = LumaGold,
                            fontFamily = JetBrainsMonoFont,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Glowing Progress Track
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .background(Color(0xFF0F172A), RoundedCornerShape(999.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(999.dp))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(snapshot.loadingProgress.coerceIn(0.02f, 1f))
                                .height(14.dp)
                                .background(
                                    Brush.horizontalGradient(listOf(LumaElectricBlue, LumaCyan, LumaGold)),
                                    RoundedCornerShape(999.dp)
                                )
                        )
                    }

                    if (snapshot.loadingTip.isNotBlank()) {
                        Text(
                            text = "TIP: ${snapshot.loadingTip}",
                            color = LumaSlate,
                            style = MaterialTheme.typography.bodyMedium,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FadeOverlay(visible: Boolean, caption: String?) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.94f))
                .testTag("fade_overlay"),
            contentAlignment = Alignment.Center
        ) {
            if (!caption.isNullOrBlank()) {
                Text(
                    text = caption.uppercase(),
                    color = LumaGold,
                    fontFamily = TekoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 36.sp,
                    letterSpacing = 3.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(24.dp)
                )
            }
        }
    }
}
