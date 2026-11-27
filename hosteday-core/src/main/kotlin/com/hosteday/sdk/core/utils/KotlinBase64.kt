package com.hosteday.sdk.core.utils

object KotlinBase64 {
    private const val ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"

    fun encode(bytes: ByteArray): String {
        val sb = StringBuilder((bytes.size * 4 / 3) + 4)
        var i = 0
        while (i < bytes.size) {
            val b1 = bytes[i++].toInt() and 0xFF
            val b2 = if (i < bytes.size) bytes[i++].toInt() and 0xFF else -1
            val b3 = if (i < bytes.size) bytes[i++].toInt() and 0xFF else -1

            val c1 = b1 shr 2
            val c2 = ((b1 and 0x3) shl 4) or (if (b2 != -1) b2 shr 4 else 0)
            val c3 = if (b2 != -1) ((b2 and 0xF) shl 2) or (if (b3 != -1) b3 shr 6 else 0) else -1
            val c4 = if (b3 != -1) b3 and 0x3F else -1

            sb.append(ALPHABET[c1])
            sb.append(ALPHABET[c2])
            sb.append(if (c3 != -1) ALPHABET[c3] else '=')
            sb.append(if (c4 != -1) ALPHABET[c4] else '=')
        }
        return sb.toString()
    }
}
