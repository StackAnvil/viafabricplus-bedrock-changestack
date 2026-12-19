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

import com.viaversion.viafabricplus.bedrock.creative.BedrockCreativeCatalog;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.raphimc.viabedrock.api.model.NativeContainerItems;

/** Logical container items, decoded with the same component patch format as ordinary menu contents. */
public record NativeContainerItemsPayload(NativeContainerItems message, List<ItemStack> stacks) implements CustomPacketPayload {
    public static final Type<NativeContainerItemsPayload> TYPE = new Type<>(Identifier.parse(NativeContainerItems.CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, NativeContainerItemsPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> NativeContainerItems.TYPE.write(buffer, payload.message),
            buffer -> {
                final var message = NativeContainerItems.TYPE.read(buffer);
                final List<ItemStack> stacks = new ArrayList<>(message.entries().size());
                for (final var entry : message.entries())
                    stacks.add(entry.item() == null ? ItemStack.EMPTY : BedrockCreativeCatalog.decodeFrom(entry.item(), buffer));
                return new NativeContainerItemsPayload(message, stacks);
            });

    public NativeContainerItemsPayload {
        stacks = List.copyOf(stacks);
        if (stacks.size() != message.entries().size()) throw new IllegalArgumentException("Native container item count differs");
    }

    @Override
    public Type<NativeContainerItemsPayload> type() {
        return TYPE;
    }
}
