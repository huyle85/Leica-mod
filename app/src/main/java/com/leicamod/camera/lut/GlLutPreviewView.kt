package com.leicamod.camera.lut

import android.content.Context
import android.graphics.Bitmap
import android.graphics.SurfaceTexture
import android.opengl.GLES11Ext
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import android.opengl.Matrix
import android.util.Size
import android.view.Surface
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceRequest
import androidx.core.content.ContextCompat
import com.leicamod.camera.data.model.ColorAdjustmentState
import com.leicamod.camera.data.model.LutCatalog
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.concurrent.atomic.AtomicReference
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

class GlLutCameraView(context: Context) : GLSurfaceView(context) {

    private val renderer = GlLutCameraRenderer(context) {
        requestRender()
    }

    val surfaceProvider: Preview.SurfaceProvider = Preview.SurfaceProvider { request ->
        renderer.onSurfaceRequest(request)
    }

    init {
        setEGLContextClientVersion(2)
        setRenderer(renderer)
        renderMode = RENDERMODE_WHEN_DIRTY
        preserveEGLContextOnPause = true
    }

    fun updateColorState(state: ColorAdjustmentState) {
        renderer.updateColorState(state)
        requestRender()
    }

    fun releaseResources() {
        queueEvent {
            renderer.releaseGl()
        }
    }
}

private class GlLutCameraRenderer(
    private val context: Context,
    private val onFrameNeedsRender: () -> Unit
) : GLSurfaceView.Renderer {

    private val quadCoords = floatArrayOf(
        -1f, -1f, 0f, 0f,
         1f, -1f, 1f, 0f,
        -1f,  1f, 0f, 1f,
         1f,  1f, 1f, 1f
    )
    private val quadBuffer: FloatBuffer = ByteBuffer
        .allocateDirect(quadCoords.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(quadCoords)
            position(0)
        }

    private val colorStateRef = AtomicReference(ColorAdjustmentState())
    private val pendingRequestRef = AtomicReference<SurfaceRequest?>(null)
    private val activeRequestRef = AtomicReference<SurfaceRequest?>(null)
    private var activeSurface: Surface? = null

    private var surfaceTexture: SurfaceTexture? = null
    private var oesTextureId = 0
    private var lutTextureId = 0
    private var program = 0

    private var viewWidth = 1
    private var viewHeight = 1
    private var bufferSize = Size(1440, 1080)
    private var loadedLutId: String? = null
    private var loadedLutSize = 2f

    private val stMatrix = FloatArray(16)
    private val cropMatrix = FloatArray(16)
    private val finalTexMatrix = FloatArray(16)

    private var aPositionLoc = -1
    private var aTexCoordLoc = -1
    private var uTexMatrixLoc = -1
    private var uTextureLoc = -1
    private var uLutTextureLoc = -1
    private var uLutSizeLoc = -1
    private var uLutIntensityLoc = -1
    private var uExposureLoc = -1
    private var uContrastLoc = -1
    private var uHighlightsLoc = -1
    private var uShadowsLoc = -1
    private var uWarmthLoc = -1
    private var uSaturationLoc = -1

    fun updateColorState(state: ColorAdjustmentState) {
        colorStateRef.set(state)
    }

    fun onSurfaceRequest(request: SurfaceRequest) {
        bufferSize = request.resolution
        val st = surfaceTexture
        if (st != null) {
            provideToRequest(request, st)
        } else {
            pendingRequestRef.getAndSet(request)?.willNotProvideSurface()
        }
    }

    private fun provideToRequest(request: SurfaceRequest, st: SurfaceTexture) {
        val executor = ContextCompat.getMainExecutor(context)
        executor.execute {
            activeRequestRef.set(request)
            st.setDefaultBufferSize(request.resolution.width, request.resolution.height)
            val surface = Surface(st)
            activeSurface?.release()
            activeSurface = surface
            request.provideSurface(surface, executor) {
                surface.release()
                if (activeSurface === surface) activeSurface = null
                activeRequestRef.compareAndSet(request, null)
            }
        }
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        program = LutShaderProgram.compileProgram(
            LutShaderProgram.VERTEX_SHADER,
            LutShaderProgram.FRAGMENT_SHADER_OES
        )
        aPositionLoc = GLES20.glGetAttribLocation(program, "aPosition")
        aTexCoordLoc = GLES20.glGetAttribLocation(program, "aTexCoord")
        uTexMatrixLoc = GLES20.glGetUniformLocation(program, "uTexMatrix")
        uTextureLoc = GLES20.glGetUniformLocation(program, "sTexture")
        uLutTextureLoc = GLES20.glGetUniformLocation(program, "uLutTexture")
        uLutSizeLoc = GLES20.glGetUniformLocation(program, "uLutSize")
        uLutIntensityLoc = GLES20.glGetUniformLocation(program, "uLutIntensity")
        uExposureLoc = GLES20.glGetUniformLocation(program, "uExposure")
        uContrastLoc = GLES20.glGetUniformLocation(program, "uContrast")
        uHighlightsLoc = GLES20.glGetUniformLocation(program, "uHighlights")
        uShadowsLoc = GLES20.glGetUniformLocation(program, "uShadows")
        uWarmthLoc = GLES20.glGetUniformLocation(program, "uWarmth")
        uSaturationLoc = GLES20.glGetUniformLocation(program, "uSaturation")

        val texIds = IntArray(2)
        GLES20.glGenTextures(2, texIds, 0)
        oesTextureId = texIds[0]
        lutTextureId = texIds[1]

        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, oesTextureId)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)

        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, lutTextureId)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)

        loadedLutId = null
        ensureLutUploaded(colorStateRef.get().lutId)

        surfaceTexture?.release()
        val st = SurfaceTexture(oesTextureId)
        st.setOnFrameAvailableListener {
            onFrameNeedsRender()
        }
        surfaceTexture = st

        val pending = pendingRequestRef.getAndSet(null)
        if (pending != null) {
            provideToRequest(pending, st)
        } else {
            activeRequestRef.getAndSet(null)?.invalidate()
        }
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewWidth = width.coerceAtLeast(1)
        viewHeight = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, viewWidth, viewHeight)
    }

    override fun onDrawFrame(gl: GL10?) {
        val st = surfaceTexture ?: return
        runCatching { st.updateTexImage() }
        st.getTransformMatrix(stMatrix)

        val state = colorStateRef.get()
        ensureLutUploaded(state.lutId)

        computeCenterCropMatrix(cropMatrix)
        Matrix.multiplyMM(finalTexMatrix, 0, stMatrix, 0, cropMatrix, 0)

        GLES20.glClearColor(0f, 0f, 0f, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)

        GLES20.glUseProgram(program)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, oesTextureId)
        GLES20.glUniform1i(uTextureLoc, 0)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, lutTextureId)
        GLES20.glUniform1i(uLutTextureLoc, 1)

        GLES20.glUniformMatrix4fv(uTexMatrixLoc, 1, false, finalTexMatrix, 0)
        GLES20.glUniform1f(uLutSizeLoc, loadedLutSize)
        GLES20.glUniform1f(
            uLutIntensityLoc,
            if (state.lutId == LutCatalog.ORIGINAL.id) 0f else state.lutIntensity
        )
        GLES20.glUniform1f(uExposureLoc, state.exposure)
        GLES20.glUniform1f(uContrastLoc, state.contrast)
        GLES20.glUniform1f(uHighlightsLoc, state.highlights)
        GLES20.glUniform1f(uShadowsLoc, state.shadows)
        GLES20.glUniform1f(uWarmthLoc, state.warmth)
        GLES20.glUniform1f(uSaturationLoc, state.saturation)

        quadBuffer.position(0)
        GLES20.glEnableVertexAttribArray(aPositionLoc)
        GLES20.glVertexAttribPointer(aPositionLoc, 2, GLES20.GL_FLOAT, false, 16, quadBuffer)

        quadBuffer.position(2)
        GLES20.glEnableVertexAttribArray(aTexCoordLoc)
        GLES20.glVertexAttribPointer(aTexCoordLoc, 2, GLES20.GL_FLOAT, false, 16, quadBuffer)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)

        GLES20.glDisableVertexAttribArray(aPositionLoc)
        GLES20.glDisableVertexAttribArray(aTexCoordLoc)
    }

    private fun computeCenterCropMatrix(out: FloatArray) {
        Matrix.setIdentityM(out, 0)
        // Camera sensor buffer is usually landscape; estimate oriented ratio for portrait viewfinder
        val viewRatio = viewWidth.toFloat() / viewHeight.toFloat()
        val rawRatio = bufferSize.width.toFloat() / bufferSize.height.toFloat()
        val bufRatio = if ((viewRatio < 1f && rawRatio > 1f) || (viewRatio > 1f && rawRatio < 1f)) {
            1f / rawRatio
        } else {
            rawRatio
        }
        val scaleX: Float
        val scaleY: Float
        if (bufRatio > viewRatio) {
            scaleX = viewRatio / bufRatio
            scaleY = 1f
        } else {
            scaleX = 1f
            scaleY = bufRatio / viewRatio
        }
        Matrix.translateM(out, 0, 0.5f, 0.5f, 0f)
        Matrix.scaleM(out, 0, scaleX, scaleY, 1f)
        Matrix.translateM(out, 0, -0.5f, -0.5f, 0f)
    }

    private fun ensureLutUploaded(lutId: String) {
        if (loadedLutId == lutId) return
        loadedLutId = lutId
        val lut = CubeLutParser.loadFromAssets(context, lutId)
        val atlas: Bitmap = if (lut != null) {
            loadedLutSize = lut.size.toFloat()
            CubeLutParser.toAtlasBitmap(lut)
        } else {
            loadedLutSize = 2f
            CubeLutParser.identityAtlasBitmap(2)
        }
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, lutTextureId)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, atlas, 0)
        atlas.recycle()
    }

    fun releaseGl() {
        activeSurface?.release()
        activeSurface = null
        surfaceTexture?.release()
        surfaceTexture = null
        if (oesTextureId != 0 || lutTextureId != 0) {
            GLES20.glDeleteTextures(2, intArrayOf(oesTextureId, lutTextureId), 0)
            oesTextureId = 0
            lutTextureId = 0
        }
        if (program != 0) {
            GLES20.glDeleteProgram(program)
            program = 0
        }
    }
}
