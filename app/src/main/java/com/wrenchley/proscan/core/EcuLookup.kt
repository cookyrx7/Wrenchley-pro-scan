package com.wrenchley.proscan.core

object EcuLookup {
    private val names = mapOf(
        0x7E0 to "ECM/PCM (Engine)", 0x7E1 to "TCM (Transmission)", 0x7E2 to "ABS/ESP (Brakes)", 0x7E3 to "SRS/Airbag",
        0x7E4 to "BCM/Body", 0x7E5 to "IP/Cluster", 0x7E6 to "HVAC", 0x7E7 to "Gateway",
        0x7E8 to "ECM Response", 0x7E9 to "TCM Response", 0x7EA to "ABS Response", 0x7EB to "SRS Response"
    )
    private val extraNames = mapOf(0x700 to "Gateway",0x714 to "Immobilizer/Keys",0x715 to "TPMS",0x716 to "EPS/Steering",0x717 to "Parking Assist",0x720 to "4WD/Drivetrain",0x725 to "Telematics",0x726 to "Infotainment",0x727 to "Navigation",0x730 to "Camera/ADAS Front",0x731 to "ADAS Rear",0x732 to "Radar",0x733 to "Lidar",0x740 to "Hybrid/EV Battery",0x741 to "Inverter",0x742 to "Onboard Charger",0x743 to "DC-DC Converter")
    fun inferResponseId(requestId: Int): Int? = if (requestId in 0x700..0x7EF) requestId + 0x8 else null
    fun nameFor(id: Int): String = names[id] ?: extraNames[id] ?: "ECU 0x%03X".format(id)
}
