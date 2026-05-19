package dev.bukreev.altsolve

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
class BoolFormulaTest {

    @Test
    fun `test variable creation`() {
        val v1 = BoolFormula.variable("q0")
        assertEquals("q0", v1.toString())

        val v2 = BoolFormula.variable(42)
        assertEquals("42", v2.toString())

        val v3 = BoolFormula.variable(State("state1"))
        assertEquals("state1", v3.toString())
    }

    @Test
    fun `test constant creation`() {
        val t = BoolFormula.const<Nothing>(true)
        assertEquals("true", t.toString())

        val f = BoolFormula.const<Nothing>(false)
        assertEquals("false", f.toString())
    }

    @ParameterizedTest
    @MethodSource("andNormalizationProvider")
    fun `test and normalization`(left: Boolean, right: Boolean, expected: Boolean) {
        val l = BoolFormula.const<String>(left)
        val r = BoolFormula.const<String>(right)
        val result = BoolFormula.and(l, r)

        assertTrue(result is BoolFormula.Const)
        assertEquals(expected, (result as BoolFormula.Const).value)
    }

    fun andNormalizationProvider(): Stream<Arguments> = Stream.of(
        Arguments.of(true, true, true),
        Arguments.of(true, false, false),
        Arguments.of(false, true, false),
        Arguments.of(false, false, false)
    )

    @ParameterizedTest
    @MethodSource("orNormalizationProvider")
    fun `test or normalization`(left: Boolean, right: Boolean, expected: Boolean) {
        val l = BoolFormula.const<String>(left)
        val r = BoolFormula.const<String>(right)
        val result = BoolFormula.or(l, r)

        assertTrue(result is BoolFormula.Const)
        assertEquals(expected, (result as BoolFormula.Const).value)
    }

    fun orNormalizationProvider(): Stream<Arguments> = Stream.of(
        Arguments.of(true, true, true),
        Arguments.of(true, false, true),
        Arguments.of(false, true, true),
        Arguments.of(false, false, false)
    )

    @Test
    fun `test and normalization with variables`() {
        val a = BoolFormula.variable("a")
        val trueConst = BoolFormula.const<String>(true)
        val falseConst = BoolFormula.const<String>(false)

        val result1 = BoolFormula.and(trueConst, a)
        assertTrue(result1 is BoolFormula.Var)
        assertEquals("a", (result1 as BoolFormula.Var).value)

        val result2 = BoolFormula.and(a, trueConst)
        assertTrue(result2 is BoolFormula.Var)
        assertEquals("a", (result2 as BoolFormula.Var).value)

        val result3 = BoolFormula.and(falseConst, a)
        assertTrue(result3 is BoolFormula.Const)
        assertEquals(false, (result3 as BoolFormula.Const).value)

        val result4 = BoolFormula.and(a, falseConst)
        assertTrue(result4 is BoolFormula.Const)
        assertEquals(false, (result4 as BoolFormula.Const).value)
    }

    @Test
    fun `test or normalization with variables`() {
        val a = BoolFormula.variable("a")
        val trueConst = BoolFormula.const<String>(true)
        val falseConst = BoolFormula.const<String>(false)

        val result1 = BoolFormula.or(trueConst, a)
        assertTrue(result1 is BoolFormula.Const)
        assertEquals(true, (result1 as BoolFormula.Const).value)

        val result2 = BoolFormula.or(a, trueConst)
        assertTrue(result2 is BoolFormula.Const)
        assertEquals(true, (result2 as BoolFormula.Const).value)

        val result3 = BoolFormula.or(falseConst, a)
        assertTrue(result3 is BoolFormula.Var)
        assertEquals("a", (result3 as BoolFormula.Var).value)

        val result4 = BoolFormula.or(a, falseConst)
        assertTrue(result4 is BoolFormula.Var)
        assertEquals("a", (result4 as BoolFormula.Var).value)
    }

    @Test
    fun `test complex and or formula`() {
        val a = BoolFormula.variable("a")
        val b = BoolFormula.variable("b")
        val c = BoolFormula.variable("c")

        val and = BoolFormula.and(a, b)
        val formula = BoolFormula.or(and, c)

        assertEquals("((a ∧ b) ∨ c)", formula.toString())

        assertTrue(formula is BoolFormula.Or)
        val orFormula = formula as BoolFormula.Or
        assertTrue(orFormula.left is BoolFormula.And)
        assertTrue(orFormula.right is BoolFormula.Var)
    }

    @Test
    fun `test nested formulas`() {
        val a = BoolFormula.variable("a")
        val b = BoolFormula.variable("b")
        val c = BoolFormula.variable("c")
        val d = BoolFormula.variable("d")

        val leftOr = BoolFormula.or(a, b)
        val rightOr = BoolFormula.or(c, d)
        val formula = BoolFormula.and(leftOr, rightOr)

        assertEquals("((a ∨ b) ∧ (c ∨ d))", formula.toString())

        assertTrue(formula is BoolFormula.And)
        val andFormula = formula as BoolFormula.And
        assertTrue(andFormula.left is BoolFormula.Or)
        assertTrue(andFormula.right is BoolFormula.Or)
    }

    @Test
    fun `test eval constant true`() {
        val formula = BoolFormula.const<String>(true)
        val result = formula.eval { ERegexp.symbol(it[0]) }
        assertEquals(ERegexp.Top, result)
    }

    @Test
    fun `test eval constant false`() {
        val formula = BoolFormula.const<String>(false)
        val result = formula.eval { ERegexp.symbol(it[0]) }
        assertEquals(ERegexp.Zero, result)
    }

    @Test
    fun `test eval variable`() {
        val formula = BoolFormula.variable("a")
        val result = formula.eval { name ->
            when (name) {
                "a" -> ERegexp.symbol('a')
                else -> ERegexp.Zero
            }
        }
        assertEquals(ERegexp.symbol('a'), result)
    }

    @Test
    fun `test eval and formula`() {
        val a = BoolFormula.variable("a")
        val b = BoolFormula.variable("b")
        val formula = BoolFormula.and(a, b)

        val assignment: (String) -> ERegexp = { name ->
            when (name) {
                "a" -> ERegexp.symbol('a')
                "b" -> ERegexp.symbol('b')
                else -> ERegexp.Zero
            }
        }

        val result = formula.eval(assignment)
        val expected = ERegexp.meet(ERegexp.symbol('a'), ERegexp.symbol('b'))
        assertEquals(expected.toString(), result.toString())
    }

    @Test
    fun `test eval or formula`() {
        val a = BoolFormula.variable("a")
        val b = BoolFormula.variable("b")
        val formula = BoolFormula.or(a, b)

        val assignment: (String) -> ERegexp = { name ->
            when (name) {
                "a" -> ERegexp.symbol('a')
                "b" -> ERegexp.symbol('b')
                else -> ERegexp.Zero
            }
        }

        val result = formula.eval(assignment)
        val expected = ERegexp.plus(ERegexp.symbol('a'), ERegexp.symbol('b'))
        assertEquals(expected.toString(), result.toString())
    }

    @Test
    fun `test eval complex formula`() {
        val a = BoolFormula.variable("A")
        val b = BoolFormula.variable("B")
        val c = BoolFormula.variable("C")
        val and = BoolFormula.and(a, b)
        val formula = BoolFormula.or(and, c)

        val assignment: (String) -> ERegexp = { name ->
            when (name) {
                "A" -> ERegexp.symbol('a')
                "B" -> ERegexp.symbol('b')
                "C" -> ERegexp.symbol('c')
                else -> ERegexp.Zero
            }
        }

        val result = formula.eval(assignment)
        val expected = ERegexp.plus(
            ERegexp.meet(ERegexp.symbol('a'), ERegexp.symbol('b')),
            ERegexp.symbol('c')
        )
        assertEquals(expected.toString(), result.toString())
    }

    @Test
    fun `test eval with nested formulas`() {
        val a = BoolFormula.variable("a")
        val b = BoolFormula.variable("b")
        val c = BoolFormula.variable("c")
        val d = BoolFormula.variable("d")

        val leftOr = BoolFormula.or(a, b)
        val rightOr = BoolFormula.or(c, d)
        val formula = BoolFormula.and(leftOr, rightOr)

        val assignment: (String) -> ERegexp = { name ->
            ERegexp.symbol(name[0])
        }

        val result = formula.eval(assignment)
        val expected = ERegexp.meet(
            ERegexp.plus(ERegexp.symbol('a'), ERegexp.symbol('b')),
            ERegexp.plus(ERegexp.symbol('c'), ERegexp.symbol('d'))
        )
        assertEquals(expected.toString(), result.toString())
    }

    @Test
    fun `test eval with constant in assignment`() {
        val formula = BoolFormula.variable("x")

        val result1 = formula.eval { ERegexp.Zero }
        assertEquals(ERegexp.Zero, result1)

        val result2 = formula.eval { ERegexp.One }
        assertEquals(ERegexp.One, result2)

        val result3 = formula.eval { ERegexp.dual(ERegexp.Zero) }
        assertEquals(ERegexp.Top, result3)
    }

    @Test
    fun `test eval with mixed constants and variables`() {
        val a = BoolFormula.variable("a")
        val trueConst = BoolFormula.const<String>(true)

        val formula1 = BoolFormula.and(trueConst, a)
        val result1 = formula1.eval { ERegexp.symbol('a') }
        assertEquals(ERegexp.symbol('a'), result1)

        val falseConst = BoolFormula.const<String>(false)
        val formula2 = BoolFormula.or(falseConst, a)
        val result2 = formula2.eval { ERegexp.symbol('b') }
        assertEquals(ERegexp.symbol('b'), result2)
    }


    @Test
    fun `test toString for complex nested formulas`() {
        val a = BoolFormula.variable("p")
        val b = BoolFormula.variable("q")
        val c = BoolFormula.variable("r")

        val formula1 = BoolFormula.or(a, BoolFormula.and(b, c))
        assertEquals("(p ∨ (q ∧ r))", formula1.toString())

        val formula2 = BoolFormula.and(a, BoolFormula.or(b, c))
        assertEquals("(p ∧ (q ∨ r))", formula2.toString())

        val formula3 = BoolFormula.or(
            BoolFormula.and(a, b),
            BoolFormula.and(c, a)
        )
        assertEquals("((p ∧ q) ∨ (r ∧ p))", formula3.toString())
    }

    @Test
    fun `test toString with constants`() {
        val trueConst = BoolFormula.const<String>(true)
        val falseConst = BoolFormula.const<String>(false)
        val a = BoolFormula.variable("a")

        assertEquals("true", trueConst.toString())
        assertEquals("false", falseConst.toString())

        val formula = BoolFormula.and(trueConst, a)
        assertEquals("a", formula.toString()) // после нормализации

        val formula2 = BoolFormula.and(falseConst, a)
        assertEquals("false", formula2.toString()) // после нормализации
    }

    @Test
    fun `test formula equality`() {
        val a1 = BoolFormula.variable("x")
        val a2 = BoolFormula.variable("x")
        val b = BoolFormula.variable("y")

        assertEquals(a1, a2)
        assertNotEquals(a1, b)

        val and1 = BoolFormula.and(a1, b)
        val and2 = BoolFormula.and(a2, b)
        assertEquals(and1, and2)

        val or1 = BoolFormula.or(a1, b)
        val or2 = BoolFormula.or(a2, b)
        assertEquals(or1, or2)
    }

    @Test
    fun `test with integer variables`() {
        val v1 = BoolFormula.variable(1)
        val v2 = BoolFormula.variable(2)
        val formula = BoolFormula.and(v1, v2)

        assertEquals("(1 ∧ 2)", formula.toString())

        val assignment: (Int) -> ERegexp = { num ->
            ERegexp.symbol('0' + num)
        }

        val result = formula.eval(assignment)
        val expected = ERegexp.meet(
            ERegexp.symbol('1'),
            ERegexp.symbol('2')
        )
        assertEquals(expected.toString(), result.toString())
    }

    enum class State { Q0, Q1, Q2 }

    @Test
    fun `test with enum variables`() {
        val v0 = BoolFormula.variable(State.Q0)
        val v1 = BoolFormula.variable(State.Q1)
        val formula = BoolFormula.or(v0, v1)

        assertEquals("(Q0 ∨ Q1)", formula.toString())

        val assignment: (State) -> ERegexp = { state ->
            when (state) {
                State.Q0 -> ERegexp.symbol('q')
                else -> ERegexp.Zero
            }
        }

        val result = formula.eval(assignment)
        val expected = ERegexp.plus(ERegexp.symbol('q'), ERegexp.Zero)
        assertEquals(expected.toString(), result.toString())
    }

    @Test
    fun `test large formula creation`() {
        var formula: BoolFormula<Int> = BoolFormula.variable(0)
        for (i in 1..100) {
            formula = BoolFormula.or(formula, BoolFormula.variable(i))
        }

        assertTrue(formula is BoolFormula.Or || formula is BoolFormula.Var)

        val assignment: (Int) -> ERegexp = { ERegexp.symbol('a') }
        val result = formula.eval(assignment)
        assertNotNull(result)
    }

    @Test
    fun `test and with same variable`() {
        val a = BoolFormula.variable("a")
        val formula = BoolFormula.and(a, a)

        assertEquals("a", formula.toString())
    }

    @Test
    fun `test or with same variable`() {
        val a = BoolFormula.variable("a")
        val formula = BoolFormula.or(a, a)

        assertEquals("a", formula.toString())
    }

    @Test
    fun `test chained operations`() {
        val a = BoolFormula.variable("a")
        val b = BoolFormula.variable("b")
        val c = BoolFormula.variable("c")

        val formula1 = BoolFormula.and(a, BoolFormula.and(b, c))
        assertEquals("(a ∧ (b ∧ c))", formula1.toString())

        val formula2 = BoolFormula.and(BoolFormula.and(a, b), c)
        assertEquals("((a ∧ b) ∧ c)", formula2.toString())
    }

    @Test
    fun `test eval with complex assignment`() {
        val formula = BoolFormula.variable("expr")
        val assignment: (String) -> ERegexp = { name ->
            "a*b+c".toERegexp()
        }

        val result = formula.eval(assignment)
        val expected = "((a * b) + c)".toERegexp()
        assertEquals(expected.toString(), result.toString())
    }
}

data class State(val name: String) {
    override fun toString(): String = name
}