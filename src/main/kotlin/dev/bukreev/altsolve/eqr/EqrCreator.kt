package dev.bukreev.altsolve.eqr

import dev.bukreev.altsolve.Alphabet
import dev.bukreev.altsolve.ABoolFormula
import dev.bukreev.altsolve.ABoolFormula.*
import dev.bukreev.altsolve.afa.StateType
import dev.bukreev.altsolve.reg.DerivativeBuilder
import dev.bukreev.altsolve.reg.ERegexp
import dev.bukreev.altsolve.reg.toERegexp

class EqrCreator(private val alphabet: Alphabet) {

    private val alphabetSymbols = alphabet.symbols.map { ERegexp.symbol(it) }
    private val equations = mutableMapOf<ERegexp, Equation>()
    private val vars = mutableMapOf<ERegexp, ABoolFormula<Variable>>()
    private var counter = 0

    fun create(regexp: ERegexp, dualFreeForm: Boolean = false): EquationalRepresentation {
        val startVariable = buildEquation(regexp)
        val eqr = EquationalRepresentation(
            alphabet = alphabet,
            equations = equations.values.toList(),
            startVariable = (startVariable as? Var)?.value ?: Variable("X0")
        )
        return if (dualFreeForm) DualFreeFormCreator.create(eqr) else eqr
    }

    private fun buildEquation(regexp: ERegexp): ABoolFormula<Variable> {
        if (regexp == ERegexp.Zero && !equations.isEmpty()) return Const(false)

        vars[regexp]?.let { return it }

        val variable = Variable("X${counter++}")
        vars[regexp] = ABoolFormula.variable(variable)

        val containsEmpty = DerivativeBuilder.containsEmpty(regexp)
        val transitions = mutableMapOf<ERegexp.Symbol, ABoolFormula<Variable>>()

        for (a in alphabetSymbols) {
            val formula = buildFormula(a.char, regexp)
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
        if (regexp is ERegexp.Dual) {
            equations[regexp] = equation.dual()
        } else {
            equations[regexp] = equation
        }

        return ABoolFormula.variable(variable)
    }

    private tailrec fun buildFormula(a: Char, regexp: ERegexp): ABoolFormula<Variable> {
        return when (regexp) {
            ERegexp.Zero, ERegexp.One -> ABoolFormula.const(false)
            is ERegexp.Symbol -> {
                val emptyState = buildEquation(ERegexp.One)
                if (regexp.char == a) emptyState else ABoolFormula.const(false)
            }
            is ERegexp.Plus -> {
                val leftDeriv = DerivativeBuilder.getDerivative(a, regexp.left)
                val rightDeriv = DerivativeBuilder.getDerivative(a, regexp.right)

                val left = buildEquation(leftDeriv)
                val right = buildEquation(rightDeriv)

                ABoolFormula.or(left, right)
            }
            is ERegexp.Dot -> {
                val dotDeriv = DerivativeBuilder.getDerivative(a, regexp)

                buildEquation(dotDeriv)
            }
            is ERegexp.Star -> {
                val innerDeriv = DerivativeBuilder.getDerivative(a, regexp.expr)
                val subExpr = ERegexp.dot(innerDeriv, regexp)

                buildEquation(subExpr)
            }
            is ERegexp.Dual -> buildFormula(a, regexp.expr)
        }
    }
}

fun String.toEqr(alphabet: Alphabet = Alphabet(), dualFreeForm: Boolean = false): EquationalRepresentation {
    val regexp = this.toERegexp()
    return regexp.toEqr(alphabet, dualFreeForm)
}

fun ERegexp.toEqr(alphabet: Alphabet = Alphabet(), dualFreeForm: Boolean = false): EquationalRepresentation {
    return EqrCreator(alphabet).create(this, dualFreeForm)
}
