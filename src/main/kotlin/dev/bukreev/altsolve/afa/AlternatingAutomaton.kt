package dev.bukreev.altsolve.afa

import dev.bukreev.altsolve.Alphabet
import dev.bukreev.altsolve.ABoolFormula
import dev.bukreev.altsolve.reg.ERegexp

enum class StateType { EXISTENTIAL, UNIVERSAL }

data class Vertex(
    val id: String,
    val type: StateType
) {
    override fun toString(): String {
        return id
    }
}

data class Edge(
    val from: Vertex,
    val to: Vertex,
    val expression: ERegexp
) {
    override fun toString(): String = "($expression, $to)"
}

data class AlternatingAutomaton(
    val states: Set<Vertex>,
    val alphabet: Alphabet,
    val initialState: Vertex,
    val finalStates: Set<Vertex>,
    val transitions: Map<Vertex, ABoolFormula<Edge>>,
) {
    fun prettyPrint(): String {
        val sb = StringBuilder()
        sb.appendLine("Alphabet: $alphabet")
        sb.appendLine("States: ${states.joinToString(", ")}")
        sb.appendLine("Initial State: $initialState")
        sb.appendLine("Final States: ${finalStates.joinToString(", ")}")
        sb.appendLine()

        sb.appendLine("Transitions:")
        for (state in states.sortedBy { it.id }) {
            val formula = transitions[state]
            if (formula != null) {
                sb.appendLine("  δ($state) = $formula")
            } else {
                sb.appendLine("  δ($state) = false")
            }
        }
        sb.appendLine("-".repeat(60))


        return sb.toString()
    }

    fun visualize() {
        DotFileCreator(this).generateVisualization()
    }
}
