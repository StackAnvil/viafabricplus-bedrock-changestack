/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.compat.iris;

import com.viaversion.viafabricplus.bedrock.render.compat.iris.BedrockIrisGlint;
import io.github.douira.glsl_transformer.ast.node.TranslationUnit;
import io.github.douira.glsl_transformer.ast.query.Root;
import io.github.douira.glsl_transformer.ast.transform.ASTParser;
import net.irisshaders.iris.pipeline.transform.parameter.Parameters;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.pipeline.transform.transformer.GlintTransformer", remap = false)
public abstract class MixinIrisGlintTransform {
    @Inject(method = "transform", at = @At("RETURN"))
    private static void viaFabricPlusBedrock$glint(final ASTParser parser, final TranslationUnit tree, final Root root,
                                     final Parameters parameters, final CallbackInfo ci) {
        BedrockIrisGlint.transform(parser, tree, parameters);
    }
}
