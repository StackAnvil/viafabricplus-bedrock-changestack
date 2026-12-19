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

package com.viaversion.viafabricplus.bedrock.movement.replay;

import net.minecraft.client.player.ClientInput;
import net.minecraft.world.entity.player.Input;

/** Raw input polling is recorded separately from posture, item-use scaling, and automatic jumping. */
public record PhysicalInput(Input keys, float strafe, float forward) {
    public static PhysicalInput capture(final ClientInput input) {
        return new PhysicalInput(input.keyPresses, input.getMoveVector().x, input.getMoveVector().y);
    }

    public void restore(final ClientInput input) {
        ((PhysicalStateAccess.Input) input).restorePhysicalInput(this);
    }
}
