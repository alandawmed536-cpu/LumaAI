package com.example.engine

import android.graphics.Bitmap
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.*

class LumaGLRenderer(
    private val simulation: GameSimulation,
    private val onPhotoCaptured: (Bitmap) -> Unit
) : GLSurfaceView.Renderer {

    @Volatile
    var requestCapturePhoto = false

    private var program = 0
    private var uMvpLoc = 0
    private var uModelLoc = 0
    private var uColorLoc = 0
    private var uLightDirLoc = 0
    private var uEmissiveLoc = 0
    private var uFogColorLoc = 0
    private var uFogDensityLoc = 0
    private var uUnderwaterLoc = 0

    private var cubeVbo = 0
    private var cubeCount = 0

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    private var viewWidth = 1280
    private var viewHeight = 720
    private var lastNanoTime = System.nanoTime()

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
        GLES30.glCullFace(GLES30.GL_BACK)
        program = buildShaderProgram()
        uMvpLoc = GLES30.glGetUniformLocation(program, "uMVP")
        uModelLoc = GLES30.glGetUniformLocation(program, "uModel")
        uColorLoc = GLES30.glGetUniformLocation(program, "uColor")
        uLightDirLoc = GLES30.glGetUniformLocation(program, "uLightDir")
        uEmissiveLoc = GLES30.glGetUniformLocation(program, "uEmissive")
        uFogColorLoc = GLES30.glGetUniformLocation(program, "uFogColor")
        uFogDensityLoc = GLES30.glGetUniformLocation(program, "uFogDensity")
        uUnderwaterLoc = GLES30.glGetUniformLocation(program, "uUnderwater")

        buildUnitCubeVbo()
        lastNanoTime = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewWidth = maxOf(1, width)
        viewHeight = maxOf(1, height)
        GLES30.glViewport(0, 0, viewWidth, viewHeight)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastNanoTime) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastNanoTime = now

        simulation.step(dt)

        val h = simulation.gameHour
        val isRain = simulation.weather == "rainy"
        val submerged = simulation.player.insideHouse == null && simulation.camY < WorldConstants.WATER_SURFACE_Y
        val skyColor = computeSkyColor(h, isRain, submerged)

        GLES30.glClearColor(skyColor[0], skyColor[1], skyColor[2], 1f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)

        val aspect = viewWidth.toFloat() / viewHeight.toFloat()
        Matrix.perspectiveM(projMatrix, 0, simulation.camFov, aspect, 0.4f, 650f)

        val lookY = if (simulation.player.inCar != null) simulation.player.y + 1.3f else simulation.player.y + 1.45f
        Matrix.setLookAtM(
            viewMatrix, 0,
            simulation.camX, simulation.camY, simulation.camZ,
            simulation.player.x, lookY, simulation.player.z,
            0f, 1f, 0f
        )
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        GLES30.glUseProgram(program)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, cubeVbo)
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, 24, 0)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, 24, 12)

        val sunAngle = ((h - 6f) / 12f) * PI.toFloat()
        GLES30.glUniform3f(uLightDirLoc, cos(sunAngle) * 0.6f, maxOf(0.35f, abs(sin(sunAngle))), 0.45f)
        GLES30.glUniform3f(uFogColorLoc, skyColor[0], skyColor[1], skyColor[2])
        GLES30.glUniform1f(uFogDensityLoc, if (submerged) 0.025f else if (isRain) 0.0024f else 0.0014f)
        GLES30.glUniform1f(uUnderwaterLoc, if (submerged) 1f else 0f)

        if (simulation.phase == com.example.model.ScreenPhase.MAIN_MENU ||
            simulation.phase == com.example.model.ScreenPhase.PLAYING
        ) {
            if (simulation.player.insideHouse != null) {
                renderInteriorRoom()
            } else {
                renderOutdoorWorld(isRain)
            }
        }

        if (requestCapturePhoto) {
            requestCapturePhoto = false
            captureCurrentFrame()?.let(onPhotoCaptured)
        }
    }

    private fun renderInteriorRoom() {
        val type = simulation.player.insideHouse ?: return
        // Floor
        drawBox(0f, -0.25f, 0f, 14f, 0.5f, 12f, 0x1E293B)
        // Walls
        drawBox(0f, 2.2f, -6f, 14f, 4.4f, 0.5f, 0x334155)
        drawBox(-7f, 2.2f, 0f, 0.5f, 4.4f, 12f, 0x334155)
        drawBox(7f, 2.2f, 0f, 0.5f, 4.4f, 12f, 0x334155)
        // Accent Neon Header
        drawBox(0f, 3.8f, -5.6f, 8f, 0.5f, 0.3f, type.accentHex, emissive = 0.8f)

        // Interactive Hotspots
        for (hs in simulation.story.getHotspotsForInterior(type)) {
            val col = if (hs.id == "exit") 0xEF4444 else type.accentHex
            drawBox(hs.x, 0.65f, hs.z, 1.4f, 1.3f, 1.1f, col)
            // Floating hotspot beacon
            val bob = 1.85f + sin(simulation.elapsedSec * 4f) * 0.12f
            drawBox(hs.x, bob, hs.z, 0.35f, 0.35f, 0.35f, 0xFACC15, yaw = simulation.elapsedSec * 2f, emissive = 0.9f)
        }

        // Player inside
        renderHumanoid(
            simulation.player.x,
            simulation.player.y,
            simulation.player.z,
            simulation.player.yaw,
            SHIRT_OUTFIT_COLORS[simulation.player.clothesColorIndex],
            PANTS_OUTFIT_COLORS[simulation.player.pantsColorIndex],
            simulation.player.walkPhase,
            hasWeapon = !simulation.player.equippedWeapon.isMelee
        )
    }

    private fun renderOutdoorWorld(isRain: Boolean) {
        val px = simulation.player.x
        val pz = simulation.player.z
        val cullDist = when (simulation.settings.quality) {
            com.example.model.GraphicsQuality.LOW -> 150f
            com.example.model.GraphicsQuality.MEDIUM -> 240f
            com.example.model.GraphicsQuality.HIGH -> 340f
        }

        // Ground & Ocean
        drawBox(px.coerceAtMost(260f), -0.5f, pz, 760f, 0.9f, 760f, 0x243B2A) // City grass/earth base
        if (px > 140f) {
            // Beach sand strip (x = 500..515)
            drawBox(507f, -0.35f, 0f, 18f, 0.7f, 900f, 0xFDE68A)
            // Ocean water & seabed (x = 510..1100)
            val swell = sin(simulation.elapsedSec * 1.5f) * 0.08f
            drawBox(805f, WorldConstants.WATER_SURFACE_Y - 0.15f + swell, 0f, 590f, 0.3f, 900f, 0x0284C7, emissive = 0.15f)
            drawBox(805f, -12.5f, 0f, 590f, 0.8f, 900f, 0x0E7490)
            // Ocean Highway Bridge at Z = 0
            drawBox(805f, 0f, 0f, 610f, 0.5f, 34f, 0x334155)
            drawBox(805f, 0.35f, 16.5f, 610f, 0.9f, 1.0f, 0x94A3B8)
            drawBox(805f, 0.35f, -16.5f, 610f, 0.9f, 1.0f, 0x94A3B8)
        }
        if (px > 750f) {
            drawBox(1370f, -0.5f, 0f, 620f, 0.9f, 800f, 0x27272A) // Neighbor City ground
        }

        // Main East-West Boulevard & Cross Roads
        drawBox(180f, -0.02f, 0f, 2960f, 0.06f, 34f, 0x1E293B) // Main E-W Asphalt
        drawBox(180f, 0.01f, 0f, 2960f, 0.04f, 0.8f, 0xFACC15, emissive = 0.25f) // Center yellow stripe
        for (rx in -480..480 step 240) {
            if (abs(rx - px) < cullDist + 140f) {
                drawBox(rx.toFloat(), -0.01f, 0f, 34f, 0.06f, 760f, 0x1E293B)
            }
        }
        for (rz in -240..240 step 240) {
            if (rz != 0 && abs(rz - pz) < cullDist + 140f) {
                drawBox(0f, -0.01f, rz.toFloat(), 980f, 0.06f, 34f, 0x1E293B)
            }
        }

        // Buildings
        for (b in WorldMapBuilder.buildings) {
            if (abs(b.x - px) > cullDist || abs(b.z - pz) > cullDist) continue
            drawBox(b.x, b.height * 0.5f, b.z, b.width, b.height, b.depth, b.colorHex)
            drawBox(b.x, b.height + 0.3f, b.z, b.width + 0.6f, 0.6f, b.depth + 0.6f, b.roofColorHex)
            if (b.interiorType != null) {
                // Glowing Door Marker
                drawBox(b.x, 1.5f, b.z + b.depth * 0.5f + 0.25f, 2.2f, 3.0f, 0.4f, b.interiorType.accentHex, emissive = 0.7f)
            }
        }

        // Trees
        for (t in WorldMapBuilder.trees) {
            if (abs(t.x - px) > cullDist * 0.8f || abs(t.z - pz) > cullDist * 0.8f) continue
            drawBox(t.x, 2.2f * t.scale, t.z, 0.7f, 4.4f * t.scale, 0.7f, 0x78350F)
            drawBox(t.x, 4.8f * t.scale, t.z, 3.0f * t.scale, 2.2f * t.scale, 3.0f * t.scale, 0x15803D)
        }

        // Street Lamps (glow at night)
        val isNight = simulation.gameHour >= 18.5f || simulation.gameHour < 6.0f
        for (l in WorldMapBuilder.lamps) {
            if (abs(l.x - px) > 130f || abs(l.z - pz) > 130f) continue
            drawBox(l.x, 3.0f, l.z, 0.25f, 6.0f, 0.25f, 0x475569)
            drawBox(l.x, 6.1f, l.z, 0.65f, 0.3f, 0.65f, 0xFEF08A, emissive = if (isNight) 0.95f else 0.1f)
        }

        // Vehicles
        for (c in simulation.cars) {
            if (abs(c.x - px) > cullDist || abs(c.z - pz) > cullDist) continue
            renderVehicle(c, isNight)
        }

        // NPCs
        for (n in simulation.npcs) {
            if (n.dead || !n.active) continue
            if (abs(n.x - px) > cullDist * 0.85f || abs(n.z - pz) > cullDist * 0.85f) continue
            if (n.role == NpcRole.TARGET) {
                drawBox(n.x, n.y + 1.5f, n.z, 1.2f, 2.2f, 0.35f, 0xFACC15, yaw = simulation.elapsedSec * 1.5f, emissive = 0.6f)
            } else {
                renderHumanoid(
                    n.x, n.y, n.z, n.yaw, n.shirtHex, n.pantsHex, n.walkPhase,
                    hasWeapon = n.role == NpcRole.POLICE || n.role == NpcRole.SWAT || n.role == NpcRole.MAFIA || n.role == NpcRole.ROBOT
                )
                if (n.role == NpcRole.STORY) {
                    drawBox(n.x, n.y + 2.5f + sin(simulation.elapsedSec * 3f) * 0.1f, n.z, 0.35f, 0.35f, 0.35f, 0x38BDF8, yaw = simulation.elapsedSec * 2f, emissive = 0.9f)
                }
            }
        }

        // Player (if on foot)
        if (simulation.player.inCar == null) {
            renderHumanoid(
                simulation.player.x,
                simulation.player.y,
                simulation.player.z,
                simulation.player.yaw,
                SHIRT_OUTFIT_COLORS[simulation.player.clothesColorIndex],
                PANTS_OUTFIT_COLORS[simulation.player.pantsColorIndex],
                simulation.player.walkPhase,
                hasWeapon = !simulation.player.equippedWeapon.isMelee,
                crouch = simulation.input.crouchHeld
            )
        }

        // Mission Beacon & Road GPS Chevrons
        val activeMission = if (!simulation.freeRoamMode) com.example.model.STORY_MISSIONS.getOrNull(simulation.story.currentMissionIndex) else null
        val tx = simulation.waypointX ?: activeMission?.targetX
        val tz = simulation.waypointZ ?: activeMission?.targetZ
        if (tx != null && tz != null) {
            val ty = WorldMapBuilder.getGroundHeightAt(tx, tz)
            drawBox(tx, ty + 3.4f + sin(simulation.elapsedSec * 3f) * 0.35f, tz, 1.2f, 1.2f, 1.2f, 0xFACC15, yaw = simulation.elapsedSec * 2.2f, emissive = 0.95f)
            drawBox(tx, ty + 0.12f, tz, 4.4f, 0.12f, 4.4f, 0xFACC15, emissive = 0.65f)
            // Road chevrons near player
            val route = WorldMapBuilder.buildRoadGpsRoute(px, pz, tx, tz)
            for (i in 0 until route.size - 1) {
                val (ax, az) = route[i]
                val (bx, bz) = route[i + 1]
                val len = hypot(bx - ax, bz - az)
                if (len < 3f) continue
                val yaw = atan2(bx - ax, bz - az)
                val steps = minOf(18, (len / 9f).toInt())
                for (s in 1..steps) {
                    val dist = s * 9f + ((simulation.elapsedSec * 5f) % 9f)
                    if (dist >= len) break
                    val gx = ax + ((bx - ax) / len) * dist
                    val gz = az + ((bz - az) / len) * dist
                    if (hypot(gx - px, gz - pz) < 95f) {
                        drawBox(gx, WorldMapBuilder.getGroundHeightAt(gx, gz) + 0.12f, gz, 0.9f, 0.08f, 2.2f, 0xFACC15, yaw = yaw, emissive = 0.85f)
                    }
                }
            }
        }

        // Bullets & Explosions
        for (b in simulation.bullets) {
            drawBox(b.x, b.y, b.z, 0.18f, 0.18f, 0.55f, if (b.fromPlayer) 0xFACC15 else 0xEF4444, yaw = atan2(b.vx, b.vz), emissive = 1.0f)
        }
        for (e in simulation.explosions) {
            val frac = (e.age / e.duration).coerceIn(0f, 1f)
            val sz = e.maxRadius * sin(frac * PI.toFloat())
            drawBox(e.x, e.y, e.z, sz, sz, sz, 0xF97316, yaw = frac * 4f, emissive = 0.95f)
        }

        // Rain streaks
        if (isRain && simulation.settings.rainEnabled) {
            val count = if (simulation.settings.quality == com.example.model.GraphicsQuality.HIGH) 40 else 20
            for (r in 0 until count) {
                val rx = px + (((r * 37) % 44) - 22)
                val rz = pz + (((r * 53) % 44) - 22)
                val ry = 18f - ((simulation.elapsedSec * 24f + r * 3.1f) % 18f)
                drawBox(rx, ry, rz, 0.05f, 1.3f, 0.05f, 0xBAE6FD, emissive = 0.5f)
            }
        }
    }

    private fun renderVehicle(c: CarEntity, isNight: Boolean) {
        if (c.isMotorcycle) {
            drawBox(c.x, c.y + 0.55f, c.z, 0.55f, 0.55f, 2.1f, c.colorHex, yaw = c.yaw)
            drawBox(c.x, c.y + 0.95f, c.z - 0.1f, 0.45f, 0.35f, 0.9f, 0x1E293B, yaw = c.yaw)
            // Front & rear wheels
            val wx = sin(c.yaw) * 0.78f
            val wz = cos(c.yaw) * 0.78f
            drawBox(c.x + wx, c.y + 0.34f, c.z + wz, 0.22f, 0.68f, 0.68f, 0x0F172A, yaw = c.yaw + c.steerAngle)
            drawBox(c.x - wx, c.y + 0.34f, c.z - wz, 0.24f, 0.68f, 0.68f, 0x0F172A, yaw = c.yaw)
        } else {
            val bodyH = if (c.isCrane) 1.3f else 0.72f
            val bodyW = if (c.isCrane) 2.3f else 1.95f
            val bodyL = if (c.isCrane) 5.6f else 4.4f
            drawBox(c.x, c.y + 0.58f, c.z, bodyW, bodyH, bodyL, c.colorHex, yaw = c.yaw)
            drawBox(c.x, c.y + 0.58f + bodyH * 0.65f, c.z - 0.2f, bodyW * 0.84f, 0.58f, bodyL * 0.48f, 0x0F172A, yaw = c.yaw)
            // Headlights
            val fx = sin(c.yaw) * (bodyL * 0.5f)
            val fz = cos(c.yaw) * (bodyL * 0.5f)
            val rx = cos(c.yaw) * (bodyW * 0.35f)
            val rz = -sin(c.yaw) * (bodyW * 0.35f)
            val hlEmissive = if (isNight || simulation.player.inCar === c) 0.95f else 0.25f
            drawBox(c.x + fx + rx, c.y + 0.62f, c.z + fz + rz, 0.32f, 0.2f, 0.14f, 0xFEF08A, yaw = c.yaw, emissive = hlEmissive)
            drawBox(c.x + fx - rx, c.y + 0.62f, c.z + fz - rz, 0.32f, 0.2f, 0.14f, 0xFEF08A, yaw = c.yaw, emissive = hlEmissive)
            // 4 Wheels
            for (side in floatArrayOf(-1f, 1f)) {
                for (end in floatArrayOf(-1.35f, 1.35f)) {
                    val wpx = c.x + sin(c.yaw) * end + cos(c.yaw) * side * (bodyW * 0.48f)
                    val wpz = c.z + cos(c.yaw) * end - sin(c.yaw) * side * (bodyW * 0.48f)
                    drawBox(wpx, c.y + 0.34f, wpz, 0.28f, 0.68f, 0.68f, 0x090D16, yaw = c.yaw + if (end > 0) c.steerAngle else 0f)
                }
            }
        }
    }

    private fun renderHumanoid(
        x: Float,
        y: Float,
        z: Float,
        yaw: Float,
        shirtHex: Int,
        pantsHex: Int,
        walkPhase: Float,
        hasWeapon: Boolean = false,
        crouch: Boolean = false
    ) {
        val hScale = if (crouch) 0.72f else 1f
        val swing = sin(walkPhase) * 0.24f
        val fwdX = sin(yaw)
        val fwdZ = cos(yaw)
        val rightX = cos(yaw)
        val rightZ = -sin(yaw)

        // Legs
        drawBox(x + rightX * 0.14f + fwdX * swing, y + 0.42f * hScale, z + rightZ * 0.14f + fwdZ * swing, 0.22f, 0.82f * hScale, 0.24f, pantsHex, yaw = yaw)
        drawBox(x - rightX * 0.14f - fwdX * swing, y + 0.42f * hScale, z - rightZ * 0.14f - fwdZ * swing, 0.22f, 0.82f * hScale, 0.24f, pantsHex, yaw = yaw)
        // Torso
        drawBox(x, y + 1.12f * hScale, z, 0.52f, 0.65f * hScale, 0.3f, shirtHex, yaw = yaw)
        // Arms
        drawBox(x + rightX * 0.36f - fwdX * swing, y + 1.1f * hScale, z + rightZ * 0.36f - fwdZ * swing, 0.18f, 0.58f * hScale, 0.18f, shirtHex, yaw = yaw)
        drawBox(x - rightX * 0.36f + fwdX * swing, y + 1.1f * hScale, z - rightZ * 0.36f + fwdZ * swing, 0.18f, 0.58f * hScale, 0.18f, shirtHex, yaw = yaw)
        // Head
        drawBox(x, y + 1.66f * hScale, z, 0.34f, 0.34f, 0.34f, 0xE2A784, yaw = yaw)
        // Weapon prop
        if (hasWeapon) {
            drawBox(x - rightX * 0.36f + fwdX * 0.42f, y + 1.12f * hScale, z - rightZ * 0.36f + fwdZ * 0.42f, 0.1f, 0.12f, 0.55f, 0x0F172A, yaw = yaw)
        }
    }

    private fun drawBox(
        x: Float,
        y: Float,
        z: Float,
        sx: Float,
        sy: Float,
        sz: Float,
        colorHex: Int,
        yaw: Float = 0f,
        emissive: Float = 0f
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        if (yaw != 0f) {
            Matrix.rotateM(modelMatrix, 0, yaw * (180f / PI.toFloat()), 0f, 1f, 0f)
        }
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

        GLES30.glUniformMatrix4fv(uMvpLoc, 1, false, mvpMatrix, 0)
        GLES30.glUniformMatrix4fv(uModelLoc, 1, false, modelMatrix, 0)
        val r = ((colorHex shr 16) and 0xFF) / 255f
        val g = ((colorHex shr 8) and 0xFF) / 255f
        val b = (colorHex and 0xFF) / 255f
        GLES30.glUniform3f(uColorLoc, r, g, b)
        GLES30.glUniform1f(uEmissiveLoc, emissive)

        GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, cubeCount)
    }

    private fun computeSkyColor(hour: Float, isRain: Boolean, submerged: Boolean): FloatArray {
        if (submerged) return floatArrayOf(0.02f, 0.24f, 0.38f)
        val base = when {
            hour in 6f..10.5f -> floatArrayOf(0.49f, 0.78f, 0.98f)
            hour in 10.5f..16f -> floatArrayOf(0.32f, 0.72f, 0.96f)
            hour in 16f..19.5f -> floatArrayOf(0.84f, 0.62f, 0.48f)
            else -> floatArrayOf(0.05f, 0.08f, 0.16f)
        }
        if (isRain) {
            base[0] = base[0] * 0.55f + 0.12f
            base[1] = base[1] * 0.55f + 0.14f
            base[2] = base[2] * 0.55f + 0.18f
        }
        return base
    }

    private fun captureCurrentFrame(): Bitmap? {
        return runCatching {
            val buf = ByteBuffer.allocateDirect(viewWidth * viewHeight * 4).order(ByteOrder.nativeOrder())
            GLES30.glReadPixels(0, 0, viewWidth, viewHeight, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, buf)
            val pixels = IntArray(viewWidth * viewHeight)
            val flipped = IntArray(viewWidth * viewHeight)
            buf.asIntBuffer().get(pixels)
            for (y in 0 until viewHeight) {
                val srcRow = (viewHeight - 1 - y) * viewWidth
                val dstRow = y * viewWidth
                for (x in 0 until viewWidth) {
                    val abgr = pixels[srcRow + x]
                    val r = abgr and 0xFF
                    val g = (abgr shr 8) and 0xFF
                    val b = (abgr shr 16) and 0xFF
                    val a = (abgr shr 24) and 0xFF
                    flipped[dstRow + x] = (a shl 24) or (r shl 16) or (g shl 8) or b
                }
            }
            Bitmap.createBitmap(flipped, viewWidth, viewHeight, Bitmap.Config.ARGB_8888)
        }.getOrNull()
    }

    private fun buildUnitCubeVbo() {
        val verts = floatArrayOf(
            // Front (+Z)
            -0.5f, -0.5f, 0.5f, 0f, 0f, 1f, 0.5f, -0.5f, 0.5f, 0f, 0f, 1f, 0.5f, 0.5f, 0.5f, 0f, 0f, 1f,
            -0.5f, -0.5f, 0.5f, 0f, 0f, 1f, 0.5f, 0.5f, 0.5f, 0f, 0f, 1f, -0.5f, 0.5f, 0.5f, 0f, 0f, 1f,
            // Back (-Z)
            0.5f, -0.5f, -0.5f, 0f, 0f, -1f, -0.5f, -0.5f, -0.5f, 0f, 0f, -1f, -0.5f, 0.5f, -0.5f, 0f, 0f, -1f,
            0.5f, -0.5f, -0.5f, 0f, 0f, -1f, -0.5f, 0.5f, -0.5f, 0f, 0f, -1f, 0.5f, 0.5f, -0.5f, 0f, 0f, -1f,
            // Left (-X)
            -0.5f, -0.5f, -0.5f, -1f, 0f, 0f, -0.5f, -0.5f, 0.5f, -1f, 0f, 0f, -0.5f, 0.5f, 0.5f, -1f, 0f, 0f,
            -0.5f, -0.5f, -0.5f, -1f, 0f, 0f, -0.5f, 0.5f, 0.5f, -1f, 0f, 0f, -0.5f, 0.5f, -0.5f, -1f, 0f, 0f,
            // Right (+X)
            0.5f, -0.5f, 0.5f, 1f, 0f, 0f, 0.5f, -0.5f, -0.5f, 1f, 0f, 0f, 0.5f, 0.5f, -0.5f, 1f, 0f, 0f,
            0.5f, -0.5f, 0.5f, 1f, 0f, 0f, 0.5f, 0.5f, -0.5f, 1f, 0f, 0f, 0.5f, 0.5f, 0.5f, 1f, 0f, 0f,
            // Top (+Y)
            -0.5f, 0.5f, 0.5f, 0f, 1f, 0f, 0.5f, 0.5f, 0.5f, 0f, 1f, 0f, 0.5f, 0.5f, -0.5f, 0f, 1f, 0f,
            -0.5f, 0.5f, 0.5f, 0f, 1f, 0f, 0.5f, 0.5f, -0.5f, 0f, 1f, 0f, -0.5f, 0.5f, -0.5f, 0f, 1f, 0f,
            // Bottom (-Y)
            -0.5f, -0.5f, -0.5f, 0f, -1f, 0f, 0.5f, -0.5f, -0.5f, 0f, -1f, 0f, 0.5f, -0.5f, 0.5f, 0f, -1f, 0f,
            -0.5f, -0.5f, -0.5f, 0f, -1f, 0f, 0.5f, -0.5f, 0.5f, 0f, -1f, 0f, -0.5f, -0.5f, 0.5f, 0f, -1f, 0f
        )
        cubeCount = verts.size / 6
        val buf: FloatBuffer = ByteBuffer.allocateDirect(verts.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        buf.put(verts).position(0)
        val ids = IntArray(1)
        GLES30.glGenBuffers(1, ids, 0)
        cubeVbo = ids[0]
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, cubeVbo)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, verts.size * 4, buf, GLES30.GL_STATIC_DRAW)
    }

    private fun buildShaderProgram(): Int {
        val vs = """
            #version 300 es
            layout(location = 0) in vec3 aPos;
            layout(location = 1) in vec3 aNormal;
            uniform mat4 uMVP;
            uniform mat4 uModel;
            out vec3 vNormal;
            out float vDepth;
            void main() {
                vec4 clip = uMVP * vec4(aPos, 1.0);
                gl_Position = clip;
                vNormal = normalize(mat3(uModel) * aNormal);
                vDepth = clip.w;
            }
        """.trimIndent()

        val fs = """
            #version 300 es
            precision mediump float;
            in vec3 vNormal;
            in float vDepth;
            uniform vec3 uColor;
            uniform vec3 uLightDir;
            uniform float uEmissive;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform float uUnderwater;
            out vec4 fragColor;
            void main() {
                float diff = max(dot(normalize(vNormal), normalize(uLightDir)), 0.0);
                vec3 lit = uColor * (0.42 + 0.58 * diff + uEmissive * 0.85);
                if (uUnderwater > 0.5) {
                    lit = mix(lit, vec3(0.08, 0.45, 0.68), 0.35);
                }
                float fogFactor = 1.0 - exp(-uFogDensity * vDepth * vDepth * 0.08);
                vec3 finalCol = mix(lit, uFogColor, clamp(fogFactor, 0.0, 0.92));
                fragColor = vec4(finalCol, 1.0);
            }
        """.trimIndent()

        val vShader = compileShader(GLES30.GL_VERTEX_SHADER, vs)
        val fShader = compileShader(GLES30.GL_FRAGMENT_SHADER, fs)
        val prog = GLES30.glCreateProgram()
        GLES30.glAttachShader(prog, vShader)
        GLES30.glAttachShader(prog, fShader)
        GLES30.glLinkProgram(prog)
        return prog
    }

    private fun compileShader(type: Int, src: String): Int {
        val id = GLES30.glCreateShader(type)
        GLES30.glShaderSource(id, src)
        GLES30.glCompileShader(id)
        return id
    }
}
