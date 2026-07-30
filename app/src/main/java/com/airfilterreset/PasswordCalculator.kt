package com.airfilterreset

import java.security.MessageDigest

class PasswordCalculator {

    fun calculatePassword(uidHex: String): String {
        if (uidHex.length != 14) return ""

        val uidBytes = uidHex.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        val hashBytes = MessageDigest.getInstance("SHA-1").digest(uidBytes)

        val firstByteDecimal = hashBytes[0].toUByte().toInt()
        val index1 = firstByteDecimal % 20
        val index2 = (firstByteDecimal + 5) % 20
        val index3 = (firstByteDecimal + 13) % 20
        val index4 = (firstByteDecimal + 17) % 20

        val pwdBytes = byteArrayOf(
            hashBytes[index3],
            hashBytes[index2],
            hashBytes[index1],
            hashBytes[index4]
        )

        return pwdBytes.joinToString("") { "%02X".format(it) }
    }

    fun generateResetCommand(uidHex: String): String {
        val password = calculatePassword(uidHex)
        if (password.length != 8) return ""
        return "1B${password},3008,A20800000000"
    }
}
