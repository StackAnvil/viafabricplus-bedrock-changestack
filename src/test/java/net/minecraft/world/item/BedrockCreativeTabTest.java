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

import com.viaversion.viafabricplus.bedrock.creative.BedrockCreativeCatalog;
import net.minecraft.world.item.CreativeModeTab.TabVisibility;
import net.raphimc.viabedrock.protocol.model.CreativeCatalog;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;

final class BedrockCreativeTabTest {

    @Test
    void categoryBooksAlsoReachSearchExactlyOnce() {
        final var book = mock(CreativeCatalog.Entry.class);
        final var tab = new BedrockCreativeTab(Map.of(7, List.of(book)));
        final List<TabVisibility> shown = new ArrayList<>();
        final CreativeModeTab.Output output = (stack, visibility) -> shown.add(visibility);

        try (var catalog = mockStatic(BedrockCreativeCatalog.class)) {
            tab.accept(output, 7, TabVisibility.PARENT_TAB_ONLY);
            tab.accept(output, 7, TabVisibility.PARENT_AND_SEARCH_TABS);
            tab.accept(output, 7, TabVisibility.SEARCH_TAB_ONLY);
        }

        assertEquals(List.of(TabVisibility.PARENT_TAB_ONLY, TabVisibility.SEARCH_TAB_ONLY), shown);
    }
}
