package com.viaversion.viafabricplus.bedrock.appearance;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

final class BedrockItemAnimationTest {
    private static Object query(
            final Map<String, Object> queries, final String name, final List<Object> arguments) {
        final Object supplied = queries.get(name);
        return supplied instanceof BedrockActorAnimation.Query function
                ? function.evaluate(arguments)
                : supplied;
    }

    @Test
    void separatesEquippedAndRenderedHandsAndRejectsInvalidSlots() {
        final var bow = new BedrockItemAnimation.Item("bow", 72000, false);
        final var crossbow = new BedrockItemAnimation.Item("crossbow", 25, true);
        final var items =
                new BedrockItemAnimation(bow, crossbow, BedrockItemAnimation.Item.EMPTY, bow, 12);
        final var queries = items.queries();
        assertEquals("", query(queries, "get_equipped_item_name", List.of(0, 1)));
        assertEquals("bow", query(queries, "get_equipped_item_name", List.of("off_hand", 1)));
        assertEquals("crossbow", query(queries, "get_equipped_item_name", List.of(1.9F)));
        assertEquals("", query(queries, "get_equipped_item_name", List.of(2)));
        assertEquals("", query(queries, "get_equipped_item_name", List.of(Float.NaN)));
        assertEquals(true, query(queries, "item_is_charged", List.of("off_hand")));
        assertEquals(false, query(queries, "item_is_charged", List.of(2)));
        assertEquals(0F, query(queries, "item_remaining_use_duration", List.of(0, 1)));
        assertEquals(0.48F, query(queries, "item_remaining_use_duration", List.of("off_hand", 1)));
    }

    @Test
    void separatesStartupCyclesTridentChargeAndStoppedUse() {
        final var food = new BedrockItemAnimation.Item("apple", 32, false);
        final var startup = new BedrockItemAnimation.Use(food, 28, false).variables();
        assertEquals(0.5F, startup.get("use_item_startup_progress"));
        assertEquals(0F, startup.get("use_item_interval_progress"));
        final var cycle = new BedrockItemAnimation.Use(food, 21, false).variables();
        assertEquals(1F, cycle.get("use_item_startup_progress"));
        assertEquals(0.75F, cycle.get("use_item_interval_progress"));
        assertEquals(0F, cycle.get("charge_amount"));
        final var trident = new BedrockItemAnimation.Item("trident", 72000, false);
        final var charge = new BedrockItemAnimation.Use(trident, 71995, true).variables();
        assertEquals(1F, charge.get("is_brandishing_spear"));
        assertEquals(0.5F, charge.get("charge_amount"));
        assertEquals(
                0F,
                new BedrockItemAnimation.Use(trident, 0, true)
                        .variables()
                        .get("is_brandishing_spear"));
        assertTrue(
                new BedrockItemAnimation.Use(BedrockItemAnimation.Item.EMPTY, 0, true)
                        .variables().values().stream().allMatch(value -> value == 0));
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "STACKANVIL_ITEM_ACTIONS", matches = ".+")
    void matchesNativeActiveUseTimingAndTridentState() throws Exception {
        final Path fixtures = Path.of(System.getenv("STACKANVIL_ITEM_ACTIONS"));
        for (final var raw :
                JsonParser.parseString(Files.readString(fixtures.resolve("native-food.json")))
                        .getAsJsonArray()) {
            final var row = raw.getAsJsonObject();
            final var active =
                    row.get("active").getAsBoolean()
                            ? new BedrockItemAnimation.Item(
                                    "food", row.get("max").getAsInt(), false)
                            : BedrockItemAnimation.Item.EMPTY;
            final var variables =
                    new BedrockItemAnimation.Use(active, row.get("remaining").getAsInt(), false)
                            .variables();
            assertEquals(
                    row.get("startup").getAsFloat(),
                    variables.get("use_item_startup_progress"),
                    row.toString());
            assertEquals(
                    row.get("interval").getAsFloat(),
                    variables.get("use_item_interval_progress"),
                    row.toString());
        }
        for (final var raw :
                JsonParser.parseString(Files.readString(fixtures.resolve("native-actions.json")))
                        .getAsJsonArray()) {
            final var row = raw.getAsJsonObject();
            final var active =
                    row.get("using").getAsBoolean()
                            ? new BedrockItemAnimation.Item("fixture", 32, false)
                            : BedrockItemAnimation.Item.EMPTY;
            final var variables =
                    new BedrockItemAnimation.Use(
                                    active,
                                    row.get("remaining").getAsInt(),
                                    row.get("action").getAsInt() == 6)
                            .variables();
            assertEquals(
                    row.get("spear").getAsFloat(),
                    variables.get("is_brandishing_spear"),
                    row.toString());
            assertEquals(
                    row.get("charge").getAsFloat(), variables.get("charge_amount"), row.toString());
            assertEquals(
                    row.get("startup").getAsFloat(),
                    variables.get("use_item_startup_progress"),
                    row.toString());
            assertEquals(
                    row.get("interval").getAsFloat(),
                    variables.get("use_item_interval_progress"),
                    row.toString());
        }
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "STACKANVIL_ITEM_QUERIES", matches = ".+")
    void matchesIndependentNativeDurationAndChargedQueries() throws Exception {
        final var fixture =
                JsonParser.parseString(
                                Files.readString(Path.of(System.getenv("STACKANVIL_ITEM_QUERIES"))))
                        .getAsJsonObject();
        for (final var raw : fixture.getAsJsonArray("remaining")) {
            final var row = raw.getAsJsonObject();
            if (row.get("legacy").getAsBoolean()) continue;
            final var main =
                    row.get("main_empty").getAsBoolean()
                            ? BedrockItemAnimation.Item.EMPTY
                            : new BedrockItemAnimation.Item(
                                    "crossbow", row.get("main_max").getAsInt(), false);
            final var off =
                    new BedrockItemAnimation.Item("bow", row.get("off_max").getAsInt(), false);
            final var items =
                    new BedrockItemAnimation(main, off, main, off, row.get("remaining").getAsInt());
            assertEquals(
                    row.get("value").getAsFloat(),
                    ((Number)
                                    query(
                                            items.queries(),
                                            "item_remaining_use_duration",
                                            arguments(row.get("args"))))
                            .floatValue(),
                    row.toString());
        }
        for (final var raw : fixture.getAsJsonArray("charged")) {
            final var row = raw.getAsJsonObject();
            final var main =
                    new BedrockItemAnimation.Item("crossbow", 25, row.get("main").getAsBoolean());
            final var off =
                    new BedrockItemAnimation.Item("crossbow", 25, row.get("off").getAsBoolean());
            final var items = new BedrockItemAnimation(main, off, main, off, 0);
            assertEquals(
                    row.get("value").getAsFloat() != 0,
                    query(items.queries(), "item_is_charged", arguments(row.get("args"))),
                    row.toString());
        }
        for (final var raw : fixture.getAsJsonArray("main")) {
            final var row = raw.getAsJsonObject();
            final var main =
                    row.get("empty").getAsBoolean()
                            ? BedrockItemAnimation.Item.EMPTY
                            : new BedrockItemAnimation.Item("crossbow", 25, false);
            final var items =
                    new BedrockItemAnimation(
                            main,
                            BedrockItemAnimation.Item.EMPTY,
                            main,
                            BedrockItemAnimation.Item.EMPTY,
                            row.get("remaining").getAsInt());
            assertEquals(
                    row.get("max").getAsFloat(),
                    ((Number) query(items.queries(), "main_hand_item_max_duration", List.of()))
                            .floatValue());
            assertEquals(
                    row.get("use").getAsFloat(),
                    ((Number) query(items.queries(), "main_hand_item_use_duration", List.of()))
                            .floatValue());
        }
    }

    private static List<Object> arguments(final JsonElement value) {
        final List<Object> arguments = new ArrayList<>();
        for (final var item : value.getAsJsonArray())
            arguments.add(
                    item.getAsJsonPrimitive().isString() ? item.getAsString() : item.getAsDouble());
        return List.copyOf(arguments);
    }
}
