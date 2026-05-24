package dev.bukreev.altsolve

import dev.bukreev.altsolve.reg.ERegexp
import kotlin.toString

sealed class ABoolFormula<T> {
    data class Var<T>(val value: T, val isDual: Boolean) : ABoolFormula<T>() {
        override fun toString(): String {
            return if (isDual) "~$value" else value.toString()
        }
    }

    data class Const<T>(val value: Boolean) : ABoolFormula<T>() {
        override fun toString(): String {
            return if (value) "~0" else "0"
        }
    }

    data class And<T>(val left: ABoolFormula<T>, val right: ABoolFormula<T>) : ABoolFormula<T>() {
        override fun toString(): String {
            return "($left & $right)"
        }
    }

    data class Or<T>(val left: ABoolFormula<T>, val right: ABoolFormula<T>) : ABoolFormula<T>() {
        override fun toString(): String {
            return "($left + $right)"
        }
    }

    companion object {
        fun <T> variable(value: T) = Var(value, false)
        fun <T> dualVariable(value: T) = Var(value, true)
        fun <T> const(value: Boolean) = Const<T>(value)
        fun <T> and(left: ABoolFormula<T>, right: ABoolFormula<T>): ABoolFormula<T> {
            return when {
                left == Const<T>(false) || right == Const<T>(false) -> Const(false)
                left == Const<T>(true) -> right
                right == Const<T>(true) -> left
                left is Var && left == right -> left
                else -> And(left, right)
            }
        }
        fun <T> or(left: ABoolFormula<T>, right: ABoolFormula<T>): ABoolFormula<T> {
            return when {
                left == Const<T>(true) || right == Const<T>(true) -> Const(true)
                left == Const<T>(false) -> right
                right == Const<T>(false) -> left
                left is Var && left == right -> left
                else -> Or(left, right)
            }
        }
        fun <T> dual(formula: ABoolFormula<T>): ABoolFormula<T> {
            return when(formula) {
                is Const<T> -> Const(!formula.value)
                is And<T> -> Or(dual(formula.left), dual(formula.right))
                is Or<T> -> And(dual(formula.left), dual(formula.right))
                is Var<T> -> Var(formula.value, !formula.isDual)
            }
        }
    }
    
    fun eval(assignment: (T) -> ERegexp): ERegexp = when (this) {
        is Var -> assignment(value)
        is Const -> if (value) ERegexp.top else ERegexp.Zero
        is And -> ERegexp.meet(left.eval(assignment), right.eval(assignment))
        is Or -> ERegexp.plus(left.eval(assignment), right.eval(assignment))
    }
}