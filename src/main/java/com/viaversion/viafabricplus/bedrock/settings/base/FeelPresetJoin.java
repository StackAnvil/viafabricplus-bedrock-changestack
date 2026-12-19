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

package com.viaversion.viafabricplus.bedrock.settings.base;

import com.viaversion.viaversion.api.protocol.version.ProtocolVersion;
import java.util.function.Predicate;

/** Only the connector resolving this join may pause a temporary protocol change. */
public final class FeelPresetJoin {
    private static final ScopedValue<FeelPresetJoin> CURRENT = ScopedValue.newInstance();
    private final Predicate<ProtocolVersion> confirm;
    private boolean cancelled;

    private FeelPresetJoin(final Predicate<ProtocolVersion> confirm) {
        this.confirm = confirm;
    }

    public static void run(final Predicate<ProtocolVersion> confirm, final Runnable connect) {
        ScopedValue.where(CURRENT, new FeelPresetJoin(confirm)).run(connect);
    }

    public static boolean allowChange(final ProtocolVersion version, final boolean revertOnDisconnect) {
        if (!revertOnDisconnect || !CURRENT.isBound()) return true;
        final FeelPresetJoin join = CURRENT.get();
        join.cancelled = !join.confirm.test(version);
        return !join.cancelled;
    }

    public static boolean cancelled() {
        return CURRENT.isBound() && CURRENT.get().cancelled;
    }
}
