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
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.nio.charset.Charset

class ServiceFragment: Fragment() {
    private val elm = Elm327Manager()
    private lateinit var oilBtn: Button
    private lateinit var udsBtn: Button
    private lateinit var out: TextView
    private lateinit var brandSpinner: Spinner
    private lateinit var actionSpinner: Spinner
    private lateinit var runBtn: Button
    private lateinit var secBtn: Button

    private data class Action(val name:String,val header:String,val req:String,val expect:String?)
    private var items: List<Action> = emptyList()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val v = inflater.inflate(R.layout.fragment_service, container, false)
        oilBtn = v.findViewById(R.id.oilResetBtn); udsBtn = v.findViewById(R.id.udsCustomBtn); out = v.findViewById(R.id.serviceOutput)
        brandSpinner = Spinner(requireContext()); actionSpinner = Spinner(requireContext()); runBtn = Button(requireContext()); secBtn = Button(requireContext())
        runBtn.text = "Run Selected"; secBtn.text = "Security Access (Seed/Key)"
        (v as ViewGroup).addView(brandSpinner); (v as ViewGroup).addView(actionSpinner); (v as ViewGroup).addView(runBtn); (v as ViewGroup).addView(secBtn)

        val brands = listOf("ford.json","gm.json","toyota.json","honda.json","vw.json","bmw.json","chrysler.json","nissan.json","hyundai.json","mercedes.json","psa.json")
        brandSpinner.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, brands)
        brandSpinner.setSelection(0)
        brandSpinner.onItemSelectedListener = object: AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>, v: View?, pos: Int, id: Long) { loadCatalog(brands[pos]) }
            override fun onNothingSelected(p: AdapterView<*>) {}
        }
        runBtn.setOnClickListener { val idx = actionSpinner.selectedItemPosition; if (idx in items.indices) runAction(items[idx]) }
        secBtn.setOnClickListener { doSecurityAccess() }

        oilBtn.setOnClickListener { out.text = "Oil reset is OEM/ECU-specific. Use the brand catalog action if available." }
        udsBtn.setOnClickListener { viewLifecycleOwner.lifecycleScope.launch { elm.initBasic(); elm.send("ATSH7DF", 100); val r = elm.send("0100", 200); out.text = "Custom demo sent. Resp: ${r.take(200)}" } }
        return v
    }

    private fun loadCatalog(assetName: String) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val json = requireContext().assets.open(assetName).use { it.readBytes().toString(Charset.defaultCharset()) }
                val arr = JSONObject(json).getJSONArray("items")
                items = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    Action(o.getString("name"), o.getString("header"), o.getString("request"), if (o.has("expect")) o.getString("expect") else null)
                }
                actionSpinner.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, items.map { it.name })
                if (items.isNotEmpty()) actionSpinner.setSelection(0)
                out.text = "Loaded ${items.size} actions from $assetName"
            } catch (e: Exception) {
                out.text = "Catalog error: ${e.message}"
            }
        }
    }

    private fun successText(a: Action, resp: String): String {
        val clean = resp.uppercase().replace("\r"," ").replace("\n"," ")
        val ok = a.expect?.let { clean.contains(it.uppercase()) } ?: run {
            if (a.req.length < 2) false else {
                val sid = try { a.req.substring(0,2).toInt(16) } catch (_:Exception){ -1 }
                if (sid<0) false else clean.contains("%02X".format(sid+0x40))
            }
        }
        return if (ok) "${a.name}: SUCCESS\n${resp.take(240)}" else "${a.name}: CHECK RESPONSE\n${resp.take(240)}"
    }

    private fun runAction(action: Action) {
        viewLifecycleOwner.lifecycleScope.launch {
            try { elm.initBasic(); elm.send("ATSH${action.header}", 80); val resp = elm.sendAndWait(action.req, 150, 1500); out.text = successText(action, resp) }
            catch (e: Exception) { out.text = "Run error: ${e.message}" }
        }
    }

    private fun doSecurityAccess() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                elm.initBasic(); elm.send("ATSH7E0", 80)
                val seedResp = elm.sendAndWait("2701", 150, 1500)
                val seedHex = seedResp.replace(Regex("[^0-9A-Fa-f]"), "").takeLast(8)
                val seed = com.wrenchley.proscan.core.SecurityAccess.parseHex(seedHex)
                val key = com.wrenchley.proscan.core.SecurityAccess.Xor55.computeKey(seed)
                val keyHex = com.wrenchley.proscan.core.SecurityAccess.hex(key)
                val keyResp = elm.sendAndWait("2702" + keyHex, 150, 1500)
                out.text = "Security Access:\nSeed resp: ${seedResp.take(200)}\nKey sent: $keyHex\nKey resp: ${keyResp.take(200)}"
            } catch (e: Exception) { out.text = "Security Access error: ${e.message}" }
        }
    }
}
