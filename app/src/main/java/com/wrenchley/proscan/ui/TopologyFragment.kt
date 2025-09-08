package com.wrenchley.proscan.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.wrenchley.proscan.R
import com.wrenchley.proscan.core.Elm327Manager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class TopologyFragment: Fragment() {
    private val elm = Elm327Manager()
    private lateinit var list: ListView; private lateinit var scanBtn: Button; private lateinit var hint: TextView
    private lateinit var adapter: ArrayAdapter<String>

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val v = inflater.inflate(R.layout.fragment_topology, container, false)
        list = v.findViewById(R.id.topologyList); scanBtn = v.findViewById(R.id.scanTopologyBtn); hint = v.findViewById(R.id.topologyHint)
        adapter = ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, mutableListOf()); list.adapter = adapter
        scanBtn.setOnClickListener { scanTopology() }
        return v
    }
    private fun addLine(s: String) { activity?.runOnUiThread { adapter.add(s); adapter.notifyDataSetChanged() } }
    private fun scanTopology() {
        adapter.clear()
        viewLifecycleOwner.lifecycleScope.launch {
            elm.initBasic()
            val base = 0x7E0
            for (i in 0..0xF) {
                val header = base + i
                elm.send("ATSH%03X".format(header), 80)
                val r1 = elm.send("0100", 150); val r2 = elm.send("22F190", 220)
                val ok1 = !(r1.contains("NO", true) || r1.isBlank()); val ok2 = !(r2.contains("NO", true) || r2.isBlank())
                val rid = com.wrenchley.proscan.core.EcuLookup.inferResponseId(header)
                val pair = if (rid != null) "  Resp: 0x%03X".format(rid) else ""
                addLine("%s (0x%03X)%s  OBD:%s  UDS:%s".format(com.wrenchley.proscan.core.EcuLookup.nameFor(header), header, pair, if (ok1) "✓" else "—", if (ok2) "✓" else "—"))
                delay(40)
            }
            elm.send("ATSH7DF", 50)
        }
    }
}
