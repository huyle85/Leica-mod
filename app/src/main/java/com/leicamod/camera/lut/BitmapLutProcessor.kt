package com.leicamod.camera.lut

import android.content.Context
import android.graphics.Bitmap
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLES20
import android.opengl.GLUtils
import android.opengl.Matrix
import com.leicamod.camera.data.model.ColorAdjustmentState
import com.leicamod.camera.data.model.LutCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import java.nio.ByteOrder

object BitmapLutProcessor {

    suspend fun apply(
        context: Context,
        source: Bitmap,
        state: ColorAdjustmentState
    ): Bitmap = withContext(Dispatchers.Default) {
        if (!state.hasColorChanges) {
            return@withContext source
        }
        val lut = CubeLutParser.loadFromAssets(context, state.lutId)
        runCatching {
            renderWithOffscreenEgl(source, lut, state)
        }.getOrElse {
            ColorGradeMath.processBitmapCpu(source, lut, state)
        }
    }

    private fun renderWithOffscreenEgl(
        source: Bitmap,
        lut: CubeLut3D?,
        state: ColorAdjustmentState
    ): Bitmap {
        val width = source.width
        val height = source.height

        val display: EGLDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        require(display !== EGL14.EGL_NO_DISPLAY) { "No EGL display" }
        val version = IntArray(2)
        require(EGL14.eglInitialize(display, version, 0, version, 1)) { "eglInitialize failed" }

        val configAttribs = intArrayOf(
            EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT,
            EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
            EGL14.EGL_RED_SIZE, 8,
            EGL14.EGL_GREEN_SIZE, 8,
            EGL14.EGL_BLUE_SIZE, 8,
            EGL14.EGL_ALPHA_SIZE, 8,
            EGL14.EGL_NONE
        )
        val configs = arrayOfNulls<EGLConfig>(1)
        val numConfigs = IntArray(1)
        require(EGL14.eglChooseConfig(display, configAttribs, 0, configs, 0, 1, numConfigs, 0) && numConfigs[0] > 0) {
            "eglChooseConfig failed"
        }
        val eglConfig = configs[0]!!

        val contextAttribs = intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE)
        val eglContext: EGLContext = EGL14.eglCreateContext(display, eglConfig, EGL14.EGL_NO_CONTEXT, contextAttribs, 0)
        require(eglContext !== EGL14.EGL_NO_CONTEXT) { "eglCreateContext failed" }

        val pbufferAttribs = intArrayOf(
            EGL14.EGL_WIDTH, width,
            EGL14.EGL_HEIGHT, height,
            EGL14.EGL_NONE
        )
        val eglSurface: EGLSurface = EGL14.eglCreatePbufferSurface(display, eglConfig, pbufferAttribs, 0)

        try {
            require(eglSurface !== EGL14.EGL_NO_SURFACE) { "eglCreatePbufferSurface failed" }
            require(EGL14.eglMakeCurrent(display, eglSurface, eglSurface, eglContext)) { "eglMakeCurrent failed" }

            val maxTex = IntArray(1)
            GLES20.glGetIntegerv(GLES20.GL_MAX_TEXTURE_SIZE, maxTex, 0)
            require(width <= maxTex[0] && height <= maxTex[0]) {
                "Bitmap ${width}x${height} exceeds GL_MAX_TEXTURE_SIZE ${maxTex[0]}"
            }

            val program = LutShaderProgram.compileProgram(
                LutShaderProgram.VERTEX_SHADER,
                LutShaderProgram.FRAGMENT_SHADER_2D
            )
            val texIds = IntArray(2)
            GLES20.glGenTextures(2, texIds, 0)

            val atlas = if (lut != null) CubeLutParser.toAtlasBitmap(lut) else CubeLutParser.identityAtlasBitmap(2)
            try {
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texIds[0])
                GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
                GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
                GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
                GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
                GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, source, 0)

                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texIds[1])
                GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
                GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
                GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
                GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
                GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, atlas, 0)
            } finally {
                atlas.recycle()
            }

            GLES20.glViewport(0, 0, width, height)
            GLES20.glUseProgram(program)

            val quad = floatArrayOf(
                -1f, -1f, 0f, 0f,
                 1f, -1f, 1f, 0f,
                -1f,  1f, 0f, 1f,
                 1f,  1f, 1f, 1f
            )
            val quadBuf = ByteBuffer.allocateDirect(quad.size * 4)
                .order(ByteOrder.nativeOrder())
                .asFloatBuffer()
                .apply {
                    put(quad)
                    position(0)
                }

            val identity = FloatArray(16).apply { Matrix.setIdentityM(this, 0) }
            GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(program, "uTexMatrix"), 1, false, identity, 0)

            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texIds[0])
            GLES20.glUniform1i(GLES20.glGetUniformLocation(program, "sTexture"), 0)

            GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texIds[1])
            GLES20.glUniform1i(GLES20.glGetUniformLocation(program, "uLutTexture"), 1)

            GLES20.glUniform1f(GLES20.glGetUniformLocation(program, "uLutSize"), (lut?.size ?: 2).toFloat())
            GLES20.glUniform1f(
                GLES20.glGetUniformLocation(program, "uLutIntensity"),
                if (state.lutId == LutCatalog.ORIGINAL.id) 0f else state.lutIntensity
            )
            GLES20.glUniform1f(GLES20.glGetUniformLocation(program, "uExposure"), state.exposure)
            GLES20.glUniform1f(GLES20.glGetUniformLocation(program, "uContrast"), state.contrast)
            GLES20.glUniform1f(GLES20.glGetUniformLocation(program, "uHighlights"), state.highlights)
            GLES20.glUniform1f(GLES20.glGetUniformLocation(program, "uShadows"), state.shadows)
            GLES20.glUniform1f(GLES20.glGetUniformLocation(program, "uWarmth"), state.warmth)
            GLES20.glUniform1f(GLES20.glGetUniformLocation(program, "uSaturation"), state.saturation)

            val aPos = GLES20.glGetAttribLocation(program, "aPosition")
            val aTex = GLES20.glGetAttribLocation(program, "aTexCoord")
            quadBuf.position(0)
            GLES20.glEnableVertexAttribArray(aPos)
            GLES20.glVertexAttribPointer(aPos, 2, GLES20.GL_FLOAT, false, 16, quadBuf)
            quadBuf.position(2)
            GLES20.glEnableVertexAttribArray(aTex)
            GLES20.glVertexAttribPointer(aTex, 2, GLES20.GL_FLOAT, false, 16, quadBuf)

            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
            GLES20.glFinish()

            val outBuf = ByteBuffer.allocateDirect(width * height * 4).order(ByteOrder.nativeOrder())
            GLES20.glReadPixels(0, 0, width, height, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, outBuf)
            outBuf.rewind()

            val result = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            result.copyPixelsFromBuffer(outBuf)

            GLES20.glDeleteTextures(2, texIds, 0)
            GLES20.glDeleteProgram(program)
            return result
        } finally {
            EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
            if (eglSurface !== EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(display, eglSurface)
            EGL14.eglDestroyContext(display, eglContext)
            EGL14.eglTerminate(display)
        }
    }
}
