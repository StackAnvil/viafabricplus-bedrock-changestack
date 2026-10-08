package com.viaversion.viafabricplus.bedrock.screen.ui;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import com.viaversion.viafabricplus.bedrock.render.BedrockGuiActorContext;
import java.util.List;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

final class NativeUiActorPortraitsTest {
    @Test
    void resolvesSignedUniqueIdPrefixesAndRejectsWrongTypedOrOverflowValues() {
        for (final long id : new long[] {Long.MIN_VALUE, -1, 0, 150150, Long.MAX_VALUE}) {
            final var node = node();
            node.properties().getAsJsonObject("property_bag").addProperty("#entity_id", " \t" + id + "suffix");
            assertEquals(id, NativeUiActorPortraits.uniqueId(node));
        }
        final var node = node();
        assertEquals(-1, NativeUiActorPortraits.uniqueId(node));
        node.properties().getAsJsonObject("property_bag").addProperty("#entity_id", 150150);
        assertThrows(IllegalArgumentException.class, () -> NativeUiActorPortraits.uniqueId(node));
        for (final var malformed : List.of("", "+", "actor150150", "9223372036854775808")) {
            node.properties().getAsJsonObject("property_bag").addProperty("#entity_id", malformed);
            assertThrows(IllegalArgumentException.class, () -> NativeUiActorPortraits.uniqueId(node));
        }
    }

    @Test
    void usesNativeCachedBoxAndMouseAnglesWithoutHeightAutoFit() {
        final var rect = new NativeUiLayout.Rect(10, 20, 60, 90);
        final var ordinary = NativeUiActorPortraits.camera(rect, 0, 0, 0);
        assertEquals(15.707963F, ordinary.pitch(), .00001F);
        assertEquals(-24.980915F, ordinary.yaw(), .00001F);
        assertEquals(60, ordinary.scale());
        assertEquals(new NativeUiActorPortraits.Camera(0, -0F, 60), NativeUiActorPortraits.camera(rect, 1, 40, 65));
        final var mouse = NativeUiActorPortraits.camera(rect, 1, 80, 25);
        assertEquals(-15.707963F, mouse.pitch(), .00001F);
        assertEquals(-15.707963F, mouse.yaw(), .00001F);
        assertEquals(mouse, NativeUiActorPortraits.camera(new NativeUiLayout.Rect(10, 55, 60, 20), 1, 80, 25));
    }

    @Test
    void centersTheActorAtEveryPitchAndGuiScaleWithoutChangingNativeCameraUnits() {
        for (final int guiScale : new int[] {1, 2, 3}) {
            for (final float height : new float[] {.6F, 1.5F, 1.8F}) {
                for (final float pitch : new float[] {-30, 0, 30}) {
                    final var rotation = new Quaternionf().rotateX((float) Math.toRadians(pitch));
                    final var translation = NativeUiActorPortraits.centeredTranslation(rotation, height);
                    final var pose = new PoseStack();
                    pose.translate(30 * guiScale, 45 * guiScale, 0);
                    pose.scale(60 * guiScale, 60 * guiScale, -60 * guiScale);
                    BedrockGuiActorContext.correctPose(pose, 60, guiScale);
                    pose.translate(translation.x, translation.y, translation.z);
                    pose.rotate(rotation);
                    final var center = pose.last().pose().transformPosition(new Vector3f(0, height / 2F, 0));
                    assertEquals(30 * guiScale, center.x, .0001F);
                    assertEquals(45 * guiScale, center.y, .0001F);
                    assertEquals(-5, center.z, .0001F);
                    final var feet = pose.last().pose().transformPosition(new Vector3f());
                    final var head = pose.last().pose().transformPosition(new Vector3f(0, height, 0));
                    assertEquals(90 * guiScale, feet.y + head.y, .0001F);
                    assertEquals(60 * guiScale * height * Math.cos(Math.toRadians(pitch)),
                            feet.y - head.y, .0001F);
                    assertEquals(pitch == 0 ? 0 : -Math.sin(Math.toRadians(pitch)) * height,
                            feet.z - head.z, .0001F);
                }
            }
        }
    }

    @Test
    void preservesAuthoredClippingInsteadOfInventingAHeightFit() {
        final var rotation = new Quaternionf();
        final var translation = NativeUiActorPortraits.centeredTranslation(rotation, 1.8F);
        final var pose = new PoseStack();
        pose.translate(27.5F, 45, 0);
        pose.scale(54.72F, 54.72F, -54.72F);
        BedrockGuiActorContext.correctPose(pose, 54.72F, 1);
        pose.translate(translation.x, translation.y, translation.z);
        final var feet = pose.last().pose().transformPosition(new Vector3f());
        final var head = pose.last().pose().transformPosition(new Vector3f(0, 1.8F, 0));
        assertTrue(head.y < 0);
        assertTrue(feet.y > 90);
        assertEquals(54.72F * 1.8F, feet.y - head.y, .0001F);
    }

    @Test
    void rejectsInvalidActorHeight() {
        for (final float height : new float[] {0, -1, Float.NaN, Float.POSITIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class,
                    () -> NativeUiActorPortraits.centeredTranslation(new Quaternionf(), height));
        }
    }

    private static NativeUiScene.Node node() {
        final JsonObject properties = new JsonObject();
        properties.add("property_bag", new JsonObject());
        return new NativeUiScene.Node("portrait", "custom", properties, List.of(), Integer.MIN_VALUE);
    }
}
