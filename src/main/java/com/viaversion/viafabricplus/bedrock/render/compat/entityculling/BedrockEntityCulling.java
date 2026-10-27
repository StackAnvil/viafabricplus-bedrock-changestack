/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render.compat.entityculling;

import com.viaversion.viafabricplus.bedrock.render.BedrockActorOcclusion;
import dev.tr7zw.entityculling.EntityCullingModBase;
import dev.tr7zw.entityculling.access.Cullable;
import net.minecraft.world.entity.Entity;

/** Loaded only when EntityCulling is installed; its worker and render checks retain their normal policy. */
public final class BedrockEntityCulling {
    private BedrockEntityCulling() {}

    public static void register() {
        EntityCullingModBase.instance.addDynamicEntityWhitelist(BedrockActorOcclusion::ignoresOcclusion);
    }

    public static void show(final Entity entity) {
        if (entity instanceof Cullable cullable) cullable.setCulled(false);
    }
}
