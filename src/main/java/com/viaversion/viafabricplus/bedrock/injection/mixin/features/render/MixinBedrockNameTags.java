/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.viaversion.viafabricplus.ViaFabricPlus;
import com.viaversion.viafabricplus.bedrock.render.BedrockNameTags;
import com.viaversion.viafabricplus.bedrock.render.BedrockNameTagAnchors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import net.raphimc.viabedrock.api.BedrockProtocolVersion;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(SubmitNodeCollection.class)
public abstract class MixinBedrockNameTags {
    @WrapMethod(method = "submitNameTag")
    private void renderServerNameLines(final PoseStack poses, final @Nullable Vec3 attachment,
                                      final int offset, final Component name, final boolean seeThrough,
                                      final int light, final CameraRenderState camera, final Operation<Void> original) {
        if (!BedrockNameTagAnchors.enabled(ViaFabricPlus.api().targetVersion().equals(BedrockProtocolVersion.BEDROCK_LATEST))
                || !name.getString().contains("\n")) {
            original.call(poses, attachment, offset, name, seeThrough, light, camera);
            return;
        }
        for (final var line : BedrockNameTags.layout(name, Minecraft.getInstance().font.lineHeight, offset)) {
            if (!line.text().getString().isEmpty()) {
                original.call(poses, attachment, line.baseline(), line.text(), seeThrough, light, camera);
            }
        }
    }
}
