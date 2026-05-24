package dev.bukreev.altsolve.reg

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
import java.util.stream.Stream

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class DerivativeBuilderTest {

    @Test
    fun `test ERegListForm create from simple symbol`() {
        val regexp = ERegexp.symbol('a')
        val listForm = ERegListForm.create(regexp)

        assertEquals(1, listForm.list.size)
        assertEquals(regexp, listForm.list[0])
    }

    @Test
    fun `test ERegListForm create from dot expression`() {
        val regexp = ERegexp.dot(ERegexp.symbol('a'), ERegexp.symbol('b'))
        val listForm = ERegListForm.create(regexp)

        assertEquals(2, listForm.list.size)
        assertEquals(ERegexp.symbol('a'), listForm.list[0])
        assertEquals(ERegexp.symbol('b'), listForm.list[1])
    }

    @Test
    fun `test ERegListForm create from nested dot`() {
        val regexp = ERegexp.dot(
            ERegexp.dot(ERegexp.symbol('a'), ERegexp.symbol('b')),
            ERegexp.symbol('c')
        )
        val listForm = ERegListForm.create(regexp)

        assertEquals(3, listForm.list.size)
        assertEquals(ERegexp.symbol('a'), listForm.list[0])
        assertEquals(ERegexp.symbol('b'), listForm.list[1])
        assertEquals(ERegexp.symbol('c'), listForm.list[2])
    }

    @Test
    fun `test ERegListForm toRegexp`() {
        val listForm = ERegListForm(listOf(
            ERegexp.symbol('a'),
            ERegexp.symbol('b'),
            ERegexp.symbol('c')
        ))

        val regexp = listForm.toRegexp()
        val expected = ERegexp.dot(
            ERegexp.dot(ERegexp.symbol('a'), ERegexp.symbol('b')),
            ERegexp.symbol('c')
        )

        assertEquals(expected.toString(), regexp.toString())
    }

    @Test
    fun `test ERegListForm toRegexp empty list`() {
        val listForm = ERegListForm(emptyList())
        val regexp = listForm.toRegexp()

        assertEquals(ERegexp.Zero, regexp)
    }

    @Test
    fun `test ERegListForm toRegexp single element`() {
        val listForm = ERegListForm(listOf(ERegexp.symbol('a')))
        val regexp = listForm.toRegexp()

        assertEquals(ERegexp.symbol('a'), regexp)
    }

    @Test
    fun `test derivative of empty list`() {
        val listForm = ERegListForm(emptyList())
        val deriv = DerivativeBuilder.getDerivative('a', listForm)

        assertEquals(ERegexp.Zero, deriv)
    }

    @Test
    fun `test derivative of symbol matching`() {
        val listForm = ERegListForm.create(ERegexp.symbol('a'))
        val deriv = DerivativeBuilder.getDerivative('a', listForm)

        assertEquals(ERegexp.One, deriv)
    }

    @Test
    fun `test derivative of symbol not matching`() {
        val listForm = ERegListForm.create(ERegexp.symbol('b'))
        val deriv = DerivativeBuilder.getDerivative('a', listForm)

        assertEquals(ERegexp.Zero, deriv)
    }

    @Test
    fun `test derivative of dual symbol`() {
        val listForm = ERegListForm.create(ERegexp.dualSymbol('a'))
        val deriv = DerivativeBuilder.getDerivative('a', listForm)

        assertEquals(ERegexp.One, deriv)
    }

    @Test
    fun `test derivative of Zero`() {
        val listForm = ERegListForm.create(ERegexp.Zero)
        val deriv = DerivativeBuilder.getDerivative('a', listForm)

        assertEquals(ERegexp.Zero, deriv)
    }

    @Test
    fun `test derivative of One`() {
        val listForm = ERegListForm.create(ERegexp.One)
        val deriv = DerivativeBuilder.getDerivative('a', listForm)

        assertEquals(ERegexp.Zero, deriv)
    }

    @Test
    fun `test derivative of a*b`() {
        val regexp = ERegexp.dot(ERegexp.symbol('a'), ERegexp.symbol('b'))
        val listForm = ERegListForm.create(regexp)
        val deriv = DerivativeBuilder.getDerivative('a', listForm)

        assertEquals(ERegexp.symbol('b'), deriv)
    }

    @Test
    fun `test derivative of a*b*c with matching first`() {
        val regexp = ERegexp.dot(
            ERegexp.dot(ERegexp.symbol('a'), ERegexp.symbol('b')),
            ERegexp.symbol('c')
        )
        val listForm = ERegListForm.create(regexp)
        val deriv = DerivativeBuilder.getDerivative('a', listForm)

        val expected = ERegexp.dot(ERegexp.symbol('b'), ERegexp.symbol('c'))
        assertEquals(expected.toString(), deriv.toString())
    }

    @Test
    fun `test derivative of a*b*c with non-matching first`() {
        val regexp = ERegexp.dot(
            ERegexp.dot(ERegexp.symbol('a'), ERegexp.symbol('b')),
            ERegexp.symbol('c')
        )
        val listForm = ERegListForm.create(regexp)
        val deriv = DerivativeBuilder.getDerivative('x', listForm)

        assertEquals(ERegexp.Zero, deriv)
    }

    @Test
    fun `test derivative of Plus expression`() {
        val plus = ERegexp.plus(ERegexp.symbol('a'), ERegexp.symbol('b'))
        val listForm = ERegListForm.create(plus)
        val deriv = DerivativeBuilder.getDerivative('a', listForm)

        assertEquals(ERegexp.One, deriv)
    }

    @Test
    fun `test derivative of Plus with star`() {
        val star = ERegexp.star(ERegexp.symbol('a'))
        val plus = ERegexp.plus(star, ERegexp.symbol('b'))
        val listForm = ERegListForm.create(plus)
        val deriv = DerivativeBuilder.getDerivative('a', listForm)

        assertNotNull(deriv)
    }

    @Test
    fun `test derivative of Star expression`() {
        val star = ERegexp.star(ERegexp.symbol('a'))
        val listForm = ERegListForm.create(star)
        val deriv = DerivativeBuilder.getDerivative('a', listForm)

        assertEquals(star, deriv)
    }

    @Test
    fun `test derivative of Star with non-matching symbol`() {
        val star = ERegexp.star(ERegexp.symbol('a'))
        val listForm = ERegListForm.create(star)
        val deriv = DerivativeBuilder.getDerivative('b', listForm)

        assertEquals(ERegexp.Zero, deriv)
    }

    @Test
    fun `test derivative of Star with Plus inside`() {
        val inner = ERegexp.plus(ERegexp.symbol('a'), ERegexp.symbol('b'))
        val star = ERegexp.star(inner)
        val listForm = ERegListForm.create(star)
        val deriv = DerivativeBuilder.getDerivative('a', listForm)

        assertEquals(star, deriv)
    }

    @Test
    fun `test derivative of Dot with Star and symbol`() {
        val regexp = ERegexp.dot(ERegexp.star(ERegexp.symbol('a')), ERegexp.symbol('b'))
        val listForm = ERegListForm.create(regexp)
        val deriv = DerivativeBuilder.getDerivative('a', listForm)

        assertNotNull(deriv)
    }

    @Test
    fun `test derivative of Dual symbol`() {
        val dual = ERegexp.dual(ERegexp.symbol('a'))
        val listForm = ERegListForm.create(dual)
        val deriv = DerivativeBuilder.getDerivative('a', listForm)

        assertNotNull(deriv)
    }

    @Test
    fun `test derivative of Dual of Plus`() {
        val plus = ERegexp.plus(ERegexp.symbol('a'), ERegexp.symbol('b'))
        val dual = ERegexp.dual(plus)
        val listForm = ERegListForm.create(dual)
        val deriv = DerivativeBuilder.getDerivative('a', listForm)

        assertNotNull(deriv)
    }

    @Test
    fun `test derivative of Dual of Star`() {
        val star = ERegexp.star(ERegexp.symbol('a'))
        val dual = ERegexp.dual(star)
        val listForm = ERegListForm.create(dual)
        val deriv = DerivativeBuilder.getDerivative('a', listForm)

        assertNotNull(deriv)
    }

    @ParameterizedTest
    @MethodSource("derivativeProvider")
    fun `test derivative for various expressions`(expression: ERegexp, symbol: Char, expected: ERegexp) {
        val listForm = ERegListForm.create(expression)
        val deriv = DerivativeBuilder.getDerivative(symbol, listForm)

        assertEquals(expected.toString(), deriv.toString())
    }

    fun derivativeProvider(): Stream<Arguments> = Stream.of(
        Arguments.of(ERegexp.symbol('a'), 'a', ERegexp.One),
        Arguments.of(ERegexp.symbol('a'), 'b', ERegexp.Zero),
        Arguments.of(ERegexp.dualSymbol('a'), 'a', ERegexp.One),
        Arguments.of(ERegexp.dualSymbol('a'), 'b', ERegexp.top),
        Arguments.of(ERegexp.Zero, 'a', ERegexp.Zero),
        Arguments.of(ERegexp.One, 'a', ERegexp.Zero),
        Arguments.of(ERegexp.dot(ERegexp.symbol('a'), ERegexp.symbol('b')), 'a', ERegexp.symbol('b')),
        Arguments.of(ERegexp.dot(ERegexp.symbol('a'), ERegexp.symbol('b')), 'b', ERegexp.Zero),
        Arguments.of(ERegexp.star(ERegexp.symbol('a')), 'a', ERegexp.star(ERegexp.symbol('a'))),
        Arguments.of(ERegexp.star(ERegexp.symbol('a')), 'b', ERegexp.Zero),
        Arguments.of(ERegexp.plus(ERegexp.symbol('a'), ERegexp.symbol('b')), 'a', ERegexp.One)
    )

    @ParameterizedTest
    @MethodSource("complexDerivativeProvider")
    fun `test derivative for complex expressions`(expression: String, symbol: Char, expectedContains: String) {
        val regexp = expression.toERegexp()
        val listForm = ERegListForm.create(regexp)
        val deriv = DerivativeBuilder.getDerivative(symbol, listForm)

        assertTrue(deriv.toString().contains(expectedContains))
    }

    fun complexDerivativeProvider(): Stream<Arguments> = Stream.of(
        Arguments.of("(a+b)#", 'a', "(a + b)#"),
        Arguments.of("a#*b", 'a', "(a)#"),
        Arguments.of("(a*b)#", 'a', "b"),
        Arguments.of("~(a)", 'a', "1"),
        Arguments.of("~(a+b)", 'a', "1")
    )

    @Test
    fun `test multiple derivatives on a*b`() {
        val regexp = ERegexp.dot(ERegexp.symbol('a'), ERegexp.symbol('b'))
        var listForm = ERegListForm.create(regexp)

        val deriv1 = DerivativeBuilder.getDerivative('a', listForm)
        assertEquals(ERegexp.symbol('b'), deriv1)

        val deriv2 = DerivativeBuilder.getDerivative('b', ERegListForm.create(deriv1))
        assertEquals(ERegexp.One, deriv2)
    }

    @Test
    fun `test multiple derivatives on a*`() {
        val regexp = ERegexp.star(ERegexp.symbol('a'))
        var current = ERegListForm.create(regexp)

        for (i in 1..5) {
            val deriv = DerivativeBuilder.getDerivative('a', current)
            assertEquals(regexp, deriv)
            current = ERegListForm.create(deriv)
        }
    }

    @Test
    fun `test derivative chain on a*b*c`() {
        val regexp = "a*b*c".toERegexp()
        var listForm = ERegListForm.create(regexp)

        val deriv1 = DerivativeBuilder.getDerivative('a', listForm)
        assertEquals("b*c".toERegexp().toString(), deriv1.toString())

        val deriv2 = DerivativeBuilder.getDerivative('b', ERegListForm.create(deriv1))
        assertEquals(ERegexp.symbol('c'), deriv2)

        val deriv3 = DerivativeBuilder.getDerivative('c', ERegListForm.create(deriv2))
        assertEquals(ERegexp.One, deriv3)
    }

    @Test
    fun `test derivative of very long concatenation`() {
        var regexp: ERegexp = ERegexp.symbol('a')
        for (i in 1..10) {
            regexp = ERegexp.dot(regexp, ERegexp.symbol('a'))
        }

        val listForm = ERegListForm.create(regexp)
        val deriv = DerivativeBuilder.getDerivative('a', listForm)

        assertTrue(deriv.toString().contains("*"))
    }

    @Test
    fun `test derivative with One in the middle of concatenation`() {
        val regexp = ERegexp.dot(
            ERegexp.dot(ERegexp.symbol('a'), ERegexp.One),
            ERegexp.symbol('b')
        )
        val listForm = ERegListForm.create(regexp)
        val deriv = DerivativeBuilder.getDerivative('a', listForm)

        assertEquals(ERegexp.symbol('b'), deriv)
    }

    @Test
    fun `test derivative with Zero in concatenation`() {
        val regexp = ERegexp.dot(
            ERegexp.dot(ERegexp.symbol('a'), ERegexp.Zero),
            ERegexp.symbol('b')
        )
        val listForm = ERegListForm.create(regexp)
        val deriv = DerivativeBuilder.getDerivative('a', listForm)

        assertEquals(ERegexp.Zero, deriv)
    }

    @Test
    fun `test derivative preserves structure`() {
        val regexp = "a#*b#".toERegexp()
        val listForm = ERegListForm.create(regexp)
        val deriv = DerivativeBuilder.getDerivative('a', listForm)

        assertNotNull(deriv)
    }
}