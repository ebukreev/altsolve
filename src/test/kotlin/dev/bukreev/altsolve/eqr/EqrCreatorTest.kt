package dev.bukreev.altsolve.eqr

import dev.bukreev.altsolve.Alphabet
import dev.bukreev.altsolve.BoolFormula
import dev.bukreev.altsolve.afa.StateType
import dev.bukreev.altsolve.reg.ERegexp
import dev.bukreev.altsolve.reg.toERegexp
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
import java.util.stream.Stream

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class EqrCreatorTest {

    @Test
    fun `test create equational representation for symbol a`() {
        val eqRep = "a".toEqr(Alphabet('a', 'b'))

        assertEquals(Alphabet('a', 'b'), eqRep.alphabet)
        assertTrue(eqRep.equations.isNotEmpty())

        assertTrue(eqRep.equations.size >= 2)

        val equation = eqRep.equations.first { it.variable.id == "X0" }
        assertEquals(StateType.EXISTENTIAL, equation.type)
        assertFalse(equation.containsEmpty)

        val symbolA = ERegexp.symbol('a')
        assertTrue(equation.transitions.containsKey(symbolA))

        val formula = equation.transitions[symbolA]
        assertTrue(formula is BoolFormula.Var)
        val targetVar = (formula as BoolFormula.Var).value
        val targetEquation = eqRep.equations.find { it.variable == targetVar }
        assertNotNull(targetEquation)
        assertTrue(targetEquation?.containsEmpty == true)
    }

    @Test
    fun `test create equational representation for symbol b`() {
        val eqRep = "b".toEqr(Alphabet('a', 'b'))

        val equation = eqRep.equations.first { it.variable.id == "X0" }
        val symbolB = ERegexp.symbol('b')
        assertTrue(equation.transitions.containsKey(symbolB))

        val symbolA = ERegexp.symbol('a')
        assertFalse(equation.transitions.containsKey(symbolA))
    }

    @Test
    fun `test create equational representation for expression 1`() {
        val eqRep = "1".toEqr(Alphabet('a', 'b'))

        val equation = eqRep.equations.first()
        assertTrue(equation.containsEmpty)
        assertTrue(equation.transitions.isEmpty())
    }

    @Test
    fun `test create equational representation for expression 0`() {
        val eqRep = "0".toEqr(Alphabet('a', 'b'))

        val equation = eqRep.equations.first()
        assertFalse(equation.containsEmpty)
        assertTrue(equation.transitions.isEmpty())
    }

    @Test
    fun `test create equational representation for a+b`() {
        val eqRep = "a+b".toEqr(Alphabet('a', 'b'))

        val equation = eqRep.equations.first { it.variable.id == "X0" }
        assertFalse(equation.containsEmpty)

        val symbolA = ERegexp.symbol('a')
        val symbolB = ERegexp.symbol('b')

        assertTrue(equation.transitions.containsKey(symbolA))
        assertTrue(equation.transitions.containsKey(symbolB))

        val formulaA = equation.transitions[symbolA]
        val formulaB = equation.transitions[symbolB]

        assertFalse(formulaA is BoolFormula.Or)
        assertFalse(formulaB is BoolFormula.Or)
    }

    @Test
    fun `test create equational representation for a+a`() {
        val eqRep = "a+a".toEqr(Alphabet('a'))

        val equation = eqRep.equations.first { it.variable.id == "X0" }
        val symbolA = ERegexp.symbol('a')

        assertTrue(equation.transitions.containsKey(symbolA))

        val formula = equation.transitions[symbolA]
        assertTrue(formula is BoolFormula.Var)
    }

    @Test
    fun `test create equational representation for a&b`() {
        val eqRep = "a&b".toEqr(Alphabet('a', 'b'))

        val equation = eqRep.equations.first { it.variable.id == "X0" }
        assertFalse(equation.containsEmpty)

        println(eqRep.toString())

        val symbolA = ERegexp.symbol('a')
        val symbolB = ERegexp.symbol('b')

        assertFalse(equation.transitions.containsKey(symbolA))

        assertFalse(equation.transitions.containsKey(symbolB))
    }

    @Test
    fun `test create equational representation for a&a`() {
        val eqRep = "a&a".toEqr(Alphabet('a'))

        val equation = eqRep.equations.first { it.variable.id == "X0" }
        val symbolA = ERegexp.symbol('a')

        assertTrue(equation.transitions.containsKey(symbolA))

        val formula = equation.transitions[symbolA]
        assertTrue(formula is BoolFormula.Var)

        val targetVar = (formula as BoolFormula.Var).value
        val targetEquation = eqRep.equations.find { it.variable == targetVar }
        assertTrue(targetEquation?.containsEmpty == true)
    }

    @Test
    fun `test create equational representation for a*b`() {
        val eqRep = "a*b".toEqr(Alphabet('a', 'b'))

        assertTrue(eqRep.equations.size >= 2)
    }

    @Test
    fun `test create equational representation for a*b with symbol a`() {
        val eqRep = "a*b".toEqr(Alphabet('a', 'b'))

        val equation = eqRep.equations.first { it.variable.id == "X0" }
        val symbolA = ERegexp.symbol('a')

        assertTrue(equation.transitions.containsKey(symbolA))

        val formula = equation.transitions[symbolA]
        assertTrue(formula is BoolFormula.Var)

        val targetVar = (formula as BoolFormula.Var).value
        val targetEquation = eqRep.equations.find { it.variable == targetVar }
        assertNotNull(targetEquation)
    }

    @Test
    fun `test create equational representation for a*b with symbol b`() {
        val eqRep = "a*b".toEqr(Alphabet('a', 'b'))

        val equation = eqRep.equations.first { it.variable.id == "X0" }
        val symbolB = ERegexp.symbol('b')

        assertFalse(equation.transitions.containsKey(symbolB))
    }

    @Test
    fun `test create equational representation for 1*a`() {
        val eqRep = "1*a".toEqr(Alphabet('a'))

        val equation = eqRep.equations.first { it.variable.id == "X0" }
        val symbolA = ERegexp.symbol('a')

        assertTrue(equation.transitions.containsKey(symbolA))

        val formula = equation.transitions[symbolA]
        assertTrue(formula is BoolFormula.Var)

        val targetVar = (formula as BoolFormula.Var).value
        val targetEquation = eqRep.equations.find { it.variable == targetVar }
        assertTrue(targetEquation?.containsEmpty == true)
    }

    @Test
    fun `test create equational representation for a star`() {
        val eqRep = "a#".toEqr(Alphabet('a'))

        val equation = eqRep.equations.first { it.variable.id == "X0" }
        assertTrue(equation.containsEmpty)

        val symbolA = ERegexp.symbol('a')
        assertTrue(equation.transitions.containsKey(symbolA))

        val formula = equation.transitions[symbolA]
        assertTrue(formula is BoolFormula.Var)

        val targetVar = (formula as BoolFormula.Var).value
        assertEquals(equation.variable, targetVar)
    }

    @Test
    fun `test create equational representation for (a+b) star`() {
        val eqRep = "(a+b)#".toEqr(Alphabet('a', 'b'))

        val equation = eqRep.equations.first { it.variable.id == "X0" }
        assertTrue(equation.containsEmpty)

        val symbolA = ERegexp.symbol('a')
        val symbolB = ERegexp.symbol('b')

        assertTrue(equation.transitions.containsKey(symbolA))
        assertTrue(equation.transitions.containsKey(symbolB))

        val formulaA = equation.transitions[symbolA]
        val formulaB = equation.transitions[symbolB]

        assertTrue(formulaA is BoolFormula.Var)
        assertTrue(formulaB is BoolFormula.Var)

        assertEquals(equation.variable, (formulaA as BoolFormula.Var).value)
        assertEquals(equation.variable, (formulaB as BoolFormula.Var).value)
    }

    @Test
    fun `test create equational representation for a*b*c`() {
        val eqRep = "a*b*c".toEqr(Alphabet('a', 'b', 'c'))

        assertTrue(eqRep.equations.isNotEmpty())
    }

    @Test
    fun `test create equational representation for (a+b)*c`() {
        val eqRep = "(a+b)*c".toEqr(Alphabet('a', 'b', 'c'))

        val equation = eqRep.equations.first { it.variable.id == "X0" }
        assertFalse(equation.containsEmpty)

        val symbolA = ERegexp.symbol('a')
        val symbolB = ERegexp.symbol('b')

        assertTrue(equation.transitions.containsKey(symbolA))
        assertTrue(equation.transitions.containsKey(symbolB))
    }

    @Test
    fun `test create equational representation for a&(b+c)`() {
        val eqRep = "a&(b+c)".toEqr(Alphabet('a', 'b', 'c'))

        val equation = eqRep.equations.first { it.variable.id == "X0" }
        assertFalse(equation.containsEmpty)

        val symbolA = ERegexp.symbol('a')
        assertFalse(equation.transitions.containsKey(symbolA))
    }

    @Test
    fun `test convert equational representation to automaton`() {
        val eqRep = "a+b".toEqr(Alphabet('a', 'b'))
        val automaton = eqRep.toAutomaton()

        assertNotNull(automaton)
        assertTrue(automaton.states.isNotEmpty())
        assertEquals(Alphabet('a', 'b'), automaton.alphabet)
    }

    @Test
    fun `test automaton from a star has self-loop`() {
        val eqRep = "a#".toEqr(Alphabet('a'))
        val automaton = eqRep.toAutomaton()

        val vertex = automaton.initialState
        val transition = automaton.transitions[vertex]

        assertNotNull(transition)
        assertTrue(transition is BoolFormula.Var)

        val edge = (transition as BoolFormula.Var).value
        assertEquals(vertex, edge.to)
        assertEquals(ERegexp.symbol('a'), edge.expression)
    }

    @Test
    fun `test automaton from a+b has two transitions`() {
        val eqRep = "a+b".toEqr(Alphabet('a', 'b'))
        val automaton = eqRep.toAutomaton()

        val vertex = automaton.initialState
        val transition = automaton.transitions[vertex]

        assertNotNull(transition)
        assertTrue(transition is BoolFormula.Or)
    }

    @Test
    fun `test create with custom alphabet`() {
        val eqRep = "a".toEqr(Alphabet('a', 'b', 'c', 'd'))

        assertEquals(Alphabet('a', 'b', 'c', 'd'), eqRep.alphabet)

        val equation = eqRep.equations.first { it.variable.id == "X0" }
        val transitions = equation.transitions.keys

        assertTrue(transitions.any { it.char == 'a' })
        assertFalse(transitions.any { it.char == 'b' })
        assertFalse(transitions.any { it.char == 'c' })
        assertFalse(transitions.any { it.char == 'd' })
    }

    @Test
    fun `test create with single character alphabet`() {
        val eqRep = "a+b".toEqr(Alphabet('a'))

        val equation = eqRep.equations.first { it.variable.id == "X0" }
        val symbolA = ERegexp.symbol('a')

        assertTrue(equation.transitions.containsKey(symbolA))
        assertEquals(1, equation.transitions.size)
    }

    @ParameterizedTest
    @MethodSource("expressionProvider")
    fun `test equational representation creation for various expressions`(expression: String, alphabet: Alphabet) {
        val eqRep = expression.toEqr(alphabet)

        assertNotNull(eqRep)
        assertTrue(eqRep.equations.isNotEmpty())
        assertEquals(alphabet, eqRep.alphabet)

        for (equation in eqRep.equations) {
            assertNotNull(equation.type)
            assertNotNull(equation.variable)
            assertNotNull(equation.transitions)
        }

        val automaton = eqRep.toAutomaton()
        assertNotNull(automaton)
    }

    fun expressionProvider(): Stream<Arguments> = Stream.of(
        Arguments.of("a", Alphabet('a', 'b')),
        Arguments.of("b", Alphabet('a', 'b')),
        Arguments.of("a+b", Alphabet('a', 'b')),
        Arguments.of("a&b", Alphabet('a', 'b')),
        Arguments.of("a*b", Alphabet('a', 'b')),
        Arguments.of("a#", Alphabet('a')),
        Arguments.of("(a+b)#", Alphabet('a', 'b')),
        Arguments.of("a*b*c", Alphabet('a', 'b', 'c')),
        Arguments.of("(a+b)*c", Alphabet('a', 'b', 'c')),
        Arguments.of("a&(b+c)", Alphabet('a', 'b', 'c')),
        Arguments.of("1", Alphabet('a', 'b')),
        Arguments.of("0", Alphabet('a', 'b'))
    )

    @ParameterizedTest
    @MethodSource("starExpressionProvider")
    fun `test star expressions have containsEmpty true`(expression: String) {
        val eqRep = expression.toEqr(Alphabet('a', 'b'))
        val startEquation = eqRep.equations.first { it.variable == eqRep.startVariable }

        assertTrue(startEquation.containsEmpty)
    }

    fun starExpressionProvider(): Stream<Arguments> = Stream.of(
        Arguments.of("a#"),
        Arguments.of("(a+b)#"),
        Arguments.of("(a*b)#"),
        Arguments.of("1#")
    )

    @Test
    fun `test transitions for symbol a in different contexts`() {
        val expressions = listOf("a", "a+b", "a&a", "a*a")

        for (expr in expressions) {
            val eqRep = expr.toEqr(Alphabet('a'))
            val equation = eqRep.equations.first { it.variable.id == "X0" }
            val symbolA = ERegexp.symbol('a')

            assertTrue(equation.transitions.containsKey(symbolA))
        }
    }

    @Test
    fun `test no transitions for symbols not in alphabet`() {
        val eqRep = "a".toEqr(Alphabet('a', 'b'))
        val equation = eqRep.equations.first { it.variable.id == "X0" }

        val symbolC = ERegexp.symbol('c')
        assertFalse(equation.transitions.containsKey(symbolC))
    }

    @Test
    fun `test same subexpression reused`() {
        val eqRep = "a*a".toEqr(Alphabet('a'))

        val aEquations = eqRep.equations.filter {
            it.variable.id == "X1"
        }

        assertTrue(aEquations.size <= 1)
    }

    @Test
    fun `test create from ERegexp directly`() {
        val regexp = "a+b".toERegexp()
        val eqRep = regexp.toEqr(Alphabet('a', 'b'))

        assertNotNull(eqRep)
        assertTrue(eqRep.equations.isNotEmpty())
    }

    @Test
    fun `test create from string extension`() {
        val eqRep = "a*b".toEqr(Alphabet('a', 'b'))

        assertNotNull(eqRep)
        assertTrue(eqRep.equations.isNotEmpty())
    }

    @Test
    fun `test all equations have valid variable references`() {
        val eqRep = "(a+b)*c".toEqr(Alphabet('a', 'b', 'c'))
        val allVariables = eqRep.equations.map { it.variable }.toSet()

        for (equation in eqRep.equations) {
            for ((_, formula) in equation.transitions) {
                fun collectVariables(f: BoolFormula<Variable>) {
                    when (f) {
                        is BoolFormula.Var -> assertTrue(allVariables.contains(f.value))
                        is BoolFormula.And -> {
                            collectVariables(f.left)
                            collectVariables(f.right)
                        }
                        is BoolFormula.Or -> {
                            collectVariables(f.left)
                            collectVariables(f.right)
                        }
                        is BoolFormula.Const -> {}
                    }
                }
                collectVariables(formula)
            }
        }
    }
}