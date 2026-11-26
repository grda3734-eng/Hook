package com.example.engine

import com.example.model.ColliderBox
import com.example.model.MapId
import com.example.model.WorldBounds
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

enum class MatTag {
    ASPHALT,
    GRASS,
    CURB,
    BLUE_STUCCO,
    YELLOW_STUCCO,
    PLASTER,
    OAK_FLOOR,
    BRICK,
    ROOF,
    WOOD,
    TRIM_WHITE,
    WINDOW,
    BARREL_RED,
    BARREL_BLUE,
    BARREL_HAZARD,
    DOCK_CONCRETE,
    CONTAINER_RED,
    CONTAINER_BLUE,
    CONTAINER_YELLOW,
    CONTAINER_GREEN,
    STEEL,
    TREADPLATE,
    HAZARD,
    CONCRETE_WALL,
    TILE,
    WATER,
    SANDSTONE,
    TERRACOTTA,
    AWNING_BLUE,
    AWNING_RED,
    TARGET_RED,
    NUKETOWN_SIGN,
    BUS_YELLOW,
    CAR_TEAL,
    CAR_RED,
    MILITARY_GREEN,
    TIRE_BLACK,
    GLASS_DARK,
    STRIPE_GOLD
}

data class VisualBox(
    val w: Float,
    val h: Float,
    val d: Float,
    val cx: Float,
    val cy: Float,
    val cz: Float,
    val mat: MatTag,
    val rotX: Float = 0f,
    val rotY: Float = 0f,
    val rotZ: Float = 0f
)

data class VisualCylinder(
    val radius: Float,
    val height: Float,
    val cx: Float,
    val cy: Float,
    val cz: Float,
    val mat: MatTag,
    val rotX: Float = 0f,
    val rotY: Float = 0f,
    val rotZ: Float = 0f
)

data class MapBuildResult(
    val mapId: MapId,
    val boxes: List<VisualBox>,
    val cylinders: List<VisualCylinder>,
    val colliders: List<ColliderBox>,
    val blueSpawns: List<Vec3>,
    val redSpawns: List<Vec3>,
    val ffaSpawns: List<Vec3>,
    val waypoints: List<Vec3>,
    val coverPoints: List<Vec3>,
    val worldBounds: WorldBounds
)

object MapBuilder {

    private class Builder {
        val boxes = ArrayList<VisualBox>(512)
        val cylinders = ArrayList<VisualCylinder>(128)
        val colliders = ArrayList<ColliderBox>(256)

        fun addBox(
            w: Float, h: Float, d: Float,
            x: Float, yBottom: Float, z: Float,
            mat: MatTag,
            collide: Boolean = true
        ) {
            boxes.add(VisualBox(w, h, d, x, yBottom + h * 0.5f, z, mat))
            if (collide) {
                colliders.add(
                    ColliderBox(
                        minX = x - w * 0.5f,
                        maxX = x + w * 0.5f,
                        minY = yBottom,
                        maxY = yBottom + h,
                        minZ = z - d * 0.5f,
                        maxZ = z + d * 0.5f
                    )
                )
            }
        }

        fun addRotatedBox(
            w: Float, h: Float, d: Float,
            cx: Float, cy: Float, cz: Float,
            mat: MatTag,
            rotX: Float = 0f, rotY: Float = 0f, rotZ: Float = 0f
        ) {
            boxes.add(VisualBox(w, h, d, cx, cy, cz, mat, rotX, rotY, rotZ))
        }

        data class OpeningSpec(val start: Float, val end: Float, val bottomY: Float, val topY: Float)

        fun addWallWithOpenings(
            axis: Char,
            fixedCoord: Float,
            spanStart: Float,
            spanEnd: Float,
            yBottom: Float,
            height: Float,
            thickness: Float,
            openings: List<OpeningSpec>,
            mat: MatTag
        ) {
            val sorted = openings.sortedBy { it.start }
            var cursor = spanStart

            fun emitSegment(s0: Float, s1: Float, segY: Float, segH: Float) {
                val len = s1 - s0
                if (len < 0.05f || segH < 0.05f) return
                val mid = (s0 + s1) * 0.5f
                if (axis == 'z') {
                    addBox(thickness, segH, len, fixedCoord, segY, mid, mat, true)
                } else {
                    addBox(len, segH, thickness, mid, segY, fixedCoord, mat, true)
                }
            }

            for (op in sorted) {
                if (op.start > cursor) emitSegment(cursor, op.start, yBottom, height)
                if (op.bottomY > yBottom) emitSegment(op.start, op.end, yBottom, op.bottomY - yBottom)
                val wallTop = yBottom + height
                if (op.topY < wallTop) emitSegment(op.start, op.end, op.topY, wallTop - op.topY)
                cursor = max(cursor, op.end)
            }
            if (cursor < spanEnd) emitSegment(cursor, spanEnd, yBottom, height)
        }

        fun addRamp(
            w: Float, h: Float, d: Float,
            x: Float, yBottom: Float, z: Float,
            axis: Char, slope: Int,
            mat: MatTag, trimMat: MatTag? = null
        ) {
            val steps = 12
            val stepH = h / steps
            for (i in 0 until steps) {
                val t = (i + 0.5f) / steps
                val fillH = (i + 1) * stepH
                if (axis == 'z') {
                    val sz = z - d * 0.5f + (if (slope == 1) t else 1f - t) * d
                    addBox(w, fillH, d / steps + 0.03f, x, yBottom, sz, mat, false)
                } else {
                    val sx = x - w * 0.5f + (if (slope == 1) t else 1f - t) * w
                    addBox(w / steps + 0.03f, fillH, d, sx, yBottom, z, mat, false)
                }
            }
            if (trimMat != null) {
                if (axis == 'z') {
                    for (ox in floatArrayOf(-w * 0.5f + 0.06f, w * 0.5f - 0.06f)) {
                        addBox(0.1f, h * 0.45f + 0.35f, 0.14f, x + ox, yBottom, z - d * 0.5f + 0.1f, trimMat, false)
                        addBox(0.1f, h * 0.45f + 0.35f, 0.14f, x + ox, yBottom, z + d * 0.5f - 0.1f, trimMat, false)
                    }
                } else {
                    for (oz in floatArrayOf(-d * 0.5f + 0.06f, d * 0.5f - 0.06f)) {
                        addBox(0.14f, h * 0.45f + 0.35f, 0.1f, x - w * 0.5f + 0.1f, yBottom, z + oz, trimMat, false)
                        addBox(0.14f, h * 0.45f + 0.35f, 0.1f, x + w * 0.5f - 0.1f, yBottom, z + oz, trimMat, false)
                    }
                }
            }
            colliders.add(
                ColliderBox(
                    minX = x - w * 0.5f,
                    maxX = x + w * 0.5f,
                    minY = yBottom,
                    maxY = yBottom + h,
                    minZ = z - d * 0.5f,
                    maxZ = z + d * 0.5f,
                    isRamp = true,
                    rampAxis = axis,
                    rampSlope = slope,
                    hollowUnder = false
                )
            )
        }

        fun addRailing(
            axis: Char,
            fixedCoord: Float,
            spanStart: Float,
            spanEnd: Float,
            yBottom: Float,
            height: Float,
            mat: MatTag
        ) {
            val len = spanEnd - spanStart
            val mid = (spanStart + spanEnd) * 0.5f
            val posts = max(2, Math.round(len / 1.8f) + 1)
            if (axis == 'x') {
                addBox(len, 0.08f, 0.08f, mid, yBottom + height - 0.08f, fixedCoord, mat, false)
                addBox(len, 0.06f, 0.06f, mid, yBottom + height * 0.48f, fixedCoord, mat, false)
                for (i in 0 until posts) {
                    val px = spanStart + (i.toFloat() / (posts - 1)) * len
                    addBox(0.07f, height, 0.07f, px, yBottom, fixedCoord, mat, false)
                }
                colliders.add(
                    ColliderBox(spanStart, spanEnd, yBottom, yBottom + height, fixedCoord - 0.08f, fixedCoord + 0.08f)
                )
            } else {
                addBox(0.08f, 0.08f, len, fixedCoord, yBottom + height - 0.08f, mid, mat, false)
                addBox(0.06f, 0.06f, len, fixedCoord, yBottom + height * 0.48f, mid, mat, false)
                for (i in 0 until posts) {
                    val pz = spanStart + (i.toFloat() / (posts - 1)) * len
                    addBox(0.07f, height, 0.07f, fixedCoord, yBottom, pz, mat, false)
                }
                colliders.add(
                    ColliderBox(fixedCoord - 0.08f, fixedCoord + 0.08f, yBottom, yBottom + height, spanStart, spanEnd)
                )
            }
        }

        fun addDetailedBarrel(bx: Float, by: Float, bz: Float, mat: MatTag, collide: Boolean = true) {
            cylinders.add(VisualCylinder(0.41f, 1.14f, bx, by + 0.57f, bz, mat))
            cylinders.add(VisualCylinder(0.43f, 0.05f, bx, by + 0.38f, bz, MatTag.STEEL))
            cylinders.add(VisualCylinder(0.43f, 0.05f, bx, by + 0.76f, bz, MatTag.STEEL))
            if (collide) {
                colliders.add(ColliderBox(bx - 0.45f, bx + 0.45f, by, by + 1.16f, bz - 0.45f, bz + 0.45f))
            }
        }

        fun createPerimeterWalls(bounds: WorldBounds, height: Float, mat: MatTag) {
            val t = 1.6f
            val w = bounds.maxX - bounds.minX + t * 2f
            val d = bounds.maxZ - bounds.minZ + t * 2f
            addBox(w, height, t, (bounds.minX + bounds.maxX) * 0.5f, 0f, bounds.minZ - t * 0.5f, mat)
            addBox(w, height, t, (bounds.minX + bounds.maxX) * 0.5f, 0f, bounds.maxZ + t * 0.5f, mat)
            addBox(t, height, d, bounds.minX - t * 0.5f, 0f, (bounds.minZ + bounds.maxZ) * 0.5f, mat)
            addBox(t, height, d, bounds.maxX + t * 0.5f, 0f, (bounds.minZ + bounds.maxZ) * 0.5f, mat)
        }

        private fun addRotatedColliderFromLocal(
            cx: Float, cz: Float, rotY: Float,
            halfX: Float, halfZ: Float, minY: Float, maxY: Float
        ) {
            val c = kotlin.math.abs(cos(rotY))
            val s = kotlin.math.abs(sin(rotY))
            val ex = halfX * c + halfZ * s
            val ez = halfX * s + halfZ * c
            colliders.add(ColliderBox(cx - ex, cx + ex, minY, maxY, cz - ez, cz + ez))
        }

        fun addSchoolBus(x: Float, z: Float, rotY: Float) {
            // Lower chassis + main passenger cabin + hood + roof + wheels
            addRotatedBox(2.55f, 1.95f, 8.6f, x, 1.52f, z, MatTag.BUS_YELLOW, rotY = rotY)
            addRotatedBox(2.35f, 0.24f, 8.2f, x, 2.55f, z, MatTag.TRIM_WHITE, rotY = rotY)
            val hx = x + sin(rotY) * 4.7f
            val hz = z + cos(rotY) * 4.7f
            addRotatedBox(2.25f, 1.15f, 1.7f, hx, 1.10f, hz, MatTag.BUS_YELLOW, rotY = rotY)
            addRotatedBox(2.3f, 0.65f, 7.2f, x, 1.85f, z, MatTag.GLASS_DARK, rotY = rotY)
            addRotatedBox(2.6f, 0.35f, 10.2f, x, 0.45f, z, MatTag.STEEL, rotY = rotY)
            for (wz in floatArrayOf(-3.2f, 3.1f)) {
                for (wx in floatArrayOf(-1.18f, 1.18f)) {
                    val px = x + wx * cos(rotY) + wz * sin(rotY)
                    val pz = z - wx * sin(rotY) + wz * cos(rotY)
                    cylinders.add(VisualCylinder(0.46f, 0.34f, px, 0.46f, pz, MatTag.TIRE_BLACK, rotZ = (PI / 2).toFloat(), rotY = rotY))
                }
            }
            addRotatedColliderFromLocal(x, z, rotY, 1.35f, 5.2f, 0f, 2.75f)
        }

        fun addMilitaryTruck(x: Float, z: Float, rotY: Float, colorMat: MatTag = MatTag.MILITARY_GREEN) {
            addRotatedBox(2.45f, 1.45f, 3.9f, x - sin(rotY) * 1.1f, 1.38f, z - cos(rotY) * 1.1f, colorMat, rotY = rotY)
            addRotatedBox(2.3f, 1.55f, 2.2f, x + sin(rotY) * 1.95f, 1.42f, z + cos(rotY) * 1.95f, colorMat, rotY = rotY)
            addRotatedBox(2.1f, 0.55f, 0.25f, x + sin(rotY) * 2.55f, 1.65f, z + cos(rotY) * 2.55f, MatTag.GLASS_DARK, rotY = rotY)
            addRotatedBox(2.48f, 0.36f, 6.4f, x, 0.46f, z, MatTag.STEEL, rotY = rotY)
            for (wz in floatArrayOf(-2.2f, -0.4f, 2.0f)) {
                for (wx in floatArrayOf(-1.15f, 1.15f)) {
                    val px = x + wx * cos(rotY) + wz * sin(rotY)
                    val pz = z - wx * sin(rotY) + wz * cos(rotY)
                    cylinders.add(VisualCylinder(0.48f, 0.36f, px, 0.48f, pz, MatTag.TIRE_BLACK, rotZ = (PI / 2).toFloat(), rotY = rotY))
                }
            }
            addRotatedColliderFromLocal(x, z, rotY, 1.3f, 3.3f, 0f, 2.25f)
        }

        fun addSedan(x: Float, z: Float, rotY: Float, mat: MatTag) {
            addRotatedBox(1.92f, 0.68f, 4.4f, x, 0.66f, z, mat, rotY = rotY)
            addRotatedBox(1.68f, 0.56f, 2.2f, x - sin(rotY) * 0.2f, 1.24f, z - cos(rotY) * 0.2f, mat, rotY = rotY)
            addRotatedBox(1.72f, 0.42f, 1.95f, x - sin(rotY) * 0.2f, 1.24f, z - cos(rotY) * 0.2f, MatTag.GLASS_DARK, rotY = rotY)
            for (wz in floatArrayOf(-1.35f, 1.35f)) {
                for (wx in floatArrayOf(-0.88f, 0.88f)) {
                    val px = x + wx * cos(rotY) + wz * sin(rotY)
                    val pz = z - wx * sin(rotY) + wz * cos(rotY)
                    cylinders.add(VisualCylinder(0.34f, 0.24f, px, 0.34f, pz, MatTag.TIRE_BLACK, rotZ = (PI / 2).toFloat(), rotY = rotY))
                }
            }
            addRotatedColliderFromLocal(x, z, rotY, 1.02f, 2.25f, 0f, 1.56f)
        }

        fun addForklift(x: Float, z: Float, rotY: Float) {
            addRotatedBox(1.35f, 0.95f, 2.1f, x, 0.65f, z, MatTag.CONTAINER_YELLOW, rotY = rotY)
            addRotatedBox(1.18f, 1.1f, 1.2f, x, 1.65f, z, MatTag.STEEL, rotY = rotY)
            val fx = x + sin(rotY) * 1.35f
            val fz = z + cos(rotY) * 1.35f
            addRotatedBox(0.18f, 2.4f, 0.18f, fx - cos(rotY) * 0.42f, 1.2f, fz + sin(rotY) * 0.42f, MatTag.STEEL, rotY = rotY)
            addRotatedBox(0.18f, 2.4f, 0.18f, fx + cos(rotY) * 0.42f, 1.2f, fz - sin(rotY) * 0.42f, MatTag.STEEL, rotY = rotY)
            addRotatedColliderFromLocal(x, z, rotY, 0.8f, 1.35f, 0f, 2.2f)
        }

        fun addHumvee(x: Float, z: Float, rotY: Float, desertTan: Boolean) {
            val mat = if (desertTan) MatTag.SANDSTONE else MatTag.MILITARY_GREEN
            addRotatedBox(2.2f, 0.88f, 4.6f, x, 0.84f, z, mat, rotY = rotY)
            addRotatedBox(2.0f, 0.65f, 2.6f, x - sin(rotY) * 0.25f, 1.58f, z - cos(rotY) * 0.25f, mat, rotY = rotY)
            addRotatedBox(2.04f, 0.45f, 2.2f, x - sin(rotY) * 0.25f, 1.58f, z - cos(rotY) * 0.25f, MatTag.GLASS_DARK, rotY = rotY)
            for (wz in floatArrayOf(-1.5f, 1.5f)) {
                for (wx in floatArrayOf(-1.05f, 1.05f)) {
                    val px = x + wx * cos(rotY) + wz * sin(rotY)
                    val pz = z - wx * sin(rotY) + wz * cos(rotY)
                    cylinders.add(VisualCylinder(0.45f, 0.34f, px, 0.45f, pz, MatTag.TIRE_BLACK, rotZ = (PI / 2).toFloat(), rotY = rotY))
                }
            }
            addRotatedColliderFromLocal(x, z, rotY, 1.2f, 2.35f, 0f, 1.95f)
        }
    }

    fun buildMap(mapId: MapId): MapBuildResult {
        return when (mapId) {
            MapId.NUKETOWN -> buildNuketown()
            MapId.CARGO -> buildCargo()
            MapId.KILLHOUSE -> buildKillhouse()
            MapId.BAZAAR -> buildBazaar()
        }
    }

    private fun buildNuketown(): MapBuildResult {
        val b = Builder()
        val wb = WorldBounds(-38f, 38f, -24f, 24f)

        // Road & Lawns
        b.addBox(112f, 0.1f, 82f, 0f, -0.1f, 0f, MatTag.ASPHALT, false)
        b.addBox(23f, 0.05f, 50f, -27.5f, 0f, 0f, MatTag.GRASS, false)
        b.addBox(23f, 0.05f, 50f, 27.5f, 0f, 0f, MatTag.GRASS, false)
        b.addBox(1.1f, 0.07f, 48f, -16.2f, 0f, 0f, MatTag.CURB, false)
        b.addBox(1.1f, 0.07f, 48f, 16.2f, 0f, 0f, MatTag.CURB, false)
        for (z in -20..20 step 4) {
            b.addBox(0.28f, 0.02f, 2.2f, 0f, 0f, z.toFloat(), MatTag.STRIPE_GOLD, false)
        }

        b.createPerimeterWalls(wb, 6.2f, MatTag.BRICK)

        // Center Street Vehicles
        b.addSchoolBus(-2.6f, -2.0f, 0.24f)
        b.addMilitaryTruck(3.8f, 3.0f, -0.32f)
        b.addSedan(-9.2f, 12.2f, 0.42f, MatTag.CAR_TEAL)
        b.addSedan(9.6f, -12.0f, -0.45f, MatTag.CAR_RED)

        // Welcome Sign
        b.addBox(0.25f, 3.4f, 0.25f, -1.6f, 0f, -17.5f, MatTag.WOOD)
        b.addBox(0.25f, 3.4f, 0.25f, 1.6f, 0f, -17.5f, MatTag.WOOD)
        b.addBox(3.8f, 1.9f, 0.16f, 0f, 1.8f, -17.5f, MatTag.NUKETOWN_SIGN)

        fun buildEnterableHouse(isBlue: Boolean) {
            val sign = if (isBlue) -1f else 1f
            val extMat = if (isBlue) MatTag.BLUE_STUCCO else MatTag.YELLOW_STUCCO
            val xInner = sign * 17f
            val xOuter = sign * 29f
            val xMid = sign * 23f
            val xMin = min(xInner, xOuter)
            val xMax = max(xInner, xOuter)

            b.addBox(12.2f, 0.08f, 18f, (xInner + xOuter) * 0.5f, 0f, 0f, MatTag.OAK_FLOOR, false)
            b.addBox(2.8f, 0.12f, 8f, xInner - sign * 1.4f, 0f, 0f, MatTag.CURB, false)

            b.addWallWithOpenings(
                'z', xInner, -9f, 9f, 0f, 3.25f, 0.42f,
                listOf(
                    Builder.OpeningSpec(-6.4f, -3.2f, 1.0f, 2.4f),
                    Builder.OpeningSpec(-1.6f, 1.6f, 0f, 2.55f),
                    Builder.OpeningSpec(3.2f, 6.4f, 1.0f, 2.4f)
                ),
                extMat
            )
            b.addWallWithOpenings(
                'z', xOuter, -9f, 9f, 0f, 3.25f, 0.42f,
                listOf(
                    Builder.OpeningSpec(-1.7f, 1.7f, 0f, 2.55f),
                    Builder.OpeningSpec(3.4f, 6.4f, 1.0f, 2.4f)
                ),
                extMat
            )
            b.addWallWithOpenings(
                'x', -9f, xMin + 0.2f, xMax - 0.2f, 0f, 3.25f, 0.42f,
                if (isBlue) listOf(Builder.OpeningSpec(-24.5f, -21.5f, 0f, 2.55f))
                else listOf(Builder.OpeningSpec(21.5f, 24.5f, 1.0f, 2.4f)),
                extMat
            )
            b.addWallWithOpenings(
                'x', 9f, xMin + 0.2f, xMax - 0.2f, 0f, 3.25f, 0.42f,
                if (isBlue) listOf(Builder.OpeningSpec(-24.5f, -21.5f, 1.0f, 2.4f))
                else listOf(Builder.OpeningSpec(21.5f, 24.5f, 0f, 2.55f)),
                extMat
            )
            b.addWallWithOpenings(
                'z', xMid, -8.6f, 8.6f, 0f, 3.25f, 0.34f,
                listOf(
                    Builder.OpeningSpec(-6.5f, -4.2f, 0f, 2.55f),
                    Builder.OpeningSpec(-1.8f, 1.8f, 0f, 2.6f)
                ),
                MatTag.PLASTER
            )

            // Interior Cover
            b.addBox(2.2f, 0.88f, 1.3f, sign * 20f, 0f, -4.5f, MatTag.WOOD)
            b.addBox(1.5f, 1.15f, 1.5f, sign * 20.2f, 0f, 4.8f, MatTag.WOOD)
            b.addBox(2.0f, 0.95f, 1.2f, sign * 25.4f, 0f, -5.0f, MatTag.OAK_FLOOR)

            // 2nd Floor Slab & Stairwell
            val stairWellZ0 = if (isBlue) 1.5f else -8.5f
            val stairWellZ1 = if (isBlue) 8.5f else -1.5f
            b.addBox(6.2f, 0.24f, 18.2f, (xInner + xMid) * 0.5f, 3.24f, 0f, MatTag.OAK_FLOOR)
            val slabCenterZ = if (isBlue) -3.75f else 3.75f
            b.addBox(6.0f, 0.24f, 10.5f, (xMid + xOuter) * 0.5f, 3.24f, slabCenterZ, MatTag.OAK_FLOOR)
            b.addBox(3.1f, 0.24f, 7.2f, sign * 24.5f, 3.24f, (stairWellZ0 + stairWellZ1) * 0.5f, MatTag.OAK_FLOOR)

            b.addRamp(2.4f, 3.48f, 6.8f, sign * 27.35f, 0f, (stairWellZ0 + stairWellZ1) * 0.5f, 'z', if (isBlue) -1 else 1, MatTag.OAK_FLOOR, MatTag.WOOD)

            // Exterior Balcony & Stairs
            val extBalconyZ = if (isBlue) 10.6f else -10.6f
            val extStairZ = if (isBlue) 14.9f else -14.9f
            b.addBox(5.2f, 0.24f, 3.4f, xMid, 3.24f, extBalconyZ, MatTag.WOOD)
            b.addRamp(3.2f, 3.48f, 5.4f, xMid, 0f, extStairZ, 'z', if (isBlue) -1 else 1, MatTag.WOOD, MatTag.BRICK)
            b.addRailing('z', xMid - 2.5f, extBalconyZ - 1.6f, extBalconyZ + 1.6f, 3.48f, 0.95f, MatTag.TRIM_WHITE)
            b.addRailing('z', xMid + 2.5f, extBalconyZ - 1.6f, extBalconyZ + 1.6f, 3.48f, 0.95f, MatTag.TRIM_WHITE)

            // Front Sniper Balcony
            val frontBalcX = xInner - sign * 1.45f
            b.addBox(2.9f, 0.24f, 11.4f, frontBalcX, 3.24f, 0f, MatTag.WOOD)
            b.addRailing('z', xInner - sign * 2.8f, -5.6f, 5.6f, 3.48f, 0.96f, MatTag.TRIM_WHITE)
            b.addRailing('x', -5.6f, min(xInner, frontBalcX - sign * 1.4f), max(xInner, frontBalcX - sign * 1.4f), 3.48f, 0.96f, MatTag.TRIM_WHITE)
            b.addRailing('x', 5.6f, min(xInner, frontBalcX - sign * 1.4f), max(xInner, frontBalcX - sign * 1.4f), 3.48f, 0.96f, MatTag.TRIM_WHITE)

            // 2nd Floor Walls
            b.addWallWithOpenings(
                'z', xInner, -9f, 9f, 3.48f, 3.1f, 0.38f,
                listOf(
                    Builder.OpeningSpec(-5.2f, -2.6f, 4.35f, 5.8f),
                    Builder.OpeningSpec(-1.5f, 1.5f, 3.48f, 6.0f),
                    Builder.OpeningSpec(2.6f, 5.2f, 4.35f, 5.8f)
                ),
                extMat
            )
            b.addWallWithOpenings(
                'z', xOuter, -9f, 9f, 3.48f, 3.1f, 0.38f,
                listOf(Builder.OpeningSpec(-4.2f, -1.4f, 4.35f, 5.8f)),
                extMat
            )
            b.addWallWithOpenings(
                'x', -9f, xMin + 0.2f, xMax - 0.2f, 3.48f, 3.1f, 0.38f,
                if (!isBlue) listOf(Builder.OpeningSpec(21.4f, 24.6f, 3.48f, 6.0f)) else emptyList(),
                extMat
            )
            b.addWallWithOpenings(
                'x', 9f, xMin + 0.2f, xMax - 0.2f, 3.48f, 3.1f, 0.38f,
                if (isBlue) listOf(Builder.OpeningSpec(-24.6f, -21.4f, 3.48f, 6.0f)) else emptyList(),
                extMat
            )

            // Pitched Roofs
            b.addRotatedBox(7.4f, 0.24f, 19.6f, xMid - 3.1f, 7.6f, 0f, MatTag.ROOF, rotZ = 0.34f)
            b.addRotatedBox(7.4f, 0.24f, 19.6f, xMid + 3.1f, 7.6f, 0f, MatTag.ROOF, rotZ = -0.34f)
            b.addBox(12.2f, 0.22f, 18.2f, xMid, 6.55f, 0f, MatTag.TRIM_WHITE)
        }

        buildEnterableHouse(true)
        buildEnterableHouse(false)

        b.addBox(1.2f, 1.3f, 1.2f, -11.5f, 0f, -5.5f, MatTag.WOOD)
        b.addBox(1.2f, 1.3f, 1.2f, -11.5f, 0f, -4.1f, MatTag.WOOD)
        b.addBox(1.2f, 1.3f, 1.2f, 11.5f, 0f, 5.5f, MatTag.WOOD)
        b.addBox(1.2f, 1.3f, 1.2f, 11.5f, 0f, 4.1f, MatTag.WOOD)

        b.addDetailedBarrel(-13.8f, 0f, 6.5f, MatTag.BARREL_RED)
        b.addDetailedBarrel(-14.6f, 0f, 7.3f, MatTag.BARREL_HAZARD)
        b.addDetailedBarrel(13.8f, 0f, -6.5f, MatTag.BARREL_BLUE)
        b.addDetailedBarrel(14.6f, 0f, -7.3f, MatTag.BARREL_RED)
        b.addDetailedBarrel(0.6f, 0f, 9.2f, MatTag.BARREL_HAZARD)
        b.addDetailedBarrel(-0.8f, 0f, -9.2f, MatTag.BARREL_RED)

        b.addBox(0.28f, 1.75f, 11f, -33.2f, 0f, -14.5f, MatTag.WOOD)
        b.addBox(0.28f, 1.75f, 11f, -33.2f, 0f, 14.5f, MatTag.WOOD)
        b.addBox(0.28f, 1.75f, 11f, 33.2f, 0f, -14.5f, MatTag.WOOD)
        b.addBox(0.28f, 1.75f, 11f, 33.2f, 0f, 14.5f, MatTag.WOOD)

        return MapBuildResult(
            mapId = MapId.NUKETOWN,
            boxes = b.boxes,
            cylinders = b.cylinders,
            colliders = b.colliders,
            blueSpawns = listOf(Vec3(-34f, 0f, -4f), Vec3(-34f, 0f, 4f), Vec3(-31f, 0f, -14f), Vec3(-31f, 0f, 14f)),
            redSpawns = listOf(Vec3(34f, 0f, 4f), Vec3(34f, 0f, -4f), Vec3(31f, 0f, 14f), Vec3(31f, 0f, -14f)),
            ffaSpawns = listOf(Vec3(-34f, 0f, -16f), Vec3(34f, 0f, 16f), Vec3(-34f, 0f, 16f), Vec3(34f, 0f, -16f), Vec3(0f, 0f, -20f), Vec3(0f, 0f, 20f)),
            waypoints = listOf(
                Vec3(0f, 0f, -13f), Vec3(0f, 0f, 13f), Vec3(-9f, 0f, 0f), Vec3(9f, 0f, 0f),
                Vec3(-19.5f, 0f, 0f), Vec3(-25f, 0f, -4f), Vec3(19.5f, 0f, 0f), Vec3(25f, 0f, 4f),
                Vec3(-23f, 3.48f, 10.6f), Vec3(-15.5f, 3.48f, 0f), Vec3(23f, 3.48f, -10.6f), Vec3(15.5f, 3.48f, 0f),
                Vec3(-13f, 0f, -15f), Vec3(13f, 0f, 15f)
            ),
            coverPoints = listOf(
                Vec3(-11.5f, 0f, -6.5f), Vec3(11.5f, 0f, 6.5f), Vec3(-6f, 0f, 6f), Vec3(6f, 0f, -6f),
                Vec3(-20f, 0f, -2.5f), Vec3(20f, 0f, 2.5f), Vec3(-15.5f, 3.48f, 3.2f), Vec3(15.5f, 3.48f, -3.2f)
            ),
            worldBounds = wb
        )
    }

    private fun buildCargo(): MapBuildResult {
        val b = Builder()
        val wb = WorldBounds(-40f, 40f, -26f, 26f)

        b.addBox(118f, 0.1f, 86f, 0f, -0.1f, 0f, MatTag.DOCK_CONCRETE, false)
        b.addBox(240f, 0.1f, 120f, 0f, -0.45f, -88f, MatTag.WATER, false)

        // Moored Cargo Ship & Crane
        b.addBox(46f, 5.4f, 13f, 0f, -0.4f, -36.5f, MatTag.STEEL, false)
        b.addBox(12f, 8.2f, 8f, -14f, 5.0f, -36.5f, MatTag.CONTAINER_BLUE, false)
        b.addBox(10f, 4.0f, 6f, 12f, 5.0f, -36.5f, MatTag.CONTAINER_RED, false)
        b.addBox(1.5f, 16f, 1.5f, -18f, 0f, -28.5f, MatTag.CONTAINER_YELLOW, false)
        b.addBox(1.5f, 16f, 1.5f, 18f, 0f, -28.5f, MatTag.CONTAINER_YELLOW, false)
        b.addBox(42f, 1.8f, 2.2f, 0f, 15.2f, -28.5f, MatTag.CONTAINER_YELLOW, false)

        b.createPerimeterWalls(wb, 6.2f, MatTag.STEEL)

        fun addWalkThroughContainer(cx: Float, cy: Float, cz: Float, length: Float, axis: Char, mat: MatTag) {
            val w = 3.0f; val h = 3.05f; val t = 0.18f
            if (axis == 'z') {
                b.addBox(t, h, length, cx - w * 0.5f, cy, cz, mat)
                b.addBox(t, h, length, cx + w * 0.5f, cy, cz, mat)
                b.addBox(w + 0.15f, 0.22f, length, cx, cy + h - 0.22f, cz, mat)
                b.addBox(w - 0.2f, 0.08f, length, cx, cy, cz, MatTag.TREADPLATE, false)
            } else {
                b.addBox(length, h, t, cx, cy, cz - w * 0.5f, mat)
                b.addBox(length, h, t, cx, cy, cz + w * 0.5f, mat)
                b.addBox(length, 0.22f, w + 0.15f, cx, cy + h - 0.22f, cz, mat)
                b.addBox(length, 0.08f, w - 0.2f, cx, cy, cz, MatTag.TREADPLATE, false)
            }
        }

        addWalkThroughContainer(-14.5f, 0f, 4.5f, 8.6f, 'x', MatTag.CONTAINER_RED)
        addWalkThroughContainer(14.5f, 0f, -4.5f, 8.6f, 'x', MatTag.CONTAINER_BLUE)
        addWalkThroughContainer(0f, 0f, -14.5f, 8.2f, 'z', MatTag.CONTAINER_GREEN)
        addWalkThroughContainer(0f, 0f, 14.5f, 8.2f, 'z', MatTag.CONTAINER_YELLOW)

        b.addBox(3.1f, 3.05f, 8.6f, -24f, 0f, 10f, MatTag.CONTAINER_YELLOW)
        b.addBox(3.1f, 3.05f, 8.6f, -24f, 3.05f, 10f, MatTag.CONTAINER_GREEN)
        b.addBox(3.1f, 3.05f, 8.6f, 24f, 0f, -10f, MatTag.CONTAINER_RED)
        b.addBox(3.1f, 3.05f, 8.6f, 24f, 3.05f, -10f, MatTag.CONTAINER_YELLOW)
        b.addBox(8.6f, 3.05f, 3.1f, -18f, 0f, -16f, MatTag.CONTAINER_BLUE)
        b.addBox(8.6f, 3.05f, 3.1f, 18f, 0f, 16f, MatTag.CONTAINER_GREEN)

        // Central Catwalk & Ramps
        b.addBox(11.0f, 0.26f, 8.4f, 0f, 2.8f, 0f, MatTag.TREADPLATE)
        b.addRamp(5.0f, 3.06f, 2.8f, -8.0f, 0f, 0f, 'x', 1, MatTag.TREADPLATE, MatTag.HAZARD)
        b.addRamp(5.0f, 3.06f, 2.8f, 8.0f, 0f, 0f, 'x', -1, MatTag.TREADPLATE, MatTag.HAZARD)
        b.addRailing('x', -4.1f, -5.3f, 5.3f, 3.06f, 0.96f, MatTag.HAZARD)
        b.addRailing('x', 4.1f, -5.3f, 5.3f, 3.06f, 0.96f, MatTag.HAZARD)
        b.addBox(1.5f, 1.1f, 1.5f, -1.8f, 3.06f, -1.6f, MatTag.WOOD)
        b.addBox(1.5f, 1.1f, 1.5f, 1.8f, 3.06f, 1.6f, MatTag.WOOD)

        // West Harbor Dispatch Warehouse
        b.addBox(12.2f, 0.08f, 10.2f, -28f, 0f, -9f, MatTag.TILE, false)
        b.addWallWithOpenings('z', -22f, -14f, -4f, 0f, 3.3f, 0.4f, listOf(Builder.OpeningSpec(-10.6f, -7.4f, 0f, 2.55f)), MatTag.CONCRETE_WALL)
        b.addWallWithOpenings('z', -34f, -14f, -4f, 0f, 3.3f, 0.4f, listOf(Builder.OpeningSpec(-10.5f, -7.5f, 0f, 2.55f)), MatTag.CONCRETE_WALL)
        b.addWallWithOpenings('x', -4f, -34f, -22f, 0f, 3.3f, 0.4f, listOf(Builder.OpeningSpec(-29.5f, -26.5f, 0f, 2.55f)), MatTag.CONCRETE_WALL)
        b.addWallWithOpenings('x', -14f, -34f, -22f, 0f, 3.3f, 0.4f, listOf(Builder.OpeningSpec(-29.5f, -26.5f, 0.95f, 2.35f)), MatTag.CONCRETE_WALL)
        b.addBox(12.4f, 0.24f, 10.4f, -28f, 3.3f, -9f, MatTag.TREADPLATE)
        b.addBox(1.8f, 0.95f, 1.1f, -28f, 0f, -9f, MatTag.WOOD)
        b.addRamp(5.0f, 3.54f, 2.8f, -19.5f, 0f, -9f, 'x', -1, MatTag.TREADPLATE, MatTag.HAZARD)
        b.addRailing('x', -4.0f, -33.6f, -22.4f, 3.54f, 0.92f, MatTag.HAZARD)

        // East Customs Office
        b.addBox(12.2f, 0.08f, 10.2f, 28f, 0f, 9f, MatTag.TILE, false)
        b.addWallWithOpenings('z', 22f, 4f, 14f, 0f, 3.3f, 0.4f, listOf(Builder.OpeningSpec(7.4f, 10.6f, 0f, 2.55f)), MatTag.CONCRETE_WALL)
        b.addWallWithOpenings('z', 34f, 4f, 14f, 0f, 3.3f, 0.4f, listOf(Builder.OpeningSpec(7.4f, 10.6f, 0f, 2.55f)), MatTag.CONCRETE_WALL)
        b.addWallWithOpenings('x', 4f, 22f, 34f, 0f, 3.3f, 0.4f, listOf(Builder.OpeningSpec(26.5f, 29.5f, 0f, 2.55f)), MatTag.CONCRETE_WALL)
        b.addWallWithOpenings('x', 14f, 22f, 34f, 0f, 3.3f, 0.4f, listOf(Builder.OpeningSpec(26.5f, 29.5f, 0.95f, 2.35f)), MatTag.CONCRETE_WALL)
        b.addBox(12.4f, 0.24f, 10.4f, 28f, 3.3f, 9f, MatTag.TREADPLATE)
        b.addBox(1.8f, 0.95f, 1.1f, 28f, 0f, 9f, MatTag.WOOD)
        b.addRamp(5.0f, 3.54f, 2.8f, 19.5f, 0f, 9f, 'x', 1, MatTag.TREADPLATE, MatTag.HAZARD)
        b.addRailing('x', 4.0f, 22.4f, 33.6f, 3.54f, 0.92f, MatTag.HAZARD)

        b.addForklift(-11.5f, -6.5f, 0.5f)
        b.addForklift(11.5f, 6.5f, -2.6f)
        b.addMilitaryTruck(28f, -20f, 1.57f, MatTag.STEEL)

        b.addBox(1.4f, 1.35f, 1.4f, -12f, 0f, 16f, MatTag.WOOD)
        b.addBox(1.4f, 1.35f, 1.4f, 12f, 0f, -16f, MatTag.WOOD)
        b.addDetailedBarrel(-5.5f, 0f, -7.2f, MatTag.BARREL_RED)
        b.addDetailedBarrel(-6.4f, 0f, -6.4f, MatTag.BARREL_HAZARD)
        b.addDetailedBarrel(5.5f, 0f, 7.2f, MatTag.BARREL_BLUE)
        b.addDetailedBarrel(6.4f, 0f, 6.4f, MatTag.BARREL_RED)
        b.addDetailedBarrel(-17f, 0f, 0f, MatTag.BARREL_HAZARD)
        b.addDetailedBarrel(17f, 0f, 0f, MatTag.BARREL_BLUE)

        return MapBuildResult(
            mapId = MapId.CARGO,
            boxes = b.boxes,
            cylinders = b.cylinders,
            colliders = b.colliders,
            blueSpawns = listOf(Vec3(-36f, 0f, 16f), Vec3(-36f, 0f, 0f), Vec3(-35f, 0f, -19f), Vec3(-30f, 0f, 19f)),
            redSpawns = listOf(Vec3(36f, 0f, -16f), Vec3(36f, 0f, 0f), Vec3(35f, 0f, 19f), Vec3(30f, 0f, -19f)),
            ffaSpawns = listOf(Vec3(-35f, 0f, -19f), Vec3(35f, 0f, 19f), Vec3(-35f, 0f, 19f), Vec3(35f, 0f, -19f), Vec3(0f, 0f, -21f), Vec3(0f, 0f, 21f)),
            waypoints = listOf(
                Vec3(0f, 3.06f, 0f), Vec3(-14.5f, 0f, 4.5f), Vec3(14.5f, 0f, -4.5f), Vec3(0f, 0f, -14.5f),
                Vec3(0f, 0f, 14.5f), Vec3(-28f, 0f, -9f), Vec3(-28f, 3.54f, -9f), Vec3(28f, 0f, 9f),
                Vec3(28f, 3.54f, 9f), Vec3(-14f, 0f, -10f), Vec3(14f, 0f, 10f), Vec3(-14f, 0f, 14f), Vec3(14f, 0f, -14f)
            ),
            coverPoints = listOf(
                Vec3(-14.5f, 0f, 4.5f), Vec3(14.5f, 0f, -4.5f), Vec3(-28f, 0f, -9f), Vec3(28f, 0f, 9f),
                Vec3(-12f, 0f, 16f), Vec3(12f, 0f, -16f), Vec3(-1.8f, 3.06f, -3.0f), Vec3(1.8f, 3.06f, 3.0f)
            ),
            worldBounds = wb
        )
    }

    private fun buildKillhouse(): MapBuildResult {
        val b = Builder()
        val wb = WorldBounds(-36f, 36f, -26f, 26f)

        b.addBox(110f, 0.1f, 84f, 0f, -0.1f, 0f, MatTag.ASPHALT, false)
        b.createPerimeterWalls(wb, 6.2f, MatTag.CONCRETE_WALL)

        b.addBox(20.2f, 0.08f, 18.2f, 0f, 0f, 0f, MatTag.TILE, false)
        b.addWallWithOpenings('z', -10f, -9f, 9f, 0f, 3.2f, 0.38f, listOf(Builder.OpeningSpec(-6.5f, -3.5f, 0f, 2.5f), Builder.OpeningSpec(3.5f, 6.5f, 0f, 2.5f)), MatTag.WOOD)
        b.addWallWithOpenings('z', 10f, -9f, 9f, 0f, 3.2f, 0.38f, listOf(Builder.OpeningSpec(-6.5f, -3.5f, 0f, 2.5f), Builder.OpeningSpec(3.5f, 6.5f, 0f, 2.5f)), MatTag.WOOD)
        b.addWallWithOpenings('x', -9f, -10f, 10f, 0f, 3.2f, 0.38f, listOf(Builder.OpeningSpec(-2.2f, 2.2f, 0f, 2.5f), Builder.OpeningSpec(4.5f, 7.8f, 1.0f, 2.35f)), MatTag.CONCRETE_WALL)
        b.addWallWithOpenings('x', 9f, -10f, 10f, 0f, 3.2f, 0.38f, listOf(Builder.OpeningSpec(-2.2f, 2.2f, 0f, 2.5f), Builder.OpeningSpec(-7.8f, -4.5f, 1.0f, 2.35f)), MatTag.CONCRETE_WALL)
        b.addWallWithOpenings('x', 0f, -9.6f, 9.6f, 0f, 3.2f, 0.32f, listOf(Builder.OpeningSpec(-7.2f, -4.2f, 0f, 2.55f), Builder.OpeningSpec(4.2f, 7.2f, 0f, 2.55f)), MatTag.WOOD)
        b.addWallWithOpenings('z', 0f, -8.6f, 8.6f, 0f, 3.2f, 0.32f, listOf(Builder.OpeningSpec(-6.8f, -3.8f, 0f, 2.55f), Builder.OpeningSpec(3.8f, 6.8f, 0f, 2.55f)), MatTag.WOOD)

        // 2nd Story Overwatch Gallery
        b.addBox(20.4f, 0.24f, 6.6f, 0f, 3.0f, -5.8f, MatTag.TREADPLATE)
        b.addBox(20.4f, 0.24f, 6.6f, 0f, 3.0f, 5.8f, MatTag.TREADPLATE)
        b.addBox(6.6f, 0.24f, 5.2f, -6.8f, 3.0f, 0f, MatTag.TREADPLATE)
        b.addBox(6.6f, 0.24f, 5.2f, 6.8f, 3.0f, 0f, MatTag.TREADPLATE)
        b.addRamp(2.8f, 3.24f, 5.2f, 0f, 0f, -11.6f, 'z', 1, MatTag.TREADPLATE, MatTag.HAZARD)
        b.addRamp(2.8f, 3.24f, 5.2f, 0f, 0f, 11.6f, 'z', -1, MatTag.TREADPLATE, MatTag.HAZARD)

        b.addRailing('x', -9.0f, -10.0f, -1.6f, 3.24f, 0.96f, MatTag.HAZARD)
        b.addRailing('x', -9.0f, 1.6f, 10.0f, 3.24f, 0.96f, MatTag.HAZARD)
        b.addRailing('x', 9.0f, -10.0f, -1.6f, 3.24f, 0.96f, MatTag.HAZARD)
        b.addRailing('x', 9.0f, 1.6f, 10.0f, 3.24f, 0.96f, MatTag.HAZARD)
        b.addRailing('z', -10.0f, -9.0f, 9.0f, 3.24f, 0.96f, MatTag.HAZARD)
        b.addRailing('z', 10.0f, -9.0f, 9.0f, 3.24f, 0.96f, MatTag.HAZARD)

        // West Watchtower
        b.addBox(6.5f, 0.28f, 6.5f, -24f, 2.82f, -13f, MatTag.TREADPLATE)
        b.addBox(0.4f, 3.0f, 0.4f, -27f, 0f, -16f, MatTag.CONCRETE_WALL)
        b.addBox(0.4f, 3.0f, 0.4f, -21f, 0f, -16f, MatTag.CONCRETE_WALL)
        b.addBox(0.4f, 3.0f, 0.4f, -27f, 0f, -10f, MatTag.CONCRETE_WALL)
        b.addBox(0.4f, 3.0f, 0.4f, -21f, 0f, -10f, MatTag.CONCRETE_WALL)
        b.addRamp(2.8f, 3.1f, 5.6f, -24f, 0f, -7.0f, 'z', -1, MatTag.TREADPLATE, MatTag.HAZARD)
        b.addRailing('x', -16.1f, -27.1f, -20.9f, 3.1f, 0.95f, MatTag.HAZARD)
        b.addRailing('z', -20.8f, -16.1f, -9.9f, 3.1f, 0.95f, MatTag.HAZARD)

        // East Watchtower
        b.addBox(6.5f, 0.28f, 6.5f, 24f, 2.82f, 13f, MatTag.TREADPLATE)
        b.addBox(0.4f, 3.0f, 0.4f, 27f, 0f, 16f, MatTag.CONCRETE_WALL)
        b.addBox(0.4f, 3.0f, 0.4f, 21f, 0f, 16f, MatTag.CONCRETE_WALL)
        b.addBox(0.4f, 3.0f, 0.4f, 27f, 0f, 10f, MatTag.CONCRETE_WALL)
        b.addBox(0.4f, 3.0f, 0.4f, 21f, 0f, 10f, MatTag.CONCRETE_WALL)
        b.addRamp(2.8f, 3.1f, 5.6f, 24f, 0f, 7.0f, 'z', 1, MatTag.TREADPLATE, MatTag.HAZARD)
        b.addRailing('x', 16.1f, 20.9f, 27.1f, 3.1f, 0.95f, MatTag.HAZARD)
        b.addRailing('z', 20.8f, 9.9f, 16.1f, 3.1f, 0.95f, MatTag.HAZARD)

        b.addBox(0.35f, 2.5f, 7.5f, -18f, 0f, 10f, MatTag.WOOD)
        b.addBox(5.5f, 2.5f, 0.35f, -20.5f, 0f, 14f, MatTag.WOOD)
        b.addBox(0.35f, 2.5f, 7.5f, 18f, 0f, -10f, MatTag.WOOD)
        b.addBox(5.5f, 2.5f, 0.35f, 20.5f, 0f, -14f, MatTag.WOOD)

        for ((tx, tz) in listOf(-15f to 13f, 15f to -13f, -4.5f to -5.5f, 4.5f to 5.5f)) {
            b.addBox(0.65f, 1.55f, 0.08f, tx, 0f, tz, MatTag.TARGET_RED, false)
        }

        b.addHumvee(-22f, 1.5f, 0.4f, false)
        b.addForklift(22f, -1.5f, -2.7f)
        b.addDetailedBarrel(-13.5f, 0f, -4.5f, MatTag.BARREL_HAZARD)
        b.addDetailedBarrel(-14.2f, 0f, -3.5f, MatTag.BARREL_RED)
        b.addDetailedBarrel(13.5f, 0f, 4.5f, MatTag.BARREL_HAZARD)
        b.addDetailedBarrel(14.2f, 0f, 3.5f, MatTag.BARREL_RED)
        b.addBox(2.8f, 1.15f, 0.8f, -14f, 0f, -17f, MatTag.HAZARD)
        b.addBox(2.8f, 1.15f, 0.8f, 14f, 0f, 17f, MatTag.HAZARD)

        return MapBuildResult(
            mapId = MapId.KILLHOUSE,
            boxes = b.boxes,
            cylinders = b.cylinders,
            colliders = b.colliders,
            blueSpawns = listOf(Vec3(-32f, 0f, -6f), Vec3(-32f, 0f, 6f), Vec3(-29f, 0f, -19f), Vec3(-29f, 0f, 19f)),
            redSpawns = listOf(Vec3(32f, 0f, 6f), Vec3(32f, 0f, -6f), Vec3(29f, 0f, 19f), Vec3(29f, 0f, -19f)),
            ffaSpawns = listOf(Vec3(-32f, 0f, -20f), Vec3(32f, 0f, 20f), Vec3(-32f, 0f, 20f), Vec3(32f, 0f, -20f), Vec3(0f, 0f, -22f), Vec3(0f, 0f, 22f)),
            waypoints = listOf(
                Vec3(-5f, 0f, -4.5f), Vec3(5f, 0f, -4.5f), Vec3(-5f, 0f, 4.5f), Vec3(5f, 0f, 4.5f),
                Vec3(0f, 3.24f, -6f), Vec3(0f, 3.24f, 6f), Vec3(-24f, 3.1f, -13f), Vec3(24f, 3.1f, 13f),
                Vec3(-15f, 0f, 8f), Vec3(15f, 0f, -8f), Vec3(-14f, 0f, -14f), Vec3(14f, 0f, 14f)
            ),
            coverPoints = listOf(
                Vec3(-4.5f, 0f, -5f), Vec3(4.5f, 0f, 5f), Vec3(-18f, 0f, 12f), Vec3(18f, 0f, -12f),
                Vec3(-14f, 0f, -18f), Vec3(14f, 0f, 18f), Vec3(-7f, 3.24f, 0f), Vec3(7f, 3.24f, 0f)
            ),
            worldBounds = wb
        )
    }

    private fun buildBazaar(): MapBuildResult {
        val b = Builder()
        val wb = WorldBounds(-38f, 38f, -26f, 26f)

        b.addBox(114f, 0.1f, 84f, 0f, -0.1f, 0f, MatTag.SANDSTONE, false)
        b.createPerimeterWalls(wb, 6.4f, MatTag.SANDSTONE)

        // Central Fountain
        b.addBox(4.8f, 0.72f, 4.8f, 0f, 0f, 0f, MatTag.SANDSTONE)
        b.addBox(1.8f, 2.2f, 1.8f, 0f, 0.72f, 0f, MatTag.TERRACOTTA)

        fun addStall(sx: Float, sz: Float, canopyMat: MatTag) {
            b.addBox(3.4f, 0.95f, 1.4f, sx, 0f, sz, MatTag.WOOD)
            b.addBox(0.16f, 3.1f, 0.16f, sx - 1.5f, 0f, sz - 0.6f, MatTag.WOOD)
            b.addBox(0.16f, 3.1f, 0.16f, sx + 1.5f, 0f, sz - 0.6f, MatTag.WOOD)
            b.addBox(0.16f, 3.1f, 0.16f, sx - 1.5f, 0f, sz + 0.6f, MatTag.WOOD)
            b.addBox(0.16f, 3.1f, 0.16f, sx + 1.5f, 0f, sz + 0.6f, MatTag.WOOD)
            b.addBox(4.0f, 0.14f, 2.4f, sx, 3.1f, sz, canopyMat, false)
        }
        addStall(-6.5f, -4.5f, MatTag.AWNING_RED)
        addStall(6.5f, 4.5f, MatTag.AWNING_BLUE)
        addStall(-6.5f, 4.5f, MatTag.AWNING_BLUE)
        addStall(6.5f, -4.5f, MatTag.AWNING_RED)

        fun buildKasbah(zSide: Int) {
            val zNear = zSide * 11.5f
            val zFar = zSide * 21.5f
            val zMid = zSide * 16.5f
            b.addBox(24.2f, 0.08f, 10.2f, 0f, 0f, zMid, MatTag.TILE, false)
            b.addWallWithOpenings('x', zNear, -12f, 12f, 0f, 3.2f, 0.45f, listOf(Builder.OpeningSpec(-8.6f, -5.4f, 0f, 2.55f), Builder.OpeningSpec(-1.6f, 1.6f, 0f, 2.55f), Builder.OpeningSpec(5.4f, 8.6f, 0f, 2.55f)), MatTag.SANDSTONE)
            b.addWallWithOpenings('x', zFar, -12f, 12f, 0f, 3.2f, 0.45f, listOf(Builder.OpeningSpec(-7.5f, -4.5f, 1.0f, 2.35f), Builder.OpeningSpec(-1.6f, 1.6f, 0f, 2.55f), Builder.OpeningSpec(4.5f, 7.5f, 1.0f, 2.35f)), MatTag.SANDSTONE)
            b.addWallWithOpenings('z', -12f, min(zNear, zFar), max(zNear, zFar), 0f, 3.2f, 0.45f, listOf(Builder.OpeningSpec(zMid - 1.6f, zMid + 1.6f, 0f, 2.55f)), MatTag.SANDSTONE)
            b.addWallWithOpenings('z', 12f, min(zNear, zFar), max(zNear, zFar), 0f, 3.2f, 0.45f, listOf(Builder.OpeningSpec(zMid - 1.6f, zMid + 1.6f, 0f, 2.55f)), MatTag.SANDSTONE)
            b.addWallWithOpenings('z', 0f, min(zNear, zFar) + 0.3f, max(zNear, zFar) - 0.3f, 0f, 3.2f, 0.34f, listOf(Builder.OpeningSpec(zMid - 1.6f, zMid + 1.6f, 0f, 2.55f)), MatTag.TERRACOTTA)
            b.addBox(1.8f, 1.05f, 1.2f, -5.5f, 0f, zMid, MatTag.WOOD)
            b.addBox(1.8f, 1.05f, 1.2f, 5.5f, 0f, zMid, MatTag.WOOD)

            b.addBox(24.4f, 0.24f, 10.4f, 0f, 2.96f, zMid, MatTag.SANDSTONE)
            b.addRamp(5.6f, 3.2f, 3.2f, -14.8f, 0f, zMid, 'x', 1, MatTag.SANDSTONE, MatTag.TERRACOTTA)
            b.addRamp(5.6f, 3.2f, 3.2f, 14.8f, 0f, zMid, 'x', -1, MatTag.SANDSTONE, MatTag.TERRACOTTA)
            b.addRailing('x', zNear - zSide * 0.2f, -11.6f, 11.6f, 3.2f, 0.96f, MatTag.TERRACOTTA)
            b.addRailing('x', zFar + zSide * 0.2f, -11.6f, 11.6f, 3.2f, 0.96f, MatTag.TERRACOTTA)
        }
        buildKasbah(-1)
        buildKasbah(1)

        fun addAlleyShop(xSign: Int) {
            val xC = xSign * 24.5f
            b.addBox(7.2f, 0.08f, 13.0f, xC, 0f, 0f, MatTag.TILE, false)
            b.addWallWithOpenings('z', xC - xSign * 3.5f, -6.5f, 6.5f, 0f, 3.2f, 0.4f, listOf(Builder.OpeningSpec(-1.6f, 1.6f, 0f, 2.55f)), MatTag.TERRACOTTA)
            b.addWallWithOpenings('z', xC + xSign * 3.5f, -6.5f, 6.5f, 0f, 3.2f, 0.4f, listOf(Builder.OpeningSpec(-1.6f, 1.6f, 0f, 2.55f)), MatTag.TERRACOTTA)
            b.addWallWithOpenings('x', -6.5f, xC - 3.3f, xC + 3.3f, 0f, 3.2f, 0.4f, listOf(Builder.OpeningSpec(xC - 1.5f, xC + 1.5f, 0f, 2.55f)), MatTag.SANDSTONE)
            b.addWallWithOpenings('x', 6.5f, xC - 3.3f, xC + 3.3f, 0f, 3.2f, 0.4f, listOf(Builder.OpeningSpec(xC - 1.5f, xC + 1.5f, 0f, 2.55f)), MatTag.SANDSTONE)
            b.addBox(7.4f, 0.24f, 13.2f, xC, 3.2f, 0f, MatTag.SANDSTONE)
            b.addBox(1.5f, 1.0f, 1.5f, xC, 0f, 2.5f, MatTag.WOOD)
        }
        addAlleyShop(-1)
        addAlleyShop(1)

        b.addHumvee(-14.5f, 5.2f, 0.6f, true)
        b.addMilitaryTruck(14.5f, -5.2f, -2.5f, MatTag.SANDSTONE)
        b.addDetailedBarrel(-11.5f, 0f, -2.5f, MatTag.BARREL_HAZARD)
        b.addDetailedBarrel(-12.2f, 0f, -1.6f, MatTag.BARREL_RED)
        b.addDetailedBarrel(11.5f, 0f, 2.5f, MatTag.BARREL_HAZARD)
        b.addDetailedBarrel(12.2f, 0f, 1.6f, MatTag.BARREL_RED)
        b.addBox(1.5f, 1.2f, 1.5f, -2.5f, 0f, -7.2f, MatTag.WOOD)
        b.addBox(1.5f, 1.2f, 1.5f, 2.5f, 0f, 7.2f, MatTag.WOOD)

        return MapBuildResult(
            mapId = MapId.BAZAAR,
            boxes = b.boxes,
            cylinders = b.cylinders,
            colliders = b.colliders,
            blueSpawns = listOf(Vec3(-34f, 0f, -8f), Vec3(-34f, 0f, 8f), Vec3(-32f, 0f, -18f), Vec3(-32f, 0f, 18f)),
            redSpawns = listOf(Vec3(34f, 0f, 8f), Vec3(34f, 0f, -8f), Vec3(32f, 0f, 18f), Vec3(32f, 0f, -18f)),
            ffaSpawns = listOf(Vec3(-34f, 0f, -19f), Vec3(34f, 0f, 19f), Vec3(-34f, 0f, 19f), Vec3(34f, 0f, -19f), Vec3(0f, 0f, -24f), Vec3(0f, 0f, 24f)),
            waypoints = listOf(
                Vec3(-3.5f, 0f, 0f), Vec3(3.5f, 0f, 0f), Vec3(0f, 0f, -6f), Vec3(0f, 0f, 6f),
                Vec3(0f, 0f, -16.5f), Vec3(0f, 0f, 16.5f), Vec3(0f, 3.2f, -16.5f), Vec3(0f, 3.2f, 16.5f),
                Vec3(-24.5f, 0f, 0f), Vec3(24.5f, 0f, 0f), Vec3(-12f, 0f, -8f), Vec3(12f, 0f, 8f)
            ),
            coverPoints = listOf(
                Vec3(-6.5f, 0f, -6.5f), Vec3(6.5f, 0f, 6.5f), Vec3(-3.5f, 0f, 3.5f), Vec3(3.5f, 0f, -3.5f),
                Vec3(-24.5f, 0f, 0f), Vec3(24.5f, 0f, 0f), Vec3(-5f, 3.2f, -14f), Vec3(5f, 3.2f, 14f)
            ),
            worldBounds = wb
        )
    }
}
