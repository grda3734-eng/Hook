package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.model.MeleeId
import com.example.model.WeaponId
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

class SoundEngine {
    companion object {
        private const val SAMPLE_RATE = 22050
        private const val CHUNK_SAMPLES = 512
    }

    private class ActiveVoice(
        val buffer: FloatArray,
        val gain: Float,
        var index: Int = 0
    )

    @Volatile
    private var muted = false

    @Volatile
    private var running = false

    private var mixerThread: Thread? = null
    private val activeVoices = CopyOnWriteArrayList<ActiveVoice>()
    private val soundCache = HashMap<String, FloatArray>()
    private val rng = Random(42)
    private var stepParity = 0

    init {
        prebakeCoreSounds()
    }

    fun isMuted(): Boolean = muted

    fun setMuted(muted: Boolean) {
        this.muted = muted
    }

    fun toggleMute(): Boolean {
        muted = !muted
        return muted
    }

    fun start() {
        if (running) return
        running = true
        mixerThread = Thread({
            val minBufBytes = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(max(minBufBytes, CHUNK_SAMPLES * 4))
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Throwable) {
                running = false
                return@Thread
            }

            try {
                track.play()
                val mixBuf = FloatArray(CHUNK_SAMPLES)
                val outPcm = ShortArray(CHUNK_SAMPLES)

                while (running) {
                    mixBuf.fill(0f)
                    if (!muted && activeVoices.isNotEmpty()) {
                        val toRemove = ArrayList<ActiveVoice>()
                        for (v in activeVoices) {
                            val rem = v.buffer.size - v.index
                            if (rem <= 0) {
                                toRemove.add(v)
                                continue
                            }
                            val count = min(CHUNK_SAMPLES, rem)
                            val g = v.gain
                            val src = v.buffer
                            var idx = v.index
                            for (i in 0 until count) {
                                mixBuf[i] += src[idx++] * g
                            }
                            v.index = idx
                            if (v.index >= v.buffer.size) {
                                toRemove.add(v)
                            }
                        }
                        if (toRemove.isNotEmpty()) {
                            activeVoices.removeAll(toRemove.toSet())
                        }
                    } else if (muted && activeVoices.isNotEmpty()) {
                        activeVoices.clear()
                    }

                    for (i in 0 until CHUNK_SAMPLES) {
                        val s = (mixBuf[i] * 0.72f).coerceIn(-0.98f, 0.98f)
                        outPcm[i] = (s * 32767f).toInt().toShort()
                    }
                    track.write(outPcm, 0, CHUNK_SAMPLES)
                }
            } catch (_: Throwable) {
            } finally {
                try {
                    track.stop()
                    track.release()
                } catch (_: Throwable) {
                }
            }
        }, "StrikeZoneAudioMixer").apply {
            isDaemon = true
            priority = Thread.MAX_PRIORITY
            start()
        }
    }

    fun release() {
        running = false
        activeVoices.clear()
        mixerThread?.interrupt()
        mixerThread = null
    }

    private fun playBuffer(key: String, gain: Float) {
        if (muted) return
        if (!running) start()
        val buf = soundCache[key] ?: return
        if (activeVoices.size > 24) {
            activeVoices.removeAt(0)
        }
        activeVoices.add(ActiveVoice(buf, gain.coerceIn(0.02f, 1.0f)))
    }

    private fun prebakeCoreSounds() {
        for (w in WeaponId.entries) {
            soundCache["shot_${w.id}_1"] = synthShot(w, isLocal = true)
            soundCache["shot_${w.id}_0"] = synthShot(w, isLocal = false)
        }
        soundCache["reload"] = synthReload(1.75f)
        soundCache["equip"] = synthEquip()
        soundCache["empty"] = synthClick(1500f, 0.16f)
        soundCache["hm_0_0"] = synthHitmarker(headshot = false, killed = false)
        soundCache["hm_1_0"] = synthHitmarker(headshot = true, killed = false)
        soundCache["hm_0_1"] = synthHitmarker(headshot = false, killed = true)
        soundCache["hm_1_1"] = synthHitmarker(headshot = true, killed = true)
        soundCache["body_0"] = synthBodyImpact(false)
        soundCache["body_1"] = synthBodyImpact(true)
        for (m in MeleeId.entries) {
            soundCache["swing_${m.id}_0"] = synthMeleeSwing(m, false)
            soundCache["swing_${m.id}_1"] = synthMeleeSwing(m, true)
            soundCache["mhit_${m.id}_flesh"] = synthMeleeHit(m, "flesh")
            soundCache["mhit_${m.id}_head"] = synthMeleeHit(m, "head")
            soundCache["mhit_${m.id}_wall"] = synthMeleeHit(m, "wall")
        }
        soundCache["hurt"] = synthHurt()
        soundCache["step_0"] = synthFootstep(false, 0)
        soundCache["step_1"] = synthFootstep(true, 1)
        soundCache["land"] = synthLand()
        soundCache["slide"] = synthSlide()
        soundCache["jump"] = synthJump()
        soundCache["crystal"] = synthCrystalShatter()
        soundCache["death"] = synthDeathGroan()
        soundCache["ui"] = synthUiClick()
        soundCache["deploy"] = synthDeploy()
        soundCache["win"] = synthMatchEnd(true)
        soundCache["lose"] = synthMatchEnd(false)
        soundCache["airdrop"] = synthParachuteCue()
        soundCache["crate"] = synthCrateOpen()
        soundCache["loot"] = synthLootPickup()
        soundCache["medkit"] = synthMedkitHeal()
    }

    fun playShot(weapon: WeaponId, volumeScale: Float = 1.0f) {
        val localFlag = if (volumeScale > 0.5f) "1" else "0"
        playBuffer("shot_${weapon.id}_$localFlag", volumeScale)
    }

    fun playBotShot(weapon: WeaponId, distance: Float) {
        val atten = max(0.04f, 1f - distance / 58f)
        if (atten <= 0.04f) return
        playShot(weapon, atten * 0.48f)
    }

    fun playReload(durationSec: Float) {
        val key = "reload"
        if (!soundCache.containsKey(key)) soundCache[key] = synthReload(durationSec)
        playBuffer(key, 0.75f)
    }

    fun playWeaponEquip() = playBuffer("equip", 0.7f)
    fun playEmptyClick() = playBuffer("empty", 0.7f)
    fun playHitmarker(headshot: Boolean, killed: Boolean) =
        playBuffer("hm_${if (headshot) 1 else 0}_${if (killed) 1 else 0}", 0.85f)

    fun playBulletBodyImpact(headshot: Boolean) =
        playBuffer("body_${if (headshot) 1 else 0}", 0.85f)

    fun playMeleeSwing(meleeId: MeleeId, heavy: Boolean) =
        playBuffer("swing_${meleeId.id}_${if (heavy) 1 else 0}", 0.85f)

    fun playMeleeHit(meleeId: MeleeId, hitType: String) =
        playBuffer("mhit_${meleeId.id}_$hitType", 0.85f)

    fun playHurt() = playBuffer("hurt", 0.78f)

    fun playFootstep(sprinting: Boolean) {
        stepParity = 1 - stepParity
        playBuffer("step_${if (sprinting) 1 else 0}", if (sprinting) 0.52f else 0.35f)
    }

    fun playLandImpact() = playBuffer("land", 0.7f)
    fun playSlide() = playBuffer("slide", 0.65f)
    fun playJumpTakeoff() = playBuffer("jump", 0.65f)
    fun playCrystalShatter() = playBuffer("crystal", 0.88f)

    fun playDeathGroan(distance: Float = 0f) {
        val vol = if (distance <= 0f) 0.85f else max(0.06f, (1f - distance / 42f) * 0.72f)
        if (vol <= 0.06f) return
        playBuffer("death", vol)
    }

    fun playUiClick() = playBuffer("ui", 0.55f)
    fun playDeploy() = playBuffer("deploy", 0.75f)
    fun playMatchEnd(victory: Boolean) = playBuffer(if (victory) "win" else "lose", 0.75f)
    fun playParachuteDropCue() = playBuffer("airdrop", 0.7f)
    fun playCrateOpen() = playBuffer("crate", 0.8f)
    fun playLootPickup() = playBuffer("loot", 0.72f)
    fun playMedkitHeal() = playBuffer("medkit", 0.75f)

    // ==================== PROCEDURAL PCM SYNTHESIS ====================

    private fun makeBuf(durSec: Float): FloatArray =
        FloatArray(max(1, (SAMPLE_RATE * durSec).toInt()))

    private fun addTone(
        buf: FloatArray,
        startSec: Float,
        durSec: Float,
        f0: Float,
        f1: Float,
        amp: Float,
        wave: Int = 0 // 0=sine, 1=triangle, 2=saw, 3=square
    ) {
        val startIdx = (startSec * SAMPLE_RATE).toInt().coerceAtLeast(0)
        val len = (durSec * SAMPLE_RATE).toInt().coerceAtLeast(1)
        val endIdx = min(buf.size, startIdx + len)
        var phase = 0f
        for (i in startIdx until endIdx) {
            val t = (i - startIdx).toFloat() / len
            val freq = f0 * (f1 / max(1f, f0)).pow(t)
            phase += freq / SAMPLE_RATE
            val p = phase - phase.toInt()
            val sample = when (wave) {
                1 -> 1f - 4f * kotlin.math.abs(p - 0.5f)
                2 -> 2f * p - 1f
                3 -> if (p < 0.5f) 1f else -1f
                else -> sin(p * 2f * PI.toFloat())
            }
            val env = exp(-5.2f * t)
            buf[i] += sample * amp * env
        }
    }

    private fun addFilteredNoise(
        buf: FloatArray,
        startSec: Float,
        durSec: Float,
        cutoff0: Float,
        cutoff1: Float,
        amp: Float,
        highpass: Boolean = false
    ) {
        val startIdx = (startSec * SAMPLE_RATE).toInt().coerceAtLeast(0)
        val len = (durSec * SAMPLE_RATE).toInt().coerceAtLeast(1)
        val endIdx = min(buf.size, startIdx + len)
        var lp = 0f
        var prevIn = 0f
        var hp = 0f
        for (i in startIdx until endIdx) {
            val t = (i - startIdx).toFloat() / len
            val white = rng.nextFloat() * 2f - 1f
            val fc = cutoff0 * (cutoff1 / max(20f, cutoff0)).pow(t)
            val rc = 1f / (2f * PI.toFloat() * fc)
            val dt = 1f / SAMPLE_RATE
            val alpha = dt / (rc + dt)
            val filtered = if (highpass) {
                hp = (1f - alpha) * (hp + white - prevIn)
                prevIn = white
                hp
            } else {
                lp += alpha * (white - lp)
                lp
            }
            val env = exp(-4.8f * t)
            buf[i] += filtered * amp * env
        }
    }

    private fun synthShot(w: WeaponId, isLocal: Boolean): FloatArray {
        val dur = when (w) {
            WeaponId.AWP -> 0.62f
            WeaponId.SHOTGUN -> 0.50f
            else -> 0.24f
        }
        val buf = makeBuf(dur)
        when (w) {
            WeaponId.M4A1 -> {
                addTone(buf, 0f, 0.11f, 170f, 48f, 0.55f, 1)
                addFilteredNoise(buf, 0f, 0.17f, 1650f, 420f, 0.65f)
                addTone(buf, 0.015f, 0.03f, 920f, 240f, 0.14f, 3)
            }
            WeaponId.AK47 -> {
                addTone(buf, 0f, 0.14f, 155f, 38f, 0.68f, 2)
                addFilteredNoise(buf, 0f, 0.19f, 1280f, 320f, 0.75f)
                addTone(buf, 0.022f, 0.035f, 680f, 300f, 0.14f, 3)
            }
            WeaponId.AK47_MYTHIC -> {
                addTone(buf, 0f, 0.16f, 165f, 34f, 0.72f, 2)
                addTone(buf, 0f, 0.13f, 1850f, 480f, 0.28f, 1)
                addTone(buf, 0.01f, 0.18f, 2640f, 1480f, 0.15f, 0)
                addFilteredNoise(buf, 0f, 0.20f, 1680f, 360f, 0.74f)
            }
            WeaponId.SHOTGUN -> {
                addTone(buf, 0f, 0.28f, 125f, 26f, 0.92f, 0)
                addFilteredNoise(buf, 0f, 0.38f, 3200f, 240f, 0.92f)
                if (isLocal) {
                    addTone(buf, 0.30f, 0.04f, 620f, 280f, 0.20f, 3)
                    addTone(buf, 0.41f, 0.04f, 880f, 400f, 0.22f, 3)
                }
            }
            WeaponId.DEAGLE -> {
                addTone(buf, 0f, 0.17f, 245f, 42f, 0.78f, 1)
                addFilteredNoise(buf, 0f, 0.24f, 2600f, 480f, 0.85f)
                addTone(buf, 0.025f, 0.035f, 1450f, 650f, 0.18f, 3)
            }
            WeaponId.AWP -> {
                addTone(buf, 0f, 0.34f, 135f, 28f, 0.92f, 0)
                addFilteredNoise(buf, 0f, 0.56f, 3800f, 260f, 0.88f)
                if (isLocal) {
                    addTone(buf, 0.34f, 0.04f, 1100f, 480f, 0.16f, 3)
                    addTone(buf, 0.46f, 0.04f, 820f, 360f, 0.18f, 3)
                }
            }
            WeaponId.P90 -> {
                addTone(buf, 0f, 0.055f, 280f, 88f, 0.38f, 1)
                addFilteredNoise(buf, 0f, 0.075f, 2950f, 920f, 0.45f)
            }
            WeaponId.MP5 -> {
                addTone(buf, 0f, 0.07f, 230f, 75f, 0.42f, 1)
                addFilteredNoise(buf, 0f, 0.085f, 2400f, 700f, 0.46f)
            }
        }
        return buf
    }

    private fun synthClick(freq: Float, amp: Float): FloatArray {
        val buf = makeBuf(0.05f)
        addTone(buf, 0f, 0.045f, freq, freq * 0.45f, amp, 3)
        return buf
    }

    private fun synthReload(durSec: Float): FloatArray {
        val buf = makeBuf(durSec)
        addTone(buf, 0.14f, 0.04f, 760f, 340f, 0.22f, 3)
        addTone(buf, durSec * 0.34f, 0.04f, 480f, 220f, 0.16f, 3)
        addTone(buf, durSec * 0.64f, 0.045f, 340f, 150f, 0.32f, 3)
        addTone(buf, durSec * 0.77f, 0.04f, 1120f, 500f, 0.22f, 3)
        addTone(buf, durSec * 0.85f, 0.04f, 1380f, 620f, 0.28f, 3)
        return buf
    }

    private fun synthEquip(): FloatArray {
        val buf = makeBuf(0.36f)
        addFilteredNoise(buf, 0f, 0.20f, 900f, 420f, 0.18f)
        addTone(buf, 0.18f, 0.04f, 960f, 430f, 0.20f, 3)
        addTone(buf, 0.29f, 0.04f, 1320f, 590f, 0.24f, 3)
        return buf
    }

    private fun synthHitmarker(headshot: Boolean, killed: Boolean): FloatArray {
        val buf = makeBuf(0.24f)
        addTone(buf, 0f, 0.055f, if (headshot) 2100f else 1450f, if (headshot) 1100f else 720f, 0.34f, 0)
        if (headshot) addTone(buf, 0f, 0.14f, 2900f, 2400f, 0.24f, 1)
        if (killed) addTone(buf, 0.02f, 0.18f, 160f, 55f, 0.40f, 0)
        return buf
    }

    private fun synthBodyImpact(headshot: Boolean): FloatArray {
        val buf = makeBuf(0.12f)
        addTone(buf, 0f, 0.085f, if (headshot) 195f else 148f, 42f, 0.62f, 1)
        addFilteredNoise(buf, 0f, 0.095f, if (headshot) 1350f else 880f, 240f, 0.72f)
        if (headshot) addFilteredNoise(buf, 0f, 0.085f, 2750f, 1900f, 0.60f, highpass = true)
        return buf
    }

    private fun synthMeleeSwing(m: MeleeId, heavy: Boolean): FloatArray {
        val dur = if (heavy) 0.26f else 0.19f
        val buf = makeBuf(dur)
        val f0 = when (m) {
            MeleeId.WRENCH -> if (heavy) 520f else 680f
            MeleeId.KATANA -> if (heavy) 1850f else 2300f
            MeleeId.KNIFE -> if (heavy) 1600f else 2100f
        }
        val f1 = when (m) {
            MeleeId.WRENCH -> 170f
            MeleeId.KATANA -> 520f
            MeleeId.KNIFE -> 640f
        }
        addFilteredNoise(buf, 0f, dur, f0, f1, if (heavy) 0.55f else 0.40f)
        return buf
    }

    private fun synthMeleeHit(m: MeleeId, hitType: String): FloatArray {
        val buf = makeBuf(0.22f)
        if (hitType == "wall") {
            val freq = when (m) {
                MeleeId.WRENCH -> 460f
                MeleeId.KATANA -> 1780f
                MeleeId.KNIFE -> 1420f
            }
            addTone(buf, 0f, 0.045f, freq, freq * 0.45f, 0.34f, 3)
            addTone(buf, 0.015f, 0.045f, freq * 1.45f, freq * 0.65f, 0.20f, 3)
            return buf
        }
        addTone(buf, 0f, if (m == MeleeId.WRENCH) 0.18f else 0.11f, if (m == MeleeId.WRENCH) 140f else 185f, 34f, 0.80f, 1)
        addFilteredNoise(buf, 0f, 0.13f, if (m == MeleeId.WRENCH) 680f else 2100f, if (m == MeleeId.WRENCH) 190f else 580f, 0.72f)
        if (hitType == "head" || m == MeleeId.WRENCH) {
            addTone(buf, 0f, 0.04f, if (hitType == "head") 1950f else 620f, 320f, 0.26f, 3)
        }
        return buf
    }

    private fun synthHurt(): FloatArray {
        val buf = makeBuf(0.13f)
        addFilteredNoise(buf, 0f, 0.12f, 520f, 220f, 0.40f)
        return buf
    }

    private fun synthFootstep(sprinting: Boolean, parity: Int): FloatArray {
        val buf = makeBuf(0.095f)
        addFilteredNoise(buf, 0f, 0.085f, if (parity == 0) 360f else 300f, 180f, if (sprinting) 0.26f else 0.16f)
        return buf
    }

    private fun synthLand(): FloatArray {
        val buf = makeBuf(0.17f)
        addTone(buf, 0f, 0.15f, 95f, 38f, 0.30f, 0)
        addFilteredNoise(buf, 0f, 0.12f, 320f, 150f, 0.26f)
        return buf
    }

    private fun synthSlide(): FloatArray {
        val buf = makeBuf(0.48f)
        addFilteredNoise(buf, 0f, 0.45f, 1100f, 320f, 0.32f)
        return buf
    }

    private fun synthJump(): FloatArray {
        val buf = makeBuf(0.14f)
        addTone(buf, 0f, 0.10f, 115f, 52f, 0.20f, 0)
        addFilteredNoise(buf, 0f, 0.12f, 480f, 1150f, 0.15f)
        return buf
    }

    private fun synthCrystalShatter(): FloatArray {
        val buf = makeBuf(0.42f)
        addTone(buf, 0f, 0.24f, 185f, 42f, 0.45f, 0)
        val chimes = floatArrayOf(2217.46f, 2793.83f, 3322.44f, 3951.07f, 4434.92f)
        chimes.forEachIndexed { idx, freq ->
            addTone(buf, idx * 0.028f, 0.28f, freq, freq * 0.88f, 0.22f, 1)
        }
        addFilteredNoise(buf, 0f, 0.38f, 2800f, 1800f, 0.28f, highpass = true)
        return buf
    }

    private fun synthDeathGroan(): FloatArray {
        val buf = makeBuf(0.62f)
        addTone(buf, 0f, 0.54f, 145f, 80f, 0.42f, 2)
        addFilteredNoise(buf, 0f, 0.56f, 920f, 420f, 0.22f)
        addTone(buf, 0.34f, 0.20f, 88f, 30f, 0.52f, 0)
        return buf
    }

    private fun synthUiClick(): FloatArray {
        val buf = makeBuf(0.045f)
        addTone(buf, 0f, 0.04f, 980f, 520f, 0.16f, 0)
        return buf
    }

    private fun synthDeploy(): FloatArray {
        val buf = makeBuf(0.42f)
        floatArrayOf(220f, 330f, 440f).forEachIndexed { idx, f ->
            addTone(buf, idx * 0.07f, 0.25f, f, f, 0.20f, 1)
        }
        return buf
    }

    private fun synthMatchEnd(victory: Boolean): FloatArray {
        val buf = makeBuf(0.95f)
        val notes = if (victory) floatArrayOf(392f, 493.88f, 587.33f, 783.99f) else floatArrayOf(330f, 293.66f, 246.94f, 196f)
        notes.forEachIndexed { idx, f ->
            addTone(buf, idx * 0.13f, 0.44f, f, f, 0.18f, 1)
        }
        return buf
    }

    private fun synthParachuteCue(): FloatArray {
        val buf = makeBuf(0.35f)
        addTone(buf, 0f, 0.18f, 660f, 660f, 0.18f, 0)
        addTone(buf, 0.11f, 0.18f, 880f, 880f, 0.18f, 0)
        return buf
    }

    private fun synthCrateOpen(): FloatArray {
        val buf = makeBuf(0.45f)
        addTone(buf, 0f, 0.04f, 780f, 360f, 0.28f, 3)
        addTone(buf, 0.08f, 0.04f, 1020f, 460f, 0.26f, 3)
        addFilteredNoise(buf, 0.06f, 0.35f, 550f, 1600f, 0.26f)
        return buf
    }

    private fun synthLootPickup(): FloatArray {
        val buf = makeBuf(0.16f)
        addTone(buf, 0f, 0.04f, 1180f, 520f, 0.20f, 3)
        addTone(buf, 0.02f, 0.12f, 520f, 980f, 0.18f, 1)
        return buf
    }

    private fun synthMedkitHeal(): FloatArray {
        val buf = makeBuf(0.95f)
        addFilteredNoise(buf, 0f, 0.55f, 1800f, 1400f, 0.16f, highpass = true)
        floatArrayOf(440f, 554.37f, 659.25f).forEachIndexed { idx, f ->
            addTone(buf, 0.25f + idx * 0.12f, 0.35f, f, f, 0.18f, 0)
        }
        return buf
    }
}
