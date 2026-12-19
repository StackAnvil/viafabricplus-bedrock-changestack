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

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.world.entity.EquipmentSlot;

/** Retains one native playback lifetime per occupied equipment slot and item identity. */
final class BedrockEquipmentCache<T> {
    private final Map<EquipmentSlot, Entry<T>> slots = new EnumMap<>(EquipmentSlot.class);

    Entry<T> update(final EquipmentSlot slot, final BedrockPlayerAttachables.ItemIdentity identity,
                    final float age, final Supplier<T> create) {
        if (identity == null) {
            this.slots.remove(slot);
            return null;
        }
        final Entry<T> existing = this.slots.get(slot);
        if (existing != null && existing.identity().equals(identity)) return existing;
        final T value = create.get();
        if (value == null) {
            this.slots.remove(slot);
            return null;
        }
        final Entry<T> replacement = new Entry<>(identity, age, value);
        this.slots.put(slot, replacement);
        return replacement;
    }

    record Entry<T>(BedrockPlayerAttachables.ItemIdentity identity, float started, T value) {
        float elapsed(final float age) {
            return Float.isFinite(age) && Float.isFinite(this.started) ? Math.max(0, age - this.started) / 20F : 0;
        }
    }

}
