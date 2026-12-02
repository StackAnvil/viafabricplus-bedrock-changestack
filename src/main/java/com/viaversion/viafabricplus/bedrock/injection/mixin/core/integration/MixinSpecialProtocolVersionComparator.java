/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.core.integration;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.viaversion.viaversion.api.protocol.version.ProtocolVersion;
import com.viaversion.viaversion.protocol.SpecialProtocolVersion;
import java.util.Comparator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * Keeps the first comparator a special version returns, as ViaVersion#5168 does. The Bedrock target is a special
 * version, and ViaFabricPlus compares the target version for every glyph and {@code Mth.sin} call, so each comparison
 * otherwise captured a new comparator. The comparator only reads final fields, so a racing first call is harmless.
 */
@Mixin(value = SpecialProtocolVersion.class, remap = false)
public abstract class MixinSpecialProtocolVersionComparator {

    @Unique
    private Comparator<ProtocolVersion> stackanvil$comparator;

    @WrapMethod(method = "customComparator", require = 0)
    private Comparator<ProtocolVersion> keepComparator(final Operation<Comparator<ProtocolVersion>> original) {
        Comparator<ProtocolVersion> comparator = this.stackanvil$comparator;
        if (comparator == null) {
            comparator = original.call();
            this.stackanvil$comparator = comparator;
        }
        return comparator;
    }

}
