package org.anarres.cpp;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;

// import static org.anarres.cpp.Token.*; // Removed
import org.anarres.cpp.TokenType; // Added
import static org.anarres.cpp.TokenType.*; // Added static import for convenience in tests
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.fail;

public class PreprocessorTest {

    private static final Logger LOG = LoggerFactory.getLogger(PreprocessorTest.class);

    private OutputStreamWriter writer;
    private Preprocessor p;

    @BeforeEach
    public void setUp() throws Exception {
        final PipedOutputStream po = new PipedOutputStream();
        writer = new OutputStreamWriter(po);

        p = new Preprocessor();
        p.addInput(
                new LexerSource(
                        new InputStreamReader(
                                new PipedInputStream(po)
                        ),
                        true
                )
        );
    }

    private static class I {

        private final String t;

        public I(String t) {
            this.t = t;
        }

        public String getText() {
            return t;
        }

        @Override
        public String toString() {
            return getText();
        }
    }

    private static I I(String t) {
        return new I(t);
    }

    /*
     * When writing tests in this file, remember the preprocessor
     * stashes NLs, so you won't see an immediate NL at the end of any
     * input line. You will see it right before the next nonblank on
     * the following input line.
     */
    @Test
    public void testPreprocessor() throws Exception {
        /* Magic macros */
        testInput("line = __LINE__\n",
                I("line"), WHITESPACE, '=', WHITESPACE, NUMBER
        /*, NL - all nls deferred so as not to block the reader */
        );
        testInput("file = __FILE__\n", NL, /* from before, etc */
                I("file"), WHITESPACE, '=', WHITESPACE, STRING
        );

        /* Simple definitions */
        testInput("#define A a /* a defined */\n", NL);
        testInput("#define B b /* b defined */\n", NL);
        testInput("#define C c /* c defined */\n", NL);

        /* Expansion of arguments */
        testInput("#define EXPAND(x) x\n", NL);
        testInput("EXPAND(a)\n", NL, I("a"));
        testInput("EXPAND(A)\n", NL, I("a"));

        /* Stringification */
        testInput("#define _STRINGIFY(x) #x\n", NL);
        testInput("_STRINGIFY(A)\n", NL, "A");
        testInput("#define STRINGIFY(x) _STRINGIFY(x)\n", NL);
        testInput("STRINGIFY(b)\n", NL, "b");
        testInput("STRINGIFY(A)\n", NL, "a");

        /* Concatenation */
        testInput("#define _CONCAT(x, y) x ## y\n", NL);
        testInput("_CONCAT(A, B)\n", NL, I("AB"));
        testInput("#define A_CONCAT done_a_concat\n", NL);
        testInput("_CONCAT(A, _CONCAT(B, C))\n", NL,
                I("done_a_concat"), '(', I("b"), ',', WHITESPACE, I("c"), ')'
        );
        testInput("#define CONCAT(x, y) _CONCAT(x, y)\n", NL);
        testInput("CONCAT(A, CONCAT(B, C))\n", NL, I("abc"));
        testInput("#define _CONCAT3(x, y, z) x ## y ## z\n", NL);
        testInput("_CONCAT3(a, b, c)\n", NL, I("abc"));
        testInput("_CONCAT3(A, B, C)\n", NL, I("ABC"));
        testInput("_CONCAT(test_, inline)\n", NL, I("test_inline"));
        testInput("_CONCAT(test_, \nnewline)\n", NL, I("test_newline"));

        /* Redefinitions, undefinitions. */
        testInput("#define two three\n", NL);
        testInput("one /* one */\n", NL, I("one"), WHITESPACE, CCOMMENT);
        testInput("#define one two\n", NL);
        testInput("one /* three */\n", NL, I("three"), WHITESPACE, CCOMMENT);
        testInput("#undef two\n", NL);
        testInput("#define two five\n", NL);
        testInput("one /* five */\n", NL, I("five"), WHITESPACE, CCOMMENT);
        testInput("#undef two\n", NL);
        testInput("one /* two */\n", NL, I("two"), WHITESPACE, CCOMMENT);
        testInput("#undef one\n", NL);
        testInput("#define one four\n", NL);
        testInput("one /* four */\n", NL, I("four"), WHITESPACE, CCOMMENT);
        testInput("#undef one\n", NL);
        testInput("#define one one\n", NL);
        testInput("one /* one */\n", NL, I("one"), WHITESPACE, CCOMMENT);

        /* Variadic macros. */
        testInput("#define var(x...) a x __VA_ARGS__ b\n", NL);
        testInput("var(e, f, g)\n", NL,
                I("a"), WHITESPACE,
                I("e"), ',', WHITESPACE,
                I("f"), ',', WHITESPACE,
                I("g"), WHITESPACE,
                I("__VA_ARGS__"), WHITESPACE, // __VA_ARGS__ is not expanded in this case.
                I("b")
        );
        /* Missing arguments are fine. */
        testInput("var()\n", NL,
                I("a"), WHITESPACE,
                /* No expansion for 'x'. */ WHITESPACE,
                I("__VA_ARGS__"), WHITESPACE,
                I("b")
        );

        /* Variadic macros with anonymous args. */
        testInput("#define var2(x, ...) a x __VA_ARGS__ e\n", NL);
        testInput("var2(b, c, d)\n", NL,
                I("a"), WHITESPACE,
                I("b"), WHITESPACE,
                I("c"), ',', WHITESPACE,
                I("d"), WHITESPACE,
                I("e")
        );
        /* Missing arguments are fine. */
        testInput("var2(b)\n", NL,
                I("a"), WHITESPACE,
                I("b"), WHITESPACE,
                /* No expansion for '__VA_ARGS__'. */ WHITESPACE,
                I("e")
        );

        testInput("#define var3(...) a __VA_ARGS__ d\n", NL);
        testInput("var3(b, c)\n", NL,
                I("a"), WHITESPACE,
                I("b"), ',', WHITESPACE,
                I("c"), WHITESPACE,
                I("d")
        );
        testInput("var3()\n", NL,
                I("a"), WHITESPACE,
                /* No expansion for '__VA_ARGS__'. */ WHITESPACE,
                I("d")
        );

        testInput("#define _Widen(x) L ## x\n", NL);
        testInput("#define Widen(x) _Widen(x)\n", NL);
        testInput("#define LStr(x) _Widen(#x)\n", NL);
        testInput("LStr(x);\n", NL, I("L"), "x", ';');

        testInput("'foo'\n", NL, SQSTRING);
        testInput("#if 1 ? 2 : 0\nTEXT\n#endif\n", NL, NL, I("TEXT"), NL);
        testInput("#if 1 ? 0 : 2\nTEXT\n#endif\n", NL, NL, NL);
        testInput("#if 0 ? 0 : 2\nTEXT\n#endif\n", NL, NL, I("TEXT"), NL);
        testInput("#if 0 ? 2 : 0\nTEXT\n#endif\n", NL, NL, NL);

        writer.close();

        Token t;
        do {
            t = p.token();
            LOG.warn("Remaining token " + t);
        } while (t.getType() != TokenType.EOF); // Changed
    }

    @Test
    public void testPreprocessorUnterminated() throws Exception {
        testInput("#ifndef X\na\n#else\nb\n");   // Bug #16

        writer.close();

        Token t;
        do {
            t = p.token();
            LOG.warn("Remaining token " + t);
        } while (t.getType() != TokenType.EOF); // Changed
    }

    public static void assertType(TokenType expectedType, Token t) { // Changed signature
        // String typeExpect = TokenType.getTokenName(type); // Old way
        // String typeActual = TokenType.getTokenName(t.getType()); // Old way
        String typeExpect = expectedType.getName();
        String typeActual = t.getType().getName();
        assertEquals(expectedType,  t.getType(), "Expected " + typeExpect + " but got " + typeActual);
    }

    private void testInput(String in, Object... out)
            throws Exception {
        LOG.info("Input: " + in);
        writer.write(in);
        writer.flush();
        for (Object v : out) {
            Token t = p.token();
            LOG.info(String.valueOf(t));
            if (v instanceof String) {
                // Assuming STRING is statically imported from TokenType
                if (t.getType() != STRING)
                    fail("Expected STRING, but got " + t);
                assertEquals(v, t.getValue());
            } else if (v instanceof I) {
                // Assuming IDENTIFIER is statically imported
                if (t.getType() != IDENTIFIER)
                    fail("Expected IDENTIFIER " + v + ", but got " + t);
                assertEquals(((I) v).getText(), t.getText());
            } else if (v instanceof Character) {
                // This is the tricky part. Map common chars to hypothetical TokenType members.
                // This will fail if these enums don't exist or LexerSource isn't updated.
                char c = ((Character) v).charValue();
                TokenType expectedType = null;
                switch (c) {
                    case ';': expectedType = SEMICOLON; break; // Assuming SEMICOLON exists in TokenType
                    case '=': expectedType = ASSIGN; break;    // Assuming ASSIGN exists
                    case '(': expectedType = LPAREN; break;    // Assuming LPAREN exists
                    case ')': expectedType = RPAREN; break;    // Assuming RPAREN exists
                    case ',': expectedType = COMMA; break;     // Assuming COMMA exists
                    // Add more character mappings as needed by tests
                    default:
                        // For other characters, this might need to check against TokenType.CHARACTER
                        // and then t.getText() or t.getValue(). This is a simplification.
                        fail("Character literal '" + c + "' in test case needs mapping to TokenType or LexerSource update.");
                }
                if (expectedType != null) {
                    assertType(expectedType, t);
                }
            } else if (v instanceof TokenType) { // Changed from Integer to TokenType
                assertType((TokenType) v, t);
            } else {
                fail("Bad object " + v.getClass() + " in test arguments: " + v);
            }
        }
    }
}
