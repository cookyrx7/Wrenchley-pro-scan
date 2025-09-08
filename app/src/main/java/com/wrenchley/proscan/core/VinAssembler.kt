package com.wrenchley.proscan.core

object VinAssembler {
    fun assemble(raw: String): String {
        val tokens = raw.uppercase().replace("\r"," ").replace("\n"," ").split(Regex("\\s+")).filter { it.matches(Regex("^[0-9A-F]{2,}$")) }
        val bytes = mutableListOf<Int>(); var i=0
        while (i < tokens.size-1) {
            val t=tokens[i]; val n=tokens[i+1]
            if (t=="49" && n=="02") {
                var j=i+2
                if (j<tokens.size) try { val idx=tokens[j].toInt(16); if (idx in 0x01..0x03) j++ } catch (_:Exception){}
                while (j<tokens.size) {
                    val cur = tokens[j]
                    if (cur=="49" && j+1<tokens.size && tokens[j+1]=="02") break
                    if (cur in listOf("10","21","22","23","24","25","26","27","28","29","2A","2B","2C")) break
                    if (cur.matches(Regex("^[78][EFA][0-9A-F]$"))) break
                    try { bytes.add(cur.toInt(16)) } catch (_:Exception){}
                    j+=1
                }
                i=j; continue
            }
            i+=1
        }
        val ascii = bytes.map { it.toByte() }.toByteArray().toString(Charsets.US_ASCII).filter { it.isLetterOrDigit() }
        return ascii.take(17)
    }
}
