package com.viaversion.viafabricplus.bedrock.render.light;

import java.util.Set;
import net.minecraft.client.renderer.FaceInfo;
import net.minecraft.core.Direction;
import net.minecraft.util.LightCoordsUtil;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BedrockTerrainLightTest {
    @Test
    void javaSamplerReadsTheNativeLevelOverFifteenCoordinate() {
        // Java smooth light can sit between levels, so check every coordinate a section mesh can carry.
        for (int value = 0; value <= 240; value++) {
            final int coords = BedrockTerrainLight.sampleCoords(LightCoordsUtil.smoothPack(value, 240 - value));
            assertEquals(nativeTexel(value), javaTexel(coords & 0xFFFF), 1F / 32F, "block " + value);
            assertEquals(nativeTexel(240 - value), javaTexel(coords >>> 16), 1F / 32F, "sky " + value);
        }
    }

    @Test
    void sodiumSamplerReadsTheNativeLevelOverFifteenCoordinate() {
        // Sodium encodes its own vertex light, clamped to the edge texel centers, and samples without a shader offset.
        for (int value = 0; value <= 240; value++) {
            final int coords = BedrockTerrainLight.sampleCoords(LightCoordsUtil.smoothPack(value, 240 - value));
            assertEquals(nativeTexel(value), sodiumTexel(coords & 0xFFFF), 1F / 32F, "block " + value);
            assertEquals(nativeTexel(240 - value), sodiumTexel(coords >>> 16), 1F / 32F, "sky " + value);
        }
    }

    @Test
    void vertexKeepsTheBrightestBlockAndSkyLevelsOfDifferentCells() {
        final int light = BedrockTerrainLight.vertexLight(LightCoordsUtil.pack(12, 0), LightCoordsUtil.pack(3, 15),
            0, LightCoordsUtil.pack(11, 14));
        assertEquals(12, LightCoordsUtil.block(light));
        assertEquals(15, LightCoordsUtil.sky(light));
    }

    @Test
    void flaggedEmissiveCellGivesFullBlockLightAndKeepsItsSkyLevel() {
        // Sodium's light cache stores an emissive cell at its own light and flags it, so the flag must count as level 15.
        final int light = BedrockTerrainLight.vertexLight(LightCoordsUtil.pack(2, 4), LightCoordsUtil.pack(5, 9),
            LightCoordsUtil.pack(0, 3), LightCoordsUtil.pack(1, 6), true, false, false, false);
        assertEquals(15, LightCoordsUtil.block(light));
        assertEquals(9, LightCoordsUtil.sky(light));

        final int unflagged = BedrockTerrainLight.vertexLight(LightCoordsUtil.pack(2, 4), LightCoordsUtil.pack(5, 9),
            LightCoordsUtil.pack(0, 3), LightCoordsUtil.pack(1, 6), false, false, false, false);
        assertEquals(5, LightCoordsUtil.block(unflagged));
    }

    @Test
    void eachFaceSplitsAlongTheDiagonalNativeTerrainUses() {
        // Measured on head-on native captures of corner-shaded faces: the triangle split that fits each face's shading.
        assertSplit(Direction.UP, "-x-z", "+x+z");
        assertSplit(Direction.DOWN, "+x-z", "-x+z");
        assertSplit(Direction.NORTH, "-x+y", "+x-y");
        assertSplit(Direction.SOUTH, "-x+y", "+x-y");
        assertSplit(Direction.EAST, "-z+y", "+z-y");
        assertSplit(Direction.WEST, "+z+y", "-z-y");
    }

    /** Checks that emitted vertices 0 and 2, which share the triangle split, sit on the given face corners. */
    private static void assertSplit(final Direction face, final String first, final String second) {
        final FaceInfo info = FaceInfo.fromFacing(face);
        final String start = corner(face, info.getVertexInfo(BedrockTerrainLight.quadVertex(face, 0)));
        final String end = corner(face, info.getVertexInfo(BedrockTerrainLight.quadVertex(face, 2)));
        assertEquals(Set.of(first, second), Set.of(start, end), face.toString());
    }

    /** Names a face corner by the sign of each in-plane axis, in x, z, y order. */
    private static String corner(final Direction face, final FaceInfo.VertexInfo vertex) {
        final StringBuilder name = new StringBuilder();
        if (face.getAxis() != Direction.Axis.X) name.append(sign(vertex.xFace())).append('x');
        if (face.getAxis() != Direction.Axis.Z) name.append(sign(vertex.zFace())).append('z');
        if (face.getAxis() != Direction.Axis.Y) name.append(sign(vertex.yFace())).append('y');
        return name.toString();
    }

    private static char sign(final FaceInfo.Extent extent) {
        return extent.name().startsWith("MAX") ? '+' : '-';
    }

    /** Texel-space position of vanilla sample_lightmap: clamp(uv / 256 + 0.5 / 16, 0.5 / 16, 15.5 / 16). */
    private static float javaTexel(final int coordinate) {
        return Math.clamp(coordinate / 256F + 0.5F / 16F, 0.5F / 16F, 15.5F / 16F) * 16F - 0.5F;
    }

    /** Texel-space position of Sodium 0.9.2's CompactChunkVertex.encodeLight, clamp(uv + 8, 8, 248), read at uv / 256. */
    private static float sodiumTexel(final int coordinate) {
        return Math.clamp(coordinate + 8, 8, 248) / 256F * 16F - 0.5F;
    }

    /** Native classic terrain samples level / 15 with clamp-to-edge bilinear filtering. */
    private static float nativeTexel(final int coordinate) {
        return Math.clamp(coordinate / 240F * 16F - 0.5F, 0F, 15F);
    }
}
