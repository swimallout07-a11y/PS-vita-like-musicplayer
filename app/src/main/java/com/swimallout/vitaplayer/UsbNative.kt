package com.swimallout.vitaplayer

/** ネイティブ (usbaudio.cpp) への入口。 */
object UsbNative {
    private var loaded = false
    fun ensureLoaded(): Boolean {
        if (!loaded) {
            loaded = try { System.loadLibrary("usbaudio"); true } catch (e: Throwable) { false }
        }
        return loaded
    }

    external fun nOpen(fd: Int, ep: Int, maxPacket: Int, interval: Int, rate: Int, frameBytes: Int, ringMs: Int): Long
    external fun nWrite(h: Long, data: ByteArray, off: Int, len: Int): Int
    external fun nFree(h: Long): Int
    external fun nBuffered(h: Long): Int
    external fun nPaused(h: Long, paused: Boolean)
    external fun nFlush(h: Long)
    external fun nPlayed(h: Long): Long
    external fun nDead(h: Long): Boolean
    external fun nStats(h: Long): LongArray
    external fun nClose(h: Long)
}
