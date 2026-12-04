/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.input;

import com.viaversion.viafabricplus.ViaFabricPlus;
import com.viaversion.viaversion.api.connection.UserConnection;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.raphimc.viabedrock.api.model.HoveredActor;
import net.raphimc.viabedrock.protocol.storage.EntityTracker;

/**
 * Native actor use. A native 1.26.60.5 client reports the actor under its crosshair, and the server answers with the
 * player's interact text for that actor and the held item. A use on the actor then sends the actor use and, only when
 * that text is empty and the hand holds an item, the item's ordinary air use: stone on a cow or husk sent both, while
 * wheat (text {@code action.interact.feed}), a bucket on a cow and an empty hand sent only the actor use.
 */
public final class BedrockActorUse {
    private static int reported = HoveredActor.NONE.javaEntityId();

    private BedrockActorUse() {}

    public static void register() {
        PayloadTypeRegistry.serverboundPlay().register(HoveredActorPayload.TYPE, HoveredActorPayload.CODEC);
        ClientTickEvents.END_CLIENT_TICK.register(BedrockActorUse::reportHoveredActor);
        ClientPlayConnectionEvents.INIT.register((listener, client) -> reported = HoveredActor.NONE.javaEntityId());
        ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> reported = HoveredActor.NONE.javaEntityId());
    }

    /** Sends the crosshair actor when it changes, as the native client does before a use. */
    public static void reportHoveredActor(final Minecraft client) {
        if (client.player == null || client.getConnection() == null || !BedrockInputPermissions.isBedrockConnection()
                || !ClientPlayNetworking.canSend(HoveredActorPayload.TYPE)) {
            return;
        }
        final HoveredActor hovered = client.hitResult instanceof EntityHitResult hit ? hovered(hit) : HoveredActor.NONE;
        if (hovered.javaEntityId() != reported) {
            reported = hovered.javaEntityId();
            ClientPlayNetworking.send(new HoveredActorPayload(hovered));
        }
    }

    private static HoveredActor hovered(final EntityHitResult hit) {
        final Entity entity = hit.getEntity();
        // The same entity-relative hit point that Java's interact packet carries. ViaBedrock resolves a dragon part id
        // to the dragon and adds the dragon's position, so a part's hit is reported relative to the dragon.
        final Entity anchor = entity instanceof EnderDragonPart part ? part.parentMob : entity;
        final Vec3 relative = hit.getLocation().subtract(anchor.getX(), anchor.getY(), anchor.getZ());
        return new HoveredActor(entity.getId(), (float) relative.x, (float) relative.y, (float) relative.z);
    }

    /**
     * ViaBedrock picks Bedrock actors through Java interaction entities, whose local interaction always succeeds, so Java
     * would never reach the air use. Let it continue when the server offered no interaction for the held item.
     */
    public static InteractionResult result(final Entity entity, final InteractionHand hand, final ItemStack item,
                                           final InteractionResult result) {
        return entity instanceof Interaction && result instanceof InteractionResult.Success
            && continuesToAirUse(hand, item.isEmpty(), interactText()) ? InteractionResult.PASS : result;
    }

    static boolean continuesToAirUse(final InteractionHand hand, final boolean emptyHand, final String interactText) {
        return hand == InteractionHand.MAIN_HAND && !emptyHand && interactText != null && interactText.isEmpty();
    }

    private static String interactText() {
        if (!BedrockInputPermissions.isBedrockConnection()) {
            return null;
        }
        final UserConnection connection = ViaFabricPlus.api().userConnection();
        final EntityTracker tracker = connection == null ? null : connection.get(EntityTracker.class);
        return tracker == null || tracker.getClientPlayer() == null ? null : tracker.getClientPlayer().interactText();
    }
}
