/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.compat.iris;

import com.llamalad7.mixinextras.sugar.Local;
import com.viaversion.viafabricplus.bedrock.render.compat.iris.BedrockIrisSamplers;
import java.util.HashSet;
import java.util.Set;
import org.lwjgl.opengl.GL46C;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.At.Shift;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.gl.program.ProgramSamplers$Builder", remap = false)
public abstract class MixinIrisNativeSamplerReservation {
    @ModifyVariable(method = "<init>", at = @At(value = "INVOKE", target = "Ljava/lang/Object;<init>()V", shift = Shift.AFTER), argsOnly = true)
    private Set<Integer> bedrock$reserveSamplers(final Set<Integer> reserved, @Local(argsOnly = true) final int program) {
        final Set<Integer> result = new HashSet<>(reserved);
        BedrockIrisSamplers.EXTERNAL.forEach((name, unit) -> {
            if (GL46C.glGetUniformLocation(program, name) >= 0) result.add(unit);
        });
        return Set.copyOf(result);
    }
}
