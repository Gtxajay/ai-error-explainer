package com.aiexplainer.backend;

import java.util.Locale;
import java.util.LinkedHashMap;

import java.util.Map;

import org.springframework.stereotype.Service;

@Service
public class ErrorExplanationService {

    private final Map<String, String> errors = new LinkedHashMap<>();

    public ErrorExplanationService() {

        errors.put("cannot find symbol",
                "Java cannot find a variable, method, or class. Check its spelling and declaration.");

        errors.put("incompatible types",
                "A value of an incompatible data type is being used. Check the expected and actual types.");

        errors.put("';' expected",
                "A semicolon is missing. Check the end of your Java statement.");

        errors.put("missing return statement",
                "A method expects a return value, but a return statement is missing.");

        errors.put("reached end of file while parsing",
                "Java reached the end of the file unexpectedly. Check for missing closing braces.");

        errors.put("might not have been initialized",
                "A local variable is being used before it was given a value. Assign a value first, for example: int total = 0;");

        errors.put("duplicate class",
                "Two classes with the same name exist in the same package. Rename one of them or delete the duplicate.");

        errors.put("illegal start of expression",
                "Java found code where it did not expect it. Check for a missing closing brace } or parenthesis before this line, or a statement placed outside a method.");

        errors.put("')' expected",
                "A closing parenthesis is missing. Check that every opening ( has a matching ).");

        errors.put("')' or ',' expected",
                "A closing parenthesis or a comma is missing. Check that every opening ( has a matching ), and that arguments are separated by commas.");

        errors.put("cannot be applied to given types",
                "A method or constructor was called with the wrong number or type of arguments. Compare your call with the method's declaration.");

        errors.put("cannot be referenced from a static context",
                "A non-static variable or method is being used inside a static method such as main. Create an object of the class and use it, or make the member static.");

        errors.put("unreported exception",
                "The code can throw a checked exception that is not handled. Wrap it in try-catch or add 'throws' to the method.");

        errors.put("class, interface, enum, or record expected",
                "Java found code outside of any class. This is often caused by an extra closing brace } or a method placed outside the class.");

        errors.put("class, interface, or enum expected",
                "Java found code outside of any class. This is often caused by an extra closing brace } or a method placed outside the class.");

        errors.put("bad operand types for binary operator",
                "An operator such as +, -, * or == is being used with types it does not support, for example comparing a String with an int. Check the type on each side.");

        errors.put("array required, but",
                "You used [] on something that is not an array, such as a String or an int. For a String, use charAt() instead.");
    }

    public ErrorExplanationResponse explain(String language, String errorMessage) {

        String explanation = findExplanation(language, errorMessage);

        return new ErrorExplanationResponse(language, explanation);
    }
// another class 
    private String findExplanation(String language, String errorMessage) {

        if (!language.trim().equalsIgnoreCase("Java")) {
            return "Sorry, this language is not supported yet.";
        }

        String error = errorMessage.trim().toLowerCase(Locale.ROOT);

      String bestExplanation = null;
int bestLength = 0;

for (Map.Entry<String, String> entry : errors.entrySet()) {

    String pattern = entry.getKey();

    if (error.contains(pattern)) {

        if (pattern.length() > bestLength) {
            bestLength = pattern.length();
            bestExplanation = entry.getValue();
        }
    }
}

if (bestExplanation != null) {
    return bestExplanation;
}

return "Sorry, this error is not supported yet.";
    }
}