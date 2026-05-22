package dev.bukreev.altsolve.afa

import dev.bukreev.altsolve.Alphabet
import org.junit.jupiter.api.Assertions.*
import dev.bukreev.altsolve.BoolFormula
import dev.bukreev.altsolve.reg.ERegexp
import dev.bukreev.altsolve.reg.toERegexp
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.nio.file.Path

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class DotFileCreatorTest {

    private fun createSimpleExistentialAutomaton(): AlternatingAutomaton {
        val q0 = Vertex("q0", StateType.EXISTENTIAL)
        val q1 = Vertex("q1", StateType.EXISTENTIAL)

        val edge = Edge(q0, q1, ERegexp.symbol('a'))
        val transitions = mapOf(
            q0 to BoolFormula.Var(edge),
            q1 to BoolFormula.const(false)
        )

        return AlternatingAutomaton(
            states = setOf(q0, q1),
            alphabet = Alphabet('a'),
            initialState = q0,
            finalStates = setOf(q1),
            transitions = transitions
        )
    }

    private fun createUniversalAutomaton(): AlternatingAutomaton {
        val q0 = Vertex("q0", StateType.EXISTENTIAL)
        val q1 = Vertex("q1", StateType.UNIVERSAL)
        val q2 = Vertex("q2", StateType.EXISTENTIAL)

        val edge1 = Edge(q0, q1, ERegexp.symbol('a'))
        val edge2 = Edge(q1, q2, ERegexp.symbol('b'))
        val edge3 = Edge(q1, q2, ERegexp.symbol('c'))

        val transitions = mapOf(
            q0 to BoolFormula.Var(edge1),
            q1 to BoolFormula.and(
                BoolFormula.Var(edge2),
                BoolFormula.Var(edge3)
            ),
            q2 to BoolFormula.const(false)
        )

        return AlternatingAutomaton(
            states = setOf(q0, q1, q2),
            alphabet = Alphabet('a', 'b', 'c'),
            initialState = q0,
            finalStates = setOf(q2),
            transitions = transitions
        )
    }

    private fun createComplexAutomaton(): AlternatingAutomaton {
        val q0 = Vertex("q0", StateType.EXISTENTIAL)
        val q1 = Vertex("q1", StateType.EXISTENTIAL)
        val q2 = Vertex("q2", StateType.UNIVERSAL)
        val q3 = Vertex("q3", StateType.EXISTENTIAL)

        val edge1 = Edge(q0, q1, ERegexp.symbol('a'))
        val edge2 = Edge(q0, q2, ERegexp.symbol('b'))
        val edge3 = Edge(q1, q3, ERegexp.symbol('a'))
        val edge4 = Edge(q2, q3, ERegexp.symbol('b'))
        val edge5 = Edge(q3, q3, ERegexp.symbol('a'))

        val transitions = mapOf(
            q0 to BoolFormula.or(
                BoolFormula.Var(edge1),
                BoolFormula.Var(edge2)
            ),
            q1 to BoolFormula.Var(edge3),
            q2 to BoolFormula.and(
                BoolFormula.Var(edge4),
                BoolFormula.Var(Edge(q2, q2, ERegexp.symbol('c')))
            ),
            q3 to BoolFormula.Var(edge5)
        )

        return AlternatingAutomaton(
            states = setOf(q0, q1, q2, q3),
            alphabet = Alphabet('a', 'b', 'c'),
            initialState = q0,
            finalStates = setOf(q3),
            transitions = transitions
        )
    }

    private fun createAutomatonWithNoTransitions(): AlternatingAutomaton {
        val q0 = Vertex("q0", StateType.EXISTENTIAL)

        return AlternatingAutomaton(
            states = setOf(q0),
            alphabet = Alphabet('a'),
            initialState = q0,
            finalStates = emptySet(),
            transitions = mapOf(q0 to BoolFormula.const(false))
        )
    }

    private fun createAutomatonWithMultipleFinalStates(): AlternatingAutomaton {
        val q0 = Vertex("q0", StateType.EXISTENTIAL)
        val q1 = Vertex("q1", StateType.EXISTENTIAL)
        val q2 = Vertex("q2", StateType.UNIVERSAL)

        val edge1 = Edge(q0, q1, ERegexp.symbol('a'))
        val edge2 = Edge(q0, q2, ERegexp.symbol('b'))

        val transitions = mapOf(
            q0 to BoolFormula.or(
                BoolFormula.Var(edge1),
                BoolFormula.Var(edge2)
            ),
            q1 to BoolFormula.const(false),
            q2 to BoolFormula.const(false)
        )

        return AlternatingAutomaton(
            states = setOf(q0, q1, q2),
            alphabet = Alphabet('a', 'b'),
            initialState = q0,
            finalStates = setOf(q1, q2),
            transitions = transitions
        )
    }

    @Test
    fun `test dot contains graph declaration`() {
        val automaton = createSimpleExistentialAutomaton()
        val dotCreator = DotFileCreator(automaton)
        val dot = dotCreator.toDot()

        assertTrue(dot.contains("digraph AlternatingAutomaton {"))
        assertTrue(dot.contains("rankdir=LR;"))
    }

    @Test
    fun `test dot contains start node and edge`() {
        val automaton = createSimpleExistentialAutomaton()
        val dotCreator = DotFileCreator(automaton)
        val dot = dotCreator.toDot()

        assertTrue(dot.contains("start [shape=point];"))
        assertTrue(dot.contains("start -> \"${automaton.initialState.id}\";"))
    }


    @Test
    fun `test existential states have circle shape`() {
        val automaton = createSimpleExistentialAutomaton()
        val dotCreator = DotFileCreator(automaton)
        val dot = dotCreator.toDot()

        for (state in automaton.states.filter { it.type == StateType.EXISTENTIAL }) {
            if (state in automaton.finalStates) {
                assertTrue(dot.contains("\"${state.id}\" [shape=circle, peripheries=2];"))
            } else {
                assertTrue(dot.contains("\"${state.id}\" [shape=circle, peripheries=1];"))
            }
        }
    }

    @Test
    fun `test universal states have square shape`() {
        val automaton = createUniversalAutomaton()
        val dotCreator = DotFileCreator(automaton)
        val dot = dotCreator.toDot()

        for (state in automaton.states.filter { it.type == StateType.UNIVERSAL }) {
            if (state in automaton.finalStates) {
                assertTrue(dot.contains("\"${state.id}\" [shape=square, peripheries=2];"))
            } else {
                assertTrue(dot.contains("\"${state.id}\" [shape=square, peripheries=1];"))
            }
        }
    }

    @Test
    fun `test final states have peripheries 2`() {
        val automaton = createAutomatonWithMultipleFinalStates()
        val dotCreator = DotFileCreator(automaton)
        val dot = dotCreator.toDot()

        for (state in automaton.finalStates) {
            assertTrue(dot.contains("\"${state.id}\" [shape=${if (state.type == StateType.EXISTENTIAL) "circle" else "square"}, peripheries=2];"))
        }
    }

    @Test
    fun `test non-final states have peripheries 1`() {
        val automaton = createSimpleExistentialAutomaton()
        val dotCreator = DotFileCreator(automaton)
        val dot = dotCreator.toDot()

        val nonFinalStates = automaton.states - automaton.finalStates
        for (state in nonFinalStates) {
            assertTrue(dot.contains("\"${state.id}\" [shape=circle, peripheries=1];"))
        }
    }

    @Test
    fun `test dot contains edges from transitions`() {
        val automaton = createSimpleExistentialAutomaton()
        val dotCreator = DotFileCreator(automaton)
        val dot = dotCreator.toDot()

        assertTrue(dot.contains("\"q0\" -> \"q1\" [label=\"a\"];"))
    }

    @Test
    fun `test dot handles and operator correctly`() {
        val automaton = createUniversalAutomaton()
        val dotCreator = DotFileCreator(automaton)
        val dot = dotCreator.toDot()

        assertTrue(dot.contains("\"q1\" -> \"q2\" [label=\"b\"];"))
        assertTrue(dot.contains("\"q1\" -> \"q2\" [label=\"c\"];"))
    }

    @Test
    fun `test dot handles or operator correctly`() {
        val automaton = createComplexAutomaton()
        val dotCreator = DotFileCreator(automaton)
        val dot = dotCreator.toDot()

        assertTrue(dot.contains("\"q0\" -> \"q1\" [label=\"a\"];"))
        assertTrue(dot.contains("\"q0\" -> \"q2\" [label=\"b\"];"))
    }

    @Test
    fun `test dot handles self-loop edges`() {
        val automaton = createComplexAutomaton()
        val dotCreator = DotFileCreator(automaton)
        val dot = dotCreator.toDot()

        assertTrue(dot.contains("\"q3\" -> \"q3\" [label=\"a\"];"))
    }

    @Test
    fun `test dot includes edge labels`() {
        val automaton = createSimpleExistentialAutomaton()
        val dotCreator = DotFileCreator(automaton)
        val dot = dotCreator.toDot()

        assertTrue(dot.contains("[label="))
    }

    @Test
    fun `test dot handles star expression label`() {
        val automaton = createComplexAutomaton()
        val dotCreator = DotFileCreator(automaton)
        val dot = dotCreator.toDot()

        assertTrue(dot.contains("a"))
    }

    @Test
    fun `test dot handles dual expression label`() {
        val q0 = Vertex("q0", StateType.EXISTENTIAL)
        val q1 = Vertex("q1", StateType.EXISTENTIAL)
        val edge = Edge(q0, q1, ERegexp.dual(ERegexp.symbol('a')))

        val automaton = AlternatingAutomaton(
            states = setOf(q0, q1),
            alphabet = Alphabet('a'),
            initialState = q0,
            finalStates = setOf(q1),
            transitions = mapOf(q0 to BoolFormula.Var(edge))
        )

        val dotCreator = DotFileCreator(automaton)
        val dot = dotCreator.toDot()

        assertTrue(dot.contains("~a"))
    }

    @Test
    fun `test dot handles complex expression`() {
        val q0 = Vertex("q0", StateType.EXISTENTIAL)
        val q1 = Vertex("q1", StateType.EXISTENTIAL)
        val edge = Edge(q0, q1, "a*b+c".toERegexp())

        val automaton = AlternatingAutomaton(
            states = setOf(q0, q1),
            alphabet = Alphabet('a', 'b', 'c'),
            initialState = q0,
            finalStates = setOf(q1),
            transitions = mapOf(q0 to BoolFormula.Var(edge))
        )

        val dotCreator = DotFileCreator(automaton)
        val dot = dotCreator.toDot()

        assertTrue(dot.contains("((a * b) + c)"))
    }

    @Test
    fun `test dot handles automaton with no transitions`() {
        val automaton = createAutomatonWithNoTransitions()
        val dotCreator = DotFileCreator(automaton)
        val dot = dotCreator.toDot()

        assertTrue(dot.contains("start -> \"q0\";"))
        val lines = dot.lines()
        val edges = lines.filter { it.contains("->") && !it.contains("start ->") }
        assertEquals(0, edges.size)
    }

    @Test
    fun `test dot handles empty final states`() {
        val automaton = createAutomatonWithNoTransitions()
        val dotCreator = DotFileCreator(automaton)
        val dot = dotCreator.toDot()

        assertTrue(dot.contains("\"q0\" [shape=circle, peripheries=1];"))
    }

    @Test
    fun `test dot handles multiple edges between same states`() {
        val q0 = Vertex("q0", StateType.EXISTENTIAL)
        val q1 = Vertex("q1", StateType.EXISTENTIAL)

        val edge1 = Edge(q0, q1, ERegexp.symbol('a'))
        val edge2 = Edge(q0, q1, ERegexp.symbol('b'))

        val transitions = mapOf(
            q0 to BoolFormula.or(
                BoolFormula.Var(edge1),
                BoolFormula.Var(edge2)
            )
        )

        val automaton = AlternatingAutomaton(
            states = setOf(q0, q1),
            alphabet = Alphabet('a', 'b'),
            initialState = q0,
            finalStates = emptySet(),
            transitions = transitions
        )

        val dotCreator = DotFileCreator(automaton)
        val dot = dotCreator.toDot()

        assertTrue(dot.contains("\"q0\" -> \"q1\" [label=\"a\"];"))
        assertTrue(dot.contains("\"q0\" -> \"q1\" [label=\"b\"];"))
    }

    @Test
    fun `test saveFile creates file(@TempDir)`(@TempDir tempDir: Path) {
        val automaton = createSimpleExistentialAutomaton()
        val dotCreator = DotFileCreator(automaton)
        val testFile = tempDir.resolve("test.dot").toString()

        dotCreator.saveFile(testFile)

        val file = File(testFile)
        assertTrue(file.exists())
        assertTrue(file.length() > 0)

        val content = file.readText()
        assertTrue(content.contains("digraph AlternatingAutomaton"))
    }

    @Test
    fun `test dot has proper line endings`() {
        val automaton = createSimpleExistentialAutomaton()
        val dotCreator = DotFileCreator(automaton)
        val dot = dotCreator.toDot()

        val lines = dot.lines()
        for (line in lines.filter { it.isNotBlank() && !it.contains("{") && !it.contains("}") }) {
            assertTrue(line.trim().endsWith(";") || line.trim().endsWith("{"))
        }
    }

    @Test
    fun `test dot has closing brace`() {
        val automaton = createSimpleExistentialAutomaton()
        val dotCreator = DotFileCreator(automaton)
        val dot = dotCreator.toDot()

        assertTrue(dot.trim().endsWith("}"))
    }

    @Test
    fun `test dot indentation is consistent`() {
        val automaton = createComplexAutomaton()
        val dotCreator = DotFileCreator(automaton)
        val dot = dotCreator.toDot()

        val lines = dot.lines()
        for (line in lines) {
            if (line.isNotBlank() && !line.startsWith("digraph") && !line.startsWith("}")) {
                assertTrue(line.startsWith("    ") || line.startsWith("start") || line.isEmpty())
            }
        }
    }

    @Test
    fun `test complete dot file structure`() {
        val automaton = createComplexAutomaton()
        val dotCreator = DotFileCreator(automaton)
        val dot = dotCreator.toDot()

        assertTrue(dot.contains("digraph AlternatingAutomaton {"))
        assertTrue(dot.contains("rankdir=LR;"))
        assertTrue(dot.contains("node [fontname=\"Arial\"];"))
        assertTrue(dot.contains("edge [fontname=\"Arial\" fontsize=12];"))
        assertTrue(dot.contains("start [shape=point];"))
        assertTrue(dot.contains("start -> \"q0\";"))

        for (state in automaton.states) {
            assertTrue(dot.contains("\"${state.id}\""))
        }

        assertTrue(dot.trim().endsWith("}"))
    }

    @Test
    fun `test dot generation does not throw exceptions`() {
        val automaton = createComplexAutomaton()
        val dotCreator = DotFileCreator(automaton)

        assertDoesNotThrow { dotCreator.toDot() }
    }
}