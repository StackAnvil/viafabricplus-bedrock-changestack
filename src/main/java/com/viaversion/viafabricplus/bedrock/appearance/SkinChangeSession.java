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

package com.viaversion.viafabricplus.bedrock.appearance;

import net.pistonmaster.stackanvil.skins.SkinConfirmations;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/** Correlates native confirmations with the actual Java connection and selection that requested them. */
final class SkinChangeSession<O> {
    private final SkinConfirmations<O> confirmations = new SkinConfirmations<>();

    CompletableFuture<Boolean> begin(final O owner, final UUID request) {
        return this.confirmations.begin(owner, request);
    }

    void complete(final O owner, final UUID request, final boolean confirmed) {
        this.confirmations.complete(owner, request, confirmed);
    }

    void disconnect(final O owner) {
        this.confirmations.disconnect(owner);
    }
}
