package com.viaversion.viafabricplus.bedrock.render;

import java.util.Map;
import java.util.Set;
import org.cube.converter.model.impl.bedrock.BedrockGeometryModel;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class BedrockHeldAttachableBindingsTest {
    @Test
    void rejectsMobBodyEquipmentWithoutChangingBoundOrLegacyHeldModels() throws Exception {
        final var harness = geometry("""
                {"name":"body","pivot":[0,0,0],"cubes":[{"origin":[-33.5,0.5,-33.5],"size":[67,67,67],"uv":[0,0]}]},
                {"name":"goggles","parent":"body","pivot":[0,46,-22],"cubes":[{"origin":[-33.95,28.05,-33.95],"size":[67.9,23.9,23.9],"uv":[0,0]}]}
                """);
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
        assertTrue(new BedrockHeldAttachableBindings(mixed).ownerBones(Map.of("grip", "rightItem")).isEmpty());
        final var cycle = geometry("""
                {"name":"one","parent":"two","pivot":[0,0,0],"cubes":[{"origin":[0,0,0],"size":[1,1,1],"uv":[0,0]}]},
                {"name":"two","parent":"one","pivot":[0,0,0]}
                """);
        assertTrue(new BedrockHeldAttachableBindings(cycle).ownerBones(Map.of()).isEmpty());
        assertTrue(new BedrockHeldAttachableBindings(mixed).ownerBones(Map.of("grip", "")).isEmpty());
    }

    private static BedrockGeometryModel geometry(final String bones) throws Exception {
        return BedrockGeometryModel.fromJson("{\"minecraft:geometry\":[{\"description\":{\"identifier\":\"geometry.test\","
                + "\"texture_width\":64,\"texture_height\":64},\"bones\":[" + bones + "]}]}").getFirst();
    }
}
