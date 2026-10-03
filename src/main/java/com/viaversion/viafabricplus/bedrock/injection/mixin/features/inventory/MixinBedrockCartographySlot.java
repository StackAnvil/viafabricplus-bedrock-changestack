/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.inventory;

import com.viaversion.viafabricplus.bedrock.injection.access.IBedrockSlotPosition;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Slot.class)
public interface MixinBedrockCartographySlot extends IBedrockSlotPosition {
    @Mutable @Accessor("x")
    void viaFabricPlusBedrock$setX(int x);

    @Mutable @Accessor("y")
    void viaFabricPlusBedrock$setY(int y);
}
