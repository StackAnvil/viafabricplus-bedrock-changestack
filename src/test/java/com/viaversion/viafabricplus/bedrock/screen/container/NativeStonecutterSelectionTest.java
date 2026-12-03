package com.viaversion.viafabricplus.bedrock.screen.container;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NativeStonecutterSelectionTest {

    @Test
    void newInputSelectsTheFirstRecipeLikeNative() {
        // Native 1.26.60.5 showed stone's first recipe result and sent StonecutterSetRecipe index 0 after the stone was placed.
        assertEquals(0, NativeStonecutterSelection.button(-1, 11));
    }

    @Test
    void chosenRecipeAndEmptyInputSendNothing() {
        assertEquals(-1, NativeStonecutterSelection.button(4, 11));
        assertEquals(-1, NativeStonecutterSelection.button(-1, 0));
    }

}
