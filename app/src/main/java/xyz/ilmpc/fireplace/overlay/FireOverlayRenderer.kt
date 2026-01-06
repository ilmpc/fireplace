package xyz.ilmpc.fireplace.overlay

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.os.SystemClock
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

internal class FireOverlayRenderer : GLSurfaceView.Renderer {
    private var intensity = 1.0f
    private val particleBrightness = 0.45f

    // Flicker program
    private var flickerProgram = 0
    private var flickerPosLoc = 0
    private var flickerColorLoc = 0

    // Particles program (GL_POINTS with procedural radial falloff)
    private var particlesProgram = 0
    private var pPosLoc = 0
    private var pSizeLoc = 0
    private var pAlphaLoc = 0
    private var pTimeLoc = 0

    private val quadVerts: FloatBuffer = floatBufferOf(
        // x, y
        -1f, -1f,
        1f, -1f,
        -1f, 1f,
        -1f, 1f,
        1f, -1f,
        1f, 1f,
    )

    // Keep this low for low-end Android TV stability (and subtle visuals).
    private val maxParticles = 70
    private val particles = Array(maxParticles) { Particle() }
    private var particleCount = maxParticles

    // Interleaved particle vertex data: x, y, size, alpha
    private val particleStrideFloats = 4
    private val particleVerts: FloatBuffer =
        ByteBuffer.allocateDirect(maxParticles * particleStrideFloats * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()

    private var lastTimeMs = 0L
    private var started = false
    private val rng = Random(1)

    fun setIntensity(value: Float) {
        intensity = value.coerceIn(0f, 1f)
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        // Transparent clear. We rely on blending to draw over the video.
        GLES20.glClearColor(0f, 0f, 0f, 0f)

        // Blending: additive for embers, standard alpha for flicker.
        GLES20.glEnable(GLES20.GL_BLEND)

        flickerProgram = buildProgram(
            vertexSrc = FLICKER_VS,
            fragmentSrc = FLICKER_FS,
        )
        flickerPosLoc = GLES20.glGetAttribLocation(flickerProgram, "aPos")
        flickerColorLoc = GLES20.glGetUniformLocation(flickerProgram, "uColor")

        particlesProgram = buildProgram(
            vertexSrc = PARTICLES_VS,
            fragmentSrc = PARTICLES_FS,
        )
        pPosLoc = GLES20.glGetAttribLocation(particlesProgram, "aPos")
        pSizeLoc = GLES20.glGetAttribLocation(particlesProgram, "aSize")
        pAlphaLoc = GLES20.glGetAttribLocation(particlesProgram, "aAlpha")
        pTimeLoc = GLES20.glGetUniformLocation(particlesProgram, "uTime")

        resetParticles()
        lastTimeMs = SystemClock.uptimeMillis()
        started = true
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
    }

    override fun onDrawFrame(gl: GL10?) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)

        val now = SystemClock.uptimeMillis()
        val dt = if (!started) 0f else ((now - lastTimeMs).coerceAtMost(50L)) / 1000f
        lastTimeMs = now

        updateParticles(dt, now)

        drawFlicker(now)
        drawParticles(now)
    }

    private fun drawFlicker(nowMs: Long) {
        val t = nowMs / 1000f
        val flicker = (0.5f + 0.5f * sin(t * 2.7f + 0.2f)
            + 0.25f * sin(t * 6.1f + 1.7f)
            + 0.15f * sin(t * 13.7f + 0.9f))

        // Very subtle warm tint. Alpha scales with intensity.
        val alpha = (0.015f + 0.035f * clamp01(flicker)) * intensity
        val r = 1.0f
        val g = 0.55f
        val b = 0.15f

        GLES20.glUseProgram(flickerProgram)

        // Standard alpha blend for flicker
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        GLES20.glUniform4f(flickerColorLoc, r, g, b, alpha)
        quadVerts.position(0)
        GLES20.glEnableVertexAttribArray(flickerPosLoc)
        GLES20.glVertexAttribPointer(
            flickerPosLoc,
            2,
            GLES20.GL_FLOAT,
            false,
            2 * 4,
            quadVerts,
        )
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 6)
        GLES20.glDisableVertexAttribArray(flickerPosLoc)
    }

    private fun drawParticles(nowMs: Long) {
        GLES20.glUseProgram(particlesProgram)

        // Additive blend for embers.
        GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE)

        GLES20.glUniform1f(pTimeLoc, nowMs / 1000f)

        particleVerts.position(0)
        GLES20.glEnableVertexAttribArray(pPosLoc)
        GLES20.glEnableVertexAttribArray(pSizeLoc)
        GLES20.glEnableVertexAttribArray(pAlphaLoc)

        // aPos (x,y)
        GLES20.glVertexAttribPointer(
            pPosLoc,
            2,
            GLES20.GL_FLOAT,
            false,
            particleStrideFloats * 4,
            particleVerts,
        )
        // aSize (points)
        particleVerts.position(2)
        GLES20.glVertexAttribPointer(
            pSizeLoc,
            1,
            GLES20.GL_FLOAT,
            false,
            particleStrideFloats * 4,
            particleVerts,
        )
        // aAlpha
        particleVerts.position(3)
        GLES20.glVertexAttribPointer(
            pAlphaLoc,
            1,
            GLES20.GL_FLOAT,
            false,
            particleStrideFloats * 4,
            particleVerts,
        )

        GLES20.glDrawArrays(GLES20.GL_POINTS, 0, particleCount)

        GLES20.glDisableVertexAttribArray(pPosLoc)
        GLES20.glDisableVertexAttribArray(pSizeLoc)
        GLES20.glDisableVertexAttribArray(pAlphaLoc)
    }

    private fun updateParticles(dt: Float, nowMs: Long) {
        if (dt <= 0f) return

        // Keep motion subtle; no visible "bursts".
        val spawnBoost = 1f

        for (p in particles) {
            p.life -= dt
            if (p.life <= 0f) {
                respawn(p, spawnBoost)
            } else {
                p.vy += p.ay * dt
                p.vx += p.ax * dt
                p.x += p.vx * dt
                p.y += p.vy * dt
                p.vx *= (1f - 0.1f * dt)
                p.vy *= (1f - 0.02f * dt)

                // Fade out near end of life.
                p.alpha = clamp01(p.life / p.lifeMax)

                // If it drifts offscreen, respawn somewhere else to keep coverage.
                if (p.y > 1.25f || abs(p.x) > 1.25f) {
                    respawn(p, spawnBoost)
                }
            }
        }

        // Upload to buffer.
        particleVerts.position(0)
        for (i in 0 until particleCount) {
            val p = particles[i]
            particleVerts.put(p.x)
            particleVerts.put(p.y)
            particleVerts.put(p.size)
            particleVerts.put(p.alpha * intensity * particleBrightness)
        }
        particleVerts.position(0)
    }

    private fun resetParticles() {
        for (p in particles) {
            respawn(p, spawnBoost = 1f, initial = true)
        }
        particleVerts.position(0)
    }

    private fun respawn(p: Particle, spawnBoost: Float, initial: Boolean = false) {
        // Spawn anywhere on screen (NDC) to avoid a visible emitter origin.
        val x = rng.nextFloat() * 2f - 1f
        val y = rng.nextFloat() * 2f - 1f

        // Gentle drift, mostly upward.
        val vy = 0.06f + rng.nextFloat() * 0.18f * spawnBoost
        val vx = (rng.nextFloat() - 0.5f) * 0.10f

        // Very subtle acceleration; mostly for non-repeating variation.
        val ay = 0.02f + rng.nextFloat() * 0.03f
        val ax = (rng.nextFloat() - 0.5f) * 0.03f

        p.x = x
        p.y = y
        p.vx = vx
        p.vy = vy
        p.ax = ax
        p.ay = ay

        // Lifetime and size; keep stable on low-end GPUs.
        p.lifeMax = 2.0f + rng.nextFloat() * 2.0f
        p.life = if (initial) rng.nextFloat() * p.lifeMax else p.lifeMax

        // Point size in pixels. Clamp so it doesn't blow up on some drivers.
        p.size = (3f + rng.nextFloat() * 6f) * (0.9f + 0.2f * intensity)
        p.size = p.size.coerceIn(2.5f, 9f)
        p.alpha = 1f
    }

    private class Particle {
        var x = 0f
        var y = 0f
        var vx = 0f
        var vy = 0f
        var ax = 0f
        var ay = 0f
        var life = 1f
        var lifeMax = 1f
        var size = 10f
        var alpha = 1f
    }

    private fun buildProgram(vertexSrc: String, fragmentSrc: String): Int {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vertexSrc)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentSrc)
        val prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, vs)
        GLES20.glAttachShader(prog, fs)
        GLES20.glLinkProgram(prog)
        val link = IntArray(1)
        GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, link, 0)
        if (link[0] == 0) {
            val log = GLES20.glGetProgramInfoLog(prog)
            GLES20.glDeleteProgram(prog)
            throw RuntimeException("GL program link failed: $log")
        }
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)
        return prog
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        val compiled = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compiled, 0)
        if (compiled[0] == 0) {
            val log = GLES20.glGetShaderInfoLog(shader)
            GLES20.glDeleteShader(shader)
            throw RuntimeException("GL shader compile failed: $log")
        }
        return shader
    }

    private fun floatBufferOf(vararg floats: Float): FloatBuffer {
        return ByteBuffer.allocateDirect(floats.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply {
                put(floats)
                position(0)
            }
    }

    private fun clamp01(v: Float): Float = max(0f, min(1f, v))

    private companion object {
        private const val FLICKER_VS = """
            attribute vec2 aPos;
            void main() {
              gl_Position = vec4(aPos, 0.0, 1.0);
            }
        """

        private const val FLICKER_FS = """
            precision mediump float;
            uniform vec4 uColor;
            void main() {
              gl_FragColor = uColor;
            }
        """

        private const val PARTICLES_VS = """
            attribute vec2 aPos;
            attribute float aSize;
            attribute float aAlpha;
            uniform float uTime;
            varying float vAlpha;
            void main() {
              gl_Position = vec4(aPos, 0.0, 1.0);
              gl_PointSize = aSize;
              vAlpha = aAlpha;
            }
        """

        private const val PARTICLES_FS = """
            precision mediump float;
            varying float vAlpha;
            void main() {
              // Radial falloff in point sprite coordinates (0..1).
              vec2 uv = gl_PointCoord.xy * 2.0 - 1.0;
              float d = length(uv);
              float falloff = smoothstep(1.0, 0.0, d);
              // Inner hot core + outer ember.
              vec3 hot = vec3(1.0, 0.85, 0.35);
              vec3 ember = vec3(1.0, 0.35, 0.05);
              float core = smoothstep(0.7, 0.0, d);
              vec3 color = mix(ember, hot, core);
              float a = vAlpha * falloff;
              gl_FragColor = vec4(color * a * 0.45, a);
            }
        """
    }
}


