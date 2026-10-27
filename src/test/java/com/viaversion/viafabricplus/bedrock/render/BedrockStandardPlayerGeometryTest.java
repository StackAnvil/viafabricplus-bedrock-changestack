package com.viaversion.viafabricplus.bedrock.render;

import net.raphimc.viabedrock.protocol.BedrockProtocol;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

final class BedrockStandardPlayerGeometryTest {
    @Test
    void resolvesBothAnimatedClassicModelsWithoutLocalProtocolMappings() {
        assertNull(BedrockProtocol.MAPPINGS.getBedrockSkinPacks());
        final var wide = BedrockPlayerSkins.standardGeometry(false);
        final var slim = BedrockPlayerSkins.standardGeometry(true);
        assertNotNull(wide);
        assertNotNull(slim);
        assertEquals(64F, wide.model().getTextureSize().getX());
        assertEquals(64F, slim.model().getTextureSize().getX());
        assertEquals(4F, armWidth(wide));
        assertEquals(3F, armWidth(slim));
        assertNull(BedrockProtocol.MAPPINGS.getBedrockSkinPacks());
    }

    private static float armWidth(final BedrockPlayerSkins.Geometry geometry) {
        return geometry.model().getParents().stream()
                .filter(bone -> bone.getName().equalsIgnoreCase("rightarm"))
                .findFirst().orElseThrow().getCubes().values().iterator().next().getSize().getX();
    }
}
