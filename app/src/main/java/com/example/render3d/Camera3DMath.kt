package com.example.render3d

import android.opengl.Matrix
import kotlin.math.cos
import kotlin.math.sin

enum class CameraPreset(val label: String, val distance: Float, val pitchDeg: Float) {
    CLOSE("3D ใกล้", 260f, 34f),
    STANDARD("3D กลาง", 390f, 44f),
    HIGH("3D สูง", 560f, 54f)
}

object Camera3DMath {
    fun computeViewProjMatrix(
        playerX: Float,
        playerY: Float,
        cameraYawRad: Float,
        preset: CameraPreset,
        viewportWidth: Int,
        viewportHeight: Int,
        outViewMatrix: FloatArray,
        outProjMatrix: FloatArray,
        outViewProjMatrix: FloatArray
    ) {
        val w = viewportWidth.coerceAtLeast(1).toFloat()
        val h = viewportHeight.coerceAtLeast(1).toFloat()
        val aspect = w / h

        Matrix.perspectiveM(outProjMatrix, 0, 52f, aspect, 10f, 3400f)

        val pitchRad = Math.toRadians(preset.pitchDeg.toDouble()).toFloat()
        val horizDist = preset.distance * cos(pitchRad)
        val vertDist = preset.distance * sin(pitchRad)

        val targetX = playerX
        val targetY = 26f
        val targetZ = playerY

        val eyeX = targetX - sin(cameraYawRad) * horizDist
        val eyeY = targetY + vertDist
        val eyeZ = targetZ + cos(cameraYawRad) * horizDist

        Matrix.setLookAtM(
            outViewMatrix, 0,
            eyeX, eyeY, eyeZ,
            targetX, targetY, targetZ,
            0f, 1f, 0f
        )
        Matrix.multiplyMM(outViewProjMatrix, 0, outProjMatrix, 0, outViewMatrix, 0)
    }

    fun projectToScreen(
        wx: Float,
        wy: Float,
        wz: Float,
        viewProjMatrix: FloatArray,
        viewportWidth: Float,
        viewportHeight: Float,
        outVec: FloatArray,
        outRes: FloatArray
    ): Boolean {
        outVec[0] = wx
        outVec[1] = wy
        outVec[2] = wz
        outVec[3] = 1f
        Matrix.multiplyMV(outRes, 0, viewProjMatrix, 0, outVec, 0)
        val clipW = outRes[3]
        if (clipW <= 0.01f) return false
        val ndcX = outRes[0] / clipW
        val ndcY = outRes[1] / clipW
        val ndcZ = outRes[2] / clipW
        if (ndcZ < -1f || ndcZ > 1f) return false
        outRes[0] = (ndcX * 0.5f + 0.5f) * viewportWidth
        outRes[1] = (1f - (ndcY * 0.5f + 0.5f)) * viewportHeight
        return true
    }
}
