package com.viaversion.viafabricplus.bedrock.block;

import com.google.gson.JsonParser;
import com.google.gson.JsonParseException;
import net.raphimc.viabedrock.protocol.rewriter.resourcepack.CustomBlockModel;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BedrockBlockModelBoundsTest {

    @Test
    void retainsExplicitExtendedCoordinatesAndLeavesOrdinaryValidationToJava() {
        final var element = JsonParser.parseString("{\"from\":[4,2,-17],\"to\":[12,5,33]}").getAsJsonObject();
        assertNull(BedrockBlockModelBounds.position(element, "from"));
        element.addProperty(CustomBlockModel.EXTENDED_BOUNDS, true);
        assertEquals(new Vector3f(4, 2, -17), BedrockBlockModelBounds.position(element, "from"));
        assertEquals(new Vector3f(12, 5, 33), BedrockBlockModelBounds.position(element, "to"));
        element.addProperty(CustomBlockModel.EXTENDED_BOUNDS, false);
        assertNull(BedrockBlockModelBounds.position(element, "to"));
    }

    @Test
    void rejectsMalformedOrUnboundedExtendedGeometry() {
        for (String coordinates : new String[]{"[]", "[1,2]", "[1,2,3,4]", "[null,0,0]", "[4096,0,0]", "[0,-4096,0]", "[0,0,1e400]"}) {
            final var element = JsonParser.parseString("{\"from\":" + coordinates + "}").getAsJsonObject();
            element.addProperty(CustomBlockModel.EXTENDED_BOUNDS, true);
            assertThrows(JsonParseException.class, () -> BedrockBlockModelBounds.position(element, "from"));
        }
    }
}
