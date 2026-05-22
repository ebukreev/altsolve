package dev.bukreev.altsolve.reg

object DerivativeBuilder {
    fun containsEmpty(re: ERegexp): Boolean = when (re) {
        ERegexp.Zero -> false
        ERegexp.One -> true
        is ERegexp.Symbol -> false
        is ERegexp.Plus -> containsEmpty(re.left) || containsEmpty(re.right)
        is ERegexp.Dot -> containsEmpty(re.left) && containsEmpty(re.right)
        is ERegexp.Star -> true
        is ERegexp.Dual -> TODO()
    }

    fun getDerivative(a: ERegexp.Symbol, re: ERegexp): ERegexp {
        if (a.isDual) TODO()

        return when (re) {
            ERegexp.Zero -> ERegexp.Zero
            ERegexp.One -> ERegexp.Zero
            is ERegexp.Symbol -> if (re.char == a.char) ERegexp.One else ERegexp.Zero
            is ERegexp.Plus -> ERegexp.plus(getDerivative(a, re.left), getDerivative(a, re.right))
            is ERegexp.Dot -> {
                val leftPart = ERegexp.dot(getDerivative(a, re.left), re.right)
                val rightPart = if (containsEmpty(re.left)) getDerivative(a, re.right) else ERegexp.Zero
                ERegexp.plus(leftPart, rightPart)
            }
            is ERegexp.Star -> ERegexp.dot(getDerivative(a, re.expr), ERegexp.Star(re.expr))
            is ERegexp.Dual -> TODO()
        }
    }
}