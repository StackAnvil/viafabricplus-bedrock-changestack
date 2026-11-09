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

    // Expected bits come from the original 1.26.60.5 helper instructions with supplied trig results.
    @Test
    void retainsEnteringMotionWhenInputIsBelowNativeSquaredCutoffThatJavaAccepts() {
        final Vec3 motion = new Vec3(0.1D, -0.0784D, 0.003D);
        assertSame(motion, BedrockAirMovement.accelerate(motion, new Vec3(0.001F, 0.001F, 0.0012F), 0.1F, 0F));
        assertSame(motion, BedrockAirMovement.accelerate(motion, new Vec3(0.005F, 0F, 0F), 0.1F, 0F));
        assertSame(motion, BedrockAirMovement.accelerate(motion, new Vec3(0F, 0F, Math.nextDown(0.01F)), 0.1F, 0F));
    }

    @Test
    void admitsInputWhoseSquaredLengthEqualsNativeCutoff() {
        assertMotion(0x00000000, 0x00000000, 0x3A83126F,
                BedrockAirMovement.accelerate(Vec3.ZERO, new Vec3(0F, 0F, 0.01F), 0.1F, 0F));
    }

    @Test
    void normalizesOnlyInputLongerThanOneBeforeScaling() {
        assertMotion(0x3D90D0C3, 0x00000000, 0x3D90D0C3,
                BedrockAirMovement.accelerate(Vec3.ZERO, new Vec3(1F, 0F, 1F), 0.1F, 0F));
        assertMotion(0x3CF5C290, 0x00000000, 0x3CF5C290,
                BedrockAirMovement.accelerate(Vec3.ZERO, new Vec3(0.3F, 0F, 0.3F), 0.1F, 0F));
        assertMotion(0x3D77B03A, 0x3C8D8946, 0x3D9F3A6E,
                BedrockAirMovement.accelerate(Vec3.ZERO, new Vec3(0.7F, 0.2F, 0.9F), 0.1F, 0F));
    }

    @Test
    void rotatesScaledInputByContinuousYawAndAddsFloatMotion() {
        assertMotion(0x3D9B67F9, 0xBDA0902E, 0x3D9CDC94,
                BedrockAirMovement.accelerate(new Vec3(0.05F, -0.0784F, -0.02F), new Vec3(0.98F, 0F, 0.98F), 0.1F, 30F));
        assertMotion(0x3DE92F10, 0x3E99999A, 0x3DB06A8A,
                BedrockAirMovement.accelerate(new Vec3(0.1F, 0.3F, 0.1F), new Vec3(0F, 0F, 0.98F), 0.02F, -135F));
        assertMotion(0xB19630F2, 0x00000000, 0x3DCCCCCD,
                BedrockAirMovement.accelerate(Vec3.ZERO, new Vec3(1F, 0F, 0F), 0.1F, 90F));
    }

    @Test
    void roundsImpulseIntoLargerEnteringMotionAsFloat() {
        // Double-valued entering motion rounds to float before the add, as native stores float motion.
        assertMotion(0x3FC0DC81, 0x3ED70A3D, 0xC02E6488,
                BedrockAirMovement.accelerate(new Vec3(1.5D, 0.42D, -2.75D), new Vec3(0.98F, 0F, 0.98F), 0.026F, 30F));
    }

    private static void assertMotion(final int x, final int y, final int z, final Vec3 motion) {
        assertEquals(Float.intBitsToFloat(x), motion.x);
        assertEquals(Float.intBitsToFloat(y), motion.y);
        assertEquals(Float.intBitsToFloat(z), motion.z);
    }
}
