package com.viaversion.viafabricplus.bedrock.appearance;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Map;

final class BedrockClassicOptionsTest {
    @Test
    void distinguishesMissingFlagsFromExplicitFalse() throws IOException {
        final var absent = BedrockClassicOptions.read(new JsonObject());
        final var explicit =
                BedrockClassicOptions.read(
                        JsonParser.parseString("{\"hide_armor\":false}").getAsJsonObject());
        assertEquals(BedrockClassicOptions.EMPTY, absent);
        assertEquals(Map.of("hide_armor", false), explicit.rendering());
        assertNotEquals(absent, explicit);
        assertEquals(explicit, BedrockClassicOptions.read(explicit.write()));
    }

    @Test
    void rejectsMalformedAliasesAndFlags() {
        for (final String data :
                new String[] {
                    "{\"animations\":[]}", "{\"animations\":{\"move.arms\":true}}",
                            "{\"animations\":{\"move.arms\":{}}}",
                    "{\"animations\":{\"move.arms\":\"textures/not-an-animation\"}}",
                            "{\"hide_armor\":\"false\"}", "{\"enable_attachables\":null}"
                }) {
            assertThrows(
                    IOException.class,
                    () ->
                            BedrockClassicOptions.read(
                                    JsonParser.parseString(data).getAsJsonObject()));
        }
        final JsonObject aliases = new JsonObject(), definition = new JsonObject();
        for (int index = 0; index < 129; index++)
            aliases.addProperty("move" + index, "animation.player.move.arms");
        definition.add("animations", aliases);
        assertThrows(IOException.class, () -> BedrockClassicOptions.read(definition));
    }
}
