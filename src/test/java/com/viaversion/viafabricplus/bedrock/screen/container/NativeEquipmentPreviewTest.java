/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.container;

import com.mojang.blaze3d.platform.Lighting;
import net.minecraft.SharedConstants;
import net.minecraft.client.renderer.entity.state.ArmorStandRenderState;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NativeEquipmentPreviewTest {

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void smithingTemplatesSelectTheNativeUpgradeOrTrimOverlays() {
        assertEquals(1, NativeEquipmentPreview.templateType(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE));
        assertEquals(2, NativeEquipmentPreview.templateType(Items.COAST_ARMOR_TRIM_SMITHING_TEMPLATE));
        assertEquals(0, NativeEquipmentPreview.templateType(Items.IRON_INGOT));
        assertEquals(0, NativeEquipmentPreview.templateType(Items.AIR));
    }

    @Test
    void onlyThePreviewStandUsesTheNativeEvenLighting() {
        assertEquals(Lighting.Entry.ITEMS_FLAT,
                NativeEquipmentPreview.lighting(new NativeEquipmentPreview().renderState(), Lighting.Entry.ENTITY_IN_UI));
        assertEquals(Lighting.Entry.ENTITY_IN_UI,
                NativeEquipmentPreview.lighting(new ArmorStandRenderState(), Lighting.Entry.ENTITY_IN_UI));
    }
}
