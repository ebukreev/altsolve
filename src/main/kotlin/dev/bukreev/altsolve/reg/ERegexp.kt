package dev.bukreev.altsolve.reg

sealed class ERegexp {
    data object Zero : ERegexp() {
        override fun toString() = "0"
    }

    data object One : ERegexp() {
        override fun toString() = "1"
    }

    data object Top : ERegexp() {
        override fun toString() = "~0"
    }

    data class Symbol(val char: Char, val isDual: Boolean) : ERegexp() {
        override fun toString() = if (isDual) "~$char" else char.toString()
    }

    data class Plus(val left: ERegexp, val right: ERegexp) : ERegexp() {
        override fun toString() = "($left + $right)"
    }

    data class Meet(val left: ERegexp, val right: ERegexp) : ERegexp() {
        override fun toString() = "($left & $right)"
    }

    data class Dot(val left: ERegexp, val right: ERegexp) : ERegexp() {
        override fun toString() = "($left * $right)"
    }

    data class Star(val expr: ERegexp) : ERegexp() {
        override fun toString() = "($expr)#"
    }

    data class CoStar(val expr: ERegexp) : ERegexp() {
        override fun toString() = "($expr)-#"
    }

    data class Dual(val expr: ERegexp) : ERegexp() {
        override fun toString() = "~($expr)"
    }

    companion object {
        fun symbol(c: Char) = Symbol(c, false)
        fun dualSymbol(c: Char) = Symbol(c, true)
        fun plus(e1: ERegexp, e2: ERegexp) = when {
            e1 is Zero -> e2
            e2 is Zero -> e1
            e1 is Top || e2 is Top -> Top
            e1 == e2 -> e1
            else -> Plus(e1, e2)
        }
        fun meet(e1: ERegexp, e2: ERegexp) = when {
            e1 is Top -> e2
            e2 is Top -> e1
            e1 is Zero || e2 is Zero -> Zero
            e1 == e2 -> e1
            else -> Meet(e1, e2)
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
            is CoStar -> e
            else -> CoStar(e)
        }
        fun dual(e: ERegexp): ERegexp = when (e) {
            is Symbol -> Symbol(e.char, !e.isDual)
            is Plus -> meet(dual(e.left), dual(e.right))
            is Meet -> plus(dual(e.left), dual(e.right))
            is Dot -> Dot(dual(e.left), dual(e.right))
            is Zero -> Top
            is One -> One
            is Top -> Zero
            is Star -> costar(dual(e.expr))
            is CoStar -> star(dual(e.expr))
            is Dual -> e.expr
        }
    }
}