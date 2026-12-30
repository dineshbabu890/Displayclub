package com.dinesh.foldcolorlab.color

/**
 * Serializes a column-major [ColorMatrix4x4] into SurfaceFlinger transaction 1015 payloads
 * and copyable `service call SurfaceFlinger 1015 ...` shell commands.
 */
object SurfaceFlingerPayload {

    const val INTERFACE_TOKEN = "android.ui.ISurfaceComposer"
    const val TX_SET_COLOR_MATRIX = 1015

    fun toPayloadFloats(matrix: ColorMatrix4x4, mode: PayloadMode): FloatArray = when (mode) {
        PayloadMode.MAT4_16_COL_MAJOR -> matrix.m.copyOf()
        PayloadMode.MAT3X4_12_COL_MAJOR -> floatArrayOf(
            // Column 0 (R basis)
            matrix.m[0], matrix.m[1], matrix.m[2],
            // Column 1 (G basis)
            matrix.m[4], matrix.m[5], matrix.m[6],
            // Column 2 (B basis)
            matrix.m[8], matrix.m[9], matrix.m[10],
            // Column 3 (Translation offset)
            matrix.m[12], matrix.m[13], matrix.m[14]
        )
    }

    fun buildServiceCallCommand(
        matrix: ColorMatrix4x4?,
        mode: PayloadMode,
        wrapWithSu: Boolean = true
    ): String {
        val inner = if (matrix == null) {
            "service call SurfaceFlinger $TX_SET_COLOR_MATRIX i32 0"
        } else {
            val floats = toPayloadFloats(matrix, mode)
            val floatArgs = floats.joinToString(" ") { "f %.6f".format(java.util.Locale.US, it) }
            "service call SurfaceFlinger $TX_SET_COLOR_MATRIX i32 1 $floatArgs"
        }
        return if (wrapWithSu) "su -c '$inner'" else inner
    }
}
