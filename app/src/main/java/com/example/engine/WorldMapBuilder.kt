package com.example.engine

import com.example.model.InteriorType
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

data class BuildingBlock(
    val x: Float,
    val z: Float,
    val width: Float,
    val height: Float,
    val depth: Float,
    val colorHex: Int,
    val roofColorHex: Int,
    val interiorType: InteriorType? = null,
    val label: String = ""
)

data class TreeProp(
    val x: Float,
    val z: Float,
    val scale: Float
)

data class StreetLamp(
    val x: Float,
    val z: Float
)

object WorldConstants {
    const val CHUNK_SIZE = 240f
    const val ROAD_WIDTH = 34f
    const val VILLAGE_CENTER_X = -1200f
    const val VILLAGE_ROAD_END_X = -1290f
    const val OCEAN_COAST_X = 500f
    const val OCEAN_WATER_START_X = 510f
    const val OCEAN_WATER_END_X = 1100f
    const val NEIGHBOR_CITY_CENTER_X = 1320f
    const val NEIGHBOR_CITY_MIN_X = 1090f
    const val NEIGHBOR_CITY_MAX_X = 1660f
    const val WATER_SURFACE_Y = -0.35f
    const val CHECKPOINT_X = 1068f
    const val CHECKPOINT_Z = 0f
}

object WorldMapBuilder {

    val buildings: List<BuildingBlock> by lazy { buildCityBuildings() }
    val trees: List<TreeProp> by lazy { buildTrees() }
    val lamps: List<StreetLamp> by lazy { buildStreetLamps() }

    private fun buildCityBuildings(): List<BuildingBlock> {
        val list = mutableListOf<BuildingBlock>()

        // Enterable signature buildings
        list.add(BuildingBlock(-34f, 40f, 13f, 8.2f, 11f, 0x38BDF8, 0x1E293B, InteriorType.HOME, "DOM HOME"))
        list.add(BuildingBlock(38f, -42f, 14f, 8.6f, 12f, 0xA855F7, 0x4C1D95, InteriorType.CLOTHES, "YENNEFER BOUTIQUE"))
        list.add(BuildingBlock(-78f, 38f, 14f, 7.8f, 12f, 0x4ADE80, 0x14532D, InteriorType.GUN_SHOP, "GUN SHOP"))
        list.add(BuildingBlock(88f, 38f, 13f, 7.5f, 11f, 0xF97316, 0x7C2D12, InteriorType.FOOD_SHOP, "BURGER GRILL"))
        list.add(BuildingBlock(-120f, -46f, 15f, 9.0f, 13f, 0xEAB308, 0x422006, InteriorType.GYM, "POWER GYM"))
        list.add(BuildingBlock(40f, -92f, 20f, 13.5f, 18f, 0xFACC15, 0x854D0E, InteriorType.MANSION, "GOLD MANSION"))
        list.add(BuildingBlock(-50f, 110f, 18f, 11.0f, 15f, 0x2563EB, 0x1E3A8A, InteriorType.POLICE_STATION, "POLICE HQ"))

        // Downtown Skyscrapers (Los Santos Central)
        val downtownPalette = intArrayOf(0x334155, 0x475569, 0x1E293B, 0x3B4252, 0x2E3440, 0x0F172A)
        val downtownSpots = listOf(
            Triple(-28f, -38f, 32f), Triple(82f, -38f, 44f), Triple(142f, 42f, 52f),
            Triple(142f, -120f, 48f), Triple(-140f, 140f, 38f), Triple(165f, -75f, 42f),
            Triple(-220f, 180f, 36f), Triple(210f, 195f, 45f), Triple(290f, -90f, 34f),
            Triple(-280f, -95f, 30f), Triple(280f, 95f, 40f), Triple(-180f, -180f, 35f),
            Triple(95f, 160f, 46f), Triple(-95f, -150f, 41f), Triple(340f, -140f, 28f)
        )
        downtownSpots.forEachIndexed { idx, (bx, bz, bh) ->
            val col = downtownPalette[idx % downtownPalette.size]
            list.add(BuildingBlock(bx, bz, 22f, bh, 22f, col, 0x0F172A))
        }

        // Suburban Neighborhood Houses (x = -460..420)
        val houseColors = intArrayOf(0xE2E8F0, 0xFDE68A, 0xFECACA, 0xBFDBFE, 0xDDD6FE, 0xD1FAE5)
        for (gx in -420..360 step 120) {
            for (gz in -300..300 step 120) {
                if (abs(gx) < 90 && abs(gz) < 90) continue
                if (abs(gx - (-340)) < 90 && abs(gz - (-200)) < 90) continue // Airport clearance
                val wx = gx + 38f
                val wz = gz + 38f
                if (wx < 470f && !isNearRoadCorridor(wx, wz)) {
                    val col = houseColors[((gx + gz) / 120).let { abs(it) } % houseColors.size]
                    list.add(BuildingBlock(wx, wz, 13f, 8.4f, 11.5f, col, 0x7C2D12))
                }
            }
        }

        // Luma Village Homes (West x = -1260..-1100)
        val villageOffsets = listOf(
            -1240f to -34f, -1210f to 36f, -1165f to -36f, -1140f to 34f, -1255f to 38f
        )
        villageOffsets.forEachIndexed { i, (vx, vz) ->
            val col = houseColors[i % houseColors.size]
            list.add(BuildingBlock(vx, vz, 11.5f, 6.8f, 10f, col, 0x9A3412))
        }

        // Neighbor City Mafia Towers (x = 1140..1580)
        val mafiaColors = intArrayOf(0x7F1D1D, 0x991B1B, 0x27272A, 0x3F3F46, 0x450A0A)
        for (nx in 1160..1520 step 120) {
            for (nz in -240..240 step 120) {
                if (abs(nz) < 42) continue
                val col = mafiaColors[abs((nx + nz) / 120) % mafiaColors.size]
                list.add(BuildingBlock(nx.toFloat(), nz.toFloat(), 20f, 26f + (abs(nx - 1320) % 18), 20f, col, 0x18181B))
            }
        }

        // Airport Control Tower & Hangar
        list.add(BuildingBlock(-340f, -245f, 28f, 11f, 18f, 0x64748B, 0x334155, label = "AIRPORT HANGAR"))
        list.add(BuildingBlock(-390f, -225f, 8f, 24f, 8f, 0x94A3B8, 0x38BDF8, label = "ATC TOWER"))

        return list
    }

    private fun buildTrees(): List<TreeProp> {
        val list = mutableListOf<TreeProp>()
        // City Park & Boulevard Palms
        for (i in -360..440 step 60) {
            if (!isNearRoadCorridor(i.toFloat(), 22f)) {
                list.add(TreeProp(i.toFloat(), 22f, 1.0f))
            }
            if (!isNearRoadCorridor(i.toFloat(), -22f)) {
                list.add(TreeProp(i.toFloat(), -22f, 1.1f))
            }
        }
        // Beach Palm Trees along x = 492
        for (bz in -360..360 step 45) {
            if (abs(bz) > 26) {
                list.add(TreeProp(492f, bz.toFloat(), 1.25f))
            }
        }
        // Village Trees
        for (vx in -1280..-1080 step 40) {
            list.add(TreeProp(vx.toFloat(), 25f, 1.0f))
            list.add(TreeProp(vx.toFloat(), -25f, 0.95f))
        }
        return list
    }

    private fun buildStreetLamps(): List<StreetLamp> {
        val list = mutableListOf<StreetLamp>()
        for (x in -1260..1560 step 60) {
            if (x in 510..1080) {
                list.add(StreetLamp(x.toFloat(), 12f))
                list.add(StreetLamp(x.toFloat(), -12f))
            } else {
                list.add(StreetLamp(x.toFloat(), 19f))
                list.add(StreetLamp(x.toFloat(), -19f))
            }
        }
        return list
    }

    fun isOnOceanHighway(x: Float, z: Float): Boolean {
        return x in 495f..1105f && abs(z) <= 18f
    }

    fun isInOceanWater(x: Float, z: Float): Boolean {
        return x > WorldConstants.OCEAN_WATER_START_X &&
            x < WorldConstants.OCEAN_WATER_END_X &&
            !isOnOceanHighway(x, z)
    }

    fun isInNeighborCity(x: Float, z: Float): Boolean {
        return x >= WorldConstants.NEIGHBOR_CITY_MIN_X &&
            x <= WorldConstants.NEIGHBOR_CITY_MAX_X &&
            abs(z) <= 360f
    }

    fun isNearRoadCorridor(x: Float, z: Float): Boolean {
        if (abs(z) <= 21f) return true
        if (x in -520f..500f) {
            val snapX = (x / WorldConstants.CHUNK_SIZE).roundToInt() * WorldConstants.CHUNK_SIZE
            val snapZ = (z / WorldConstants.CHUNK_SIZE).roundToInt() * WorldConstants.CHUNK_SIZE
            if (abs(x - snapX) <= 21f || abs(z - snapZ) <= 21f) return true
        }
        return false
    }

    fun getSeabedHeightAt(x: Float, z: Float): Float {
        if (x <= WorldConstants.OCEAN_WATER_START_X) return 0f
        val distFromShore = minOf(x - WorldConstants.OCEAN_WATER_START_X, WorldConstants.OCEAN_WATER_END_X - x)
        val depth = (distFromShore / 75f).coerceIn(0f, 1f) * 11.5f
        val waveUndulation = sin(x * 0.04f) * cos(z * 0.04f) * 0.6f
        return -0.5f - depth + waveUndulation
    }

    fun getGroundHeightAt(x: Float, z: Float): Float {
        if (isOnOceanHighway(x, z)) return 0.25f
        if (isInOceanWater(x, z)) return getSeabedHeightAt(x, z)
        return 0f
    }

    fun getOceanSwellHeight(x: Float, z: Float, elapsed: Float): Float {
        return WorldConstants.WATER_SURFACE_Y +
            sin(x * 0.08f + elapsed * 1.8f) * 0.14f +
            cos(z * 0.09f + elapsed * 1.4f) * 0.12f
    }

    fun buildRoadGpsRoute(sx: Float, sz: Float, tx: Float, tz: Float): List<Pair<Float, Float>> {
        val pts = mutableListOf(sx to sz)
        if (hypot(tx - sx, tz - sz) < 28f) {
            pts.add(tx to tz)
            return pts
        }
        val snapRoad = { v: Float -> (v / WorldConstants.CHUNK_SIZE).roundToInt() * WorldConstants.CHUNK_SIZE }
        val startCrossOcean = sx < 520f && tx > 1060f
        val returnCrossOcean = sx > 1060f && tx < 520f
        fun push(x: Float, z: Float) {
            val prev = pts.last()
            if (hypot(x - prev.first, z - prev.second) > 2.5f) pts.add(x to z)
        }
        if (startCrossOcean || returnCrossOcean) {
            val sRoadX = if (startCrossOcean) minOf(480f, snapRoad(sx)) else maxOf(1200f, snapRoad(sx))
            val eRoadX = if (startCrossOcean) maxOf(1200f, snapRoad(tx)) else minOf(480f, snapRoad(tx))
            push(sRoadX, sz)
            push(sRoadX, 0f)
            push(eRoadX, 0f)
            push(eRoadX, tz)
        } else {
            val sRoadX = snapRoad(sx)
            val sRoadZ = snapRoad(sz)
            val eRoadX = snapRoad(tx)
            val eRoadZ = snapRoad(tz)
            if (abs(sx - sRoadX) <= abs(sz - sRoadZ)) {
                push(sRoadX, sz)
                push(sRoadX, eRoadZ)
                push(eRoadX, eRoadZ)
            } else {
                push(sx, sRoadZ)
                push(eRoadX, sRoadZ)
                push(eRoadX, eRoadZ)
            }
        }
        push(tx, tz)
        return pts
    }

    fun getStreetAndDistrict(x: Float, z: Float): Pair<String, String> {
        return when {
            x < -600f -> "West Village Hwy" to "Luma Village · West 1000km"
            x in -420f..-260f && z in -290f..-130f -> "Runway Blvd" to "Luma Int'l Airport"
            x in -150f..150f && z in -150f..150f -> "Main Street" to "Los Santos Downtown"
            x in 485f..512f -> "Pacific Boardwalk" to "East Coast Beach"
            isOnOceanHighway(x, z) -> "Ocean Causeway" to "Pacific Ocean Bridge"
            isInOceanWater(x, z) -> "Deep Pacific" to "Pacific Ocean"
            isInNeighborCity(x, z) -> "Mafia Quarter" to "Neighbor City"
            else -> "Boulevard Ave" to "Los Santos Metro"
        }
    }
}
