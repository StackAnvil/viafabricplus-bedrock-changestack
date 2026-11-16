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

    @Test
    void gravityAndDragKeepSeparateFloatStoresAtTheNativeBoundaries() {
        // Original 1.26.60.5 ApplyGravity and MobMovementDrag::Air instruction blocks.
        final float crossingZero = BedrockAirMovement.afterGravity(Float.intBitsToFloat(0x3D9D17FC), 0.08D);
        assertEquals(0xBB57E1C0, Float.floatToRawIntBits(crossingZero));
        assertEquals(0xBB539070, Float.floatToRawIntBits(BedrockAirMovement.afterVerticalDrag(crossingZero, 0.98F)));
        final float fallingFromColumn = BedrockAirMovement.afterGravity(Float.intBitsToFloat(0x3EE1AA38), 0.08D);
        assertEquals(0x3EB8B476, Float.floatToRawIntBits(fallingFromColumn));
        assertEquals(0x3EB502C6, Float.floatToRawIntBits(BedrockAirMovement.afterVerticalDrag(fallingFromColumn, 0.98F)));
        assertEquals(0x3BE0C9DB, Float.floatToRawIntBits(BedrockAirMovement.afterVerticalDrag(0.007D, 0.98F)));
    }

    @Test
    void slowFallingFromRestKeepsFullGravityForTheFirstTick() {
        // Native 1.26.60.5 auth-input motion after a teleport into the air with slow falling.
        final int[] nativeMotion = {0xBDA0902E, 0xBDB16C1E, 0xBDC1F1BD, 0xBDD222C4, 0xBDE200E5, 0xBDF18DC7};
        double motion = 0D;
        for (final int expected : nativeMotion) {
            final double javaGravity = motion <= 0D ? 0.01D : 0.08D;
            final float gravity = BedrockAirMovement.afterGravity(motion, BedrockAirMovement.effectiveGravity(motion, 0.08D, javaGravity));
            motion = BedrockAirMovement.afterVerticalDrag(gravity, 0.98F);
            assertEquals(expected, Float.floatToRawIntBits((float) motion));
        }
    }

}
