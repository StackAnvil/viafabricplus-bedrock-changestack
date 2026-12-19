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

import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.cube.converter.data.bedrock.BedrockEntityData;
import org.cube.converter.data.bedrock.controller.BedrockRenderController;
import org.cube.converter.parser.bedrock.controller.BedrockControllerParser;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class BedrockActorRenderSelectionTest {
    @Test
    void evaluatesEveryMaterialDeclarationBeforeLaterDrawExpressions() throws Exception {
        final var entity = new BedrockEntityData("minecraft:player",
                new BedrockEntityData.Scripts(List.of(), List.of("v.trace=0;"),
                        new BedrockEntityData.Scripts.Scale("1", "1", "1", "1"), List.of()),
                List.of(new BedrockEntityData.RenderController("controller.render.actor", "")),
                Map.of("base", "entity_alphatest", "glow", "entity_emissive_alpha"), Map.of(),
                Map.of("default", "textures/custom"), Map.of("default", "geometry.custom"));
        final var controller = BedrockControllerParser.parse("""
                {"render_controllers":{"controller.render.actor":{
                    "geometry":"Geometry.default","textures":["Texture.default"],
                    "materials":[
                        {"*":"v.trace=v.trace*10+1;return Material.base;"},
                        {"Arm*":"v.trace=v.trace*10+2;return Material.glow;"},
                        {"*":"v.trace=v.trace*10+3;return Material.base;"}],
                    "light_color_multiplier":"v.trace"}}}
                """).getFirst();
        final var selection = new BedrockPlayerControllers(entity, Map.of(controller.identifier(), controller));
        final var surface = selection.select(0, Map.of(), Map.of(), Map.of()).surfaces().getFirst();
        assertEquals(123F, surface.lightMultiplier());
        assertEquals(List.of("Arm*", "*"), List.copyOf(surface.materials().keySet()));
        assertEquals("entity_emissive_alpha", surface.materials().get("Arm*"));
        assertThrows(UnsupportedOperationException.class, () -> surface.materials().clear());
        assertEquals("entity_alphatest", surface.materials().get("*"));
    }

    @Test
    void secondarySamplersPreserveExpressionsWithoutDrawingOrChangingBodyVisibility() throws Exception {
        final var entity = new BedrockEntityData("minecraft:player",
                new BedrockEntityData.Scripts(List.of(), List.of("v.counter=0;"),
                        new BedrockEntityData.Scripts.Scale("1", "1", "1", "1"), List.of()),
                List.of(new BedrockEntityData.RenderController("first", ""),
                        new BedrockEntityData.RenderController("second", "v.counter==1")),
                Map.of("default", "entity_alphatest"), Map.of(),
                Map.of("default", "textures/entity/steve", "custom", "textures/custom"),
                Map.of("default", "geometry.humanoid.custom"));
        final var first = new BedrockRenderController("first", List.of(new BedrockRenderController.MaterialAssignment("*", "Material.default")),
                "Geometry.default", List.of("q.property('body') ? Texture.default : Texture.custom",
                        "v.counter=v.counter+1;return Texture.default;"), List.of(), List.of(), List.of(),
                false, "1", BedrockRenderController.UvAnimation.IDENTITY);
        final var second = new BedrockRenderController("second", List.of(new BedrockRenderController.MaterialAssignment("*", "Material.default")),
                "Geometry.default", List.of("Texture.custom"), List.of(), List.of(), List.of(),
                false, "v.counter", BedrockRenderController.UvAnimation.IDENTITY);
        final var selection = new BedrockPlayerControllers(entity, Map.of("first", first, "second", second));
        final var custom = selection.select(0, Map.of("body", false), Map.of(), Map.of());
        assertFalse(custom.bodyVisible());
        assertEquals(2, custom.surfaces().size());
        assertTrue(custom.surfaces().stream().noneMatch(BedrockPlayerControllers.Surface::nativeBody));
        assertEquals(1F, custom.surfaces().getLast().lightMultiplier());
        final var body = selection.select(1, Map.of("body", true), Map.of(), Map.of());
        assertTrue(body.bodyVisible());
        assertEquals(1, body.surfaces().size());
        assertEquals(1F, body.surfaces().getFirst().lightMultiplier());
    }

    @Test
    void selectsAllSurfacesAfterAnimationAndScaleInAnIndependentPerspective() throws Exception {
        final var definition = JsonParser.parseString("""
                {"minecraft:client_entity":{"description":{"identifier":"minecraft:player",
                 "animations":{"pose":"controller.pose"},
                 "scripts":{"initialize":["v.counter=0;"],
                 "pre_animation":["v.counter=v.counter+1;v.view=c.is_first_person;"],
                 "scale":"v.counter=v.counter+10;return 0.9375;","animate":["pose"]}}}}
                """).getAsJsonObject();
        final var controllers = JsonParser.parseString("""
                {"animation_controllers":{"controller.pose":{"states":{"default":{
                 "on_entry":["v.pick=1;"]}}}}}
                """).getAsJsonObject();
        final var graph = BedrockActorAnimation.read(BedrockResourceLibrary.read(Map.of(
                "library/vanilla/entity/player.entity.json", definition.toString().getBytes(StandardCharsets.UTF_8),
                "library/vanilla/animation_controllers/pose.json", controllers.toString().getBytes(StandardCharsets.UTF_8))), BedrockClassicOptions.EMPTY);
        final var entity = new BedrockEntityData("minecraft:player",
                new BedrockEntityData.Scripts(List.of("v.counter=999;"), List.of("v.pick=0;"),
                        new BedrockEntityData.Scripts.Scale("1", "1", "1", "1"), List.of()),
                List.of(new BedrockEntityData.RenderController("controller.hands", "v.view && v.counter==11"),
                        new BedrockEntityData.RenderController("controller.body", "!v.view")),
                Map.of("default", "entity_alphatest"), Map.of(), Map.of("default", "textures/entity/steve"),
                Map.of("default", "geometry.humanoid.custom", "hands", "geometry.hands"));
        final var handsController = new BedrockRenderController("controller.hands", List.of(new BedrockRenderController.MaterialAssignment("*", "Material.default")),
                "Array.models[v.pick]", List.of("Texture.default", "Texture.default"), List.of(), List.of(),
                List.of(new BedrockRenderController.Array("Array.models", List.of("Geometry.default", "Geometry.hands"))),
                true, "v.counter/11", new BedrockRenderController.UvAnimation("v.pick/4", "0", "0.5", "1"),
                List.of(new BedrockRenderController.BoneVisibility("*", "0"), new BedrockRenderController.BoneVisibility("right*", "v.view")));
        final var bodyController = new BedrockRenderController("controller.body", List.of(new BedrockRenderController.MaterialAssignment("*", "Material.default")),
                "Geometry.default", List.of("Texture.default"), List.of(), List.of(), List.of(), false, "1", BedrockRenderController.UvAnimation.IDENTITY);
        final var selection = new BedrockPlayerControllers(entity, Map.of("controller.hands", handsController, "controller.body", bodyController));
        final var body = graph.playback();
        final var hands = body.fork();
        body.sample(0, new BedrockActorAnimation.Frame(Map.of(), Map.of(), Map.of("is_first_person", 0)));
        hands.sample(0, new BedrockActorAnimation.Frame(Map.of(), Map.of(), Map.of("is_first_person", 1)));
        hands.scale();
        final var draws = hands.renderControllers(selection);
        assertFalse(draws.bodyVisible());
        assertEquals(1, draws.surfaces().size());
        final var surface = draws.surfaces().getFirst();
        assertEquals(2, surface.textures().size());
        assertThrows(UnsupportedOperationException.class, () -> surface.textures().clear());
        assertEquals("geometry.hands", surface.geometry());
        assertTrue(surface.ignoreLighting());
        assertEquals(1F, surface.lightMultiplier());
        assertEquals(new BedrockPlayerControllers.Uv(.25F, 0, .5F, 1), surface.uv());
        assertTrue(surface.visibility().get(1).visible());
        assertTrue(surface.visibility().get(1).matches("rightArm"));
        assertEquals(draws, hands.renderControllers(selection));
        final var original = body.renderControllers(selection);
        assertTrue(original.bodyVisible());
        assertEquals(1, original.surfaces().size());
        assertTrue(original.surfaces().getFirst().nativeBody());
        assertEquals(draws, hands.renderControllers(selection));
    }
}
