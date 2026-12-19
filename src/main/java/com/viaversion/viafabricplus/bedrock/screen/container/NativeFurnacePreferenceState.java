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

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import net.raphimc.viabedrock.protocol.model.FurnaceOptions;

/** Native preferences outlive individual screens, but never their connection. */
final class NativeFurnacePreferenceState<C> {
    private C owner;
    private final Map<Integer, FurnaceOptions> values = new HashMap<>();
    private long revision;

    void begin(final C connection) {
        this.owner = Objects.requireNonNull(connection);
        this.values.clear();
        this.revision++;
    }

    void accept(final C connection, final FurnaceOptions options) {
        if (connection == null || this.owner != connection) return;
        if (!Objects.equals(this.values.put(options.furnaceType(), options), options)) this.revision++;
    }

    FurnaceOptions options(final C connection, final int family) {
        return connection != null && this.owner == connection ? this.values.get(family) : null;
    }

    long revision(final C connection) {
        return connection != null && this.owner == connection ? this.revision : -1;
    }

    void clear(final C connection) {
        if (connection == null || this.owner != connection) return;
        this.owner = null;
        this.values.clear();
        this.revision++;
    }
}
