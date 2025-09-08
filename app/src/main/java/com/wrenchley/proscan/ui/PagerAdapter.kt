package com.wrenchley.proscan.ui

import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter

class PagerAdapter(activity: AppCompatActivity): FragmentStateAdapter(activity) {
    override fun getItemCount(): Int = 6
    override fun createFragment(position: Int): Fragment = when(position){
        0 -> DashboardFragment()
        1 -> LiveFragment()
        2 -> DtcsFragment()
        3 -> ServiceFragment()
        4 -> TopologyFragment()
        else -> AdapterFragment()
    }
}
