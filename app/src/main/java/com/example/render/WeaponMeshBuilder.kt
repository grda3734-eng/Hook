package com.example.render

import android.opengl.GLES30
import android.opengl.Matrix
import com.example.engine.GameEngine
import com.example.engine.Vec3
import com.example.model.MeleeId
import com.example.model.SkinId
import com.example.model.WeaponId
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

enum class PrimitiveShape {
    CUBE,
    CYLINDER,
    OCTAHEDRON,
    SPHERE,
    QUAD
}

enum class PartMaterialRole {
    SKIN,
    DARK_STEEL,
    BRUSHED_STEEL,
    POLYMER,
    WALNUT,
    BRASS,
    TITANIUM,
    OBSIDIAN,
    VIOLET_PLASMA,
    CYAN_ENERGY,
    MAGMA_TIP,
    CRYSTAL_MAG,
    CRYSTAL_CORE,
    RETICLE,
    OPTIC_GLASS,
    SHELL_RED,
    AMBER_MAG,
    MEDKIT_WHITE,
    MEDKIT_RED,
    MEDKIT_BIO
}

enum class PartAttachGroup {
    BASE,
    MAG,
    CHARGING
}

data class ModelPart(
    val shape: PrimitiveShape,
    val role: PartMaterialRole,
    val group: PartAttachGroup = PartAttachGroup.BASE,
    val sx: Float,
    val sy: Float,
    val sz: Float,
    val px: Float,
    val py: Float,
    val pz: Float,
    val rx: Float = 0f,
    val ry: Float = 0f,
    val rz: Float = 0f,
    val additive: Boolean = false
)

class MeshVbo(vertices: FloatArray) {
    val vboId: Int
    val vertexCount: Int = vertices.size / 8 // x,y,z, nx,ny,nz, u,v

    init {
        val ids = IntArray(1)
        GLES30.glGenBuffers(1, ids, 0)
        vboId = ids[0]
        val buf: FloatBuffer = ByteBuffer.allocateDirect(vertices.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
        buf.put(vertices).position(0)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vboId)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, vertices.size * 4, buf, GLES30.GL_STATIC_DRAW)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
    }

    fun release() {
        GLES30.glDeleteBuffers(1, intArrayOf(vboId), 0)
    }
}

class PrimitiveLibrary {
    lateinit var cube: MeshVbo
        private set
    lateinit var cylinder: MeshVbo
        private set
    lateinit var octahedron: MeshVbo
        private set
    lateinit var sphere: MeshVbo
        private set
    lateinit var quad: MeshVbo
        private set

    fun init() {
        cube = MeshVbo(buildUnitCube())
        cylinder = MeshVbo(buildUnitCylinder(16))
        octahedron = MeshVbo(buildUnitOctahedron())
        sphere = MeshVbo(buildUnitSphere(10, 14))
        quad = MeshVbo(buildUnitQuad())
    }

    fun get(shape: PrimitiveShape): MeshVbo = when (shape) {
        PrimitiveShape.CUBE -> cube
        PrimitiveShape.CYLINDER -> cylinder
        PrimitiveShape.OCTAHEDRON -> octahedron
        PrimitiveShape.SPHERE -> sphere
        PrimitiveShape.QUAD -> quad
    }

    fun release() {
        cube.release()
        cylinder.release()
        octahedron.release()
        sphere.release()
        quad.release()
    }

    companion object {
        fun buildUnitCube(): FloatArray {
            // 6 faces * 6 vertices * 8 floats
            val d = FloatArray(36 * 8)
            var idx = 0
            fun v(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, u: Float, vv: Float) {
                d[idx++] = x; d[idx++] = y; d[idx++] = z
                d[idx++] = nx; d[idx++] = ny; d[idx++] = nz
                d[idx++] = u; d[idx++] = vv
            }
            fun face(
                x0: Float, y0: Float, z0: Float,
                x1: Float, y1: Float, z1: Float,
                x2: Float, y2: Float, z2: Float,
                x3: Float, y3: Float, z3: Float,
                nx: Float, ny: Float, nz: Float
            ) {
                v(x0, y0, z0, nx, ny, nz, 0f, 1f)
                v(x1, y1, z1, nx, ny, nz, 1f, 1f)
                v(x2, y2, z2, nx, ny, nz, 1f, 0f)
                v(x0, y0, z0, nx, ny, nz, 0f, 1f)
                v(x2, y2, z2, nx, ny, nz, 1f, 0f)
                v(x3, y3, z3, nx, ny, nz, 0f, 0f)
            }
            val h = 0.5f
            // +Z
            face(-h, -h, h, h, -h, h, h, h, h, -h, h, h, 0f, 0f, 1f)
            // -Z
            face(h, -h, -h, -h, -h, -h, -h, h, -h, h, h, -h, 0f, 0f, -1f)
            // +X
            face(h, -h, h, h, -h, -h, h, h, -h, h, h, h, 1f, 0f, 0f)
            // -X
            face(-h, -h, -h, -h, -h, h, -h, h, h, -h, h, -h, -1f, 0f, 0f)
            // +Y
            face(-h, h, h, h, h, h, h, h, -h, -h, h, -h, 0f, 1f, 0f)
            // -Y
            face(-h, -h, -h, h, -h, -h, h, -h, h, -h, -h, h, 0f, -1f, 0f)
            return d
        }

        fun buildUnitCylinder(segments: Int): FloatArray {
            // Side quads (6 verts/seg) + Top cap (3 verts/seg) + Bottom cap (3 verts/seg) = 12 verts/seg
            val d = FloatArray(segments * 12 * 8)
            var idx = 0
            fun v(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, u: Float, vv: Float) {
                d[idx++] = x; d[idx++] = y; d[idx++] = z
                d[idx++] = nx; d[idx++] = ny; d[idx++] = nz
                d[idx++] = u; d[idx++] = vv
            }
            val r = 0.5f
            val hh = 0.5f
            for (i in 0 until segments) {
                val a0 = (i.toFloat() / segments) * (2f * PI.toFloat())
                val a1 = ((i + 1).toFloat() / segments) * (2f * PI.toFloat())
                val c0 = cos(a0); val s0 = sin(a0)
                val c1 = cos(a1); val s1 = sin(a1)
                val u0 = i.toFloat() / segments
                val u1 = (i + 1).toFloat() / segments

                // Side
                v(c0 * r, -hh, s0 * r, c0, 0f, s0, u0, 1f)
                v(c1 * r, -hh, s1 * r, c1, 0f, s1, u1, 1f)
                v(c1 * r, hh, s1 * r, c1, 0f, s1, u1, 0f)
                v(c0 * r, -hh, s0 * r, c0, 0f, s0, u0, 1f)
                v(c1 * r, hh, s1 * r, c1, 0f, s1, u1, 0f)
                v(c0 * r, hh, s0 * r, c0, 0f, s0, u0, 0f)

                // Top cap
                v(0f, hh, 0f, 0f, 1f, 0f, 0.5f, 0.5f)
                v(c1 * r, hh, s1 * r, 0f, 1f, 0f, c1 * 0.5f + 0.5f, s1 * 0.5f + 0.5f)
                v(c0 * r, hh, s0 * r, 0f, 1f, 0f, c0 * 0.5f + 0.5f, s0 * 0.5f + 0.5f)

                // Bottom cap
                v(0f, -hh, 0f, 0f, -1f, 0f, 0.5f, 0.5f)
                v(c0 * r, -hh, s0 * r, 0f, -1f, 0f, c0 * 0.5f + 0.5f, s0 * 0.5f + 0.5f)
                v(c1 * r, -hh, s1 * r, 0f, -1f, 0f, c1 * 0.5f + 0.5f, s1 * 0.5f + 0.5f)
            }
            return d
        }

        fun buildUnitOctahedron(): FloatArray {
            val top = floatArrayOf(0f, 0.5f, 0f)
            val bot = floatArrayOf(0f, -0.5f, 0f)
            val p0 = floatArrayOf(0.5f, 0f, 0f)
            val p1 = floatArrayOf(0f, 0f, 0.5f)
            val p2 = floatArrayOf(-0.5f, 0f, 0f)
            val p3 = floatArrayOf(0f, 0f, -0.5f)
            val tris = listOf(
                Triple(top, p1, p0), Triple(top, p0, p3), Triple(top, p3, p2), Triple(top, p2, p1),
                Triple(bot, p0, p1), Triple(bot, p3, p0), Triple(bot, p2, p3), Triple(bot, p1, p2)
            )
            val d = FloatArray(tris.size * 3 * 8)
            var idx = 0
            for ((a, b, c) in tris) {
                val ux = b[0] - a[0]; val uy = b[1] - a[1]; val uz = b[2] - a[2]
                val vx = c[0] - a[0]; val vy = c[1] - a[1]; val vz = c[2] - a[2]
                var nx = uy * vz - uz * vy
                var ny = uz * vx - ux * vz
                var nz = ux * vy - uy * vx
                val len = max(1e-5f, kotlin.math.sqrt(nx * nx + ny * ny + nz * nz))
                nx /= len; ny /= len; nz /= len
                val uvs = arrayOf(0.5f to 0f, 0f to 1f, 1f to 1f)
                val pts = arrayOf(a, b, c)
                for (k in 0..2) {
                    d[idx++] = pts[k][0]; d[idx++] = pts[k][1]; d[idx++] = pts[k][2]
                    d[idx++] = nx; d[idx++] = ny; d[idx++] = nz
                    d[idx++] = uvs[k].first; d[idx++] = uvs[k].second
                }
            }
            return d
        }

        fun buildUnitSphere(stacks: Int, slices: Int): FloatArray {
            val d = FloatArray(stacks * slices * 6 * 8)
            var idx = 0
            fun v(x: Float, y: Float, z: Float, u: Float, vv: Float) {
                d[idx++] = x * 0.5f; d[idx++] = y * 0.5f; d[idx++] = z * 0.5f
                d[idx++] = x; d[idx++] = y; d[idx++] = z
                d[idx++] = u; d[idx++] = vv
            }
            for (i in 0 until stacks) {
                val phi0 = PI.toFloat() * i / stacks
                val phi1 = PI.toFloat() * (i + 1) / stacks
                val y0 = cos(phi0); val r0 = sin(phi0)
                val y1 = cos(phi1); val r1 = sin(phi1)
                for (j in 0 until slices) {
                    val th0 = 2f * PI.toFloat() * j / slices
                    val th1 = 2f * PI.toFloat() * (j + 1) / slices
                    val x00 = r0 * cos(th0); val z00 = r0 * sin(th0)
                    val x01 = r0 * cos(th1); val z01 = r0 * sin(th1)
                    val x10 = r1 * cos(th0); val z10 = r1 * sin(th0)
                    val x11 = r1 * cos(th1); val z11 = r1 * sin(th1)
                    val u0 = j.toFloat() / slices; val u1 = (j + 1).toFloat() / slices
                    val v0 = i.toFloat() / stacks; val v1 = (i + 1).toFloat() / stacks
                    v(x00, y0, z00, u0, v0)
                    v(x10, y1, z10, u0, v1)
                    v(x11, y1, z11, u1, v1)
                    v(x00, y0, z00, u0, v0)
                    v(x11, y1, z11, u1, v1)
                    v(x01, y0, z01, u1, v0)
                }
            }
            return d
        }

        fun buildUnitQuad(): FloatArray {
            // Double-visible front quad on XY plane [-0.5, 0.5] facing +Z
            return floatArrayOf(
                -0.5f, -0.5f, 0f, 0f, 0f, 1f, 0f, 1f,
                 0.5f, -0.5f, 0f, 0f, 0f, 1f, 1f, 1f,
                 0.5f,  0.5f, 0f, 0f, 0f, 1f, 1f, 0f,
                -0.5f, -0.5f, 0f, 0f, 0f, 1f, 0f, 1f,
                 0.5f,  0.5f, 0f, 0f, 0f, 1f, 1f, 0f,
                -0.5f,  0.5f, 0f, 0f, 0f, 1f, 0f, 0f
            )
        }
    }
}

object WeaponBlueprintFactory {
    private val halfPi = PI.toFloat() / 2f

    val weaponParts: Map<WeaponId, List<ModelPart>> = WeaponId.entries.associateWith { buildFirearmParts(it) }
    val meleeParts: Map<MeleeId, List<ModelPart>> = MeleeId.entries.associateWith { buildMeleeParts(it) }
    val medkitParts: List<ModelPart> = buildMedkitParts()

    private fun buildFirearmParts(id: WeaponId): List<ModelPart> {
        val parts = ArrayList<ModelPart>()
        val mount = GameEngine.WEAPON_MOUNTS.getValue(id)
        when (id) {
            WeaponId.M4A1 -> {
                // Upper + Lower Receiver
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.SKIN, sx = 0.052f, sy = 0.068f, sz = 0.27f, px = 0f, py = 0.004f, pz = 0f)
                parts += ModelPart(PrimitiveShape.CYLINDER, PartMaterialRole.DARK_STEEL, sx = 0.042f, sy = 0.25f, sz = 0.042f, px = 0f, py = 0.022f, pz = -0.005f, rx = halfPi)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.BRUSHED_STEEL, sx = 0.054f, sy = 0.022f, sz = 0.072f, px = 0.005f, py = 0.016f, pz = -0.02f)
                // Picatinny rail
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.DARK_STEEL, sx = 0.026f, sy = 0.007f, sz = 0.43f, px = 0f, py = 0.041f, pz = -0.105f)
                // Charging Handle
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.DARK_STEEL, PartAttachGroup.CHARGING, sx = 0.018f, sy = 0.01f, sz = 0.065f, px = 0f, py = 0.034f, pz = -0.02f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.DARK_STEEL, PartAttachGroup.CHARGING, sx = 0.056f, sy = 0.012f, sz = 0.018f, px = 0f, py = 0.034f, pz = 0.012f)
                // Handguard + Rail Covers
                parts += ModelPart(PrimitiveShape.CYLINDER, PartMaterialRole.SKIN, sx = 0.058f, sy = 0.25f, sz = 0.058f, px = 0f, py = 0.01f, pz = -0.255f, rx = halfPi)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.POLYMER, sx = 0.016f, sy = 0.022f, sz = 0.16f, px = -0.028f, py = 0.008f, pz = -0.25f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.POLYMER, sx = 0.016f, sy = 0.022f, sz = 0.16f, px = 0.028f, py = 0.008f, pz = -0.25f)
                // Barrel + Flash Hider
                parts += ModelPart(PrimitiveShape.CYLINDER, PartMaterialRole.DARK_STEEL, sx = 0.024f, sy = 0.30f, sz = 0.024f, px = 0f, py = 0.01f, pz = -0.50f, rx = halfPi)
                parts += ModelPart(PrimitiveShape.CYLINDER, PartMaterialRole.DARK_STEEL, sx = 0.034f, sy = 0.055f, sz = 0.034f, px = 0f, py = 0.01f, pz = -0.67f, rx = halfPi)
                // Foregrip & Pistol Grip
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.POLYMER, sx = 0.032f, sy = 0.072f, sz = 0.048f, px = 0f, py = -0.052f, pz = -0.24f, rx = 0.25f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.POLYMER, sx = 0.034f, sy = 0.105f, sz = 0.044f, px = 0f, py = -0.072f, pz = 0.095f, rx = -0.32f)
                // Curved STANAG Mag
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.SKIN, PartAttachGroup.MAG, sx = 0.028f, sy = 0.11f, sz = 0.058f, px = 0f, py = -0.035f, pz = 0f, rx = 0.12f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.SKIN, PartAttachGroup.MAG, sx = 0.028f, sy = 0.085f, sz = 0.056f, px = 0f, py = -0.108f, pz = -0.015f, rx = 0.28f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.DARK_STEEL, PartAttachGroup.MAG, sx = 0.032f, sy = 0.014f, sz = 0.068f, px = 0f, py = -0.145f, pz = -0.026f, rx = -0.18f)
                // Buffer Tube + Crane Stock
                parts += ModelPart(PrimitiveShape.CYLINDER, PartMaterialRole.DARK_STEEL, sx = 0.038f, sy = 0.19f, sz = 0.038f, px = 0f, py = 0.008f, pz = 0.21f, rx = halfPi)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.SKIN, sx = 0.046f, sy = 0.088f, sz = 0.15f, px = 0f, py = -0.018f, pz = 0.29f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.POLYMER, sx = 0.048f, sy = 0.105f, sz = 0.024f, px = 0f, py = -0.028f, pz = 0.375f)
                // Hollow EOTech Holo Sight (left, right, top, bottom frame + clear glass + reticle dot)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.DARK_STEEL, sx = 0.044f, sy = 0.009f, sz = 0.082f, px = 0f, py = 0.048f, pz = -0.01f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.DARK_STEEL, sx = 0.0045f, sy = 0.042f, sz = 0.074f, px = -0.021f, py = 0.073f, pz = -0.01f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.DARK_STEEL, sx = 0.0045f, sy = 0.042f, sz = 0.074f, px = 0.021f, py = 0.073f, pz = -0.01f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.DARK_STEEL, sx = 0.0465f, sy = 0.0045f, sz = 0.074f, px = 0f, py = 0.094f, pz = -0.01f)
                parts += ModelPart(PrimitiveShape.SPHERE, PartMaterialRole.RETICLE, sx = 0.0036f, sy = 0.0036f, sz = 0.0036f, px = 0f, py = 0.074f, pz = -0.01f, additive = true)
            }
            WeaponId.AK47 -> {
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.SKIN, sx = 0.048f, sy = 0.056f, sz = 0.265f, px = 0f, py = 0.004f, pz = 0f)
                parts += ModelPart(PrimitiveShape.CYLINDER, PartMaterialRole.DARK_STEEL, sx = 0.042f, sy = 0.24f, sz = 0.042f, px = 0f, py = 0.022f, pz = 0f, rx = halfPi)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.BRUSHED_STEEL, sx = 0.012f, sy = 0.018f, sz = 0.075f, px = 0.024f, py = 0.014f, pz = -0.015f)
                // Charging handle
                parts += ModelPart(PrimitiveShape.CYLINDER, PartMaterialRole.BRUSHED_STEEL, PartAttachGroup.CHARGING, sx = 0.013f, sy = 0.026f, sz = 0.013f, px = 0.032f, py = 0.016f, pz = 0f, rz = halfPi)
                // Walnut Handguards
                parts += ModelPart(PrimitiveShape.CYLINDER, PartMaterialRole.WALNUT, sx = 0.044f, sy = 0.18f, sz = 0.044f, px = 0f, py = -0.002f, pz = -0.235f, rx = halfPi)
                parts += ModelPart(PrimitiveShape.CYLINDER, PartMaterialRole.WALNUT, sx = 0.034f, sy = 0.16f, sz = 0.034f, px = 0f, py = 0.024f, pz = -0.235f, rx = halfPi)
                // Barrel + Gas Tube
                parts += ModelPart(PrimitiveShape.CYLINDER, PartMaterialRole.DARK_STEEL, sx = 0.024f, sy = 0.34f, sz = 0.024f, px = 0f, py = 0.006f, pz = -0.49f, rx = halfPi)
                parts += ModelPart(PrimitiveShape.CYLINDER, PartMaterialRole.DARK_STEEL, sx = 0.018f, sy = 0.12f, sz = 0.018f, px = 0f, py = 0.028f, pz = -0.37f, rx = halfPi)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.DARK_STEEL, sx = 0.016f, sy = 0.032f, sz = 0.022f, px = 0f, py = 0.025f, pz = -0.58f)
                // Wood Stock + Bakelite Grip
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.WALNUT, sx = 0.036f, sy = 0.076f, sz = 0.22f, px = 0f, py = -0.026f, pz = 0.24f, rx = 0.16f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.DARK_STEEL, sx = 0.038f, sy = 0.095f, sz = 0.014f, px = 0f, py = -0.042f, pz = 0.352f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.POLYMER, sx = 0.032f, sy = 0.10f, sz = 0.04f, px = 0f, py = -0.068f, pz = 0.092f, rx = -0.30f)
                // Banana Mag
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.SKIN, PartAttachGroup.MAG, sx = 0.026f, sy = 0.10f, sz = 0.056f, px = 0f, py = -0.032f, pz = 0f, rx = 0.14f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.SKIN, PartAttachGroup.MAG, sx = 0.026f, sy = 0.095f, sz = 0.054f, px = 0f, py = -0.108f, pz = -0.028f, rx = 0.42f)
                // Open-Frame Kobra Reflex Sight
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.DARK_STEEL, sx = 0.012f, sy = 0.022f, sz = 0.09f, px = -0.026f, py = 0.028f, pz = 0.02f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.DARK_STEEL, sx = 0.042f, sy = 0.008f, sz = 0.068f, px = 0f, py = 0.047f, pz = 0f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.DARK_STEEL, sx = 0.004f, sy = 0.038f, sz = 0.058f, px = -0.019f, py = 0.069f, pz = -0.002f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.DARK_STEEL, sx = 0.004f, sy = 0.038f, sz = 0.058f, px = 0.019f, py = 0.069f, pz = -0.002f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.DARK_STEEL, sx = 0.042f, sy = 0.004f, sz = 0.05f, px = 0f, py = 0.088f, pz = -0.002f)
                parts += ModelPart(PrimitiveShape.SPHERE, PartMaterialRole.RETICLE, sx = 0.0036f, sy = 0.0036f, sz = 0.0036f, px = 0f, py = 0.068f, pz = -0.006f, additive = true)
            }
            WeaponId.AK47_MYTHIC -> {
                // Obsidian Receiver + Swept Titanium Fins + Violet/Cyan Plasma Core
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.OBSIDIAN, sx = 0.048f, sy = 0.058f, sz = 0.29f, px = 0f, py = 0.004f, pz = 0f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.TITANIUM, sx = 0.008f, sy = 0.026f, sz = 0.51f, px = -0.022f, py = 0.026f, pz = -0.145f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.TITANIUM, sx = 0.008f, sy = 0.026f, sz = 0.51f, px = 0.022f, py = 0.026f, pz = -0.145f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.VIOLET_PLASMA, sx = 0.03f, sy = 0.024f, sz = 0.45f, px = 0f, py = 0.023f, pz = -0.15f)
                for (rib in 0 until 9) {
                    val rz = 0.055f - rib * 0.052f
                    parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.CYAN_ENERGY, sx = 0.037f, sy = 0.014f, sz = 0.014f, px = 0f, py = 0.024f, pz = rz)
                }
                parts += ModelPart(PrimitiveShape.OCTAHEDRON, PartMaterialRole.CRYSTAL_CORE, sx = 0.032f, sy = 0.032f, sz = 0.032f, px = 0.024f, py = 0.005f, pz = -0.04f)
                parts += ModelPart(PrimitiveShape.OCTAHEDRON, PartMaterialRole.CRYSTAL_CORE, sx = 0.032f, sy = 0.032f, sz = 0.032f, px = -0.024f, py = 0.005f, pz = -0.04f)
                // Charging Handle
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.TITANIUM, PartAttachGroup.CHARGING, sx = 0.026f, sy = 0.011f, sz = 0.014f, px = 0.032f, py = 0.015f, pz = 0f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.CYAN_ENERGY, PartAttachGroup.CHARGING, sx = 0.009f, sy = 0.012f, sz = 0.012f, px = 0.046f, py = 0.015f, pz = 0f)
                // Handguard + Barrel + Winged Muzzle Brake
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.OBSIDIAN, sx = 0.044f, sy = 0.036f, sz = 0.27f, px = 0f, py = -0.004f, pz = -0.25f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.CYAN_ENERGY, sx = 0.018f, sy = 0.006f, sz = 0.24f, px = 0f, py = -0.023f, pz = -0.25f)
                parts += ModelPart(PrimitiveShape.CYLINDER, PartMaterialRole.TITANIUM, sx = 0.024f, sy = 0.36f, sz = 0.024f, px = 0f, py = 0.005f, pz = -0.52f, rx = halfPi)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.TITANIUM, sx = 0.028f, sy = 0.028f, sz = 0.08f, px = 0f, py = 0.022f, pz = -0.63f, rx = -0.22f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.MAGMA_TIP, sx = 0.024f, sy = 0.009f, sz = 0.052f, px = 0f, py = 0.014f, pz = -0.65f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.CYAN_ENERGY, sx = 0.016f, sy = 0.012f, sz = 0.032f, px = 0f, py = 0.002f, pz = -0.675f)
                // Skeletal Stock + Grip
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.OBSIDIAN, sx = 0.034f, sy = 0.052f, sz = 0.22f, px = 0f, py = -0.02f, pz = 0.24f, rx = 0.14f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.VIOLET_PLASMA, sx = 0.014f, sy = 0.022f, sz = 0.16f, px = 0f, py = -0.016f, pz = 0.24f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.TITANIUM, sx = 0.038f, sy = 0.105f, sz = 0.018f, px = 0f, py = -0.044f, pz = 0.355f)
                parts += ModelPart(PrimitiveShape.CYLINDER, PartMaterialRole.TITANIUM, sx = 0.01f, sy = 0.21f, sz = 0.01f, px = 0f, py = 0.024f, pz = 0.24f, rx = halfPi)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.POLYMER, sx = 0.032f, sy = 0.10f, sz = 0.04f, px = 0f, py = -0.068f, pz = 0.095f, rx = -0.3f)
                // Crystalline Banana Mag
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.CRYSTAL_MAG, PartAttachGroup.MAG, sx = 0.03f, sy = 0.10f, sz = 0.058f, px = 0f, py = -0.032f, pz = 0f, rx = 0.14f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.CRYSTAL_MAG, PartAttachGroup.MAG, sx = 0.03f, sy = 0.10f, sz = 0.056f, px = 0f, py = -0.11f, pz = -0.03f, rx = 0.42f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.CRYSTAL_CORE, PartAttachGroup.MAG, sx = 0.016f, sy = 0.12f, sz = 0.028f, px = 0f, py = -0.08f, pz = -0.02f, rx = 0.32f)
                for (c in 0 until 4) {
                    parts += ModelPart(
                        PrimitiveShape.OCTAHEDRON, PartMaterialRole.CRYSTAL_MAG, PartAttachGroup.MAG,
                        sx = 0.028f, sy = 0.048f, sz = 0.032f,
                        px = 0f, py = -0.018f - c * 0.034f, pz = -0.036f - c * 0.014f,
                        rx = 0.35f + c * 0.12f, ry = 0.4f * c, rz = 0.2f
                    )
                }
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.TITANIUM, PartAttachGroup.MAG, sx = 0.034f, sy = 0.016f, sz = 0.068f, px = 0f, py = -0.16f, pz = -0.062f, rx = -0.35f)
                // Mythic Holo Sight
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.TITANIUM, sx = 0.044f, sy = 0.008f, sz = 0.072f, px = 0f, py = 0.048f, pz = 0f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.OBSIDIAN, sx = 0.0045f, sy = 0.038f, sz = 0.062f, px = -0.02f, py = 0.07f, pz = -0.002f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.OBSIDIAN, sx = 0.0045f, sy = 0.038f, sz = 0.062f, px = 0.02f, py = 0.07f, pz = -0.002f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.TITANIUM, sx = 0.045f, sy = 0.0045f, sz = 0.052f, px = 0f, py = 0.089f, pz = -0.002f)
                parts += ModelPart(PrimitiveShape.SPHERE, PartMaterialRole.RETICLE, sx = 0.0036f, sy = 0.0036f, sz = 0.0036f, px = 0f, py = 0.069f, pz = -0.006f, additive = true)
            }
            WeaponId.P90 -> {
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.SKIN, sx = 0.054f, sy = 0.095f, sz = 0.45f, px = 0f, py = -0.008f, pz = 0.01f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.POLYMER, sx = 0.036f, sy = 0.078f, sz = 0.042f, px = 0f, py = -0.038f, pz = 0.01f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.POLYMER, sx = 0.056f, sy = 0.095f, sz = 0.02f, px = 0f, py = -0.012f, pz = 0.225f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.DARK_STEEL, sx = 0.038f, sy = 0.028f, sz = 0.16f, px = 0f, py = 0.058f, pz = -0.12f)
                parts += ModelPart(PrimitiveShape.CYLINDER, PartMaterialRole.DARK_STEEL, PartAttachGroup.CHARGING, sx = 0.012f, sy = 0.022f, sz = 0.012f, px = -0.028f, py = 0.032f, pz = 0f, rz = halfPi)
                // Top Translucent P90 Mag
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.AMBER_MAG, PartAttachGroup.MAG, sx = 0.046f, sy = 0.026f, sz = 0.24f, px = 0f, py = 0f, pz = 0f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.BRUSHED_STEEL, PartAttachGroup.MAG, sx = 0.032f, sy = 0.012f, sz = 0.19f, px = 0f, py = 0f, pz = 0f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.SKIN, PartAttachGroup.MAG, sx = 0.048f, sy = 0.028f, sz = 0.032f, px = 0f, py = 0.002f, pz = 0.11f)
                // Suppressor
                parts += ModelPart(PrimitiveShape.CYLINDER, PartMaterialRole.DARK_STEEL, sx = 0.042f, sy = 0.16f, sz = 0.042f, px = 0f, py = 0.026f, pz = -0.35f, rx = halfPi)
                // Micro Reflex
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.DARK_STEEL, sx = 0.036f, sy = 0.007f, sz = 0.054f, px = 0f, py = 0.078f, pz = -0.12f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.DARK_STEEL, sx = 0.0038f, sy = 0.03f, sz = 0.036f, px = -0.0165f, py = 0.095f, pz = -0.12f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.DARK_STEEL, sx = 0.0038f, sy = 0.03f, sz = 0.036f, px = 0.0165f, py = 0.095f, pz = -0.12f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.DARK_STEEL, sx = 0.0368f, sy = 0.0038f, sz = 0.036f, px = 0f, py = 0.11f, pz = -0.12f)
                parts += ModelPart(PrimitiveShape.SPHERE, PartMaterialRole.RETICLE, sx = 0.0036f, sy = 0.0036f, sz = 0.0036f, px = 0f, py = 0.095f, pz = -0.12f, additive = true)
            }
            WeaponId.SHOTGUN -> {
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.SKIN, sx = 0.05f, sy = 0.058f, sz = 0.25f, px = 0f, py = 0.004f, pz = 0f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.BRUSHED_STEEL, sx = 0.053f, sy = 0.022f, sz = 0.068f, px = 0.005f, py = 0.014f, pz = -0.02f)
                parts += ModelPart(PrimitiveShape.CYLINDER, PartMaterialRole.DARK_STEEL, sx = 0.03f, sy = 0.50f, sz = 0.03f, px = 0f, py = 0.018f, pz = -0.38f, rx = halfPi)
                parts += ModelPart(PrimitiveShape.CYLINDER, PartMaterialRole.DARK_STEEL, sx = 0.026f, sy = 0.42f, sz = 0.026f, px = 0f, py = -0.014f, pz = -0.34f, rx = halfPi)
                // Pump forend
                parts += ModelPart(PrimitiveShape.CYLINDER, PartMaterialRole.POLYMER, PartAttachGroup.CHARGING, sx = 0.048f, sy = 0.16f, sz = 0.048f, px = 0f, py = -0.015f, pz = 0f, rx = halfPi)
                // Stock & Grip
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.SKIN, sx = 0.042f, sy = 0.072f, sz = 0.24f, px = 0f, py = -0.035f, pz = 0.25f, rx = 0.25f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.POLYMER, sx = 0.044f, sy = 0.088f, sz = 0.03f, px = 0f, py = -0.068f, pz = 0.37f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.POLYMER, sx = 0.034f, sy = 0.095f, sz = 0.042f, px = 0f, py = -0.065f, pz = 0.1f, rx = -0.3f)
                // Ghost ring & front bead
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.DARK_STEEL, sx = 0.024f, sy = 0.006f, sz = 0.16f, px = 0f, py = 0.038f, pz = 0.01f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.DARK_STEEL, sx = 0.006f, sy = 0.02f, sz = 0.01f, px = -0.012f, py = 0.056f, pz = 0.06f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.DARK_STEEL, sx = 0.006f, sy = 0.02f, sz = 0.01f, px = 0.012f, py = 0.056f, pz = 0.06f)
                parts += ModelPart(PrimitiveShape.SPHERE, PartMaterialRole.RETICLE, sx = 0.0055f, sy = 0.0055f, sz = 0.0055f, px = 0f, py = 0.049f, pz = -0.59f, additive = true)
                // Side Shell Caddy
                for (s in 0 until 4) {
                    parts += ModelPart(PrimitiveShape.CYLINDER, PartMaterialRole.SHELL_RED, PartAttachGroup.MAG, sx = 0.018f, sy = 0.055f, sz = 0.018f, px = 0f, py = 0f, pz = -0.035f + s * 0.023f)
                }
            }
            WeaponId.AWP -> {
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.SKIN, sx = 0.05f, sy = 0.052f, sz = 0.39f, px = 0f, py = -0.008f, pz = 0.04f)
                parts += ModelPart(PrimitiveShape.CYLINDER, PartMaterialRole.DARK_STEEL, sx = 0.048f, sy = 0.26f, sz = 0.048f, px = 0f, py = 0.026f, pz = 0f, rx = halfPi)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.BRUSHED_STEEL, sx = 0.02f, sy = 0.016f, sz = 0.088f, px = 0.017f, py = 0.03f, pz = -0.01f)
                // Bolt handle
                parts += ModelPart(PrimitiveShape.CYLINDER, PartMaterialRole.BRUSHED_STEEL, PartAttachGroup.CHARGING, sx = 0.012f, sy = 0.052f, sz = 0.012f, px = 0.032f, py = 0.02f, pz = 0f, rz = 1.2f)
                parts += ModelPart(PrimitiveShape.SPHERE, PartMaterialRole.DARK_STEEL, PartAttachGroup.CHARGING, sx = 0.028f, sy = 0.028f, sz = 0.028f, px = 0.054f, py = 0.008f, pz = 0.005f)
                // Long Barrel + Brake
                parts += ModelPart(PrimitiveShape.CYLINDER, PartMaterialRole.DARK_STEEL, sx = 0.032f, sy = 0.56f, sz = 0.032f, px = 0f, py = 0.024f, pz = -0.43f, rx = halfPi)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.DARK_STEEL, sx = 0.044f, sy = 0.036f, sz = 0.075f, px = 0f, py = 0.024f, pz = -0.75f)
                // Bipod
                parts += ModelPart(PrimitiveShape.CYLINDER, PartMaterialRole.DARK_STEEL, sx = 0.018f, sy = 0.16f, sz = 0.018f, px = -0.026f, py = -0.036f, pz = -0.34f, rx = halfPi)
                parts += ModelPart(PrimitiveShape.CYLINDER, PartMaterialRole.DARK_STEEL, sx = 0.018f, sy = 0.16f, sz = 0.018f, px = 0.026f, py = -0.036f, pz = -0.34f, rx = halfPi)
                // Stock + Grip + Mag
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.SKIN, sx = 0.046f, sy = 0.068f, sz = 0.24f, px = 0f, py = -0.018f, pz = 0.29f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.POLYMER, sx = 0.042f, sy = 0.028f, sz = 0.10f, px = 0f, py = 0.028f, pz = 0.28f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.POLYMER, sx = 0.048f, sy = 0.105f, sz = 0.024f, px = 0f, py = -0.024f, pz = 0.415f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.POLYMER, sx = 0.034f, sy = 0.10f, sz = 0.042f, px = 0f, py = -0.065f, pz = 0.13f, rx = -0.22f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.DARK_STEEL, PartAttachGroup.MAG, sx = 0.036f, sy = 0.08f, sz = 0.074f, px = 0f, py = -0.02f, pz = 0f)
                // Precision Scope
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.DARK_STEEL, sx = 0.024f, sy = 0.008f, sz = 0.18f, px = 0f, py = 0.056f, pz = -0.01f)
                parts += ModelPart(PrimitiveShape.CYLINDER, PartMaterialRole.DARK_STEEL, sx = 0.05f, sy = 0.02f, sz = 0.05f, px = 0f, py = 0.086f, pz = 0.05f, rx = halfPi)
                parts += ModelPart(PrimitiveShape.CYLINDER, PartMaterialRole.DARK_STEEL, sx = 0.05f, sy = 0.02f, sz = 0.05f, px = 0f, py = 0.086f, pz = -0.07f, rx = halfPi)
                parts += ModelPart(PrimitiveShape.CYLINDER, PartMaterialRole.DARK_STEEL, sx = 0.038f, sy = 0.26f, sz = 0.038f, px = 0f, py = 0.086f, pz = -0.01f, rx = halfPi)
                parts += ModelPart(PrimitiveShape.CYLINDER, PartMaterialRole.DARK_STEEL, sx = 0.064f, sy = 0.085f, sz = 0.064f, px = 0f, py = 0.086f, pz = -0.19f, rx = halfPi)
                parts += ModelPart(PrimitiveShape.CYLINDER, PartMaterialRole.OPTIC_GLASS, sx = 0.046f, sy = 0.004f, sz = 0.046f, px = 0f, py = 0.086f, pz = 0.131f, rx = halfPi)
            }
            WeaponId.DEAGLE -> {
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.DARK_STEEL, sx = 0.038f, sy = 0.028f, sz = 0.24f, px = 0f, py = 0f, pz = -0.035f)
                // Slide + Open U-Notch Sights
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.SKIN, PartAttachGroup.CHARGING, sx = 0.036f, sy = 0.032f, sz = 0.22f, px = 0f, py = 0.028f, pz = -0.04f)
                parts += ModelPart(PrimitiveShape.CYLINDER, PartMaterialRole.BRUSHED_STEEL, PartAttachGroup.CHARGING, sx = 0.02f, sy = 0.09f, sz = 0.02f, px = 0f, py = 0.034f, pz = -0.03f, rx = halfPi)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.DARK_STEEL, PartAttachGroup.CHARGING, sx = 0.007f, sy = 0.011f, sz = 0.014f, px = -0.0085f, py = 0.052f, pz = 0.054f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.DARK_STEEL, PartAttachGroup.CHARGING, sx = 0.007f, sy = 0.011f, sz = 0.014f, px = 0.0085f, py = 0.052f, pz = 0.054f)
                parts += ModelPart(PrimitiveShape.SPHERE, PartMaterialRole.RETICLE, PartAttachGroup.CHARGING, sx = 0.0028f, sy = 0.0028f, sz = 0.0028f, px = -0.0085f, py = 0.053f, pz = 0.062f, additive = true)
                parts += ModelPart(PrimitiveShape.SPHERE, PartMaterialRole.RETICLE, PartAttachGroup.CHARGING, sx = 0.0028f, sy = 0.0028f, sz = 0.0028f, px = 0.0085f, py = 0.053f, pz = 0.062f, additive = true)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.DARK_STEEL, PartAttachGroup.CHARGING, sx = 0.0045f, sy = 0.011f, sz = 0.012f, px = 0f, py = 0.050f, pz = -0.14f)
                parts += ModelPart(PrimitiveShape.SPHERE, PartMaterialRole.RETICLE, PartAttachGroup.CHARGING, sx = 0.0036f, sy = 0.0036f, sz = 0.0036f, px = 0f, py = 0.052f, pz = -0.133f, additive = true)
                // Grip & Mag
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.POLYMER, sx = 0.036f, sy = 0.11f, sz = 0.05f, px = 0f, py = -0.062f, pz = 0.044f, rx = -0.26f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.BRUSHED_STEEL, PartAttachGroup.MAG, sx = 0.022f, sy = 0.11f, sz = 0.04f, px = 0f, py = 0f, pz = 0f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.POLYMER, PartAttachGroup.MAG, sx = 0.034f, sy = 0.014f, sz = 0.048f, px = 0f, py = -0.062f, pz = 0.008f)
            }
            WeaponId.MP5 -> {
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.SKIN, sx = 0.046f, sy = 0.052f, sz = 0.25f, px = 0f, py = 0.004f, pz = -0.01f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.BRUSHED_STEEL, sx = 0.05f, sy = 0.018f, sz = 0.052f, px = 0.005f, py = 0.012f, pz = -0.02f)
                parts += ModelPart(PrimitiveShape.CYLINDER, PartMaterialRole.DARK_STEEL, sx = 0.03f, sy = 0.25f, sz = 0.03f, px = 0f, py = 0.034f, pz = -0.11f, rx = halfPi)
                parts += ModelPart(PrimitiveShape.CYLINDER, PartMaterialRole.POLYMER, PartAttachGroup.CHARGING, sx = 0.013f, sy = 0.026f, sz = 0.013f, px = -0.034f, py = 0.042f, pz = 0f, rz = halfPi)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.POLYMER, sx = 0.048f, sy = 0.046f, sz = 0.16f, px = 0f, py = 0.002f, pz = -0.19f)
                parts += ModelPart(PrimitiveShape.CYLINDER, PartMaterialRole.DARK_STEEL, sx = 0.042f, sy = 0.185f, sz = 0.042f, px = 0f, py = 0.008f, pz = -0.35f, rx = halfPi)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.POLYMER, sx = 0.034f, sy = 0.098f, sz = 0.04f, px = 0f, py = -0.066f, pz = 0.072f, rx = -0.25f)
                // Stock Rails + Buttpad
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.DARK_STEEL, sx = 0.007f, sy = 0.011f, sz = 0.18f, px = -0.023f, py = 0.006f, pz = 0.18f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.DARK_STEEL, sx = 0.007f, sy = 0.011f, sz = 0.18f, px = 0.023f, py = 0.006f, pz = 0.18f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.SKIN, sx = 0.042f, sy = 0.092f, sz = 0.024f, px = 0f, py = -0.01f, pz = 0.27f)
                // Curved MP5 Mag
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.SKIN, PartAttachGroup.MAG, sx = 0.024f, sy = 0.095f, sz = 0.04f, px = 0f, py = -0.02f, pz = 0f, rx = 0.15f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.SKIN, PartAttachGroup.MAG, sx = 0.024f, sy = 0.09f, sz = 0.038f, px = 0f, py = -0.10f, pz = -0.026f, rx = 0.36f)
                // Hollow Red Dot
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.DARK_STEEL, sx = 0.022f, sy = 0.008f, sz = 0.07f, px = 0f, py = 0.054f, pz = 0.005f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.DARK_STEEL, sx = 0.004f, sy = 0.034f, sz = 0.052f, px = -0.018f, py = 0.074f, pz = 0f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.DARK_STEEL, sx = 0.004f, sy = 0.034f, sz = 0.052f, px = 0.018f, py = 0.074f, pz = 0f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.DARK_STEEL, sx = 0.04f, sy = 0.004f, sz = 0.052f, px = 0f, py = 0.092f, pz = 0f)
                parts += ModelPart(PrimitiveShape.SPHERE, PartMaterialRole.RETICLE, sx = 0.0036f, sy = 0.0036f, sz = 0.0036f, px = 0f, py = 0.074f, pz = -0.002f, additive = true)
            }
        }
        // Keep compiler happy if mount used
        if (mount.chargingRestZ > 999f) parts.clear()
        return parts
    }

    private fun buildMeleeParts(id: MeleeId): List<ModelPart> {
        val parts = ArrayList<ModelPart>()
        when (id) {
            MeleeId.KNIFE -> {
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.POLYMER, sx = 0.022f, sy = 0.028f, sz = 0.125f, px = 0f, py = 0f, pz = 0f)
                parts += ModelPart(PrimitiveShape.CYLINDER, PartMaterialRole.DARK_STEEL, sx = 0.026f, sy = 0.018f, sz = 0.026f, px = 0f, py = 0f, pz = 0.078f, rx = halfPi)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.DARK_STEEL, sx = 0.018f, sy = 0.062f, sz = 0.014f, px = 0f, py = 0.005f, pz = -0.058f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.BRUSHED_STEEL, sx = 0.007f, sy = 0.032f, sz = 0.22f, px = 0f, py = 0.005f, pz = -0.175f)
                parts += ModelPart(PrimitiveShape.OCTAHEDRON, PartMaterialRole.BRUSHED_STEEL, sx = 0.007f, sy = 0.03f, sz = 0.06f, px = 0f, py = 0.008f, pz = -0.295f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.SKIN, sx = 0.0085f, sy = 0.008f, sz = 0.145f, px = 0f, py = 0.011f, pz = -0.145f)
            }
            MeleeId.WRENCH -> {
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.SKIN, sx = 0.022f, sy = 0.032f, sz = 0.31f, px = 0f, py = 0f, pz = 0f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.DARK_STEEL, sx = 0.025f, sy = 0.013f, sz = 0.16f, px = 0f, py = 0f, pz = -0.02f)
                parts += ModelPart(PrimitiveShape.CYLINDER, PartMaterialRole.POLYMER, sx = 0.036f, sy = 0.145f, sz = 0.036f, px = 0f, py = 0f, pz = 0.085f, rx = halfPi)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.BRUSHED_STEEL, sx = 0.03f, sy = 0.082f, sz = 0.095f, px = 0f, py = 0.026f, pz = -0.185f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.DARK_STEEL, sx = 0.024f, sy = 0.028f, sz = 0.068f, px = 0f, py = 0.066f, pz = -0.21f)
                parts += ModelPart(PrimitiveShape.CYLINDER, PartMaterialRole.BRASS, sx = 0.028f, sy = 0.034f, sz = 0.028f, px = 0f, py = 0.01f, pz = -0.168f, rx = halfPi)
            }
            MeleeId.KATANA -> {
                parts += ModelPart(PrimitiveShape.CYLINDER, PartMaterialRole.POLYMER, sx = 0.031f, sy = 0.22f, sz = 0.031f, px = 0f, py = 0f, pz = 0.04f, rx = halfPi)
                for (w in -2..5) {
                    val wz = w * 0.024f
                    parts += ModelPart(PrimitiveShape.CYLINDER, PartMaterialRole.SKIN, sx = 0.033f, sy = 0.008f, sz = 0.033f, px = 0f, py = 0f, pz = wz, rx = halfPi)
                }
                parts += ModelPart(PrimitiveShape.CYLINDER, PartMaterialRole.BRASS, sx = 0.032f, sy = 0.018f, sz = 0.032f, px = 0f, py = 0f, pz = 0.165f, rx = halfPi)
                parts += ModelPart(PrimitiveShape.CYLINDER, PartMaterialRole.BRASS, sx = 0.088f, sy = 0.008f, sz = 0.088f, px = 0f, py = 0f, pz = -0.082f, rx = halfPi)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.BRUSHED_STEEL, sx = 0.0065f, sy = 0.026f, sz = 0.65f, px = 0f, py = 0.018f, pz = -0.435f, rx = -0.055f)
                parts += ModelPart(PrimitiveShape.CUBE, PartMaterialRole.SKIN, sx = 0.0075f, sy = 0.006f, sz = 0.64f, px = 0f, py = 0.032f, pz = -0.43f, rx = -0.055f)
            }
        }
        return parts
    }

    private fun buildMedkitParts(): List<ModelPart> = listOf(
        ModelPart(PrimitiveShape.CUBE, PartMaterialRole.MEDKIT_WHITE, sx = 0.21f, sy = 0.095f, sz = 0.16f, px = 0f, py = 0f, pz = 0f, rx = -0.42f, ry = 0.08f, rz = 0.06f),
        ModelPart(PrimitiveShape.CUBE, PartMaterialRole.DARK_STEEL, sx = 0.216f, sy = 0.014f, sz = 0.168f, px = 0f, py = 0f, pz = 0f, rx = -0.42f, ry = 0.08f, rz = 0.06f),
        ModelPart(PrimitiveShape.CUBE, PartMaterialRole.MEDKIT_RED, sx = 0.026f, sy = 0.008f, sz = 0.076f, px = 0f, py = 0.05f, pz = -0.018f, rx = -0.42f, ry = 0.08f, rz = 0.06f),
        ModelPart(PrimitiveShape.CUBE, PartMaterialRole.MEDKIT_RED, sx = 0.076f, sy = 0.008f, sz = 0.026f, px = 0f, py = 0.05f, pz = -0.018f, rx = -0.42f, ry = 0.08f, rz = 0.06f),
        ModelPart(PrimitiveShape.CUBE, PartMaterialRole.MEDKIT_BIO, sx = 0.062f, sy = 0.008f, sz = 0.01f, px = 0f, py = 0.025f, pz = 0.048f, rx = -0.42f, ry = 0.08f, rz = 0.06f)
    )
}
