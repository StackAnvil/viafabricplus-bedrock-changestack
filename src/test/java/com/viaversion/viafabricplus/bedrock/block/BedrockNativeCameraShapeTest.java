/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.block;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.raphimc.viabedrock.api.model.CustomBlockOffset;
import net.raphimc.viabedrock.api.model.CustomBlockVisual;
import net.raphimc.viabedrock.api.model.NativeBlockGeometry;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class BedrockNativeCameraShapeTest {
    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion(); Bootstrap.bootStrap();
    }

    @Test
    void convertsNativeWorldBoundsToLocalCameraShapeWithoutACarrier() {
        final var geometry = new NativeBlockGeometry(List.of(new CustomBlockVisual.Box(.125, .0625, .25, .375, .5625, .875)), CustomBlockOffset.NONE);
        assertEquals(new AABB(.125, .0625, .25, .375, .5625, .875),
                BedrockCustomBlocks.cameraShape(geometry, new BlockPos(-17, -64, 93)).bounds());
        assertTrue(BedrockCustomBlocks.cameraShape(geometry, new BlockPos(16777216, 64, 16777216)).isEmpty());
        assertTrue(BedrockCustomBlocks.cameraShape(NativeBlockGeometry.EMPTY, new BlockPos(-17, -64, 93)).isEmpty());
    }

    @Test
    void combinesDisjointPlanesBeforeTheCameraShapeDropsEmptyVolumes() {
        final var geometry = new NativeBlockGeometry(List.of(new CustomBlockVisual.Box(0, 0, 0, 0, 1, 1),
                new CustomBlockVisual.Box(1, 0, 0, 1, 1, 1)), CustomBlockOffset.NONE);
        assertEquals(new AABB(0, 0, 0, 1, 1, 1), BedrockCustomBlocks.cameraShape(geometry, new BlockPos(8, 64, -9)).bounds());
    }
}
