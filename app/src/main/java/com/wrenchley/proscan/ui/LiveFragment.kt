package com.wrenchley.proscan.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.wrenchley.proscan.R
import com.wrenchley.proscan.core.Elm327Manager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class LiveFragment: Fragment() {
    private val elm = Elm327Manager()
    private lateinit var startBtn: Button
    private lateinit var stopBtn: Button
    private lateinit var out: TextView
    private lateinit var gRpm: ProgressBar; private lateinit var vRpm: TextView
    private lateinit var gSpd: ProgressBar; private lateinit var vSpd: TextView
    private lateinit var gEct: ProgressBar; private lateinit var vEct: TextView
    private lateinit var gBoost: ProgressBar; private lateinit var vBoost: TextView
    private lateinit var gMaf: ProgressBar; private lateinit var vMaf: TextView
    private lateinit var gBat: ProgressBar; private lateinit var vBat: TextView
    private lateinit var gStft: ProgressBar; private lateinit var vStft: TextView
    private lateinit var gLtft: ProgressBar; private lateinit var vLtft: TextView
    private lateinit var gLambda: ProgressBar; private lateinit var vLambda: TextView
    private var job: Job? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val v = inflater.inflate(R.layout.fragment_live, container, false)
        startBtn = v.findViewById(R.id.startLiveBtn); stopBtn = v.findViewById(R.id.stopLiveBtn); out = v.findViewById(R.id.liveOutput)
        gRpm = v.findViewById(R.id.gaugeRpm); vRpm = v.findViewById(R.id.valRpm)
        gSpd = v.findViewById(R.id.gaugeSpd); vSpd = v.findViewById(R.id.valSpd)
        gEct = v.findViewById(R.id.gaugeEct); vEct = v.findViewById(R.id.valEct)
        gBoost = v.findViewById(R.id.gaugeBoost); vBoost = v.findViewById(R.id.valBoost)
        gMaf = v.findViewById(R.id.gaugeMaf); vMaf = v.findViewById(R.id.valMaf)
        gBat = v.findViewById(R.id.gaugeBat); vBat = v.findViewById(R.id.valBat)
        gStft = v.findViewById(R.id.gaugeStft); vStft = v.findViewById(R.id.valStft)
        gLtft = v.findViewById(R.id.gaugeLtft); vLtft = v.findViewById(R.id.valLtft)
        gLambda = v.findViewById(R.id.gaugeLambda); vLambda = v.findViewById(R.id.valLambda)

        startBtn.setOnClickListener {
            job?.cancel()
            job = viewLifecycleOwner.lifecycleScope.launch {
                elm.initBasic()
                while (true) {
                    val r0C = elm.readPid("0C")
                    val r0D = elm.readPid("0D")
                    val r05 = elm.readPid("05")
                    val r0B = elm.readPid("0B")
                    val r33 = elm.readPid("33")
                    val r10 = elm.readPid("10")
                    val r42 = elm.readPid("42")
                    val r06 = elm.readPid("06")
                    val r07 = elm.readPid("07")
                    val r34 = elm.readPid("34")

                    val rpm = decodeRpm(r0C)
                    val spd = decodeSpeed(r0D)
                    val ect = decodeTempC(r05)
                    val map = decodeMAP(r0B)
                    val baro = decodeBARO(r33)
                    val boost = (map - baro).coerceAtLeast(0)
                    val maf = decodeMAF(r10)
                    val bat = decodeVoltage(r42)
                    val stft = decodeTrim(r06)
                    val ltft = decodeTrim(r07)
                    val lambda = decodeLambda(r34)

                    gRpm.progress = rpm.coerceIn(0, 8000); vRpm.text = "$rpm rpm"
                    gSpd.progress = spd.coerceIn(0, 240); vSpd.text = "$spd km/h"
                    gEct.progress = ect.coerceIn(0, 150); vEct.text = "$ect °C"
                    gBoost.progress = boost.coerceIn(0, 250); vBoost.text = "$boost kPa"
                    gMaf.progress = maf.coerceIn(0, 400); vMaf.text = "${maf} g/s"
                    gBat.progress = (bat * 10).roundToInt().coerceIn(0,160); vBat.text = "%.1f V".format(bat)
                    gStft.progress = (stft + 25).coceIn(0,50); vStft.text = "STFT: %.1f%%".format(stft)
                    gLtft.progress = (ltft + 25).coerceIn(0,50); vLtft.text = "LTFT: %.1f%%".format(ltft)
                    gLambda.progress = (lambda * 100).roundToInt().coerceIn(0,300); vLambda.text = "λ = %.2f".format(lambda)

                    out.text = listOf("0C:$r0C","0D:$r0D","05:$r05","0B:$r0B","33:$r33","10:$r10","42:$r42","06:$r06","07:$r07","34:$r34")
                        .joinToString("\n") { it.take(80) }

                    delay(900)
                }
            }
        }
        stopBtn.setOnClickListener { job?.cancel() }
        return v
    }

    private fun hexBytes(resp: String): List<Int> =
        resp.uppercase().split(Regex("\\s+")).mapNotNull { try { if (it.length==2) it.toInt(16) else null } catch (_: Exception) { null } }

    private fun findVal(resp: String, pid: Int, len: Int): List<Int>? {
        val b = hexBytes(resp)
        for (i in 0 until b.size - (1+len)) {
            if (b[i] == 0x41 && b[i+1] == pid) return b.subList(i+2, i+2+len)
        }
        return null
    }

    private fun decodeRpm(resp: String): Int { val v = findVal(resp, 0x0C, 2) ?: return 0; return ((v[0]*256 + v[1]) / 4.0).roundToInt() }
    private fun decodeSpeed(resp: String): Int { val v = findVal(resp, 0x0D, 1) ?: return 0; return v[0] }
    private fun decodeTempC(resp: String): Int { val v = findVal(resp, 0x05, 1) ?: return 0; return v[0] - 40 }
    private fun decodeMAP(resp: String): Int { val v = findVal(resp, 0x0B, 1) ?: return 0; return v[0] }
    private fun decodeBARO(resp: String): Int { val v = findVal(resp, 0x33, 1) ?: return 0; return v[0] }
    private fun decodeMAF(resp: String): Int { val v = findVal(resp, 0x10, 2) ?: return 0; return ((v[0]*256 + v[1]) / 100.0).roundToInt() }
    private fun decodeVoltage(resp: String): Double { val v = findVal(resp, 0x42, 2) ?: return 0.0; return (v[0]*256 + v[1]) / 1000.0 }
    private fun decodeTrim(resp: String): Double { val v = findVal(resp, 0x06, 1) ?: findVal(resp, 0x07, 1) ?: return 0.0; return (v[0] - 128) * 100.0 / 128.0 }
    private fun decodeLambda(resp: String): Double { val v = findVal(resp, 0x34, 2) ?: return 1.00; val raw = (v[0]*256 + v[1]) / 32768.0; return raw }
}
