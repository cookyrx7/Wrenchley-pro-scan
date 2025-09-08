package com.wrenchley.proscan.core
object SecurityAccess {
    interface Algo { fun computeKey(seed: ByteArray): ByteArray; val name: String }
    object Xor55: Algo { override val name = "XOR 0x55 (demo)"; override fun computeKey(seed: ByteArray): ByteArray = seed.map { (it.toInt() xor 0x55).toByte() }.toByteArray() }
    val algos: List<Algo> = listOf(Xor55)
    fun hex(bytes: ByteArray): String = bytes.joinToString("") { "%02X".format(it) }
    fun parseHex(s: String): ByteArray = s.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
}
