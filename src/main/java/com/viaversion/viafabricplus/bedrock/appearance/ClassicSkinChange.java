/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.appearance;

import com.viaversion.viafabricplus.ViaFabricPlus;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockAppearanceStore.Appearance;
import com.viaversion.viafabricplus.bedrock.render.BedrockPlayerSkins;
import com.viaversion.viaversion.api.connection.UserConnection;
import com.viaversion.viaversion.api.protocol.packet.PacketWrapper;
import java.util.List;
import java.util.UUID;
import net.raphimc.viabedrock.api.BedrockProtocolVersion;
import net.raphimc.viabedrock.protocol.BedrockProtocol;
import net.raphimc.viabedrock.protocol.ServerboundBedrockPackets;
import net.raphimc.viabedrock.protocol.data.DataValues;
import net.raphimc.viabedrock.protocol.model.SkinData;
import net.raphimc.viabedrock.protocol.storage.EntityTracker;
import net.raphimc.viabedrock.protocol.storage.PlayerListStorage;
import net.raphimc.viabedrock.protocol.types.BedrockTypes;

/** Requests a classic-skin change in an already connected Bedrock world. */
public final class ClassicSkinChange {

    private ClassicSkinChange() {
    }

    /** Returns whether a live request was attempted, not whether the server accepted it. */
    public static boolean request(final Appearance appearance) {
        if (!BedrockProtocolVersion.BEDROCK_LATEST.equals(ViaFabricPlus.api().targetVersion())) {
            return false;
        }
        final UserConnection connection = ViaFabricPlus.api().userConnection();
        if (connection == null) {
            return false;
        }
        final EntityTracker entities = connection.get(EntityTracker.class);
        if (entities == null || entities.getClientPlayer() == null || !entities.getClientPlayer().isInitiallySpawned()) {
            return false;
        }
        final UUID bedrockUuid = bedrockPlayerUuid(connection.get(PlayerListStorage.class),
            entities.getClientPlayer().uniqueId());
        if (bedrockUuid == null) {
            return false;
        }

        final String geometryData = BedrockProtocol.MAPPINGS.getBedrockSkinPacks().get(DataValues.VANILLA_SKIN_PACK_KEY)
            .content().getSortedJson("geometry.json").toString();
        final SkinData skin = skinData(appearance, geometryData);
        final PacketWrapper packet = PacketWrapper.create(ServerboundBedrockPackets.PLAYER_SKIN, connection);
        packet.write(BedrockTypes.UUID, bedrockUuid);
        packet.write(BedrockTypes.SKIN, skin);
        packet.write(BedrockTypes.STRING, ""); // localized new skin name
        packet.write(BedrockTypes.STRING, ""); // localized old skin name
        packet.sendToServer(BedrockProtocol.class);
        BedrockPlayerSkins.accept(connection, entities.getClientPlayer().javaUuid(), skin);
        return true;
    }

    static UUID bedrockPlayerUuid(final PlayerListStorage players, final long actorUniqueId) {
        if (players == null) {
            return null;
        }
        final var player = players.getPlayer(actorUniqueId);
        return player == null ? null : player.key();
    }

    static SkinData skinData(final Appearance appearance, final String geometryData) {
        return new SkinData(appearance.skinId(), "", resourcePatch(appearance.effectiveSlim()), appearance.skin(), List.of(),
            appearance.cape(), geometryData, "0.0.0", "", false, false, appearance.cape() != null, false,
            appearance.cape() == null ? "" : appearance.capeId(), "",
            appearance.effectiveSlim() ? "slim" : "wide", "#0", List.of(), List.of(), false, "False", "");
    }

    static String resourcePatch(final boolean slim) {
        return "{\"geometry\":{\"default\":\"geometry.humanoid.custom" + (slim ? "Slim" : "") + "\"}}";
    }
}
