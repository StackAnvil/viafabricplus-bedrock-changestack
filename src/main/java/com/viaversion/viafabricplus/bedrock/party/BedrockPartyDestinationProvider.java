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

package com.viaversion.viafabricplus.bedrock.party;

import net.pistonmaster.stackanvil.social.BedrockPartyDestination;
import com.viaversion.viafabricplus.ViaFabricPlus;
import com.viaversion.viaversion.api.connection.UserConnection;

import java.util.function.Consumer;

import net.minecraft.client.Minecraft;
import net.raphimc.viabedrock.protocol.data.enums.bedrock.generated.PartyDestinationCookieIntent;
import net.raphimc.viabedrock.protocol.provider.PartyDestinationProvider;

public final class BedrockPartyDestinationProvider implements PartyDestinationProvider {

    @Override
    public void receive(
            final UserConnection connection,
            final String cookie,
            final PartyDestinationCookieIntent intent,
            final String name,
            final Consumer<Boolean> reply) {
        Minecraft.getInstance()
                .execute(
                        () -> {
                            if (ViaFabricPlus.api().userConnection() != connection
                                    || !connection.getChannel().isActive()) return;
                            final BedrockPartyDestination.Intent destinationIntent =
                                    switch (intent) {
                                        case Notify -> BedrockPartyDestination.Intent.Notify;
                                        case OptIn -> BedrockPartyDestination.Intent.OptIn;
                                        case OptOut -> BedrockPartyDestination.Intent.OptOut;
                                    };
                            reply.accept(BedrockPartyTravel.receiveCookie(cookie, destinationIntent, name));
                        });
    }
}
