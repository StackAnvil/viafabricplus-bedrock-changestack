package com.viaversion.viafabricplus.bedrock.render.light;

import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BedrockWaterSurfaceTest {
    @Test
    void topVertexAveragesTheFourCellsAboveAndRoundsHalfUp() {
        // Native pools under a row of level 9 light: a vertex between the 9 and 8 cells drew level 9, not 8.
        assertEquals(9, LightCoordsUtil.block(BedrockWaterSurface.topVertexLight(
            LightCoordsUtil.pack(9, 0), LightCoordsUtil.pack(8, 0), LightCoordsUtil.pack(9, 0), LightCoordsUtil.pack(8, 0))));
        // One level 9 cell in a level 8 layer: its four vertices average 8.25 and drew level 8.
        assertEquals(8, LightCoordsUtil.block(BedrockWaterSurface.topVertexLight(
            LightCoordsUtil.pack(9, 0), LightCoordsUtil.pack(8, 0), LightCoordsUtil.pack(8, 0), LightCoordsUtil.pack(8, 0))));
        // Below a point light the vertex takes the mean, one level under the brightest cell.
        assertEquals(12, LightCoordsUtil.block(BedrockWaterSurface.topVertexLight(
            LightCoordsUtil.pack(13, 0), LightCoordsUtil.pack(12, 0), LightCoordsUtil.pack(12, 0), LightCoordsUtil.pack(11, 0))));
    }

    @Test
    void topVertexAveragesSkyLightSeparately() {
        final int light = BedrockWaterSurface.topVertexLight(LightCoordsUtil.pack(14, 15), LightCoordsUtil.pack(0, 15),
            LightCoordsUtil.pack(0, 13), LightCoordsUtil.pack(0, 12));
        assertEquals(4, LightCoordsUtil.block(light));
        assertEquals(14, LightCoordsUtil.sky(light));
    }

    @Test
    void stillAndFlowingWaterTakeTheNativeTextureBrightness() {
        assertEquals(0xAF * 163.98F / 177.09F, ARGB.green(BedrockWaterSurface.color(0xFF44AFF5, true)), 1F);
        assertEquals(0xAF, ARGB.green(BedrockWaterSurface.color(0xFF44AFF5, false)), 1F);
    }

    @Test
    void waterAlphaCarriesTheSurfaceTransparencyBelowTheOpaqueTerrainAlpha() {
        // bedrock_water.glsl leaves alpha 254 and 255 to other terrain and reads the transparency from the upper bits.
        for (final boolean still : new boolean[] {true, false}) {
            final int alpha = ARGB.alpha(BedrockWaterSurface.color(0xFF44AFF5, still));
            assertEquals(0.65F, (alpha >> 1) / 126F, 0.005F);
            assertEquals(still ? 0 : 1, alpha & 1);
        }
    }
}
