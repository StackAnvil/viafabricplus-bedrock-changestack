/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.injection.mixin.features.screen;

import java.util.List;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(DeathScreen.class)
public interface DeathScreenAccess {
    @Accessor("player") LocalPlayer bedrockDeathPlayer();
    @Accessor("hardcore") boolean bedrockDeathHardcore();
    @Accessor("causeOfDeath") Component bedrockDeathReason();
    @Mutable @Accessor("causeOfDeath") void bedrockDeathReason(Component reason);
    @Accessor("exitButtons") List<Button> bedrockDeathButtons();
    @Accessor("delayTicker") int bedrockDeathDelay();
    @Accessor("delayTicker") void bedrockDeathDelay(int delay);
}
