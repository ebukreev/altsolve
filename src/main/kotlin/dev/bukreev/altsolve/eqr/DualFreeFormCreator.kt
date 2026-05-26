package dev.bukreev.altsolve.eqr

import dev.bukreev.altsolve.ABoolFormula
import dev.bukreev.altsolve.reg.ERegexp
import kotlin.collections.component1
import kotlin.collections.component2
import kotlin.collections.iterator

object DualFreeFormCreator {
    fun create(eqr: EquationalRepresentation): EquationalRepresentation {
        val variableMapping = mutableMapOf<Variable, Variable>()
        var newEquations = mutableListOf<Equation>()

        for (equation in eqr.equations) {
            newEquations.add(equation)
            val variable = equation.variable
            val dualVar = Variable("${equation.variable.id}d")

            val dualEquation = Equation(
                type = equation.type,
                variable = dualVar,
                containsEmpty = equation.containsEmpty,
                transitions = equation.transitions
            ).dual()

            val similarEquation = eqr.equations.firstOrNull { it.transitions == dualEquation.transitions }
            if (similarEquation != null) {
                val similarVariable = similarEquation.variable
                variableMapping[variable] = similarVariable
                variableMapping[similarVariable] = variable
            } else {
                variableMapping[variable] = dualVar
                variableMapping[dualVar] = variable
                newEquations.add(dualEquation)
            }
        }

        newEquations = newEquations.map { equation ->
            val newTransitions = mutableMapOf<ERegexp.Symbol, ABoolFormula<Variable>>()

            for ((symbol, formula) in equation.transitions) {
                val convertedFormula = convertFormula(formula, variableMapping)
                newTransitions[symbol] = convertedFormula
            }

            Equation(
                equation.type,
                equation.variable,
                equation.containsEmpty,
                newTransitions
            )
        }.toMutableList()

        val reachableVariables = findReachableVariables(newEquations, eqr.startVariable)
        return EquationalRepresentation(
            alphabet = eqr.alphabet,
            equations = newEquations.filter { it.variable in reachableVariables },
            startVariable = eqr.startVariable
        )
    }

    private fun convertFormula(
        formula: ABoolFormula<Variable>,
        variableMapping: Map<Variable, Variable>
    ): ABoolFormula<Variable> {
        return when (formula) {
            is ABoolFormula.Var -> {
                if (formula.isDual) {
                    ABoolFormula.variable(variableMapping[formula.value]!!)
                } else {
                    formula
                }
            }

            is ABoolFormula.Const -> formula

            is ABoolFormula.And -> {
                ABoolFormula.and(
                    convertFormula(formula.left, variableMapping),
                    convertFormula(formula.right, variableMapping)
                )
            }

            is ABoolFormula.Or -> {
                ABoolFormula.or(
                    convertFormula(formula.left, variableMapping),
                    convertFormula(formula.right, variableMapping)
                )
            }
        }
    }

    private fun findReachableVariables(
        equations: List<Equation>,
        startVariable: Variable
    ): Set<Variable> {
        val reachable = mutableSetOf<Variable>()
        val queue = ArrayDeque<Variable>()

        queue.add(startVariable)
        reachable.add(startVariable)

        val variableToEquation = equations.associateBy { it.variable }

        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            val equation = variableToEquation[current] ?: continue

            for ((_, formula) in equation.transitions) {
                val vars = collectVariablesFromFormula(formula)
                for (v in vars) {
                    if (v !in reachable) {
                        reachable.add(v)
                        queue.add(v)
                    }
                }
            }
        }

        return reachable
    }

    private fun collectVariablesFromFormula(formula: ABoolFormula<Variable>): Set<Variable> {
        val variables = mutableSetOf<Variable>()

        fun collect(f: ABoolFormula<Variable>) {
            when (f) {
                is ABoolFormula.Var -> variables.add(f.value)
                is ABoolFormula.And -> {
                    collect(f.left)
                    collect(f.right)
                }

                is ABoolFormula.Or -> {
                    collect(f.left)
                    collect(f.right)
                }

                is ABoolFormula.Const -> {}
            }
        }

        collect(formula)
        return variables
    }
}