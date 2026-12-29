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

import java.util.concurrent.TimeUnit;
import net.raphimc.minecraftauth.bedrock.BedrockAuthManager;
import net.raphimc.viabedrock.protocol.storage.GameSessionStorage;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

final class BedrockEntitlementRefreshTest {
    @Test
    void refreshesOnlyTheOpenAccountAndCoalescesRepeatedRequests() {
        final var account = mock(BedrockAuthManager.class);
        final var session = mock(GameSessionStorage.class, CALLS_REAL_METHODS);
        session.invalidateEntitlements();
        final var refresh = new BedrockEntitlementRefresh(session, account);
        assertFalse(refresh.poll(session, account, 0));
        session.invalidateEntitlements();
        assertFalse(refresh.poll(null, account, 0));
        assertFalse(refresh.poll(mock(GameSessionStorage.class), account, 0));
        assertFalse(refresh.poll(session, mock(BedrockAuthManager.class), 0));
        assertTrue(refresh.poll(session, account, 0));
        session.invalidateEntitlements();
        session.invalidateEntitlements();
        assertFalse(refresh.poll(session, account, TimeUnit.SECONDS.toNanos(29)));
        assertTrue(refresh.poll(session, account, TimeUnit.SECONDS.toNanos(30)));
        assertFalse(refresh.poll(session, account, TimeUnit.SECONDS.toNanos(60)));
    }
}
