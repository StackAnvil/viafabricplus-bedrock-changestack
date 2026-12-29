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

import com.viaversion.viafabricplus.bedrock.ViaFabricPlusBedrock;
import com.viaversion.viafabricplus.injection.access.core.IConnection;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.Minecraft;
import net.raphimc.minecraftauth.bedrock.BedrockAuthManager;
import net.raphimc.viabedrock.protocol.storage.GameSessionStorage;

/** Coalesce server invalidations while an account catalog is open. */
final class BedrockEntitlementRefresh {
    private final GameSessionStorage session;
    private final BedrockAuthManager account;
    private long revision;
    private long lastRefresh;
    private boolean refreshed;

    BedrockEntitlementRefresh() {
        this(currentSession(), ViaFabricPlusBedrock.impl().account().get());
    }

    BedrockEntitlementRefresh(final GameSessionStorage session, final BedrockAuthManager account) {
        this.session = session;
        this.account = account;
        this.revision = session == null ? 0 : session.getEntitlementRevision();
    }

    private static GameSessionStorage currentSession() {
        final var listener = Minecraft.getInstance().getConnection();
        if (listener == null || !(listener.getConnection() instanceof IConnection connection)) return null;
        final var user = connection.viaFabricPlus$getUserConnection();
        return user == null ? null : user.get(GameSessionStorage.class);
    }

    boolean poll() {
        return this.poll(currentSession(), ViaFabricPlusBedrock.impl().account().get(), System.nanoTime());
    }

    boolean poll(final GameSessionStorage current, final BedrockAuthManager selected, final long now) {
        if (current == null || current != this.session || selected == null || selected != this.account) return false;
        final long latest = current.getEntitlementRevision();
        if (latest == this.revision || this.refreshed && now - this.lastRefresh < TimeUnit.SECONDS.toNanos(30)) return false;
        this.revision = latest;
        this.lastRefresh = now;
        this.refreshed = true;
        return true;
    }
}
