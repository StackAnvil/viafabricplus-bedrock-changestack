/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2021-2026 the original authors
 *                         - Florian Reuth <git@florianreuth.de>
 *                         - RK_01/RaphiMC
 * Copyright (C) 2023-2026 ViaVersion and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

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
