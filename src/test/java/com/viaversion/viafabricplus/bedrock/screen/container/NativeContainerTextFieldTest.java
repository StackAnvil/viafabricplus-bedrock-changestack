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

package com.viaversion.viafabricplus.bedrock.screen.container;

import com.viaversion.viaversion.libs.gson.JsonObject;
import com.viaversion.viaversion.libs.gson.JsonPrimitive;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import net.raphimc.viabedrock.api.resourcepack.ui.BundleTooltipUi;
import net.raphimc.viabedrock.api.resourcepack.ui.ContainerUi;
import net.raphimc.viabedrock.protocol.storage.ResourcePackStorage;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NativeContainerTextFieldTest {

    @Test
    void cartographyNameEditsShowInTheAuthoredLabelAndRefreshTheScene() {
        Assumptions.assumeTrue(ContainerUi.class.getResource("/assets/viabedrock/builtin_ui.zip") != null);
        final var ui = new ResourcePackStorage(List.of()).getContainerUi();
        final var kind = ContainerUi.Kind.CARTOGRAPHY;
        final var presentation = new NativeContainerPresentation(ui, kind, kind.initialData());
        final String[] name = {"Atlas"};
        presentation.textField(new NativeContainerPresentation.TextField() {
            @Override public String value() { return name[0]; }
            @Override public void edit(final String value) { name[0] = value; }
        });
        assertTrue(labels(presentation).contains("Atlas"));
        final long before = presentation.revision();
        presentation.textField().edit("North");
        assertNotEquals(before, presentation.revision());
        assertTrue(labels(presentation).contains("North"));
    }

    @Test
    void cartographyHelpOpensTheNavigationTopic() {
        Assumptions.assumeTrue(ContainerUi.class.getResource("/assets/viabedrock/builtin_ui.zip") != null);
        final var ui = new ResourcePackStorage(List.of()).getContainerUi();
        final var presentation = new NativeContainerPresentation(ui, ContainerUi.Kind.CARTOGRAPHY, List.of(0));
        presentation.openHelp();
        assertTrue(presentation.help().active());
        // The bundled program has no language files here, so the title keeps its key.
        assertEquals("howtoplay.encyclopedia.title: howtoplay.navigation", labels(presentation).getFirst());
        assertNull(new NativeContainerPresentation(ui, ContainerUi.Kind.GRINDSTONE, List.of()).help());
    }

    private static List<String> labels(final NativeContainerPresentation presentation) {
        final var slots = IntStream.range(0, 3 + 36)
                .mapToObj(slot -> new ContainerUi.Slot(slot, Map.of("#inventory_stack_count", new JsonPrimitive(0)))).toList();
        final var frame = presentation.resolve(7, "Cartography Table", slots, Map.of(), false, BundleTooltipUi.View.inactive());
        final List<String> labels = new ArrayList<>();
        collect(frame.scene().getAsJsonObject("root"), labels);
        return labels;
    }

    private static void collect(final JsonObject node, final List<String> labels) {
        if (node.has("text") && node.get("text").isJsonPrimitive()) labels.add(node.get("text").getAsString());
        if (node.has("children")) node.getAsJsonArray("children").forEach(child -> collect(child.getAsJsonObject(), labels));
    }
}
