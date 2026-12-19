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

package com.viaversion.viafabricplus.bedrock.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;

/**
 * Holds swords and tools on native players like the native third-person item renderer.
 *
 * <p>The native renderer attaches the item to the rightItem bone, not to the arm. The traced hand-equipped chain
 * ({@code 0x14597e432}) rotates 180 degrees around Y, moves by (0.1, 0.265, 0), scales by 0.625 and rotates
 * 80 degrees around X and 45 degrees around Y. The native item space keeps Bedrock's X axis, so in Java model space,
 * which flips X and Y, the rotations around X and Y change sign and the mesh turns 180 degrees around Z.</p>
 *
 * <p>The last 45 degrees around Y and the half-icon origin offset are fitted from paired captures, not traced. They
 * stand the icon in the arm's forward plane with the hilt at the hand, so the blade rises 55 degrees above the bone's
 * forward direction. The traced native mesh prep ({@code 0x145323340}) instead scales a sword by 1.5, rotates it
 * 50 degrees around Y and 335 degrees around Z, moves it by (0.075, -0.245, -0.1), then turns the one pixel deep
 * pixel-unit icon mesh into item space. With the traced bone chain alone that gives a nearly level blade, while native
 * blades rise about 47 to 51 degrees with the flat face visible from the front. The native rightItem bone frame behind
 * that difference is not captured, so the traced prep is not used.</p>
  */
public final class BedrockHandEquippedItem {
    private static boolean placing;

    private BedrockHandEquippedItem() {}

    /** Draws the held item at the native bone, or returns false to keep Java's placement. */
    public static boolean submit(final Object model, final ArmedEntityRenderState state, final ItemStackRenderState item,
                                 final ItemStack stack, final HumanoidArm arm, final PoseStack poses,
                                 final SubmitNodeCollector collector, final int light) {
        if (!(model instanceof BedrockPlayerModel player) || arm != HumanoidArm.RIGHT || item.isEmpty()
                || state.ticksUsingItem(arm) != 0F || !handEquipped(stack)) return false;
        poses.pushPose();
        if (!player.translateToItemBone(arm, poses)) {
            poses.popPose();
            return false;
        }
        poses.mulPose(transform());
        placing = true;
        try {
            item.submit(poses, collector, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
        } finally {
            placing = false;
            poses.popPose();
        }
        return true;
    }

    /** True while the native transform replaces the item model's own third-person display transform. */
    public static boolean placing() {
        return placing;
    }

    /** The native hand-equipped transform in Java model space, from the item bone to the centered item mesh. */
    static Matrix4f transform() {
        return new Matrix4f()
                .rotate(Axis.YP.rotationDegrees(180F))
                .translate(-.1F, -.265F, 0F)
                .scale(.625F)
                .rotate(Axis.XP.rotationDegrees(-80F))
                .rotate(Axis.YP.rotationDegrees(-45F))
                // Fitted from captures: the icon orientation and the hilt origin.
                .rotate(Axis.YP.rotationDegrees(-45F))
                .rotate(Axis.ZP.rotationDegrees(180F))
                .translate(-.5F, .5F, 0F);
    }

    private static boolean handEquipped(final ItemStack stack) {
        return stack.is(ItemTags.SWORDS) || stack.is(ItemTags.AXES) || stack.is(ItemTags.PICKAXES)
                || stack.is(ItemTags.SHOVELS) || stack.is(ItemTags.HOES);
    }
}
