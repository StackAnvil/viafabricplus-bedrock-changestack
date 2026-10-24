package com.viaversion.viafabricplus.bedrock.render;

import com.google.gson.JsonParser;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockActorAnimation;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockAttachableBindings;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.raphimc.viabedrock.api.resourcepack.NativeActorLibrary;
import net.raphimc.viabedrock.protocol.storage.ResourcePackStorage;
import org.cube.converter.model.impl.bedrock.BedrockGeometryModel;
import org.junit.jupiter.api.Test;
import org.joml.Matrix4f;
import static org.junit.jupiter.api.Assertions.*;

final class BedrockHeldAttachableBindingsTest {
    @Test
    void routesAuthoredSlotQueriesThroughTheOwnerMatricesWithoutKeepingThePreviousAnchor() throws Exception {
        final String bones = """
            {"name":"socket","pivot":[0,0,0],"binding":"q.item_slot_to_bone_name(c.item_slot)"},
            {"name":"blade","parent":"socket","pivot":[2,3,4],
             "cubes":[{"origin":[1,2,3],"size":[2,2,2],"uv":[0,0]}]}
            """;
        final var geometry = geometry(bones);
        final var resolver = new BedrockAttachableBindings(JsonParser.parseString("{\"bones\":[" + bones + "]}").getAsJsonObject());
        final var ancestry = new BedrockHeldAttachableBindings(geometry);
        final var packs = ResourcePackStorage.nativeActors(List.of(new NativeActorLibrary.Layer(true, Map.of(
            "manifest.json", ("{\"format_version\":3,\"header\":{\"uuid\":\"" + UUID.randomUUID()
                + "\",\"version\":\"1.0.0\",\"name\":\"fixture\"}}").getBytes(StandardCharsets.UTF_8),
            "attachables/test.json", """
                {"format_version":"1.10.0","minecraft:attachable":{"description":{"identifier":"test:item"}}}
                """.getBytes(StandardCharsets.UTF_8)))));
        final var playback = BedrockActorAnimation.serverAttachable(packs, "test:item").playback();
        int frame = 0;
        final var model = BedrockGeometry.animatedModel(geometry, Map.of());
        final var socket = model.model().root().getChild("socket");
        final var blade = socket.getChild("blade");
        final var right = new Matrix4f().translation(6, 22, 2).rotateY(.4F).scale(2, 1, .5F);
        final var left = new Matrix4f().translation(-6, 22, 2).rotateX(-.3F);
        final var custom = new Matrix4f().translation(1, 7, -3).rotateZ(.8F).scale(-1, 2, 3);
        final var owners = Map.of("rightitem", right, "leftitem", left, "customanchor", custom);
        final var slots = Map.of("main_hand", right, "off_hand", left, "custom_anchor", custom);
        for (int pass = 0; pass < 2; pass++) for (final var slot : slots.entrySet()) {
            playback.sample(frame++, new BedrockActorAnimation.Frame(BedrockAttachableBindings.queries(),
                Map.of(), Map.of("item_slot", slot.getKey())));
            final var bindings = playback.bindings(resolver);
            assertEquals(1, ancestry.ownerBones(bindings).orElseThrow().size());
            model.pose(Map.of());
            model.bind(Map.of(), owners, bindings);
            assertTrue(slot.getValue().equals(model.boneMatrices().get("socket"), .000002F));
            final var expected = new Matrix4f(slot.getValue()).translate(2, -3, 4);
            expected.m30(expected.m30() / 16F).m31(expected.m31() / 16F).m32(expected.m32() / 16F);
            assertTrue(expected.equals(model.drawingMatrices().get(blade), .000002F));
        }
    }

    @Test
    void rejectsMobBodyEquipmentWithoutChangingBoundOrLegacyHeldModels() throws Exception {
        final var harness = geometry("""
                {"name":"body","pivot":[0,0,0],"cubes":[{"origin":[-33.5,0.5,-33.5],"size":[67,67,67],"uv":[0,0]}]},
                {"name":"goggles","parent":"body","pivot":[0,46,-22],"cubes":[{"origin":[-33.95,28.05,-33.95],"size":[67.9,23.9,23.9],"uv":[0,0]}]}
                """);
        assertFalse(new BedrockHeldAttachableBindings(harness).hasBindingPath(Set.of()));
        assertTrue(new BedrockHeldAttachableBindings(harness).hasBindingPath(Set.of("body")));
        assertFalse(new BedrockHeldAttachableBindings(harness).hasBindingPath(Set.of("goggles")));
        assertTrue(new BedrockHeldAttachableBindings(harness).ownerBones(Map.of()).isEmpty());
        // A server can deliberately replace this wearable with a handheld model through an authored binding.
        assertEquals(Set.of("rightItem"), new BedrockHeldAttachableBindings(harness).ownerBones(Map.of("body", "rightItem")).orElseThrow());
        final var bow = geometry("""
                {"name":"rightitem","pivot":[-6,22,2],"cubes":[{"origin":[-7,16,2],"size":[2,12,1],"uv":[0,0]}]}
                """);
        assertEquals(Set.of("rightitem"), new BedrockHeldAttachableBindings(bow).ownerBones(Map.of()).orElseThrow());
        final var customLegacy = geometry("""
                {"name":"left_item","pivot":[0,0,0],"cubes":[{"origin":[0,0,0],"size":[1,1,1],"uv":[0,0]}]}
                """);
        assertEquals(Set.of("left_item"), new BedrockHeldAttachableBindings(customLegacy).ownerBones(Map.of()).orElseThrow());
        final var shield = geometry("""
                {"name":"shield","pivot":[0,0,0]},
                {"name":"plate","parent":"shield","pivot":[0,0,0],"cubes":[{"origin":[-6,-11,-2],"size":[12,22,1],"uv":[0,0]}]}
                """);
        final var prepared = new BedrockHeldAttachableBindings(shield);
        assertEquals(Set.of("leftItem"), prepared.ownerBones(Map.of("shield", "leftItem")).orElseThrow());
        assertEquals(Set.of("head"), prepared.ownerBones(Map.of("shield", "head")).orElseThrow());
        assertTrue(prepared.ownerBones(Map.of()).isEmpty());
    }

    @Test
    void preparesLegacyTextureMeshHandAncestryBeforeMeshMaterialization() throws Exception {
        final var bow = geometry("""
                {"name":"rightitem","pivot":[-6,22,2],"texture_meshes":[
                 {"texture":"default","position":[0,0,0],"rotation":[0,0,0],"local_pivot":[8,0,0]}]}
                """);
        assertTrue(bow.getParents().getFirst().getCubes().isEmpty());
        final var prepared = new BedrockHeldAttachableBindings(bow, Set.of("rightitem"));
        assertTrue(prepared.hasBindingPath(Set.of()));
        assertEquals(Set.of("rightitem"), prepared.ownerBones(Map.of()).orElseThrow());
        assertEquals(Set.of("leftItem"), prepared.ownerBones(Map.of("rightitem", "leftItem")).orElseThrow());
        assertTrue(new BedrockHeldAttachableBindings(bow).ownerBones(Map.of()).isEmpty());
    }

    @Test
    void rejectsDisconnectedUnboundSurfacesAndUnresolvedParentCycles() throws Exception {
        final var mixed = geometry("""
                {"name":"grip","pivot":[0,0,0],"cubes":[{"origin":[0,0,0],"size":[1,1,1],"uv":[0,0]}]},
                {"name":"body","pivot":[0,0,0],"cubes":[{"origin":[0,0,0],"size":[67,67,67],"uv":[0,0]}]}
                """);
        assertFalse(new BedrockHeldAttachableBindings(mixed).hasBindingPath(Set.of("grip")));
        assertTrue(new BedrockHeldAttachableBindings(mixed).hasBindingPath(Set.of("grip", "body")));
        assertTrue(new BedrockHeldAttachableBindings(mixed).ownerBones(Map.of("grip", "rightItem")).isEmpty());
        final var cycle = geometry("""
                {"name":"one","parent":"two","pivot":[0,0,0],"cubes":[{"origin":[0,0,0],"size":[1,1,1],"uv":[0,0]}]},
                {"name":"two","parent":"one","pivot":[0,0,0]}
                """);
        assertFalse(new BedrockHeldAttachableBindings(cycle).hasBindingPath(Set.of("one", "two")));
        assertTrue(new BedrockHeldAttachableBindings(cycle).ownerBones(Map.of()).isEmpty());
        assertTrue(new BedrockHeldAttachableBindings(mixed).ownerBones(Map.of("grip", "")).isEmpty());
    }

    private static BedrockGeometryModel geometry(final String bones) throws Exception {
        return BedrockGeometryModel.fromJson("{\"minecraft:geometry\":[{\"description\":{\"identifier\":\"geometry.test\","
                + "\"texture_width\":64,\"texture_height\":64},\"bones\":[" + bones + "]}]}").getFirst();
    }
}
