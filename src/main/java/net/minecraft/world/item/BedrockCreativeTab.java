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

package net.minecraft.world.item;

import com.viaversion.viafabricplus.ViaFabricPlus;
import com.viaversion.viafabricplus.bedrock.creative.BedrockCreativeCatalog;
import com.viaversion.viaversion.api.connection.UserConnection;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.raphimc.viabedrock.protocol.model.CreativeCatalog;
import net.raphimc.viabedrock.protocol.rewriter.ItemRewriter;

/** Bridges the protected creative tab display API in Minecraft's own package. */
public final class BedrockCreativeTab {

    private BedrockCreativeTab() {
    }

    public static void accept(final Object output, final ItemStack stack, final Object visibility) {
        ((CreativeModeTab.Output) output).accept(stack, (CreativeModeTab.TabVisibility) visibility);
    }

    public static void register(final Registry<CreativeModeTab> registry) {
        final CreativeModeTab tab = CreativeModeTab.builder(CreativeModeTab.Row.TOP, 7)
            .title(Component.translatable("itemGroup.viafabricplus.bedrock"))
            .icon(() -> new ItemStack(Items.BEDROCK))
            .displayItems((parameters, output) -> {
                final UserConnection connection = ViaFabricPlus.api().userConnection();
                final ItemRewriter rewriter = connection != null ? connection.get(ItemRewriter.class) : null;
                if (rewriter == null) {
                    return;
                }
                for (final CreativeCatalog.Entry entry : rewriter.creativeCatalog().entries()) {
                    if (entry.bedrockOnly()) {
                        output.accept(BedrockCreativeCatalog.toNative(entry));
                    }
                }
            })
            .build();
        Registry.register(registry,
            ResourceKey.create(Registries.CREATIVE_MODE_TAB,
                Identifier.fromNamespaceAndPath("viafabricplus-bedrock", "bedrock")), tab);
    }
}
