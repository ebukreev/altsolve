package dev.bukreev.altsolve.reg

object DerivativeBuilder {
    fun containsEmpty(re: ERegexp): Boolean = when (val eps = epsilon(re)) {
        ERegexp.One -> true
        ERegexp.Zero, ERegexp.top -> false

        else -> error("Unexpected epsilon value: $eps")
    }

    fun epsilon(re: ERegexp): ERegexp = when (re) {
        ERegexp.Zero -> ERegexp.Zero
        ERegexp.One -> ERegexp.One
        is ERegexp.Symbol -> if (re.isDual) ERegexp.top else ERegexp.Zero
        is ERegexp.Plus -> ERegexp.plus(epsilon(re.left), epsilon(re.right))
        is ERegexp.Dot -> ERegexp.meet(epsilon(re.left), epsilon(re.right))
        is ERegexp.Star -> ERegexp.One
        is ERegexp.Dual -> ERegexp.dual(epsilon(re.expr))
    }

    fun getDerivative(a: Char, re: ERegexp): ERegexp {
        return getDerivative(a, ERegListForm.create(re))
    }

    fun getDerivative(a: Char, re: ERegListForm): ERegexp {
        val list = re.list
        if (list.isEmpty()) return ERegexp.Zero

        val head = list.first()

        if (list.size == 1) {
            if (head is ERegexp.Symbol && head.char == a) {
                return ERegexp.One
            }

            if (head is ERegexp.Star) {
                return ERegexp.dot(getDerivative(a, ERegListForm.create(head.expr)), head)
            }

            if (head is ERegexp.Dual) {
                return ERegexp.dual(getDerivative(a, ERegListForm.create(head.expr)))
            }
        }

        val tail = ERegListForm(list.drop(1))
        return when (head) {
            ERegexp.Zero -> ERegexp.Zero

            ERegexp.One -> getDerivative(a, tail)

            is ERegexp.Symbol ->
                if (head.char == a) tail.toRegexp()
                else if (head.isDual) ERegexp.top
                else ERegexp.Zero

            is ERegexp.Plus -> ERegexp.plus(getDerivative(a, ERegListForm(listOf(head.left) + tail.list)),
                getDerivative(a, ERegListForm(listOf(head.right) + tail.list)))

            is ERegexp.Star -> ERegexp.plus(ERegexp.dot(
                    ERegexp.dot(getDerivative(a, ERegListForm.create(head.expr)), head),
                        tail.toRegexp()), getDerivative(a, tail))

            is ERegexp.Dot -> getDerivative(a, ERegListForm(listOf(head.left, head.right) + tail.list))

            is ERegexp.Dual -> ERegexp.dual(getDerivative(a, ERegListForm(listOf(head.expr) +
                    ERegListForm.create(ERegexp.dual(tail.toRegexp())).list)))
        }
    }
}