package com.airfilterreset

import android.nfc.NfcException
import android.nfc.Tag
import android.nfc.tech.NfcA
import android.content.Context
import android.util.Log
import java.io.IOException

class NfcHelper(private val tag: Tag, private val context: Context) {

    private val TAG = "NfcHelper"

    fun sendResetCommand(passwordHex: String): Boolean {
        var nfcA: NfcA? = null
        try {
            nfcA = NfcA.get(tag)
            nfcA?.connect()

            Log.d(TAG, "已连接 NFC 标签: ${tag.techList?.joinToString(", ")}")

            val manufacturerInfo = nfcA?.manufacturerCode?.let { decodeManufacturerCode(it) }
            Log.d(TAG, "制造商码: ${manufacturerInfo}")

            val authSuccess = authenticateTag(nfcA, passwordHex)
            if (!authSuccess) {
                Log.e(TAG, "密码认证失败")
                return false
            }

            val blockData = hexStringToByteArray("000000000000000000000000")
            val writeSuccess1 = writeBlock(nfcA, 8, blockData.take(6).toByteArray())
            val writeSuccess2 = writeBlock(nfcA, 9, blockData.takeLast(6).toByteArray())

            val lifeData = hexStringToByteArray("A20800000000")
            val writeSuccess3 = writeBlock(nfcA, 8, lifeData.take(6).toByteArray())
            val writeSuccess4 = writeBlock(nfcA, 9, lifeData.takeLast(6).toByteArray())

            return writeSuccess1 && writeSuccess2 && writeSuccess3 && writeSuccess4

        } catch (e: IOException) {
            Log.e(TAG, "NFC 通信失败", e)
            return false
        } catch (e: NfcException) {
            Log.e(TAG, "NFC 异常", e)
            return false
        } catch (e: Exception) {
            Log.e(TAG, "未知错误", e)
            return false
        } finally {
            try { nfcA?.close() } catch (_: IOException) {}
        }
    }

    private fun authenticateTag(nfcA: NfcA, passwordHex: String): Boolean {
        try {
            val testBlock = nfcA.transceive(
                hexStringToByteArray("0118${passwordHex},3008,A20800000000")
            )
            return testBlock != null && testBlock.isNotEmpty()
        } catch (e: Exception) {
            return false
        }
    }

    private fun writeBlock(nfcA: NfcA, blockNum: Int, data: ByteArray): Boolean {
        try {
            val blockHex = data.joinToString("") { "%02X".format(it) }
            val cmd = hexStringToByteArray("FF82${blockNum.toString(16).padStart(2, '0')}${blockHex.substring(0, 8)}${passwordHex}")
            val response = nfcA.transceive(cmd)
            return response != null && response.size > 0
        } catch (e: Exception) {
            return false
        }
    }

    private fun hexStringToByteArray(hex: String): ByteArray {
        return hex.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
    }

    private fun decodeManufacturerCode(code: Int): String {
        return when (code) {
            0x00 -> "Unknown"
            0x04 -> "NXP Semiconductors"
            0x12 -> "SMARTRON gGmbH"
            0x4F -> "ST Microelectronics"
            0xA1 -> "TaggyTech"
            0xAA -> "MPEX S.R.L."
            0xBB -> "SHENZHEN GDEing Tech"
            0xCC -> "NXP Semiconductors, Inc"
            0xDD -> "IcLink (NXP, Fujitsu, MIFARE)"
            else -> "Code $code"
        }
    }
}
