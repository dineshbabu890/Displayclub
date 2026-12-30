package com.dinesh.foldcolorlab.root

import android.annotation.SuppressLint
import android.content.Intent
import android.os.IBinder
import android.os.Parcel
import android.os.Process
import com.dinesh.foldcolorlab.color.ColorMatrix4x4
import com.dinesh.foldcolorlab.color.PayloadMode
import com.dinesh.foldcolorlab.color.SurfaceFlingerPayload
import com.topjohnwu.superuser.ipc.RootService
import java.io.BufferedReader
import java.io.InputStreamReader

/**
 * Runs inside the libsu root daemon process so SurfaceFlinger Binder transaction 1015
 * executes at native IPC speed without spawning a shell subprocess per frame.
 */
class SurfaceFlingerRootService : RootService() {

    private var cachedSurfaceFlinger: IBinder? = null

    private fun getSurfaceFlinger(): IBinder? {
        val current = cachedSurfaceFlinger
        if (current != null && current.isBinderAlive) return current
        return try {
            @SuppressLint("PrivateApi")
            val smClass = Class.forName("android.os.ServiceManager")
            val getService = smClass.getMethod("getService", String::class.java)
            val binder = getService.invoke(null, "SurfaceFlinger") as? IBinder
            cachedSurfaceFlinger = binder
            binder
        } catch (_: Throwable) {
            null
        }
    }

    private val binder = object : ISurfaceFlingerControl.Stub() {
        override fun applyColorMatrix(matrix: FloatArray, modeOrdinal: Int): Boolean {
            if (matrix.size != 16) return false
            val sf = getSurfaceFlinger() ?: return false
            val mode = PayloadMode.entries.getOrElse(modeOrdinal) { PayloadMode.MAT4_16_COL_MAJOR }
            val payload = SurfaceFlingerPayload.toPayloadFloats(ColorMatrix4x4(matrix), mode)
            val data = Parcel.obtain()
            val reply = Parcel.obtain()
            return try {
                data.writeInterfaceToken(SurfaceFlingerPayload.INTERFACE_TOKEN)
                data.writeInt(1)
                for (value in payload) {
                    data.writeFloat(value)
                }
                sf.transact(SurfaceFlingerPayload.TX_SET_COLOR_MATRIX, data, reply, 0)
            } catch (_: Throwable) {
                false
            } finally {
                reply.recycle()
                data.recycle()
            }
        }

        override fun clearColorMatrix(): Boolean {
            val sf = getSurfaceFlinger() ?: return false
            val data = Parcel.obtain()
            val reply = Parcel.obtain()
            return try {
                data.writeInterfaceToken(SurfaceFlingerPayload.INTERFACE_TOKEN)
                data.writeInt(0)
                sf.transact(SurfaceFlingerPayload.TX_SET_COLOR_MATRIX, data, reply, 0)
            } catch (_: Throwable) {
                false
            } finally {
                reply.recycle()
                data.recycle()
            }
        }

        override fun executeRootShell(command: String): String {
            return try {
                val proc = ProcessBuilder("sh", "-c", command)
                    .redirectErrorStream(true)
                    .start()
                val output = BufferedReader(InputStreamReader(proc.inputStream)).use { it.readText() }
                proc.waitFor()
                output.trim()
            } catch (t: Throwable) {
                "ERR: ${t.message}"
            }
        }

        override fun getUid(): Int = Process.myUid()
    }

    override fun onBind(intent: Intent): IBinder = binder
}
