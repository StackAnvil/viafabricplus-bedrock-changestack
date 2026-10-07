package com.viaversion.viafabricplus.bedrock.screen.form;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class BedrockFormPresentationTest {
    @Test
    void restoresOnlyTheSelectedSliderSubtreeBeforeMeasuringAndKeepsItsIdentities() {
        final var normal = state("normal", true);
        final var hover = state("over", false);
        final var unrelated = node("unrelated", "panel", false);
        final var slider = node("range", "slider", true, normal, hover, unrelated);
        slider.properties().addProperty("input", 17);
        slider.properties().addProperty("default_control", "normal");
        slider.properties().addProperty("hover_control", "over");
        for (final boolean hovered : new boolean[] {false, true, false, true}) {
            BedrockFormPresentation.updateSliderStates(slider, _ -> hovered, _ -> false);
            assertFalse(BedrockFormPresentation.updateSliderStates(slider, _ -> hovered, _ -> false));
            final var box = layout(slider);
            final var active = box.children().get(hovered ? 1 : 0);
            final var inactive = box.children().get(hovered ? 0 : 1);
            assertSame(hovered ? hover : normal, active.node());
            assertEquals(30, active.bounds().width());
            assertEquals(30, active.children().getFirst().bounds().width());
            assertEquals(0, inactive.bounds().width());
            assertEquals(0, inactive.children().getFirst().bounds().width());
            assertEquals(0, active.children().get(1).bounds().width());
            assertEquals(0, active.children().get(1).children().getFirst().bounds().width());
            assertEquals(0, box.children().get(2).bounds().width());
            final var draws = BedrockFormPresentation.draws(box, _ -> hovered);
            assertTrue(draws.stream().anyMatch(draw -> draw.box().node() == active.children().getFirst().node()));
            assertFalse(draws.stream().anyMatch(draw -> draw.box().node() == inactive.node()));
            assertFalse(unrelated.flag("visible", true));
            assertEquals(17, slider.properties().get("input").getAsInt());
        }
        hover.children().get(1).properties().addProperty("visible_when_active", true);
        assertTrue(BedrockFormPresentation.updateSliderStates(slider, _ -> true, _ -> false));
        assertEquals(30, layout(slider).children().get(1).children().get(1).bounds().width());
        assertEquals(30, layout(slider).children().get(1).children().get(1).children().getFirst().bounds().width());
    }

    @Test
    void appliesLockedThenIndentThenHoverThenDefaultThumbPriority() {
        for (final boolean enabled : new boolean[] {false, true}) {
            for (final boolean hovered : new boolean[] {false, true}) {
                for (final boolean selected : new boolean[] {false, true}) {
                    final var thumb = thumb();
                    thumb.properties().addProperty("enabled", enabled);
                    BedrockFormPresentation.updateSliderStates(thumb, _ -> hovered, _ -> selected);
                    final int activeIndex = !enabled ? 2 : selected ? 3 : hovered ? 1 : 0;
                    final var box = layout(thumb);
                    for (int index = 0; index < box.children().size(); index++) {
                        assertEquals(index == activeIndex ? 30 : 0, box.children().get(index).bounds().width());
                    }
                    final var draws = BedrockFormPresentation.draws(box, _ -> hovered);
                    assertTrue(draws.stream().anyMatch(draw -> draw.box().node() == box.children().get(activeIndex).node()));
                    assertTrue(draws.stream().allMatch(draw -> draw.enabled() == enabled));
                    assertEquals(23, thumb.properties().get("input").getAsInt());
                }
            }
        }
    }

    @Test
    void inheritsDisabledOwnersAndResetsHiddenOwnersWithoutLosingTheirState() {
        final var thumb = thumb();
        final var owner = node("owner", "panel", true, thumb);
        owner.properties().addProperty("enabled", false);
        BedrockFormPresentation.updateSliderStates(owner, _ -> true, _ -> true);
        assertEquals(30, layout(owner).children().getFirst().children().get(2).bounds().width());
        owner.properties().addProperty("visible", false);
        assertTrue(BedrockFormPresentation.updateSliderStates(owner, _ -> true, _ -> true));
        assertTrue(thumb.children().stream().noneMatch(child -> child.flag("visible", true)));
        assertTrue(BedrockFormPresentation.draws(layout(owner), _ -> true).isEmpty());
        owner.properties().addProperty("visible", true);
        owner.properties().addProperty("enabled", true);
        assertTrue(BedrockFormPresentation.updateSliderStates(owner, _ -> true, _ -> true));
        final var box = layout(owner).children().getFirst();
        assertSame(thumb, box.node());
        assertEquals(30, box.children().get(3).bounds().width());
        assertEquals(0, box.children().get(2).bounds().width());
    }

    @Test
    void leavesOtherControlVisibilityAndResponseOwnershipUntouched() {
        final var hidden = state("hidden", false);
        final var button = node("button", "button", true, hidden);
        button.properties().addProperty("hover_control", "hidden");
        final var response = new BedrockFormScene.Node(button.name(), button.type(), button.properties(), button.children(), 7);
        assertFalse(BedrockFormPresentation.updateSliderStates(response, _ -> true, _ -> true));
        assertFalse(hidden.flag("visible", true));
        assertEquals(0, layout(response).children().getFirst().bounds().width());
        assertEquals(7, response.action());
        assertEquals(1, response.children().size());
    }

    private static BedrockFormScene.Node thumb() {
        final var thumb = node("thumb", "slider_box", true,
            state("normal", true), state("over", false), state("locked", false), state("indent", false));
        thumb.properties().addProperty("input", 23);
        thumb.properties().addProperty("default_control", "normal");
        thumb.properties().addProperty("hover_control", "over");
        thumb.properties().addProperty("locked_control", "locked");
        thumb.properties().addProperty("indent_control", "indent");
        return thumb;
    }

    private static BedrockFormScene.Node state(final String name, final boolean visible) {
        final var image = node(name + "_image", "image", visible);
        image.properties().addProperty("visible_when_active", true);
        final var nestedImage = node(name + "_nested_image", "image", false);
        nestedImage.properties().addProperty("visible_when_active", true);
        final var conditional = node(name + "_conditional", "panel", false, nestedImage);
        conditional.properties().addProperty("visible_when_active", false);
        final var state = node(name, "panel", visible, image, conditional);
        state.properties().addProperty("visible_when_active", visible);
        return state;
    }

    private static BedrockFormScene.Node node(final String name, final String type, final boolean visible,
                                              final BedrockFormScene.Node... children) {
        final JsonObject properties = new JsonObject();
        properties.addProperty("visible", visible);
        final JsonArray size = new JsonArray();
        size.add(30);
        size.add(12);
        properties.add("size", size);
        return new BedrockFormScene.Node(name, type, properties, List.of(children), Integer.MIN_VALUE);
    }

    private static BedrockFormLayout.Box layout(final BedrockFormScene.Node root) {
        return new BedrockFormLayout(_ -> new BedrockFormLayout.Size(0, 0)).layout(root, 300, 200, Map.of());
    }
}
