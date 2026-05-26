package dev.bukreev.altsolve.eqr

import dev.bukreev.altsolve.Alphabet
import dev.bukreev.altsolve.ABoolFormula
import dev.bukreev.altsolve.afa.AlternatingAutomaton
import dev.bukreev.altsolve.afa.Edge
import dev.bukreev.altsolve.afa.StateType
import dev.bukreev.altsolve.afa.Vertex
import dev.bukreev.altsolve.reg.ERegexp
import kotlin.collections.iterator

data class Variable(val id: String) {
    override fun toString(): String {
        return id
    }
}

data class Equation(
    val type: StateType,
    val variable: Variable,
    val containsEmpty: Boolean,
    val transitions: Map<ERegexp.Symbol, ABoolFormula<Variable>>
) {
    fun dual(): Equation {
        return Equation(
            if (type == StateType.EXISTENTIAL)
                StateType.UNIVERSAL else StateType.EXISTENTIAL,
            variable,
            containsEmpty,
            dualizeTransitions(transitions)
        )
    }

    private fun dualizeTransitions(
        transitions: Map<ERegexp.Symbol, ABoolFormula<Variable>>
    ): Map<ERegexp.Symbol, ABoolFormula<Variable>> {
        val newTransitions = mutableMapOf<ERegexp.Symbol, ABoolFormula<Variable>>()
        for ((symbol, formula) in transitions) {
            newTransitions[symbol] = ABoolFormula.dual(formula)
        }
        return newTransitions
    }

    override fun toString(): String {
        val rhs = buildString {
            for ((a, formula) in transitions) {
                if (isNotEmpty()) if (type == StateType.EXISTENTIAL) append(" + ") else append(" & ")
                append("${if (type == StateType.EXISTENTIAL) a else "~$a"}*$formula")
            }
            if (containsEmpty) {
                if (isNotEmpty()) if (type == StateType.EXISTENTIAL) append(" + ") else append(" & ")
                append("1")
            }
            if (transitions.isEmpty() && !containsEmpty)
                if (type == StateType.EXISTENTIAL) append("0") else append("~0")
        }
        return "$variable = $rhs"
    }
}

data class EquationalRepresentation(
    val alphabet: Alphabet,
    val equations: List<Equation>,
    val startVariable: Variable = equations.first().variable
) {
    fun toAutomaton(): AlternatingAutomaton {
        val varToVertex = mutableMapOf<Variable, Vertex>()

        for (equation in equations) {
            val vertex = Vertex(equation.variable.id, equation.type)
            varToVertex[equation.variable] = vertex
        }

        val transitions = mutableMapOf<Vertex, ABoolFormula<Edge>>()

        for (equation in equations) {
            val fromVertex = varToVertex[equation.variable]!!
            var formula: ABoolFormula<Edge>? = null

            for ((symbol, varFormula) in equation.transitions) {
                val edgeFormula = transformToEdgeFormula(
                    formula = varFormula,
                    varToVertex = varToVertex,
                    fromVertex = fromVertex,
                    symbol = if (equation.type == StateType.EXISTENTIAL) symbol else ERegexp.dual(symbol)
                )

                formula = when {
                    formula == null -> edgeFormula
                    else -> {
                        if (equation.type == StateType.EXISTENTIAL) {
                            ABoolFormula.or(formula, edgeFormula)
                        } else {
                            ABoolFormula.and(formula, edgeFormula)
                        }
                    }
                }
            }

            transitions[fromVertex] = formula ?: ABoolFormula.const(false)
        }

        val finalStates = equations
            .filter { it.containsEmpty }
            .map { varToVertex[it.variable]!! }
            .toSet()

        val initialState = varToVertex[startVariable]
            ?: error("Start variable $startVariable not found in equations")

        return AlternatingAutomaton(
            states = varToVertex.values.toSet(),
            alphabet = alphabet,
            initialState = initialState,
            finalStates = finalStates,
            transitions = transitions
        )
    }

    private fun transformToEdgeFormula(
        formula: ABoolFormula<Variable>,
        varToVertex: Map<Variable, Vertex>,
        fromVertex: Vertex,
        symbol: ERegexp
    ): ABoolFormula<Edge> {
        return when (formula) {
            is ABoolFormula.Var -> {
                val toVertex = varToVertex[formula.value]
                    ?: error("Vertex for variable ${formula.value} not found")
                val edge = Edge(fromVertex, toVertex, symbol)
                ABoolFormula.variable(edge)
            }
            is ABoolFormula.Const -> {
                ABoolFormula.Const(formula.value)
            }
            is ABoolFormula.And -> {
                val left = transformToEdgeFormula(formula.left, varToVertex, fromVertex, symbol)
                val right = transformToEdgeFormula(formula.right, varToVertex, fromVertex, symbol)
                ABoolFormula.and(left, right)
            }
            is ABoolFormula.Or -> {
                val left = transformToEdgeFormula(formula.left, varToVertex, fromVertex, symbol)
                val right = transformToEdgeFormula(formula.right, varToVertex, fromVertex, symbol)
                ABoolFormula.or(left, right)
            }
        }
    }

    override fun toString(): String {
        return buildString {
            for (equation in equations.sortedBy { it.variable.id }) {
                appendLine(" $equation")
            }
        }
    }
}
