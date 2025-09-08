package com.wrenchley.proscan.core

import android.bluetooth.BluetoothDevice
import android.content.Context
import kotlinx.coroutines.*
import java.util.concurrent.atomic.AtomicBoolean

class Elm327Ble(private val context: Context) {
    private val t = BleTransport(context)
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val connected = AtomicBoolean(false)
    private val sb = StringBuilder()
    fun connect(device: BluetoothDevice, onConnected:()->Unit, onError:(String)->Unit) {
        t.connect(device, object: BleTransport.Listener {
            override fun onConnected() { connected.set(true); onConnected() }
            override fun onDisconnected() { connected.set(false) }
            override fun onData(s: String) { synchronized(sb){ sb.append(s) } }
            override fun onError(msg: String) { onError(msg) }
        })
    }
    fun isConnected() = connected.get()
    suspend fun send(cmd: String, waitMs: Long = 200): String = withContext(Dispatchers.IO) {
        synchronized(sb){ sb.setLength(0) }; t.write(cmd + "\r"); delay(waitMs)
        val start = System.currentTimeMillis()
        while (System.currentTimeMillis() - start < 1500) {
            val s = synchronized(sb){ sb.toString() }
            if (s.contains(">")) break; delay(30)
        }
        return@withContext synchronized(sb){ sb.toString() }
    }
    suspend fun initBasic(): String { val r1=send("ATZ",800); val r2=send("ATE0"); val r3=send("ATL0"); val r4=send("ATS0"); val r5=send("ATH1"); return "$r1$r2$r3$r4$r5" }
}
