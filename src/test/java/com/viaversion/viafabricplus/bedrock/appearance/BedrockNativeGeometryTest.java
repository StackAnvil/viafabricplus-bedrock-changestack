/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.appearance;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.raphimc.viabedrock.api.model.CustomBlockOffset;
import net.raphimc.viabedrock.api.model.CustomBlockVisual;
import net.raphimc.viabedrock.api.model.NativeBlockGeometry;
import net.raphimc.viabedrock.api.model.NativeBlockIdentifiers;
import net.raphimc.viabedrock.api.model.NativeBlockSection;
import net.raphimc.viabedrock.api.model.NativeBlockView;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BedrockNativeGeometryTest {
    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion(); Bootstrap.bootStrap();
    }

    @Test
    void requiresTheAcceptedLevelAndClearsPhysicalDataWithTheWorldMirror() throws Exception {
        final var field = BedrockNativeBlocks.class.getDeclaredField("level"); field.setAccessible(true);
        final var viewField = BedrockNativeBlocks.class.getDeclaredField("VIEW"); viewField.setAccessible(true);
        final var view = (NativeBlockView) viewField.get(null);
        final var previous = field.get(null);
        final var owner = mock(ClientLevel.class);
        final var other = mock(ClientLevel.class);
        final var position = new BlockPos(-17, -64, 93);
        try {
            field.set(null, owner); view.clear();
            assertNull(BedrockNativeBlocks.geometry(owner, position));
            view.accept(new NativeBlockIdentifiers.Reset(0, -64, 384, 0));
            final var geometry = new NativeBlockGeometry(List.of(new CustomBlockVisual.Box(.125, .0625, .25, .375, .5625, .875)), CustomBlockOffset.NONE);
            view.accept(new NativeBlockIdentifiers.Dictionary(0, List.of(new NativeBlockIdentifiers.Name(1, "probe:shape", Map.of(), -1, .6F, geometry))));
            view.accept(new NativeBlockIdentifiers.Section(0, -2, -4, 5, 0, NativeBlockSection.create(index -> 1)));
            assertEquals(geometry, BedrockNativeBlocks.geometry(owner, position));
            assertNull(BedrockNativeBlocks.geometry(other, position));
            view.clear(); assertNull(BedrockNativeBlocks.geometry(owner, position));
        } finally {
            view.clear(); field.set(null, previous);
        }
    }
}
