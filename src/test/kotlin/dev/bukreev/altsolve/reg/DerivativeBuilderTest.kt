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
    fun `test containsEmpty for Zero`() {
        assertFalse(DerivativeBuilder.containsEmpty(ERegexp.Zero))
    }

    @Test
    fun `test containsEmpty for One`() {
        assertTrue(DerivativeBuilder.containsEmpty(ERegexp.One))
    }

    @Test
    fun `test containsEmpty for Top`() {
        assertTrue(DerivativeBuilder.containsEmpty(ERegexp.Top))
    }

    @Test
    fun `test containsEmpty for Symbol`() {
        assertFalse(DerivativeBuilder.containsEmpty(ERegexp.symbol('a')))
        assertFalse(DerivativeBuilder.containsEmpty(ERegexp.symbol('b')))
        assertFalse(DerivativeBuilder.containsEmpty(ERegexp.symbol('x')))
    }

    @Test
    fun `test containsEmpty for Plus`() {
        val plus1 = ERegexp.plus(ERegexp.symbol('a'), ERegexp.One)
        assertTrue(DerivativeBuilder.containsEmpty(plus1))

        val plus2 = ERegexp.plus(ERegexp.symbol('a'), ERegexp.symbol('b'))
        assertFalse(DerivativeBuilder.containsEmpty(plus2))

        val plus3 = ERegexp.plus(ERegexp.Zero, ERegexp.symbol('a'))
        assertFalse(DerivativeBuilder.containsEmpty(plus3))

        val plus4 = ERegexp.plus(ERegexp.One, ERegexp.One)
        assertTrue(DerivativeBuilder.containsEmpty(plus4))
    }

    @Test
    fun `test containsEmpty for Meet`() {
        val meet1 = ERegexp.meet(ERegexp.symbol('a'), ERegexp.One)
        assertFalse(DerivativeBuilder.containsEmpty(meet1))

        val meet2 = ERegexp.meet(ERegexp.One, ERegexp.One)
        assertTrue(DerivativeBuilder.containsEmpty(meet2))

        val meet3 = ERegexp.meet(ERegexp.symbol('a'), ERegexp.symbol('b'))
        assertFalse(DerivativeBuilder.containsEmpty(meet3))

        val meet4 = ERegexp.meet(ERegexp.Zero, ERegexp.One)
        assertFalse(DerivativeBuilder.containsEmpty(meet4))
    }

    @Test
    fun `test containsEmpty for Dot`() {
        val dot1 = ERegexp.dot(ERegexp.symbol('a'), ERegexp.symbol('b'))
        assertFalse(DerivativeBuilder.containsEmpty(dot1))

        val dot2 = ERegexp.dot(ERegexp.One, ERegexp.symbol('a'))
        assertFalse(DerivativeBuilder.containsEmpty(dot2))

        val dot3 = ERegexp.dot(ERegexp.One, ERegexp.One)
        assertTrue(DerivativeBuilder.containsEmpty(dot3))

        val dot4 = ERegexp.dot(ERegexp.symbol('a'), ERegexp.One)
        assertFalse(DerivativeBuilder.containsEmpty(dot4))

        val dot5 = ERegexp.dot(ERegexp.Zero, ERegexp.symbol('a'))
        assertFalse(DerivativeBuilder.containsEmpty(dot5))
    }

    @Test
    fun `test containsEmpty for Star`() {
        val star1 = ERegexp.star(ERegexp.symbol('a'))
        assertTrue(DerivativeBuilder.containsEmpty(star1))

        val star2 = ERegexp.star(ERegexp.Zero)
        assertTrue(DerivativeBuilder.containsEmpty(star2))

        val star3 = ERegexp.star(ERegexp.One)
        assertTrue(DerivativeBuilder.containsEmpty(star3))

        val star4 = ERegexp.star(ERegexp.plus(ERegexp.symbol('a'), ERegexp.symbol('b')))
        assertTrue(DerivativeBuilder.containsEmpty(star4))
    }

    @ParameterizedTest
    @MethodSource("containsEmptyProvider")
    fun `test containsEmpty for various expressions`(expression: ERegexp, expected: Boolean) {
        assertEquals(expected, DerivativeBuilder.containsEmpty(expression))
    }

    fun containsEmptyProvider(): Stream<Arguments> = Stream.of(
        Arguments.of(ERegexp.Zero, false),
        Arguments.of(ERegexp.One, true),
        Arguments.of(ERegexp.Top, true),
        Arguments.of(ERegexp.symbol('a'), false),
        Arguments.of(ERegexp.plus(ERegexp.symbol('a'), ERegexp.One), true),
        Arguments.of(ERegexp.plus(ERegexp.symbol('a'), ERegexp.symbol('b')), false),
        Arguments.of(ERegexp.meet(ERegexp.One, ERegexp.One), true),
        Arguments.of(ERegexp.meet(ERegexp.symbol('a'), ERegexp.One), false),
        Arguments.of(ERegexp.dot(ERegexp.One, ERegexp.One), true),
        Arguments.of(ERegexp.dot(ERegexp.One, ERegexp.symbol('a')), false),
        Arguments.of(ERegexp.star(ERegexp.symbol('a')), true),
        Arguments.of(ERegexp.star(ERegexp.Zero), true)
    )

    @Test
    fun `test derivative of Zero`() {
        val a = ERegexp.symbol('a')
        val deriv = DerivativeBuilder.getDerivative(a, ERegexp.Zero)
        assertEquals(ERegexp.Zero, deriv)
    }

    @Test
    fun `test derivative of One`() {
        val a = ERegexp.symbol('a')
        val deriv = DerivativeBuilder.getDerivative(a, ERegexp.One)
        assertEquals(ERegexp.Zero, deriv)
    }

    @Test
    fun `test derivative of Symbol matching`() {
        val a = ERegexp.symbol('a')
        val deriv = DerivativeBuilder.getDerivative(a, ERegexp.symbol('a'))
        assertEquals(ERegexp.One, deriv)
    }

    @Test
    fun `test derivative of Symbol not matching`() {
        val a = ERegexp.symbol('a')
        val deriv = DerivativeBuilder.getDerivative(a, ERegexp.symbol('b'))
        assertEquals(ERegexp.Zero, deriv)
    }

    @Test
    fun `test derivative of Plus`() {
        val a = ERegexp.symbol('a')
        val expr = ERegexp.plus(ERegexp.symbol('a'), ERegexp.symbol('b'))
        val deriv = DerivativeBuilder.getDerivative(a, expr)

        assertEquals(ERegexp.One, deriv)
    }

    @Test
    fun `test derivative of Plus with both matching`() {
        val a = ERegexp.symbol('a')
        val expr = ERegexp.plus(ERegexp.symbol('a'), ERegexp.symbol('a'))
        val deriv = DerivativeBuilder.getDerivative(a, expr)

        assertTrue(deriv is ERegexp.One || deriv.toString() == "1")
    }

    @Test
    fun `test derivative of Plus with neither matching`() {
        val a = ERegexp.symbol('a')
        val expr = ERegexp.plus(ERegexp.symbol('b'), ERegexp.symbol('c'))
        val deriv = DerivativeBuilder.getDerivative(a, expr)

        assertEquals(ERegexp.Zero, deriv)
    }

    @Test
    fun `test derivative of Meet`() {
        val a = ERegexp.symbol('a')
        val expr = ERegexp.meet(ERegexp.symbol('a'), ERegexp.symbol('b'))
        val deriv = DerivativeBuilder.getDerivative(a, expr)

        assertEquals(ERegexp.Zero, deriv)
    }

    @Test
    fun `test derivative of Meet with both matching`() {
        val a = ERegexp.symbol('a')
        val expr = ERegexp.meet(ERegexp.symbol('a'), ERegexp.symbol('a'))
        val deriv = DerivativeBuilder.getDerivative(a, expr)

        assertEquals(ERegexp.One, deriv)
    }

    @Test
    fun `test derivative of Dot with left matching`() {
        val a = ERegexp.symbol('a')
        val expr = ERegexp.dot(ERegexp.symbol('a'), ERegexp.symbol('b'))
        val deriv = DerivativeBuilder.getDerivative(a, expr)

        val expected = ERegexp.dot(ERegexp.One, ERegexp.symbol('b'))
        assertEquals(expected, deriv)
    }

    @Test
    fun `test derivative of Dot with left not matching`() {
        val a = ERegexp.symbol('a')
        val expr = ERegexp.dot(ERegexp.symbol('b'), ERegexp.symbol('c'))
        val deriv = DerivativeBuilder.getDerivative(a, expr)

        assertEquals(ERegexp.Zero, deriv)
    }

    @Test
    fun `test derivative of Dot with left containing empty`() {
        val a = ERegexp.symbol('a')
        val expr = ERegexp.dot(ERegexp.star(ERegexp.symbol('a')), ERegexp.symbol('b'))
        val deriv = DerivativeBuilder.getDerivative(a, expr)

        assertNotNull(deriv)
        assertTrue(deriv.toString().contains("a") || deriv.toString().contains("*"))
    }

    @Test
    fun `test derivative of Dot with left containing empty and right matching`() {
        val a = ERegexp.symbol('a')
        val expr = ERegexp.dot(ERegexp.star(ERegexp.symbol('b')), ERegexp.symbol('a'))
        val deriv = DerivativeBuilder.getDerivative(a, expr)

        assertEquals(ERegexp.One, deriv)
    }

    @Test
    fun `test derivative of Star`() {
        val a = ERegexp.symbol('a')
        val expr = ERegexp.star(ERegexp.symbol('a'))
        val deriv = DerivativeBuilder.getDerivative(a, expr)

        val expected = ERegexp.dot(ERegexp.One, expr)
        assertEquals(expected, deriv)
    }

    @Test
    fun `test derivative of Star with complex inner`() {
        val a = ERegexp.symbol('a')
        val inner = ERegexp.plus(ERegexp.symbol('a'), ERegexp.symbol('b'))
        val expr = ERegexp.star(inner)
        val deriv = DerivativeBuilder.getDerivative(a, expr)

        assertNotNull(deriv)
        assertTrue(deriv.toString().contains("+") || deriv.toString().contains("*"))
    }

    @Test
    fun `test derivative of Star with no matching`() {
        val a = ERegexp.symbol('a')
        val expr = ERegexp.star(ERegexp.symbol('b'))
        val deriv = DerivativeBuilder.getDerivative(a, expr)

        assertEquals(ERegexp.Zero, deriv)
    }

    @ParameterizedTest
    @MethodSource("derivativeProvider")
    fun `test derivative for various expressions`(symbol: Char, expression: String, expected: String) {
        val a = ERegexp.symbol(symbol)
        val regexp = expression.toERegexp()
        val deriv = DerivativeBuilder.getDerivative(a, regexp)
        val expectedRegexp = expected.toERegexp()

        assertEquals(expectedRegexp.toString(), deriv.toString())
    }

    fun derivativeProvider(): Stream<Arguments> = Stream.of(
        Arguments.of('a', "a", "1"),
        Arguments.of('a', "b", "0"),
        Arguments.of('a', "a+b", "1"),
        Arguments.of('a', "b+c", "0"),
        Arguments.of('a', "a&a", "1"),
        Arguments.of('a', "a&b", "0"),
        Arguments.of('a', "a*b", "b"),
        Arguments.of('a', "b*a", "0"),
        Arguments.of('a', "a#", "a#"),
        Arguments.of('a', "(a+b)#", "(a+b)#"),
        Arguments.of('a', "1*a", "1")
    )

    @ParameterizedTest
    @MethodSource("multipleDerivativeProvider")
    fun `test multiple derivatives`(symbols: String, expression: String, expected: String) {
        var current = expression.toERegexp()
        for (c in symbols.toCharArray()) {
            val a = ERegexp.symbol(c)
            current = DerivativeBuilder.getDerivative(a, current)
        }
        val expectedRegexp = expected.toERegexp()
        assertEquals(expectedRegexp.toString(), current.toString())
    }

    fun multipleDerivativeProvider(): Stream<Arguments> = Stream.of(
        Arguments.of("a", "a*b", "b"),
        Arguments.of("ab", "a*b", "1"),
        Arguments.of("aa", "a#", "a#"),
        Arguments.of("ab", "(a+b)#", "(a+b)#"),
        Arguments.of("ab", "a&b", "0")
    )

    @Test
    fun `test derivative of nested expressions`() {
        val a = ERegexp.symbol('a')
        val expr = "(a*b)#".toERegexp()
        val deriv = DerivativeBuilder.getDerivative(a, expr)

        assertNotNull(deriv)
    }

    @Test
    fun `test derivative of star expression returns to itself`() {
        val a = ERegexp.symbol('a')
        val expr = ERegexp.star(ERegexp.symbol('a'))
        val deriv1 = DerivativeBuilder.getDerivative(a, expr)
        val deriv2 = DerivativeBuilder.getDerivative(a, deriv1)

        assertEquals(deriv1.toString(), deriv2.toString())
    }

    @Test
    fun `test derivative of plus expression distributes`() {
        val a = ERegexp.symbol('a')
        val left = ERegexp.symbol('a')
        val right = ERegexp.symbol('b')
        val expr = ERegexp.plus(left, right)

        val deriv = DerivativeBuilder.getDerivative(a, expr)
        val expected = ERegexp.plus(
            DerivativeBuilder.getDerivative(a, left),
            DerivativeBuilder.getDerivative(a, right)
        )

        assertEquals(expected.toString(), deriv.toString())
    }

    @Test
    fun `test derivative of meet expression distributes`() {
        val a = ERegexp.symbol('a')
        val left = ERegexp.symbol('a')
        val right = ERegexp.symbol('a')
        val expr = ERegexp.meet(left, right)

        val deriv = DerivativeBuilder.getDerivative(a, expr)
        val expected = ERegexp.meet(
            DerivativeBuilder.getDerivative(a, left),
            DerivativeBuilder.getDerivative(a, right)
        )

        assertEquals(expected.toString(), deriv.toString())
    }

    @Test
    fun `test derivative with very large expression`() {
        val a = ERegexp.symbol('a')
        val expr = "((a*b)*c)#".toERegexp()
        val deriv = DerivativeBuilder.getDerivative(a, expr)
        assertNotNull(deriv)
    }
}