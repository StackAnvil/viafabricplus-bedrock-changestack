/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.raphimc.viabedrock.api.util.StringUtil;

/**
 * Selects Java's own model for a vanilla item that Java draws in the first-person hand.
 *
 * <p>A converted attachable model only scales the native geometry into the item box. It has none of the native hand
 * placement, so with the Java hand an offhand shield covered the left of the screen and a trident stood across the
 * right. The native hand selects attachables from the native item identity and does not read this model. Inventory,
 * ground and frame contexts keep the converted model, which carries the native inventory icon. Native actors place
 * held items at their own arm bones in third-person contexts, which this does not change. An item drawn as another Java
 * item has no model of its own and keeps the converted one.</p>
 */
public final class BedrockJavaHeldItemModel {
    private BedrockJavaHeldItemModel() {}

    public static Identifier select(final Identifier model, final Identifier item, final Identifier javaModel,
                                    final ItemDisplayContext context) {
        if (model == null || javaModel == null || !context.firstPerson() || !model.getNamespace().equals("viabedrock")) return model;
        return model.getPath().equals("attachables/" + StringUtil.makeIdentifierValueSafe(item.toString())) ? javaModel : model;
    }
}
