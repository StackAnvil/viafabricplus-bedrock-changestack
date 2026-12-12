/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/florianreuth/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.block;

import com.mojang.logging.LogUtils;
import com.viaversion.viafabricplus.bedrock.block.BedrockCarrierBlock;
import com.viaversion.viafabricplus.bedrock.block.BedrockCarrierSelectors;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelDispatcher;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Resolves carrier block variants through a value index. Other blocks keep Java's per-state search. */
@Mixin(BlockStateModelDispatcher.SimpleModelSelectors.class)
public abstract class MixinCarrierBlockSelectors {
    @Unique
    private static final Logger LOGGER = LogUtils.getLogger();

    @Inject(method = "instantiate", at = @At("HEAD"), cancellable = true)
    private void indexCarrierStates(final StateDefinition<Block, BlockState> definition, final Supplier<String> source,
                                    final BiConsumer<BlockState, BlockStateModel.UnbakedRoot> output, final CallbackInfo ci) {
        if (!(definition.getOwner() instanceof BedrockCarrierBlock)) {
            return;
        }
        ci.cancel();
        final BedrockCarrierSelectors selectors = new BedrockCarrierSelectors(definition);
        ((BlockStateModelDispatcher.SimpleModelSelectors) (Object) this).models().forEach((selector, model) -> {
            try {
                final BlockStateModel.UnbakedRoot root = model.asRoot();
                selectors.forEachMatch(selector, state -> output.accept(state, root));
            } catch (final Exception e) {
                LOGGER.warn("Exception loading blockstate definition: '{}' for variant: '{}'", source.get(), selector);
            }
        });
    }
}
