package com.aiexplainer.backend;

import org.springframework.stereotype.Component;

@Component
public class PythonRules extends LanguageRules {

    public PythonRules() {
        rule("indentationerror",
                "Python found wrong or inconsistent indentation.",
                "Tabs and spaces are mixed, or a block is not indented correctly.",
                "Use 4 spaces consistently and never mix tabs with spaces.",
                "if x > 0:\n    print(x)");

        rule("expected ':'",
                "A colon is missing at the end of a line such as if, for, while, def, or class.",
                "Python blocks must start with a colon.",
                "Add : at the end of the line.",
                "if x > 0:\n    print(x)");

        rule("syntaxerror: invalid syntax",
                "Python cannot understand this line.",
                "A missing bracket, quote, or operator on this line or the one above.",
                "Check the brackets and quotes on this line and the previous one.",
                "print(\"hello\")");

        rule("nameerror",
                "You used a name that does not exist yet.",
                "A misspelled variable, or it was used before it was defined.",
                "Define the variable first and check the spelling.",
                "total = 0\nprint(total)");

        rule("typeerror",
                "An operation was used on the wrong type.",
                "For example, adding a string to an int.",
                "Convert the value with int() or str().",
                "print(\"Age: \" + str(25))");

        rule("indexerror",
                "You asked for a list position that does not exist.",
                "The index is larger than len(list) - 1.",
                "Check the length before indexing.",
                "if i < len(items):\n    print(items[i])");

        rule("keyerror",
                "That key is not in the dictionary.",
                "The key is misspelled or was never added.",
                "Check the key, or use dict.get(key).",
                "value = data.get(\"name\")");

        rule("zerodivisionerror",
                "You divided by zero.",
                "The divisor is 0.",
                "Check the divisor before dividing.",
                "if b != 0:\n    print(a / b)");

        rule("modulenotfounderror",
                "Python cannot find that module.",
                "It is not installed, or the import name is misspelled.",
                "Install it with pip and check the import line.",
                "pip install requests");

        rule("attributeerror",
                "That object does not have that attribute or method.",
                "A misspelled name, or the object is a different type than expected.",
                "Check the spelling and the object's type.",
                "print(type(my_object))");

        rule("valueerror",
                "The value has the right type but unacceptable content.",
                "For example, int(\"abc\") cannot be converted.",
                "Validate the input before converting it.",
                "if text.isdigit():\n    n = int(text)");
    }

    @Override
    public boolean supports(String language) {
        return language.equals("python") || language.equals("py");
    }

    @Override
    public String displayName() {
        return "Python";
    }
}