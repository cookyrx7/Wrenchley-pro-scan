package com.wrenchley.proscan.core

import android.bluetooth.*
import android.content.Context
import java.util.*
import java.util.concurrent.ConcurrentLinkedQueue

class BleTransport(private val context: Context) {
    interface Listener { fun onConnected(); fun onDisconnected(); fun onData(s: String); fun onError(msg: String) }
    private var gatt: BluetoothGatt? = null
    private var rxChar: BluetoothGattCharacteristic? = null
    private var txChar: BluetoothGattCharacteristic? = null
    private var listener: Listener? = null
    private val writeQueue: Queue<ByteArray> = ConcurrentLinkedQueue()

    fun connect(device: BluetoothDevice, listener: Listener) {
        this.listener = listener
        gatt = device.connectGatt(context, false, cb)
        if (gatt == null) listener.onError("GATT connect failed")
    }
    fun disconnect(){ try{gatt?.disconnect()}catch(_:Exception){}; try{gatt?.close()}catch(_:Exception){}; gatt=null }
    fun write(s: String){ val bytes = s.toByteArray(); writeQueue.add(bytes); drainQueue() }
    private fun drainQueue(){ val g=gatt?:return; val tx=txChar?:return; if(writeQueue.isEmpty())return; val next=writeQueue.poll()?:return; tx.value=next; if(!g.writeCharacteristic(tx)){ listener?.onError("BLE write failed") } }
    private val cb = object: BluetoothGattCallback() {
        override fun onConnectionStateChange(g: BluetoothGatt, status: Int, newState: Int) {
            if (newState == BluetoothProfile.STATE_CONNECTED) g.discoverServices() else if (newState == BluetoothProfile.STATE_DISCONNECTED) listener?.onDisconnected()
        }
        override fun onServicesDiscovered(g: BluetoothGatt, status: Int) {
            for (svc in g.services) for (ch in svc.characteristics) {
                val p = ch.properties
                val canNotify = (p and BluetoothGattCharacteristic.PROPERTY_NOTIFY)!=0
                val canWrite = (p and BluetoothGattCharacteristic.PROPERTY_WRITE)!=0 || (p and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE)!=0
                if (canNotify && rxChar==null) rxChar=ch
                if (canWrite && txChar==null) txChar=ch
            }
            if (rxChar!=null) {
                g.setCharacteristicNotification(rxChar, true)
                val desc = rxChar!!.getDescriptor(UUID.fromString("00002902-0000-1000-8000-00805f9b34fb"))
                if (desc!=null) { desc.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE; g.writeDescriptor(desc) }
            }
            if (txChar!=null) listener?.onConnected() else listener?.onError("No writable characteristic")
        }
        override fun onCharacteristicChanged(g: BluetoothGatt, c: BluetoothGattCharacteristic) {
            if (c==rxChar) { val data = c.value ?: return; val s = try { String(data) } catch (_:Exception){ data.joinToString(" "){"%02X".format(it)} }; listener?.onData(s) }
        }
        override fun onCharacteristicWrite(g: BluetoothGatt, c: BluetoothGattCharacteristic, status: Int) { drainQueue() }
    }
}
