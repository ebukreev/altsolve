package dev.bukreev.altsolve.afa

import dev.bukreev.altsolve.Alphabet
import dev.bukreev.altsolve.BoolFormula
import dev.bukreev.altsolve.reg.ERegexp
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
import java.util.stream.Stream

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class AFABuilderTest {

    @Test
    fun `test create simple automaton`() {
        val automaton = afa {
            val q0 = e("q0").start()
            val q1 = e("q1").final()

            "a"(q0 to q1)
        }

        assertEquals(Alphabet('a', 'b'), automaton.alphabet)
        assertEquals(2, automaton.states.size)
        assertTrue(automaton.states.any { it.id == "q0" && it.type == StateType.EXISTENTIAL })
        assertTrue(automaton.states.any { it.id == "q1" && it.type == StateType.EXISTENTIAL })
        assertEquals(Vertex("q0", StateType.EXISTENTIAL), automaton.initialState)
        assertEquals(setOf(Vertex("q1", StateType.EXISTENTIAL)), automaton.finalStates)
    }

    @Test
    fun `test create automaton with universal states`() {
        val automaton = afa {
            val q0 = e("start").start()
            val q1 = u("mid")
            val q2 = e("end").final()

            "a"(q0 to q1)
            "b"(q1 to q2)
        }

        val universalStates = automaton.states.filter { it.type == StateType.UNIVERSAL }
        assertEquals(1, universalStates.size)
        assertEquals("mid", universalStates.first().id)
    }

    @Test
    fun `test automaton with multiple transitions from same state`() {
        val automaton = afa {
            val q0 = e("q0").start()
            val q1 = e("q1").final()
            val q2 = e("q2").final()

            "a"(q0 to q1)
            "b"(q0 to q2)
        }

        val transition = automaton.transitions[Vertex("q0", StateType.EXISTENTIAL)]
        assertNotNull(transition)
        assertTrue(transition is BoolFormula.Or)
    }

    @Test
    fun `test automaton with universal state uses AND for multiple transitions`() {
        val automaton = afa {
            val q0 = u("q0").start().final()
            val q1 = e("q1")
            val q2 = e("q2")

            "a"(q0 to q1)
            "b"(q0 to q2)
        }

        val transition = automaton.transitions[Vertex("q0", StateType.UNIVERSAL)]
        assertNotNull(transition)
        assertTrue(transition is BoolFormula.And)
    }

    @Test
    fun `test automaton with self-loop`() {
        val automaton = afa {
            val q0 = e("q0").start().final()

            "a"(q0 to q0)
        }

        val transition = automaton.transitions[Vertex("q0", StateType.EXISTENTIAL)]
        assertNotNull(transition)

        when (transition) {
            is BoolFormula.Var -> {
                assertEquals("q0", transition.value.to.id)
            }
            else -> fail("Expected Var transition")
        }
    }

    @Test
    fun `test automaton with epsilon transition`() {
        val automaton = afa {
            val q0 = e("q0").start()
            val q1 = e("q1").final()

            "1"(q0 to q1)
        }

        val transition = automaton.transitions[Vertex("q0", StateType.EXISTENTIAL)]
        assertNotNull(transition)

        when (transition) {
            is BoolFormula.Var -> {
                assertEquals(ERegexp.One, transition.value.expression)
            }
            else -> fail("Expected Var transition")
        }
    }

    @Test
    fun `test automaton with complex regular expressions`() {
        val automaton = afa {
            val q0 = e("q0").start()
            val q1 = e("q1").final()

            "a*b"(q0 to q1)
            "(a+b)#"(q1 to q1)
        }

        val transitions = automaton.transitions
        assertEquals(2, transitions.size)
    }

    @Test
    fun `test automaton with dual symbols`() {
        val automaton = afa {
            val q0 = e("q0").start()
            val q1 = e("q1").final()

            "~a"(q0 to q1)
        }

        val transition = automaton.transitions[Vertex("q0", StateType.EXISTENTIAL)]
        assertNotNull(transition)

        when (transition) {
            is BoolFormula.Var -> {
                val expression = transition.value.expression
                assertTrue(expression is ERegexp.Symbol && expression.isDual)
            }
            else -> fail("Expected Var transition")
        }
    }

    @Test
    fun `test automaton with custom alphabet`() {
        val automaton = afa('x', 'y', 'z') {
            val q0 = e("q0").start()
            val q1 = e("q1").final()

            "x"(q0 to q1)
            "y"(q0 to q0)
        }

        assertEquals(Alphabet('x', 'y', 'z'), automaton.alphabet)
    }

    @Test
    fun `test automaton with single character alphabet`() {
        val automaton = afa('a') {
            val q0 = e("q0").start().final()
            "a"(q0 to q0)
        }

        assertEquals(Alphabet('a'), automaton.alphabet)
    }

    @Test
    fun `test automaton with default alphabet`() {
        val automaton = afa {
            val q0 = e("q0").start()
            val q1 = e("q1").final()
            "a"(q0 to q1)
        }

        assertEquals(Alphabet('a', 'b'), automaton.alphabet)
    }

    @Test
    fun `test multiple final states`() {
        val automaton = afa {
            val q0 = e("q0").start()
            val q1 = e("q1").final()
            val q2 = e("q2").final()

            "a"(q0 to q1)
            "b"(q0 to q2)
        }

        assertEquals(2, automaton.finalStates.size)
        assertTrue(automaton.finalStates.any { it.id == "q1" })
        assertTrue(automaton.finalStates.any { it.id == "q2" })
    }

    @Test
    fun `test start state is correctly set`() {
        val automaton = afa {
            val q0 = e("start").start()
            val q1 = e("other")

            "a"(q0 to q1)
        }

        assertEquals("start", automaton.initialState.id)
    }

    @Test
    fun `test state can be both start and final`() {
        val automaton = afa {
            val q0 = e("q0").start().final()
            "a"(q0 to q0)
        }

        assertEquals(automaton.initialState.id, "q0")
        assertTrue(automaton.finalStates.map { it.id }.contains("q0"))
    }

    @Test
    fun `test universal state can be final`() {
        val automaton = afa {
            val q0 = e("q0").start()
            val q1 = u("q1").final()

            "a"(q0 to q1)
        }

        assertTrue(automaton.finalStates.any { it.type == StateType.UNIVERSAL })
    }

    @Test
    fun `test build fails without start state`() {
        val exception = assertThrows(IllegalStateException::class.java) {
            afa {
                val q0 = e("q0")
                val q1 = e("q1")
                "a"(q0 to q1)
            }
        }
        assertTrue(exception.message?.contains("No start state") ?: false)
    }

    @Test
    fun `test build succeeds with only start state`() {
        val automaton = afa {
            val q0 = e("q0").start()
        }

        assertEquals(1, automaton.states.size)
        assertTrue(automaton.finalStates.isEmpty())
    }

    @Test
    fun `test automaton for language a star`() {
        val automaton = afa('a') {
            val q0 = e("q0").start().final()
            "a"(q0 to q0)
        }

        val transition = automaton.transitions.toList().first { it.first.id == "q0" }.second
        assertNotNull(transition)

        when (transition) {
            is BoolFormula.Var -> {
                assertEquals("q0", transition.value.to.id)
                assertEquals(ERegexp.symbol('a'), transition.value.expression)
            }
            else -> fail("Expected Var transition")
        }
    }

    @Test
    fun `test automaton for language a+b`() {
        val automaton = afa {
            val q0 = e("q0").start()
            val q1 = e("q1").final()

            "a"(q0 to q1)
            "b"(q0 to q1)
        }

        val transition = automaton.transitions.toList().first { it.first.id == "q0" }.second
        assertNotNull(transition)
        assertTrue(transition is BoolFormula.Or)
    }

    @Test
    fun `test automaton from paper example structure`() {
        val automaton = afa {
            val q0 = e("q0").start()
            val q1 = e("q1")
            val q2 = e("q2").final()

            "a"(q0 to q1)
            "a"(q1 to q2)
            "a"(q2 to q2)
        }

        assertEquals(3, automaton.states.size)
        assertEquals(3, automaton.transitions.size)
        assertTrue(automaton.transitions.map { it.key.id }.contains("q0"))
        assertTrue(automaton.transitions.map { it.key.id }.contains("q1"))
        assertTrue(automaton.transitions.map { it.key.id }.contains("q2"))
    }

    @Test
    fun `test existential state accumulates transitions with OR`() {
        val automaton = afa {
            val q0 = e("q0").start()
            val q1 = e("q1").final()
            val q2 = e("q2").final()

            "a"(q0 to q1)
            "b"(q0 to q2)
            "c"(q0 to q1)
        }

        val transition = automaton.transitions.toList().first { it.first.id == "q0" }.second
        assertNotNull(transition)

        fun countVars(formula: BoolFormula<Edge>): Int = when (formula) {
            is BoolFormula.Var -> 1
            is BoolFormula.Or -> countVars(formula.left) + countVars(formula.right)
            is BoolFormula.And -> countVars(formula.left) + countVars(formula.right)
            is BoolFormula.Const -> 0
        }

        assertEquals(3, countVars(transition))
    }

    @Test
    fun `test universal state accumulates transitions with AND`() {
        val automaton = afa {
            val q0 = u("q0").start().final()
            val q1 = e("q1")
            val q2 = e("q2")

            "a"(q0 to q1)
            "b"(q0 to q2)
            "c"(q0 to q1)
        }

        val transition = automaton.transitions.toList().first { it.first.id == "q0" }.second
        assertNotNull(transition)

        fun countVars(formula: BoolFormula<Edge>): Int = when (formula) {
            is BoolFormula.Var -> 1
            is BoolFormula.And -> countVars(formula.left) + countVars(formula.right)
            is BoolFormula.Or -> countVars(formula.left) + countVars(formula.right)
            is BoolFormula.Const -> 0
        }

        assertEquals(3, countVars(transition))
    }

    @Test
    fun `test chained transitions`() {
        val automaton = afa {
            val q0 = e("q0").start()
            val q1 = e("q1")
            val q2 = e("q2").final()

            "a"(q0 to q1)
            "b"(q1 to q2)
        }

        assertTrue(automaton.transitions.map { it.key.id }.contains("q0"))
        assertTrue(automaton.transitions.map { it.key.id }.contains("q1"))
    }

    @ParameterizedTest
    @MethodSource("transitionTypeProvider")
    fun `test transition accumulation respects state type`(stateType: StateType, expectedAccumulator: String) {
        val automaton = if (stateType == StateType.EXISTENTIAL) {
            afa {
                val q = e("q").start()
                val q1 = e("q1")
                val q2 = e("q2")
                "a"(q to q1)
                "b"(q to q2)
            }
        } else {
            afa {
                val q = u("q").start()
                val q1 = e("q1")
                val q2 = e("q2")
                "a"(q to q1)
                "b"(q to q2)
            }
        }

        val transition = automaton.transitions.firstNotNullOf { (state, _) ->
            if (state.id == "q") automaton.transitions[state] else null
        }

        if (expectedAccumulator == "OR") {
            assertTrue(transition is BoolFormula.Or ||
                    (transition is BoolFormula.Var && automaton.transitions.size == 1))
        } else {
            assertTrue(transition is BoolFormula.And ||
                    (transition is BoolFormula.Var && automaton.transitions.size == 1))
        }
    }

    fun transitionTypeProvider(): Stream<Arguments> = Stream.of(
        Arguments.of(StateType.EXISTENTIAL, "OR"),
        Arguments.of(StateType.UNIVERSAL, "AND")
    )

    @Test
    fun `test complete automaton creation and validation`() {
        val automaton = afa('a', 'b', 'c') {
            val start = e("start").start()
            val mid = u("mid")
            val end = e("end").final()

            "a"(start to mid)
            "b"(mid to end)
            "c"(mid to mid)
            "a"(end to end)
        }

        assertEquals(3, automaton.states.size)

        assertTrue(automaton.states.any { it.id == "start" && it.type == StateType.EXISTENTIAL })
        assertTrue(automaton.states.any { it.id == "mid" && it.type == StateType.UNIVERSAL })
        assertTrue(automaton.states.any { it.id == "end" && it.type == StateType.EXISTENTIAL })

        assertEquals(Vertex("start", StateType.EXISTENTIAL), automaton.initialState)
        assertEquals(setOf(Vertex("end", StateType.EXISTENTIAL)), automaton.finalStates)

        assertEquals(Alphabet('a', 'b', 'c'), automaton.alphabet)

        assertEquals(3, automaton.transitions.size)
    }

    @Test
    fun `test automaton with duplicate transitions`() {
        val automaton = afa {
            val q0 = e("q0").start()
            val q1 = e("q1").final()

            "a"(q0 to q1)
            "a"(q0 to q1)
        }

        val transition = automaton.transitions.toList().first { it.first.id == "q0" }.second
        assertNotNull(transition)

        fun countVars(formula: BoolFormula<Edge>): Int = when (formula) {
            is BoolFormula.Var -> 1
            is BoolFormula.Or -> countVars(formula.left) + countVars(formula.right)
            is BoolFormula.And -> countVars(formula.left) + countVars(formula.right)
            is BoolFormula.Const -> 0
        }

        assertTrue(countVars(transition) in 1..2)
    }
}