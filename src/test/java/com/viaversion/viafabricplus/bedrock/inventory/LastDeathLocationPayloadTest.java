package com.viaversion.viafabricplus.bedrock.inventory;

import com.viaversion.viaversion.api.minecraft.GlobalBlockPosition;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.level.Level;
import net.raphimc.viabedrock.api.model.LastDeathLocation;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

final class LastDeathLocationPayloadTest {
    @Test
    void deathLocationBecomesTheJavaRecoveryCompassTarget() {
        final var payload = new LastDeathLocationPayload(new LastDeathLocation(new GlobalBlockPosition("minecraft:the_nether", -20, 64, 33)));
        assertEquals(Optional.of(GlobalPos.of(Level.NETHER, new BlockPos(-20, 64, 33))), payload.javaLocation());
    }

    @Test
    void clearedLocationRemovesTheTarget() {
        assertEquals(Optional.empty(), new LastDeathLocationPayload(LastDeathLocation.NONE).javaLocation());
    }
}
