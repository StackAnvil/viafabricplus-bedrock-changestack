package com.viaversion.viafabricplus.bedrock.json;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

final class GsonTreesTest {
    private static final String DOCUMENT = """
        {"format": 1, "scale": 0.1, "huge": 18446744073709551616, "exact": 1.50, "flag": false, "none": null,
         "text": "minecraft:player", "bones": [{"pivot": [0, 24.0, -1e3]}, []]}""";

    @Test
    void copiesMatchParsingTheSerializedTreeInBothDirections() {
        final var minecraft = JsonParser.parseString(DOCUMENT);
        final var viaVersion = com.viaversion.viaversion.libs.gson.JsonParser.parseString(DOCUMENT);

        assertEquals(minecraft, GsonTrees.toMinecraft(viaVersion));
        assertEquals(viaVersion, GsonTrees.toViaVersion(minecraft));
        assertEquals("1.50", GsonTrees.toViaVersion(minecraft).getAsJsonObject().get("exact").getAsString());
        assertEquals("18446744073709551616", GsonTrees.toMinecraft(viaVersion).getAsJsonObject().get("huge").getAsString());
    }

    @Test
    void rejectsNestingThatGsonWouldNotParse() {
        final String deep = "[".repeat(GsonTrees.MAX_DEPTH + 1) + "]".repeat(GsonTrees.MAX_DEPTH + 1);
        final var lenient = new com.viaversion.viaversion.libs.gson.JsonArray();
        var current = lenient;
        for (int depth = 0; depth < GsonTrees.MAX_DEPTH; depth++) {
            final var child = new com.viaversion.viaversion.libs.gson.JsonArray();
            current.add(child);
            current = child;
        }
        assertThrows(RuntimeException.class, () -> JsonParser.parseString(deep));
        assertThrows(IllegalArgumentException.class, () -> GsonTrees.toMinecraft(lenient));
    }
}
