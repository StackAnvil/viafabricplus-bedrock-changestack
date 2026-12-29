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

package com.viaversion.viafabricplus.bedrock.camera;

import net.minecraft.world.phys.Vec3;
import net.pistonmaster.stackanvil.camera.CameraPose;
import net.raphimc.viabedrock.api.model.CameraPositionState;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

final class BedrockCameraControlsTest {
    @Test
    void pointerLeavesTheEdgeImmediatelyAndReentersAtCenter() {
        final var pointer = new BedrockCameraControls.Pointer();
        pointer.update(4, -3);
        pointer.update(6, -4);
        assertEquals(1, pointer.x());
        assertEquals(0, pointer.y());
        pointer.update(5.75, -3.875);
        assertEquals(.75, pointer.x());
        assertEquals(.125, pointer.y());
        pointer.reset();
        pointer.update(-8, 3);
        assertEquals(.5, pointer.x());
        assertEquals(.5, pointer.y());
    }

    @Test
    void strafeAimsAtThePointerAndKeepsHeadingWhenTheRayMisses() {
        final var view = CameraPose.fromDegrees(new CameraPose.Vector(0, 5, 0), 45, 0, 90, CameraPositionState.Mode.FREE.ordinal());
        final var player = new Vec3(5, 0, 5);
        assertEquals(90F, BedrockCameraControls.pointerYaw(view, player, 0, 0, 12), .01F);
        assertEquals(45F, BedrockCameraControls.pointerYaw(view, player, 0, 1D / 3D, 12), .01F);
        assertEquals(12F, BedrockCameraControls.pointerYaw(view, player, 0, 1.1, 12));
    }
}
