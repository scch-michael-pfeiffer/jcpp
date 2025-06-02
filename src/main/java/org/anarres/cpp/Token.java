/*
 * Anarres C Preprocessor
 * Copyright (c) 2007-2015, Shevek
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express
 * or implied.  See the License for the specific language governing
 * permissions and limitations under the License.
 */
package org.anarres.cpp;

import javax.annotation.Nonnull;
import org.anarres.cpp.TokenType; // Added import

/**
 * A Preprocessor token.
 *
 * @see Preprocessor
 */
public final class Token {

    private final TokenType type; // Changed from int
    private int line;
    private int column;
    private final Object value;
    private final String text;

    public Token(TokenType type, int line, int column,
            String text, Object value) {
        this.type = type;
        this.line = line;
        this.column = column;
        this.text = text;
        this.value = value;
    }

    public Token(TokenType type, int line, int column, String text) {
        this(type, line, column, text, null);
    }

    /* pp */ Token(TokenType type, String text, Object value) {
        this(type, -1, -1, text, value);
    }

    /* pp */ Token(TokenType type, String text) {
        this(type, text, null);
    }

    /* pp */ Token(TokenType type) {
        // Changed from: this(type, TokenType.getTokenText(type));
        // The old TokenType.getTokenText(int) could return single chars for int types 0-255
        // The new enum type.getText() will return specified text or null.
        // This constructor is mostly used for tokens that have a direct text representation in the enum.
        this(type, type.getText());
    }

    /**
     * Returns the semantic type of this token.
     *
     * @return the semantic type of this token.
     * @see #getTokenName(TokenType)
     */
    public TokenType getType() { // Changed from int
        return type;
    }

    /* pp */ void setLocation(int line, int column) {
        this.line = line;
        this.column = column;
    }

    /**
     * Returns the line at which this token started.
     *
     * Lines are numbered from 1.
     *
     * @return the line at which this token started.
     * @see LexerSource#getLine()
     */
    // Not @Nonnegative - might not have been assigned?
    public int getLine() {
        return line;
    }

    /**
     * Returns the column at which this token started.
     *
     * Columns are numbered from 0.
     *
     * @return the column at which this token started.
     * @see LexerSource#getColumn()
     */
    // Not @Nonnegative - might not have been assigned?
    public int getColumn() {
        return column;
    }

    /**
     * Returns the original or generated text of this token.
     *
     * This is distinct from the semantic value of the token.
     *
     * @return the original or generated text of this token.
     * @see #getValue()
     */
    // Not @Nonnull - might not have been assigned?
    public String getText() {
        return text;
    }

    /**
     * Returns the semantic value of this token.
     *
     * For strings, this is the parsed String.
     * For integers, this is an Integer object.
     * For other token types, as appropriate.
     *
     * @return the semantic value of this token, or null.
     * @see #getText()
     */
    // @CheckForNull    // Not useful to annotate, as we have usually checked the type before calling this.
    public Object getValue() {
        return value;
    }

    /**
     * Returns a description of this token, for debugging purposes.
     */
    @Override
    public String toString() {
        StringBuilder buf = new StringBuilder();

        // getTokenName now takes TokenType
        buf.append('[').append(getTokenName(type));
        if (line != -1) {
            buf.append('@').append(line);
            if (column != -1)
                buf.append(',').append(column);
        }
        buf.append("]:");
        if (text != null) {
            buf.append('"').append(text).append('"');
        // The old check 'else if (type > 3 && type < 256)' is no longer valid with enum.
        // We rely on type.getText() for character representation if it was set,
        // or the enum's name if not. The TokenType enum currently doesn't have
        // single char unnamed constants. This part might need further review
        // if generic char tokens need special string representation here beyond their name.
        } else if (type.getText() != null) { // Check if enum constant has specific text
             buf.append('"').append(type.getText()).append('"');
        } else {
            buf.append('<').append(type.getName()).append('>');
        }
        if (value != null)
            buf.append('=').append(value);
        return buf.toString();
    }

    /**
     * Returns the descriptive name of the given token type.
     *
     * This is mostly used for stringification and debugging.
     *
     * @param type The type constant from this class to name.
     * @return the descriptive name of the given token type.
     * @see Token#getType()
     */
    @Nonnull
    public static String getTokenName(TokenType type) { // Changed from int type
        return type.getName(); // Changed from TokenType.getTokenName(type)
    }

    // All public static final int constants (AND_EQ to INVALID) are removed.

    /** The position-less space token. */
    /* pp */ static final Token space = new Token(TokenType.WHITESPACE, -1, -1, " "); // Changed to TokenType.WHITESPACE
}
