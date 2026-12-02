/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.container;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;

/**
 * The native loom's pattern grid. A native 1.26.60.5 loom lists every pattern that needs no pattern item, sorted by
 * name, whether or not its banner and dye slots hold anything, and selects the first one when the screen opens. Java's
 * loom offers no pattern until both inputs are present, so the grid is the native list and a click reaches Java only
 * while Java offers the same pattern.
 */
final class NativeLoomPatterns {
    private NativeLoomPatterns() {
    }

    /** The patterns the grid shows. A pattern item narrows the grid to the patterns Java offers for it. */
    static <T> List<T> shown(final List<T> offered, final Collection<T> withoutItem, final boolean patternItem,
                             final Function<T, String> name) {
        if (patternItem) return List.copyOf(offered);
        return withoutItem.stream().sorted(Comparator.comparing(name)).toList();
    }

    /** The grid's selection: the kept pattern while the grid shows it, otherwise the first pattern shown. */
    static <T> T selected(final List<T> shown, final T kept) {
        if (kept != null && shown.contains(kept)) return kept;
        return shown.isEmpty() ? null : shown.getFirst();
    }

    /** The Java menu button that selects the pattern, or -1 while Java does not offer it. */
    static <T> int button(final List<T> offered, final T pattern) {
        return pattern == null ? -1 : offered.indexOf(pattern);
    }
}
