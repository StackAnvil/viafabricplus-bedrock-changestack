package com.viaversion.viafabricplus.bedrock.render;

import com.viaversion.viafabricplus.bedrock.appearance.BedrockPlayerControllers;
import java.util.List;
import java.util.Map;
import org.cube.converter.data.bedrock.BedrockEntityData;
import org.cube.converter.data.bedrock.controller.BedrockRenderController;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

final class BedrockHeldGlintMaterialsTest {
    @Test
    void followsEnchantmentChangesInTheSameItemControllerAndKeepsTextureOrder() throws Exception {
        final String primary = "textures/base", secondary = "textures/enchanted";
        final var entity = new BedrockEntityData("test:held", new BedrockEntityData.Scripts(List.of(), List.of(),
                new BedrockEntityData.Scripts.Scale("1", "1", "1", "1"), List.of()),
                List.of(new BedrockEntityData.RenderController("test:item", "")),
                Map.of("default", "entity_alphatest", "enchanted", "entity_alphatest_glint"), Map.of(),
                Map.of("default", primary, "enchanted", secondary), Map.of("default", "geometry.item"));
        final var controller = new BedrockRenderController("test:item", List.of(new BedrockRenderController.MaterialAssignment(
                "*", "variable.is_patterned ? (variable.is_enchanted ? material.pattern_enchanted : material.pattern) : (variable.is_enchanted ? material.enchanted : material.default)")), "geometry.default",
                List.of("texture.default", "texture.enchanted"), List.of(), List.of(), List.of(), false, "1",
                BedrockRenderController.UvAnimation.IDENTITY, List.of());
        final var renderer = new BedrockPlayerControllers(entity, Map.of(controller.identifier(), controller));
        final var materials = BedrockActorMaterialDefinitions.read(List.of());
        int frame = 0;
        for (final float enchanted : new float[] {0, 1, 1, 0}) {
            final var selected = renderer.select(frame++, Map.of(), Map.of(), Map.of("is_enchanted", enchanted, "is_patterned", 0F),
                    Map.of("is_first_person", 1F, "item_slot", "off_hand")).surfaces().getFirst();
            assertEquals(primary, selected.textures().getFirst());
            assertEquals(secondary, selected.textures().get(1));
            final var material = materials.heldItemMaterial(selected.materials().get("*")).orElseThrow();
            assertEquals(enchanted != 0, material.glint());
            assertEquals(enchanted == 0 ? 1 : 2, material.textureCount());
            assertEquals(enchanted == 0, materials.material(selected.materials().get("*")).isPresent());
        }
    }
}
