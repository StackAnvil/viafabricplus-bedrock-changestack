package com.viaversion.viafabricplus.bedrock.screen.ui;

import com.google.gson.JsonObject;
import java.util.List;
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

    private static NativeUiScene.Node node() {
        final JsonObject properties = new JsonObject();
        properties.add("property_bag", new JsonObject());
        return new NativeUiScene.Node("portrait", "custom", properties, List.of(), Integer.MIN_VALUE);
    }
}
