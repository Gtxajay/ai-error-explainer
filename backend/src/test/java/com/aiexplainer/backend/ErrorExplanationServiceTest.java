
package com.aiexplainer.backend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ErrorExplanationServiceTest {

    @Mock
    private AIExplanationService ai;

    private ErrorExplanationService service;

    @BeforeEach
    void setUp() {
        service = new ErrorExplanationService(
                List.of(new JavaRules(), new PythonRules(), new CppRules()),
                ai
        );
    }

    static Stream<Arguments> knownErrors() {
        return Stream.of(
                // Java — 17 patterns
                Arguments.of("Java", "cannot find symbol"),
                Arguments.of("Java", "reached end of file while parsing"),
                Arguments.of("Java", "variable x might not have been initialized"),
                Arguments.of("Java", "duplicate class: Student"),
                Arguments.of("Java", "illegal start of expression"),
                Arguments.of("Java", "')' expected"),
                Arguments.of("Java", "')' or ',' expected"),
                Arguments.of("Java", "method add cannot be applied to given types"),
                Arguments.of("Java", "non-static variable age cannot be referenced from a static context"),
                Arguments.of("Java", "unreported exception IOException; must be caught or declared"),
                Arguments.of("Java", "class, interface, enum, or record expected"),
                Arguments.of("Java", "class, interface, or enum expected"),
                Arguments.of("Java", "bad operand types for binary operator '+'"),
                Arguments.of("Java", "array required, but int found"),
                Arguments.of("Java", "incompatible types: String cannot be converted to int"),
                Arguments.of("Java", "';' expected"),
                Arguments.of("Java", "missing return statement"),

                // Python — 11 patterns
                Arguments.of("Python", "IndentationError: unexpected indent"),
                Arguments.of("Python", "SyntaxError: expected ':'"),
                Arguments.of("Python", "SyntaxError: invalid syntax"),
                Arguments.of("Python", "NameError: name 'x' is not defined"),
                Arguments.of("Python", "TypeError: unsupported operand type"),
                Arguments.of("Python", "IndexError: list index out of range"),
                Arguments.of("Python", "KeyError: 'username'"),
                Arguments.of("Python", "ZeroDivisionError: division by zero"),
                Arguments.of("Python", "ModuleNotFoundError: No module named 'requests'"),
                Arguments.of("Python", "AttributeError: object has no attribute 'append'"),
                Arguments.of("Python", "ValueError: invalid literal"),

                // C++ — 7 patterns
                Arguments.of("C++", "error: 'cout' was not declared in this scope"),
                Arguments.of("C++", "undefined reference to main"),
                Arguments.of("C++", "expected ';' before return"),
                Arguments.of("C++", "no matching function for call to add()"),
                Arguments.of("C++", "fatal error: missing.h: No such file or directory"),
                Arguments.of("C++", "'Student' does not name a type"),
                Arguments.of("C++", "Segmentation fault (core dumped)")
        );
    }

    @ParameterizedTest(name = "{0}: {1}")
    @MethodSource("knownErrors")
    void shouldUseRulesForKnownErrors(String language, String error) {
        ErrorExplanationResponse r =
                service.explain(language, error, "");

        assertTrue(r.getExplanation() != null && !r.getExplanation().isBlank());
        assertTrue(r.getCause() != null && !r.getCause().isBlank());
        assertTrue(r.getSolution() != null && !r.getSolution().isBlank());
        assertTrue(r.getExample() != null && !r.getExample().isBlank());

        verifyNoInteractions(ai);
    }

    @Test
    void shouldReturnCanonicalLanguage() {
        ErrorExplanationResponse r =
                service.explain(" python ", "NameError: name 'x' is not defined", "");

        assertEquals("Python", r.getLanguage());
    }

    @Test
    void shouldCallAiWithLanguageForUnknownError() {
        ExplanationDetails aiResult =
                new ExplanationDetails("AI answer", "c", "s", "e");

        when(ai.explain("Python", "weird error 42", ""))
                .thenReturn(aiResult);

        ErrorExplanationResponse r =
                service.explain("python", "  weird error 42  ", "");

        assertEquals("AI answer", r.getExplanation());

        verify(ai).explain("Python", "weird error 42", "");
    }

    @Test
    void shouldPassSourceCodeToAiForUnknownError() {
        String sourceCode = """
                public class Main {
                    public static void main(String[] args) {
                        System.out.println(total);
                    }
                }
                """.trim();

        ExplanationDetails aiResult =
                new ExplanationDetails("AI answer", "c", "s", "e");

        when(ai.explain("Java", "unknown compiler error", sourceCode))
                .thenReturn(aiResult);

        ErrorExplanationResponse r = service.explain(
                "Java",
                "unknown compiler error",
                sourceCode
        );

        assertEquals("AI answer", r.getExplanation());

        verify(ai).explain("Java", "unknown compiler error", sourceCode);
    }

    @ParameterizedTest
    @ValueSource(strings = { "Java", "Python", "C++" })
    void shouldPassSourceCodeOnlyToAi(String language) {
        String sourceCode = "print(x)";
        ExplanationDetails aiResult =
                new ExplanationDetails("Source-only answer", "c", "s", "e");

        when(ai.explain(language, "", sourceCode))
                .thenReturn(aiResult);

        ErrorExplanationResponse r = service.explain(language, "", sourceCode);

        assertEquals(language, r.getLanguage());
        assertEquals("Source-only answer", r.getExplanation());
        verify(ai).explain(language, "", sourceCode);
    }

    @Test
    void shouldRejectUnsupportedLanguage() {
        ErrorExplanationResponse r =
                service.explain("Rust", "borrow error", "");

        assertTrue(r.getExplanation().startsWith("Sorry"));
        verifyNoInteractions(ai);
    }

    @Test
    void shouldEchoLanguage() {
        assertEquals(
                "Java",
                service.explain("Java", "cannot find symbol", "").getLanguage()
        );
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = { " ", "\t" })
    void shouldHandleBlankError(String error) {
        ErrorExplanationResponse r =
                service.explain("Java", error, "");

        assertEquals("Enter an error message or paste your source code first.", r.getExplanation());
        verifyNoInteractions(ai);
    }
}
