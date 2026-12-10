package com.example.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.HudSnapshot
import com.example.model.PHONE_CONTACTS
import com.example.model.PhoneApp
import com.example.model.RADIO_STATIONS
import com.example.model.VEHICLE_CATALOG
import com.example.model.VehicleSpec
import com.example.ui.theme.LumaCardDark
import com.example.ui.theme.LumaCyan
import com.example.ui.theme.LumaElectricBlue
import com.example.ui.theme.LumaGold
import com.example.ui.theme.LumaGreen
import com.example.ui.theme.LumaRed
import com.example.ui.theme.LumaSlate

@Composable
fun SmartphoneOverlay(
    snapshot: HudSnapshot,
    onOpenApp: (PhoneApp) -> Unit,
    onCallContact: (String) -> Unit,
    onAnswerCall: () -> Unit,
    onDeclineCall: () -> Unit,
    onSummonVehicle: (VehicleSpec) -> Unit,
    onCapturePhoto: () -> Unit,
    onSelectRadio: (Int) -> Unit,
    onOpenMap: () -> Unit,
    onCycleWeather: () -> Unit,
    onOpenMainMenu: () -> Unit,
    onClose: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(16.dp)
            .testTag("smartphone_overlay"),
        contentAlignment = Alignment.BottomEnd
    ) {
        Surface(
            modifier = Modifier
                .size(width = 300.dp, height = 430.dp),
            shape = RoundedCornerShape(26.dp),
            color = Color(0xF50B1120),
            border = BorderStroke(3.dp, Color(0xFF334155))
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Status Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF060A14))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("LUMA-OS", color = LumaGold, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (snapshot.phoneApp != PhoneApp.HOME && snapshot.phoneApp != PhoneApp.INCOMING) {
                            IconButton(
                                onClick = { onOpenApp(PhoneApp.HOME) },
                                modifier = Modifier.size(28.dp).testTag("phone_back_home")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.size(28.dp).testTag("phone_close_button")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close phone", tint = LumaSlate, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                // Body
                Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(12.dp)) {
                    when (snapshot.phoneApp) {
                        PhoneApp.INCOMING -> IncomingCallView(
                            callerName = snapshot.incomingCall?.callerName ?: "Moira",
                            callerRole = snapshot.incomingCall?.callerRole ?: "Calling...",
                            onAnswer = onAnswerCall,
                            onDecline = onDeclineCall
                        )
                        PhoneApp.HOME -> PhoneHomeGrid(
                            unreadCount = snapshot.phoneUnreadCount,
                            onOpenApp = onOpenApp,
                            onOpenMap = onOpenMap,
                            onCycleWeather = onCycleWeather,
                            onOpenMainMenu = onOpenMainMenu
                        )
                        PhoneApp.CONTACTS -> ContactsList(onCallContact = onCallContact)
                        PhoneApp.MESSAGES -> MessagesList(snapshot = snapshot)
                        PhoneApp.GARAGE -> GarageVehicleList(onSummonVehicle = onSummonVehicle)
                        PhoneApp.CAMERA -> CameraGalleryView(
                            galleryPaths = snapshot.galleryPaths,
                            onCapturePhoto = onCapturePhoto
                        )
                        PhoneApp.MUSIC -> RadioSelectorView(
                            activeStation = snapshot.radioIndex,
                            onSelectStation = onSelectRadio
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IncomingCallView(
    callerName: String,
    callerRole: String,
    onAnswer: () -> Unit,
    onDecline: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier.size(68.dp).background(LumaElectricBlue, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(callerName.take(1), color = Color.White, fontWeight = FontWeight.Black, fontSize = 30.sp)
            }
            Spacer(Modifier.height(10.dp))
            Text(callerName, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
            Text(callerRole, color = LumaGold, fontSize = 12.sp)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            Button(
                onClick = onDecline,
                colors = ButtonDefaults.buttonColors(containerColor = LumaRed),
                shape = CircleShape,
                modifier = Modifier.size(62.dp).testTag("phone_decline_call"),
                contentPadding = PaddingValues(0.dp)
            ) { Icon(Icons.Default.CallEnd, contentDescription = "Decline") }

            Button(
                onClick = onAnswer,
                colors = ButtonDefaults.buttonColors(containerColor = LumaGreen, contentColor = Color.Black),
                shape = CircleShape,
                modifier = Modifier.size(62.dp).testTag("phone_answer_call"),
                contentPadding = PaddingValues(0.dp)
            ) { Icon(Icons.Default.Call, contentDescription = "Answer") }
        }
    }
}

@Composable
private fun PhoneHomeGrid(
    unreadCount: Int,
    onOpenApp: (PhoneApp) -> Unit,
    onOpenMap: () -> Unit,
    onCycleWeather: () -> Unit,
    onOpenMainMenu: () -> Unit
) {
    val apps = listOf(
        Triple("Contacts", Icons.Default.Contacts, Color(0xFF2563EB)) to { onOpenApp(PhoneApp.CONTACTS) },
        Triple(if (unreadCount > 0) "Msgs ($unreadCount)" else "Messages", Icons.Default.Message, Color(0xFF16A34A)) to { onOpenApp(PhoneApp.MESSAGES) },
        Triple("Garage", Icons.Default.DirectionsCar, Color(0xFFF97316)) to { onOpenApp(PhoneApp.GARAGE) },
        Triple("GPS Map", Icons.Default.Map, Color(0xFFEAB308)) to onOpenMap,
        Triple("Camera", Icons.Default.CameraAlt, Color(0xFFEC4899)) to { onOpenApp(PhoneApp.CAMERA) },
        Triple("Radio", Icons.Default.MusicNote, Color(0xFF9333EA)) to { onOpenApp(PhoneApp.MUSIC) },
        Triple("Weather", Icons.Default.WbSunny, Color(0xFF06B6D4)) to onCycleWeather,
        Triple("Menu", Icons.Default.Home, Color(0xFF475569)) to onOpenMainMenu
    )
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(apps) { (meta, action) ->
            val (label, icon, tint) = meta
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    onClick = action,
                    color = tint,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.size(58.dp).testTag("phone_app_${label.lowercase().take(4)}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(26.dp))
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(label, color = Color.White, fontSize = 10.sp, maxLines = 1)
            }
        }
    }
}

@Composable
private fun ContactsList(onCallContact: (String) -> Unit) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(PHONE_CONTACTS, key = { it.id }) { c ->
            Surface(
                color = LumaCardDark,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier.size(34.dp).background(Color(c.colorHex), CircleShape),
                        contentAlignment = Alignment.Center
                    ) { Text(c.badge, color = Color.White, fontWeight = FontWeight.Black) }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(c.name, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(c.role, color = LumaSlate, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Button(
                        onClick = { onCallContact(c.id) },
                        colors = ButtonDefaults.buttonColors(containerColor = LumaGreen, contentColor = Color.Black),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        modifier = Modifier.height(34.dp).testTag("call_${c.id}")
                    ) { Text("CALL", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold) }
                }
            }
        }
    }
}

@Composable
private fun MessagesList(snapshot: HudSnapshot) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(snapshot.phoneMessages) { msg ->
            Surface(color = LumaCardDark, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(msg.from, color = LumaGold, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        Text(msg.time, color = LumaSlate, fontSize = 10.sp)
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(msg.text, color = Color.White, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun GarageVehicleList(onSummonVehicle: (VehicleSpec) -> Unit) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items(VEHICLE_CATALOG, key = { it.type }) { spec ->
            Surface(color = LumaCardDark, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(spec.name, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Top ${(spec.maxSpeed * 3.6f).toInt()} km/h", color = LumaCyan, fontSize = 10.sp)
                    }
                    Button(
                        onClick = { onSummonVehicle(spec) },
                        colors = ButtonDefaults.buttonColors(containerColor = LumaElectricBlue),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier.height(34.dp).testTag("summon_${spec.type}")
                    ) { Text("SPAWN", fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

@Composable
private fun CameraGalleryView(
    galleryPaths: List<String>,
    onCapturePhoto: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = onCapturePhoto,
            colors = ButtonDefaults.buttonColors(containerColor = LumaGold, contentColor = Color.Black),
            modifier = Modifier.fillMaxWidth().height(44.dp).testTag("phone_take_photo")
        ) {
            Icon(Icons.Default.CameraAlt, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("CAPTURE IN-GAME PHOTO", fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
        }
        Text("Gallery (${galleryPaths.size} Saved)", color = LumaSlate, fontSize = 11.sp)
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(galleryPaths) { path ->
                val bmp = remember(path) { BitmapFactory.decodeFile(path) }
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Captured photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.height(74.dp).fillMaxWidth().clip(RoundedCornerShape(8.dp))
                    )
                }
            }
        }
    }
}

@Composable
private fun RadioSelectorView(
    activeStation: Int,
    onSelectStation: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = { onSelectStation(-1) },
            colors = ButtonDefaults.buttonColors(
                containerColor = if (activeStation < 0) LumaGold else LumaCardDark,
                contentColor = if (activeStation < 0) Color.Black else Color.White
            ),
            modifier = Modifier.fillMaxWidth().height(42.dp)
        ) { Text("RADIO OFF", fontWeight = FontWeight.Bold) }

        RADIO_STATIONS.forEach { st ->
            val selected = activeStation == st.id
            Surface(
                onClick = { onSelectStation(st.id) },
                color = if (selected) LumaElectricBlue else LumaCardDark,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().testTag("radio_station_${st.id}")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(st.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(st.genre, color = LumaSlate, fontSize = 10.sp)
                    }
                    if (selected) Text("LIVE", color = LumaGold, fontWeight = FontWeight.Black, fontSize = 10.sp)
                }
            }
        }
    }
}
