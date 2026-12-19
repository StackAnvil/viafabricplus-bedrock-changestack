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

package com.viaversion.viafabricplus.bedrock.injection.mixin.features.render;

import com.viaversion.viafabricplus.bedrock.appearance.BedrockBoneAnimation;
import com.viaversion.viafabricplus.bedrock.appearance.BedrockActorAnimation;
import com.viaversion.viafabricplus.bedrock.render.BedrockPlayerAnimationState;
import com.viaversion.viafabricplus.bedrock.render.BedrockPlayerAttachables;
import java.util.List;

import net.minecraft.client.renderer.entity.state.AvatarRenderState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import java.util.Map;

@Mixin(AvatarRenderState.class)
public abstract class MixinAvatarAnimationState implements BedrockPlayerAnimationState, BedrockPlayerAttachables.State {
    @Unique private boolean viaFabricPlusBedrock$armorHidden;

    @Override
    public boolean bedrockArmorHidden() { return this.viaFabricPlusBedrock$armorHidden; }

    @Override
    public void bedrockArmorHidden(final boolean hidden) { this.viaFabricPlusBedrock$armorHidden = hidden; }


    @Unique private BedrockActorAnimation.Visibility viaFabricPlusBedrock$bodyVisibility = BedrockActorAnimation.Visibility.UNSPECIFIED;

    @Override
    public BedrockActorAnimation.Visibility bedrockBodyVisibility() { return this.viaFabricPlusBedrock$bodyVisibility; }

    @Override
    public void bedrockBodyVisibility(final BedrockActorAnimation.Visibility visibility) { this.viaFabricPlusBedrock$bodyVisibility = visibility; }

    @Unique private List<BedrockPlayerAttachables.Surface> viaFabricPlusBedrock$attachables = List.of();

    @Override
    public List<BedrockPlayerAttachables.Surface> bedrockAttachables() { return this.viaFabricPlusBedrock$attachables; }

    @Override
    public void bedrockAttachables(final List<BedrockPlayerAttachables.Surface> surfaces) { this.viaFabricPlusBedrock$attachables = surfaces; }
    @Unique private Map<String, BedrockBoneAnimation.Transform> viaFabricPlusBedrock$animationPose = Map.of();

    @Override
    public Map<String, BedrockBoneAnimation.Transform> bedrockAnimationPose() {
        return this.viaFabricPlusBedrock$animationPose;
    }

    @Override
    public void bedrockAnimationPose(final Map<String, BedrockBoneAnimation.Transform> pose) {
        this.viaFabricPlusBedrock$animationPose = pose;
    }
}
