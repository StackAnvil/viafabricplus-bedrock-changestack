/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.viaversion.viafabricplus.bedrock.appearance.BedrockCatAnimation;
import com.viaversion.viafabricplus.bedrock.injection.access.IBedrockCatAnimation;
import com.viaversion.viafabricplus.bedrock.render.BedrockActorState;
import net.minecraft.world.entity.animal.feline.Cat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Cat.class)
public abstract class MixinBedrockCatAnimation implements IBedrockCatAnimation {
    @Unique
    private final BedrockCatAnimation bedrock$catAnimation = new BedrockCatAnimation();

    @Override
    public BedrockCatAnimation bedrock$catAnimation() { return this.bedrock$catAnimation; }

    @Inject(method = "tick", at = @At("TAIL"))
    private void bedrock$tickNativeVariables(final CallbackInfo ci) {
        this.bedrock$catAnimation.tick(BedrockActorState.state(((Cat) (Object) this).getUUID()));
    }
}
