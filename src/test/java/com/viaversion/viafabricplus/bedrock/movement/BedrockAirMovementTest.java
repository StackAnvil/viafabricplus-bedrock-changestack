package com.viaversion.viafabricplus.bedrock.movement;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

final class BedrockAirMovementTest {
    @Test
    void cutsEachCollisionResolvedAxisWithoutErasingSmallKnockbackOrVerticalMotion() {
        final Vec3 motion = BedrockAirMovement.afterCollision(new Vec3(-0x1.0p-23F, 0.002D, 0.002D));
        assertEquals(Double.doubleToRawLongBits(-0D), Double.doubleToRawLongBits(motion.x));
        assertEquals(0.002D, motion.y);
        assertEquals(0.002D, motion.z);
    }

}
