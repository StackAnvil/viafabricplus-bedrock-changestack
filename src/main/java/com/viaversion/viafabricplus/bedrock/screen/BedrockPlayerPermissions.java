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

import com.viaversion.viaversion.api.connection.StorableObject;
import com.viaversion.viaversion.api.protocol.packet.PacketWrapper;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.raphimc.viabedrock.protocol.data.enums.bedrock.AbilitiesIndex;
import net.raphimc.viabedrock.protocol.data.enums.bedrock.generated.PlayerPermissionLevel;
import net.raphimc.viabedrock.protocol.model.PlayerAbilities;
import net.raphimc.viabedrock.protocol.storage.GameSessionStorage;
import net.raphimc.viabedrock.protocol.types.BedrockTypes;
import org.jetbrains.annotations.Nullable;

record BedrockPlayerPermissions(PlayerPermissionLevel level, Set<AbilitiesIndex> enabled) {

    static final List<AbilitiesIndex> ROWS = List.of(AbilitiesIndex.Build, AbilitiesIndex.Mine,
            AbilitiesIndex.DoorsAndSwitches, AbilitiesIndex.OpenContainers, AbilitiesIndex.AttackPlayers,
            AbilitiesIndex.AttackMobs, AbilitiesIndex.OperatorCommands, AbilitiesIndex.Teleport);

    BedrockPlayerPermissions {
        enabled = Set.copyOf(enabled);
    }

    boolean canEditSelf() {
        return (this.level == PlayerPermissionLevel.Operator || this.level == PlayerPermissionLevel.Custom)
                && this.enabled.contains(AbilitiesIndex.OperatorCommands);
    }

    BedrockPlayerPermissions select(final PlayerPermissionLevel target) {
        final Set<AbilitiesIndex> selected = switch (target) {
            case Visitor -> Set.of();
            case Member -> Set.copyOf(ROWS.subList(0, 6));
            case Operator -> Set.copyOf(ROWS);
            case Custom -> this.enabled;
        };
        return new BedrockPlayerPermissions(target, selected);
    }

    BedrockPlayerPermissions toggle(final AbilitiesIndex ability) {
        final var updated = EnumSet.noneOf(AbilitiesIndex.class);
        updated.addAll(this.enabled);
        if (!updated.add(ability)) updated.remove(ability);
        for (final var level : PlayerPermissionLevel.values()) {
            if (level == PlayerPermissionLevel.Custom) continue;
            final var preset = this.select(level);
            if (updated.equals(preset.enabled)) return preset;
        }
        return new BedrockPlayerPermissions(PlayerPermissionLevel.Custom, updated);
    }

    // Keep an unacknowledged choice in the menu only, until the server replaces or changes the abilities.
    record View(GameSessionStorage session, PlayerAbilities source, BedrockPlayerPermissions server, BedrockPlayerPermissions displayed,
                @Nullable Object submittingPanel) implements StorableObject {
        static @Nullable View read(final @Nullable GameSessionStorage session, final @Nullable PlayerAbilities current, final @Nullable View pending) {
            final var settings = session == null || current == null ? null : snapshot(current);
            if (settings == null) return null;
            if (pending != null && pending.session == session && !session.isWorldTemplateOptionLocked()
                    && pending.source == current && pending.server.equals(settings)) return pending;
            return new View(session, current, settings, settings, null);
        }

        boolean editable(final Object panel) {
            return this.server.canEditSelf() && (this.displayed.canEditSelf() || this.submittingPanel == panel);
        }
    }

    boolean writeChange(final PacketWrapper packet, final View expected, final GameSessionStorage session,
                        final PlayerAbilities current, final Object panel) {
        if (session != expected.session || session.isWorldTemplateOptionLocked()) return false;
        if (current != expected.source || current.entityUniqueId() == -1) return false;
        if (!expected.editable(panel) || expected.displayed.equals(this) || !expected.server.equals(snapshot(current))) return false;
        int flags = 0;
        for (final var ability : ROWS) {
            if (this.enabled.contains(ability)) flags |= 1 << ability.getValue();
        }
        packet.write(BedrockTypes.LONG_LE, current.entityUniqueId());
        packet.write(BedrockTypes.VAR_INT, this.level.getValue());
        packet.write(BedrockTypes.UNSIGNED_SHORT_LE, flags);
        return true;
    }

    static @Nullable BedrockPlayerPermissions snapshot(final PlayerAbilities abilities) {
        final var level = PlayerPermissionLevel.getByValue(abilities.playerPermission());
        if (level == null) return null;
        final var enabled = EnumSet.noneOf(AbilitiesIndex.class);
        for (final var ability : ROWS) {
            if (abilities.getBooleanValue(ability)) enabled.add(ability);
        }
        return new BedrockPlayerPermissions(level, enabled);
    }
}
