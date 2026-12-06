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
    void stillWaterDrawsJavasTextureWithTheNativeTextureBrightnessAndSurfaceAlpha() {
        // Native noon pools over white and black concrete: alpha 0.62 and 0.928 of the add-on's water color.
        final int color = BedrockWaterSurface.color(0xFF44AFF5, true);
        assertEquals(0.65F * 240F / 255F, ARGB.alpha(color) / 255F * 180F / 255F, 0.005F);
        assertEquals(0xAF * 163.98F / 177.09F, ARGB.green(color), 1F);
    }

    @Test
    void flowingWaterUsesTheOpaqueNativeFlowingTexture() {
        final int color = BedrockWaterSurface.color(0xFF44AFF5, false);
        assertEquals(0.65F, ARGB.alpha(color) / 255F * 180F / 255F, 0.005F);
        assertEquals(0xAF, ARGB.green(color), 1F);
    }
}
