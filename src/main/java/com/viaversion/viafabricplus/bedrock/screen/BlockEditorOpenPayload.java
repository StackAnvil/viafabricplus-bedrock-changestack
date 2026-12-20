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

package com.viaversion.viafabricplus.bedrock.screen;

import com.viaversion.viafabricplus.bedrock.input.BedrockInputPermissions;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.JigsawBlockEditScreen;
import net.minecraft.client.gui.screens.inventory.StructureBlockEditScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.entity.JigsawBlockEntity;
import net.minecraft.world.level.block.entity.StructureBlockEntity;
import net.raphimc.viabedrock.api.model.StructureBlockSettings;
import net.raphimc.viabedrock.protocol.data.enums.bedrock.generated.ContainerType;

public record BlockEditorOpenPayload(ContainerType editor, BlockPos position) implements CustomPacketPayload {
    private static final Type<BlockEditorOpenPayload> TYPE = new Type<>(Identifier.parse(StructureBlockSettings.OPEN_CHANNEL));
    private static final StreamCodec<RegistryFriendlyByteBuf, BlockEditorOpenPayload> CODEC = CustomPacketPayload.codec(
            (payload, buffer) -> {
                buffer.writeByte(payload.editor.getValue());
                buffer.writeBlockPos(payload.position);
            }, buffer -> new BlockEditorOpenPayload(ContainerType.getByValue(buffer.readByte()), buffer.readBlockPos()));

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC);
        ClientPlayConnectionEvents.INIT.register((listener, client) ->
                ClientPlayNetworking.registerReceiver(TYPE, (payload, context) -> {
                    if (context.client().getConnection() == listener) payload.open(context.client());
                }));
    }

    private void open(final Minecraft client) {
        // Local interaction can already have opened the editor. Keep any unsaved input.
        if (!BedrockInputPermissions.isBedrockConnection() || client.level == null || client.gui.screen() != null) return;
        final var block = client.level.getBlockEntity(this.position);
        if (this.editor == ContainerType.JIGSAW_EDITOR && block instanceof JigsawBlockEntity jigsaw) {
            client.gui.setScreen(new JigsawBlockEditScreen(jigsaw));
        } else if (this.editor == ContainerType.STRUCTURE_EDITOR && block instanceof StructureBlockEntity structure) {
            client.gui.setScreen(new StructureBlockEditScreen(structure));
        }
    }

    @Override
    public Type<BlockEditorOpenPayload> type() {
        return TYPE;
    }
}
