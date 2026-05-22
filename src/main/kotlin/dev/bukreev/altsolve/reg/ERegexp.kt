package dev.bukreev.altsolve.reg

sealed class ERegexp {
    data object Zero : ERegexp() {
        override fun toString() = "0"
    }

    data object One : ERegexp() {
        override fun toString() = "1"
    }

    data class Symbol(val char: Char, val isDual: Boolean) : ERegexp() {
        override fun toString() = if (isDual) "~$char" else char.toString()
    }

    data class Plus(val left: ERegexp, val right: ERegexp) : ERegexp() {
        override fun toString() = "($left + $right)"
    }

    data class Dot(val left: ERegexp, val right: ERegexp) : ERegexp() {
        override fun toString() = "($left * $right)"
    }

    data class Star(val expr: ERegexp) : ERegexp() {
        override fun toString(): String {
            val exprString = expr.toString()

            return if (exprString.startsWith("(")) "$exprString#" else "($exprString)#"
        }
    }

    data class Dual(val expr: ERegexp) : ERegexp() {
        override fun toString(): String {
            val exprString = expr.toString()

            return if (expr == Zero || exprString.startsWith("(") && !exprString.endsWith("#"))
                "~$exprString" else "~($exprString)"
        }
    }

    companion object {
        val top = Dual(Zero)

        fun symbol(c: Char) = Symbol(c, false)
        fun dualSymbol(c: Char) = Symbol(c, true)
        fun plus(e1: ERegexp, e2: ERegexp) = when {
            e1 is Zero -> e2
            e2 is Zero -> e1
            e1 == top || e2 == top -> top
            e1 == e2 -> e1
            else -> Plus(e1, e2)
        }
        fun meet(e1: ERegexp, e2: ERegexp) = when {
            e1 == top -> e2
            e2 == top -> e1
            e1 is Zero || e2 is Zero -> Zero
            e1 == e2 -> e1
            else -> Dual(plus(dual(e1), dual(e2)))
        }
        fun dot(e1: ERegexp, e2: ERegexp) = when {
            e1 is Zero -> Zero
            e1 is One -> e2
            e2 is One -> e1
            else -> Dot(e1, e2)
        }
        fun star(e: ERegexp) = when (e) {
            is One, is Zero -> One
            is Star -> e
            else -> Star(e)
        }
        fun costar(e: ERegexp) = when (e) {
            is Zero -> Zero
            is One -> One
            else -> Dual(star(dual(e)))
        }
        fun dual(e: ERegexp): ERegexp = when (e) {
            is Symbol -> Symbol(e.char, !e.isDual)
            is Plus -> Dual(e)
            is Dot -> Dot(dual(e.left), dual(e.right))
            is Zero -> top
            is One -> One
            is Star -> Dual(e)
            is Dual -> e.expr
        }
    }
}