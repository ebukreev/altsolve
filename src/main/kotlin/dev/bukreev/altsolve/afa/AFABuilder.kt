package dev.bukreev.altsolve.afa

import dev.bukreev.altsolve.Alphabet
import dev.bukreev.altsolve.BoolFormula
import dev.bukreev.altsolve.reg.toERegexp

class AFABuilder(val alphabet: Set<Char>) {
    private val states = mutableSetOf<Vertex>()
    private val transitions = mutableMapOf<Vertex, BoolFormula<Edge>>()
    private var initialState: Vertex? = null
    private val finalStates = mutableSetOf<Vertex>()

    fun e(name: String): Vertex = Vertex(name, StateType.EXISTENTIAL).also { states.add(it) }
    fun u(name: String): Vertex = Vertex(name, StateType.UNIVERSAL).also { states.add(it) }

    fun Vertex.start(): Vertex {
        initialState = this
        return this
    }

    fun Vertex.final(): Vertex {
        finalStates.add(this)
        return this
    }

    operator fun String.invoke(vertices: Pair<Vertex, Vertex>) {
        val (from, to) = vertices
        val edge = Edge(from, to, this.toERegexp())
        val current = transitions[from]
        val variable = BoolFormula.Var(edge)
        transitions[from] = when (current) {
            null -> variable
            else -> if (from.type == StateType.UNIVERSAL)
                        BoolFormula.and(current, variable)
                    else
                        BoolFormula.or(current, variable)
        }
    }

    operator fun String.invoke(vertex: Vertex, value: Boolean) {
        val current = transitions[vertex]
        val const = BoolFormula.Const<Edge>(value)
        transitions[vertex] = when (current) {
            null -> const
            else -> if (vertex.type == StateType.UNIVERSAL)
                        BoolFormula.and(current, const)
                    else
                        BoolFormula.or(current, const)
        }
    }

    fun build(): AlternatingAutomaton = AlternatingAutomaton(
        states = states,
        alphabet = Alphabet(*alphabet.toCharArray()),
        initialState = initialState ?: error("No start state"),
        finalStates = finalStates,
        transitions = transitions
    )
}

fun afa(vararg alphabet: Char = charArrayOf('a', 'b'), block: AFABuilder.() -> Unit) =
    AFABuilder(alphabet.toSet()).apply(block).build()
