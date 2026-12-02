package com.viaversion.viafabricplus.bedrock.screen.container;

import java.util.List;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NativeLoomPatternsTest {

    // Java's no_item_required tag order, which Java's loom offers once a banner and dye are present.
    private static final List<String> TAG = List.of("square_bottom_left", "triangles_top", "border", "triangle_top", "diagonal_up_left", "circle");

    @Test
    void emptyLoomListsEveryPatternByNameAndSelectsTheFirst() {
        // Native 1.26.60.5 shows the full sorted grid with the first cell selected before any input is placed.
        final List<String> shown = NativeLoomPatterns.shown(List.of(), TAG, false, Function.identity());
        assertEquals(List.of("border", "circle", "diagonal_up_left", "square_bottom_left", "triangle_top", "triangles_top"), shown);
        final String selected = NativeLoomPatterns.selected(shown, null);
        assertEquals("border", selected);
        assertEquals(-1, NativeLoomPatterns.button(List.of(), selected));
    }

    @Test
    void selectionReachesJavaThroughTheSamePatternOnceBothInputsArePresent() {
        final List<String> shown = NativeLoomPatterns.shown(TAG, TAG, false, Function.identity());
        assertEquals(2, NativeLoomPatterns.button(TAG, NativeLoomPatterns.selected(shown, null)));
        assertEquals(4, NativeLoomPatterns.button(TAG, shown.get(2)));
        // A pattern chosen before the inputs arrived stays selected.
        assertEquals("triangle_top", NativeLoomPatterns.selected(shown, "triangle_top"));
    }

    @Test
    void patternItemShowsOnlyThePatternsJavaOffersForIt() {
        final List<String> shown = NativeLoomPatterns.shown(List.of("creeper"), TAG, true, Function.identity());
        assertEquals(List.of("creeper"), shown);
        assertEquals("creeper", NativeLoomPatterns.selected(shown, "border"));
    }
}
