package com.wrenchley.proscan.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.wrenchley.proscan.R
import com.wrenchley.proscan.core.Elm327Manager
import kotlinx.coroutines.launch

class DtcsFragment: Fragment() {
    private val elm = Elm327Manager()
    private lateinit var readBtn: Button; private lateinit var clearBtn: Button; private lateinit var out: TextView

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val v = inflater.inflate(R.layout.fragment_dtcs, container, false)
        readBtn = v.findViewById(R.id.readDtcsBtn); clearBtn = v.findViewById(R.id.clearDtcsBtn); out = v.findViewById(R.id.dtcOutput)
        readBtn.setOnClickListener { viewLifecycleOwner.lifecycleScope.launch { elm.initBasic(); out.text = elm.send("03", 400) } }
        clearBtn.setOnClickListener { viewLifecycleOwner.lifecycleScope.launch { elm.initBasic(); out.text = elm.send("04", 400) } }
        return v
    }
}
