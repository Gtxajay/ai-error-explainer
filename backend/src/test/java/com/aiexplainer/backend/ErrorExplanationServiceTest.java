package com.aiexplainer.backend;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ErrorExplanationServiceTest {

        private final ErrorExplanationService service = new ErrorExplanationService();

        @ParameterizedTest
        @CsvSource({
                        "'cannot find symbol', 'Java cannot find a variable, method, or class. Check its spelling and declaration.'",
                        "'incompatible types', 'A value of an incompatible data type is being used. Check the expected and actual types.'",
                        "'missing return statement', 'A method expects a return value, but a return statement is missing.'"
        })
        void shouldExplainErrors(String error, String expected) {

                ErrorExplanationResponse response = service.explain("Java", error);

                assertEquals(expected, response.getExplanation());
        }

        @Test
        void shouldPreferMoreSpecificErrorPattern() {

                ErrorExplanationResponse response = service.explain("Java", "')' expected");

                assertEquals(
                                "A closing parenthesis is missing. Check that every opening ( has a matching ).",
                                response.getExplanation());
        }
@Test
void shouldHandleExtraSpacesAndUppercase() {

    ErrorExplanationResponse response =
            service.explain("Java", "   CANNOT FIND SYMBOL   ");

    assertEquals(
            "Java cannot find a variable, method, or class. Check its spelling and declaration.",
            response.getExplanation()
    );
}






}