package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.HudSnapshot
import com.example.model.WeaponId
import com.example.ui.theme.LumaGold
import com.example.ui.theme.LumaPanelDark
import com.example.ui.theme.LumaRed
import com.example.ui.theme.LumaSlate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun WeaponWheelOverlay(
    snapshot: HudSnapshot,
    onSelectWeapon: (WeaponId) -> Unit,
    onClose: () -> Unit
) {
    val weapons = WeaponId.entries
    val radiusDp = 136.dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xBD020617))
            .clickable(onClick = onClose)
            .testTag("weapon_wheel_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier.size(360.dp),
            contentAlignment = Alignment.Center
        ) {
            // Wheel ring guide
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.14f),
                    radius = size.minDimension * 0.38f,
                    style = Stroke(width = 4f)
                )
                val count = weapons.size
                for (i in 0 until count) {
                    val ang = ((i.toFloat() / count) * 2f * PI - PI / 2).toFloat()
                    val inner = Offset(center.x + cos(ang) * 75f, center.y + sin(ang) * 75f)
                    val outer = Offset(center.x + cos(ang) * (size.minDimension * 0.44f), center.y + sin(ang) * (size.minDimension * 0.44f))
                    drawLine(
                        color = Color.White.copy(alpha = 0.08f),
                        start = inner,
                        end = outer,
                        strokeWidth = 2f
                    )
                }
            }

            // 10 radial weapon slots
            weapons.forEachIndexed { idx, w ->
                val angle = ((idx.toFloat() / weapons.size) * 2f * PI - PI / 2).toFloat()
                val isOwned = w in snapshot.ownedWeapons
                val isSelected = w == snapshot.equippedWeapon
                val mag = snapshot.weaponAmmoMap[w] ?: 0
                val xOff = cos(angle) * radiusDp.value
                val yOff = sin(angle) * radiusDp.value

                Surface(
                    onClick = { onSelectWeapon(w) },
                    modifier = Modifier
                        .offset { IntOffset((xOff * density).roundToInt(), (yOff * density).roundToInt()) }
                        .size(width = 88.dp, height = 56.dp)
                        .testTag("weapon_slot_${w.name.lowercase()}"),
                    shape = RoundedCornerShape(12.dp),
                    color = when {
                        isSelected -> LumaGold
                        isOwned -> LumaPanelDark
                        else -> Color(0xAA0F172A)
                    },
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = when {
                            isSelected -> Color.White
                            isOwned -> LumaGold.copy(alpha = 0.45f)
                            else -> Color.White.copy(alpha = 0.12f)
                        }
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = w.displayName,
                            color = if (isSelected) Color.Black else if (isOwned) Color.White else LumaSlate,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp,
                            maxLines = 1
                        )
                        Text(
                            text = when {
                                !isOwned -> "LOCKED"
                                w.isMelee -> w.tag
                                else -> "$mag / ${snapshot.reserveAmmo}"
                            },
                            color = when {
                                isSelected -> Color(0xFF1E293B)
                                !isOwned -> LumaRed
                                else -> LumaGold
                            },
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }

            // Center preview hub
            Surface(
                modifier = Modifier.size(116.dp),
                shape = CircleShape,
                color = LumaPanelDark,
                border = BorderStroke(2.dp, LumaGold.copy(alpha = 0.65f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = snapshot.equippedWeapon.displayName.uppercase(),
                        color = LumaGold,
                        style = MaterialTheme.typography.titleMedium,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = snapshot.equippedWeapon.tag,
                        color = LumaSlate,
                        fontSize = 10.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = onClose,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier.height(30.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                    ) {
                        Text("DONE", color = Color.White, fontSize = 10.sp)
                    }
                }
            }
        }
    }
}
