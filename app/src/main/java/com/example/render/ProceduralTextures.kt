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
        gunMetalTex = uploadBitmap(genBrushedMetal(256), repeat = true)
        polymerTex = uploadBitmap(genPolymerGrip(128), repeat = true)
        woodOakTex = uploadBitmap(genWood(256, 0xFF7D5333.toInt(), 0xFF59381E.toInt()), repeat = true)
        sleeveTex = uploadBitmap(genFabric(256, 0xFF2E3846.toInt(), 0xFF212935.toInt()), repeat = true)
        gloveTex = uploadBitmap(genPolymerGrip(128, base = 0xFF343B44.toInt()), repeat = true)
        fleshTex = uploadBitmap(genNoiseTint(128, 0xFFE5BEAA.toInt(), 10), repeat = true)
        watchDialTex = uploadBitmap(genWatchDial(128), repeat = false)
        contactShadowTex = uploadBitmap(genRadialShadow(128), repeat = false)
        muzzleFlashTex = uploadBitmap(genStarburstFlash(128), repeat = false)
        smokePuffTex = uploadBitmap(genSmokePuff(128), repeat = false)

        skinTextures[SkinId.MATTE_BLACK] = uploadBitmap(genCarbonWeave(128), repeat = true)
        skinTextures[SkinId.GOLD] = uploadBitmap(genGoldCamo(256), repeat = true)
        skinTextures[SkinId.RED_TIGER] = uploadBitmap(genRedTiger(256), repeat = true)
        skinTextures[SkinId.CYBER_NEON] = uploadBitmap(genCyberNeon(256), repeat = true)

        mapTextures[MatTag.ASPHALT] = uploadBitmap(genAsphalt(256), repeat = true)
        mapTextures[MatTag.GRASS] = uploadBitmap(genGrass(256), repeat = true)
        mapTextures[MatTag.CURB] = uploadBitmap(genConcrete(256, 0xFF787E84.toInt(), 16), repeat = true)
        mapTextures[MatTag.BLUE_STUCCO] = uploadBitmap(genStucco(256, 0xFF428EC4.toInt(), 16), repeat = true)
        mapTextures[MatTag.YELLOW_STUCCO] = uploadBitmap(genStucco(256, 0xFFD9AE48.toInt(), 16), repeat = true)
        mapTextures[MatTag.PLASTER] = uploadBitmap(genStucco(256, 0xFFDCD7CE.toInt(), 10), repeat = true)
        mapTextures[MatTag.OAK_FLOOR] = woodOakTex
        mapTextures[MatTag.BRICK] = uploadBitmap(genBrick(256), repeat = true)
        mapTextures[MatTag.ROOF] = uploadBitmap(genCorrugatedRoof(256, 0xFF535B66.toInt()), repeat = true)
        mapTextures[MatTag.WOOD] = woodOakTex
        mapTextures[MatTag.TRIM_WHITE] = uploadBitmap(genNoiseTint(128, 0xFFE9EDF2.toInt(), 6), repeat = true)
        mapTextures[MatTag.WINDOW] = uploadBitmap(genWindowGlass(128), repeat = false)
        mapTextures[MatTag.BARREL_RED] = uploadBitmap(genBarrel(128, 0xFFBC2A2A.toInt(), 0xFFF3F6FA.toInt()), repeat = false)
        mapTextures[MatTag.BARREL_BLUE] = uploadBitmap(genBarrel(128, 0xFF2366A8.toInt(), 0xFFF3F6FA.toInt()), repeat = false)
        mapTextures[MatTag.BARREL_HAZARD] = uploadBitmap(genHazard(128), repeat = true)
        mapTextures[MatTag.DOCK_CONCRETE] = uploadBitmap(genConcrete(256, 0xFF5B6168.toInt(), 18), repeat = true)
        mapTextures[MatTag.CONTAINER_RED] = uploadBitmap(genContainer(256, 0xFFA82C26.toInt()), repeat = true)
        mapTextures[MatTag.CONTAINER_BLUE] = uploadBitmap(genContainer(256, 0xFF255992.toInt()), repeat = true)
        mapTextures[MatTag.CONTAINER_YELLOW] = uploadBitmap(genContainer(256, 0xFFC89122.toInt()), repeat = true)
        mapTextures[MatTag.CONTAINER_GREEN] = uploadBitmap(genContainer(256, 0xFF2D764A.toInt()), repeat = true)
        mapTextures[MatTag.STEEL] = uploadBitmap(genBrushedMetal(256, base = 0xFF66707C.toInt()), repeat = true)
        mapTextures[MatTag.TREADPLATE] = uploadBitmap(genTreadplate(128), repeat = true)
        mapTextures[MatTag.HAZARD] = mapTextures.getValue(MatTag.BARREL_HAZARD)
        mapTextures[MatTag.CONCRETE_WALL] = uploadBitmap(genConcrete(256, 0xFF8C8D8A.toInt(), 18), repeat = true)
        mapTextures[MatTag.TILE] = uploadBitmap(genTile(256), repeat = true)
        mapTextures[MatTag.WATER] = uploadBitmap(genWater(256), repeat = true)
        mapTextures[MatTag.SANDSTONE] = uploadBitmap(genStucco(256, 0xFFCDB184.toInt(), 20), repeat = true)
        mapTextures[MatTag.TERRACOTTA] = uploadBitmap(genStucco(256, 0xFFB86A4B.toInt(), 18), repeat = true)
        mapTextures[MatTag.AWNING_BLUE] = uploadBitmap(genAwning(128, 0xFF2563EB.toInt()), repeat = true)
        mapTextures[MatTag.AWNING_RED] = uploadBitmap(genAwning(128, 0xFFDC2626.toInt()), repeat = true)
        mapTextures[MatTag.TARGET_RED] = uploadBitmap(genTarget(128), repeat = false)
        mapTextures[MatTag.NUKETOWN_SIGN] = uploadBitmap(genNuketownSign(256, 128), repeat = false)
        mapTextures[MatTag.BUS_YELLOW] = uploadBitmap(genNoiseTint(128, 0xFFE3A81E.toInt(), 8), repeat = true)
        mapTextures[MatTag.CAR_TEAL] = uploadBitmap(genNoiseTint(128, 0xFF1F8796.toInt(), 8), repeat = true)
        mapTextures[MatTag.CAR_RED] = uploadBitmap(genNoiseTint(128, 0xFFB8292E.toInt(), 8), repeat = true)
        mapTextures[MatTag.MILITARY_GREEN] = uploadBitmap(genNoiseTint(128, 0xFF47573B.toInt(), 12), repeat = true)
        mapTextures[MatTag.TIRE_BLACK] = uploadBitmap(genNoiseTint(64, 0xFF1C2026.toInt(), 10), repeat = true)
        mapTextures[MatTag.GLASS_DARK] = uploadBitmap(genNoiseTint(64, 0xFF182838.toInt(), 4), repeat = false)
        mapTextures[MatTag.STRIPE_GOLD] = uploadBitmap(genNoiseTint(64, 0xFFF5B82E.toInt(), 5), repeat = true)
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
        val bmp = genNoiseTint(size, 0xFF333840.toInt(), 18)
        val c = Canvas(bmp)
        val p = Paint().apply { color = 0xFF252930.toInt(); strokeWidth = 2f }
        val rng = Random(101)
        for (i in 0..160) {
            val x = rng.nextFloat() * size
            val y = rng.nextFloat() * size
            p.alpha = rng.nextInt(40, 120)
            c.drawPoint(x, y, p)
        }
        return bmp
    }

    private fun genGrass(size: Int): Bitmap {
        val bmp = genNoiseTint(size, 0xFF3D6C35.toInt(), 20)
        val c = Canvas(bmp)
        val p = Paint().apply { strokeWidth = 2f }
        val rng = Random(202)
        for (i in 0..220) {
            val x = rng.nextFloat() * size
            val y = rng.nextFloat() * size
            p.color = if (rng.nextBoolean()) 0xFF4D8242.toInt() else 0xFF2D5327.toInt()
            c.drawLine(x, y, x + rng.nextFloat() * 4f - 2f, y + rng.nextFloat() * 5f + 2f, p)
        }
        return bmp
    }

    private fun genConcrete(size: Int, base: Int, variance: Int): Bitmap {
        val bmp = genNoiseTint(size, base, variance)
        val c = Canvas(bmp)
        val p = Paint().apply { color = 0x26000000; strokeWidth = 2f; style = Paint.Style.STROKE }
        c.drawRect(1f, 1f, size - 1f, size - 1f, p)
        c.drawLine(0f, size * 0.5f, size.toFloat(), size * 0.5f, p)
        c.drawLine(size * 0.5f, 0f, size * 0.5f, size.toFloat(), p)
        return bmp
    }

    private fun genStucco(size: Int, base: Int, variance: Int): Bitmap = genNoiseTint(size, base, variance)

    private fun genBrick(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(0xFFC0BAB0.toInt()) // mortar
        val rows = 8
        val cols = 4
        val rowH = size.toFloat() / rows
        val colW = size.toFloat() / cols
        val rng = Random(303)
        val p = Paint()
        for (r in 0 until rows) {
            val offset = if (r % 2 == 0) 0f else colW * 0.5f
            for (col in -1..cols) {
                val x = col * colW + offset + 2f
                val y = r * rowH + 2f
                val red = rng.nextInt(125, 168)
                val grn = rng.nextInt(54, 78)
                val blu = rng.nextInt(42, 60)
                p.color = Color.rgb(red, grn, blu)
                c.drawRect(x, y, x + colW - 4f, y + rowH - 4f, p)
            }
        }
        return bmp
    }

    private fun genWood(size: Int, base: Int, dark: Int): Bitmap {
        val bmp = genNoiseTint(size, base, 10)
        val c = Canvas(bmp)
        val p = Paint().apply { color = dark; strokeWidth = 2f; alpha = 120 }
        for (y in 0 until size step 8) {
            c.drawLine(0f, y.toFloat(), size.toFloat(), (y + 2).toFloat(), p)
        }
        p.alpha = 180
        p.strokeWidth = 3f
        for (y in 0 until size step 64) {
            c.drawLine(0f, y.toFloat(), size.toFloat(), y.toFloat(), p)
        }
        return bmp
    }

    private fun genCorrugatedRoof(size: Int, base: Int): Bitmap {
        val bmp = genNoiseTint(size, base, 10)
        val c = Canvas(bmp)
        val p = Paint().apply { strokeWidth = 4f }
        for (x in 0 until size step 16) {
            p.color = 0x2E000000
            c.drawLine(x.toFloat(), 0f, x.toFloat(), size.toFloat(), p)
            p.color = 0x22FFFFFF
            c.drawLine(x + 4f, 0f, x + 4f, size.toFloat(), p)
        }
        return bmp
    }

    private fun genContainer(size: Int, base: Int): Bitmap {
        val bmp = genNoiseTint(size, base, 10)
        val c = Canvas(bmp)
        val p = Paint().apply { strokeWidth = 6f }
        for (x in 0 until size step 20) {
            p.color = 0x40000000
            c.drawLine(x.toFloat(), 0f, x.toFloat(), size.toFloat(), p)
            p.color = 0x26FFFFFF
            c.drawLine(x + 6f, 0f, x + 6f, size.toFloat(), p)
        }
        p.style = Paint.Style.STROKE
        p.strokeWidth = 10f
        p.color = 0x55000000
        c.drawRect(0f, 0f, size.toFloat(), size.toFloat(), p)
        return bmp
    }

    private fun genTile(size: Int): Bitmap {
        val bmp = genNoiseTint(size, 0xFFC5B398.toInt(), 8)
        val c = Canvas(bmp)
        val p = Paint().apply { color = 0x44453828; style = Paint.Style.STROKE; strokeWidth = 3f }
        val step = size / 4f
        for (i in 0..4) {
            c.drawLine(i * step, 0f, i * step, size.toFloat(), p)
            c.drawLine(0f, i * step, size.toFloat(), i * step, p)
        }
        return bmp
    }

    private fun genWater(size: Int): Bitmap {
        val bmp = genNoiseTint(size, 0xFF174A6B.toInt(), 12)
        val c = Canvas(bmp)
        val p = Paint().apply { color = 0x337DD3FC; strokeWidth = 3f }
        for (y in 8 until size step 24) {
            c.drawLine(0f, y.toFloat(), size.toFloat(), y + 6f, p)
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
        return bmp
    }

    private fun genHazard(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(0xFFE5A11A.toInt())
        val p = Paint().apply { color = 0xFF1A1E24.toInt(); strokeWidth = 18f }
        for (i in -size..size * 2 step 36) {
            c.drawLine(i.toFloat(), 0f, (i - size).toFloat(), size.toFloat(), p)
        }
        return bmp
    }

    private fun genBarrel(size: Int, bodyColor: Int, bandColor: Int): Bitmap {
        val bmp = genNoiseTint(size, bodyColor, 10)
        val c = Canvas(bmp)
        val p = Paint().apply { color = bandColor }
        c.drawRect(0f, size * 0.42f, size.toFloat(), size * 0.58f, p)
        p.color = 0x55000000
        c.drawRect(0f, size * 0.25f, size.toFloat(), size * 0.28f, p)
        c.drawRect(0f, size * 0.72f, size.toFloat(), size * 0.75f, p)
        return bmp
    }

    private fun genWindowGlass(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint().apply {
            shader = LinearGradient(0f, 0f, size.toFloat(), size.toFloat(), 0xFF5386A8.toInt(), 0xFF233A4D.toInt(), Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, size.toFloat(), size.toFloat(), p)
        p.shader = null
        p.color = 0xFF1F2937.toInt()
        p.style = Paint.Style.STROKE
        p.strokeWidth = 6f
        c.drawRect(3f, 3f, size - 3f, size - 3f, p)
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
        c.drawColor(0xFF1E3A5F.toInt())
        val border = Paint().apply { color = 0xFFF5B82E.toInt(); style = Paint.Style.STROKE; strokeWidth = 6f }
        c.drawRect(4f, 4f, w - 4f, h - 4f, border)
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = 36f
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        c.drawText("NUKETOWN", w * 0.5f, h * 0.58f, tp)
        return bmp
    }

    private fun genTreadplate(size: Int): Bitmap {
        val bmp = genNoiseTint(size, 0xFF4F5660.toInt(), 12)
        val c = Canvas(bmp)
        val p = Paint().apply { color = 0x44FFFFFF; strokeWidth = 2.5f }
        for (y in 8 until size step 16) {
            for (x in 8 until size step 16) {
                if (((x + y) / 16) % 2 == 0) {
                    c.drawLine(x - 4f, y - 4f, x + 4f, y + 4f, p)
                } else {
                    c.drawLine(x - 4f, y + 4f, x + 4f, y - 4f, p)
                }
            }
        }
        return bmp
    }

    private fun genBrushedMetal(size: Int, base: Int = 0xFF565E68.toInt()): Bitmap {
        val bmp = genNoiseTint(size, base, 12)
        val c = Canvas(bmp)
        val p = Paint().apply { strokeWidth = 1.5f }
        val rng = Random(404)
        for (y in 0 until size) {
            p.color = if (rng.nextBoolean()) 0x16FFFFFF else 0x16000000
            c.drawLine(0f, y.toFloat(), size.toFloat(), y.toFloat(), p)
        }
        return bmp
    }

    private fun genPolymerGrip(size: Int, base: Int = 0xFF282D34.toInt()): Bitmap {
        val bmp = genNoiseTint(size, base, 10)
        val c = Canvas(bmp)
        val p = Paint().apply { color = 0x22000000 }
        for (y in 2 until size step 6) {
            for (x in 2 until size step 6) {
                c.drawCircle(x.toFloat(), y.toFloat(), 1.2f, p)
            }
        }
        return bmp
    }

    private fun genFabric(size: Int, c1: Int, c2: Int): Bitmap {
        val bmp = genNoiseTint(size, c1, 8)
        val c = Canvas(bmp)
        val p = Paint().apply { color = c2; alpha = 120; strokeWidth = 2f }
        for (i in 0 until size step 8) {
            c.drawLine(i.toFloat(), 0f, i.toFloat(), size.toFloat(), p)
            c.drawLine(0f, i.toFloat(), size.toFloat(), i.toFloat(), p)
        }
        return bmp
    }

    private fun genCarbonWeave(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(0xFF232830.toInt())
        val p = Paint()
        val cell = 16f
        for (y in 0 until size step 16) {
            for (x in 0 until size step 16) {
                val odd = ((x / 16) + (y / 16)) % 2 == 0
                p.color = if (odd) 0xFF2E343E.toInt() else 0xFF1A1E25.toInt()
                c.drawRect(x.toFloat(), y.toFloat(), x + cell, y + cell, p)
            }
        }
        return bmp
    }

    private fun genGoldCamo(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint().apply {
            shader = LinearGradient(0f, 0f, size.toFloat(), size.toFloat(), 0xFFFFEA99.toInt(), 0xFFC58D18.toInt(), Shader.TileMode.MIRROR)
        }
        c.drawRect(0f, 0f, size.toFloat(), size.toFloat(), p)
        p.shader = null
        p.color = 0x35FFF8DC
        p.style = Paint.Style.STROKE
        p.strokeWidth = 3f
        for (i in -size..size * 2 step 22) {
            c.drawLine(i.toFloat(), 0f, i + size * 0.4f, size.toFloat(), p)
        }
        return bmp
    }

    private fun genRedTiger(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(0xFF211014.toInt())
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 14f }
        val rng = Random(505)
        for (i in 0..18) {
            p.color = if (i % 3 == 0) 0xFFEF233C.toInt() else 0xFF9E1420.toInt()
            val path = Path()
            val y0 = rng.nextFloat() * size
            path.moveTo(0f, y0)
            path.cubicTo(size * 0.33f, y0 + rng.nextFloat() * 60f - 30f, size * 0.66f, y0 + rng.nextFloat() * 60f - 30f, size.toFloat(), y0 + rng.nextFloat() * 40f - 20f)
            c.drawPath(path, p)
        }
        return bmp
    }

    private fun genCyberNeon(size: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(0xFF0A192A.toInt())
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF00E5FF.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        for (i in 0 until size step 32) {
            c.drawLine(0f, i.toFloat(), size.toFloat(), i.toFloat(), p)
            c.drawLine(i.toFloat(), 0f, i + 24f, size.toFloat(), p)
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
