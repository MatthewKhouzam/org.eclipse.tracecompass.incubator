/*******************************************************************************
 * Copyright (c) 2026 Ericsson
 *
 * All rights reserved. This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0 which
 * accompanies this distribution, and is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/

package org.eclipse.tracecompass.incubator.internal.ftrace.core.event;

import java.util.HashMap;
import java.util.Map;

import org.eclipse.jdt.annotation.NonNullByDefault;

/**
 * Simple AST parser for ftrace function arguments
 */
@NonNullByDefault
public class FtraceArgumentParser {

    private final String input;
    private int pos;

    /**
     * Constructor
     *
     * @param input
     *            string to read
     */
    public FtraceArgumentParser(String input) {
        this.input = input.trim();
        this.pos = 0;
    }

    /**
     * Parse arguments with knowledge of '(' ')'
     *
     * @return a map of fields
     */
    public Map<String, Object> parseArguments() {
        Map<String, Object> fields = new HashMap<>();

        // Check if this looks like function syntax
        int parenIndex = input.indexOf('(');
        if (parenIndex == -1) {
            // No parentheses, return empty map to trigger fallback
            return fields;
        }

        // Skip to opening parenthesis
        pos = parenIndex + 1;
        boolean foundClosingParen = false;

        while (pos < input.length() && peek() != ')') {
            skipWhitespace();
            if (pos >= input.length() || peek() == ')') {
                break;
            }

            String key = parseKey();
            if (key.isEmpty()) {
                break;
            }

            skipWhitespace();
            if (pos < input.length() && peek() == ':') {
                pos++; // Skip ':'
                skipWhitespace();
                Object value = parseValue();
                fields.put(key, value);
            }

            skipWhitespace();
            if (pos < input.length() && peek() == ',') {
                pos++; // Skip ','
            }
        }

        // Check if we found the closing parenthesis
        if (pos < input.length() && peek() == ')') {
            foundClosingParen = true;
        }

        // If we didn't find a closing parenthesis or no fields parsed, return empty to trigger fallback
        if (!foundClosingParen || fields.isEmpty()) {
            return new HashMap<>();
        }

        return fields;
    }

    private String parseKey() {
        StringBuilder key = new StringBuilder();
        while (pos < input.length()) {
            char c = peek();
            if (Character.isLetterOrDigit(c) || c == '_') {
                key.append(c);
                pos++;
            } else {
                break;
            }
        }
        return key.toString();
    }

    private Object parseValue() {
        StringBuilder value = new StringBuilder();
        while (pos < input.length()) {
            char c = peek();
            if (c == ',' || c == ')') {
                break;
            }
            value.append(c);
            pos++;
        }

        String val = value.toString().trim();
        if (val.isEmpty()) {
            return ""; //$NON-NLS-1$
        }

        // Try to parse as number
        try {
            if (val.startsWith("0x") || val.startsWith("0X")) { //$NON-NLS-1$ //$NON-NLS-2$
                return Long.parseUnsignedLong(val.substring(2), 16);
            } else if (val.matches("\\d+")) { //$NON-NLS-1$
                return Long.parseUnsignedLong(val);
            }
        } catch (NumberFormatException e) {
            // Fall through to string
        }

        return val;
    }

    private void skipWhitespace() {
        while (pos < input.length() && Character.isWhitespace(peek())) {
            pos++;
        }
    }

    private char peek() {
        return pos < input.length() ? input.charAt(pos) : '\0';
    }
}
