/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2021-2026 the original authors
 *                         - Florian Reuth <git@florianreuth.de>
 *                         - RK_01/RaphiMC
 * Copyright (C) 2023-2026 ViaVersion and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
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
