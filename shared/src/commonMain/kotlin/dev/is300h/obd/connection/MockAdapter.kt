package dev.is300h.obd.connection

import dev.is300h.obd.elm.Hex
import dev.is300h.obd.elm.IsoTpEncoder

/** Settings of the simulated ELM327 and how they shape what it prints. */
internal class MockAdapter {
    private var echo = true
    private var headers = true
    private var spaces = true
    var header = "7DF"
        private set
    var autoFormat = true
        private set
    private var userFlowControl = false
    private var flowHeader: String? = null
    private var flowData: String? = null

    fun at(cmd: String): String = when {
        cmd == "ATZ" || cmd == "ATWS" -> {
            reset()
            "ELM327 v2.2"
        }
        cmd == "ATFCSM1" && (flowHeader == null || flowData == null) -> "?"
        cmd == "ATI" -> "ELM327 v2.2"
        else -> {
            change(cmd)
            "OK"
        }
    }

    private fun reset() {
        echo = true
        headers = false
        spaces = true
        header = "7DF"
        autoFormat = true
        userFlowControl = false
        flowHeader = null
        flowData = null
    }

    private fun change(cmd: String) {
        when {
            cmd == "ATE0" || cmd == "ATE1" -> echo = cmd == "ATE1"
            cmd == "ATH0" || cmd == "ATH1" -> headers = cmd == "ATH1"
            cmd == "ATS0" || cmd == "ATS1" -> spaces = cmd == "ATS1"
            cmd == "ATCAF0" || cmd == "ATCAF1" -> autoFormat = cmd == "ATCAF1"
            cmd == "ATFCSM0" || cmd == "ATFCSM1" -> userFlowControl = cmd == "ATFCSM1"
            cmd.startsWith("ATSH") -> header = cmd.removePrefix("ATSH")
            cmd.startsWith("ATFCSH") -> flowHeader = cmd.removePrefix("ATFCSH")
            cmd.startsWith("ATFCSD") -> flowData = cmd.removePrefix("ATFCSD")
        }
    }

    /** What the adapter sends for [command]: the echo if it is on, the reply, and the prompt. */
    fun framed(command: String, body: String): String = buildString {
        if (echo) append(command).append('\r')
        append(body)
        if (!body.endsWith('\r')) append('\r')
        append('>')
    }

    fun frame(canId: String, payload: ByteArray): String {
        if (!headers) return Hex.toHex(payload, spaced = spaces)
        val all = IsoTpEncoder.encodeAth1(canId, payload)
        val encoded = if (continues(canId)) all else all.substringBefore('\r')
        if (!spaces) return encoded
        return encoded.split('\r').joinToString("\r") { line ->
            line.take(3) + " " + line.drop(3).chunked(2).joinToString(" ")
        }
    }

    /** True when the answering ECU gets a "continue" and sends the rest of a long reply. */
    private fun continues(canId: String): Boolean {
        if (!userFlowControl) return true
        val requestId = canId.toInt(16) - 8
        return flowHeader?.toIntOrNull(16) == requestId && flowData?.startsWith("30") == true
    }
}
