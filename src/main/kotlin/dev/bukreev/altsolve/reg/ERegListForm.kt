package dev.bukreev.altsolve.reg

data class ERegListForm(val list: List<ERegexp>) {

    fun toRegexp(): ERegexp {
        if (list.isEmpty()) return ERegexp.Zero
        return list.reduce { e1, e2, -> ERegexp.dot(e1, e2) }
    }

    companion object {
        fun create(regexp: ERegexp): ERegListForm {
            if (regexp is ERegexp.Dot) {
                return ERegListForm(create(regexp.left).list + create(regexp.right).list)
            }

            return ERegListForm(listOf(regexp))
        }
    }
}