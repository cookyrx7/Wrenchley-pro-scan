package com.wrenchley.proscan.core

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import kotlinx.coroutines.*
import java.io.IOException
import java.util.*

class Elm327Manager {
    private val sppUUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    private val adapter: BluetoothAdapter? = BluetoothAdapter.getDefaultAdapter()
    private var socket: BluetoothSocket? = null

    fun bondedDevices(): Set<BluetoothDevice> = adapter?.bondedDevices ?: emptySet()

    suspend fun connect(device: BluetoothDevice): Boolean = withContext(Dispatchers.IO) {
        try { socket?.close() } catch (_: Exception) {}
        return@withContext try {
            val s = device.createRfcommSocketToServiceRecord(sppUUID)
            adapter?.cancelDiscovery(); s.connect(); socket = s; true
        } catch (e: IOException) { socket = null; false }
    }

    suspend fun send(cmd: String, waitMs: Long = 200): String = withContext(Dispatchers.IO) {
        val s = socket ?: return@withContext "ERR: not connected"
        s.outputStream.write((cmd + "\r").toByteArray()); s.outputStream.flush()
        delay(waitMs); val buf = ByteArray(8192); val n = s.inputStream.read(buf)
        if (n > 0) String(buf, 0, n) else ""
    }

    @Volatile private var lastResp: String = ""
    private fun readUntilPrompt(timeoutMs: Long = 1200): String {
        val s = socket ?: return ""
        val start = System.currentTimeMillis(); val buf = ByteArray(8192); val sb = StringBuilder()
        try {
            while (System.currentTimeMillis() - start < timeoutMs) {
                if (s.inputStream.available() > 0) {
                    val n = s.inputStream.read(buf); if (n > 0) sb.append(String(buf,0,n))
                    if (sb.contains(">")) break
                } else Thread.sleep(20)
            }
        } catch (_: Exception) {}
        val out = sb.toString(); lastResp = out; return out
    }
    suspend fun sendAndWait(cmd: String, waitMs: Long = 200, promptMs: Long = 1200): String = withContext(Dispatchers.IO) {
        val s = socket ?: return@withContext "ERR: not connected"
        s.outputStream.write((cmd + "\r").toByteArray()); s.outputStream.flush(); delay(waitMs); readUntilPrompt(promptMs)
    }

    suspend fun initBasic(): String {
        val r1 = send("ATZ", 800); val r2 = send("ATE0"); val r3 = send("ATL0"); val r4 = send("ATS0"); val r5 = send("ATH1")
        return "$r1$r2$r3$r4$r5"
    }
    suspend fun readVin(): String = send("0902", 400)
    suspend fun readVinMulti(): String {
        var resp = sendAndWait("0902", 200, 1500)
        if (resp.contains("49 02", true)) return resp
        for (h in 0x7E0..0x7EF) {
            send("ATSH%03X".format(h), 60); resp = sendAndWait("0902", 120, 1500)
            if (resp.contains("49 02", true)) return resp
        }
        send("ATSH7DF",60); return resp
    }

    suspend fun readPid(pidHex: String): String {
        val cmd = "01$pidHex"
        return sendAndWait(cmd, 120, 1200)
    }

    suspend fun runAdapterScript(script: String): String = withContext(Dispatchers.IO) {
        val lines = script.replace("\r","").split("\n").map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }
        val sb = StringBuilder()
        for (cmd in lines) {
            val resp = sendAndWait(cmd, 120, 1200)
            sb.append(cmd).append(" -> ").append(resp.replace("\r"," ").replace("\n"," ").take(120)).append("\n")
        }
        return@withContext sb.toString()
    }

    fun close() { try { socket?.close() } catch (_: Exception) {} }
}
