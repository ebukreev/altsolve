package dev.bukreev.altsolve.eqr

import dev.bukreev.altsolve.Alphabet
import dev.bukreev.altsolve.BoolFormula
import dev.bukreev.altsolve.afa.StateType
import dev.bukreev.altsolve.afa.Vertex
import dev.bukreev.altsolve.reg.ERegexp
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
import java.util.stream.Stream

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class EquationalRepresentationTest {

    private fun createSimpleExistentialEquation(): Equation {
        val v0 = Variable("X0")
        val v1 = Variable("X1")
        return Equation(
            type = StateType.EXISTENTIAL,
            variable = v0,
            containsEmpty = false,
            transitions = mapOf(
                ERegexp.Symbol('a', false) to BoolFormula.Var(v1),
                ERegexp.Symbol('b', false) to BoolFormula.Var(v0)
            )
        )
    }

    private fun createUniversalEquation(): Equation {
        val v0 = Variable("Y0")
        val v1 = Variable("Y1")
        val v2 = Variable("Y2")
        return Equation(
            type = StateType.UNIVERSAL,
            variable = v0,
            containsEmpty = true,
            transitions = mapOf(
                ERegexp.Symbol('a', false) to BoolFormula.and(
                    BoolFormula.Var(v1),
                    BoolFormula.Var(v2)
                )
            )
        )
    }

    private fun createComplexEquation(): Equation {
        val v0 = Variable("Z0")
        val v1 = Variable("Z1")
        val v2 = Variable("Z2")
        return Equation(
            type = StateType.EXISTENTIAL,
            variable = v0,
            containsEmpty = true,
            transitions = mapOf(
                ERegexp.Symbol('a', false) to BoolFormula.or(
                    BoolFormula.Var(v1),
                    BoolFormula.Var(v2)
                ),
                ERegexp.Symbol('b', false) to BoolFormula.and(
                    BoolFormula.Var(v1),
                    BoolFormula.Var(v2)
                )
            )
        )
    }

    @Test
    fun `test equation toString for existential type`() {
        val equation = createSimpleExistentialEquation()
        val expected = "X0 = a*X1 + b*X0"
        assertEquals(expected, equation.toString())
    }

    @Test
    fun `test equation toString for existential with empty`() {
        val v0 = Variable("X0")
        val v1 = Variable("X1")
        val equation = Equation(
            type = StateType.EXISTENTIAL,
            variable = v0,
            containsEmpty = true,
            transitions = mapOf(
                ERegexp.Symbol('a', false) to BoolFormula.Var(v1)
            )
        )
        val expected = "X0 = a*X1 + 1"
        assertEquals(expected, equation.toString())
    }

    @Test
    fun `test equation toString for universal type`() {
        val equation = createUniversalEquation()
        val expected = "Y0 = a*(Y1 ∧ Y2) & 1"
        assertEquals(expected, equation.toString())
    }

    @Test
    fun `test equation toString with no transitions and no empty`() {
        val v0 = Variable("X0")
        val equation = Equation(
            type = StateType.EXISTENTIAL,
            variable = v0,
            containsEmpty = false,
            transitions = emptyMap()
        )
        val expected = "X0 = 0"
        assertEquals(expected, equation.toString())
    }

    @Test
    fun `test equation toString with only empty`() {
        val v0 = Variable("X0")
        val equation = Equation(
            type = StateType.EXISTENTIAL,
            variable = v0,
            containsEmpty = true,
            transitions = emptyMap()
        )
        val expected = "X0 = 1"
        assertEquals(expected, equation.toString())
    }

    @Test
    fun `test equation toString with complex formula`() {
        val equation = createComplexEquation()
        assertTrue(equation.toString().contains("a*(Z1 ∨ Z2)"))
        assertTrue(equation.toString().contains("b*(Z1 ∧ Z2)"))
        assertTrue(equation.toString().contains("+ 1"))
    }

    @Test
    fun `test equational representation toString`() {
        val v0 = Variable("X0")
        val v1 = Variable("X1")
        val equation = Equation(
            type = StateType.EXISTENTIAL,
            variable = v0,
            containsEmpty = false,
            transitions = mapOf(
                ERegexp.Symbol('a', false) to BoolFormula.Var(v1)
            )
        )
        val eqRep = EquationalRepresentation(
            alphabet = Alphabet('a', 'b'),
            equations = listOf(equation),
            startVariable = v0
        )

        val result = eqRep.toString()
        assertTrue(result.contains("X0 = a*X1"))
    }

    @Test
    fun `test toAutomaton with single existential equation`() {
        val v0 = Variable("q0")
        val v1 = Variable("q1")
        val equation = Equation(
            type = StateType.EXISTENTIAL,
            variable = v0,
            containsEmpty = false,
            transitions = mapOf(
                ERegexp.Symbol('a', false) to BoolFormula.Var(v1)
            )
        )

        val eqq1 = Equation(
            type = StateType.EXISTENTIAL,
            variable = v1,
            containsEmpty = false,
            transitions = emptyMap()
        )

        val eqRep = EquationalRepresentation(
            alphabet = Alphabet('a'),
            equations = listOf(equation, eqq1),
            startVariable = v0
        )

        val automaton = eqRep.toAutomaton()

        assertEquals(2, automaton.states.size)
        assertTrue(automaton.states.any { it.id == "q0" && it.type == StateType.EXISTENTIAL })
        assertEquals(Vertex("q0", StateType.EXISTENTIAL), automaton.initialState)
        assertTrue(automaton.finalStates.isEmpty())
        assertTrue(automaton.transitions.containsKey(Vertex("q0", StateType.EXISTENTIAL)))
    }

    @Test
    fun `test toAutomaton with final state`() {
        val v0 = Variable("q0")
        val equation = Equation(
            type = StateType.EXISTENTIAL,
            variable = v0,
            containsEmpty = true,
            transitions = emptyMap()
        )

        val eqRep = EquationalRepresentation(
            alphabet = Alphabet('a'),
            equations = listOf(equation),
            startVariable = v0
        )

        val automaton = eqRep.toAutomaton()

        assertEquals(1, automaton.finalStates.size)
        assertTrue(automaton.finalStates.contains(Vertex("q0", StateType.EXISTENTIAL)))
    }

    @Test
    fun `test toAutomaton with multiple equations`() {
        val v0 = Variable("q0")
        val v1 = Variable("q1")

        val eq0 = Equation(
            type = StateType.EXISTENTIAL,
            variable = v0,
            containsEmpty = false,
            transitions = mapOf(
                ERegexp.Symbol('a', false) to BoolFormula.Var(v1)
            )
        )

        val eq1 = Equation(
            type = StateType.EXISTENTIAL,
            variable = v1,
            containsEmpty = true,
            transitions = emptyMap()
        )

        val eqRep = EquationalRepresentation(
            alphabet = Alphabet('a'),
            equations = listOf(eq0, eq1),
            startVariable = v0
        )

        val automaton = eqRep.toAutomaton()

        assertEquals(2, automaton.states.size)
        assertTrue(automaton.states.any { it.id == "q0" })
        assertTrue(automaton.states.any { it.id == "q1" })
        assertEquals(Vertex("q0", StateType.EXISTENTIAL), automaton.initialState)
        assertEquals(1, automaton.finalStates.size)
        assertTrue(automaton.finalStates.contains(Vertex("q1", StateType.EXISTENTIAL)))
    }

    @Test
    fun `test toAutomaton with universal state`() {
        val v0 = Variable("q0")
        val v1 = Variable("q1")
        val v2 = Variable("q2")

        val equation = Equation(
            type = StateType.UNIVERSAL,
            variable = v0,
            containsEmpty = false,
            transitions = mapOf(
                ERegexp.Symbol('a', false) to BoolFormula.and(
                    BoolFormula.Var(v1),
                    BoolFormula.Var(v2)
                )
            )
        )

        val eqq1 = Equation(
            type = StateType.EXISTENTIAL,
            variable = v1,
            containsEmpty = true,
            transitions = emptyMap()
        )

        val eqq2 = Equation(
            type = StateType.EXISTENTIAL,
            variable = v2,
            containsEmpty = true,
            transitions = emptyMap()
        )

        val eqRep = EquationalRepresentation(
            alphabet = Alphabet('a'),
            equations = listOf(equation, eqq1, eqq2),
            startVariable = v0
        )

        val automaton = eqRep.toAutomaton()

        val vertex = Vertex("q0", StateType.UNIVERSAL)
        assertEquals(StateType.UNIVERSAL, automaton.states.first().type)
        assertTrue(automaton.transitions.containsKey(vertex))
    }

    @Test
    fun `test toAutomaton with complex boolean formula`() {
        val v0 = Variable("q0")
        val v1 = Variable("q1")
        val v2 = Variable("q2")

        val equation = Equation(
            type = StateType.EXISTENTIAL,
            variable = v0,
            containsEmpty = true,
            transitions = mapOf(
                ERegexp.Symbol('a', false) to BoolFormula.or(
                    BoolFormula.Var(v1),
                    BoolFormula.and(
                        BoolFormula.Var(v2),
                        BoolFormula.Var(v1)
                    )
                )
            )
        )

        val eqq1 = Equation(
            type = StateType.EXISTENTIAL,
            variable = v1,
            containsEmpty = true,
            transitions = emptyMap()
        )

        val eqq2 = Equation(
            type = StateType.EXISTENTIAL,
            variable = v2,
            containsEmpty = true,
            transitions = emptyMap()
        )

        val eqRep = EquationalRepresentation(
            alphabet = Alphabet('a'),
            equations = listOf(equation, eqq1, eqq2),
            startVariable = v0
        )

        val automaton = eqRep.toAutomaton()

        assertNotNull(automaton.transitions[Vertex("q0", StateType.EXISTENTIAL)])
    }

    @Test
    fun `test toAutomaton with multiple transitions per symbol`() {
        val v0 = Variable("q0")
        val v1 = Variable("q1")

        val equation = Equation(
            type = StateType.EXISTENTIAL,
            variable = v0,
            containsEmpty = false,
            transitions = mapOf(
                ERegexp.Symbol('a', false) to BoolFormula.or(
                    BoolFormula.Var(v1),
                    BoolFormula.Var(v1)
                )
            )
        )

        val eqq1 = Equation(
            type = StateType.EXISTENTIAL,
            variable = v1,
            containsEmpty = true,
            transitions = emptyMap()
        )

        val eqRep = EquationalRepresentation(
            alphabet = Alphabet('a'),
            equations = listOf(equation, eqq1),
            startVariable = v0
        )

        val automaton = eqRep.toAutomaton()
        assertNotNull(automaton)
    }

    @Test
    fun `test automaton for a* language`() {
        val v0 = Variable("X0")
        val equation = Equation(
            type = StateType.EXISTENTIAL,
            variable = v0,
            containsEmpty = true,
            transitions = mapOf(
                ERegexp.Symbol('a', false) to BoolFormula.Var(v0)
            )
        )

        val eqRep = EquationalRepresentation(
            alphabet = Alphabet('a'),
            equations = listOf(equation),
            startVariable = v0
        )

        val automaton = eqRep.toAutomaton()

        assertEquals(1, automaton.states.size)
        assertEquals(1, automaton.finalStates.size)

        val vertex = Vertex("X0", StateType.EXISTENTIAL)
        assertTrue(automaton.transitions.containsKey(vertex))
    }

    @Test
    fun `test automaton for a+b language`() {
        val v0 = Variable("X0")
        val v1 = Variable("X1")

        val eq0 = Equation(
            type = StateType.EXISTENTIAL,
            variable = v0,
            containsEmpty = false,
            transitions = mapOf(
                ERegexp.Symbol('a', false) to BoolFormula.Var(v1),
                ERegexp.Symbol('b', false) to BoolFormula.Var(v1)
            )
        )

        val eq1 = Equation(
            type = StateType.EXISTENTIAL,
            variable = v1,
            containsEmpty = true,
            transitions = emptyMap()
        )

        val eqRep = EquationalRepresentation(
            alphabet = Alphabet('a', 'b'),
            equations = listOf(eq0, eq1),
            startVariable = v0
        )

        val automaton = eqRep.toAutomaton()

        assertEquals(2, automaton.states.size)
        assertEquals(1, automaton.finalStates.size)
        assertTrue(automaton.finalStates.any { it.id == "X1" })
    }

    @ParameterizedTest
    @MethodSource("automatonPropertiesProvider")
    fun `test automaton properties`(
        testName: String,
        equations: List<Equation>,
        expectedStateCount: Int,
        expectedFinalCount: Int
    ) {
        val eqRep = EquationalRepresentation(
            alphabet = Alphabet('a', 'b'),
            equations = equations,
            startVariable = equations.first().variable
        )

        val automaton = eqRep.toAutomaton()

        assertEquals(expectedStateCount, automaton.states.size)
        assertEquals(expectedFinalCount, automaton.finalStates.size)
        assertEquals(equations.size, automaton.transitions.size)
    }

    fun automatonPropertiesProvider(): Stream<Arguments> = Stream.of(
        Arguments.of(
            "Single state no final",
            listOf(Equation(
                StateType.EXISTENTIAL, Variable("q0"), false, emptyMap()
            )),
            1, 0
        ),
        Arguments.of(
            "Single state final",
            listOf(Equation(
                StateType.EXISTENTIAL, Variable("q0"), true, emptyMap()
            )),
            1, 1
        ),
        Arguments.of(
            "Two states chain",
            listOf(
                Equation(StateType.EXISTENTIAL, Variable("q0"), false,
                    mapOf(ERegexp.Symbol('a', false) to BoolFormula.Var(Variable("q1")))),
                Equation(StateType.EXISTENTIAL, Variable("q1"), true, emptyMap())
            ),
            2, 1
        )
    )

    @Test
    fun `test transformToEdgeFormula with variable`() {
        val v0 = Variable("q0")
        val v1 = Variable("q1")
        val varToVertex = mapOf(
            v0 to Vertex("q0", StateType.EXISTENTIAL),
            v1 to Vertex("q1", StateType.EXISTENTIAL)
        )
        val fromVertex = Vertex("q0", StateType.EXISTENTIAL)
        val symbol = ERegexp.Symbol('a', false)

        val formula = BoolFormula.Var(v1)

        val eqq1 = Equation(
            type = StateType.EXISTENTIAL,
            variable = v1,
            containsEmpty = true,
            transitions = emptyMap()
        )

        val eqRep = EquationalRepresentation(
            alphabet = Alphabet('a'),
            equations = listOf(
                Equation(
                    StateType.EXISTENTIAL, v0, false,
                    mapOf(symbol to formula)
                ), eqq1
            ),
            startVariable = v0
        )

        val automaton = eqRep.toAutomaton()
        assertNotNull(automaton)
    }

    @Test
    fun `test with dual symbols in equations`() {
        val v0 = Variable("q0")
        val v1 = Variable("q1")

        val equation = Equation(
            type = StateType.EXISTENTIAL,
            variable = v0,
            containsEmpty = false,
            transitions = mapOf(
                ERegexp.Symbol('a', true) to BoolFormula.Var(v1)
            )
        )

        val eqq1 = Equation(
            type = StateType.EXISTENTIAL,
            variable = v1,
            containsEmpty = true,
            transitions = emptyMap()
        )

        val eqRep = EquationalRepresentation(
            alphabet = Alphabet('a'),
            equations = listOf(equation, eqq1),
            startVariable = v0
        )

        val automaton = eqRep.toAutomaton()

        val vertex = Vertex("q0", StateType.EXISTENTIAL)
        assertTrue(automaton.transitions.containsKey(vertex))
    }

    @Test
    fun `test with multiple symbols in alphabet`() {
        val v0 = Variable("q0")
        val v1 = Variable("q1")

        val equation = Equation(
            type = StateType.EXISTENTIAL,
            variable = v0,
            containsEmpty = false,
            transitions = mapOf(
                ERegexp.Symbol('a', false) to BoolFormula.Var(v1),
                ERegexp.Symbol('b', false) to BoolFormula.Var(v0),
                ERegexp.Symbol('c', false) to BoolFormula.Var(v1)
            )
        )

        val eqq1 = Equation(
            type = StateType.EXISTENTIAL,
            variable = v1,
            containsEmpty = true,
            transitions = emptyMap()
        )

        val eqRep = EquationalRepresentation(
            alphabet = Alphabet('a', 'b', 'c'),
            equations = listOf(equation, eqq1),
            startVariable = v0
        )

        val automaton = eqRep.toAutomaton()
        assertEquals(Alphabet('a', 'b', 'c'), automaton.alphabet)
    }

    @Test
    fun `test round trip consistency`() {
        val v0 = Variable("q0")
        val v1 = Variable("q1")

        val originalEqRep = EquationalRepresentation(
            alphabet = Alphabet('a', 'b'),
            equations = listOf(
                Equation(
                    StateType.EXISTENTIAL, v0, false,
                    mapOf(
                        ERegexp.Symbol('a', false) to BoolFormula.Var(v1),
                        ERegexp.Symbol('b', false) to BoolFormula.Var(v0)
                    )
                ),
                Equation(
                    StateType.EXISTENTIAL, v1, true,
                    emptyMap()
                )
            ),
            startVariable = v0
        )

        val automaton = originalEqRep.toAutomaton()

        assertEquals(2, automaton.states.size)
        assertEquals(Vertex("q0", StateType.EXISTENTIAL), automaton.initialState)
        assertTrue(automaton.finalStates.contains(Vertex("q1", StateType.EXISTENTIAL)))
    }

    @Test
    fun `test equation with constant true formula`() {
        val v0 = Variable("q0")
        val equation = Equation(
            type = StateType.EXISTENTIAL,
            variable = v0,
            containsEmpty = false,
            transitions = mapOf(
                ERegexp.Symbol('a', false) to BoolFormula.const(true)
            )
        )

        val eqRep = EquationalRepresentation(
            alphabet = Alphabet('a'),
            equations = listOf(equation),
            startVariable = v0
        )

        val automaton = eqRep.toAutomaton()
        assertNotNull(automaton)
    }

    @Test
    fun `test equation with constant false formula`() {
        val v0 = Variable("q0")
        val equation = Equation(
            type = StateType.EXISTENTIAL,
            variable = v0,
            containsEmpty = false,
            transitions = mapOf(
                ERegexp.Symbol('a', false) to BoolFormula.const(false)
            )
        )

        val eqRep = EquationalRepresentation(
            alphabet = Alphabet('a'),
            equations = listOf(equation),
            startVariable = v0
        )

        val automaton = eqRep.toAutomaton()
        assertNotNull(automaton)
    }
}