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

package com.viaversion.viafabricplus.bedrock.screen.ui;

import java.util.Set;
import net.raphimc.viabedrock.protocol.data.enums.bedrock.ActorFlags;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

final class NativeUiRidingBarTest {
    @Test
    void chargeUsesTheAuthoredWidthAndIdleBarsYieldToTheLocator() {
        final var horse = Set.of(ActorFlags.CAN_POWER_JUMP);
        assertNull(NativeUiRidingBar.layout(false, horse, false, 1F, true, false, 182));
        assertNull(NativeUiRidingBar.layout(false, horse, true, 0F, false, false, 182));
        assertNull(NativeUiRidingBar.layout(false, horse, true, 0F, true, true, 182));
        assertEquals(0, NativeUiRidingBar.layout(false, horse, true, 0F, true, false, 182).filled());
        assertEquals(45, NativeUiRidingBar.layout(false, horse, true, .25F, false, true, 182).filled());
        assertEquals(81, NativeUiRidingBar.layout(false, horse, true, 1.5F, false, true, 81).filled());
    }

    @Test
    void dashCooldownReplacesEvenAnActiveChargeAndDoesNotRequireJumpStrength() {
        final var cooling = Set.of(ActorFlags.CAN_DASH, ActorFlags.HAS_DASH_COOLDOWN);
        assertNull(NativeUiRidingBar.layout(false, cooling, true, .5F, false, false, 182));
        assertNull(NativeUiRidingBar.layout(true, Set.of(ActorFlags.HAS_DASH_COOLDOWN), true, .5F, false, false, 182));
        assertEquals(new NativeUiRidingBar.Bar(0, true), NativeUiRidingBar.layout(true, cooling, false, .5F, false, true, 182));
        final var ready = Set.of(ActorFlags.CAN_DASH);
        assertNull(NativeUiRidingBar.layout(true, ready, false, 0F, false, true, 182));
        assertEquals(new NativeUiRidingBar.Bar(91, false), NativeUiRidingBar.layout(true, ready, false, .5F, false, true, 182));
    }
}
