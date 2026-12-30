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

import com.viaversion.viaversion.api.protocol.packet.PacketWrapper;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.raphimc.viabedrock.protocol.data.enums.bedrock.AbilitiesIndex;
import net.raphimc.viabedrock.protocol.data.enums.bedrock.generated.PlayerPermissionLevel;
import net.raphimc.viabedrock.protocol.model.PlayerAbilities;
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
        return this.level == PlayerPermissionLevel.Operator && this.enabled.contains(AbilitiesIndex.OperatorCommands);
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
        return new BedrockPlayerPermissions(PlayerPermissionLevel.Custom, updated);
    }

    boolean writeChange(final PacketWrapper packet, final PlayerAbilities expected, final PlayerAbilities current) {
        if (current != expected || current.entityUniqueId() == -1) return false;
        final var original = snapshot(current);
        if (original == null || !original.canEditSelf() || original.equals(this)) return false;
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
