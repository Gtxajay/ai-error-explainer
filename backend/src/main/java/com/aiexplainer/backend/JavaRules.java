package com.aiexplainer.backend;

import org.springframework.stereotype.Component;

@Component
public class JavaRules extends LanguageRules {

        public JavaRules() {
                rule("cannot find symbol",
                                "Java cannot find a variable, method, or class. Check its spelling and declaration.",
                                "A misspelled name, or it was never declared or imported.",
                                "Check the spelling and declare or import it before use.",
                                "int count = 0;\nSystem.out.println(count);");

                rule("reached end of file while parsing",
                                "Java reached the end of the file unexpectedly. Check for missing closing braces.",
                                "An opening brace { does not have a matching closing brace }.",
                                "Check your class, method, and block braces. Add the missing closing brace.",
                                "public class Main {\n    public static void main(String[] args) {\n        System.out.println(\"Hello\");\n    }\n}");

                rule("might not have been initialized",
                                "A local variable is being used before it was given a value.",
                                "Java requires local variables to be initialized before they are read.",
                                "Assign an initial value before using the variable.",
                                "int total = 0;\nSystem.out.println(total);");

                rule("duplicate class",
                                "Two classes with the same name have been declared in the same package.",
                                "The compiler found another class with an identical name.",
                                "Rename one class or remove the duplicate declaration.",
                                "class Student {\n}\n\nclass Teacher {\n}");

                rule("illegal start of expression",
                                "Java found code where it did not expect it.",
                                "A statement may be outside a method, or a brace or parenthesis may be misplaced.",
                                "Check the surrounding braces and parentheses. Make sure statements are inside the correct method or block.",
                                "public class Main {\n    public static void main(String[] args) {\n        int total = 10;\n    }\n}");

                rule("')' expected",
                                "A closing parenthesis is missing.",
                                "An opening parenthesis does not have a matching closing parenthesis.",
                                "Add the missing closing parenthesis and check the surrounding expression.",
                                "System.out.println(100);");

                rule("')' or ',' expected",
                                "A closing parenthesis or a comma is missing.",
                                "A method call or expression has incorrectly formatted arguments.",
                                "Close the parenthesis and separate multiple arguments with commas.",
                                "System.out.println(Math.max(10, 20));");

                rule("cannot be applied to given types",
                                "A method or constructor was called with arguments that do not match its definition.",
                                "The number, order, or data types of the supplied arguments are incorrect.",
                                "Compare the method declaration with the arguments in the method call.",
                                "public class Main {\n    static void greet(String name) {\n        System.out.println(name);\n    }\n\n    public static void main(String[] args) {\n        greet(\"Ajay\");\n    }\n}");

                rule("cannot be referenced from a static context",
                                "A non-static member is being accessed from a static context.",
                                "Static methods belong to the class, while non-static members belong to objects.",
                                "Create an object and access the non-static member through it.",
                                "class Student {\n    int age = 20;\n}\n\nStudent student = new Student();\nSystem.out.println(student.age);");

                rule("unreported exception",
                                "The code can throw a checked exception that has not been handled.",
                                "Java requires checked exceptions to be caught or declared with throws.",
                                "Use try-catch or declare the exception using throws.",
                                "try {\n    Thread.sleep(1000);\n} catch (InterruptedException e) {\n    System.out.println(\"Interrupted\");\n}");

                rule("class, interface, enum, or record expected",
                                "Java found code outside the expected class or type declaration.",
                                "An extra closing brace or a method placed outside the class may cause this error.",
                                "Check the class braces and move the method or statement inside the correct class.",
                                "public class Main {\n    public static void main(String[] args) {\n        System.out.println(\"Hello\");\n    }\n}");

                rule("class, interface, or enum expected",
                                "Java found code outside a valid class or type declaration.",
                                "An extra closing brace or code placed outside the class may cause this error.",
                                "Check your class structure and remove unnecessary closing braces.",
                                "public class Main {\n    public static void main(String[] args) {\n        System.out.println(\"Hello\");\n    }\n}");

                rule("bad operand types for binary operator",
                                "An operator is being used with data types that it does not support.",
                                "The operands on either side of an operator have incompatible types.",
                                "Check the data types and use an appropriate operator or convert the values.",
                                "int total = 10 + 20;\nSystem.out.println(total);");

                rule("array required, but",
                                "Array indexing is being used on a value that is not an array.",
                                "The variable may be a String, integer, or another non-array type.",
                                "Use an actual array for indexing, or use the appropriate method for the variable type.",
                                "int[] numbers = {10, 20, 30};\nSystem.out.println(numbers[0]);");

                rule("incompatible types",
                                "A value of an incompatible data type is being used. Check the expected and actual types.",
                                "You may be assigning a String to an int, or passing an argument with the wrong type.",
                                "Check the variable's declared type and convert the value if necessary.",
                                "int age = Integer.parseInt(\"20\");");

                rule("';' expected",
                                "A semicolon is missing. Check the end of your Java statement.",
                                "Java statements generally need to end with a semicolon.",
                                "Add a semicolon at the end of the statement.",
                                "int total = 100;");

                rule("missing return statement",
                                "A method expects a return value, but a return statement is missing.",
                                "A method has a non-void return type, but at least one execution path does not return a value.",
                                "Add a return statement for every possible execution path.",
                                "public int getTotal() {\n    return 100;\n}");
        }

        @Override
        public boolean supports(String language) {
                return language.equals("java");
        }

        @Override
        public String displayName() {
                return "Java";
        }
}