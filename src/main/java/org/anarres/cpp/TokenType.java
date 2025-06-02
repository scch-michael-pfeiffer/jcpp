package org.anarres.cpp;

import javax.annotation.CheckForNull;
import javax.annotation.Nonnull;

public enum TokenType {
    AMPERSAND("AMPERSAND", "&"), // New
    AND_EQ("AND_EQ", "&="),
    ARROW("ARROW", "->"),
    ASSIGN("ASSIGN", "="), // New
    ASTERISK("ASTERISK", "*"), // New
    CARET("CARET", "^"), // New
    CHARACTER("CHARACTER"),
    CCOMMENT("CCOMMENT"),
    COLON("COLON", ":"), // New
    COMMA("COMMA", ","), // New
    CPPCOMMENT("CPPCOMMENT"),
    DEC("DEC", "--"),
    DIV_EQ("DIV_EQ", "/="),
    DOT("DOT", "."), // New
    ELLIPSIS("ELLIPSIS", "..."),
    EOF("EOF"),
    EQ("EQ", "=="),
    EXCLAMATION("EXCLAMATION", "!"), // New
    GE("GE", ">="),
    GT("GT", ">"), // New
    HASH("HASH", "#"),
    HEADER("HEADER"),
    IDENTIFIER("IDENTIFIER"),
    INC("INC", "++"),
    INVALID("INVALID"), // Moved for grouping with P_LINE
    LAND("LAND", "&&"),
    LAND_EQ("LAND_EQ", "&&="),
    LBRACE("LBRACE", "{"), // New
    LBRACKET("LBRACKET", "["), // New
    LE("LE", "<="),
    LITERAL("LITERAL"),
    LOR("LOR", "||"),
    LOR_EQ("LOR_EQ", "||="),
    LPAREN("LPAREN", "("), // New
    LSH("LSH", "<<"),
    LSH_EQ("LSH_EQ", "<<="),
    LT("LT", "<"), // New
    MINUS("MINUS", "-"), // New
    MOD_EQ("MOD_EQ", "%="),
    MULT_EQ("MULT_EQ", "*="),
    M_ARG("M_ARG"),
    M_PASTE("M_PASTE"),
    M_STRING("M_STRING"),
    NE("NE", "!="),
    NL("NL"),
    NUMBER("NUMBER"),
    OR_EQ("OR_EQ", "|="),
    PASTE("PASTE", "##"),
    PERCENT("PERCENT", "%"), // New
    PIPE("PIPE", "|"), // New
    PLUS("PLUS", "+"), // New
    PLUS_EQ("PLUS_EQ", "+="),
    P_LINE("P_LINE"),
    QUESTION("QUESTION", "?"), // New
    RANGE("RANGE", ".."),
    RBRACE("RBRACE", "}"), // New
    RBRACKET("RBRACKET", "]"), // New
    RPAREN("RPAREN", ")"), // New
    RSH("RSH", ">>"),
    RSH_EQ("RSH_EQ", ">>="),
    SEMICOLON("SEMICOLON", ";"), // New
    SLASH("SLASH", "/"), // New
    SQSTRING("SQSTRING"),
    STRING("STRING"),
    SUB_EQ("SUB_EQ", "-="),
    TILDE("TILDE", "~"), // New
    WHITESPACE("WHITESPACE"),
    XOR_EQ("XOR_EQ", "^=");

    private final String name;
    private final String text;

    TokenType(@Nonnull String name, @CheckForNull String text) {
        this.name = name;
        this.text = text;
    }

    TokenType(@Nonnull String name) {
        this(name, null);
    }

    @Nonnull
    public String getName() {
        return name;
    }

    @CheckForNull
    public String getText() {
        return text;
    }
}
