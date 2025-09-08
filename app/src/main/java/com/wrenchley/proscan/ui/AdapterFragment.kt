package com.wrenchley.proscan.ui

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.wrenchley.proscan.R
import com.wrenchley.proscan.core.Elm327Ble
import com.wrenchley.proscan.core.Elm327Manager
import com.wrenchley.proscan.core.Prefs
import kotlinx.coroutines.launch

class AdapterFragment: Fragment() {
    private val elmClassic = Elm327Manager()
    private var elmBle: Elm327Ble? = null
    private lateinit var useBle: Switch; private lateinit var scanBtn: Button; private lateinit var scanBleBtn: Button
    private lateinit var connectBtn: Button; private lateinit var status: TextView; private lateinit var list: ListView
    private lateinit var runScriptBtn: Button; private lateinit var scriptBox: EditText; private lateinit var use29bit: CheckBox; private lateinit var enableFd: CheckBox
    private val devices = mutableListOf<BluetoothDevice>(); private lateinit var adapter: ArrayAdapter<String>; private var selIndex = -1
    private var bleScanner: BluetoothLeScanner? = null; private val bleResults = mutableMapOf<String,BluetoothDevice>()
    private val bleCallback = object: ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val d = result.device ?: return; val name = d.name ?: ""
            if (!bleResults.containsKey(d.address) && (name.contains("OBD",true) || name.contains("OBDLink",true) || name.contains("MX",true) || name.isNotBlank())) {
                bleResults[d.address]=d; activity?.runOnUiThread { adapter.add("${name}\n${d.address}"); devices.add(d); adapter.notifyDataSetChanged() }
            }
        }
    }
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val v = inflater.inflate(R.layout.fragment_adapter, container, false)
        useBle = v.findViewById(R.id.useBleSwitch); scanBtn = v.findViewById(R.id.scanBtn); scanBleBtn = v.findViewById(R.id.scanBleBtn)
        connectBtn = v.findViewById(R.id.connectBtn); status = v.findViewById(R.id.adapterStatus); list = v.findViewById(R.id.deviceList)
        scriptBox = v.findViewById(R.id.scriptBox); runScriptBtn = v.findViewById(R.id/runScriptBtn); use29bit = v.findViewById(R.id.use29bit); enableFd = v.findViewById(R.id.enableFd)
        adapter = ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, mutableListOf()); list.adapter = adapter
        list.setOnItemClickListener { _,_,pos,_ -> selIndex = pos; Prefs.setLastBt(requireContext(), devices[pos].address) }
        scanBtn.setOnClickListener { scanClassic() }; scanBleBtn.setOnClickListener { scanBle() }; connectBtn.setOnClickListener { connectSelected() }; runScriptBtn.setOnClickListener { runScript() }
        return v
    }
    private fun scanClassic() {
        devices.clear(); adapter.clear()
        val bonded = BluetoothAdapter.getDefaultAdapter()?.bondedDevices ?: emptySet()
        val filtered = bonded.filter { (it.name ?: "").contains("OBD",true) || (it.name ?: "").contains("OBDLink",true) || (it.name ?: "").contains("MX",true) }
        devices.addAll(if (filtered.isNotEmpty()) filtered else bonded); adapter.addAll(devices.map { "${it.name}\n${it.address}" }); adapter.notifyDataSetChanged()
    }
    private fun scanBle() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED) { status.text = "BLE scan permission not granted"; return }
        devices.clear(); adapter.clear(); bleResults.clear()
        val ad = BluetoothAdapter.getDefaultAdapter() ?: run { status.text = "No BT adapter"; return }
        bleScanner = ad.bluetoothLeScanner; bleScanner?.startScan(bleCallback); status.text = "BLE scanning..."
    }
    private fun stopBleScan(){ try{ bleScanner?.stopScan(bleCallback)}catch(_:Exception){} }
    private fun runScript() {
        val script = scriptBox.text?.toString() ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            val out = elmClassic.runAdapterScript(script)
            status.text = out
        }
    }
    private fun connectSelected() {
        val d = devices.getOrNull(selIndex) ?: run { status.text = "Select a device first"; return }
        if (useBle.isChecked) {
            stopBleScan(); elmBle = Elm327Ble(requireContext()); status.text = "Connecting (BLE) to ${d.name}..."
            elmBle?.connect(d, onConnected = { activity?.runOnUiThread { status.text = "BLE Connected to ${d.name}" }; viewLifecycleOwner.lifecycleScope.launch { elmClassic.initBasic() } }, onError = { msg -> activity?.runOnUiThread { status.text = "BLE error: $msg" } })
        } else {
            viewLifecycleOwner.lifecycleScope.launch { status.text = "Connecting (Classic) to ${d.name}..."; val ok = elmClassic.connect(d); status.text = if (ok) "Classic Connected to ${d.name}" else "Connect failed" }
        }
    }
}
