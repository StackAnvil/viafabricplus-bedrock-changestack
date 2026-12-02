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
import java.util.stream.Stream;

/**
 * The native loom's pattern grid. A native 1.26.60.5 loom lists every pattern that needs no pattern item, sorted by
 * name, whether or not its banner and dye slots hold anything, and selects the first one when the screen opens. A
 * pattern item adds its patterns to the sorted grid and selects them; choosing another pattern then returns the item
 * to the first empty slot, hotbar first. Java's loom offers no pattern until both inputs are present, and only the
 * item's patterns while it holds one, so a selection reaches Java only while Java offers the same pattern.
 */
final class NativeLoomPatterns {
    private NativeLoomPatterns() {
    }

    /** The patterns the grid shows: those Java offers and those that need no item, sorted by name. */
    static <T> List<T> shown(final List<T> offered, final Collection<T> withoutItem, final Function<T, String> name) {
        return Stream.concat(withoutItem.stream(), offered.stream()).distinct().sorted(Comparator.comparing(name)).toList();
    }

    /**
     * The grid's selection. A pattern item selects its first pattern unless one of its patterns is kept; otherwise the
     * kept pattern stays while the grid shows it, and the first pattern shown replaces it.
     */
    static <T> T selected(final List<T> shown, final List<T> offered, final boolean patternItem, final T kept) {
        if (patternItem && !offered.isEmpty() && !offered.contains(kept)) return offered.getFirst();
        if (kept != null && shown.contains(kept)) return kept;
        return shown.isEmpty() ? null : shown.getFirst();
    }

    /** Whether choosing the pattern first returns the pattern item, which offers only its own patterns. */
    static <T> boolean returnsItem(final List<T> offered, final boolean patternItem, final T pattern) {
        return patternItem && !offered.contains(pattern);
    }

    /** The Java menu button that selects the pattern, or -1 while Java does not offer it. */
    static <T> int button(final List<T> offered, final T pattern) {
        return pattern == null ? -1 : offered.indexOf(pattern);
    }

    /** The empty slot that takes a returned item: the hotbar first, then the main inventory, or -1. */
    static int returnSlot(final List<Boolean> hotbarEmpty, final List<Boolean> mainEmpty, final int hotbarStart, final int mainStart) {
        for (int index = 0; index < hotbarEmpty.size(); index++) if (hotbarEmpty.get(index)) return hotbarStart + index;
        for (int index = 0; index < mainEmpty.size(); index++) if (mainEmpty.get(index)) return mainStart + index;
        return -1;
    }
}
