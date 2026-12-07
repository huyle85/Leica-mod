package com.leicamod.camera.lut

import android.opengl.GLES20

object LutShaderProgram {

    const val VERTEX_SHADER = """
        attribute vec4 aPosition;
        attribute vec4 aTexCoord;
        uniform mat4 uTexMatrix;
        varying vec2 vTexCoord;
        void main() {
            gl_Position = aPosition;
            vTexCoord = (uTexMatrix * aTexCoord).xy;
        }
    """

    private const val SHARED_COLOR_GRADE_GLSL = """
        uniform sampler2D uLutTexture;
        uniform float uLutSize;
        uniform float uLutIntensity;
        uniform float uExposure;
        uniform float uContrast;
        uniform float uHighlights;
        uniform float uShadows;
        uniform float uWarmth;
        uniform float uSaturation;

        vec3 sampleLutAtlas(vec3 color, float n) {
            float maxIdx = n - 1.0;
            float atlasW = n * n;
            float bSlice = clamp(color.b, 0.0, 1.0) * maxIdx;
            float b0 = floor(bSlice);
            float b1 = min(b0 + 1.0, maxIdx);
            float fb = bSlice - b0;

            float uOffset = (0.5 + clamp(color.r, 0.0, 1.0) * maxIdx) / atlasW;
            float vCoord = (0.5 + clamp(color.g, 0.0, 1.0) * maxIdx) / n;

            vec3 c0 = texture2D(uLutTexture, vec2(b0 / n + uOffset, vCoord)).rgb;
            vec3 c1 = texture2D(uLutTexture, vec2(b1 / n + uOffset, vCoord)).rgb;
            return mix(c0, c1, fb);
        }

        vec3 applyColorGrade(vec3 baseColor) {
            vec3 c = clamp(baseColor, 0.0, 1.0);
            if (uLutSize > 1.5 && uLutIntensity > 0.001) {
                vec3 lutColor = sampleLutAtlas(c, uLutSize);
                c = mix(c, lutColor, clamp(uLutIntensity, 0.0, 1.0));
            }
            if (abs(uExposure) > 0.001) {
                float gain = pow(2.0, uExposure * 0.75);
                c = clamp(c * gain, 0.0, 1.0);
            }
            float luma = dot(c, vec3(0.2126, 0.7152, 0.0722));
            if (abs(uShadows) > 0.001) {
                float shadowMask = 1.0 - smoothstep(0.0, 0.55, luma);
                c = clamp(c + vec3(uShadows * 0.22 * shadowMask), 0.0, 1.0);
            }
            if (abs(uHighlights) > 0.001) {
                float hiMask = smoothstep(0.45, 1.0, luma);
                c = clamp(c + vec3(uHighlights * 0.20 * hiMask), 0.0, 1.0);
            }
            if (abs(uContrast) > 0.001) {
                float cf = 1.0 + uContrast * 0.38;
                c = clamp(vec3(0.5) + (c - vec3(0.5)) * cf, 0.0, 1.0);
            }
            if (abs(uWarmth) > 0.001) {
                float w = uWarmth * 0.10;
                c = clamp(vec3(c.r + w, c.g + w * 0.18, c.b - w), 0.0, 1.0);
            }
            if (abs(uSaturation) > 0.001) {
                float l2 = dot(c, vec3(0.2126, 0.7152, 0.0722));
                float sat = 1.0 + uSaturation * 0.50;
                c = clamp(mix(vec3(l2), c, sat), 0.0, 1.0);
            }
            return c;
        }
    """

    const val FRAGMENT_SHADER_OES = """
        #extension GL_OES_EGL_image_external : require
        precision mediump float;
        varying vec2 vTexCoord;
        uniform samplerExternalOES sTexture;
        $SHARED_COLOR_GRADE_GLSL
        void main() {
            vec4 src = texture2D(sTexture, vTexCoord);
            gl_FragColor = vec4(applyColorGrade(src.rgb), src.a);
        }
    """

    const val FRAGMENT_SHADER_2D = """
        precision mediump float;
        varying vec2 vTexCoord;
        uniform sampler2D sTexture;
        $SHARED_COLOR_GRADE_GLSL
        void main() {
            vec4 src = texture2D(sTexture, vTexCoord);
            gl_FragColor = vec4(applyColorGrade(src.rgb), src.a);
        }
    """

    fun compileProgram(vertexSource: String, fragmentSource: String): Int {
        val vShader = compileShader(GLES20.GL_VERTEX_SHADER, vertexSource)
        val fShader = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentSource)
        val program = GLES20.glCreateProgram()
        GLES20.glAttachShader(program, vShader)
        GLES20.glAttachShader(program, fShader)
        GLES20.glLinkProgram(program)
        val linkStatus = IntArray(1)
        GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, linkStatus, 0)
        GLES20.glDeleteShader(vShader)
        GLES20.glDeleteShader(fShader)
        if (linkStatus[0] == 0) {
            val info = GLES20.glGetProgramInfoLog(program)
            GLES20.glDeleteProgram(program)
            error("GL program link failed: $info")
        }
        return program
    }

    private fun compileShader(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        val compiled = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compiled, 0)
        if (compiled[0] == 0) {
            val info = GLES20.glGetShaderInfoLog(shader)
            GLES20.glDeleteShader(shader)
            error("GL shader compile failed: $info")
        }
        return shader
    }
}
