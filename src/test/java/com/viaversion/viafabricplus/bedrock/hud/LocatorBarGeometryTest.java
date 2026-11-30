/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.hud;

import com.viaversion.viafabricplus.bedrock.screen.ui.NativeUiLayout;
import java.util.List;
import net.raphimc.viabedrock.api.resourcepack.ResourcePack;
import net.raphimc.viabedrock.api.resourcepack.content.InMemoryContent;
import net.raphimc.viabedrock.api.resourcepack.ui.JsonUiProgram;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

final class LocatorBarGeometryTest {
    @Test
    void acceptedHudControlsMoveResizeAndHideTheLocator() {
        final var pack = new InMemoryContent();
        pack.putString("manifest.json", """
                {"format_version":2,"header":{"name":"test","uuid":"00000000-0000-0000-0000-000000000001",
                "version":[1,0,0]}}
                """);
        pack.putString("ui/hud_screen.json", """
                {"namespace":"hud","exp_progress_bar_and_hotbar":{"type":"panel","size":[200,30],
                "anchor_from":"bottom_middle","anchor_to":"bottom_middle","controls":[
                {"locator_bar":{"type":"custom","renderer":"locator_bar","size":[150,6],
                "anchor_from":"top_left","anchor_to":"top_left","offset":[10,3],"alpha":0.35,
                "bindings":[{"binding_name":"#is_spectator_mode","binding_name_override":"#visible"}]}}]}}
                """);
        final var program = new JsonUiProgram(List.of(new ResourcePack(pack)), ignored -> true, key -> key);
        final var geometry = new LocatorBarGeometry();
        final var visible = geometry.geometry(program, true, 320, 180);
        assertEquals(new NativeUiLayout.Rect(70, 141, 150, 6), visible.bounds());
        assertEquals(0.35F, visible.alpha(), 0.0001F);
        assertEquals(0, geometry.geometry(program, false, 320, 180).bounds().width());
        final var fallback = geometry.geometry(null, false, 320, 180);
        assertEquals(new NativeUiLayout.Rect(69, 150, 182, 5), fallback.bounds());
        assertEquals(1F, fallback.alpha(), 0F);
    }
}
