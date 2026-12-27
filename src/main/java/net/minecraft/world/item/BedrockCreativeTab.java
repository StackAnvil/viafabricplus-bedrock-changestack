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

import com.mojang.logging.LogUtils;
import com.viaversion.viafabricplus.ViaFabricPlus;
import com.viaversion.viafabricplus.bedrock.creative.BedrockCreativeCatalog;
import com.viaversion.viaversion.api.connection.UserConnection;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab.TabVisibility;
import net.raphimc.viabedrock.protocol.model.CreativeCatalog;
import net.raphimc.viabedrock.protocol.rewriter.ItemRewriter;
import org.slf4j.Logger;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Bridges the protected creative tab display API in Minecraft's own package. */
public final class BedrockCreativeTab {

    private static final Logger LOGGER = LogUtils.getLogger();

    private final Map<Integer, List<CreativeCatalog.Entry>> entries;
    private final Set<Integer> category = new HashSet<>();
    private final Set<Integer> search = new HashSet<>();

    public BedrockCreativeTab(final Map<Integer, List<CreativeCatalog.Entry>> entries) {
        this.entries = entries;
    }

    /** Java can publish the category and search entries for the same item in separate passes. */
    public void accept(final Object output, final int javaItemId, final Object visibility) {
        for (final CreativeCatalog.Entry entry : this.entries.getOrDefault(javaItemId, List.of())) {
            final boolean inCategory = visibility != TabVisibility.SEARCH_TAB_ONLY && this.category.add(entry.netId());
            final boolean inSearch = visibility != TabVisibility.PARENT_TAB_ONLY && this.search.add(entry.netId());
            if (!inCategory && !inSearch) continue;

            final TabVisibility remaining = inCategory && inSearch ? TabVisibility.PARENT_AND_SEARCH_TABS
                : inCategory ? TabVisibility.PARENT_TAB_ONLY : TabVisibility.SEARCH_TAB_ONLY;
            display((CreativeModeTab.Output) output, entry, remaining);
        }
    }

    private static void display(final CreativeModeTab.Output output, final CreativeCatalog.Entry entry, final TabVisibility visibility) {
        final ItemStack stack;
        try {
            stack = BedrockCreativeCatalog.toNative(entry);
        } catch (final IllegalArgumentException invalid) {
            LOGGER.warn("Skipping creative entry {} because Java could not decode its item", entry.netId(), invalid);
            return;
        }
        if (!stack.isEmpty()) output.accept(stack, visibility);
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
                        display(output, entry, TabVisibility.PARENT_AND_SEARCH_TABS);
                    }
                }
            })
            .build();
        Registry.register(registry,
            ResourceKey.create(Registries.CREATIVE_MODE_TAB,
                Identifier.fromNamespaceAndPath("viafabricplus-bedrock", "bedrock")), tab);
    }
}
