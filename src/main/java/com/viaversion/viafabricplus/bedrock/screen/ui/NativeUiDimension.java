/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.ui;

import com.google.gson.JsonElement;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/** Authored dimension coefficients, resolved against the current layout after animation sampling. */
record NativeUiDimension(List<Term> terms) {
    private static final Pattern EXPRESSION = Pattern.compile("([+-]?(?:\\d+(?:\\.\\d*)?|\\.\\d+))(%sm|%cm|%c|%x|%y|%|px)?");

    private static final int MAX_PARSED = 4096;
    private static final Map<String, NativeUiDimension> PARSED = new ConcurrentHashMap<>();

    NativeUiDimension { terms = List.copyOf(terms); }

    static NativeUiDimension parse(final JsonElement value) {
        if (!value.isJsonPrimitive()) throw new IllegalArgumentException("Unsupported native UI dimension");
        if (value.getAsJsonPrimitive().isNumber()) return new NativeUiDimension(List.of(new Term(Unit.PIXELS, finite(value.getAsFloat()))));
        // Layout reads the same authored strings on every pass. A parsed dimension is immutable, so it is shared;
        // invalid expressions are not cached and fail again on each read.
        final String text = value.getAsString();
        final NativeUiDimension cached = PARSED.get(text);
        if (cached != null) return cached;
        final NativeUiDimension parsed = parse(text);
        if (PARSED.size() >= MAX_PARSED) PARSED.clear();
        PARSED.put(text, parsed);
        return parsed;
    }

    private static NativeUiDimension parse(final String text) {
        final String expression = text.replace(" ", "");
        if (expression.equals("default")) return new NativeUiDimension(List.of(new Term(Unit.DEFAULT, 1)));
        if (expression.equals("fill")) return new NativeUiDimension(List.of(new Term(Unit.FILL, 1)));
        final var matcher = EXPRESSION.matcher(expression);
        final var terms = new ArrayList<Term>();
        int end = 0;
        while (matcher.find()) {
            if (matcher.start() != end || end != 0 && expression.charAt(end) != '+' && expression.charAt(end) != '-')
                throw new IllegalArgumentException("Unsupported native UI dimension expression");
            final String unit = matcher.group(2);
            terms.add(new Term(switch (unit == null ? "px" : unit) {
                case "%" -> Unit.PARENT;
                case "%c" -> Unit.CHILDREN;
                case "%cm" -> Unit.MAX_CHILD;
                case "%x" -> Unit.WIDTH;
                case "%y" -> Unit.HEIGHT;
                case "%sm" -> Unit.SIBLING;
                default -> Unit.PIXELS;
            }, finite(Float.parseFloat(matcher.group(1)))));
            end = matcher.end();
        }
        if (end == 0 || end != expression.length()) throw new IllegalArgumentException("Unsupported native UI dimension expression");
        return new NativeUiDimension(List.copyOf(terms));
    }

    boolean uses(final Unit unit) { return this.terms.stream().anyMatch(term -> term.unit == unit); }

    /** Native builds no dependency term for a zero coefficient, so a bound made only of zeros is absent. */
    boolean hasTerms() { return this.terms.stream().anyMatch(term -> term.amount != 0); }

    /** The unit of the first term that native keeps, or null when every coefficient is zero. */
    Unit leadingUnit() {
        return this.terms.stream().filter(term -> term.amount != 0).map(Term::unit).findFirst().orElse(null);
    }

    /**
     * Sums the terms, skipping zero coefficients as native does. An unsolved (NaN) input yields NaN only when a
     * term depends on it, and an overflow stays infinite so the layout can apply its native range.
     */
    float resolve(final float parent, final float content, final float maximum, final float width,
                  final float height, final float sibling, final float fallback) {
        float result = 0;
        for (final var term : this.terms) if (term.amount != 0) result += term.amount * switch (term.unit) {
            case PIXELS -> 1;
            case PARENT -> parent / 100;
            case CHILDREN -> content / 100;
            case MAX_CHILD -> maximum / 100;
            case WIDTH -> width / 100;
            case HEIGHT -> height / 100;
            case SIBLING -> sibling / 100;
            case DEFAULT -> fallback;
            case FILL -> Math.max(0, parent);
        };
        return result;
    }

    NativeUiDimension interpolate(final NativeUiDimension to, final float factor) {
        final var fromTerms = coefficients(this);
        final var toTerms = coefficients(to);
        final var result = new ArrayList<Term>();
        // Native constructors merge the endpoint bases, inserting zero coefficients for missing units.
        for (final var unit : Unit.values()) if (fromTerms.containsKey(unit) || toTerms.containsKey(unit)) {
            final float from = fromTerms.getOrDefault(unit, 0F);
            final float end = toTerms.getOrDefault(unit, 0F);
            result.add(new Term(unit, finite(from + (end - from) * factor)));
        }
        return new NativeUiDimension(List.copyOf(result));
    }

    private static EnumMap<Unit, Float> coefficients(final NativeUiDimension dimension) {
        final var result = new EnumMap<Unit, Float>(Unit.class);
        for (final var term : dimension.terms) result.merge(term.unit, term.amount, Float::sum);
        return result;
    }

    private static float finite(final float value) {
        if (!Float.isFinite(value)) throw new IllegalArgumentException("Non-finite native UI dimension");
        return value;
    }

    enum Unit { PIXELS, PARENT, CHILDREN, MAX_CHILD, WIDTH, HEIGHT, SIBLING, DEFAULT, FILL }
    record Term(Unit unit, float amount) {}
}
