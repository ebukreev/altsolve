package dev.bukreev.altsolve

import dev.bukreev.altsolve.reg.ERegexp
import kotlin.toString

sealed class BoolFormula<T> {
    data class Var<T>(val value: T) : BoolFormula<T>() {
        override fun toString(): String {
            return value.toString()
        }
    }

    data class Const<T>(val value: Boolean) : BoolFormula<T>() {
        override fun toString(): String {
            return value.toString()
        }
    }

    data class And<T>(val left: BoolFormula<T>, val right: BoolFormula<T>) : BoolFormula<T>() {
        override fun toString(): String {
            return "($left ∧ $right)"
        }
    }

    data class Or<T>(val left: BoolFormula<T>, val right: BoolFormula<T>) : BoolFormula<T>() {
        override fun toString(): String {
            return "($left ∨ $right)"
        }
    }

    companion object {
        fun <T> variable(value: T) = Var(value)
        fun <T> const(value: Boolean) = Const<T>(value)
        fun <T> and(left: BoolFormula<T>, right: BoolFormula<T>): BoolFormula<T> {
            return when {
                left == Const<T>(false) || right == Const<T>(false) -> Const(false)
                left == Const<T>(true) -> right
                right == Const<T>(true) -> left
                left is Var && left == right -> left
                else -> And(left, right)
            }
        }
        fun <T> or(left: BoolFormula<T>, right: BoolFormula<T>): BoolFormula<T> {
            return when {
                left == Const<T>(true) || right == Const<T>(true) -> Const(true)
                left == Const<T>(false) -> right
                right == Const<T>(false) -> left
                left is Var && left == right -> left
                else -> Or(left, right)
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