package com.example.render3d

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class MeshBuffer(vertices: FloatArray, indices: ShortArray) {
    val vertexBuffer: FloatBuffer = ByteBuffer
        .allocateDirect(vertices.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(vertices)
            position(0)
        }

    val indexBuffer: ShortBuffer = ByteBuffer
        .allocateDirect(indices.size * 2)
        .order(ByteOrder.nativeOrder())
        .asShortBuffer()
        .apply {
            put(indices)
            position(0)
        }

    val indexCount: Int = indices.size

    fun draw(posAttr: Int, normAttr: Int) {
        vertexBuffer.position(0)
        GLES20.glEnableVertexAttribArray(posAttr)
        GLES20.glVertexAttribPointer(posAttr, 3, GLES20.GL_FLOAT, false, 24, vertexBuffer)

        vertexBuffer.position(3)
        GLES20.glEnableVertexAttribArray(normAttr)
        GLES20.glVertexAttribPointer(normAttr, 3, GLES20.GL_FLOAT, false, 24, vertexBuffer)

        indexBuffer.position(0)
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, indexCount, GLES20.GL_UNSIGNED_SHORT, indexBuffer)
    }
}

object MeshPrimitives {
    fun createUnitCube(): MeshBuffer {
        // 24 vertices (4 per face for crisp flat normals)
        val v = floatArrayOf(
            // +Z front
            -0.5f, -0.5f,  0.5f,  0f,  0f,  1f,
             0.5f, -0.5f,  0.5f,  0f,  0f,  1f,
             0.5f,  0.5f,  0.5f,  0f,  0f,  1f,
            -0.5f,  0.5f,  0.5f,  0f,  0f,  1f,
            // -Z back
             0.5f, -0.5f, -0.5f,  0f,  0f, -1f,
            -0.5f, -0.5f, -0.5f,  0f,  0f, -1f,
            -0.5f,  0.5f, -0.5f,  0f,  0f, -1f,
             0.5f,  0.5f, -0.5f,  0f,  0f, -1f,
            // +Y top
            -0.5f,  0.5f,  0.5f,  0f,  1f,  0f,
             0.5f,  0.5f,  0.5f,  0f,  1f,  0f,
             0.5f,  0.5f, -0.5f,  0f,  1f,  0f,
            -0.5f,  0.5f, -0.5f,  0f,  1f,  0f,
            // -Y bottom
            -0.5f, -0.5f, -0.5f,  0f, -1f,  0f,
             0.5f, -0.5f, -0.5f,  0f, -1f,  0f,
             0.5f, -0.5f,  0.5f,  0f, -1f,  0f,
            -0.5f, -0.5f,  0.5f,  0f, -1f,  0f,
            // +X right
             0.5f, -0.5f,  0.5f,  1f,  0f,  0f,
             0.5f, -0.5f, -0.5f,  1f,  0f,  0f,
             0.5f,  0.5f, -0.5f,  1f,  0f,  0f,
             0.5f,  0.5f,  0.5f,  1f,  0f,  0f,
            // -X left
            -0.5f, -0.5f, -0.5f, -1f,  0f,  0f,
            -0.5f, -0.5f,  0.5f, -1f,  0f,  0f,
            -0.5f,  0.5f,  0.5f, -1f,  0f,  0f,
            -0.5f,  0.5f, -0.5f, -1f,  0f,  0f
        )
        val idx = ShortArray(36)
        for (f in 0 until 6) {
            val base = (f * 4).toShort()
            val o = f * 6
            idx[o] = base
            idx[o + 1] = (base + 1).toShort()
            idx[o + 2] = (base + 2).toShort()
            idx[o + 3] = base
            idx[o + 4] = (base + 2).toShort()
            idx[o + 5] = (base + 3).toShort()
        }
        return MeshBuffer(v, idx)
    }

    fun createSphere(stacks: Int = 10, slices: Int = 14): MeshBuffer {
        val verts = ArrayList<Float>()
        val inds = ArrayList<Short>()
        for (i in 0..stacks) {
            val phi = PI * i / stacks
            val sinPhi = sin(phi).toFloat()
            val cosPhi = cos(phi).toFloat()
            for (j in 0..slices) {
                val theta = 2.0 * PI * j / slices
                val x = (cos(theta) * sinPhi).toFloat()
                val y = cosPhi
                val z = (sin(theta) * sinPhi).toFloat()
                verts.add(x)
                verts.add(y)
                verts.add(z)
                verts.add(x)
                verts.add(y)
                verts.add(z)
            }
        }
        for (i in 0 until stacks) {
            for (j in 0 until slices) {
                val first = (i * (slices + 1) + j).toShort()
                val second = (first + slices + 1).toShort()
                inds.add(first)
                inds.add((first + 1).toShort())
                inds.add(second)
                inds.add(second)
                inds.add((first + 1).toShort())
                inds.add((second + 1).toShort())
            }
        }
        return MeshBuffer(verts.toFloatArray(), inds.toShortArray())
    }

    fun createCone(segments: Int = 12): MeshBuffer {
        val verts = ArrayList<Float>()
        val inds = ArrayList<Short>()
        // Apex at (0, 1, 0), base at y = 0, radius = 1
        val slope = 1f / sqrt(2f)
        for (i in 0 until segments) {
            val a1 = (2.0 * PI * i / segments).toFloat()
            val a2 = (2.0 * PI * (i + 1) / segments).toFloat()
            val x1 = cos(a1)
            val z1 = sin(a1)
            val x2 = cos(a2)
            val z2 = sin(a2)
            val midA = (a1 + a2) * 0.5f
            val nx = cos(midA) * slope
            val nz = sin(midA) * slope

            val baseIdx = (verts.size / 6).toShort()
            verts.addAll(listOf(0f, 1f, 0f, nx, slope, nz))
            verts.addAll(listOf(x2, 0f, z2, x2 * slope, slope, z2 * slope))
            verts.addAll(listOf(x1, 0f, z1, x1 * slope, slope, z1 * slope))
            inds.add(baseIdx)
            inds.add((baseIdx + 1).toShort())
            inds.add((baseIdx + 2).toShort())
        }
        // Bottom cap
        val centerIdx = (verts.size / 6).toShort()
        verts.addAll(listOf(0f, 0f, 0f, 0f, -1f, 0f))
        for (i in 0..segments) {
            val a = (2.0 * PI * i / segments).toFloat()
            verts.addAll(listOf(cos(a), 0f, sin(a), 0f, -1f, 0f))
        }
        for (i in 1..segments) {
            inds.add(centerIdx)
            inds.add((centerIdx + i).toShort())
            inds.add((centerIdx + i + 1).toShort())
        }
        return MeshBuffer(verts.toFloatArray(), inds.toShortArray())
    }

    fun createCylinder(segments: Int = 12): MeshBuffer {
        val verts = ArrayList<Float>()
        val inds = ArrayList<Short>()
        for (i in 0..segments) {
            val a = (2.0 * PI * i / segments).toFloat()
            val x = cos(a)
            val z = sin(a)
            verts.addAll(listOf(x, 0.5f, z, x, 0f, z))
            verts.addAll(listOf(x, -0.5f, z, x, 0f, z))
        }
        for (i in 0 until segments) {
            val top1 = (i * 2).toShort()
            val bot1 = (top1 + 1).toShort()
            val top2 = (top1 + 2).toShort()
            val bot2 = (top1 + 3).toShort()
            inds.addAll(listOf(top1, top2, bot1, top2, bot2, bot1))
        }
        // Top & bottom caps
        val topCenter = (verts.size / 6).toShort()
        verts.addAll(listOf(0f, 0.5f, 0f, 0f, 1f, 0f))
        for (i in 0..segments) {
            val a = (2.0 * PI * i / segments).toFloat()
            verts.addAll(listOf(cos(a), 0.5f, sin(a), 0f, 1f, 0f))
        }
        for (i in 1..segments) {
            inds.addAll(listOf(topCenter, (topCenter + i + 1).toShort(), (topCenter + i).toShort()))
        }
        return MeshBuffer(verts.toFloatArray(), inds.toShortArray())
    }

    fun createDisc(segments: Int = 24): MeshBuffer {
        val verts = ArrayList<Float>()
        val inds = ArrayList<Short>()
        verts.addAll(listOf(0f, 0f, 0f, 0f, 1f, 0f))
        for (i in 0..segments) {
            val a = (2.0 * PI * i / segments).toFloat()
            verts.addAll(listOf(cos(a), 0f, sin(a), 0f, 1f, 0f))
        }
        for (i in 1..segments) {
            inds.addAll(listOf(0.toShort(), (i + 1).toShort(), i.toShort()))
        }
        return MeshBuffer(verts.toFloatArray(), inds.toShortArray())
    }

    fun createRing(innerRatio: Float = 0.78f, segments: Int = 28): MeshBuffer {
        val verts = ArrayList<Float>()
        val inds = ArrayList<Short>()
        for (i in 0..segments) {
            val a = (2.0 * PI * i / segments).toFloat()
            val cx = cos(a)
            val cz = sin(a)
            verts.addAll(listOf(cx, 0f, cz, 0f, 1f, 0f))
            verts.addAll(listOf(cx * innerRatio, 0f, cz * innerRatio, 0f, 1f, 0f))
        }
        for (i in 0 until segments) {
            val o1 = (i * 2).toShort()
            val i1 = (o1 + 1).toShort()
            val o2 = (o1 + 2).toShort()
            val i2 = (o1 + 3).toShort()
            inds.addAll(listOf(o1, i1, o2, o2, i1, i2))
        }
        return MeshBuffer(verts.toFloatArray(), inds.toShortArray())
    }

    fun createSlashArc(sweepDeg: Float = 130f, innerRatio: Float = 0.55f, segments: Int = 18): MeshBuffer {
        val verts = ArrayList<Float>()
        val inds = ArrayList<Short>()
        val startRad = Math.toRadians((-sweepDeg * 0.5f).toDouble()).toFloat()
        val endRad = Math.toRadians((sweepDeg * 0.5f).toDouble()).toFloat()
        for (i in 0..segments) {
            val t = i.toFloat() / segments
            val a = startRad + (endRad - startRad) * t
            val cx = cos(a)
            val cz = sin(a)
            verts.addAll(listOf(cx, 0f, cz, 0f, 1f, 0f))
            verts.addAll(listOf(cx * innerRatio, 0f, cz * innerRatio, 0f, 1f, 0f))
        }
        for (i in 0 until segments) {
            val o1 = (i * 2).toShort()
            val i1 = (o1 + 1).toShort()
            val o2 = (o1 + 2).toShort()
            val i2 = (o1 + 3).toShort()
            inds.addAll(listOf(o1, i1, o2, o2, i1, i2))
        }
        return MeshBuffer(verts.toFloatArray(), inds.toShortArray())
    }

    fun createOctahedron(): MeshBuffer {
        val top = floatArrayOf(0f, 1f, 0f)
        val bot = floatArrayOf(0f, -1f, 0f)
        val p = arrayOf(
            floatArrayOf(1f, 0f, 0f),
            floatArrayOf(0f, 0f, 1f),
            floatArrayOf(-1f, 0f, 0f),
            floatArrayOf(0f, 0f, -1f)
        )
        val verts = ArrayList<Float>()
        val inds = ArrayList<Short>()

        fun addTri(a: FloatArray, b: FloatArray, c: FloatArray) {
            val ux = b[0] - a[0]; val uy = b[1] - a[1]; val uz = b[2] - a[2]
            val vx = c[0] - a[0]; val vy = c[1] - a[1]; val vz = c[2] - a[2]
            var nx = uy * vz - uz * vy
            var ny = uz * vx - ux * vz
            var nz = ux * vy - uy * vx
            val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(0.001f)
            nx /= len; ny /= len; nz /= len
            val idx = (verts.size / 6).toShort()
            verts.addAll(listOf(a[0], a[1], a[2], nx, ny, nz))
            verts.addAll(listOf(b[0], b[1], b[2], nx, ny, nz))
            verts.addAll(listOf(c[0], c[1], c[2], nx, ny, nz))
            inds.addAll(listOf(idx, (idx + 1).toShort(), (idx + 2).toShort()))
        }

        for (i in 0..3) {
            val n = (i + 1) % 4
            addTri(top, p[n], p[i])
            addTri(bot, p[i], p[n])
        }
        return MeshBuffer(verts.toFloatArray(), inds.toShortArray())
    }
}
