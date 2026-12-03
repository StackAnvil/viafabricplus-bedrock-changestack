/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import com.viaversion.viafabricplus.bedrock.render.light.BedrockLightmapExtractor;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import org.jetbrains.annotations.Nullable;

/**
 * Face shading of classic held items. The 1.26.60.5 material table draws textured held items with
 * {@code item_in_hand_entity_alphatest}, a child of {@code entity_alphatest}, so they run the same ENTITY shader pair
 * and face polynomial as actor bodies. Java's item shader uses its two-light approximation instead, which leaves item
 * sides about half as bright as native.
 */
public final class BedrockHeldItemShading {
    private static final Map<Boolean, RenderType> TYPES = new ConcurrentHashMap<>();

    private BedrockHeldItemShading() {}

    /** The native held-item draw for a Java item quad, or the Java render type outside Bedrock lighting. */
    public static RenderType renderType(final RenderType type, final ItemDisplayContext context) {
        if (BedrockLightmapExtractor.dimension(Minecraft.getInstance()) == null) return type;
        final Identifier atlas = nativeAtlas(type, context);
        if (atlas == null) return type;
        return TYPES.computeIfAbsent(BedrockActorRenderTypes.usesNetherLighting(), nether -> BedrockActorRenderTypes.create(
                List.of(atlas), BedrockActorMaterialDefinitions.Material.CUTOUT, false, 1F, BedrockActorUvTransform.IDENTITY, nether));
    }

    /**
     * The atlas of a held flat item that native shades as an actor. Inventory, ground and frame items keep Java's draw,
     * and so do block items, translucent items and glint, whose native held materials are not ported.
     */
    static @Nullable Identifier nativeAtlas(final RenderType type, final ItemDisplayContext context) {
        final boolean held = context.firstPerson() || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND
                || context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
        return held && type == Sheets.cutoutItemSheet() ? TextureAtlas.LOCATION_ITEMS : null;
    }
}
