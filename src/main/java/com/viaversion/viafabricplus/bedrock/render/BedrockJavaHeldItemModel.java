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

import java.util.List;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.raphimc.viabedrock.api.util.StringUtil;

/**
 * Selects an inventory icon or a vanilla first-person model without replacing the equipped model.
 *
 * <p>A converted attachable model only scales the native geometry into the item box. It has none of the native hand
 * placement, so with the Java hand an offhand shield covered the left of the screen and a trident stood across the
 * right. Custom items still need their converted geometry when the native renderer cannot bind it. Only slots use
 * the separate icon supplied by the network item registry after pack conversion.</p>
 */
public final class BedrockJavaHeldItemModel {
    private BedrockJavaHeldItemModel() {}

    public static Identifier select(final Identifier model, final Identifier item, final Identifier javaModel,
                                    final ItemDisplayContext context, final List<String> selectors) {
        if (model == null || !model.getNamespace().equals("viabedrock") || !model.getPath().startsWith("attachables/")) return model;
        if (context == ItemDisplayContext.GUI && selectors.size() == 2 && selectors.getFirst().equals("default")
                && selectors.get(1).startsWith("viabedrock:item_textures/")) {
            final Identifier icon = Identifier.tryParse(selectors.get(1));
            if (icon != null) return icon;
        }
        if (javaModel == null || !context.firstPerson()) return model;
        return model.getPath().equals("attachables/" + StringUtil.makeIdentifierValueSafe(item.toString())) ? javaModel : model;
    }
}
