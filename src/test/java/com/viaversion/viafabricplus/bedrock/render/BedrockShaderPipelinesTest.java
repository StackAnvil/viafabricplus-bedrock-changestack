package com.viaversion.viafabricplus.bedrock.render;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

final class BedrockShaderPipelinesTest {
    @Test
    void mapsEveryActorMaterialToTheMatchingShaderFamilyWithoutChangingNativeState() {
        for (final boolean cull : new boolean[] {false, true}) {
            for (final boolean unlit : new boolean[] {false, true}) {
                for (final boolean emissive : new boolean[] {false, true}) {
                    for (final boolean nether : new boolean[] {false, true}) {
                        final var actor = BedrockActorRenderTypes.selectPipeline(cull, unlit, emissive, nether);
                        final var expected = emissive ? RenderPipelines.EYES
                            : unlit ? RenderPipelines.ENTITY_CUTOUT_Z_OFFSET
                            : cull ? RenderPipelines.ENTITY_CUTOUT_CULL : RenderPipelines.ENTITY_CUTOUT;
                        assertSame(expected, BedrockShaderPipelines.equivalent(actor));
                        if (emissive) assertTrue(Float.isNaN(BedrockShaderPipelines.alphaReference(actor)));
                        else assertEquals(0.5F, BedrockShaderPipelines.alphaReference(actor));
                        assertEquals(expected.getVertexFormatBindings(), actor.getVertexFormatBindings());
                        assertEquals(cull, actor.isCull());
                        assertSame(actor, BedrockActorRenderTypes.selectPipeline(cull, unlit, emissive, nether));
                    }
                }
            }
        }
    }

    @Test
    void guiPortraitsBlendWithoutChangingWorldMaterialPipelines() {
        for (final boolean cull : new boolean[] {false, true}) {
            for (final boolean unlit : new boolean[] {false, true}) {
                for (final boolean emissive : new boolean[] {false, true}) {
                    final var gui = BedrockActorRenderTypes.selectGuiPipeline(cull, unlit, emissive);
                    final var world = BedrockActorRenderTypes.selectPipeline(cull, unlit, emissive, false);
                    assertSame(RenderPipelines.ENTITY_TRANSLUCENT, BedrockShaderPipelines.equivalent(gui));
                    assertEquals(cull, gui.isCull());
                    assertEquals(world.getVertexFormatBindings(), gui.getVertexFormatBindings());
                    assertNotEquals(world.getColorTargetStates(), gui.getColorTargetStates());
                    assertTrue(BedrockActorRenderTypes.PIPELINES.contains(gui));
                    assertNotSame(gui, world);
                }
            }
        }
    }

    @Test
    void bypassesWorldLightWithoutChangingOrdinaryActorLight() {
        for (final int light : new int[] {0, 0x80, 0x900050, net.minecraft.util.LightCoordsUtil.FULL_BRIGHT}) {
            assertEquals(light, BedrockActorRenderTypes.lightCoords(light, false));
            assertEquals(net.minecraft.util.LightCoordsUtil.FULL_BRIGHT, BedrockActorRenderTypes.lightCoords(light, true));
        }
    }

    @Test
    void leavesUnregisteredPipelinesAndSeparatelyBuiltPipelinesUnchanged() {
        assertSame(RenderPipelines.ENTITY_CUTOUT, BedrockShaderPipelines.equivalent(RenderPipelines.ENTITY_CUTOUT));
        final var custom = RenderPipeline.builder(RenderPipelines.ENTITY_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath("test", "shader_equivalent")).build();
        assertSame(custom, BedrockShaderPipelines.equivalent(custom));
        assertTrue(Float.isNaN(BedrockShaderPipelines.alphaReference(custom)));
        assertSame(custom, BedrockShaderPipelines.register(custom, RenderPipelines.EYES));
        assertSame(RenderPipelines.EYES, BedrockShaderPipelines.equivalent(custom));
    }
}
