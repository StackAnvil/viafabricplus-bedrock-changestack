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

package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.viaversion.viafabricplus.bedrock.appearance.BedrockActorQueries;
import com.viaversion.viafabricplus.bedrock.render.BedrockActorState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.world.entity.EntityEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class MixinActorVibration {

    @Inject(method = "handleEntityEvent", at = @At("RETURN"))
    private void recordVibration(final ClientboundEntityEventPacket packet, final CallbackInfo ci) {
        if (packet.getEventId() != EntityEvent.TENDRILS_SHIVER) return;
        final Minecraft client = Minecraft.getInstance();
        if (client.getConnection() != (Object) this || client.level == null) return;
        final var actor = packet.getEntity(client.level);
        if (actor == null) return;
        final var state = BedrockActorState.state(actor.getUUID());
        if (state != null) BedrockActorQueries.vibrationDetected(actor, state);
    }
}
