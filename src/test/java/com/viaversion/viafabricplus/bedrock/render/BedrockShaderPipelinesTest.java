package com.viaversion.viafabricplus.bedrock.render;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

final class BedrockShaderPipelinesTest {
    @Test
    void mapsEveryActorMaterialToTheMatchingShaderFamilyWithoutChangingNativeState() {
        assertEquals(12, BedrockActorRenderTypes.PIPELINES.size());
        for (final boolean cull : new boolean[] {false, true}) {
            for (final boolean unlit : new boolean[] {false, true}) {
                for (final boolean emissive : new boolean[] {false, true}) {
                    for (final boolean nether : new boolean[] {false, true}) {
                        final var actor = BedrockActorRenderTypes.selectPipeline(cull, unlit, emissive, nether);
                        final var expected = unlit || emissive ? RenderPipelines.EYES
                            : cull ? RenderPipelines.ENTITY_CUTOUT_CULL : RenderPipelines.ENTITY_CUTOUT;
                        assertSame(expected, BedrockShaderPipelines.equivalent(actor));
                        assertEquals(expected.getVertexFormatBindings(), actor.getVertexFormatBindings());
                        assertEquals(cull, actor.isCull());
                        assertSame(actor, BedrockActorRenderTypes.selectPipeline(cull, unlit, emissive, nether));
                    }
                }
            }
        }
    }

    @Test
    void leavesUnregisteredPipelinesAndSeparatelyBuiltPipelinesUnchanged() {
        assertSame(RenderPipelines.ENTITY_CUTOUT, BedrockShaderPipelines.equivalent(RenderPipelines.ENTITY_CUTOUT));
        final var custom = RenderPipeline.builder(RenderPipelines.ENTITY_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath("test", "shader_equivalent")).build();
        assertSame(custom, BedrockShaderPipelines.equivalent(custom));
        assertSame(custom, BedrockShaderPipelines.register(custom, RenderPipelines.EYES));
        assertSame(RenderPipelines.EYES, BedrockShaderPipelines.equivalent(custom));
    }
}
