/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2021-2026 the original authors
 *                         - Florian Reuth <git@florianreuth.de>
 *                         - RK_01/RaphiMC
 * Copyright (C) 2023-2026 ViaVersion and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.viaversion.viafabricplus.bedrock.screen;

import com.viaversion.viaversion.protocol.packet.PacketWrapperImpl;
import io.netty.buffer.Unpooled;
import java.util.HexFormat;
import java.util.Set;
import net.raphimc.viabedrock.protocol.ServerboundBedrockPackets;
import net.raphimc.viabedrock.protocol.data.enums.bedrock.AbilitiesIndex;
import net.raphimc.viabedrock.protocol.data.enums.bedrock.generated.PlayerPermissionLevel;
import net.raphimc.viabedrock.protocol.data.enums.bedrock.SerializedAbilitiesData_SerializedAbilitiesLayer;
import net.raphimc.viabedrock.protocol.model.PlayerAbilities;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

final class BedrockPlayerPermissionsTest {
    private static final Object PANEL = new Object();

    @Test
    void customLayersOverrideMemberDefaultsWithoutChangingPreviousFrames() {
        final var abilities = new PlayerAbilities(41, (byte) 3, (byte) 0);
        final var before = BedrockPlayerPermissions.snapshot(abilities);
        final var layer = abilities.getOrCreateLayer(SerializedAbilitiesData_SerializedAbilitiesLayer.Spectator);
        layer.setAbility(AbilitiesIndex.Mine, false);
        layer.setAbility(AbilitiesIndex.Teleport, true);
        layer.setAbility(AbilitiesIndex.Flying, true);
        final var after = BedrockPlayerPermissions.snapshot(abilities);
        assertEquals(PlayerPermissionLevel.Custom, after.level());
        assertTrue(before.enabled().contains(AbilitiesIndex.Mine));
        assertEquals(Set.of(AbilitiesIndex.Build, AbilitiesIndex.DoorsAndSwitches, AbilitiesIndex.OpenContainers,
                AbilitiesIndex.AttackPlayers, AbilitiesIndex.AttackMobs, AbilitiesIndex.Teleport), after.enabled());
    }

    @Test
    void unknownPermissionDoesNotDisplayMemberAccess() {
        assertNull(BedrockPlayerPermissions.snapshot(new PlayerAbilities(42, (byte) 99, (byte) 0)));
    }

    @Test
    void closingAfterTwoTogglesSendsTheNativeCustomMaskAndPresets() throws Exception {
        final var player = operator();
        final var initial = BedrockPlayerPermissions.snapshot(player);
        final var edited = initial.toggle(AbilitiesIndex.Teleport).toggle(AbilitiesIndex.Mine);
        assertRequest(player, edited, "067d00");
        assertRequest(player, initial.select(PlayerPermissionLevel.Member), "023f00");
        assertRequest(player, initial.select(PlayerPermissionLevel.Visitor), "000000");
        assertTrue(player.getBooleanValue(AbilitiesIndex.Mine));
        assertTrue(player.getBooleanValue(AbilitiesIndex.Teleport));
    }

    @Test
    void unchangedReplacedAndReadOnlyPlayersNeverSubmitEdits() {
        final var actor = operator();
        final var original = BedrockPlayerPermissions.snapshot(actor);
        final var edited = original.select(PlayerPermissionLevel.Member);
        final var request = new PacketWrapperImpl(ServerboundBedrockPackets.REQUEST_PERMISSIONS, null, null);
        assertFalse(original.writeChange(request, BedrockPlayerPermissions.View.read(actor, null), actor, PANEL));
        assertFalse(edited.writeChange(request, BedrockPlayerPermissions.View.read(actor, null), operator(), PANEL));
        final var member = new PlayerAbilities(41, (byte) 1, (byte) 0);
        assertFalse(original.writeChange(request, BedrockPlayerPermissions.View.read(member, null), member, PANEL));
        actor.getOrCreateLayer(SerializedAbilitiesData_SerializedAbilitiesLayer.Base).setAbility(AbilitiesIndex.OperatorCommands, false);
        assertFalse(edited.writeChange(request, BedrockPlayerPermissions.View.read(actor, null), actor, PANEL));
    }

    @Test
    void customOperatorCanChangeMineAndReturnToMemberByRemovingCommands() throws Exception {
        final var actor = new PlayerAbilities(-8589934591L, (byte) 3, (byte) 1);
        final var layer = actor.getOrCreateLayer(SerializedAbilitiesData_SerializedAbilitiesLayer.Base);
        layer.setAbility(AbilitiesIndex.Mine, false);
        layer.setAbility(AbilitiesIndex.OperatorCommands, true);
        final var restoredMine = BedrockPlayerPermissions.snapshot(actor).toggle(AbilitiesIndex.Mine);
        assertRequest(actor, restoredMine, "067f00");
        final var member = restoredMine.toggle(AbilitiesIndex.OperatorCommands);
        assertRequest(actor, member, "023f00");
        assertRequest(actor, member.select(PlayerPermissionLevel.Custom), "063f00");
        layer.setAbility(AbilitiesIndex.OperatorCommands, false);
        final var request = new PacketWrapperImpl(ServerboundBedrockPackets.REQUEST_PERMISSIONS, null, null);
        assertFalse(restoredMine.writeChange(request, BedrockPlayerPermissions.View.read(actor, null), actor, PANEL));
    }

    @Test
    void pendingOperatorChoiceCanBeReversedUntilTheServerReplacesTheAbilities() {
        final var actor = new PlayerAbilities(41, (byte) 3, (byte) 0);
        actor.getOrCreateLayer(SerializedAbilitiesData_SerializedAbilitiesLayer.Base).setAbility(AbilitiesIndex.OperatorCommands, true);
        final var initial = BedrockPlayerPermissions.snapshot(actor);
        final var promoted = initial.toggle(AbilitiesIndex.Teleport);
        assertEquals(PlayerPermissionLevel.Operator, promoted.level());
        final var pending = new BedrockPlayerPermissions.View(actor, initial, promoted, PANEL);
        final var reopened = BedrockPlayerPermissions.View.read(actor, pending);
        final var request = new PacketWrapperImpl(ServerboundBedrockPackets.REQUEST_PERMISSIONS, null, null);
        assertFalse(promoted.writeChange(request, reopened, actor, PANEL));
        assertTrue(initial.writeChange(request, reopened, actor, PANEL));
        assertFalse(actor.getBooleanValue(AbilitiesIndex.Teleport));
        final var replacement = new PlayerAbilities(41, (byte) 1, (byte) 0);
        final var rejected = BedrockPlayerPermissions.View.read(replacement, pending);
        assertEquals(PlayerPermissionLevel.Member, rejected.displayed().level());
        assertFalse(promoted.writeChange(request, rejected, replacement, PANEL));
    }

    @Test
    void pendingDemotionIsEditableOnlyInTheSameSocialPanelUntilTheServerResponds() {
        final var actor = operator();
        final var initial = BedrockPlayerPermissions.snapshot(actor);
        final var visitor = initial.select(PlayerPermissionLevel.Visitor);
        final var pending = new BedrockPlayerPermissions.View(actor, initial, visitor, PANEL);
        final var edited = visitor.toggle(AbilitiesIndex.Build);
        final var request = new PacketWrapperImpl(ServerboundBedrockPackets.REQUEST_PERMISSIONS, null, null);
        assertFalse(edited.writeChange(request, pending, actor, new Object()));
        assertTrue(edited.writeChange(request, pending, actor, PANEL));
        actor.getOrCreateLayer(SerializedAbilitiesData_SerializedAbilitiesLayer.Base).setAbility(AbilitiesIndex.OperatorCommands, false);
        assertFalse(edited.writeChange(request, pending, actor, PANEL));
    }

    private static PlayerAbilities operator() {
        final var player = new PlayerAbilities(-8589934591L, (byte) 2, (byte) 1);
        final var layer = player.getOrCreateLayer(SerializedAbilitiesData_SerializedAbilitiesLayer.Base);
        layer.setAbility(AbilitiesIndex.OperatorCommands, true);
        layer.setAbility(AbilitiesIndex.Teleport, true);
        return player;
    }

    private static void assertRequest(final PlayerAbilities actor, final BedrockPlayerPermissions edited, final String suffix) throws Exception {
        final var request = new PacketWrapperImpl(ServerboundBedrockPackets.REQUEST_PERMISSIONS, null, null);
        assertTrue(edited.writeChange(request, BedrockPlayerPermissions.View.read(actor, null), actor, PANEL));
        final var buffer = Unpooled.buffer();
        try {
            request.writeToBuffer(buffer);
            final var bytes = new byte[buffer.readableBytes()];
            buffer.readBytes(bytes);
            assertEquals("b90101000000feffffff" + suffix, HexFormat.of().formatHex(bytes));
        } finally {
            buffer.release();
        }
    }
}
