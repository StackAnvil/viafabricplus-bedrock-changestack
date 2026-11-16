/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.render;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.raphimc.viabedrock.protocol.model.Position3f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeAll;

import java.lang.reflect.Field;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BedrockActorAttackTest {
    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void preservesTheActualWorldHitWithoutAddingTheEntityOrigin() {
        final Entity target = target(7);
        final UUID lifetime = UUID.randomUUID();
        final var hit = new Vec3(-497.5D, 64.56247D, -113.66825D);
        final var attack = BedrockActorPicking.attack(target, new EntityHitResult(target, hit), uuid -> lifetime, entity -> null);
        assertNotNull(attack);
        assertEquals(7, attack.target());
        assertEquals(target.getUUID(), attack.owner());
        assertEquals(lifetime, attack.lifetime());
        assertEquals(new Position3f((float) hit.x, (float) hit.y, (float) hit.z), attack.position());
    }

    @Test
    void usesTheOwnerLifetimeForAProxyButKeepsTheClickedTargetAndWorldPosition() {
        final Entity proxy = target(8);
        final Entity owner = target(9);
        final UUID lifetime = UUID.randomUUID();
        final var attack = BedrockActorPicking.attack(proxy, new EntityHitResult(proxy, new Vec3(1D, 2D, 3D)),
                uuid -> owner.getUUID().equals(uuid) ? lifetime : null, entity -> owner);
        assertNotNull(attack);
        assertEquals(8, attack.target());
        assertEquals(owner.getUUID(), attack.owner());
        assertEquals(lifetime, attack.lifetime());
        assertEquals(new Position3f(1F, 2F, 3F), attack.position());
    }

    @Test
    void attacksTheDragonThroughItsPickedPart() throws Exception {
        final EnderDragonPart part = mock(EnderDragonPart.class);
        when(part.getId()).thenReturn(12);
        final EnderDragon dragon = mock(EnderDragon.class);
        when(dragon.getUUID()).thenReturn(UUID.randomUUID());
        final Field parent = EnderDragonPart.class.getField("parentMob");
        parent.setAccessible(true);
        parent.set(part, dragon);
        final UUID lifetime = UUID.randomUUID();
        final var attack = BedrockActorPicking.attack(part, new EntityHitResult(part, new Vec3(0D, 67D, 2D)),
                uuid -> dragon.getUUID().equals(uuid) ? lifetime : null, BedrockActorPicking::owner);
        assertNotNull(attack);
        assertEquals(12, attack.target());
        assertEquals(dragon.getUUID(), attack.owner());
        assertEquals(lifetime, attack.lifetime());
    }

    @Test
    void judgesAPublishedDragonPickableThroughItsParts() {
        final EnderDragonPart part = mock(EnderDragonPart.class);
        when(part.isPickable()).thenReturn(true);
        final EnderDragon dragon = mock(EnderDragon.class);
        when(dragon.isPickable()).thenReturn(false);
        when(dragon.getSubEntities()).thenReturn(new EnderDragonPart[]{part});
        assertFalse(EntitySelector.CAN_BE_PICKED.test(dragon));
        assertTrue(EntitySelector.CAN_BE_PICKED.test(BedrockActorPicking.pickedAs(dragon)));
        final Entity ordinary = target(3);
        assertSame(ordinary, BedrockActorPicking.pickedAs(ordinary));
    }

    @Test
    void leavesUnrelatedPicksAndMissingActorLifetimesOnTheOrdinaryAttackPath() {
        final Entity target = target(7);
        final UUID lifetime = UUID.randomUUID();
        assertNull(BedrockActorPicking.attack(target, null, uuid -> lifetime, entity -> null));
        assertNull(BedrockActorPicking.attack(target, new EntityHitResult(target(8), Vec3.ZERO), uuid -> lifetime, entity -> null));
        assertNull(BedrockActorPicking.attack(target, new EntityHitResult(target, Vec3.ZERO), uuid -> null, entity -> null));
        assertNull(BedrockActorPicking.attack(target, BlockHitResult.miss(Vec3.ZERO, Direction.UP, BlockPos.ZERO), uuid -> lifetime, entity -> null));
    }

    private static Entity target(final int id) {
        final Entity entity = mock(Entity.class);
        when(entity.getId()).thenReturn(id);
        when(entity.getUUID()).thenReturn(UUID.randomUUID());
        return entity;
    }
}
