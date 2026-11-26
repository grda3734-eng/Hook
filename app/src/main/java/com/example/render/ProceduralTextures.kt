package com.example.render

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.opengl.GLES30
import android.opengl.GLUtils
import com.example.engine.MatTag
import com.example.model.SkinId
import com.example.model.Team
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

class TextureStore {
    val mapTextures = HashMap<MatTag, Int>()
    val skinTextures = HashMap<SkinId, Int>()

    var gunMetalTex = 0
    var polymerTex = 0
    var woodOakTex = 0
    var sleeveTex = 0
    var gloveTex = 0
    var fleshTex = 0
    var watchDialTex = 0
    var whiteTex = 0
    var contactShadowTex = 0
    var muzzleFlashTex = 0
    var smokePuffTex = 0

    private val allOwnedTextures = ArrayList<Int>()

    fun initAll() {
        whiteTex = createSolidTexture(0xFFFFFFFF.toInt())
        gunMetalTex = uploadBitmap(genBrushedMetal(512), repeat = true)
        polymerTex = uploadBitmap(genPolymerGrip(256), repeat = true)
        woodOakTex = uploadBitmap(genWood(256, 0xFF7D5333.toInt(), 0xFF533118.toInt()), repeat = true)
        sleeveTex = uploadBitmap(genFabric(256, 0xFF2E3846.toInt(), 0xFF1F2732.toInt()), repeat = true)
        gloveTex = uploadBitmap(genPolymerGrip(256, base = 0xFF343B44.toInt()), repeat = true)
        fleshTex = uploadBitmap(genNoiseTint(128, 0xFFE5BEAA.toInt(), 10), repeat = true)
        watchDialTex = uploadBitmap(genWatchDial(128), repeat = false)
        contactShadowTex = uploadBitmap(genRadialShadow(128), repeat = false)
        muzzleFlashTex = uploadBitmap(genStarburstFlash(128), repeat = false)
        smokePuffTex = uploadBitmap(genSmokePuff(128), repeat = false)

        skinTextures[SkinId.MATTE_BLACK] = uploadBitmap(genCarbonWeave(256), repeat = true)
        skinTextures[SkinId.GOLD] = uploadBitmap(genGoldCamo(512), repeat = true)
        skinTextures[SkinId.RED_TIGER] = uploadBitmap(genRedTiger(512), repeat = true)
        skinTextures[SkinId.CYBER_NEON] = uploadBitmap(genCyberNeon(512), repeat = true)

        mapTextures[MatTag.ASPHALT] = uploadBitmap(genAsphalt(512), repeat = true)
        mapTextures[MatTag.GRASS] = uploadBitmap(genGrass(512), repeat = true)
        mapTextures[MatTag.CURB] = uploadBitmap(genConcrete(256, 0xFF787E84.toInt(), 18), repeat = true)
        mapTextures[MatTag.BLUE_STUCCO] = uploadBitmap(genStucco(256, 0xFF428EC4.toInt(), 20), repeat = true)
        mapTextures[MatTag.YELLOW_STUCCO] = uploadBitmap(genStucco(256, 0xFFD9AE48.toInt(), 20), repeat = true)
        mapTextures[MatTag.PLASTER] = uploadBitmap(genStucco(256, 0xFFDCD7CE.toInt(), 14), repeat = true)
        mapTextures[MatTag.OAK_FLOOR] = woodOakTex
        mapTextures[MatTag.BRICK] = uploadBitmap(genBrick(512), repeat = true)
        mapTextures[MatTag.ROOF] = uploadBitmap(genCorrugatedRoof(256, 0xFF535B66.toInt()), repeat = true)
        mapTextures[MatTag.WOOD] = woodOakTex
        mapTextures[MatTag.TRIM_WHITE] = uploadBitmap(genStucco(128, 0xFFE9EDF2.toInt(), 8), repeat = true)
        mapTextures[MatTag.WINDOW] = uploadBitmap(genWindowGlass(256), repeat = false)
        mapTextures[MatTag.BARREL_RED] = uploadBitmap(genBarrel(256, 0xFFBC2A2A.toInt(), 0xFFF3F6FA.toInt()), repeat = false)
        mapTextures[MatTag.BARREL_BLUE] = uploadBitmap(genBarrel(256, 0xFF2366A8.toInt(), 0xFFF3F6FA.toInt()), repeat = false)
        mapTextures[MatTag.BARREL_HAZARD] = uploadBitmap(genHazard(256), repeat = true)
        mapTextures[MatTag.DOCK_CONCRETE] = uploadBitmap(genConcrete(512, 0xFF5B6168.toInt(), 22), repeat = true)
        mapTextures[MatTag.CONTAINER_RED] = uploadBitmap(genContainer(512, 0xFFA82C26.toInt()), repeat = true)
        mapTextures[MatTag.CONTAINER_BLUE] = uploadBitmap(genContainer(512, 0xFF255992.toInt()), repeat = true)
        mapTextures[MatTag.CONTAINER_YELLOW] = uploadBitmap(genContainer(512, 0xFFC89122.toInt()), repeat = true)
        mapTextures[MatTag.CONTAINER_GREEN] = uploadBitmap(genContainer(512, 0xFF2D764A.toInt()), repeat = true)
        mapTextures[MatTag.STEEL] = uploadBitmap(genBrushedMetal(512, base = 0xFF66707C.toInt()), repeat = true)
        mapTextures[MatTag.TREADPLATE] = uploadBitmap(genTreadplate(256), repeat = true)
        mapTextures[MatTag.HAZARD] = mapTextures.getValue(MatTag.BARREL_HAZARD)
        mapTextures[MatTag.CONCRETE_WALL] = uploadBitmap(genConcrete(512, 0xFF8C8D8A.toInt(), 20), repeat = true)
        mapTextures[MatTag.TILE] = uploadBitmap(genTile(256), repeat = true)
        mapTextures[MatTag.WATER] = uploadBitmap(genWater(256), repeat = true)
        mapTextures[MatTag.SANDSTONE] = uploadBitmap(genStucco(256, 0xFFCDB184.toInt(), 24), repeat = true)
        mapTextures[MatTag.TERRACOTTA] = uploadBitmap(genStucco(256, 0xFFB86A4B.toInt(), 22), repeat = true)
        mapTextures[MatTag.AWNING_BLUE] = uploadBitmap(genAwning(256, 0xFF2563EB.toInt()), repeat = true)
        mapTextures[MatTag.AWNING_RED] = uploadBitmap(genAwning(256, 0xFFDC2626.toInt()), repeat = true)
        mapTextures[MatTag.TARGET_RED] = uploadBitmap(genTarget(256), repeat = false)
        mapTextures[MatTag.NUKETOWN_SIGN] = uploadBitmap(genNuketownSign(512, 256), repeat = false)
        mapTextures[MatTag.BUS_YELLOW] = uploadBitmap(genSchoolBusPanel(256), repeat = true)
        mapTextures[MatTag.CAR_TEAL] = uploadBitmap(genCarBodyPaint(256, 0xFF1F8796.toInt(), 0xFF39A9B8.toInt()), repeat = true)
        mapTextures[MatTag.CAR_RED] = uploadBitmap(genCarBodyPaint(256, 0xFFB8292E.toInt(), 0xFFD9444A.toInt()), repeat = true)
        mapTextures[MatTag.MILITARY_GREEN] = uploadBitmap(genMilitaryArmor(256), repeat = true)
        mapTextures[MatTag.TIRE_BLACK] = uploadBitmap(genTireTread(128), repeat = true)
        mapTextures[MatTag.GLASS_DARK] = uploadBitmap(genTintedWindshield(128), repeat = false)
        mapTextures[MatTag.STRIPE_GOLD] = uploadBitmap(genHazard(128), repeat = true)
    }

    fun getSkinTex(skinId: SkinId): Int = skinTextures[skinId] ?: whiteTex

    fun createSolidTexture(argb: Int): Int {
        val bmp = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(argb)
        return uploadBitmap(bmp, repeat = true)
    }

    fun uploadBitmap(bmp: Bitmap, repeat: Boolean): Int {
        val ids = IntArray(1)
        GLES30.glGenTextures(1, ids, 0)
        val texId = ids[0]
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texId)
        val wrap = if (repeat) GLES30.GL_REPEAT else GLES30.GL_CLAMP_TO_EDGE
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, wrap)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, wrap)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR_MIPMAP_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bmp, 0)
        GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D)
        bmp.recycle()
        allOwnedTextures.add(texId)
        return texId
    }

    fun updateDynamicTexture(existingTexId: Int, bmp: Bitmap): Int {
        val texId = if (existingTexId == 0) {
            val ids = IntArray(1)
            GLES30.glGenTextures(1, ids, 0)
            allOwnedTextures.add(ids[0])
            ids[0]
        } else {
            existingTexId
        }
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texId)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bmp, 0)
        bmp.recycle()
        return texId
    }

    fun createBotBadgeBitmap(name: String, hpPct: Float, team: Team): Bitmap {
        val bmp = Bitmap.createBitmap(256, 64, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.TRANSPARENT)

        val clamped = hpPct.coerceIn(0f, 100f) / 100f
        val fillColor = when {
            team == Team.BLUE -> 0xFF38BDF8.toInt()
            clamped > 0.5f -> 0xFFEF4444.toInt()
            clamped > 0.25f -> 0xFFF97316.toInt()
            else -> 0xFFFBBF24.toInt()
        }

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 20f
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        textPaint.style = Paint.Style.STROKE
        textPaint.strokeWidth = 4.5f
        textPaint.color = 0xDE05080C.toInt()
        c.drawText(name, 128f, 25f, textPaint)

        textPaint.style = Paint.Style.FILL
        textPaint.color = if (team == Team.BLUE) 0xFFBAE6FD.toInt() else 0xFFF8FAFC.toInt()
        c.drawText(name, 128f, 25f, textPaint)

        val barX = 28f
        val barY = 34f
        val barW = 200f
        val barH = 12f
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        barPaint.color = 0xDC080C12.toInt()
        c.drawRect(barX - 2f, barY - 2f, barX + barW + 2f, barY + barH + 2f, barPaint)
        barPaint.color = 0x29FFFFFF
        c.drawRect(barX, barY, barX + barW, barY + barH, barPaint)
        barPaint.color = fillColor
        c.drawRect(barX, barY, barX + barW * clamped, barY + barH, barPaint)
        if (clamped > 0.01f) {
            barPaint.color = 0x59FFFFFF
            c.drawRect(barX, barY, barX + barW * clamped, barY + 2.5f, barPaint)
        }
        return bmp
    }

    fun createLabelPillBitmap(text: String, borderColorArgb: Int): Bitmap {
        val bmp = Bitmap.createBitmap(384, 72, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.TRANSPARENT)

        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xD90A1019.toInt()
            style = Paint.Style.FILL
        }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColorArgb
            style = Paint.Style.STROKE
            strokeWidth = 3.5f
        }
        val rect = RectF(6f, 8f, 378f, 64f)
        c.drawRoundRect(rect, 14f, 14f, bg)
        c.drawRoundRect(rect, 14f, 14f, stroke)

        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF8FAFC.toInt()
            textSize = 23f
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        c.drawText(text, 192f, 44f, tp)
        return bmp
    }

    fun release() {
        if (allOwnedTextures.isNotEmpty()) {
            val arr = allOwnedTextures.toIntArray()
            GLES30.glDeleteTextures(arr.size, arr, 0)
            allOwnedTextures.clear()
        }
    }

    // ==================== PROCEDURAL BITMAP GENERATORS ====================

    private fun genNoiseTint(size: Int, baseColor: Int, variance: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val rng = Random(baseColor)
        val r0 = Color.red(baseColor)
        val g0 = Color.green(baseColor)
        val b0 = Color.blue(baseColor)
        val px = IntArray(size * size)
        for (i in px.indices) {
            val n = rng.nextInt(-variance, variance + 1)
            px[i] = Color.rgb((r0 + n).coerceIn(0, 255), (g0 + n).coerceIn(0, 255), (b0 + n).coerceIn(0, 255))
        }
        bmp.setPixels(px, 0, size, 0, 0, size, size)
        return bmp
    }

    private fun genAsphalt(size: Int): Bitmap {
        val bmp = genNoiseTint(size, 0xFF2D323A.toInt(), 20)
        val c = Canvas(bmp)
        val rng = Random(101)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Mineral gravel speckles
        for (i in 0..900) {
            val x = rng.nextFloat() * size
            val y = rng.nextFloat() * size
            p.color = if (rng.nextInt(4) == 0) 0x33DCE3EC else 0x4416191E
            c.drawCircle(x, y, 0.8f + rng.nextFloat() * 1.4f, p)
        }
        // Subtle tarmac tar seams / hairline cracks
        p.style = Paint.Style.STROKE
        p.color = 0x5512151A
        p.strokeWidth = 2.2f
        for (k in 0..4) {
            val path = Path()
            var cx = rng.nextFloat() * size
            var cy = rng.nextFloat() * size
            path.moveTo(cx, cy)
            for (s in 0..6) {
                cx += (rng.nextFloat() - 0.5f) * (size * 0.22f)
                cy += (rng.nextFloat() - 0.5f) * (size * 0.22f)
                path.lineTo(cx, cy)
            }
            c.drawPath(path, p)
        }
        return bmp
    }

    private fun genGrass(size: Int): Bitmap {
        val bmp = genNoiseTint(size, 0xFF3A6A32.toInt(), 22)
        val c = Canvas(bmp)
        val rng = Random(202)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Organic soil & lush patches
        for (i in 0..24) {
            p.color = if (rng.nextBoolean()) 0x26264620 else 0x22568946
            c.drawCircle(rng.nextFloat() * size, rng.nextFloat() * size, 18f + rng.nextFloat() * 34f, p)
        }
        p.strokeWidth = 2f
        for (i in 0..750) {
            val x = rng.nextFloat() * size
            val y = rng.nextFloat() * size
            p.color = when (rng.nextInt(3)) {
                0 -> 0xFF568D47.toInt()
                1 -> 0xFF284B22.toInt()
                else -> 0xFF477838.toInt()
            }
            c.drawLine(x, y, x + (rng.nextFloat() - 0.5f) * 6f, y + 4f + rng.nextFloat() * 6f, p)
        }
        return bmp
    }

    private fun genConcrete(size: Int, base: Int, variance: Int): Bitmap {
        val bmp = genNoiseTint(size, base, variance)
        val c = Canvas(bmp)
        val rng = Random(base + 17)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Subtle poured-slab blotches & aggregate pitting
        for (i in 0..45) {
            p.color = if (rng.nextBoolean()) 0x16000000 else 0x14FFFFFF
            c.drawCircle(rng.nextFloat() * size, rng.nextFloat() * size, 10f + rng.nextFloat() * 28f, p)
        }
        // Expansion joints & beveled panel lines
        p.style = Paint.Style.STROKE
        p.color = 0x44000000
        p.strokeWidth = 3f
        c.drawRect(1.5f, 1.5f, size - 1.5f, size - 1.5f, p)
        c.drawLine(0f, size * 0.5f, size.toFloat(), size * 0.5f, p)
        c.drawLine(size * 0.5f, 0f, size * 0.5f, size.toFloat(), p)
        p.color = 0x22FFFFFF
        p.strokeWidth = 1.5f
        c.drawLine(0f, size * 0.5f + 2.5f, size.toFloat(), size * 0.5f + 2.5f, p)
        c.drawLine(size * 0.5f + 2.5f, 0f, size * 0.5f + 2.5f, size.toFloat(), p)
        // Formwork tie-rod indentations
        p.style = Paint.Style.FILL
        p.color = 0x4D11151B
        for (rx in floatArrayOf(size * 0.12f, size * 0.38f, size * 0.62f, size * 0.88f)) {
            for (ry in floatArrayOf(size * 0.14f, size * 0.64f)) {
                c.drawCircle(rx, ry, 3f, p)
            }
        }
        return bmp
    }

    private fun genStucco(size: Int, base: Int, variance: Int): Bitmap {
        val bmp = genNoiseTint(size, base, variance)
        val c = Canvas(bmp)
        val rng = Random(base + 99)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Troweled plaster swirls + subtle weathering streaks
        for (i in 0..80) {
            p.color = if (rng.nextBoolean()) 0x12FFFFFF else 0x14000000
            val cx = rng.nextFloat() * size
            val cy = rng.nextFloat() * size
            c.drawOval(cx - 16f, cy - 8f, cx + 16f, cy + 8f, p)
        }
        p.strokeWidth = 2.5f
        for (i in 0..18) {
            val x = rng.nextFloat() * size
            p.color = 0x16000000
            c.drawLine(x, 0f, x + (rng.nextFloat() - 0.5f) * 6f, size.toFloat(), p)
        }
        return bmp
    }

    private fun genBrick(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(0xFFA9A296.toInt()) // weathered recessed mortar
        val rows = 10
        val cols = 5
        val rowH = size.toFloat() / rows
        val colW = size.toFloat() / cols
        val rng = Random(303)
        val p = Paint()
        val hi = Paint().apply { color = 0x26FFFFFF; strokeWidth = 2f }
        val sh = Paint().apply { color = 0x3D000000; strokeWidth = 2.5f }
        for (r in 0 until rows) {
            val offset = if (r % 2 == 0) 0f else colW * 0.5f
            for (col in -1..cols) {
                val x = col * colW + offset + 3f
                val y = r * rowH + 3f
                val bw = colW - 6f
                val bh = rowH - 6f
                val red = rng.nextInt(118, 174)
                val grn = rng.nextInt(48, 76)
                val blu = rng.nextInt(36, 56)
                p.color = Color.rgb(red, grn, blu)
                c.drawRect(x, y, x + bw, y + bh, p)
                // Bevel top highlight & bottom mortar shadow
                c.drawLine(x, y + 1f, x + bw, y + 1f, hi)
                c.drawLine(x, y + bh, x + bw, y + bh, sh)
                // Soot/kiln speckle
                if (rng.nextInt(3) == 0) {
                    p.color = 0x241B1410
                    c.drawRect(x + rng.nextFloat() * bw * 0.4f, y, x + bw * 0.85f, y + bh, p)
                }
            }
        }
        return bmp
    }

    private fun genWood(size: Int, base: Int, dark: Int): Bitmap {
        val bmp = genNoiseTint(size, base, 12)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        val rng = Random(77)
        for (y in 0 until size step 6) {
            p.color = dark
            p.alpha = rng.nextInt(55, 130)
            p.strokeWidth = 1.6f
            val path = Path()
            path.moveTo(0f, y.toFloat())
            path.cubicTo(
                size * 0.33f, y + sin(y * 0.15f) * 5f,
                size * 0.66f, y - cos(y * 0.12f) * 5f,
                size.toFloat(), (y + 1).toFloat()
            )
            c.drawPath(path, p)
        }
        // Plank separation grooves + bevel highlight
        for (y in 0 until size step 64) {
            p.color = 0xAA241409.toInt()
            p.strokeWidth = 3f
            c.drawLine(0f, y.toFloat(), size.toFloat(), y.toFloat(), p)
            p.color = 0x26FFE5C2
            p.strokeWidth = 1.5f
            c.drawLine(0f, y + 3f, size.toFloat(), y + 3f, p)
        }
        return bmp
    }

    private fun genCorrugatedRoof(size: Int, base: Int): Bitmap {
        val bmp = genNoiseTint(size, base, 12)
        val c = Canvas(bmp)
        val p = Paint()
        for (x in 0 until size step 16) {
            p.color = 0x42000000
            c.drawRect(x.toFloat(), 0f, x + 5f, size.toFloat(), p)
            p.color = 0x2EFFFFFF
            c.drawRect(x + 5f, 0f, x + 9f, size.toFloat(), p)
        }
        return bmp
    }

    private fun genContainer(size: Int, base: Int): Bitmap {
        val bmp = genNoiseTint(size, base, 14)
        val c = Canvas(bmp)
        val p = Paint()
        val ribStep = 24
        for (x in 0 until size step ribStep) {
            // 3D trapezoidal corrugation shading
            p.color = 0x52000000
            c.drawRect(x.toFloat(), 0f, x + 7f, size.toFloat(), p)
            p.color = 0x30FFFFFF
            c.drawRect(x + 7f, 0f, x + 13f, size.toFloat(), p)
            p.color = 0x1A000000
            c.drawRect(x + 13f, 0f, x + 17f, size.toFloat(), p)
        }
        // Horizontal structural seam & subtle rust/weathering streaks
        val rng = Random(base + 31)
        for (i in 0..22) {
            val rx = rng.nextFloat() * size
            val ry = rng.nextFloat() * size
            p.color = 0x2E5C2A14
            c.drawRect(rx, ry, rx + 5f + rng.nextFloat() * 14f, ry + 18f + rng.nextFloat() * 44f, p)
        }
        // Heavy welded frame perimeter + corner castings
        p.style = Paint.Style.STROKE
        p.strokeWidth = 16f
        p.color = 0x660B0F14
        c.drawRect(0f, 0f, size.toFloat(), size.toFloat(), p)
        p.strokeWidth = 3f
        p.color = 0x38FFFFFF
        c.drawRect(10f, 10f, size - 10f, size - 10f, p)
        return bmp
    }

    private fun genTile(size: Int): Bitmap {
        val bmp = genNoiseTint(size, 0xFFC5B398.toInt(), 10)
        val c = Canvas(bmp)
        val p = Paint().apply { style = Paint.Style.STROKE }
        val step = size / 4f
        for (i in 0..4) {
            p.color = 0x583E3122; p.strokeWidth = 4f
            c.drawLine(i * step, 0f, i * step, size.toFloat(), p)
            c.drawLine(0f, i * step, size.toFloat(), i * step, p)
            p.color = 0x28FFF7E8; p.strokeWidth = 1.5f
            c.drawLine(i * step + 3f, 0f, i * step + 3f, size.toFloat(), p)
            c.drawLine(0f, i * step + 3f, size.toFloat(), i * step + 3f, p)
        }
        return bmp
    }

    private fun genWater(size: Int): Bitmap {
        val bmp = genNoiseTint(size, 0xFF154A6D.toInt(), 14)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        for (y in 8 until size step 20) {
            p.color = 0x448BE0FF
            p.strokeWidth = 2.5f
            val path = Path()
            path.moveTo(0f, y.toFloat())
            path.cubicTo(size * 0.3f, y - 5f, size * 0.7f, y + 6f, size.toFloat(), y.toFloat())
            c.drawPath(path, p)
        }
        return bmp
    }

    private fun genAwning(size: Int, stripeColor: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint()
        val stripeW = size / 6f
        for (i in 0 until 6) {
            p.color = if (i % 2 == 0) stripeColor else 0xFFF3F6FA.toInt()
            c.drawRect(i * stripeW, 0f, (i + 1) * stripeW, size.toFloat(), p)
        }
        // Subtle canvas weave shading
        p.color = 0x18000000
        for (y in 0 until size step 6) {
            c.drawLine(0f, y.toFloat(), size.toFloat(), y.toFloat(), p)
        }
        return bmp
    }

    private fun genHazard(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(0xFFE5A11A.toInt())
        val p = Paint().apply { color = 0xFF1A1E24.toInt(); strokeWidth = size * 0.14f }
        val step = (size * 0.28f).toInt().coerceAtLeast(16)
        for (i in -size..size * 2 step step) {
            c.drawLine(i.toFloat(), 0f, (i - size).toFloat(), size.toFloat(), p)
        }
        // Scuff wear
        val rng = Random(44)
        val sc = Paint()
        for (k in 0..60) {
            sc.color = 0x1F000000
            c.drawCircle(rng.nextFloat() * size, rng.nextFloat() * size, 2f + rng.nextFloat() * 5f, sc)
        }
        return bmp
    }

    private fun genBarrel(size: Int, bodyColor: Int, bandColor: Int): Bitmap {
        val bmp = genNoiseTint(size, bodyColor, 12)
        val c = Canvas(bmp)
        val p = Paint().apply { color = bandColor }
        c.drawRect(0f, size * 0.42f, size.toFloat(), size * 0.58f, p)
        // Metallic rolled ribs with highlight & shadow
        p.color = 0x68000000
        c.drawRect(0f, size * 0.24f, size.toFloat(), size * 0.275f, p)
        c.drawRect(0f, size * 0.72f, size.toFloat(), size * 0.755f, p)
        p.color = 0x35FFFFFF
        c.drawRect(0f, size * 0.225f, size.toFloat(), size * 0.24f, p)
        c.drawRect(0f, size * 0.705f, size.toFloat(), size * 0.72f, p)
        return bmp
    }

    private fun genWindowGlass(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint().apply {
            shader = LinearGradient(0f, 0f, size.toFloat(), size.toFloat(), 0xFF6BA6CC.toInt(), 0xFF1A2F42.toInt(), Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, size.toFloat(), size.toFloat(), p)
        // Diagonal sky reflection glint
        p.shader = null
        p.color = 0x36FFFFFF
        val glint = Path().apply {
            moveTo(size * 0.15f, 0f); lineTo(size * 0.36f, 0f)
            lineTo(size * 0.10f, size.toFloat()); lineTo(0f, size.toFloat()); close()
        }
        c.drawPath(glint, p)
        p.color = 0xFF18222E.toInt()
        p.style = Paint.Style.STROKE
        p.strokeWidth = size * 0.055f
        c.drawRect(p.strokeWidth * 0.5f, p.strokeWidth * 0.5f, size - p.strokeWidth * 0.5f, size - p.strokeWidth * 0.5f, p)
        c.drawLine(size * 0.5f, 0f, size * 0.5f, size.toFloat(), p)
        c.drawLine(0f, size * 0.5f, size.toFloat(), size * 0.5f, p)
        return bmp
    }

    private fun genTarget(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(0xFFF3EFE6.toInt())
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = 0xFFDC2626.toInt()
        c.drawCircle(size * 0.5f, size * 0.5f, size * 0.42f, p)
        p.color = 0xFFF3EFE6.toInt()
        c.drawCircle(size * 0.5f, size * 0.5f, size * 0.28f, p)
        p.color = 0xFFDC2626.toInt()
        c.drawCircle(size * 0.5f, size * 0.5f, size * 0.14f, p)
        return bmp
    }

    private fun genNuketownSign(w: Int, h: Int): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val bg = Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, h.toFloat(), 0xFF234775.toInt(), 0xFF122742.toInt(), Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bg)
        val border = Paint().apply { color = 0xFFF5B82E.toInt(); style = Paint.Style.STROKE; strokeWidth = 10f }
        c.drawRect(8f, 8f, w - 8f, h - 8f, border)
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = h * 0.28f
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        c.drawText("NUKETOWN", w * 0.5f, h * 0.58f, tp)
        return bmp
    }

    private fun genTreadplate(size: Int): Bitmap {
        val bmp = genNoiseTint(size, 0xFF4F5660.toInt(), 14)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }
        val step = 20
        for (y in 10 until size step step) {
            for (x in 10 until size step step) {
                val diag = ((x + y) / step) % 2 == 0
                p.color = 0x55000000; p.strokeWidth = 4.5f
                if (diag) c.drawLine(x - 4f, y - 3f, x + 5f, y + 6f, p)
                else c.drawLine(x - 4f, y + 5f, x + 5f, y - 4f, p)
                p.color = 0x58FFFFFF; p.strokeWidth = 3f
                if (diag) c.drawLine(x - 5f, y - 5f, x + 4f, y + 4f, p)
                else c.drawLine(x - 5f, y + 4f, x + 4f, y - 5f, p)
            }
        }
        return bmp
    }

    private fun genBrushedMetal(size: Int, base: Int = 0xFF565E68.toInt()): Bitmap {
        val bmp = genNoiseTint(size, base, 14)
        val c = Canvas(bmp)
        val p = Paint().apply { strokeWidth = 1.6f }
        val rng = Random(404)
        for (y in 0 until size) {
            val alpha = rng.nextInt(12, 34)
            p.color = if (rng.nextBoolean()) Color.argb(alpha, 255, 255, 255) else Color.argb(alpha, 0, 0, 0)
            c.drawLine(0f, y.toFloat(), size.toFloat(), y.toFloat(), p)
        }
        // Subtle machined panel seams & hex rivet pins
        p.color = 0x35000000
        p.style = Paint.Style.STROKE
        p.strokeWidth = 2f
        c.drawRect(2f, 2f, size - 2f, size - 2f, p)
        p.style = Paint.Style.FILL
        p.color = 0x44101418
        for (rx in floatArrayOf(16f, size - 16f)) {
            for (ry in floatArrayOf(16f, size - 16f)) {
                c.drawCircle(rx, ry, 4f, p)
            }
        }
        return bmp
    }

    private fun genPolymerGrip(size: Int, base: Int = 0xFF282D34.toInt()): Bitmap {
        val bmp = genNoiseTint(size, base, 12)
        val c = Canvas(bmp)
        val dark = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x45000000 }
        val light = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x22FFFFFF }
        val step = 8
        for (y in 4 until size step step) {
            val xOff = if ((y / step) % 2 == 0) 0 else step / 2
            for (x in 4 until size step step) {
                val px = (x + xOff).toFloat()
                c.drawCircle(px, y.toFloat(), 2.1f, dark)
                c.drawCircle(px - 0.6f, y - 0.6f, 1.1f, light)
            }
        }
        return bmp
    }

    private fun genFabric(size: Int, c1: Int, c2: Int): Bitmap {
        val bmp = genNoiseTint(size, c1, 10)
        val c = Canvas(bmp)
        val p = Paint().apply { color = c2; alpha = 115; strokeWidth = 2f }
        for (i in 0 until size step 8) {
            c.drawLine(i.toFloat(), 0f, i.toFloat(), size.toFloat(), p)
            c.drawLine(0f, i.toFloat(), size.toFloat(), i.toFloat(), p)
        }
        // Ripstop reinforced grid every 32px + diagonal weave
        p.color = 0x26FFFFFF
        p.strokeWidth = 2.5f
        for (i in 0 until size step 32) {
            c.drawLine(i.toFloat(), 0f, i.toFloat(), size.toFloat(), p)
            c.drawLine(0f, i.toFloat(), size.toFloat(), i.toFloat(), p)
        }
        return bmp
    }

    private fun genSchoolBusPanel(size: Int): Bitmap {
        val bmp = genNoiseTint(size, 0xFFE5A91A.toInt(), 8)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Metallic sheet horizontal seam & black safety rub-rails
        p.color = 0xFF1A1E24.toInt()
        c.drawRect(0f, size * 0.40f, size.toFloat(), size * 0.48f, p)
        c.drawRect(0f, size * 0.68f, size.toFloat(), size * 0.74f, p)
        // Specular bevel on rub rails
        p.color = 0x33FFFFFF
        c.drawRect(0f, size * 0.39f, size.toFloat(), size * 0.40f, p)
        // Vertical sheet panel joints + rivets
        p.color = 0x45000000
        p.strokeWidth = 2.5f
        c.drawLine(size * 0.5f, 0f, size * 0.5f, size.toFloat(), p)
        for (y in 12 until size step 24) {
            c.drawCircle(size * 0.5f - 7f, y.toFloat(), 2.2f, p)
            c.drawCircle(size * 0.5f + 7f, y.toFloat(), 2.2f, p)
        }
        return bmp
    }

    private fun genCarBodyPaint(size: Int, baseColor: Int, highlightColor: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val grad = Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, size.toFloat(), highlightColor, baseColor, Shader.TileMode.MIRROR)
        }
        c.drawRect(0f, 0f, size.toFloat(), size.toFloat(), grad)
        // Subtle metallic flake + door/hood panel seams
        val rng = Random(baseColor)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0..320) {
            p.color = if (rng.nextBoolean()) 0x16FFFFFF else 0x10000000
            c.drawPoint(rng.nextFloat() * size, rng.nextFloat() * size, p)
        }
        p.style = Paint.Style.STROKE
        p.strokeWidth = 3f
        p.color = 0x480A0D12
        c.drawRect(2f, 2f, size - 2f, size - 2f, p)
        p.color = 0x28FFFFFF
        p.strokeWidth = 1.5f
        c.drawLine(0f, size * 0.35f, size.toFloat(), size * 0.35f, p)
        return bmp
    }

    private fun genMilitaryArmor(size: Int): Bitmap {
        val bmp = genNoiseTint(size, 0xFF47573B.toInt(), 14)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Subtle matte camo blotches
        val rng = Random(808)
        for (i in 0..14) {
            p.color = if (rng.nextBoolean()) 0x26323E29 else 0x205A6B4A
            c.drawOval(
                rng.nextFloat() * size - 30f,
                rng.nextFloat() * size - 20f,
                rng.nextFloat() * size + 50f,
                rng.nextFloat() * size + 40f,
                p
            )
        }
        // Armor plate perimeter & heavy corner bolts
        p.style = Paint.Style.STROKE
        p.strokeWidth = 4f
        p.color = 0x4E141A10
        c.drawRect(4f, 4f, size - 4f, size - 4f, p)
        c.drawLine(0f, size * 0.5f, size.toFloat(), size * 0.5f, p)
        p.style = Paint.Style.FILL
        p.color = 0x661A2016
        for (bx in floatArrayOf(14f, size * 0.5f - 12f, size * 0.5f + 12f, size - 14f)) {
            for (by in floatArrayOf(14f, size - 14f)) {
                c.drawCircle(bx, by, 4f, p)
            }
        }
        return bmp
    }

    private fun genTireTread(size: Int): Bitmap {
        val bmp = genNoiseTint(size, 0xFF191C22.toInt(), 8)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = 7f; strokeCap = Paint.Cap.SQUARE }
        // Deep diagonal chevron tire tread lugs
        for (y in -size..size * 2 step 20) {
            p.color = 0xFF0A0C10.toInt()
            c.drawLine(0f, y.toFloat(), size * 0.5f, (y + 18).toFloat(), p)
            c.drawLine(size.toFloat(), y.toFloat(), size * 0.5f, (y + 18).toFloat(), p)
            p.color = 0x22FFFFFF
            p.strokeWidth = 2f
            c.drawLine(0f, (y - 4).toFloat(), size * 0.5f, (y + 14).toFloat(), p)
            c.drawLine(size.toFloat(), (y - 4).toFloat(), size * 0.5f, (y + 14).toFloat(), p)
            p.strokeWidth = 7f
        }
        return bmp
    }

    private fun genTintedWindshield(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint().apply {
            shader = LinearGradient(0f, 0f, size.toFloat(), size.toFloat(), 0xFF395973.toInt(), 0xFF111C28.toInt(), Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, size.toFloat(), size.toFloat(), p)
        p.shader = null
        p.color = 0x35BAE6FD
        val streak = Path().apply {
            moveTo(size * 0.18f, 0f); lineTo(size * 0.34f, 0f)
            lineTo(size * 0.12f, size.toFloat()); lineTo(0f, size.toFloat()); close()
        }
        c.drawPath(streak, p)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 6f
        p.color = 0xFF0D1117.toInt()
        c.drawRect(3f, 3f, size - 3f, size - 3f, p)
        return bmp
    }

    private fun genCarbonWeave(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(0xFF1A1E26.toInt())
        val p = Paint()
        val cell = 16f
        for (y in 0 until size step 16) {
            for (x in 0 until size step 16) {
                val odd = ((x / 16) + (y / 16)) % 2 == 0
                p.shader = LinearGradient(
                    x.toFloat(), y.toFloat(), x + cell, y + cell,
                    if (odd) 0xFF38404E.toInt() else 0xFF222831.toInt(),
                    if (odd) 0xFF1E242D.toInt() else 0xFF12151B.toInt(),
                    Shader.TileMode.CLAMP
                )
                c.drawRect(x.toFloat(), y.toFloat(), x + cell - 1f, y + cell - 1f, p)
            }
        }
        return bmp
    }

    private fun genGoldCamo(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, size.toFloat(), size.toFloat(), 0xFFFFEE9F.toInt(), 0xFFB87F12.toInt(), Shader.TileMode.MIRROR)
        }
        c.drawRect(0f, 0f, size.toFloat(), size.toFloat(), p)
        p.shader = null
        // Filigree diagonal etching & royal geometric diamond accents
        p.color = 0x55FFF9DB
        p.style = Paint.Style.STROKE
        p.strokeWidth = 3f
        for (i in -size..size * 2 step 28) {
            c.drawLine(i.toFloat(), 0f, i + size * 0.45f, size.toFloat(), p)
        }
        p.color = 0x447C4D00
        p.strokeWidth = 2.5f
        for (y in 32 until size step 64) {
            for (x in 32 until size step 64) {
                val d = Path().apply {
                    moveTo(x.toFloat(), y - 16f); lineTo(x + 16f, y.toFloat())
                    lineTo(x.toFloat(), y + 16f); lineTo(x - 16f, y.toFloat()); close()
                }
                c.drawPath(d, p)
            }
        }
        return bmp
    }

    private fun genRedTiger(size: Int): Bitmap {
        val bmp = genCarbonWeave(size)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
        val rng = Random(505)
        for (i in 0..24) {
            val y0 = rng.nextFloat() * size
            val path = Path().apply {
                moveTo(0f, y0)
                cubicTo(
                    size * 0.33f, y0 + rng.nextFloat() * 90f - 45f,
                    size * 0.66f, y0 + rng.nextFloat() * 90f - 45f,
                    size.toFloat(), y0 + rng.nextFloat() * 60f - 30f
                )
            }
            p.color = 0xCC7F0D18.toInt(); p.strokeWidth = 22f
            c.drawPath(path, p)
            p.color = if (i % 2 == 0) 0xFFEF233C.toInt() else 0xFFC1121F.toInt()
            p.strokeWidth = 12f
            c.drawPath(path, p)
        }
        return bmp
    }

    private fun genCyberNeon(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(0xFF071320.toInt())
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        for (i in 0 until size step 48) {
            p.color = 0xFF00E5FF.toInt(); p.strokeWidth = 4f
            c.drawLine(0f, i.toFloat(), size.toFloat(), i.toFloat(), p)
            p.color = 0xFF9D4EDD.toInt(); p.strokeWidth = 3f
            c.drawLine(i.toFloat(), 0f, i + 36f, size.toFloat(), p)
        }
        p.style = Paint.Style.FILL
        p.color = 0xFF67E8F9.toInt()
        for (y in 48 until size step 96) {
            for (x in 48 until size step 96) {
                c.drawCircle(x.toFloat(), y.toFloat(), 6f, p)
            }
        }
        return bmp
    }

    private fun genWatchDial(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(0xFF061322.toInt())
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF38BDF8.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 5f
        }
        c.drawCircle(size * 0.5f, size * 0.5f, size * 0.42f, p)
        p.style = Paint.Style.FILL
        p.textSize = 24f
        p.textAlign = Paint.Align.CENTER
        p.isFakeBoldText = true
        c.drawText("14:30", size * 0.5f, size * 0.58f, p)
        return bmp
    }

    private fun genRadialShadow(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                size * 0.5f, size * 0.5f, size * 0.48f,
                intArrayOf(0xB0000000.toInt(), 0x55000000, 0x00000000),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        c.drawCircle(size * 0.5f, size * 0.5f, size * 0.48f, p)
        return bmp
    }

    private fun genStarburstFlash(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.TRANSPARENT)
        val cx = size * 0.5f
        val cy = size * 0.5f
        val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, size * 0.48f,
                intArrayOf(0xFFFFFFFF.toInt(), 0xCCFFD984.toInt(), 0x55FF7B1C, 0x00000000),
                floatArrayOf(0f, 0.25f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        c.drawCircle(cx, cy, size * 0.48f, glow)
        val spike = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xEEFFF5D0.toInt()
            strokeWidth = 3.5f
        }
        for (i in 0 until 8) {
            val a = i * Math.PI / 4.0
            val r = if (i % 2 == 0) size * 0.46f else size * 0.30f
            c.drawLine(cx, cy, cx + cos(a).toFloat() * r, cy + sin(a).toFloat() * r, spike)
        }
        return bmp
    }

    private fun genSmokePuff(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.TRANSPARENT)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                size * 0.5f, size * 0.5f, size * 0.48f,
                intArrayOf(0x88CFD8E3.toInt(), 0x44A0ACB8, 0x00000000),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        c.drawCircle(size * 0.5f, size * 0.5f, size * 0.48f, p)
        return bmp
    }
}
