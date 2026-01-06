package xyz.ilmpc.fireplace.overlay

import android.content.Context
import android.graphics.PixelFormat
import android.util.AttributeSet
import android.view.SurfaceHolder
import android.opengl.GLSurfaceView

class FireOverlayGLSurfaceView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : GLSurfaceView(context, attrs) {

    private val fireRenderer = FireOverlayRenderer()

    init {
        // OpenGL ES 2.0 for maximum Android TV/API 25 compatibility.
        setEGLContextClientVersion(2)

        // 8-bit alpha so the surface can be transparent.
        setEGLConfigChooser(8, 8, 8, 8, 16, 0)

        holder.setFormat(PixelFormat.TRANSLUCENT)
        setZOrderOnTop(true)
        // Helps composition with underlying video.
        preserveEGLContextOnPause = true

        setRenderer(fireRenderer)
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        super.surfaceDestroyed(holder)
        // Renderer has no external resources that need explicit release yet.
    }

    fun setIntensity(intensity: Float) {
        fireRenderer.setIntensity(intensity)
    }
}


