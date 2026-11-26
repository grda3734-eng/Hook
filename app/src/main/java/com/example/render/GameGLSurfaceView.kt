package com.example.render

import android.content.Context
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.engine.BotAgent
import com.example.engine.BotDeathStyle
import com.example.engine.GameEngine
import com.example.engine.MatTag
import com.example.engine.Math3D
import com.example.engine.ParticleKind
import com.example.engine.SupplyCrate
import com.example.engine.TracerStyle
import com.example.engine.VisualBox
import com.example.engine.VisualCylinder
import com.example.model.GameConstants
import com.example.model.GamePhase
import com.example.model.GraphicsQuality
import com.example.model.LootKind
import com.example.model.MeleeId
import com.example.model.SkinId
import com.example.model.SupplyDropState
import com.example.model.Team
import com.example.model.WeaponId
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tan

class GameGLSurfaceView(
    context: Context,
    private val engine: GameEngine
) : GLSurfaceView(context) {

    private val rendererImpl: StrikeZoneRenderer

    init {
        setEGLContextClientVersion(3)
        setEGLConfigChooser(8, 8, 8, 8, 24, 0)
        preserveEGLContextOnPause = true
        rendererImpl = StrikeZoneRenderer(engine)
        setRenderer(rendererImpl)
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    override fun onDetachedFromWindow() {
        queueEvent { rendererImpl.release() }
        super.onDetachedFromWindow()
    }
}

private class StrikeZoneRenderer(
    private val engine: GameEngine
) : GLSurfaceView.Renderer {

    private data class MapBatch(
        val matTag: MatTag,
        val vbo: MeshVbo,
        val isTranslucent: Boolean
    )

    private data class CachedBadge(
        var revision: Int = -1,
        var texId: Int = 0
    )

    private val textures = TextureStore()
    private val primitives = PrimitiveLibrary()
    private val mapBatches = ArrayList<MapBatch>()
    private var lastMapRevision = -1

    private val botBadges = HashMap<String, CachedBadge>()
    private val labelTextures = HashMap<String, Int>()

    private var skyQuadVbo = 0
    private var skyProgram = 0
    private var litProgram = 0
    private var unlitProgram = 0

    // Sky uniforms
    private var uSkyTopLoc = 0
    private var uSkyBottomLoc = 0
    private var uSkyFogColorLoc = 0
    private var uSkySunDirLoc = 0
    private var uSkyCamFwdLoc = 0
    private var uSkyCamRightLoc = 0
    private var uSkyCamUpLoc = 0
    private var uSkyTanHalfFovLoc = 0
    private var uSkyAspectLoc = 0
    private var uSkyTimeLoc = 0
    private var uSkyCloudOctavesLoc = 0

    // Lit uniforms
    private var uLitMvpLoc = 0
    private var uLitModelLoc = 0
    private var uLitNormalMatLoc = 0
    private var uLitTexLoc = 0
    private var uLitTintLoc = 0
    private var uLitEmissiveLoc = 0
    private var uLitFogColorLoc = 0
    private var uLitFogDensityLoc = 0
    private var uLitCamPosLoc = 0
    private var uLitSunDirLoc = 0
    private var uLitSunColorLoc = 0
    private var uLitAmbientSkyLoc = 0
    private var uLitAmbientGroundLoc = 0
    private var uLitMuzzlePosLoc = 0
    private var uLitMuzzleColorLoc = 0
    private var uLitWorldAoLoc = 0

    // Unlit uniforms
    private var uUnlitMvpLoc = 0
    private var uUnlitTexLoc = 0
    private var uUnlitColorLoc = 0

    private var viewportWidth = 1280
    private var viewportHeight = 720
    private var aspect = 16f / 9f
    private var lastFrameNs = 0L
    private var elapsedClock = 0f

    // Reusable matrix scratchpad
    private val projMatrix = FloatArray(16)
    private val camWorldMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val viewProjMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val invTempMatrix = FloatArray(16)
    private val normalMat3 = FloatArray(9)

    private val mRoot = FloatArray(16)
    private val mBody = FloatArray(16)
    private val mWaist = FloatArray(16)
    private val mSub = FloatArray(16)
    private val mSub2 = FloatArray(16)
    private val mPart = FloatArray(16)
    private val mPartLocal = FloatArray(16)

    private val tmpCamFwd = FloatArray(3)
    private val tmpCamRight = FloatArray(3)
    private val tmpCamUp = FloatArray(3)

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glDepthFunc(GLES30.GL_LEQUAL)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
        GLES30.glCullFace(GLES30.GL_BACK)
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)

        textures.initAll()
        primitives.init()
        initShaders()
        initSkyQuad()
        lastMapRevision = -1
        botBadges.clear()
        labelTextures.clear()
        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewportWidth = max(1, width)
        viewportHeight = max(1, height)
        aspect = viewportWidth.toFloat() / viewportHeight.toFloat()
        GLES30.glViewport(0, 0, viewportWidth, viewportHeight)
    }

    override fun onDrawFrame(gl: GL10?) {
        val nowNs = System.nanoTime()
        val rawDt = if (lastFrameNs == 0L) 1f / 60f else ((nowNs - lastFrameNs) / 1_000_000_000.0).toFloat()
        lastFrameNs = nowNs
        elapsedClock += min(0.05f, max(0.001f, rawDt))

        engine.stepSimulation(rawDt)

        val settings = engine.settings.value
        val mapCfg = GameConstants.MAPS.getValue(engine.selectedMap)

        synchronized(engine.stateLock) {
            if (lastMapRevision != engine.mapRevision) {
                rebuildMapBatches()
                lastMapRevision = engine.mapRevision
            }

            GLES30.glClearColor(
                redF(mapCfg.fogColor),
                greenF(mapCfg.fogColor),
                blueF(mapCfg.fogColor),
                1f
            )
            GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)

            val fov = engine.cameraFov.coerceIn(18f, 95f)
            Matrix.perspectiveM(projMatrix, 0, fov, aspect, 0.05f, 380f)

            Matrix.setIdentityM(camWorldMatrix, 0)
            Matrix.translateM(camWorldMatrix, 0, engine.cameraPos.x, engine.cameraPos.y, engine.cameraPos.z)
            Matrix.rotateM(camWorldMatrix, 0, radToDeg(engine.cameraYaw), 0f, 1f, 0f)
            Matrix.rotateM(camWorldMatrix, 0, radToDeg(engine.cameraPitch), 1f, 0f, 0f)
            Matrix.rotateM(camWorldMatrix, 0, radToDeg(engine.cameraRoll), 0f, 0f, 1f)
            Matrix.invertM(viewMatrix, 0, camWorldMatrix, 0)
            Matrix.multiplyMM(viewProjMatrix, 0, projMatrix, 0, viewMatrix, 0)

            // Extract world-space camera basis vectors for SkyDome & Billboards
            // OpenGL view-to-world columns: col0 = +X (right), col1 = +Y (up), col2 = +Z (backwards -> forward = -col2)
            tmpCamRight[0] = camWorldMatrix[0]; tmpCamRight[1] = camWorldMatrix[1]; tmpCamRight[2] = camWorldMatrix[2]
            tmpCamUp[0] = camWorldMatrix[4]; tmpCamUp[1] = camWorldMatrix[5]; tmpCamUp[2] = camWorldMatrix[6]
            tmpCamFwd[0] = -camWorldMatrix[8]; tmpCamFwd[1] = -camWorldMatrix[9]; tmpCamFwd[2] = -camWorldMatrix[10]

            val sunX = mapCfg.sunPosition.first
            val sunY = mapCfg.sunPosition.second
            val sunZ = mapCfg.sunPosition.third
            val sunLen = max(0.001f, kotlin.math.sqrt(sunX * sunX + sunY * sunY + sunZ * sunZ))
            val sdx = sunX / sunLen
            val sdy = sunY / sunLen
            val sdz = sunZ / sunLen

            // 1. Sky Dome + Procedural Clouds
            drawSkyDome(mapCfg, fov, sdx, sdy, sdz, settings.graphicsQuality)

            // 2. Setup Lit World Shader Uniforms
            beginLitPass(mapCfg, sdx, sdy, sdz, worldAo = 1f)

            // Opaque Map Geometry
            Matrix.setIdentityM(mRoot, 0)
            setLitModelAndNormal(mRoot)
            GLES30.glUniform3f(uLitEmissiveLoc, 0f, 0f, 0f)
            for (batch in mapBatches) {
                if (batch.isTranslucent) continue
                val tex = textures.mapTextures[batch.matTag] ?: textures.whiteTex
                val tint = mapMatTint(batch.matTag)
                GLES30.glUniform4f(uLitTintLoc, tint[0], tint[1], tint[2], 1f)
                bindTexture2D(tex)
                drawVbo(batch.vbo)
            }

            // Bots (active match / paused / gameover)
            if (engine.gamePhase != GamePhase.LOBBY) {
                drawBotsOpaque()
                drawSupplyCratesOpaque()
                drawGroundLootOpaque()
                drawVfxOpaque()
            }

            // Translucent World Pass (Windows, Water, Crates/Parachutes, VFX, Badges, Labels)
            GLES30.glDepthMask(false)
            beginLitPass(mapCfg, sdx, sdy, sdz, worldAo = 1f)
            Matrix.setIdentityM(mRoot, 0)
            setLitModelAndNormal(mRoot)
            GLES30.glUniform3f(uLitEmissiveLoc, 0f, 0f, 0f)
            for (batch in mapBatches) {
                if (!batch.isTranslucent) continue
                val tex = textures.mapTextures[batch.matTag] ?: textures.whiteTex
                val alpha = if (batch.matTag == MatTag.WATER) 0.85f else 0.72f
                GLES30.glUniform4f(uLitTintLoc, 1f, 1f, 1f, alpha)
                bindTexture2D(tex)
                drawVbo(batch.vbo)
            }

            if (engine.gamePhase != GamePhase.LOBBY) {
                drawWorldTranslucentEntities()
            }
            GLES30.glDepthMask(true)
            GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)

            // 3. Camera-Space Layer (Clear Depth so ViewModel & Lobby Showcase never clip into walls)
            GLES30.glClear(GLES30.GL_DEPTH_BUFFER_BIT)
            if (engine.gamePhase == GamePhase.LOBBY) {
                drawLobbyShowcase(mapCfg, sdx, sdy, sdz)
            } else if (engine.viewModelState.visible) {
                drawFirstPersonViewModel(mapCfg, sdx, sdy, sdz)
            }
        }

        // Frame rate pacing for target FPS
        val targetFps = settings.targetFps.coerceIn(30, 120)
        val targetFrameNs = 1_000_000_000L / targetFps
        val spentNs = System.nanoTime() - nowNs
        val remainMs = (targetFrameNs - spentNs) / 1_000_000L
        if (remainMs in 1..30) {
            try {
                Thread.sleep(remainMs)
            } catch (_: InterruptedException) {
            }
        }
    }

    // ==================== LOBBY SHOWCASE ====================

    private fun drawLobbyShowcase(
        mapCfg: com.example.model.MapConfig,
        sdx: Float,
        sdy: Float,
        sdz: Float
    ) {
        if (engine.lobbyViewMode == "main") {
            // Hero operator + turntable positioned at (0, -0.82, -2.55) in camera space
            Matrix.setIdentityM(mRoot, 0)
            Matrix.multiplyMM(mRoot, 0, camWorldMatrix, 0, identityTranslated(0f, -0.82f, -2.55f), 0)
            Matrix.rotateM(mRoot, 0, radToDeg(engine.lobbyAnchorYaw), 0f, 1f, 0f)

            // Turntable shadow disc (unlit translucent)
            GLES30.glDepthMask(false)
            Matrix.setIdentityM(mSub, 0)
            Matrix.translateM(mSub, 0, mRoot, 0, 0f, 0.018f, 0f)
            Matrix.rotateM(mSub, 0, -90f, 1f, 0f, 0f)
            Matrix.scaleM(mSub, 0, 1.32f, 1.32f, 1f)
            drawUnlitQuad(mSub, textures.contactShadowTex, 1f, 1f, 1f, 0.62f, additive = false)
            GLES30.glDepthMask(true)

            // Golden turntable pedestal
            beginLitPass(mapCfg, sdx, sdy, sdz, worldAo = 0f)
            drawLitShape(mRoot, PrimitiveShape.CYLINDER, textures.polymerTex, 0x1A2230, 0x000000, 0f, -0.02f, 0f, 0f, 0f, 0f, 1.24f, 0.04f, 1.24f)
            drawLitShape(mRoot, PrimitiveShape.CYLINDER, textures.whiteTex, 0xF5B82E, 0x996B0A, 0f, 0.002f, 0f, 0f, 0f, 0f, 1.27f, 0.012f, 1.27f)

            // Draw Lobby Operator Rig + Weapon in hands
            drawLobbyOperatorRig()
        } else {
            // Loadout close-up showcase at (0.04, -0.02, -0.94) in camera space
            Matrix.setIdentityM(mRoot, 0)
            Matrix.multiplyMM(mRoot, 0, camWorldMatrix, 0, identityTranslated(0.04f, -0.02f, -0.94f), 0)
            Matrix.rotateM(mRoot, 0, radToDeg(engine.lobbyAnchorYaw), 0f, 1f, 0f)

            beginLitPass(mapCfg, sdx, sdy, sdz, worldAo = 0f)
            // Mini turntable beneath weapon
            drawLitShape(mRoot, PrimitiveShape.CYLINDER, textures.polymerTex, 0x151D2B, 0x000000, 0f, -0.19f, 0f, 0f, 0f, 0f, 0.69f, 0.024f, 0.69f)
            drawLitShape(mRoot, PrimitiveShape.CYLINDER, textures.whiteTex, 0xF5B82E, 0xB88212, 0f, -0.175f, 0f, 0f, 0f, 0f, 0.71f, 0.008f, 0.71f)

            // Spinning & bobbing showcase weapon or melee
            Matrix.setIdentityM(mBody, 0)
            Matrix.translateM(mBody, 0, mRoot, 0, 0f, engine.lobbyWeaponBobY, 0f)
            val baseRotY = (PI.toFloat() / 2.2f) + engine.lobbyWeaponSpinY
            Matrix.rotateM(mBody, 0, radToDeg(baseRotY), 0f, 1f, 0f)

            if (engine.lobbyShowcaseMode == "melee") {
                val mId = engine.selectedMelee
                val sc = when (mId) {
                    MeleeId.KATANA -> 0.68f
                    MeleeId.WRENCH -> 1.15f
                    MeleeId.KNIFE -> 1.32f
                }
                Matrix.rotateM(mBody, 0, radToDeg(-0.22f), 1f, 0f, 0f)
                Matrix.rotateM(mBody, 0, radToDeg(0.18f), 0f, 0f, 1f)
                Matrix.scaleM(mBody, 0, sc, sc, sc)
                drawModelParts(mBody, WeaponBlueprintFactory.meleeParts.getValue(mId), engine.selectedSkin, null, 0f, 0f, 0f, 0f, true)
            } else {
                val wId = engine.selectedWeapon
                val sc = when (wId) {
                    WeaponId.DEAGLE -> 1.38f
                    WeaponId.MP5, WeaponId.P90 -> 1.06f
                    WeaponId.AWP -> 0.78f
                    WeaponId.SHOTGUN -> 0.88f
                    else -> 0.95f
                }
                Matrix.scaleM(mBody, 0, sc, sc, sc)
                val mount = GameEngine.WEAPON_MOUNTS.getValue(wId)
                drawModelParts(
                    parentMatrix = mBody,
                    parts = WeaponBlueprintFactory.weaponParts.getValue(wId),
                    skinId = engine.selectedSkin,
                    mount = mount,
                    magX = 0f,
                    magY = 0f,
                    magZ = 0f,
                    chargingZ = 0f,
                    magVisible = true
                )
            }
        }
    }

    private fun drawLobbyOperatorRig() {
        val elapsed = engine.lobbyIdleTime
        val clothCol = 0x334155
        val armorCol = 0x1E3A5F
        val goldCol = 0xF5B82E
        val gearCol = 0x151921
        val visorCol = 0x38BDF8

        // Legs (-1 left forward, +1 right planted)
        for (side in intArrayOf(-1, 1)) {
            val strideZ = if (side < 0) 0.06f else -0.06f
            val rotX = if (side < 0) -0.08f else 0.06f
            Matrix.setIdentityM(mBody, 0)
            Matrix.translateM(mBody, 0, mRoot, 0, side * 0.145f, 0.89f, strideZ)
            applyEulerXYZ(mBody, rotX, side * -0.1f, side * 0.03f)
            drawLitShape(mBody, PrimitiveShape.CUBE, textures.sleeveTex, clothCol, 0, 0f, -0.21f, 0f, 0f, 0f, 0f, 0.185f, 0.43f, 0.21f)
            drawLitShape(mBody, PrimitiveShape.CUBE, textures.polymerTex, gearCol, 0, side * 0.1f, -0.19f, 0.01f, 0f, 0f, 0f, 0.05f, 0.2f, 0.14f)

            Matrix.setIdentityM(mSub, 0)
            Matrix.translateM(mSub, 0, mBody, 0, 0f, -0.43f, 0f)
            Matrix.rotateM(mSub, 0, radToDeg(if (strideZ > 0f) 0.12f else 0.06f), 1f, 0f, 0f)
            drawLitShape(mSub, PrimitiveShape.CUBE, textures.polymerTex, gearCol, 0, 0f, -0.02f, 0.015f, 0f, 0f, 0f, 0.195f, 0.125f, 0.23f)
            drawLitShape(mSub, PrimitiveShape.CUBE, textures.sleeveTex, clothCol, 0, 0f, -0.2f, 0f, 0f, 0f, 0f, 0.165f, 0.34f, 0.19f)
            drawLitShape(mSub, PrimitiveShape.CUBE, textures.polymerTex, gearCol, 0, 0f, -0.39f, 0.035f, 0f, 0f, 0f, 0.175f, 0.145f, 0.27f)
        }

        // Pelvis & Gold Belt Buckle
        drawLitShape(mRoot, PrimitiveShape.CUBE, textures.polymerTex, gearCol, 0, 0f, 0.92f, 0f, 0f, 0f, 0f, 0.43f, 0.16f, 0.26f)
        drawLitShape(mRoot, PrimitiveShape.CUBE, textures.whiteTex, goldCol, 0x664400, 0f, 0.94f, 0.13f, 0f, 0f, 0f, 0.1f, 0.07f, 0.04f)

        // Upper body with breathing animation
        Matrix.setIdentityM(mWaist, 0)
        Matrix.translateM(mWaist, 0, mRoot, 0, 0f, 0.98f + sin(elapsed * 1.8f) * 0.008f, 0f)
        applyEulerXYZ(mWaist, sin(elapsed * 1.8f) * 0.014f, -0.18f, 0f)

        drawLitShape(mWaist, PrimitiveShape.CUBE, textures.sleeveTex, clothCol, 0, 0f, 0.26f, 0f, 0f, 0f, 0f, 0.49f, 0.55f, 0.29f)
        drawLitShape(mWaist, PrimitiveShape.CUBE, textures.gunMetalTex, armorCol, 0, 0f, 0.27f, 0f, 0f, 0f, 0f, 0.52f, 0.43f, 0.33f)
        drawLitShape(mWaist, PrimitiveShape.CUBE, textures.whiteTex, goldCol, 0x664400, 0f, 0.38f, 0.165f, 0f, 0f, 0f, 0.18f, 0.045f, 0.03f)
        drawLitShape(mWaist, PrimitiveShape.CUBE, textures.polymerTex, gearCol, 0, 0f, 0.16f, 0.175f, 0f, 0f, 0f, 0.38f, 0.145f, 0.065f)
        drawLitShape(mWaist, PrimitiveShape.CUBE, textures.polymerTex, gearCol, 0, 0f, 0.29f, -0.2f, 0f, 0f, 0f, 0.34f, 0.36f, 0.15f)

        // Head & glowing cyan visor
        Matrix.setIdentityM(mSub, 0)
        Matrix.translateM(mSub, 0, mWaist, 0, 0f, 0.65f, 0f)
        applyEulerXYZ(mSub, sin(elapsed * 1.1f) * 0.025f, 0.16f, 0f)
        drawLitShape(mSub, PrimitiveShape.CUBE, textures.polymerTex, gearCol, 0, 0f, 0f, 0f, 0f, 0f, 0f, 0.24f, 0.25f, 0.25f)
        drawLitShape(mSub, PrimitiveShape.SPHERE, textures.gunMetalTex, armorCol, 0, 0f, 0.055f, -0.01f, 0f, 0f, 0f, 0.336f, 0.302f, 0.363f)
        drawLitShape(mSub, PrimitiveShape.CUBE, textures.whiteTex, goldCol, 0x553A00, 0f, 0.1f, 0.145f, 0f, 0f, 0f, 0.065f, 0.055f, 0.04f)
        drawLitShape(mSub, PrimitiveShape.CUBE, textures.whiteTex, visorCol, 0x00D9FF, 0f, 0.015f, 0.125f, 0f, 0f, 0f, 0.22f, 0.075f, 0.06f)

        // Left Arm
        Matrix.setIdentityM(mSub, 0)
        Matrix.translateM(mSub, 0, mWaist, 0, -0.31f, 0.46f, 0f)
        drawLitShape(mSub, PrimitiveShape.CUBE, textures.gunMetalTex, armorCol, 0, 0f, 0f, 0f, 0f, 0f, 0f, 0.15f, 0.14f, 0.19f)
        drawLitShape(mSub, PrimitiveShape.CUBE, textures.sleeveTex, clothCol, 0, 0.11f, -0.17f, 0.2f, -1.02f, 0f, -0.45f, 0.13f, 0.44f, 0.13f)
        drawLitShape(mSub, PrimitiveShape.CUBE, textures.gloveTex, gearCol, 0, 0.21f, -0.25f, 0.34f, 0f, 0f, 0f, 0.09f, 0.09f, 0.11f)

        // Right Arm
        Matrix.setIdentityM(mSub, 0)
        Matrix.translateM(mSub, 0, mWaist, 0, 0.31f, 0.46f, 0f)
        drawLitShape(mSub, PrimitiveShape.CUBE, textures.gunMetalTex, armorCol, 0, 0f, 0f, 0f, 0f, 0f, 0f, 0.15f, 0.14f, 0.19f)
        drawLitShape(mSub, PrimitiveShape.CUBE, textures.sleeveTex, clothCol, 0, -0.08f, -0.18f, 0.18f, -1.08f, 0f, 0.25f, 0.13f, 0.44f, 0.13f)
        drawLitShape(mSub, PrimitiveShape.CUBE, textures.gloveTex, gearCol, 0, -0.12f, -0.26f, 0.29f, 0f, 0f, 0f, 0.09f, 0.09f, 0.11f)

        // Equipped weapon across operator's chest/hands
        Matrix.setIdentityM(mSub, 0)
        Matrix.translateM(mSub, 0, mWaist, 0, 0.02f, 0.21f, 0.32f)
        applyEulerXYZ(mSub, 0.08f, 1.72f, -0.06f)

        if (engine.lobbyShowcaseMode == "melee") {
            val mId = engine.selectedMelee
            val sc = when (mId) {
                MeleeId.KATANA -> 0.62f
                MeleeId.WRENCH -> 0.88f
                MeleeId.KNIFE -> 0.95f
            }
            applyEulerXYZ(mSub, -0.35f, -0.55f, -0.35f)
            Matrix.scaleM(mSub, 0, sc, sc, sc)
            drawModelParts(mSub, WeaponBlueprintFactory.meleeParts.getValue(mId), engine.selectedSkin, null, 0f, 0f, 0f, 0f, true)
        } else {
            val wId = engine.selectedWeapon
            val sc = when (wId) {
                WeaponId.DEAGLE -> 1.05f
                WeaponId.AWP -> 0.72f
                WeaponId.SHOTGUN -> 0.82f
                else -> 0.88f
            }
            Matrix.scaleM(mSub, 0, sc, sc, sc)
            val mount = GameEngine.WEAPON_MOUNTS.getValue(wId)
            drawModelParts(mSub, WeaponBlueprintFactory.weaponParts.getValue(wId), engine.selectedSkin, mount, 0f, 0f, 0f, 0f, true)
        }
    }

    // ==================== FIRST-PERSON VIEWMODEL ====================

    private fun drawFirstPersonViewModel(
        mapCfg: com.example.model.MapConfig,
        sdx: Float,
        sdy: Float,
        sdz: Float
    ) {
        val vm = engine.viewModelState
        Matrix.setIdentityM(mRoot, 0)
        Matrix.multiplyMM(mRoot, 0, camWorldMatrix, 0, identityTranslated(vm.posX, vm.posY, vm.posZ), 0)
        // Viewmodel Euler is YXZ
        Matrix.rotateM(mRoot, 0, radToDeg(vm.rotY), 0f, 1f, 0f)
        Matrix.rotateM(mRoot, 0, radToDeg(vm.rotX), 1f, 0f, 0f)
        Matrix.rotateM(mRoot, 0, radToDeg(vm.rotZ), 0f, 0f, 1f)

        beginLitPass(mapCfg, sdx, sdy, sdz, worldAo = 0f)

        // Draw Weapon / Melee / Medkit
        when (vm.slot) {
            2 -> {
                drawModelParts(mRoot, WeaponBlueprintFactory.meleeParts.getValue(vm.meleeId), engine.selectedSkin, null, 0f, 0f, 0f, 0f, true)
                val mount = GameEngine.MELEE_MOUNTS.getValue(vm.meleeId)
                drawFirstPersonArms(mRoot, mount.rightGripPos.x, mount.rightGripPos.y, mount.rightGripPos.z, vm.leftHandX, vm.leftHandY, vm.leftHandZ, isMedkit = false)
            }
            3 -> {
                drawModelParts(mRoot, WeaponBlueprintFactory.medkitParts, engine.selectedSkin, null, 0f, 0f, 0f, 0f, true)
                drawFirstPersonArms(mRoot, 0.11f, -0.02f, 0.04f, -0.11f, -0.02f, 0.04f, isMedkit = true)
            }
            else -> {
                val mount = GameEngine.WEAPON_MOUNTS.getValue(vm.weaponId)
                drawModelParts(
                    parentMatrix = mRoot,
                    parts = WeaponBlueprintFactory.weaponParts.getValue(vm.weaponId),
                    skinId = engine.selectedSkin,
                    mount = mount,
                    magX = vm.magX,
                    magY = vm.magY,
                    magZ = vm.magZ,
                    chargingZ = vm.chargingHandleZ,
                    magVisible = vm.magVisible
                )
                drawFirstPersonArms(
                    mRoot,
                    mount.rightGripPos.x, mount.rightGripPos.y, mount.rightGripPos.z,
                    vm.leftHandX, vm.leftHandY, vm.leftHandZ,
                    isMedkit = false
                )
            }
        }
    }

    private fun drawFirstPersonArms(
        rootMat: FloatArray,
        rgX: Float, rgY: Float, rgZ: Float,
        lhX: Float, lhY: Float, lhZ: Float,
        isMedkit: Boolean
    ) {
        // Right forearm + glove
        drawArmLimb(rootMat, 0.25f, -0.15f, 0.44f, rgX, rgY, rgZ, withWatch = false, isMedkit = isMedkit)
        // Left forearm + glove + glowing tactical watch
        drawArmLimb(rootMat, -0.25f, -0.15f, 0.44f, lhX, lhY, lhZ, withWatch = true, isMedkit = isMedkit)
    }

    private fun drawArmLimb(
        rootMat: FloatArray,
        shoulderX: Float, shoulderY: Float, shoulderZ: Float,
        handX: Float, handY: Float, handZ: Float,
        withWatch: Boolean,
        isMedkit: Boolean
    ) {
        val dx = handX - shoulderX
        val dy = handY - shoulderY
        val dz = handZ - shoulderZ
        val len = max(0.05f, kotlin.math.sqrt(dx * dx + dy * dy + dz * dz))
        val nx = dx / len
        val ny = dy / len
        val nz = dz / len

        // Align limb Z axis with direction from hand -> shoulder (matching lookAt)
        val yawDeg = radToDeg(atan2(-nx, -nz))
        val pitchDeg = radToDeg(kotlin.math.asin(ny.coerceIn(-1f, 1f)))

        // Glove at hand
        Matrix.setIdentityM(mSub, 0)
        Matrix.translateM(mSub, 0, rootMat, 0, handX, handY, handZ)
        Matrix.rotateM(mSub, 0, yawDeg, 0f, 1f, 0f)
        Matrix.rotateM(mSub, 0, pitchDeg, 1f, 0f, 0f)
        drawLitShape(mSub, PrimitiveShape.CUBE, textures.gloveTex, 0x3A414A, 0, 0f, 0f, 0f, 0f, 0f, 0f, 0.068f, 0.056f, 0.088f)
        drawLitShape(mSub, PrimitiveShape.CUBE, textures.fleshTex, 0xE5BEAA, 0, 0f, 0.008f, -0.044f, 0f, 0f, 0f, 0.062f, 0.042f, 0.025f)

        // Forearm extending back toward shoulder
        val armCenterZ = len * 0.48f
        drawLitShape(mSub, PrimitiveShape.CUBE, textures.sleeveTex, 0x334155, 0, 0f, 0f, armCenterZ, 0f, 0f, 0f, 0.082f, 0.082f, len * 0.92f)
        if (withWatch && !isMedkit) {
            drawLitShape(mSub, PrimitiveShape.CUBE, textures.watchDialTex, 0x38BDF8, 0x164E63, 0f, 0.043f, 0.095f, 0f, 0f, 0f, 0.044f, 0.01f, 0.042f)
        }
    }

    // ==================== BOTS RENDERING ====================

    private fun drawBotsOpaque() {
        val bots = engine.botManager.bots
        for (i in bots.indices) {
            val bot = bots[i]
            Matrix.setIdentityM(mRoot, 0)
            Matrix.translateM(mRoot, 0, bot.position.x, bot.position.y, bot.position.z)
            Matrix.rotateM(mRoot, 0, radToDeg(bot.yaw), 0f, 1f, 0f)

            val isBlue = bot.team == Team.BLUE
            val armorCol = when (bot.team) {
                Team.BLUE -> 0x1D4F8C
                Team.RED -> 0x8C1E24
                Team.FFA -> 0x6E3A8C
            }
            val clothCol = when (bot.team) {
                Team.BLUE -> 0x202C3D
                Team.RED -> 0x2B2022
                Team.FFA -> 0x282430
            }
            val visorCol = when (bot.team) {
                Team.BLUE -> 0x00D9FF
                Team.RED -> 0xFF4B2B
                Team.FFA -> 0xFFAA00
            }
            val gearCol = 0x17191C

            // Compute death / slide / crouch posture
            var bodyY = 0f
            var bodyRotX = 0f
            var bodyRotZ = 0f
            var bodyScale = 1f
            var diamondProgress = 0f

            if (!bot.alive) {
                if (bot.deathStyle == BotDeathStyle.DIAMOND) {
                    diamondProgress = min(1f, bot.deathElapsed / 0.22f)
                    bodyScale = max(0.01f, 1f - diamondProgress)
                    if (bodyScale <= 0.02f) continue
                    bodyY = diamondProgress * 0.55f
                    bodyRotX = 0.25f * diamondProgress
                    bodyRotZ = 0.3f * diamondProgress
                } else {
                    val t = min(1f, bot.deathElapsed / 0.44f)
                    val ease = 1f - (1f - t).pow(2.5f)
                    bodyRotX = bot.deathDir * 1.48f * ease
                    bodyRotZ = bot.deathSideRoll * ease
                    bodyY = 0.14f * ease
                }
            } else if (bot.slideTimer > 0f) {
                bodyRotX = -0.78f
                bodyY = -0.34f
            } else if (bot.crouchAmount > 0.01f) {
                bodyY = -bot.crouchAmount * 0.24f
            }

            Matrix.setIdentityM(mBody, 0)
            Matrix.translateM(mBody, 0, mRoot, 0, 0f, bodyY, 0f)
            if (!bot.alive) {
                applyEulerXYZ(mBody, bodyRotX, 0f, bodyRotZ)
                Matrix.scaleM(mBody, 0, bodyScale, bodyScale, bodyScale)
            } else if (bot.slideTimer > 0f) {
                Matrix.rotateM(mBody, 0, radToDeg(bodyRotX), 1f, 0f, 0f)
            }

            // Walking stride & knee bends
            val walkW = if (bot.alive) bot.walkWeight else 0f
            val stride = sin(bot.walkPhase) * 0.62f * walkW
            val lKnee = max(0f, sin(bot.walkPhase + 0.55f)) * 0.92f * walkW
            val rKnee = max(0f, -sin(bot.walkPhase + 0.55f)) * 0.92f * walkW
            val crouchHip = if (bot.alive && bot.slideTimer <= 0f) bot.crouchAmount * 0.58f else 0f
            val crouchKnee = if (bot.alive && bot.slideTimer <= 0f) bot.crouchAmount * 1.05f else 0f
            val bob = if (bot.alive && bot.slideTimer <= 0f) {
                abs(sin(bot.walkPhase)) * 0.052f * walkW - bot.crouchAmount * 0.04f
            } else 0f

            // Legs
            for (side in intArrayOf(-1, 1)) {
                val hipAngle = if (!bot.alive) 0f else if (bot.slideTimer > 0f) (if (side < 0) 0.35f else 0.12f) else ((if (side < 0) stride else -stride) - crouchHip)
                val kneeAngle = if (!bot.alive) 0f else if (bot.slideTimer > 0f) (if (side < 0) 0.45f else 1.25f) else ((if (side < 0) lKnee else rKnee) + crouchKnee)

                Matrix.setIdentityM(mSub, 0)
                Matrix.translateM(mSub, 0, mBody, 0, side * 0.13f, 0.88f, 0f)
                Matrix.rotateM(mSub, 0, radToDeg(hipAngle), 1f, 0f, 0f)
                drawLitShape(mSub, PrimitiveShape.CUBE, textures.sleeveTex, clothCol, 0, 0f, -0.21f, 0f, 0f, 0f, 0f, 0.18f, 0.42f, 0.2f)

                Matrix.setIdentityM(mSub2, 0)
                Matrix.translateM(mSub2, 0, mSub, 0, 0f, -0.42f, 0f)
                Matrix.rotateM(mSub2, 0, radToDeg(kneeAngle), 1f, 0f, 0f)
                drawLitShape(mSub2, PrimitiveShape.CUBE, textures.polymerTex, gearCol, 0, 0f, -0.02f, 0.015f, 0f, 0f, 0f, 0.19f, 0.12f, 0.22f)
                drawLitShape(mSub2, PrimitiveShape.CUBE, textures.sleeveTex, clothCol, 0, 0f, -0.2f, 0f, 0f, 0f, 0f, 0.16f, 0.34f, 0.18f)
                drawLitShape(mSub2, PrimitiveShape.CUBE, textures.polymerTex, gearCol, 0, 0f, -0.39f, 0.03f, 0f, 0f, 0f, 0.17f, 0.14f, 0.26f)
            }

            // Pelvis
            drawLitShape(mBody, PrimitiveShape.CUBE, textures.polymerTex, gearCol, 0, 0f, 0.92f + bob, 0f, 0f, 0f, 0f, 0.42f, 0.16f, 0.25f)

            // Upper body
            val upperRotY = if (bot.alive && bot.slideTimer <= 0f) cos(bot.walkPhase) * 0.06f * walkW else 0f
            val upperRotX = if (bot.alive && bot.slideTimer <= 0f) 0.07f * walkW + bot.crouchAmount * 0.22f else 0f
            Matrix.setIdentityM(mWaist, 0)
            Matrix.translateM(mWaist, 0, mBody, 0, 0f, 0.98f + bob, 0f)
            Matrix.rotateM(mWaist, 0, radToDeg(upperRotY), 0f, 1f, 0f)
            Matrix.rotateM(mWaist, 0, radToDeg(upperRotX), 1f, 0f, 0f)

            drawLitShape(mWaist, PrimitiveShape.CUBE, textures.sleeveTex, clothCol, 0, 0f, 0.26f, 0f, 0f, 0f, 0f, 0.48f, 0.54f, 0.28f)
            drawLitShape(mWaist, PrimitiveShape.CUBE, textures.gunMetalTex, armorCol, 0, 0f, 0.27f, 0f, 0f, 0f, 0f, 0.51f, 0.42f, 0.32f)
            drawLitShape(mWaist, PrimitiveShape.CUBE, textures.polymerTex, gearCol, 0, 0f, 0.16f, 0.17f, 0f, 0f, 0f, 0.36f, 0.14f, 0.06f)
            drawLitShape(mWaist, PrimitiveShape.CUBE, textures.polymerTex, gearCol, 0, 0f, 0.29f, -0.19f, 0f, 0f, 0f, 0.32f, 0.34f, 0.14f)

            // Head & Glowing Visor
            Matrix.setIdentityM(mSub, 0)
            Matrix.translateM(mSub, 0, mWaist, 0, 0f, 0.64f, 0f)
            drawLitShape(mSub, PrimitiveShape.CUBE, textures.polymerTex, gearCol, 0, 0f, 0f, 0f, 0f, 0f, 0f, 0.24f, 0.25f, 0.25f)
            drawLitShape(mSub, PrimitiveShape.SPHERE, textures.gunMetalTex, armorCol, 0, 0f, 0.05f, -0.01f, 0f, 0f, 0f, 0.33f, 0.297f, 0.356f)
            val visorGlow = if (diamondProgress > 0f) 0xE879F9 else visorCol
            drawLitShape(mSub, PrimitiveShape.CUBE, textures.whiteTex, visorGlow, visorGlow, 0f, 0.015f, 0.12f, 0f, 0f, 0f, 0.21f, 0.075f, 0.06f)

            // Arms + Weapon
            val meleeSwingPhase = if (bot.meleeSwingTimer > 0f) sin((bot.meleeSwingTimer / 0.34f) * PI.toFloat()) else 0f
            val lArmRotX = if (bot.holdingMelee) 0.18f - meleeSwingPhase * 0.35f else -0.05f * walkW
            val rArmRotX = if (bot.holdingMelee) -0.25f + meleeSwingPhase * 1.35f else (if (bot.flashTimer > 0f) -0.08f else 0f)
            val rArmRotY = if (bot.holdingMelee) meleeSwingPhase * 0.55f else 0f
            val rArmRotZ = if (bot.holdingMelee) meleeSwingPhase * 0.35f else 0f

            // Left arm
            Matrix.setIdentityM(mSub, 0)
            Matrix.translateM(mSub, 0, mWaist, 0, -0.31f, 0.46f, 0f)
            Matrix.rotateM(mSub, 0, radToDeg(lArmRotX), 1f, 0f, 0f)
            drawLitShape(mSub, PrimitiveShape.CUBE, textures.gunMetalTex, armorCol, 0, 0f, 0f, 0f, 0f, 0f, 0f, 0.14f, 0.14f, 0.18f)
            drawLitShape(mSub, PrimitiveShape.CUBE, textures.sleeveTex, clothCol, 0, 0.05f, -0.16f, 0.18f, -0.95f, 0f, 0f, 0.13f, 0.44f, 0.13f)

            // Right arm + Rifle or Melee
            Matrix.setIdentityM(mSub, 0)
            Matrix.translateM(mSub, 0, mWaist, 0, 0.31f, 0.46f, 0f)
            applyEulerXYZ(mSub, rArmRotX, rArmRotY, rArmRotZ)
            drawLitShape(mSub, PrimitiveShape.CUBE, textures.gunMetalTex, armorCol, 0, 0f, 0f, 0f, 0f, 0f, 0f, 0.14f, 0.14f, 0.18f)
            drawLitShape(mSub, PrimitiveShape.CUBE, textures.sleeveTex, clothCol, 0, -0.04f, -0.16f, 0.16f, -1.05f, 0f, 0f, 0.13f, 0.44f, 0.13f)

            if (bot.holdingMelee) {
                Matrix.setIdentityM(mSub2, 0)
                Matrix.translateM(mSub2, 0, mSub, 0, -0.06f, -0.18f, 0.34f)
                drawLitShape(mSub2, PrimitiveShape.CYLINDER, textures.polymerTex, gearCol, 0, 0f, 0f, 0f, PI.toFloat() / 2.6f, 0f, 0f, 0.042f, 0.16f, 0.042f)
                drawLitShape(mSub2, PrimitiveShape.CUBE, textures.gunMetalTex, armorCol, 0, 0f, 0.055f, 0.045f, 0f, 0f, 0f, 0.08f, 0.024f, 0.03f)
                drawLitShape(mSub2, PrimitiveShape.CUBE, textures.gunMetalTex, 0xD0D8E2, 0, 0f, 0.24f, 0.14f, 0.46f, 0f, 0f, 0.018f, 0.42f, 0.055f)
            } else {
                drawLitShape(mSub, PrimitiveShape.CUBE, textures.polymerTex, gearCol, 0, -0.08f, -0.16f, 0.36f, 0f, 0f, 0f, 0.06f, 0.08f, 0.56f)
                drawLitShape(mSub, PrimitiveShape.CYLINDER, textures.gunMetalTex, gearCol, 0, -0.08f, -0.15f, 0.72f, PI.toFloat() / 2f, 0f, 0f, 0.028f, 0.32f, 0.028f)
                drawLitShape(mSub, PrimitiveShape.CUBE, textures.gunMetalTex, armorCol, 0, -0.08f, -0.24f, 0.4f, 0f, 0f, 0f, 0.04f, 0.14f, 0.06f)
            }
        }
    }

    // ==================== SUPPLY CRATES & GROUND LOOT ====================

    private fun drawSupplyCratesOpaque() {
        val crates = engine.supplyDrops.crates
        for (i in crates.indices) {
            val c = crates[i]
            val fadeAlpha = if (c.state == SupplyDropState.OPENED) {
                max(0f, 1f - max(0f, c.openedTimer - 11f) / 3f)
            } else 1f
            if (fadeAlpha <= 0.05f) continue

            Matrix.setIdentityM(mRoot, 0)
            Matrix.translateM(mRoot, 0, c.position.x, c.position.y, c.position.z)
            applyEulerXYZ(mRoot, c.swayX, 0f, c.swayZ)

            // Main crate base & straps & corners
            drawLitShape(mRoot, PrimitiveShape.CUBE, textures.mapTextures[MatTag.MILITARY_GREEN] ?: textures.whiteTex, 0x2F4636, 0, 0f, 0.45f, 0f, 0f, 0f, 0f, 1.18f, 0.84f, 1.18f)
            drawLitShape(mRoot, PrimitiveShape.CUBE, textures.whiteTex, 0xF5B82E, 0x664400, -0.34f, 0.45f, 0f, 0f, 0f, 0f, 0.12f, 0.87f, 1.21f)
            drawLitShape(mRoot, PrimitiveShape.CUBE, textures.whiteTex, 0xF5B82E, 0x664400, 0.34f, 0.45f, 0f, 0f, 0f, 0f, 0.12f, 0.87f, 1.21f)
            drawLitShape(mRoot, PrimitiveShape.CUBE, textures.whiteTex, 0x0EA5E9, 0x0088CC, 0f, 0.56f, 0.605f, 0f, 0f, 0f, 0.52f, 0.11f, 0.02f)

            // Lid hinge
            Matrix.setIdentityM(mSub, 0)
            Matrix.translateM(mSub, 0, mRoot, 0, 0f, 0.87f, -0.59f)
            Matrix.rotateM(mSub, 0, radToDeg(-c.openAnim * 1.45f), 1f, 0f, 0f)
            drawLitShape(mSub, PrimitiveShape.CUBE, textures.polymerTex, 0x1F2D27, 0, 0f, 0.07f, 0.59f, 0f, 0f, 0f, 1.24f, 0.14f, 1.24f)

            // Parachute canopy while falling
            if (c.state == SupplyDropState.FALLING) {
                drawLitShape(mRoot, PrimitiveShape.SPHERE, textures.whiteTex, 0xF8FAFC, 0, 0f, 4.15f, 0f, 0f, 0f, 0f, 3.8f, 1.9f, 3.8f)
                drawLitShape(mRoot, PrimitiveShape.CYLINDER, textures.whiteTex, 0xE2E8F0, 0, -0.7f, 2.35f, -0.7f, -0.38f, 0f, 0.32f, 0.03f, 2.9f, 0.03f)
                drawLitShape(mRoot, PrimitiveShape.CYLINDER, textures.whiteTex, 0xE2E8F0, 0, 0.7f, 2.35f, -0.7f, -0.38f, 0f, -0.32f, 0.03f, 2.9f, 0.03f)
                drawLitShape(mRoot, PrimitiveShape.CYLINDER, textures.whiteTex, 0xE2E8F0, 0, -0.7f, 2.35f, 0.7f, 0.38f, 0f, 0.32f, 0.03f, 2.9f, 0.03f)
                drawLitShape(mRoot, PrimitiveShape.CYLINDER, textures.whiteTex, 0xE2E8F0, 0, 0.7f, 2.35f, 0.7f, 0.38f, 0f, -0.32f, 0.03f, 2.9f, 0.03f)
            }
        }
    }

    private fun drawGroundLootOpaque() {
        val items = engine.supplyDrops.lootItems
        for (i in items.indices) {
            val item = items[i]
            Matrix.setIdentityM(mRoot, 0)
            Matrix.translateM(mRoot, 0, item.renderPos.x, item.renderPos.y + item.hoverOffsetY, item.renderPos.z)
            Matrix.rotateM(mRoot, 0, radToDeg(item.spinYaw), 0f, 1f, 0f)

            when (item.kind) {
                LootKind.MEDKIT -> {
                    Matrix.scaleM(mRoot, 0, 1.35f, 1.35f, 1.35f)
                    drawModelParts(mRoot, WeaponBlueprintFactory.medkitParts, SkinId.MATTE_BLACK, null, 0f, 0f, 0f, 0f, true)
                }
                LootKind.AMMO -> {
                    drawLitShape(mRoot, PrimitiveShape.CUBE, textures.polymerTex, 0x1E293B, 0, 0f, 0f, 0f, 0f, 0f, 0f, 0.36f, 0.22f, 0.24f)
                    drawLitShape(mRoot, PrimitiveShape.CUBE, textures.whiteTex, 0x38BDF8, 0x0EA5E9, 0f, 0.05f, 0f, 0f, 0f, 0f, 0.37f, 0.05f, 0.25f)
                    drawLitShape(mRoot, PrimitiveShape.CUBE, textures.whiteTex, 0xF5B82E, 0x854D0E, 0f, 0.115f, 0f, 0f, 0f, 0f, 0.18f, 0.02f, 0.14f)
                }
                LootKind.WEAPON -> {
                    val wId = item.weaponId ?: WeaponId.M4A1
                    val sc = when (wId) {
                        WeaponId.AWP -> 0.85f
                        WeaponId.DEAGLE -> 1.35f
                        else -> 1.12f
                    }
                    Matrix.scaleM(mRoot, 0, sc, sc, sc)
                    val mount = GameEngine.WEAPON_MOUNTS.getValue(wId)
                    val skin = if (wId == WeaponId.AK47_MYTHIC) SkinId.MATTE_BLACK else SkinId.GOLD
                    drawModelParts(mRoot, WeaponBlueprintFactory.weaponParts.getValue(wId), skin, mount, 0f, 0f, 0f, 0f, true)
                }
            }
        }
    }

    private fun drawVfxOpaque() {
        // Shell casings
        val particles = engine.vfx.particles
        for (p in particles) {
            if (!p.active || p.kind != ParticleKind.CASING) continue
            Matrix.setIdentityM(mRoot, 0)
            Matrix.translateM(mRoot, 0, p.pos.x, p.pos.y, p.pos.z)
            applyEulerXYZ(mRoot, p.rot.x, p.rot.y, p.rot.z)
            drawLitShape(mRoot, PrimitiveShape.CYLINDER, textures.whiteTex, 0xE5C158, 0, 0f, 0f, 0f, 0f, 0f, 0f, 0.009f, 0.024f, 0.009f)
        }
    }

    // ==================== TRANSLUCENT / ADDITIVE / BILLBOARDS ====================

    private fun drawWorldTranslucentEntities() {
        // 1. Contact shadows under bots & crates & loot
        for (bot in engine.botManager.bots) {
            if (!bot.alive) continue
            Matrix.setIdentityM(mRoot, 0)
            Matrix.translateM(mRoot, 0, bot.position.x, bot.position.y + 0.03f, bot.position.z)
            Matrix.rotateM(mRoot, 0, -90f, 1f, 0f, 0f)
            Matrix.scaleM(mRoot, 0, 1.15f, 1.15f, 1f)
            drawUnlitQuad(mRoot, textures.contactShadowTex, 1f, 1f, 1f, 0.52f, additive = false)
        }

        // 2. Supply crate beacon beams & pulsing landing rings
        for (c in engine.supplyDrops.crates) {
            if (c.state == SupplyDropState.OPENED) continue
            val isLanded = c.state == SupplyDropState.LANDED
            val pulse = 0.72f + sin(elapsedClock * 5.2f) * 0.25f

            // Ground beacon ring
            Matrix.setIdentityM(mRoot, 0)
            Matrix.translateM(mRoot, 0, c.position.x, c.targetGroundY + 0.04f, c.position.z)
            Matrix.rotateM(mRoot, 0, -90f, 1f, 0f, 0f)
            val ringScale = if (isLanded) 1.55f + sin(elapsedClock * 4f) * 0.15f else 1.8f
            Matrix.scaleM(mRoot, 0, ringScale, ringScale, 1f)
            drawUnlitQuad(mRoot, textures.contactShadowTex, 0.98f, 0.72f, 0.18f, 0.65f * pulse, additive = true)

            // Vertical cyan/gold beacon beam
            if (isLanded) {
                drawBeamBillboard(
                    c.position.x, c.position.y + 0.8f, c.position.z,
                    c.position.x, c.position.y + 24f, c.position.z,
                    0.22f * c.flareScale, 0.22f, 0.75f, 0.98f, 0.34f * pulse
                )
            }
        }

        // 3. Tracer Beams (Additive billboards)
        for (t in engine.vfx.tracers) {
            if (!t.active) continue
            val alpha = max(0f, 1f - t.age / t.maxAge)
            val width = when (t.style) {
                TracerStyle.MYTHIC -> 0.075f
                TracerStyle.ENEMY -> 0.048f
                TracerStyle.PLAYER -> 0.055f
            }
            val (r, g, b) = when (t.style) {
                TracerStyle.MYTHIC -> Triple(0.85f, 0.35f, 1.0f)
                TracerStyle.ENEMY -> Triple(1.0f, 0.38f, 0.18f)
                TracerStyle.PLAYER -> Triple(1.0f, 0.90f, 0.55f)
            }
            drawBeamBillboard(t.start.x, t.start.y, t.start.z, t.end.x, t.end.y, t.end.z, width, r, g, b, alpha)
        }

        // 4. Muzzle Blasts
        for (b in engine.vfx.blasts) {
            if (!b.active) continue
            buildBillboardMatrix(mRoot, b.pos.x, b.pos.y, b.pos.z, b.currentScale * 0.45f, b.currentScale * 0.45f, b.rot.z)
            if (b.isMythic) {
                drawUnlitQuad(mRoot, textures.muzzleFlashTex, 0.88f, 0.38f, 1.0f, b.alpha, additive = true)
            } else {
                drawUnlitQuad(mRoot, textures.muzzleFlashTex, 1.0f, 0.85f, 0.45f, b.alpha, additive = true)
            }
        }

        // Bot muzzle flash billboards
        for (bot in engine.botManager.bots) {
            if (!bot.alive || bot.flashTimer <= 0f || bot.holdingMelee) continue
            val bx = -0.08f
            val by = 1.29f - (if (bot.crouchTimer > 0f) 0.26f else 0f)
            val bz = 0.90f
            val wx = bot.position.x + bx * cos(bot.yaw) + bz * sin(bot.yaw)
            val wy = bot.position.y + by
            val wz = bot.position.z - bx * sin(bot.yaw) + bz * cos(bot.yaw)
            buildBillboardMatrix(mRoot, wx, wy, wz, 0.36f, 0.36f, elapsedClock * 17f)
            drawUnlitQuad(mRoot, textures.muzzleFlashTex, 1.0f, 0.8f, 0.35f, 0.9f, additive = true)
        }

        // 5. Sparks, Blood & Smoke Puffs
        for (p in engine.vfx.particles) {
            if (!p.active || p.kind == ParticleKind.CASING) continue
            when (p.kind) {
                ParticleKind.SMOKE -> {
                    buildBillboardMatrix(mRoot, p.pos.x, p.pos.y, p.pos.z, p.currentScale * 0.42f, p.currentScale * 0.42f, p.rot.z)
                    drawUnlitQuad(mRoot, textures.smokePuffTex, 0.82f, 0.86f, 0.92f, p.alpha, additive = false)
                }
                ParticleKind.BLOOD -> {
                    buildBillboardMatrix(mRoot, p.pos.x, p.pos.y, p.pos.z, p.currentScale * 0.06f, p.currentScale * 0.06f, p.rot.z)
                    drawUnlitQuad(mRoot, textures.whiteTex, 0.85f, 0.08f, 0.1f, p.alpha, additive = false)
                }
                ParticleKind.SPARK -> {
                    buildBillboardMatrix(mRoot, p.pos.x, p.pos.y, p.pos.z, p.currentScale * 0.055f, p.currentScale * 0.055f, p.rot.z)
                    if (p.isMythic) {
                        drawUnlitQuad(mRoot, textures.muzzleFlashTex, 0.42f, 0.92f, 1.0f, p.alpha, additive = true)
                    } else {
                        drawUnlitQuad(mRoot, textures.muzzleFlashTex, 1.0f, 0.78f, 0.28f, p.alpha, additive = true)
                    }
                }
                ParticleKind.CASING -> Unit
            }
        }

        // 6. AK-47 Radiance Mythic Diamond Shards (Glowing Translucent Octahedrons)
        for (s in engine.vfx.diamondShards) {
            if (!s.active) continue
            Matrix.setIdentityM(mRoot, 0)
            Matrix.translateM(mRoot, 0, s.pos.x, s.pos.y, s.pos.z)
            applyEulerXYZ(mRoot, s.rot.x, s.rot.y, s.rot.z)
            val sx = if (s.isSpike) s.currentScale * 0.07f else s.currentScale * 0.11f
            val sy = if (s.isSpike) s.currentScale * 0.24f else s.currentScale * 0.14f
            Matrix.scaleM(mRoot, 0, sx, sy, sx)
            Matrix.multiplyMM(mvpMatrix, 0, viewProjMatrix, 0, mRoot, 0)
            GLES30.glUseProgram(unlitProgram)
            GLES30.glUniformMatrix4fv(uUnlitMvpLoc, 1, false, mvpMatrix, 0)
            bindTexture2D(textures.whiteTex)
            when (s.colorVariant) {
                0 -> GLES30.glUniform4f(uUnlitColorLoc, 0.13f, 0.83f, 0.93f, s.alpha)
                1 -> GLES30.glUniform4f(uUnlitColorLoc, 0.66f, 0.33f, 0.97f, s.alpha)
                else -> GLES30.glUniform4f(uUnlitColorLoc, 0.96f, 0.45f, 0.71f, s.alpha)
            }
            GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE)
            drawVbo(primitives.octahedron)
        }
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)

        // 7. Bot Health & Name Billboards
        for (bot in engine.botManager.bots) {
            if (!bot.alive || !bot.badgeVisible) continue
            val badge = botBadges.getOrPut(bot.id) { CachedBadge() }
            if (badge.revision != bot.badgeRevision || badge.texId == 0) {
                val bmp = textures.createBotBadgeBitmap(bot.name, (bot.health / bot.maxHealth) * 100f, bot.team)
                badge.texId = textures.updateDynamicTexture(badge.texId, bmp)
                badge.revision = bot.badgeRevision
            }
            val dropY = if (bot.slideTimer > 0f) 0.42f else bot.crouchAmount * 0.25f
            buildBillboardMatrix(mRoot, bot.position.x, bot.position.y + 2.02f - dropY, bot.position.z, 0.95f, 0.24f, 0f)
            drawUnlitQuad(mRoot, badge.texId, 1f, 1f, 1f, 1f, additive = false)
        }

        // 8. Crate & Loot Labels (within reasonable distance)
        for (c in engine.supplyDrops.crates) {
            if (c.state != SupplyDropState.LANDED) continue
            if (c.position.distanceTo(engine.cameraPos) > 36f) continue
            val texId = getOrCreateLabelTex("crate_${c.labelText}", c.labelText, 0xFFF5B82E.toInt())
            buildBillboardMatrix(mRoot, c.position.x, c.position.y + c.labelY, c.position.z, 1.65f, 0.31f, 0f)
            drawUnlitQuad(mRoot, texId, 1f, 1f, 1f, 0.96f, additive = false)
        }
        for (item in engine.supplyDrops.lootItems) {
            if (item.hopTimer < 0.35f) continue
            if (item.renderPos.distanceTo(engine.cameraPos) > 16f) continue
            val texId = getOrCreateLabelTex("loot_${item.labelFa}_${item.borderColorArgb}", item.labelFa, item.borderColorArgb)
            buildBillboardMatrix(mRoot, item.renderPos.x, item.renderPos.y + item.hoverOffsetY + 0.54f, item.renderPos.z, 1.38f, 0.26f, 0f)
            drawUnlitQuad(mRoot, texId, 1f, 1f, 1f, 0.94f, additive = false)
        }
    }

    private fun getOrCreateLabelTex(key: String, text: String, borderArgb: Int): Int {
        val existing = labelTextures[key]
        if (existing != null) return existing
        val tex = textures.uploadBitmap(textures.createLabelPillBitmap(text, borderArgb), repeat = false)
        labelTextures[key] = tex
        return tex
    }

    // ==================== WEAPON PARTS RENDERER ====================

    private fun drawModelParts(
        parentMatrix: FloatArray,
        parts: List<com.example.render.ModelPart>,
        skinId: SkinId,
        mount: com.example.engine.WeaponMountSpec?,
        magX: Float,
        magY: Float,
        magZ: Float,
        chargingZ: Float,
        magVisible: Boolean
    ) {
        val skinTex = textures.getSkinTex(skinId)
        for (p in parts) {
            if (p.group == PartAttachGroup.MAG && !magVisible) continue

            var offX = p.px
            var offY = p.py
            var offZ = p.pz
            if (p.group == PartAttachGroup.MAG && mount != null) {
                offX += magX
                offY += magY
                offZ += magZ
            } else if (p.group == PartAttachGroup.CHARGING && mount != null) {
                offZ += chargingZ
            }

            Matrix.setIdentityM(mPartLocal, 0)
            Matrix.translateM(mPartLocal, 0, offX, offY, offZ)
            applyEulerXYZ(mPartLocal, p.rx, p.ry, p.rz)
            Matrix.scaleM(mPartLocal, 0, p.sx, p.sy, p.sz)
            Matrix.multiplyMM(mPart, 0, parentMatrix, 0, mPartLocal, 0)

            val (tex, tintHex, emissiveHex, alpha) = resolvePartAppearance(p.role, skinTex, skinId)
            if (p.additive || p.role == PartMaterialRole.RETICLE) {
                Matrix.multiplyMM(mvpMatrix, 0, viewProjMatrix, 0, mPart, 0)
                GLES30.glUseProgram(unlitProgram)
                GLES30.glUniformMatrix4fv(uUnlitMvpLoc, 1, false, mvpMatrix, 0)
                bindTexture2D(textures.whiteTex)
                GLES30.glUniform4f(uUnlitColorLoc, redF(tintHex), greenF(tintHex), blueF(tintHex), alpha)
                GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE)
                drawVbo(primitives.get(p.shape))
                GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
                // Re-bind lit shader for subsequent parts
                GLES30.glUseProgram(litProgram)
            } else {
                setLitModelAndNormal(mPart)
                GLES30.glUniform4f(uLitTintLoc, redF(tintHex), greenF(tintHex), blueF(tintHex), alpha)
                GLES30.glUniform3f(uLitEmissiveLoc, redF(emissiveHex), greenF(emissiveHex), blueF(emissiveHex))
                bindTexture2D(tex)
                drawVbo(primitives.get(p.shape))
            }
        }
    }

    private data class PartVisual(val tex: Int, val tintHex: Int, val emissiveHex: Int, val alpha: Float)

    private fun resolvePartAppearance(role: PartMaterialRole, skinTex: Int, skinId: SkinId): PartVisual {
        return when (role) {
            PartMaterialRole.SKIN -> {
                val emissive = if (skinId == SkinId.CYBER_NEON) 0x083344 else 0x000000
                PartVisual(skinTex, 0xFFFFFF, emissive, 1f)
            }
            PartMaterialRole.DARK_STEEL -> PartVisual(textures.gunMetalTex, 0x3A414A, 0, 1f)
            PartMaterialRole.BRUSHED_STEEL -> PartVisual(textures.gunMetalTex, 0x8F98A3, 0, 1f)
            PartMaterialRole.POLYMER -> PartVisual(textures.polymerTex, 0x4A515C, 0, 1f)
            PartMaterialRole.WALNUT -> PartVisual(textures.woodOakTex, 0x9E6B42, 0, 1f)
            PartMaterialRole.BRASS -> PartVisual(textures.gunMetalTex, 0xD4AF37, 0x3B2B08, 1f)
            PartMaterialRole.TITANIUM -> PartVisual(textures.gunMetalTex, 0x424B5C, 0, 1f)
            PartMaterialRole.OBSIDIAN -> PartVisual(textures.polymerTex, 0x1A1B24, 0, 1f)
            PartMaterialRole.VIOLET_PLASMA -> PartVisual(textures.whiteTex, 0x9D4EDD, 0x7E22CE, 1f)
            PartMaterialRole.CYAN_ENERGY -> PartVisual(textures.whiteTex, 0x38BDF8, 0x00E5FF, 1f)
            PartMaterialRole.MAGMA_TIP -> PartVisual(textures.whiteTex, 0xFF6B35, 0xFF4500, 1f)
            PartMaterialRole.CRYSTAL_MAG -> PartVisual(textures.whiteTex, 0xC084FC, 0x7E22CE, 0.88f)
            PartMaterialRole.CRYSTAL_CORE -> PartVisual(textures.whiteTex, 0x67E8F9, 0x06B6D4, 1f)
            PartMaterialRole.RETICLE -> PartVisual(textures.whiteTex, 0x22FF66, 0x22FF66, 1f)
            PartMaterialRole.OPTIC_GLASS -> PartVisual(textures.whiteTex, 0x1E3A5F, 0x0C4A6E, 0.85f)
            PartMaterialRole.SHELL_RED -> PartVisual(textures.polymerTex, 0xB91C1C, 0, 1f)
            PartMaterialRole.AMBER_MAG -> PartVisual(textures.polymerTex, 0xB45309, 0x451A03, 0.9f)
            PartMaterialRole.MEDKIT_WHITE -> PartVisual(textures.whiteTex, 0xF1F5F9, 0, 1f)
            PartMaterialRole.MEDKIT_RED -> PartVisual(textures.whiteTex, 0xDC2626, 0x7F1D1D, 1f)
            PartMaterialRole.MEDKIT_BIO -> PartVisual(textures.whiteTex, 0x22C55E, 0x15803D, 1f)
        }
    }

    // ==================== SHADER & PRIMITIVE DRAW HELPERS ====================

    private fun beginLitPass(
        mapCfg: com.example.model.MapConfig,
        sdx: Float,
        sdy: Float,
        sdz: Float,
        worldAo: Float
    ) {
        GLES30.glUseProgram(litProgram)
        GLES30.glUniform3f(uLitFogColorLoc, redF(mapCfg.fogColor), greenF(mapCfg.fogColor), blueF(mapCfg.fogColor))
        GLES30.glUniform1f(uLitFogDensityLoc, mapCfg.fogDensity)
        GLES30.glUniform3f(uLitCamPosLoc, engine.cameraPos.x, engine.cameraPos.y, engine.cameraPos.z)
        GLES30.glUniform3f(uLitSunDirLoc, sdx, sdy, sdz)
        GLES30.glUniform3f(
            uLitSunColorLoc,
            redF(mapCfg.sunColor) * (mapCfg.sunIntensity * 0.48f),
            greenF(mapCfg.sunColor) * (mapCfg.sunIntensity * 0.48f),
            blueF(mapCfg.sunColor) * (mapCfg.sunIntensity * 0.48f)
        )
        GLES30.glUniform3f(uLitAmbientSkyLoc, redF(mapCfg.ambientSky) * 0.65f, greenF(mapCfg.ambientSky) * 0.65f, blueF(mapCfg.ambientSky) * 0.65f)
        GLES30.glUniform3f(uLitAmbientGroundLoc, redF(mapCfg.ambientGround) * 0.55f, greenF(mapCfg.ambientGround) * 0.55f, blueF(mapCfg.ambientGround) * 0.55f)
        val mInt = engine.muzzleLightIntensity
        GLES30.glUniform3f(uLitMuzzlePosLoc, engine.muzzleLightPos.x, engine.muzzleLightPos.y, engine.muzzleLightPos.z)
        if (engine.muzzleLightMythic) {
            GLES30.glUniform3f(uLitMuzzleColorLoc, 0.72f * mInt * 2.2f, 0.34f * mInt * 2.2f, 1.0f * mInt * 2.2f)
        } else {
            GLES30.glUniform3f(uLitMuzzleColorLoc, 1.0f * mInt * 2.0f, 0.68f * mInt * 2.0f, 0.28f * mInt * 2.0f)
        }
        GLES30.glUniform1f(uLitWorldAoLoc, worldAo)
    }

    private fun drawLitShape(
        parentMatrix: FloatArray,
        shape: PrimitiveShape,
        texId: Int,
        tintHex: Int,
        emissiveHex: Int,
        px: Float, py: Float, pz: Float,
        rx: Float, ry: Float, rz: Float,
        sx: Float, sy: Float, sz: Float
    ) {
        Matrix.setIdentityM(mPartLocal, 0)
        Matrix.translateM(mPartLocal, 0, px, py, pz)
        applyEulerXYZ(mPartLocal, rx, ry, rz)
        Matrix.scaleM(mPartLocal, 0, sx, sy, sz)
        Matrix.multiplyMM(mPart, 0, parentMatrix, 0, mPartLocal, 0)

        setLitModelAndNormal(mPart)
        GLES30.glUniform4f(uLitTintLoc, redF(tintHex), greenF(tintHex), blueF(tintHex), 1f)
        GLES30.glUniform3f(uLitEmissiveLoc, redF(emissiveHex), greenF(emissiveHex), blueF(emissiveHex))
        bindTexture2D(texId)
        drawVbo(primitives.get(shape))
    }

    private fun setLitModelAndNormal(modelMatrix: FloatArray) {
        Matrix.multiplyMM(mvpMatrix, 0, viewProjMatrix, 0, modelMatrix, 0)
        GLES30.glUniformMatrix4fv(uLitMvpLoc, 1, false, mvpMatrix, 0)
        GLES30.glUniformMatrix4fv(uLitModelLoc, 1, false, modelMatrix, 0)

        // Compute inverse-transpose 3x3 for accurate non-uniform scaled normals
        if (Matrix.invertM(invTempMatrix, 0, modelMatrix, 0)) {
            // NormalMat3 = transpose(upper3x3(invTempMatrix))
            normalMat3[0] = invTempMatrix[0]; normalMat3[1] = invTempMatrix[4]; normalMat3[2] = invTempMatrix[8]
            normalMat3[3] = invTempMatrix[1]; normalMat3[4] = invTempMatrix[5]; normalMat3[5] = invTempMatrix[9]
            normalMat3[6] = invTempMatrix[2]; normalMat3[7] = invTempMatrix[6]; normalMat3[8] = invTempMatrix[10]
        } else {
            normalMat3[0] = 1f; normalMat3[1] = 0f; normalMat3[2] = 0f
            normalMat3[3] = 0f; normalMat3[4] = 1f; normalMat3[5] = 0f
            normalMat3[6] = 0f; normalMat3[7] = 0f; normalMat3[8] = 1f
        }
        GLES30.glUniformMatrix3fv(uLitNormalMatLoc, 1, false, normalMat3, 0)
    }

    private fun drawUnlitQuad(
        modelMatrix: FloatArray,
        texId: Int,
        r: Float, g: Float, b: Float, a: Float,
        additive: Boolean
    ) {
        Matrix.multiplyMM(mvpMatrix, 0, viewProjMatrix, 0, modelMatrix, 0)
        GLES30.glUseProgram(unlitProgram)
        GLES30.glUniformMatrix4fv(uUnlitMvpLoc, 1, false, mvpMatrix, 0)
        GLES30.glUniform4f(uUnlitColorLoc, r, g, b, a)
        bindTexture2D(texId)
        GLES30.glDisable(GLES30.GL_CULL_FACE)
        if (additive) {
            GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE)
        } else {
            GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        }
        drawVbo(primitives.quad)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
    }

    private fun buildBillboardMatrix(
        out: FloatArray,
        x: Float, y: Float, z: Float,
        w: Float, h: Float,
        rollRad: Float
    ) {
        Matrix.setIdentityM(out, 0)
        Matrix.translateM(out, 0, x, y, z)
        // Orient quad (+Z) directly toward camera using camera world basis
        out[0] = tmpCamRight[0]; out[1] = tmpCamRight[1]; out[2] = tmpCamRight[2]
        out[4] = tmpCamUp[0]; out[5] = tmpCamUp[1]; out[6] = tmpCamUp[2]
        out[8] = -tmpCamFwd[0]; out[9] = -tmpCamFwd[1]; out[10] = -tmpCamFwd[2]
        if (rollRad != 0f) {
            Matrix.rotateM(out, 0, radToDeg(rollRad), 0f, 0f, 1f)
        }
        Matrix.scaleM(out, 0, w, h, 1f)
    }

    private fun drawBeamBillboard(
        sx: Float, sy: Float, sz: Float,
        ex: Float, ey: Float, ez: Float,
        width: Float,
        r: Float, g: Float, b: Float, a: Float
    ) {
        val mx = (sx + ex) * 0.5f
        val my = (sy + ey) * 0.5f
        val mz = (sz + ez) * 0.5f
        val dx = ex - sx
        val dy = ey - sy
        val dz = ez - sz
        val len = kotlin.math.sqrt(dx * dx + dy * dy + dz * dz)
        if (len < 0.05f) return
        val ux = dx / len; val uy = dy / len; val uz = dz / len

        val toCamX = engine.cameraPos.x - mx
        val toCamY = engine.cameraPos.y - my
        val toCamZ = engine.cameraPos.z - mz
        // Side = normalize(cross(beamDir, toCam))
        var sideX = uy * toCamZ - uz * toCamY
        var sideY = uz * toCamX - ux * toCamZ
        var sideZ = ux * toCamY - uy * toCamX
        val sideLen = kotlin.math.sqrt(sideX * sideX + sideY * sideY + sideZ * sideZ)
        if (sideLen < 1e-4f) {
            sideX = 1f; sideY = 0f; sideZ = 0f
        } else {
            sideX /= sideLen; sideY /= sideLen; sideZ /= sideLen
        }
        // Normal = cross(side, beamDir)
        val normX = sideY * uz - sideZ * uy
        val normY = sideZ * ux - sideX * uz
        val normZ = sideX * uy - sideY * ux

        Matrix.setIdentityM(mRoot, 0)
        mRoot[0] = sideX * width; mRoot[1] = sideY * width; mRoot[2] = sideZ * width
        mRoot[4] = ux * len; mRoot[5] = uy * len; mRoot[6] = uz * len
        mRoot[8] = normX; mRoot[9] = normY; mRoot[10] = normZ
        mRoot[12] = mx; mRoot[13] = my; mRoot[14] = mz

        drawUnlitQuad(mRoot, textures.whiteTex, r, g, b, a, additive = true)
    }

    private fun drawSkyDome(
        mapCfg: com.example.model.MapConfig,
        fovDeg: Float,
        sdx: Float,
        sdy: Float,
        sdz: Float,
        quality: GraphicsQuality
    ) {
        GLES30.glDisable(GLES30.GL_DEPTH_TEST)
        GLES30.glDepthMask(false)
        GLES30.glDisable(GLES30.GL_CULL_FACE)

        GLES30.glUseProgram(skyProgram)
        GLES30.glUniform3f(uSkyTopLoc, redF(mapCfg.skyTop), greenF(mapCfg.skyTop), blueF(mapCfg.skyTop))
        GLES30.glUniform3f(uSkyBottomLoc, redF(mapCfg.skyBottom), greenF(mapCfg.skyBottom), blueF(mapCfg.skyBottom))
        GLES30.glUniform3f(uSkyFogColorLoc, redF(mapCfg.fogColor), greenF(mapCfg.fogColor), blueF(mapCfg.fogColor))
        GLES30.glUniform3f(uSkySunDirLoc, sdx, sdy, sdz)
        GLES30.glUniform3f(uSkyCamFwdLoc, tmpCamFwd[0], tmpCamFwd[1], tmpCamFwd[2])
        GLES30.glUniform3f(uSkyCamRightLoc, tmpCamRight[0], tmpCamRight[1], tmpCamRight[2])
        GLES30.glUniform3f(uSkyCamUpLoc, tmpCamUp[0], tmpCamUp[1], tmpCamUp[2])
        GLES30.glUniform1f(uSkyTanHalfFovLoc, tan(Math.toRadians((fovDeg * 0.5f).toDouble())).toFloat())
        GLES30.glUniform1f(uSkyAspectLoc, aspect)
        GLES30.glUniform1f(uSkyTimeLoc, elapsedClock)
        val octaves = when (quality) {
            GraphicsQuality.LOW -> 0
            GraphicsQuality.MEDIUM -> 2
            GraphicsQuality.HIGH, GraphicsQuality.ULTRA -> 4
        }
        GLES30.glUniform1i(uSkyCloudOctavesLoc, octaves)

        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, skyQuadVbo)
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 2, GLES30.GL_FLOAT, false, 8, 0)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, 6)
        GLES30.glDisableVertexAttribArray(0)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)

        GLES30.glEnable(GLES30.GL_CULL_FACE)
        GLES30.glDepthMask(true)
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
    }

    private fun drawVbo(vbo: MeshVbo) {
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo.vboId)
        val stride = 8 * 4
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, 0)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, stride, 3 * 4)
        GLES30.glEnableVertexAttribArray(2)
        GLES30.glVertexAttribPointer(2, 2, GLES30.GL_FLOAT, false, stride, 6 * 4)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, vbo.vertexCount)
        GLES30.glDisableVertexAttribArray(0)
        GLES30.glDisableVertexAttribArray(1)
        GLES30.glDisableVertexAttribArray(2)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
    }

    private fun bindTexture2D(texId: Int) {
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texId)
    }

    // ==================== BATCHED MAP VBO BUILDER ====================

    private fun rebuildMapBatches() {
        for (b in mapBatches) b.vbo.release()
        mapBatches.clear()

        val map = engine.currentMap ?: return
        val groupedBoxes = HashMap<MatTag, MutableList<VisualBox>>()
        val groupedCyls = HashMap<MatTag, MutableList<VisualCylinder>>()

        for (box in map.boxes) {
            groupedBoxes.getOrPut(box.mat) { ArrayList() }.add(box)
        }
        for (cyl in map.cylinders) {
            groupedCyls.getOrPut(cyl.mat) { ArrayList() }.add(cyl)
        }

        val allTags = (groupedBoxes.keys + groupedCyls.keys).toSet()
        val unitCube = PrimitiveLibrary.buildUnitCube()
        val unitCyl = PrimitiveLibrary.buildUnitCylinder(14)
        val m = FloatArray(16)
        val p = FloatArray(4)
        val res = FloatArray(4)

        for (tag in allTags) {
            val boxes = groupedBoxes[tag].orEmpty()
            val cyls = groupedCyls[tag].orEmpty()
            val totalFloats = (boxes.size * 36 + cyls.size * (14 * 12)) * 8
            if (totalFloats == 0) continue

            val data = FloatArray(totalFloats)
            var outIdx = 0
            val uvFreq = mapUvFrequency(tag)

            for (b in boxes) {
                Matrix.setIdentityM(m, 0)
                Matrix.translateM(m, 0, b.cx, b.cy, b.cz)
                applyEulerXYZ(m, b.rotX, b.rotY, b.rotZ)

                for (v in 0 until 36) {
                    val base = v * 8
                    // Local scaled corner
                    p[0] = unitCube[base] * b.w
                    p[1] = unitCube[base + 1] * b.h
                    p[2] = unitCube[base + 2] * b.d
                    p[3] = 1f
                    Matrix.multiplyMV(res, 0, m, 0, p, 0)
                    data[outIdx++] = res[0]; data[outIdx++] = res[1]; data[outIdx++] = res[2]

                    // Rotate normal (pure rotation without scale)
                    val nx = unitCube[base + 3]; val ny = unitCube[base + 4]; val nz = unitCube[base + 5]
                    p[0] = nx; p[1] = ny; p[2] = nz; p[3] = 0f
                    Matrix.multiplyMV(res, 0, m, 0, p, 0)
                    data[outIdx++] = res[0]; data[outIdx++] = res[1]; data[outIdx++] = res[2]

                    // World-metric UVs per face for crisp tiling
                    val rawU = unitCube[base + 6]
                    val rawV = unitCube[base + 7]
                    val (uScale, vScale) = when {
                        uvFreq <= 0f -> 1f to 1f
                        kotlin.math.abs(ny) > 0.5f -> (b.w * uvFreq) to (b.d * uvFreq)
                        kotlin.math.abs(nx) > 0.5f -> (b.d * uvFreq) to (b.h * uvFreq)
                        else -> (b.w * uvFreq) to (b.h * uvFreq)
                    }
                    data[outIdx++] = rawU * uScale
                    data[outIdx++] = rawV * vScale
                }
            }

            for (c in cyls) {
                Matrix.setIdentityM(m, 0)
                Matrix.translateM(m, 0, c.cx, c.cy, c.cz)
                applyEulerXYZ(m, c.rotX, c.rotY, c.rotZ)

                val cylVerts = unitCyl.size / 8
                val diam = c.radius * 2f
                for (v in 0 until cylVerts) {
                    val base = v * 8
                    p[0] = unitCyl[base] * diam
                    p[1] = unitCyl[base + 1] * c.height
                    p[2] = unitCyl[base + 2] * diam
                    p[3] = 1f
                    Matrix.multiplyMV(res, 0, m, 0, p, 0)
                    data[outIdx++] = res[0]; data[outIdx++] = res[1]; data[outIdx++] = res[2]

                    p[0] = unitCyl[base + 3]; p[1] = unitCyl[base + 4]; p[2] = unitCyl[base + 5]; p[3] = 0f
                    Matrix.multiplyMV(res, 0, m, 0, p, 0)
                    data[outIdx++] = res[0]; data[outIdx++] = res[1]; data[outIdx++] = res[2]

                    data[outIdx++] = unitCyl[base + 6]
                    data[outIdx++] = unitCyl[base + 7]
                }
            }

            val isTrans = tag == MatTag.WINDOW || tag == MatTag.WATER
            mapBatches.add(MapBatch(tag, MeshVbo(data), isTrans))
        }
    }

    private fun mapUvFrequency(tag: MatTag): Float = when (tag) {
        MatTag.WINDOW,
        MatTag.TARGET_RED,
        MatTag.NUKETOWN_SIGN,
        MatTag.BARREL_RED,
        MatTag.BARREL_BLUE,
        MatTag.GLASS_DARK -> 0f
        MatTag.ASPHALT, MatTag.GRASS, MatTag.DOCK_CONCRETE, MatTag.TILE -> 0.38f
        MatTag.BRICK, MatTag.CONTAINER_RED, MatTag.CONTAINER_BLUE,
        MatTag.CONTAINER_YELLOW, MatTag.CONTAINER_GREEN -> 0.45f
        else -> 0.35f
    }

    private fun mapMatTint(tag: MatTag): FloatArray = when (tag) {
        MatTag.BLUE_STUCCO -> floatArrayOf(0.88f, 0.94f, 1.0f)
        MatTag.YELLOW_STUCCO -> floatArrayOf(1.0f, 0.95f, 0.85f)
        else -> floatArrayOf(1f, 1f, 1f)
    }

    // ==================== SHADER COMPILATION ====================

    private fun initSkyQuad() {
        val verts = floatArrayOf(
            -1f, -1f, 1f, -1f, 1f, 1f,
            -1f, -1f, 1f, 1f, -1f, 1f
        )
        val ids = IntArray(1)
        GLES30.glGenBuffers(1, ids, 0)
        skyQuadVbo = ids[0]
        val buf: FloatBuffer = ByteBuffer.allocateDirect(verts.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        buf.put(verts).position(0)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, skyQuadVbo)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, verts.size * 4, buf, GLES30.GL_STATIC_DRAW)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
    }

    private fun initShaders() {
        val skyVs = """#version 300 es
            layout(location = 0) in vec2 aPos;
            out vec2 vNdc;
            void main() {
                vNdc = aPos;
                gl_Position = vec4(aPos, 0.9999, 1.0);
            }
        """.trimIndent()

        val skyFs = """#version 300 es
            precision highp float;
            in vec2 vNdc;
            uniform vec3 uSkyTop;
            uniform vec3 uSkyBottom;
            uniform vec3 uFogColor;
            uniform vec3 uSunDir;
            uniform vec3 uCamFwd;
            uniform vec3 uCamRight;
            uniform vec3 uCamUp;
            uniform float uTanHalfFov;
            uniform float uAspect;
            uniform float uTime;
            uniform int uCloudOctaves;
            out vec4 fragColor;

            float hash(vec2 p) {
                return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453123);
            }

            float noise2d(vec2 p) {
                vec2 i = floor(p);
                vec2 f = fract(p);
                f = f * f * (3.0 - 2.0 * f);
                float a = hash(i);
                float b = hash(i + vec2(1.0, 0.0));
                float c = hash(i + vec2(0.0, 1.0));
                float d = hash(i + vec2(1.0, 1.0));
                return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
            }

            float fbm(vec2 p, int octs) {
                float v = 0.0;
                float amp = 0.5;
                for (int i = 0; i < 4; i++) {
                    if (i >= octs) break;
                    v += amp * noise2d(p);
                    p = p * 2.04 + vec2(1.7, 9.2);
                    amp *= 0.5;
                }
                return v;
            }

            void main() {
                vec3 rayDir = normalize(uCamFwd + vNdc.x * uAspect * uTanHalfFov * uCamRight + vNdc.y * uTanHalfFov * uCamUp);
                float h = clamp(rayDir.y, -0.25, 1.0);
                vec3 sky = mix(uSkyBottom, uSkyTop, pow(clamp(h * 1.15, 0.0, 1.0), 0.72));

                // Horizon atmospheric haze
                float horizon = exp(-abs(rayDir.y) * 7.5);
                sky = mix(sky, uFogColor, horizon * 0.55);

                // Sun disc & warm glow
                float sunDot = max(dot(rayDir, normalize(uSunDir)), 0.0);
                sky += vec3(1.0, 0.88, 0.68) * pow(sunDot, 12.0) * 0.25;
                sky += vec3(1.0, 0.96, 0.85) * smoothstep(0.996, 0.9994, sunDot) * 1.1;

                // Drifting volumetric cloud layer above horizon
                if (uCloudOctaves > 0 && rayDir.y > 0.025) {
                    vec2 cloudUv = rayDir.xz / (rayDir.y + 0.14) * 1.35 + vec2(uTime * 0.018, uTime * 0.008);
                    float c = fbm(cloudUv, uCloudOctaves);
                    float density = smoothstep(0.47, 0.78, c) * smoothstep(0.025, 0.22, rayDir.y);
                    vec3 cloudLight = mix(vec3(0.86, 0.91, 0.97), vec3(1.0, 0.95, 0.86), pow(sunDot, 3.0) * 0.7);
                    sky = mix(sky, cloudLight, density * 0.62);
                }

                fragColor = vec4(sky, 1.0);
            }
        """.trimIndent()

        val litVs = """#version 300 es
            layout(location = 0) in vec3 aPos;
            layout(location = 1) in vec3 aNormal;
            layout(location = 2) in vec2 aUv;
            uniform mat4 uMVP;
            uniform mat4 uModel;
            uniform mat3 uNormalMat;
            out vec3 vWorldPos;
            out vec3 vWorldNormal;
            out vec2 vUv;
            void main() {
                vec4 wp = uModel * vec4(aPos, 1.0);
                vWorldPos = wp.xyz;
                vWorldNormal = normalize(uNormalMat * aNormal);
                vUv = aUv;
                gl_Position = uMVP * vec4(aPos, 1.0);
            }
        """.trimIndent()

        val litFs = """#version 300 es
            precision highp float;
            in vec3 vWorldPos;
            in vec3 vWorldNormal;
            in vec2 vUv;
            uniform sampler2D uTex;
            uniform vec4 uTint;
            uniform vec3 uEmissive;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform vec3 uCamPos;
            uniform vec3 uSunDir;
            uniform vec3 uSunColor;
            uniform vec3 uAmbientSky;
            uniform vec3 uAmbientGround;
            uniform vec3 uMuzzlePos;
            uniform vec3 uMuzzleColor;
            uniform float uWorldAo;
            out vec4 fragColor;

            void main() {
                vec4 texel = texture(uTex, vUv);
                float alpha = texel.a * uTint.a;
                if (alpha < 0.04) discard;
                vec3 albedo = texel.rgb * uTint.rgb;
                float luma = dot(texel.rgb, vec3(0.299, 0.587, 0.114));

                // Screen-space micro-bump perturbation derived from texture detail
                vec3 n = normalize(vWorldNormal);
                vec3 dPdx = dFdx(vWorldPos);
                vec3 dPdy = dFdy(vWorldPos);
                float dLdx = dFdx(luma);
                float dLdy = dFdy(luma);
                vec3 surfGrad = dPdx * dLdx + dPdy * dLdy;
                float gradLen = length(surfGrad);
                if (gradLen > 0.0001) {
                    vec3 bump = normalize(n - clamp(surfGrad * 2.4, vec3(-0.35), vec3(0.35)));
                    n = normalize(mix(n, bump, 0.45));
                }

                // Hemispheric sky/ground ambient + subtle contact AO near floor
                vec3 hemi = mix(uAmbientGround, uAmbientSky, n.y * 0.5 + 0.5);
                float groundAo = mix(1.0, 0.80 + 0.20 * smoothstep(0.0, 0.55, vWorldPos.y), uWorldAo);

                vec3 sunDir = normalize(uSunDir);
                float ndl = max(dot(n, sunDir), 0.0);
                // Wrap diffuse slightly so shaded sides retain architectural depth
                float wrapNdl = max(dot(n, sunDir) * 0.78 + 0.22, 0.0);

                vec3 viewDir = normalize(uCamPos - vWorldPos);
                vec3 halfDir = normalize(sunDir + viewDir);
                float shininess = mix(18.0, 48.0, luma);
                float specStrength = mix(0.10, 0.34, luma);
                float spec = pow(max(dot(n, halfDir), 0.0), shininess) * specStrength;

                // Grazing Fresnel rim sheen
                float fresnel = pow(1.0 - max(dot(n, viewDir), 0.0), 3.5) * 0.16;

                // Dynamic Muzzle-Flash Point Light
                vec3 toMuzzle = uMuzzlePos - vWorldPos;
                float mDist = length(toMuzzle);
                float mAtten = 1.0 / (1.0 + 0.22 * mDist * mDist);
                float mNdl = max(dot(n, toMuzzle / max(mDist, 0.001)), 0.0);
                vec3 muzzleLight = uMuzzleColor * (mAtten * (0.35 + 0.65 * mNdl));

                vec3 color = albedo * (hemi * groundAo + uSunColor * (ndl * 0.85 + wrapNdl * 0.15) + muzzleLight)
                           + uSunColor * spec
                           + uAmbientSky * fresnel
                           + uEmissive;

                // Subtle Filmic contrast curve
                color = color / (color + vec3(0.14)) * 1.12;

                float dist = length(uCamPos - vWorldPos);
                float fogFactor = 1.0 - exp(-pow(dist * uFogDensity, 2.0));
                color = mix(color, uFogColor, clamp(fogFactor, 0.0, 0.92));

                fragColor = vec4(color, alpha);
            }
        """.trimIndent()

        val unlitVs = """#version 300 es
            layout(location = 0) in vec3 aPos;
            layout(location = 2) in vec2 aUv;
            uniform mat4 uMVP;
            out vec2 vUv;
            void main() {
                vUv = aUv;
                gl_Position = uMVP * vec4(aPos, 1.0);
            }
        """.trimIndent()

        val unlitFs = """#version 300 es
            precision mediump float;
            in vec2 vUv;
            uniform sampler2D uTex;
            uniform vec4 uColor;
            out vec4 fragColor;
            void main() {
                vec4 texel = texture(uTex, vUv) * uColor;
                if (texel.a < 0.02) discard;
                fragColor = texel;
            }
        """.trimIndent()

        skyProgram = linkProgram(skyVs, skyFs)
        litProgram = linkProgram(litVs, litFs)
        unlitProgram = linkProgram(unlitVs, unlitFs)

        uSkyTopLoc = GLES30.glGetUniformLocation(skyProgram, "uSkyTop")
        uSkyBottomLoc = GLES30.glGetUniformLocation(skyProgram, "uSkyBottom")
        uSkyFogColorLoc = GLES30.glGetUniformLocation(skyProgram, "uFogColor")
        uSkySunDirLoc = GLES30.glGetUniformLocation(skyProgram, "uSunDir")
        uSkyCamFwdLoc = GLES30.glGetUniformLocation(skyProgram, "uCamFwd")
        uSkyCamRightLoc = GLES30.glGetUniformLocation(skyProgram, "uCamRight")
        uSkyCamUpLoc = GLES30.glGetUniformLocation(skyProgram, "uCamUp")
        uSkyTanHalfFovLoc = GLES30.glGetUniformLocation(skyProgram, "uTanHalfFov")
        uSkyAspectLoc = GLES30.glGetUniformLocation(skyProgram, "uAspect")
        uSkyTimeLoc = GLES30.glGetUniformLocation(skyProgram, "uTime")
        uSkyCloudOctavesLoc = GLES30.glGetUniformLocation(skyProgram, "uCloudOctaves")

        uLitMvpLoc = GLES30.glGetUniformLocation(litProgram, "uMVP")
        uLitModelLoc = GLES30.glGetUniformLocation(litProgram, "uModel")
        uLitNormalMatLoc = GLES30.glGetUniformLocation(litProgram, "uNormalMat")
        uLitTexLoc = GLES30.glGetUniformLocation(litProgram, "uTex")
        uLitTintLoc = GLES30.glGetUniformLocation(litProgram, "uTint")
        uLitEmissiveLoc = GLES30.glGetUniformLocation(litProgram, "uEmissive")
        uLitFogColorLoc = GLES30.glGetUniformLocation(litProgram, "uFogColor")
        uLitFogDensityLoc = GLES30.glGetUniformLocation(litProgram, "uFogDensity")
        uLitCamPosLoc = GLES30.glGetUniformLocation(litProgram, "uCamPos")
        uLitSunDirLoc = GLES30.glGetUniformLocation(litProgram, "uSunDir")
        uLitSunColorLoc = GLES30.glGetUniformLocation(litProgram, "uSunColor")
        uLitAmbientSkyLoc = GLES30.glGetUniformLocation(litProgram, "uAmbientSky")
        uLitAmbientGroundLoc = GLES30.glGetUniformLocation(litProgram, "uAmbientGround")
        uLitMuzzlePosLoc = GLES30.glGetUniformLocation(litProgram, "uMuzzlePos")
        uLitMuzzleColorLoc = GLES30.glGetUniformLocation(litProgram, "uMuzzleColor")
        uLitWorldAoLoc = GLES30.glGetUniformLocation(litProgram, "uWorldAo")
        GLES30.glUseProgram(litProgram)
        GLES30.glUniform1i(uLitTexLoc, 0)

        uUnlitMvpLoc = GLES30.glGetUniformLocation(unlitProgram, "uMVP")
        uUnlitTexLoc = GLES30.glGetUniformLocation(unlitProgram, "uTex")
        uUnlitColorLoc = GLES30.glGetUniformLocation(unlitProgram, "uColor")
        GLES30.glUseProgram(unlitProgram)
        GLES30.glUniform1i(uUnlitTexLoc, 0)
    }

    private fun linkProgram(vsSrc: String, fsSrc: String): Int {
        val vs = compileShader(GLES30.GL_VERTEX_SHADER, vsSrc)
        val fs = compileShader(GLES30.GL_FRAGMENT_SHADER, fsSrc)
        val prog = GLES30.glCreateProgram()
        GLES30.glAttachShader(prog, vs)
        GLES30.glAttachShader(prog, fs)
        GLES30.glLinkProgram(prog)
        GLES30.glDeleteShader(vs)
        GLES30.glDeleteShader(fs)
        return prog
    }

    private fun compileShader(type: Int, src: String): Int {
        val s = GLES30.glCreateShader(type)
        GLES30.glShaderSource(s, src)
        GLES30.glCompileShader(s)
        return s
    }

    private fun applyEulerXYZ(m: FloatArray, rx: Float, ry: Float, rz: Float) {
        if (rx != 0f) Matrix.rotateM(m, 0, radToDeg(rx), 1f, 0f, 0f)
        if (ry != 0f) Matrix.rotateM(m, 0, radToDeg(ry), 0f, 1f, 0f)
        if (rz != 0f) Matrix.rotateM(m, 0, radToDeg(rz), 0f, 0f, 1f)
    }

    private val tempIdTrans = FloatArray(16)
    private fun identityTranslated(x: Float, y: Float, z: Float): FloatArray {
        Matrix.setIdentityM(tempIdTrans, 0)
        Matrix.translateM(tempIdTrans, 0, x, y, z)
        return tempIdTrans
    }

    private fun radToDeg(rad: Float): Float = (rad * (180.0 / PI)).toFloat()
    private fun redF(rgb: Int): Float = ((rgb shr 16) and 0xFF) / 255f
    private fun greenF(rgb: Int): Float = ((rgb shr 8) and 0xFF) / 255f
    private fun blueF(rgb: Int): Float = (rgb and 0xFF) / 255f

    fun release() {
        for (b in mapBatches) b.vbo.release()
        mapBatches.clear()
        if (skyQuadVbo != 0) GLES30.glDeleteBuffers(1, intArrayOf(skyQuadVbo), 0)
        if (skyProgram != 0) GLES30.glDeleteProgram(skyProgram)
        if (litProgram != 0) GLES30.glDeleteProgram(litProgram)
        if (unlitProgram != 0) GLES30.glDeleteProgram(unlitProgram)
        primitives.release()
        textures.release()
    }
}
