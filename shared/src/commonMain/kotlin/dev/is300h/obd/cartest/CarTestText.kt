package dev.is300h.obd.cartest

import dev.is300h.obd.elm.Fmt

/** The text file of a "Test my car" run: a few words, one line for each reply, and what the car answered at the end. */
object CarTestText {
    const val CREDIT = "Request list adapted from OBDb (github.com/OBDb/Lexus-ES-300h), CC BY-SA 4.0 " +
        "(creativecommons.org/licenses/by-sa/4.0)."

    fun header(carName: String, time: String, demo: Boolean): String = buildString {
        appendLine("# Test my car, format 1")
        if (demo) appendLine("# DEMO, simulated car")
        appendLine("# Car profile: $carName")
        appendLine("# Started: $time")
        appendLine("# Read-only. $CREDIT")
        appendLine("# A line for each reply, as the adapter sent it. | stands between its lines.")
        appendLine("seconds,address,request,reply")
    }

    fun line(sinceStartMs: Long, probe: CarProbe, raw: String): String {
        val reply = raw.split('\r', '\n').map { it.replace(">", "").trim() }.filter { it.isNotEmpty() }.joinToString("|")
        val unfinished = if ('>' in raw) "" else "|UNFINISHED"
        return "${seconds(sinceStartMs)},${probe.unit.requestId},${probe.request},$reply$unfinished\n"
    }

    fun note(sinceStartMs: Long, text: String): String = "# ${seconds(sinceStartMs)} $text\n"

    fun summary(results: List<ProbeResult>, left: Int, end: CarTestEnd): String = buildString {
        appendLine("# ${end.text}")
        appendLine("# ${headline(results)}")
        if (left > 0) appendLine("# Not asked: $left")
        for ((unit, answers) in results.groupBy { it.probe.unit }) {
            appendLine("# ${unit.title} (${unit.requestId})")
            answers.forEach { appendLine("#   ${it.probe.request} ${it.probe.name}: ${it.outcome.title}") }
        }
    }

    fun headline(results: List<ProbeResult>): String {
        val answered = results.count { it.outcome == ProbeOutcome.ANSWERED }
        return if (results.isEmpty()) "The car was not asked yet." else "The car answered $answered of ${results.size} questions."
    }

    private fun seconds(ms: Long) = Fmt.fixed(ms / 1000.0, 2)
}
