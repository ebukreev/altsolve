package dev.bukreev.altsolve.reg

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
import java.util.stream.Stream

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ERegexParserTest {

    @ParameterizedTest
    @MethodSource("basicExpressionProvider")
    fun `test parse basic expressions`(input: String, expectedToString: String) {
        val result = input.toERegexp()
        assertEquals(expectedToString, result.toString())
    }

    fun basicExpressionProvider(): Stream<Arguments> = Stream.of(
        Arguments.of("a", "a"),
        Arguments.of("a*b", "(a * b)"),
        Arguments.of("a+b", "(a + b)"),
        Arguments.of("a&b", "~(~a + ~b)"),
        Arguments.of("(a+b)*c", "((a + b) * c)"),
        Arguments.of("a#", "(a)#"),
        Arguments.of("a-#", "~((~a)#)"),
        Arguments.of("~a", "~a"),
        Arguments.of("~(a+b)", "~(a + b)"),
        Arguments.of("~(a*b)", "(~a * ~b)"),
        Arguments.of("(a+b)#", "(a + b)#"),
        Arguments.of("a*b#", "(a * (b)#)"),
        Arguments.of("~0", "~0"),
        Arguments.of("~(a#)", "~((a)#)"),
        Arguments.of("a#&b#", "~(~((a)#) + ~((b)#))"),
        Arguments.of("a#-#", "~((~((a)#))#)"),
        Arguments.of("~(a#)-#", "~((a)#)"),
        Arguments.of("a*b*c", "((a * b) * c)"),
        Arguments.of("a##", "(a)#"),
        Arguments.of("a-#-#", "~((~a)#)"),
        Arguments.of("a#-#*b", "(~((~((a)#))#) * b)"),
        Arguments.of("(a+b)#*~(c&d)", "((a + b)# * (~c + ~d))"),
        Arguments.of("1", "1"),
    )


    @ParameterizedTest
    @MethodSource("precedenceProvider")
    fun `test operator precedence`(input: String, expectedToString: String) {
        val result = input.toERegexp()
        assertEquals(expectedToString, result.toString())
    }

    fun precedenceProvider(): Stream<Arguments> = Stream.of(
        Arguments.of("~a*b", "(~a * b)"),
        Arguments.of("a*~b", "(a * ~b)"),
        Arguments.of("~a+b", "(~a + b)"),
        Arguments.of("~a&b", "~(a + ~b)"),
        Arguments.of("a+~b", "(a + ~b)"),

        Arguments.of("a#*b", "((a)# * b)"),
        Arguments.of("a*b#", "(a * (b)#)"),
        Arguments.of("a-#*b", "(~((~a)#) * b)"),
        Arguments.of("a*b-#", "(a * ~((~b)#))"),

        Arguments.of("a+b*c", "(a + (b * c))"),
        Arguments.of("a*b+c", "((a * b) + c)"),

        Arguments.of("a&b*c", "~(~a + (~b * ~c))"),
        Arguments.of("a*b&c", "~((~a * ~b) + ~c)"),

        Arguments.of("a+b+c", "((a + b) + c)"),
        Arguments.of("a&b&c", "~((~a + ~b) + ~c)"),
        Arguments.of("a*b*c", "((a * b) * c)"),

        Arguments.of("a+b&c*d", "(a + ~(~b + (~c * ~d)))"),
        Arguments.of("(a+b)&(c+d)", "~(~(a + b) + ~(c + d))")
    )

    @ParameterizedTest
    @MethodSource("dualProvider")
    fun `test dual operation`(input: String, expectedDualToString: String) {
        val expr = input.toERegexp()
        val dual = ERegexp.dual(expr)
        assertEquals(expectedDualToString, dual.toString())
    }

    fun dualProvider(): Stream<Arguments> = Stream.of(
        Arguments.of("a", "~a"),
        Arguments.of("~a", "a"),
        Arguments.of("a+b", "~(a + b)"),
        Arguments.of("a&b", "(~a + ~b)"),
        Arguments.of("a*b", "(~a * ~b)"),
        Arguments.of("a#", "~((a)#)"),
        Arguments.of("a-#", "(~a)#"),
        Arguments.of("0", "~0"),
        Arguments.of("~(a+b)", "(a + b)"),
        Arguments.of("~(a&b)", "~(~a + ~b)"),
        Arguments.of("~(a#)", "(a)#"),
        Arguments.of("~(a-#)", "~((~a)#)"),
        Arguments.of("~0", "0"),
        Arguments.of("(a+b)#", "~((a + b)#)")
    )


    @ParameterizedTest
    @MethodSource("doubleDualProvider")
    fun `test double dual returns original`(input: String) {
        val expr = input.toERegexp()
        val doubleDual = ERegexp.dual(ERegexp.dual(expr))
        assertEquals(expr.toString(), doubleDual.toString())
    }

    fun doubleDualProvider(): Stream<Arguments> = Stream.of(
        Arguments.of("a"),
        Arguments.of("a+b"),
        Arguments.of("a&b"),
        Arguments.of("a*b"),
        Arguments.of("a#"),
        Arguments.of("a-#"),
        Arguments.of("~(a+b)"),
        Arguments.of("(a+b)#"),
        Arguments.of("a#&b#"),
        Arguments.of("~(a#)-#"),
        Arguments.of("0"),
        Arguments.of("~0")
    )

    @ParameterizedTest
    @MethodSource("normalizationProvider")
    fun `test normalization`(input: String, expectedNormalizedToString: String) {
        val expr = input.toERegexp()
        assertEquals(expectedNormalizedToString, expr.toString())
    }

    fun normalizationProvider(): Stream<Arguments> = Stream.of(
        Arguments.of("a+0", "a"),
        Arguments.of("0+a", "a"),
        Arguments.of("a+~0", "~0"),
        Arguments.of("~0+a", "~0"),

        Arguments.of("a&~0", "a"),
        Arguments.of("~0&a", "a"),
        Arguments.of("a&0", "0"),
        Arguments.of("0&a", "0"),

        Arguments.of("a*1", "a"),
        Arguments.of("1*a", "a"),
        Arguments.of("a*0", "(a * 0)"),
        Arguments.of("0*a", "0"),

        Arguments.of("0#", "1"),
        Arguments.of("1#", "1"),
        Arguments.of("(a#)#", "(a)#"),

        Arguments.of("0-#", "0"),
        Arguments.of("1-#", "1"),
        Arguments.of("(a-#)-#", "~((~a)#)")
    )


    @ParameterizedTest
    @MethodSource("invalidExpressionProvider")
    fun `test invalid expressions throw exception`(input: String, expectedErrorSubstring: String) {
        val exception = assertThrows(IllegalArgumentException::class.java) {
            input.toERegexp()
        }
        assertTrue(exception.message?.contains(expectedErrorSubstring) ?: false)
    }

    fun invalidExpressionProvider(): Stream<Arguments> = Stream.of(
        Arguments.of("", "Unexpected character"),
        Arguments.of("a+", "Unexpected character"),
        Arguments.of("(a+b", "Expected ')'"),
        Arguments.of("a-", "Expected '#'"),
        Arguments.of("a-#-", "Expected '#'"),
        Arguments.of("~", "Unexpected character"),
        Arguments.of("**", "Unexpected character"),
        Arguments.of("a&", "Unexpected character"),
        Arguments.of("a#~", "Unexpected character")
    )

    @Test
    fun `test complex nested expression`() {
        val expr = "((~(a#)-#)*b+0)&c#".toERegexp()
        val expected = "~(((a)# * ~b) + ~((c)#))"
        assertEquals(expected, expr.toString())

        val dual = ERegexp.dual(expr)
        assertEquals(expr.toString(), ERegexp.dual(dual).toString())
    }

    @Test
    fun `test expression with all operators`() {
        val expr = "~(a#)&(b*c)+d-#".toERegexp()
        assertNotNull(expr)

        val dual = ERegexp.dual(expr)
        assertNotNull(dual)

        val doubleDual = ERegexp.dual(dual)
        assertEquals(expr.toString(), doubleDual.toString())
    }

    @Test
    fun `test large expression`() {
        val expr = "(((a*b)+c)#&~(d&e)-#)*f".toERegexp()
        assertNotNull(expr)

        val exprString = expr.toString()
        assertTrue(exprString.contains("#"))
        assertTrue(exprString.contains("~"))
        assertTrue(exprString.contains("&") || exprString.contains("+") || exprString.contains("*"))
    }

    @Test
    fun `test star-free expression from paper`() {
        val expr = "(a*b)&(b*a)".toERegexp()
        assertEquals("~((~a * ~b) + (~b * ~a))", expr.toString())

        assertFalse(expr.toString().contains("#"))
    }

    @Test
    fun `test complement expression from paper`() {
        val expr = "~a".toERegexp()
        assertEquals("~a", expr.toString())

        val doubleDual = ERegexp.dual(ERegexp.dual(expr))
        assertEquals(expr.toString(), doubleDual.toString())
    }

    @Test
    fun `test expression with costar`() {
        val expr = "a-#".toERegexp()
        assertEquals("~((~a)#)", expr.toString())

        val dual = ERegexp.dual(expr)
        assertEquals("(~a)#", dual.toString())
    }

    @Test
    fun `test all constants`() {
        val zero = "0".toERegexp()
        assertEquals("0", zero.toString())

        val one = "1".toERegexp()
        assertEquals("1", one.toString())

        val top = "~0".toERegexp()
        assertEquals("~0", top.toString())

        assertEquals("~0", ERegexp.dual(zero).toString())
        assertEquals("1", ERegexp.dual(one).toString())
        assertEquals("0", ERegexp.dual(top).toString())
    }

    @Test
    fun `test left associativity`() {
        val expr = "a*b*c".toERegexp()
        assertEquals("((a * b) * c)", expr.toString())

        val expr2 = "a+b+c".toERegexp()
        assertEquals("((a + b) + c)", expr2.toString())

        val expr3 = "a&b&c".toERegexp()
        assertEquals("~((~a + ~b) + ~c)", expr3.toString())
    }
}