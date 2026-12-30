package com.dinesh.foldcolorlab.color

import kotlinx.serialization.Serializable

@Serializable
enum class PayloadMode(val label: String, val floatCount: Int) {
    MAT4_16_COL_MAJOR("mat4 (16 floats, AOSP default)", 16),
    MAT3X4_12_COL_MAJOR("mat3x4 (12 floats, compat)", 12)
}

@Serializable
enum class LuminanceMode(val label: String, val r: Float, val g: Float, val b: Float) {
    REC_709("Rec. 709", 0.2126f, 0.7152f, 0.0722f),
    EQUAL("Equal 1/3", 1f / 3f, 1f / 3f, 1f / 3f)
}

@Serializable
data class ColorCalibrationParams(
    val colorTemperatureK: Float = 6500f,
    val coolAmplification: Float = 2.5f,
    val redGain: Float = 1f,
    val greenGain: Float = 1f,
    val blueGain: Float = 1f,
    // 3x3 cross-channel mixer off-diagonal crosstalk terms
    val rFromG: Float = 0f,
    val rFromB: Float = 0f,
    val gFromR: Float = 0f,
    val gFromB: Float = 0f,
    val bFromR: Float = 0f,
    val bFromG: Float = 0f,
    // Saturation & luminance weights
    val saturation: Float = 1f,
    val luminanceMode: LuminanceMode = LuminanceMode.REC_709,
    // Contrast & black-floor offsets
    val contrast: Float = 1f,
    val lockBlackFloor: Boolean = true,
    val redOffset: Float = 0f,
    val greenOffset: Float = 0f,
    val blueOffset: Float = 0f,
    // Optional raw 4x4 override (column-major, 16 floats)
    val useRawMatrix: Boolean = false,
    val rawMatrix: List<Float>? = null,
    // True when bypassing SurfaceFlinger 1015 entirely (i32 0)
    val isStockBypass: Boolean = false
)

/**
 * Immutable 4x4 column-major color matrix: index = col * 4 + row.
 * Applied to column vector [R, G, B, 1]^T.
 */
data class ColorMatrix4x4(val m: FloatArray) {
    init {
        require(m.size == 16) { "ColorMatrix4x4 requires exactly 16 elements, got ${m.size}" }
    }

    operator fun get(row: Int, col: Int): Float = m[col * 4 + row]

    fun multiply(other: ColorMatrix4x4): ColorMatrix4x4 {
        val out = FloatArray(16)
        for (col in 0 until 4) {
            for (row in 0 until 4) {
                var sum = 0f
                for (k in 0 until 4) {
                    sum += this[row, k] * other[k, col]
                }
                out[col * 4 + row] = sum
            }
        }
        return ColorMatrix4x4(out)
    }

    fun transformRgb(r: Float, g: Float, b: Float): Triple<Float, Float, Float> {
        val nr = this[0, 0] * r + this[0, 1] * g + this[0, 2] * b + this[0, 3]
        val ng = this[1, 0] * r + this[1, 1] * g + this[1, 2] * b + this[1, 3]
        val nb = this[2, 0] * r + this[2, 1] * g + this[2, 2] * b + this[2, 3]
        return Triple(nr, ng, nb)
    }

    fun toFloatList(): List<Float> = m.toList()

    fun isFinite(): Boolean = m.all { it.isFinite() }

    fun toComposeColorMatrixValues(): FloatArray = floatArrayOf(
        // Row 0 (R) in Android ColorMatrix 4x5 row-major order (offset scaled 0..255)
        this[0, 0], this[0, 1], this[0, 2], 0f, this[0, 3] * 255f,
        // Row 1 (G)
        this[1, 0], this[1, 1], this[1, 2], 0f, this[1, 3] * 255f,
        // Row 2 (B)
        this[2, 0], this[2, 1], this[2, 2], 0f, this[2, 3] * 255f,
        // Row 3 (A)
        0f, 0f, 0f, 1f, 0f
    )

    override fun equals(other: Any?): Boolean = other is ColorMatrix4x4 && m.contentEquals(other.m)
    override fun hashCode(): Int = m.contentHashCode()

    companion object {
        val IDENTITY = ColorMatrix4x4(
            floatArrayOf(
                1f, 0f, 0f, 0f,
                0f, 1f, 0f, 0f,
                0f, 0f, 1f, 0f,
                0f, 0f, 0f, 1f
            )
        )

        fun fromRowMajor(rows: FloatArray): ColorMatrix4x4 {
            require(rows.size == 16) { "Expected 16 floats" }
            val colMajor = FloatArray(16)
            for (row in 0 until 4) {
                for (col in 0 until 4) {
                    colMajor[col * 4 + row] = rows[row * 4 + col]
                }
            }
            return ColorMatrix4x4(colMajor)
        }

        fun fromListOrIdentity(values: List<Float>?): ColorMatrix4x4 {
            if (values == null || values.size != 16) return IDENTITY
            return ColorMatrix4x4(values.toFloatArray())
        }
    }
}
