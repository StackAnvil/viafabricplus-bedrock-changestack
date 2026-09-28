/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/florianreuth/viafabricplus-bedrock
 * Copyright (C) 2023-2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.viaversion.viafabricplus.bedrock.injection.mixin.core.connection;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.viaversion.viafabricplus.bedrock.ViaFabricPlusBedrock;
import com.viaversion.viafabricplus.bedrock.lan.NetherNetConnectResponse;
import io.netty.bootstrap.AbstractBootstrap;
import io.netty.bootstrap.Bootstrap;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelOption;
import io.netty.channel.FixedRecvByteBufAllocator;
import java.net.InetSocketAddress;
import org.cloudburstmc.netty.channel.nethernet.signaling.NetherNetDiscovery;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = NetherNetDiscovery.class, remap = false)
public abstract class MixinNetherNetDiscovery {

    @WrapOperation(method = {"bind(I)V", "bind(Ljava/net/InetSocketAddress;)V"},
        at = @At(value = "INVOKE", target = "Lio/netty/bootstrap/Bootstrap;handler(Lio/netty/channel/ChannelHandler;)Lio/netty/bootstrap/AbstractBootstrap;"))
    private AbstractBootstrap<?, ?> receiveCompleteLanSignals(final Bootstrap bootstrap, final ChannelHandler handler,
                                                                final Operation<AbstractBootstrap<?, ?>> original) {
        bootstrap.option(ChannelOption.RCVBUF_ALLOCATOR, new FixedRecvByteBufAllocator(65_535));
        return original.call(bootstrap, handler);
    }

    @Inject(method = "handleMessage", at = @At("HEAD"))
    private void repairIncompleteConnectResponse(final ByteBuf packet, final long senderId,
                                                 final InetSocketAddress sender, final CallbackInfo ci) {
        final int addedBytes = NetherNetConnectResponse.repairLength(packet);
        if (addedBytes > 0) {
            ViaFabricPlusBedrock.impl().logger().warn("Repaired NetherNet LAN response with {} uncounted SDP bytes", addedBytes);
        }
    }

}
