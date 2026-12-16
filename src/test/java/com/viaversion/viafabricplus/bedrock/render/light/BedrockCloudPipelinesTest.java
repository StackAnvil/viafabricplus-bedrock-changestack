package com.viaversion.viafabricplus.bedrock.render.light;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.viaversion.viafabricplus.bedrock.render.BedrockShaderPipelines;
import java.util.HashSet;
import java.util.stream.Stream;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

class BedrockCloudPipelinesTest {
    @ParameterizedTest
    @MethodSource("cloudPipelines")
    void preservesRenderStateAndLeavesUnsupportedContextUnchanged(final RenderPipeline original) {
        final RenderPipeline nativePipeline = BedrockCloudPipelines.select(original, true);
        assertNotSame(original, nativePipeline);
        assertSame(original, BedrockShaderPipelines.equivalent(nativePipeline));
        assertSame(original, BedrockCloudPipelines.select(original, false));
        assertEquals(original.getShaderDefines(), nativePipeline.getShaderDefines());
        // The public builder stores layouts as a set; shader bindings are resolved by uniform name.
        assertEquals(new HashSet<>(original.getBindGroupLayouts()), new HashSet<>(nativePipeline.getBindGroupLayouts()));
        assertEquals(original.getColorTargetStates(), nativePipeline.getColorTargetStates());
        assertEquals(original.getDepthStencilState(), nativePipeline.getDepthStencilState());
        assertEquals(original.getPolygonMode(), nativePipeline.getPolygonMode());
        assertEquals(original.isCull(), nativePipeline.isCull());
        assertEquals(original.getVertexFormatBindings(), nativePipeline.getVertexFormatBindings());
        assertEquals(original.getPrimitiveTopology(), nativePipeline.getPrimitiveTopology());
        assertEquals(original.pushConstantSize(), nativePipeline.pushConstantSize());
        assertSame(RenderPipelines.LEASH, BedrockCloudPipelines.select(RenderPipelines.LEASH, true));
        assertEquals(2, BedrockCloudPipelines.PIPELINES.size());
    }

    private static Stream<RenderPipeline> cloudPipelines() {
        return Stream.of(false, true).map(cull -> RenderPipelines.clouds(new RenderPipelines.CloudParameters(cull)));
    }
}
