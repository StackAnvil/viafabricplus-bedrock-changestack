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

package com.viaversion.viafabricplus.bedrock.appearance;

import com.viaversion.viafabricplus.bedrock.render.BedrockPlayerSkins;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.raphimc.viabedrock.api.model.NativeAnimationControllers;
import net.raphimc.viabedrock.api.resourcepack.NativeActorLibrary;
import net.raphimc.viabedrock.protocol.model.ActorAnimationCommand;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

final class BedrockPlayerCommandResourcesTest {
    @Test
    void loadsNativeGraphWithoutServerOverridesAndRetainsCommandsAcrossLookups() throws Exception {
        final var packs = packs(false);
        final var result = resources(packs);
        assertNotNull(result);
        assertEquals(false, value(result, "override"));
        assertSame(result, resources(packs));
        final var graph = (BedrockActorAnimation) value(result, "graph");
        final var commands = new NativeAnimationControllers();
        commands.apply(new ActorAnimationCommand("pose", "default", "0", 1, "slot", 0));
        final var playback = graph.playback();
        playback.commands(commands);
        assertEquals(17, playback.sample(0, new BedrockActorAnimation.Frame(Map.of(), Map.of())).get("arm").rotation().x());
        final var server = resources(packs(true));
        assertEquals(true, value(server, "override"));
        assertNotSame(result, server);
        assertEquals(false, value(resources(packs(false)), "override"));
    }

    private static BedrockEntityResources.Definition packs(final boolean server) throws Exception {
        final var files = Map.of(
                "manifest.json", """
                        {"format_version":2,"header":{"name":"fixture","description":"fixture",
                         "uuid":"00000000-0000-0000-0000-000000000001","version":[1,0,0]},
                         "modules":[{"type":"resources","uuid":"00000000-0000-0000-0000-000000000002","version":[1,0,0]}]}
                        """.getBytes(StandardCharsets.UTF_8),
                "entity/player.json", """
                        {"minecraft:client_entity":{"description":{"identifier":"minecraft:player","animations":{"pose":"animation.pose"}}}}
                        """.getBytes(StandardCharsets.UTF_8),
                "animations/player.json", """
                        {"animations":{"animation.pose":{"loop":true,"bones":{"arm":{"rotation":[17,0,0]}}}}}
                        """.getBytes(StandardCharsets.UTF_8));
        final Map<String, byte[]> builtinFiles = new LinkedHashMap<>();
        files.forEach((path, bytes) -> builtinFiles.put("library/vanilla/" + path, bytes));
        return BedrockEntityResources.merge(BedrockResourceLibrary.read(builtinFiles),
                server ? List.of(new NativeActorLibrary.Layer(true, files)) : List.of(), "minecraft:player");
    }

    private static Object resources(final BedrockEntityResources.Definition packs) throws Exception {
        final var method = BedrockPlayerSkins.class.getDeclaredMethod("serverResources", BedrockEntityResources.Definition.class);
        method.setAccessible(true);
        return method.invoke(null, packs);
    }

    private static Object value(final Object record, final String name) throws Exception {
        final var method = record.getClass().getDeclaredMethod(name);
        method.setAccessible(true);
        return method.invoke(record);
    }
}
