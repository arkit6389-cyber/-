package com.example.render3d

import android.opengl.GLES20

class ShaderProgram {
    val programId: Int
    val aPosition: Int
    val aNormal: Int
    val uMVPMatrix: Int
    val uModelMatrix: Int
    val uColor: Int
    val uEmissive: Int
    val uFogColor: Int
    val uCameraPos: Int

    init {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER)
        programId = GLES20.glCreateProgram().also { prog ->
            GLES20.glAttachShader(prog, vs)
            GLES20.glAttachShader(prog, fs)
            GLES20.glLinkProgram(prog)
        }
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)

        aPosition = GLES20.glGetAttribLocation(programId, "aPosition")
        aNormal = GLES20.glGetAttribLocation(programId, "aNormal")
        uMVPMatrix = GLES20.glGetUniformLocation(programId, "uMVPMatrix")
        uModelMatrix = GLES20.glGetUniformLocation(programId, "uModelMatrix")
        uColor = GLES20.glGetUniformLocation(programId, "uColor")
        uEmissive = GLES20.glGetUniformLocation(programId, "uEmissive")
        uFogColor = GLES20.glGetUniformLocation(programId, "uFogColor")
        uCameraPos = GLES20.glGetUniformLocation(programId, "uCameraPos")
    }

    private fun compileShader(type: Int, code: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, code)
        GLES20.glCompileShader(shader)
        return shader
    }

    companion object {
        private const val VERTEX_SHADER = """
            uniform mat4 uMVPMatrix;
            uniform mat4 uModelMatrix;
            attribute vec4 aPosition;
            attribute vec3 aNormal;
            varying vec3 vWorldPos;
            varying vec3 vWorldNormal;
            void main() {
                vec4 wp = uModelMatrix * aPosition;
                vWorldPos = wp.xyz;
                vWorldNormal = normalize(mat3(uModelMatrix) * aNormal);
                gl_Position = uMVPMatrix * aPosition;
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec4 uColor;
            uniform float uEmissive;
            uniform vec3 uFogColor;
            uniform vec3 uCameraPos;
            varying vec3 vWorldPos;
            varying vec3 vWorldNormal;
            void main() {
                vec3 n = normalize(vWorldNormal);
                vec3 lightDir = normalize(vec3(0.45, 0.82, 0.35));
                float diff = max(dot(n, lightDir), 0.0);
                float hemi = 0.42 + 0.16 * n.y;
                float lit = min(1.25, hemi + diff * 0.65);
                vec3 baseCol = uColor.rgb * mix(lit, 1.0, uEmissive);
                float dist = distance(vWorldPos, uCameraPos);
                float fogFactor = clamp((dist - 750.0) / 1550.0, 0.0, 0.88);
                vec3 finalCol = mix(baseCol, uFogColor, fogFactor);
                gl_FragColor = vec4(finalCol, uColor.a);
            }
        """
    }
}
