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

package com.viaversion.viafabricplus.bedrock.screen.ui;

import com.viaversion.nbt.tag.CompoundTag;
import com.viaversion.viaversion.libs.fastutil.ints.Int2ObjectOpenHashMap;
import net.raphimc.viabedrock.api.model.BedrockBlockState;
import net.raphimc.viabedrock.protocol.data.BedrockMappingData;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

final class NativeUiItemTest {
    @Test
    void pocketLoomIconResolvesItsSignedIdThroughTheNamespacedBlockState() {
        final var mappings = mock(BedrockMappingData.class);
        final var tag = new CompoundTag();
        tag.putString("name", "minecraft:loom");
        final var loom = BedrockBlockState.fromNbt(tag);
        final var states = new Int2ObjectOpenHashMap<BedrockBlockState>();
        states.put(459 << 6, loom);
        when(mappings.getBedrockLegacyBlockStates()).thenReturn(states);
        final var item = new BedrockMappingData.JavaItemMapping(1, "minecraft:loom", null, null);
        when(mappings.getBedrockToJavaBlockItems()).thenReturn(Map.of("minecraft:loom", Map.of(loom, item)));

        assertEquals(item, NativeUiItem.mapping(mappings, -13369344));
    }
}
