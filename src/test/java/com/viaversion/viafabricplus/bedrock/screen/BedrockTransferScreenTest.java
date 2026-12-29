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

package com.viaversion.viafabricplus.bedrock.screen;

import net.raphimc.viabedrock.protocol.storage.TransferScreenOptions;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

final class BedrockTransferScreenTest {
    @Test
    void delaysCancelOnlyForTheMatchingDestinationAndReleasesTheScopeOnFailure() {
        final var options = new TransferScreenOptions("example.invalid", 49152, "Local transfer", null, true, null, "Stay here", true, 0.75F);
        BedrockTransferScreen.duringTransfer(options, options.host(), 19132, () -> assertNull(BedrockTransferScreen.current()));
        assertThrows(IllegalStateException.class, () -> BedrockTransferScreen.duringTransfer(options, options.host(), options.port(), () -> {
            final var current = BedrockTransferScreen.current();
            assertFalse(current.showCancel(current.startedAt() + 749_999_999L));
            assertTrue(current.showCancel(current.startedAt() + 750_000_000L));
            throw new IllegalStateException();
        }));
        assertNull(BedrockTransferScreen.current());
    }
}
