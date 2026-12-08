/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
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
 * <p>The native renderer attaches the item to the rightItem bone, not to the arm. For a hand-equipped item it then
 * rotates 180 degrees around Y, moves by (0.1, 0.265, 0), scales by 0.625 and rotates 80 degrees around X and
 * 45 degrees around Y. The native item mesh adds another 45 degrees around Y, so the icon stands in the arm's
 * forward plane and a sword blade rises 55 degrees above the forward direction. Java's handheld transform instead
 * holds the blade forward and nearly level. The native item space keeps Bedrock's X axis, so in Java model space,
 * which flips X and Y, the rotations around X and Y change sign and the mesh turns 180 degrees around Z.</p>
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
                // The native item mesh orientation and origin.
                .rotate(Axis.YP.rotationDegrees(-45F))
                .rotate(Axis.ZP.rotationDegrees(180F))
                .translate(-.5F, .5F, 0F);
    }

    private static boolean handEquipped(final ItemStack stack) {
        return stack.is(ItemTags.SWORDS) || stack.is(ItemTags.AXES) || stack.is(ItemTags.PICKAXES)
                || stack.is(ItemTags.SHOVELS) || stack.is(ItemTags.HOES);
    }
}
