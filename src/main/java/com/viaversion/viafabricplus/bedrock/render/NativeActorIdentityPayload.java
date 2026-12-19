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

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.raphimc.viabedrock.api.model.NativeActorMessage;

public record NativeActorIdentityPayload(NativeActorMessage message) implements CustomPacketPayload {
    public static final Type<NativeActorIdentityPayload> TYPE = new Type<>(Identifier.parse(NativeActorMessage.CURRENT_CHANNEL));
    public static final StreamCodec<RegistryFriendlyByteBuf, NativeActorIdentityPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> NativeActorMessage.CURRENT_TYPE.write(buffer, payload.message),
            buffer -> new NativeActorIdentityPayload(NativeActorMessage.CURRENT_TYPE.read(buffer)));

    @Override
    public Type<NativeActorIdentityPayload> type() {
        return TYPE;
    }
}
