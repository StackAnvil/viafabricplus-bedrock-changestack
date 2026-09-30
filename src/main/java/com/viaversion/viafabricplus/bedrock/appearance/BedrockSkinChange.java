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
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import net.raphimc.viabedrock.api.BedrockProtocolVersion;
import net.raphimc.viabedrock.protocol.BedrockProtocol;
import net.raphimc.viabedrock.protocol.ServerboundBedrockPackets;
import net.raphimc.viabedrock.protocol.data.DataValues;
import net.raphimc.viabedrock.protocol.model.SkinData;
import net.raphimc.viabedrock.protocol.storage.EntityTracker;
import net.raphimc.viabedrock.protocol.storage.PlayerListStorage;
import net.raphimc.viabedrock.protocol.types.BedrockTypes;

/** Requests a selected-skin change in an already connected Bedrock world. */
public final class BedrockSkinChange {

    private static final ConcurrentHashMap<UserConnection, Pending> PENDING = new ConcurrentHashMap<>();

    private BedrockSkinChange() {
    }

    /** Returns a future for the server's matching skin packet, or null when no world is connected. */
    public static CompletableFuture<Boolean> request(final Appearance appearance) {
        if (!BedrockProtocolVersion.BEDROCK_LATEST.equals(ViaFabricPlus.api().targetVersion())) {
            return null;
        }
        final UserConnection connection = ViaFabricPlus.api().userConnection();
        if (connection == null) {
            return null;
        }
        final EntityTracker entities = connection.get(EntityTracker.class);
        if (entities == null || entities.getClientPlayer() == null || !entities.getClientPlayer().isInitiallySpawned()) {
            return null;
        }
        final UUID bedrockUuid = bedrockPlayerUuid(connection.get(PlayerListStorage.class),
            entities.getClientPlayer().uniqueId());
        if (bedrockUuid == null) {
            return null;
        }

        final String geometryData = appearance.persona() == null
            ? BedrockProtocol.MAPPINGS.getBedrockSkinPacks().get(DataValues.VANILLA_SKIN_PACK_KEY)
                .content().getSortedJson("geometry.json").toString() : "";
        final SkinData skin = skinData(appearance, geometryData);
        final CompletableFuture<Boolean> confirmation = new CompletableFuture<>();
        final Pending pending = new Pending(bedrockUuid, skin.skinId(), confirmation);
        final Pending previous = PENDING.put(connection, pending);
        if (previous != null) {
            previous.confirmation().complete(false);
        }
        confirmation.completeOnTimeout(false, 10, TimeUnit.SECONDS);
        confirmation.whenComplete((_, _) -> PENDING.remove(connection, pending));
        final PacketWrapper packet = PacketWrapper.create(ServerboundBedrockPackets.PLAYER_SKIN, connection);
        packet.write(BedrockTypes.UUID, bedrockUuid);
        packet.write(BedrockTypes.SKIN, skin);
        packet.write(BedrockTypes.STRING, ""); // localized new skin name
        packet.write(BedrockTypes.STRING, ""); // localized old skin name
        try {
            packet.sendToServer(BedrockProtocol.class);
        } catch (RuntimeException e) {
            PENDING.remove(connection, pending);
            confirmation.complete(false);
            throw e;
        }
        BedrockPlayerSkins.accept(connection, entities.getClientPlayer().javaUuid(), skin);
        return confirmation;
    }

    public static void acknowledge(final UserConnection connection, final UUID playerUuid, final SkinData skin) {
        final Pending pending = PENDING.get(connection);
        if (pending != null && pending.playerUuid().equals(playerUuid) && pending.skinId().equals(skin.skinId())) {
            pending.confirmation().complete(true);
        }
    }

    private record Pending(UUID playerUuid, String skinId, CompletableFuture<Boolean> confirmation) {
    }

    static UUID bedrockPlayerUuid(final PlayerListStorage players, final long actorUniqueId) {
        if (players == null) {
            return null;
        }
        final var player = players.getPlayer(actorUniqueId);
        return player == null ? null : player.key();
    }

    static SkinData skinData(final Appearance appearance, final String geometryData) {
        if (appearance.persona() != null) {
            final var persona = appearance.persona();
            return new SkinData(appearance.skinId(), "", persona.resourcePatch(), appearance.skin(), persona.animations(),
                appearance.cape(), persona.geometry(), "1.14.0", "", false, true, false, false,
                appearance.cape() == null ? "" : appearance.capeId(), "", persona.armSize(), persona.skinColor(),
                persona.profile().pieces(), persona.profile().tints(), false, "False", persona.profileHash());
        }
        return new SkinData(appearance.skinId(), "", resourcePatch(appearance.effectiveSlim()), appearance.skin(), List.of(),
            appearance.cape(), geometryData, "0.0.0", "", false, false, appearance.cape() != null, false,
            appearance.cape() == null ? "" : appearance.capeId(), "",
            appearance.effectiveSlim() ? "slim" : "wide", "#0", List.of(), List.of(), false, "False", "");
    }

    static String resourcePatch(final boolean slim) {
        return "{\"geometry\":{\"default\":\"geometry.humanoid.custom" + (slim ? "Slim" : "") + "\"}}";
    }
}
