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

package com.viaversion.viafabricplus.bedrock.hud;

import java.util.Map;
import java.util.UUID;
import net.raphimc.viabedrock.api.model.LocatorBarSnapshot;
import net.raphimc.viabedrock.api.model.LocatorBarWaypoint;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LocatorBarSessionTest {
    @Test
    void queuedSnapshotCannotRestoreStateAfterDisconnect() {
        final var state = new LocatorBarSession();
        final long beforeExit = state.generation();
        final var populated = new LocatorBarSnapshot(Map.of(UUID.randomUUID(), LocatorBarWaypoint.EMPTY));
        assertTrue(state.accept(beforeExit, populated));
        state.clear();
        assertFalse(state.accept(beforeExit, populated));
        assertNull(state.snapshot());
        final var empty = new LocatorBarSnapshot(Map.of());
        assertTrue(state.accept(state.generation(), empty));
        assertSame(empty, state.snapshot());
    }
}
