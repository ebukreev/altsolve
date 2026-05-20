package dev.bukreev.altsolve.eqr

import dev.bukreev.altsolve.BoolFormula
import dev.bukreev.altsolve.BoolFormula.*
import dev.bukreev.altsolve.afa.StateType
import dev.bukreev.altsolve.reg.DerivativeBuilder
import dev.bukreev.altsolve.reg.ERegexp
import dev.bukreev.altsolve.reg.toERegexp

class EqrCreator(private val alphabet: Set<Char>) {

    private val extendedAlphabet = alphabet.map { ERegexp.symbol(it) } //+ alphabet.map { ERegexp.dualSymbol(it) }
    private val equations = mutableMapOf<ERegexp, Equation>()
    private val vars = mutableMapOf<ERegexp, Variable>()
    private var counter = 0

    fun create(regexp: ERegexp): EquationalRepresentation {
        val startVariable = buildEquation(regexp)
        return EquationalRepresentation(
            alphabet = alphabet,
            equations = equations.values.toList(),
            startVariable = startVariable
        )
    }

    private fun buildEquation(regexp: ERegexp): Variable {
        vars[regexp]?.let { return it }

        val variable = Variable("X${counter++}")
        vars[regexp] = variable

        val containsEmpty = DerivativeBuilder.containsEmpty(regexp)
        val transitions = mutableMapOf<ERegexp.Symbol, BoolFormula<Variable>>()

        for (a in extendedAlphabet) {
            val formula = buildFormula(a, regexp)
            if (formula != Const<Variable>(false)) {
                transitions[a] = formula
            }
        }

        val equation = Equation(
            type = StateType.EXISTENTIAL,
            variable = variable,
            containsEmpty = containsEmpty,
            transitions = transitions
        )
        equations[regexp] = equation

        return variable
    }

    private fun buildFormula(a: ERegexp.Symbol, regexp: ERegexp): BoolFormula<Variable> {
        return when (regexp) {
            ERegexp.Zero, ERegexp.One -> BoolFormula.const(false)
            is ERegexp.Symbol -> {
                val emptyState = buildEquation(ERegexp.One)
                if (regexp == a) Var(emptyState) else BoolFormula.const(false)
            }
            is ERegexp.Plus -> {
                val leftDeriv = DerivativeBuilder.getDerivative(a, regexp.left)
                val rightDeriv = DerivativeBuilder.getDerivative(a, regexp.right)

                val left = buildEquation(leftDeriv)
                val right = buildEquation(rightDeriv)

                BoolFormula.or(Var(left), Var(right))
            }
            is ERegexp.Meet -> {
                val leftDeriv = DerivativeBuilder.getDerivative(a, regexp.left)
                val rightDeriv = DerivativeBuilder.getDerivative(a, regexp.right)

                val left = buildEquation(leftDeriv)
                val right = buildEquation(rightDeriv)

                BoolFormula.and(Var(left), Var(right))
            }
            is ERegexp.Dot -> {
                val result = mutableListOf<Variable>()

                val leftDeriv = DerivativeBuilder.getDerivative(a, regexp.left)
                val left = ERegexp.dot(leftDeriv, regexp.right)

                if (left != ERegexp.Zero) result.add(buildEquation(left))

                val right = if (DerivativeBuilder.containsEmpty(regexp.left))
                    DerivativeBuilder.getDerivative(a, regexp.right)
                else ERegexp.Zero

                if (right != ERegexp.Zero) result.add(buildEquation(right))

                when {
                    result.isEmpty() -> Const(false)
                    result.size == 1 -> Var(result.first())
                    else -> BoolFormula.or(Var(result[0]), Var(result[1]))
                }
            }
            is ERegexp.Star -> {
                val innerDeriv = DerivativeBuilder.getDerivative(a, regexp.expr)
                val subExpr = ERegexp.dot(innerDeriv, regexp)
                val inner = buildEquation(subExpr)

                Var(inner)
            }
            is ERegexp.CoStar -> TODO()
            is ERegexp.Dual -> TODO()
            ERegexp.Top -> TODO()
        }
    }
}

fun String.toEqr(alphabet: Set<Char> = setOf('a', 'b')): EquationalRepresentation {
    val regexp = this.toERegexp()
    return regexp.toEqr(alphabet)
}

fun ERegexp.toEqr(alphabet: Set<Char>): EquationalRepresentation {
    return EqrCreator(alphabet).create(this)
}
