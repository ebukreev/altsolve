package dev.bukreev.altsolve.afa

import dev.bukreev.altsolve.ABoolFormula
import java.io.File
import kotlin.collections.iterator

class DotFileCreator(val automaton: AlternatingAutomaton) {
    fun toDot(): String {
        val sb = StringBuilder()
        sb.appendLine("digraph AlternatingAutomaton {")
        sb.appendLine("    rankdir=LR;")
        sb.appendLine("    node [fontname=\"Arial\"];")
        sb.appendLine("    edge [fontname=\"Arial\" fontsize=12];")
        sb.appendLine()

        for (state in automaton.states) {
            val shape = when (state.type) {
                StateType.EXISTENTIAL -> "circle"
                StateType.UNIVERSAL -> "square"
            }

            val peripheries = if (state in automaton.finalStates) 2 else 1

            sb.append("    \"${state.id}\" [shape=$shape, peripheries=$peripheries];")
        }

        sb.appendLine()

        sb.appendLine("    start [shape=point];")
        sb.appendLine("    start -> \"${automaton.initialState.id}\";")
        sb.appendLine()

        fun addEdges(formula: ABoolFormula<Edge>, sourceState: Vertex) {
            when (formula) {
                is ABoolFormula.Var -> {
                    val edge = formula.value
                    val label = edge.expression.toString()

                    sb.append("    \"${sourceState.id}\" -> \"${edge.to.id}\"")
                    if (label.isNotEmpty()) {
                        sb.append(" [label=\"$label\"]")
                    }
                    sb.appendLine(";")
                }
                is ABoolFormula.And -> {
                    addEdges(formula.left, sourceState)
                    addEdges(formula.right, sourceState)
                }
                is ABoolFormula.Or -> {
                    addEdges(formula.left, sourceState)
                    addEdges(formula.right, sourceState)
                }
                is ABoolFormula.Const -> {}
            }
        }

        for ((state, formula) in automaton.transitions) {
            addEdges(formula, state)
        }

        sb.appendLine("}")
        return sb.toString()
    }

    fun saveFile(filename: String) {
        File(filename).writeText(toDot())
        println("DOT file saved to: $filename")
    }

    fun generateVisualization(
        outputFile: String = "automaton",
        format: String = "png",
        autoOpen: Boolean = true
    ) {
        val dotFile = "$outputFile.dot"
        val output = "$outputFile.$format"

        saveFile(dotFile)

        val process = ProcessBuilder("dot", "-T$format", dotFile, "-o", output)
            .redirectErrorStream(true)
            .start()

        val exitCode = process.waitFor()
        if (exitCode == 0) {
            println("Visualization generated: $output")
            if (autoOpen) {
                val os = System.getProperty("os.name").lowercase()
                val command = when {
                    os.contains("win") -> arrayOf("cmd", "/c", "start", output)
                    os.contains("mac") -> arrayOf("open", output)
                    else -> arrayOf("xdg-open", output)
                }
                try {
                    Runtime.getRuntime().exec(command)
                } catch (e: Exception) {
                    println("Could not auto-open file: ${e.message}")
                }
            }
        } else {
            println("Error generating visualization. Make sure GraphViz is installed.")
        }
    }
}