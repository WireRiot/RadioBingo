package com.wireriot.radiobingo

/** Reads a live AAC stream and hands decoded 16 kHz mono PCM to [run]'s callback. */
class StreamDecoder(private val url: String) {
    fun run(deadlineMs: Long, stop: () -> Boolean, onPcm: (ShortArray, Int, Int) -> Unit) {
        // TODO: open url, parse ADTS frames, decode with MediaCodec, resample, call onPcm
    }
}
