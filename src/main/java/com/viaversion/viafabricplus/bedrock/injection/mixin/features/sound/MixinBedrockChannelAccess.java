/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.sound;

import com.viaversion.viafabricplus.bedrock.injection.access.IBedrockChannelAccess;
import net.minecraft.client.sounds.ChannelAccess;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import java.util.Set;
import java.util.concurrent.Executor;

@Mixin(ChannelAccess.class)
public abstract class MixinBedrockChannelAccess implements IBedrockChannelAccess {
    @Shadow @Final private Set<ChannelAccess.ChannelHandle> channels;
    @Shadow @Final private Executor executor;

    @Override
    public void viaFabricPlusBedrock$release(final ChannelAccess.ChannelHandle handle, final Runnable cleanup) {
        this.executor.execute(() -> {
            try {
                if (this.channels.remove(handle)) handle.release();
            } finally {
                cleanup.run();
            }
        });
    }
}
