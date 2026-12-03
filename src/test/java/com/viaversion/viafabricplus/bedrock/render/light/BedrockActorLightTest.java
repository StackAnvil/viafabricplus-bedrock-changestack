package com.viaversion.viafabricplus.bedrock.render.light;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.AABB;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BedrockActorLightTest {
    // The armor stand box the native client used at 6.5 121 8.5.
    private static final AABB ARMOR_STAND = new AABB(6.25, 121, 8.25, 6.75, 122.975, 8.75);

    @Test
    void keepsTheBrighterTopAndFeetLevelsSeparately() {
        final Map<BlockPos, Integer> block = Map.of(new BlockPos(6, 122, 8), 9, new BlockPos(6, 121, 8), 4);
        final Map<BlockPos, Integer> sky = Map.of(new BlockPos(6, 122, 8), 2, new BlockPos(6, 121, 8), 13);

        // Java reads only the eye cell (y 122), so the bright sky at the feet would leave it at sky level 2.
        assertEquals(LightCoordsUtil.pack(9, 13), BedrockActorLight.packedLight(6.5, 8.5, ARMOR_STAND,
                pos -> block.getOrDefault(pos, 0), pos -> sky.getOrDefault(pos, 0)));
    }

    @Test
    void samplesAOneCellActorOnce() {
        final List<BlockPos> sampled = new ArrayList<>();
        BedrockActorLight.packedLight(0.5, 0.5, new AABB(0.2, 64, 0.2, 0.8, 64.5, 0.8), pos -> {
            sampled.add(pos);
            return 0;
        }, pos -> 0);

        assertEquals(List.of(new BlockPos(0, 64, 0)), sampled);
    }
}
