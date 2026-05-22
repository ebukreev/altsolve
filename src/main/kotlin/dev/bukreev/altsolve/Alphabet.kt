package dev.bukreev.altsolve

data class Alphabet(private val symbolsToNotOrthogonal: Map<Char, Set<Char>>) {
    constructor(vararg symbols: Char = charArrayOf('a', 'b')) :
            this(symbols.associateWith { emptySet<Char>() })

    val symbols = symbolsToNotOrthogonal.keys

    fun getNotOrthogonal(symbol: Char) = symbolsToNotOrthogonal[symbol]!!

    override fun toString(): String {
        return buildString {
            for ((i, symbol) in symbols.sorted().withIndex()) {
                if (i > 0) append("; ")
                append(symbol)

                val notOrthogonal = getNotOrthogonal(symbol)
                if (notOrthogonal.isNotEmpty()) {
                    append(" [${notOrthogonal.sorted().joinToString(", ")}]")
                }
            }
        }
    }
}