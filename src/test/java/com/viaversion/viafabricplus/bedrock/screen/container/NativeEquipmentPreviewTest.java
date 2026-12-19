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
