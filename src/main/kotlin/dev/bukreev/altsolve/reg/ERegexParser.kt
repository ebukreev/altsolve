package dev.bukreev.altsolve.reg

class ERegexParser(private val s: String) {
    private var pos = 0

    private fun current(): Char = if (pos < s.length) s[pos] else '\u0000'

    private fun skipWhitespace() {
        while (pos < s.length && s[pos].isWhitespace()) pos++
    }

    private fun peek(): Char {
        skipWhitespace()
        return current()
    }

    private fun parseUnion(): ERegexp {
        var left = parseMeet()
        while (peek() == '+') {
            pos++
            skipWhitespace()
            val right = parseMeet()
            left = ERegexp.plus(left, right)
        }
        return left
    }

    private fun parseMeet(): ERegexp {
        var left = parseConcat()
        while (peek() == '&') {
            pos++
            skipWhitespace()
            val right = parseConcat()
            left = ERegexp.meet(left, right)
        }
        return left
    }

    private fun parseConcat(): ERegexp {
        var left = parsePostfix()
        while (peek() == '*') {
            pos++
            skipWhitespace()
            val right = parsePostfix()
            left = ERegexp.dot(left, right)
        }
        return left
    }

    private fun parsePostfix(): ERegexp {
        var expr = parsePrefix()

        while (true) {
            skipWhitespace()
            when (current()) {
                '#' -> {
                    pos++
                    expr = ERegexp.star(expr)
                }
                '-' -> {
                    pos++
                    skipWhitespace()
                    if (current() == '#') {
                        pos++
                        expr = ERegexp.costar(expr)
                    } else {
                        throw IllegalArgumentException("Expected '#', found '${current()}'")
                    }
                }
                else -> break
            }
        }
        return expr
    }

    private fun parsePrefix(): ERegexp {
        skipWhitespace()
        if (current() == '~') {
            pos++
            skipWhitespace()
            val expr = parsePrefix()
            return ERegexp.dual(expr)
        }
        return parsePrimary()
    }

    private fun parsePrimary(): ERegexp {
        skipWhitespace()
        when (val c = current()) {
            '(' -> {
                pos++
                skipWhitespace()
                val expr = parseUnion()
                skipWhitespace()
                if (current() == ')') {
                    pos++
                } else {
                    throw IllegalArgumentException("Expected ')', found '${current()}'")
                }
                return expr
            }
            '0' -> {
                pos++
                return ERegexp.Zero
            }
            '1' -> {
                pos++
                return ERegexp.One
            }
            else -> {
                if (c.isLetterOrDigit()) {
                    pos++
                    return ERegexp.symbol(c)
                } else {
                    throw IllegalArgumentException("Unexpected character: '$c' at position $pos")
                }
            }
        }
    }

    fun parse(): ERegexp {
        val result = parseUnion()
        skipWhitespace()
        if (pos < s.length) {
            throw IllegalArgumentException("Unexpected characters at end: ${s.substring(pos)}")
        }
        return result
    }
}

fun String.toERegexp(): ERegexp = ERegexParser(this).parse()
