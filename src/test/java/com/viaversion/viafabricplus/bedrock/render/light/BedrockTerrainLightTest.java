package com.viaversion.viafabricplus.bedrock.render.light;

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
    void vertexKeepsTheBrightestBlockAndSkyLevelsOfDifferentCells() {
        final int light = BedrockTerrainLight.vertexLight(LightCoordsUtil.pack(12, 0), LightCoordsUtil.pack(3, 15),
            0, LightCoordsUtil.pack(11, 14));
        assertEquals(12, LightCoordsUtil.block(light));
        assertEquals(15, LightCoordsUtil.sky(light));
    }

    /** Texel-space position of vanilla sample_lightmap: clamp(uv / 256 + 0.5 / 16, 0.5 / 16, 15.5 / 16). */
    private static float javaTexel(final int coordinate) {
        return Math.clamp(coordinate / 256F + 0.5F / 16F, 0.5F / 16F, 15.5F / 16F) * 16F - 0.5F;
    }

    /** Native classic terrain samples level / 15 with clamp-to-edge bilinear filtering. */
    private static float nativeTexel(final int coordinate) {
        return Math.clamp(coordinate / 240F * 16F - 0.5F, 0F, 15F);
    }
}
