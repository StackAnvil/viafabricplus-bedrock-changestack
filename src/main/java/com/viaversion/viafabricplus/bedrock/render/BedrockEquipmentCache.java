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

package com.viaversion.viafabricplus.bedrock.render;

import net.pistonmaster.stackanvil.actors.EquipmentPlayback;

import java.util.function.Supplier;
import net.minecraft.world.entity.EquipmentSlot;

/** Retains one native playback lifetime per occupied equipment slot and item identity. */
final class BedrockEquipmentCache<T> {
    private final EquipmentPlayback<EquipmentSlot, BedrockPlayerAttachables.ItemIdentity, T> slots = new EquipmentPlayback<>();

    EquipmentPlayback.Entry<BedrockPlayerAttachables.ItemIdentity, T> update(final EquipmentSlot slot,
            final BedrockPlayerAttachables.ItemIdentity identity, final float age, final Supplier<T> create) {
        return this.slots.update(slot, identity, age, create);
    }
}
