package com.aiexplainer.backend;

import org.springframework.stereotype.Component;

@Component
public class CppRules extends LanguageRules {

    public CppRules() {
        rule("was not declared in this scope",
                "You used a name the compiler has not seen.",
                "A missing declaration, #include, or std:: prefix.",
                "Declare it first, or add the include.",
                "#include <iostream>\nstd::cout << 1;");

        rule("undefined reference to",
                "The linker found a declaration but no definition.",
                "A function is declared but never implemented, or its file is not compiled.",
                "Implement it and compile all .cpp files together.",
                "g++ main.cpp util.cpp -o app");

        rule("expected ';' before",
                "A semicolon is missing.",
                "The previous statement does not end with ;",
                "Add ; to the previous line.",
                "int a = 5;");

        rule("no matching function for call to",
                "No function accepts the arguments you passed.",
                "Wrong number or type of arguments.",
                "Compare your call with the function's parameters.",
                "void add(int a, int b);\nadd(1, 2);");

        rule("no such file or directory",
                "An #include file was not found.",
                "A wrong file name or path.",
                "Check the file name and include directories.",
                "#include <vector>");

        rule("does not name a type",
                "The compiler does not recognize that type name.",
                "A missing #include, or a wrong namespace.",
                "Add the include and use std:: if needed.",
                "#include <string>\nstd::string s;");

        rule("segmentation fault",
                "The program accessed invalid memory.",
                "A null pointer, an out-of-range index, or use of freed memory.",
                "Check pointers and array bounds.",
                "if (p != nullptr) { *p = 1; }");
    }

    @Override
    public boolean supports(String language) {
        return language.equals("c++") || language.equals("cpp");
    }

    @Override
    public String displayName() {
        return "C++";
    }
}