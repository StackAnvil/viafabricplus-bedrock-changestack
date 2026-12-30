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
import net.raphimc.viabedrock.protocol.data.enums.bedrock.generated.CommandPermissionLevel;
import net.raphimc.viabedrock.protocol.data.enums.bedrock.generated.Subtype;
import net.raphimc.viabedrock.protocol.model.PlayerAbilities;
import net.raphimc.viabedrock.protocol.storage.GameSessionStorage;
import net.raphimc.viabedrock.protocol.types.BedrockTypes;
import org.jetbrains.annotations.Nullable;

record BedrockWorldSettings(GameSessionStorage session, PlayerAbilities source, boolean host, boolean locked, boolean commands) {

    static @Nullable BedrockWorldSettings read(final GameSessionStorage session, final PlayerAbilities abilities) {
        if (session == null || abilities == null) return null;
        final var permission = CommandPermissionLevel.getByValue(abilities.commandPermission());
        final var player = BedrockPlayerPermissions.snapshot(abilities);
        final boolean host = (permission == CommandPermissionLevel.Host || permission == CommandPermissionLevel.Owner)
                && player != null && player.canEditSelf();
        return new BedrockWorldSettings(session, abilities, host, session.isWorldTemplateOptionLocked(), session.areCommandsEnabled());
    }

    String actionLabel() {
        if (this.locked) return this.host ? "unlock" : "locked";
        return this.commands ? "disable" : "enable";
    }

    boolean writeRequest(final PacketWrapper packet, final GameSessionStorage session, final PlayerAbilities abilities) {
        if (!this.host || this.source != abilities || this.session != session || !this.equals(read(session, abilities))) return false;
        final Subtype action = this.locked ? Subtype.UnlockWorldTemplateSettings
                : this.commands ? Subtype.DisableCommands : Subtype.EnableCommands;
        packet.write(BedrockTypes.UNSIGNED_SHORT_LE, action.getValue());
        return true;
    }
}
