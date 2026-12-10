package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.WorldConstants
import com.example.model.HudSnapshot
import com.example.model.InteriorType
import com.example.model.STORY_MISSIONS
import com.example.ui.theme.LumaCardDark
import com.example.ui.theme.LumaCyan
import com.example.ui.theme.LumaElectricBlue
import com.example.ui.theme.LumaGold
import com.example.ui.theme.LumaGreen
import com.example.ui.theme.LumaPanelDark
import com.example.ui.theme.LumaRed
import com.example.ui.theme.LumaSlate
import com.example.ui.theme.TekoFont

@Composable
fun FullMapAndMissionsScreen(
    snapshot: HudSnapshot,
    onSetWaypoint: (Float, Float) -> Unit,
    onClearWaypoint: () -> Unit,
    onJumpToMission: (Int) -> Unit,
    onOpenMainMenu: () -> Unit,
    onClose: () -> Unit
) {
    var zoom by remember { mutableFloatStateOf(0.24f) }
    var panWorldX by remember { mutableFloatStateOf(snapshot.playerX) }
    var panWorldZ by remember { mutableFloatStateOf(snapshot.playerZ) }
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }
    val acts = remember { STORY_MISSIONS.groupBy { it.act }.entries.toList() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF2040812))
            .safeDrawingPadding()
            .padding(10.dp)
            .testTag("full_map_screen")
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Left: Interactive Dual-City GPS Map
            Surface(
                modifier = Modifier
                    .weight(1.35f)
                    .fillMaxHeight(),
                color = LumaPanelDark,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, LumaElectricBlue.copy(alpha = 0.45f))
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .onSizeChanged { canvasSize = it }
                            .pointerInput(Unit) {
                                detectTransformGestures { _, pan, gestureZoom, _ ->
                                    zoom = (zoom * gestureZoom).coerceIn(0.12f, 1.4f)
                                    panWorldX = (panWorldX - pan.x / zoom).coerceIn(-1350f, 1700f)
                                    panWorldZ = (panWorldZ - pan.y / zoom).coerceIn(-550f, 550f)
                                }
                            }
                            .pointerInput(zoom, panWorldX, panWorldZ, canvasSize) {
                                detectTapGestures { offset ->
                                    val wx = panWorldX + (offset.x - canvasSize.width / 2f) / zoom
                                    val wz = panWorldZ + (offset.y - canvasSize.height / 2f) / zoom
                                    onSetWaypoint(wx, wz)
                                }
                            }
                            .testTag("full_map_canvas")
                    ) {
                        drawRect(Color(0xFF0A141D))
                        fun toScreen(wx: Float, wz: Float): Offset = Offset(
                            size.width / 2f + (wx - panWorldX) * zoom,
                            size.height / 2f + (wz - panWorldZ) * zoom
                        )

                        // Districts: Village, Los Santos, Beach, Ocean, Neighbor City
                        val villageL = toScreen(-1300f, -200f)
                        val villageR = toScreen(-1040f, 200f)
                        drawRect(Color(0xFF1F2D22), villageL, Size(villageR.x - villageL.x, villageR.y - villageL.y))

                        val cityL = toScreen(-520f, -400f)
                        val cityR = toScreen(500f, 400f)
                        drawRect(Color(0xFF16221B), cityL, Size(cityR.x - cityL.x, cityR.y - cityL.y))

                        val oceanL = toScreen(WorldConstants.OCEAN_WATER_START_X, -450f)
                        val oceanR = toScreen(WorldConstants.OCEAN_WATER_END_X, 450f)
                        drawRect(Color(0xFF075985), oceanL, Size(oceanR.x - oceanL.x, oceanR.y - oceanL.y))

                        val neighL = toScreen(WorldConstants.NEIGHBOR_CITY_MIN_X, -380f)
                        val neighR = toScreen(WorldConstants.NEIGHBOR_CITY_MAX_X, 380f)
                        drawRect(Color(0xFF271B1E), neighL, Size(neighR.x - neighL.x, neighR.y - neighR.y))

                        // Highway & Road Grid
                        val hwyStart = toScreen(-1300f, 0f)
                        val hwyEnd = toScreen(1660f, 0f)
                        drawLine(Color(0xFF475569), hwyStart, hwyEnd, strokeWidth = (28f * zoom).coerceAtLeast(3f))
                        for (gx in -480..480 step 240) {
                            drawLine(Color(0xFF334155), toScreen(gx.toFloat(), -380f), toScreen(gx.toFloat(), 380f), strokeWidth = (18f * zoom).coerceAtLeast(2f))
                        }
                        for (gz in -240..240 step 240) {
                            drawLine(Color(0xFF334155), toScreen(-500f, gz.toFloat()), toScreen(500f, gz.toFloat()), strokeWidth = (18f * zoom).coerceAtLeast(2f))
                        }

                        // Interior Buildings
                        InteriorType.entries.forEach { b ->
                            val pos = toScreen(b.doorX, b.doorZ)
                            drawCircle(Color(b.accentHex), radius = 7f, center = pos)
                        }

                        // GPS Route
                        if (snapshot.gpsRoutePoints.size >= 2) {
                            val path = Path()
                            snapshot.gpsRoutePoints.forEachIndexed { idx, (rx, rz) ->
                                val p = toScreen(rx, rz)
                                if (idx == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
                            }
                            drawPath(path, LumaGold, style = Stroke(width = 4f))
                        }

                        // Mission Marker
                        if (snapshot.missionTargetX != null && snapshot.missionTargetZ != null) {
                            val mp = toScreen(snapshot.missionTargetX, snapshot.missionTargetZ)
                            drawCircle(LumaGold, radius = 9f, center = mp)
                            drawCircle(Color.Black, radius = 4f, center = mp)
                        }

                        // Custom Waypoint Pin
                        if (snapshot.waypointX != null && snapshot.waypointZ != null) {
                            val wp = toScreen(snapshot.waypointX, snapshot.waypointZ)
                            drawCircle(LumaRed, radius = 9f, center = wp)
                        }

                        // Player Position
                        val pp = toScreen(snapshot.playerX, snapshot.playerZ)
                        drawCircle(Color.White, radius = 8f, center = pp)
                        drawCircle(LumaElectricBlue, radius = 5f, center = pp)
                    }

                    // Top Map Header + Controls
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .fillMaxWidth()
                            .background(Color(0xCC060A14))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("LUMA V GPS · TAP MAP TO PIN", color = LumaGold, fontFamily = TekoFont, fontSize = 20.sp)
                            Text("Luma Village (-1200) · Los Santos (0) · Pacific Ocean · Neighbor City (1320)", color = LumaSlate, fontSize = 9.sp)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { zoom = (zoom * 1.3f).coerceAtMost(1.4f) },
                                modifier = Modifier.testTag("map_zoom_in")
                            ) { Icon(Icons.Default.Add, contentDescription = "Zoom in", tint = Color.White) }
                            IconButton(
                                onClick = { zoom = (zoom / 1.3f).coerceAtLeast(0.12f) },
                                modifier = Modifier.testTag("map_zoom_out")
                            ) { Icon(Icons.Default.Remove, contentDescription = "Zoom out", tint = Color.White) }
                            IconButton(
                                onClick = {
                                    panWorldX = snapshot.playerX
                                    panWorldZ = snapshot.playerZ
                                },
                                modifier = Modifier.testTag("map_center_player")
                            ) { Icon(Icons.Default.MyLocation, contentDescription = "Center on Dom", tint = LumaCyan) }
                        }
                    }

                    // Bottom Map Bar
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .background(Color(0xCC060A14))
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onClearWaypoint,
                            modifier = Modifier.height(40.dp).testTag("map_clear_pin_button"),
                            border = BorderStroke(1.dp, LumaRed.copy(alpha = 0.6f))
                        ) { Text("CLEAR PIN", color = LumaRed, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                        OutlinedButton(
                            onClick = onOpenMainMenu,
                            modifier = Modifier.height(40.dp).testTag("map_main_menu_button")
                        ) { Text("MAIN MENU", color = Color.White, fontSize = 11.sp) }
                        Spacer(Modifier.weight(1f))
                        Button(
                            onClick = onClose,
                            colors = ButtonDefaults.buttonColors(containerColor = LumaGold, contentColor = Color.Black),
                            modifier = Modifier.height(40.dp).testTag("map_close_button")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("CLOSE", fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                        }
                    }
                }
            }

            // Right: 84-Mission 9-Act Story Drawer
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                color = LumaPanelDark,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, LumaGold.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("84 STORY MISSIONS", color = LumaGold, fontFamily = TekoFont, fontSize = 22.sp)
                            Text("Rank: ${snapshot.titleRank} · ${snapshot.missionsDone.size}/84 Done", color = LumaSlate, fontSize = 10.sp)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().testTag("mission_tracker_list"),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(bottom = 12.dp)
                    ) {
                        acts.forEach { (actTitle, missions) ->
                            item(key = "header_$actTitle") {
                                Text(
                                    text = actTitle.uppercase(),
                                    color = LumaCyan,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                                )
                            }
                            items(missions, key = { it.id }) { m ->
                                val idx = m.id - 1
                                val done = idx in snapshot.missionsDone
                                val active = idx == snapshot.currentMissionIndex && !snapshot.freeRoamMode
                                Surface(
                                    color = when {
                                        active -> Color(0x33FACC15)
                                        done -> Color(0x224ADE80)
                                        else -> LumaCardDark.copy(alpha = 0.72f)
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, if (active) LumaGold else Color.White.copy(alpha = 0.1f))
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "M${m.id}: ${m.title}",
                                                color = if (done) LumaGreen else Color.White,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = m.objective,
                                                color = LumaSlate,
                                                fontSize = 10.sp,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "Reward: ${m.rewardText}",
                                                color = LumaGold,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Button(
                                            onClick = { onJumpToMission(idx) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (active) LumaGold else LumaElectricBlue,
                                                contentColor = if (active) Color.Black else Color.White
                                            ),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.height(36.dp).testTag("mission_play_${m.id}")
                                        ) {
                                            Text(if (done) "REPLAY" else if (active) "TRACK" else "PLAY", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
