package com.wrenchley.proscan.core

object VinDecoder {
    private val yearMap = mapOf('A' to 2010,'B' to 2011,'C' to 2012,'D' to 2013,'E' to 2014,'F' to 2015,'G' to 2016,'H' to 2017,'J' to 2018,'K' to 2019,'L' to 2020,'M' to 2021,'N' to 2022,'P' to 2023,'R' to 2024,'S' to 2025,'T' to 2026,'V' to 2027,'W' to 2028,'X' to 2029,'Y' to 2030,'1' to 2001,'2' to 2002,'3' to 2003,'4' to 2004,'5' to 2005,'6' to 2006,'7' to 2007,'8' to 2008,'9' to 2009)
    private val regionMap = mapOf('1' to "USA",'4' to "USA",'5' to "USA",'2' to "Canada",'3' to "Mexico",'J' to "Japan",'K' to "Korea",'S' to "UK",'W' to "Germany",'Y' to "Sweden/Finland",'Z' to "Italy",'V' to "France/Spain",'T' to "Czech/Hungary")
    data class Decoded(val vin: String,val wmi: String,val vds: String,val vis: String,val region: String?,val year: Int?,val plant: Char?)
    fun decode(vinRaw: String): Decoded {
        val vin = vinRaw.filter { it.isLetterOrDigit() }.take(17).uppercase()
        if (vin.length != 17) return Decoded(vin,"","","",null,null,null)
        val wmi = vin.substring(0,3); val vds = vin.substring(3,9); val vis = vin.substring(9,17)
        val region = regionMap[vin[0]]; val year = yearMap[vin[9]]; val plant = vin[10]
        return Decoded(vin,wmi,vds,vis,region,year,plant)
    }
}
