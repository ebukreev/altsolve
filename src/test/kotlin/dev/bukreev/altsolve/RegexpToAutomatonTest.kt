package dev.bukreev.altsolve

import dev.bukreev.altsolve.afa.AlternatingAutomaton
import dev.bukreev.altsolve.afa.Edge
import dev.bukreev.altsolve.afa.afa
import dev.bukreev.altsolve.eqr.toEqr
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class RegexpToAutomatonTest {
    @Test
    fun `single symbol a`() {
        val regexp = "a"

        val automaton = afa {
            val q0 = e("X0").start()
            val q1 = e("X1").final()

            "a"(q0 to q1)
        }

        val eqr = regexp.toEqr()
        val eqrAutomaton = eqr.toAutomaton()

        assertAutomatonEquals(automaton, eqrAutomaton)
    }

    @Test
    fun `single symbol b`() {
        val regexp = "b"

        val automaton = afa {
            val q0 = e("X0").start()
            val q1 = e("X1").final()

            "b"(q0 to q1)
        }

        val eqr = regexp.toEqr()
        val eqrAutomaton = eqr.toAutomaton()

        assertAutomatonEquals(automaton, eqrAutomaton)
    }

    @Test
    fun epsilon() {
        val regexp = "1"

        val automaton = afa {
            val q0 = e("X0").start().final()
        }

        val eqr = regexp.toEqr()
        val eqrAutomaton = eqr.toAutomaton()

        assertAutomatonEquals(automaton, eqrAutomaton)
    }

    @Test
    fun `empty language`() {
        val regexp = "0"

        val automaton = afa {
            val q0 = e("X0").start()
        }

        val eqr = regexp.toEqr()
        val eqrAutomaton = eqr.toAutomaton()

        assertAutomatonEquals(automaton, eqrAutomaton)
    }

    @Test
    fun `a+b`() {
        val regexp = "a+b"

        val automaton = afa {
            val q0 = e("X0").start()
            val q1 = e("X1").final()

            "a"(q0 to q1)
            "b"(q0 to q1)
        }

        val eqr = regexp.toEqr()
        val eqrAutomaton = eqr.toAutomaton()

        assertAutomatonEquals(automaton, eqrAutomaton)
    }

    @Test
    fun `a+b with custom alphabet`() {
        val regexp = "a+b"

        val automaton = afa('a') {
            val q0 = e("X0").start()
            val q1 = e("X1").final()

            "a"(q0 to q1)
        }

        val eqr = regexp.toEqr(Alphabet('a'))
        val eqrAutomaton = eqr.toAutomaton()

        assertAutomatonEquals(automaton, eqrAutomaton)
    }

    @Test
    fun `a&a`() {
        val regexp = "a&a"

        val automaton = afa('a') {
            val q0 = e("X0").start()
            val q1 = e("X1").final()

            "a"(q0 to q1)
        }

        val eqr = regexp.toEqr(Alphabet('a'))
        val eqrAutomaton = eqr.toAutomaton()

        assertAutomatonEquals(automaton, eqrAutomaton)
    }

    @Test
    fun `a&b (empty intersection)`() {
        val regexp = "a&b"

        val automaton = afa {
            e("X0").start()
            e("X1").final()
        }

        val eqr = regexp.toEqr()
        val eqrAutomaton = eqr.toAutomaton()

        assertAutomatonEquals(automaton, eqrAutomaton)
    }

    @Test
    fun `a*b`() {
        val regexp = "a*b"

        val automaton = afa {
            val q0 = e("X0").start()
            val q1 = e("X1")
            val q2 = e("X2").final()

            "a"(q0 to q1)
            "b"(q1 to q2)
        }

        val eqr = regexp.toEqr()
        val eqrAutomaton = eqr.toAutomaton()

        assertAutomatonEquals(automaton, eqrAutomaton)
    }

    @Test
    fun `1*a (epsilon dot a)`() {
        val regexp = "1*a"

        val automaton = afa('a') {
            val q0 = e("X0").start()
            val q1 = e("X1").final()

            "a"(q0 to q1)
        }

        val eqr = regexp.toEqr(Alphabet('a'))
        val eqrAutomaton = eqr.toAutomaton()

        assertAutomatonEquals(automaton, eqrAutomaton)
    }

    @Test
    fun `a*1 (a dot epsilon)`() {
        val regexp = "a*1"

        val automaton = afa('a') {
            val q0 = e("X0").start()
            val q1 = e("X1").final()

            "a"(q0 to q1)
        }

        val eqr = regexp.toEqr(Alphabet('a'))
        val eqrAutomaton = eqr.toAutomaton()

        assertAutomatonEquals(automaton, eqrAutomaton)
    }

    @Test
    fun `a star`() {
        val regexp = "a#"

        val automaton = afa('a') {
            val q0 = e("X0").start().final()

            "a"(q0 to q0)
        }

        val eqr = regexp.toEqr(Alphabet('a'))
        val eqrAutomaton = eqr.toAutomaton()

        assertAutomatonEquals(automaton, eqrAutomaton)
    }

    @Test
    fun `(a+b) star`() {
        val regexp = "(a+b)#"

        val automaton = afa {
            val q0 = e("X0").start().final()

            "a"(q0 to q0)
            "b"(q0 to q0)
        }

        val eqr = regexp.toEqr()
        val eqrAutomaton = eqr.toAutomaton()

        assertAutomatonEquals(automaton, eqrAutomaton)
    }

    @Test
    fun `(a) star with single alphabet`() {
        val regexp = "a#"

        val automaton = afa('a') {
            val q0 = e("X0").start().final()

            "a"(q0 to q0)
        }

        val eqr = regexp.toEqr(Alphabet('a'))
        val eqrAutomaton = eqr.toAutomaton()

        assertAutomatonEquals(automaton, eqrAutomaton)
    }

    @Test
    fun `a*b*c`() {
        val regexp = "a*b*c"

        val automaton = afa('a', 'b', 'c') {
            val q0 = e("X0").start()
            val q1 = e("X1")
            val q2 = e("X2")
            val q3 = e("X3")
            val q4 = e("X4").final()

            "a"(q0 to q1)
            "a"(q1 to q2)
            "b"(q1 to q3)
            "c"(q3 to q4)
        }

        val eqr = regexp.toEqr(Alphabet('a', 'b', 'c'))
        val eqrAutomaton = eqr.toAutomaton()

        assertAutomatonEquals(automaton, eqrAutomaton)
    }

    @Test
    fun `(a+b)*c`() {
        val regexp = "(a+b)*c"

        val automaton = afa('a', 'b', 'c') {
            val q0 = e("X0").start()
            val q1 = e("X1")
            val q2 = e("X2").final()

            "a"(q0 to q1)
            "b"(q0 to q1)
            "c"(q1 to q2)
        }

        val eqr = regexp.toEqr(Alphabet('a', 'b', 'c'))
        val eqrAutomaton = eqr.toAutomaton()

        assertAutomatonEquals(automaton, eqrAutomaton)
    }

    @Test
    fun `a*ba*`() {
        val regexp = "a#*b*a#"

        val automaton = afa {
            val q0 = e("X0").start()
            val q1 = e("X1")
            val q2 = e("X2").final()
            val q3 = e("X3")

            "a"(q0 to q1)
            "b"(q0 to q2)
            "a"(q1 to q1)
            "a"(q2 to q2)
            "b"(q1 to q2)
            "b"(q2 to q3)
        }

        val eqr = regexp.toEqr()
        val eqrAutomaton = eqr.toAutomaton()

        assertAutomatonEquals(automaton, eqrAutomaton)
    }


    private fun assertAutomatonEquals(expected: AlternatingAutomaton, actual: AlternatingAutomaton) {
        assertEquals(expected.alphabet, actual.alphabet)

        assertEquals(expected.states.size, actual.states.size)

        assertEquals(expected.initialState.id, actual.initialState.id)

        val expectedFinalIds = expected.finalStates.map { it.id }.toSet()
        val actualFinalIds = actual.finalStates.map { it.id }.toSet()
        assertEquals(expectedFinalIds, actualFinalIds)

        for ((expectedState, expectedFormula) in expected.transitions) {
            val actualState = actual.states.find { it.id == expectedState.id }
            assertNotNull(actualState)

            val actualFormula = actual.transitions[actualState]
            assertNotNull(actualFormula)

            assertFormulasEqual(expectedFormula, actualFormula!!)
        }
    }

    private fun assertFormulasEqual(expected: ABoolFormula<Edge>, actual: ABoolFormula<Edge>) {
        when (expected) {
            is ABoolFormula.Const if actual is ABoolFormula.Const -> {
                assertEquals(expected.value, actual.value)
            }

            is ABoolFormula.Var if actual is ABoolFormula.Var -> {
                assertEquals(expected.value.to.id, actual.value.to.id)
                assertEquals(expected.value.from.id, actual.value.from.id)
                assertEquals(expected.value.expression.toString(), actual.value.expression.toString())
            }

            is ABoolFormula.And if actual is ABoolFormula.And -> {
                assertFormulasEqual(expected.left, actual.left)
                assertFormulasEqual(expected.right, actual.right)
            }

            is ABoolFormula.Or if actual is ABoolFormula.Or -> {
                val expectedEdges = collectEdges(expected)
                val actualEdges = collectEdges(actual)
                assertEquals(expectedEdges, actualEdges)
            }

            else -> fail("Different formula types: expected ${expected::class.simpleName}, actual ${actual::class.simpleName}")
        }
    }

    private fun collectEdges(formula: ABoolFormula<Edge>): Set<Edge> {
        val edges = mutableSetOf<Edge>()
        fun collect(f: ABoolFormula<Edge>) {
            when (f) {
                is ABoolFormula.Var -> edges.add(f.value)
                is ABoolFormula.And -> {
                    collect(f.left)
                    collect(f.right)
                }
                is ABoolFormula.Or -> {
                    collect(f.left)
                    collect(f.right)
                }
                is ABoolFormula.Const -> {}
            }
        }
        collect(formula)
        return edges
    }
}