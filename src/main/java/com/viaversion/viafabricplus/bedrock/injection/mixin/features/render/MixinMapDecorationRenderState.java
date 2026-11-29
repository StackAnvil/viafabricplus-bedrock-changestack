/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.viaversion.viafabricplus.bedrock.appearance.BedrockMapIcons;
import com.viaversion.viafabricplus.bedrock.injection.access.IBedrockMapDecorationIcon;
import net.minecraft.client.renderer.state.MapRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(MapRenderState.MapDecorationRenderState.class)
public abstract class MixinMapDecorationRenderState implements IBedrockMapDecorationIcon {

    @Unique
    private BedrockMapIcons.Icon viaFabricPlusBedrock$icon;

    @Override
    public BedrockMapIcons.Icon viaFabricPlusBedrock$icon() {
        return this.viaFabricPlusBedrock$icon;
    }

    @Override
    public void viaFabricPlusBedrock$setIcon(final BedrockMapIcons.Icon icon) {
        this.viaFabricPlusBedrock$icon = icon;
    }

}
