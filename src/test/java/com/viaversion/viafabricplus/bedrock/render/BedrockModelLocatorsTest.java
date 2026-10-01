package com.viaversion.viafabricplus.bedrock.render;

import static org.junit.jupiter.api.Assertions.*;

import com.viaversion.viaversion.libs.gson.JsonArray;
import com.viaversion.viaversion.libs.gson.JsonObject;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockBoneAnimation;
import org.cube.converter.model.impl.bedrock.BedrockGeometryModel;
import org.junit.jupiter.api.Test;

import java.util.Map;

final class BedrockModelLocatorsTest {
    @Test
    void tracksBoneTransformsAndCanDiscardInheritedScale() {
        final JsonObject document = new JsonObject(), geometry = new JsonObject(), description = new JsonObject();
        description.addProperty("identifier", "geometry.test"); description.addProperty("texture_width", 64); description.addProperty("texture_height", 64);
        geometry.add("description", description);
        final JsonArray bones = new JsonArray();
        final JsonObject root = bone("root", 0, 0, 0), hand = bone("hand", 0, 16, 0);
        hand.addProperty("parent", "root");
        final JsonObject locators = new JsonObject(); locators.add("tip", vector(4, 16, 0));
        final JsonObject unscaled = new JsonObject(); unscaled.add("offset", vector(4, 16, 0)); unscaled.addProperty("ignore_inherited_scale", true); locators.add("fixed", unscaled); hand.add("locators", locators);
        bones.add(root); bones.add(hand); geometry.add("bones", bones);
        final JsonArray geometries = new JsonArray(); geometries.add(geometry); document.add("minecraft:geometry", geometries);
        final var parsed = BedrockModelLocators.read(document, description.get("identifier").getAsString());
        final var model = BedrockGeometry.animatedModel(BedrockGeometryModel.fromJson(document).getFirst(), Map.of());
        assertEquals(4, model.locator(parsed.get("tip")).x, .00001F);
        assertEquals(8, model.locator(parsed.get("tip")).y, .00001F);
        final var zero = new BedrockBoneAnimation.Vector(0, 0, 0);
        model.pose(Map.of("hand", new BedrockBoneAnimation.Transform(zero,
                new BedrockBoneAnimation.Vector(0, 0, 90), new BedrockBoneAnimation.Vector(2, 2, 2), false)));
        assertEquals(16, model.locator(parsed.get("tip")).y, .00001F);
        assertEquals(12, model.locator(parsed.get("fixed")).y, .00001F);
        final var world = model.worldLocator(parsed.get("tip"), new net.minecraft.world.phys.Vec3(10, 20, 30), 180);
        assertEquals(20.5F, world.m31(), .00001F);
        final var direction = world.transformDirection(new org.joml.Vector3f(1, 0, 0));
        assertEquals(0, direction.x, .00001F);
        assertEquals(2, direction.y, .00001F);
        assertEquals(0, direction.z, .00001F);
        final var unscaledDirection = model.worldLocator(parsed.get("fixed"), net.minecraft.world.phys.Vec3.ZERO, 180)
                .transformDirection(new org.joml.Vector3f(1, 0, 0));
        assertEquals(1, unscaledDirection.y, .00001F);
        model.pose(Map.of());
        assertEquals(8, model.locator(parsed.get("tip")).y, .00001F);
        assertThrows(UnsupportedOperationException.class, () -> parsed.clear());
    }

    private static JsonObject bone(final String name, final float x, final float y, final float z) {
        final JsonObject bone = new JsonObject(); bone.addProperty("name", name); bone.add("pivot", vector(x, y, z)); bone.add("rotation", vector(0, 0, 0)); return bone;
    }

    private static JsonArray vector(final float x, final float y, final float z) {
        final JsonArray vector = new JsonArray(); vector.add(x); vector.add(y); vector.add(z); return vector;
    }
}
