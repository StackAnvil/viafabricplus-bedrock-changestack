package com.viaversion.viafabricplus.bedrock.render.light;

import com.viaversion.viafabricplus.bedrock.render.EglTestContext;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.util.LightCoordsUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.lwjgl.system.MemoryStack;

import static org.junit.jupiter.api.Assertions.*;
import static org.lwjgl.opengl.GL33C.*;

/**
 * Draws a 16-pixel terrain quad through the add-on's terrain shaders, with block light 12 on its left vertices and 13
 * on its right ones. Native classic terrain samples the light image per pixel at the interpolated level / 15, so a
 * light image with a step between texels 12 and 13 must reach full brightness well before the right edge, where a
 * per-vertex sample would still blend the two vertex colors.
 */
@EnabledIfEnvironmentVariable(named = "STACKANVIL_LIGHTMAP_GPU_TESTS", matches = "1")
final class BedrockTerrainPixelLightGpuTest {
    private static final int WIDTH = 16;

    @Test
    void terrainSamplesTheLightImageAtEachPixelsInterpolatedLevel() {
        EglTestContext.run(() -> {
            final int program = program();
            final int vao = glGenVertexArrays(), vertices = glGenBuffers(), framebuffer = glGenFramebuffers();
            final int target = glGenTextures(), atlas = glGenTextures(), lightmap = glGenTextures();
            final int[] blocks = new int[5];
            glGenBuffers(blocks);
            try (final var stack = MemoryStack.stackPush()) {
                glUseProgram(program);
                block(program, "Globals", blocks[0], 0, stack.callocFloat(12));
                final FloatBuffer fog = stack.callocFloat(12);
                fog.put(4, 1000).put(5, 2000).put(6, 1000).put(7, 2000);
                block(program, "Fog", blocks[1], 1, fog);
                block(program, "Projection", blocks[2], 2, identity(stack.callocFloat(16)));
                final FloatBuffer terrain = identity(stack.callocFloat(20));
                glBindBuffer(GL_UNIFORM_BUFFER, blocks[3]);
                glBufferData(GL_UNIFORM_BUFFER, 80, GL_STATIC_DRAW);
                glBufferSubData(GL_UNIFORM_BUFFER, 0, terrain.limit(16));
                glBufferSubData(GL_UNIFORM_BUFFER, 64, stack.ints(1, 1));
                bind(program, "TerrainUniform", blocks[3], 3);
                block(program, "ChunkSection", blocks[4], 4, stack.floats(0, 0, 0, 1));

                image(atlas, 1, 1, stack.bytes((byte) -1, (byte) -1, (byte) -1, (byte) -1), GL_NEAREST);
                glUniform1i(glGetUniformLocation(program, "Sampler0"), 0);
                // Red steps from 0 to 255 between block texels 12 and 13 of the image.
                final ByteBuffer light = stack.calloc(16 * 16 * 4);
                for (int sky = 0; sky < 16; sky++) for (int block = 13; block < 16; block++) light.put((sky * 16 + block) * 4, (byte) -1);
                glActiveTexture(GL_TEXTURE1);
                image(lightmap, 16, 16, light, GL_LINEAR);
                glUniform1i(glGetUniformLocation(program, "Sampler2"), 1);

                final int left = BedrockTerrainLight.sampleCoords(LightCoordsUtil.pack(12, 0));
                final int right = BedrockTerrainLight.sampleCoords(LightCoordsUtil.pack(13, 0));
                final ByteBuffer quad = stack.calloc(4 * 32);
                for (final float[] corner : new float[][] {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}}) {
                    final int coords = corner[0] < 0 ? left : right;
                    quad.putFloat(corner[0]).putFloat(corner[1]).putFloat(0).putFloat(1).putFloat(1).putFloat(1).putFloat(1)
                        .putShort((short) (coords & 0xFFFF)).putShort((short) (coords >>> 16));
                }
                quad.flip();
                glBindVertexArray(vao);
                glBindBuffer(GL_ARRAY_BUFFER, vertices);
                glBufferData(GL_ARRAY_BUFFER, quad, GL_STATIC_DRAW);
                glEnableVertexAttribArray(0);
                glVertexAttribPointer(0, 3, GL_FLOAT, false, 32, 0);
                glEnableVertexAttribArray(1);
                glVertexAttribPointer(1, 4, GL_FLOAT, false, 32, 12);
                glVertexAttrib2f(2, .5F, .5F);
                glEnableVertexAttribArray(3);
                glVertexAttribIPointer(3, 2, GL_SHORT, 32, 28);

                glActiveTexture(GL_TEXTURE2);
                image(target, WIDTH, 1, null, GL_NEAREST);
                glBindFramebuffer(GL_FRAMEBUFFER, framebuffer);
                glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, target, 0);
                assertEquals(GL_FRAMEBUFFER_COMPLETE, glCheckFramebufferStatus(GL_FRAMEBUFFER));
                glViewport(0, 0, WIDTH, 1);
                glDisable(GL_CULL_FACE);
                glDisable(GL_DEPTH_TEST);
                glDrawArrays(GL_TRIANGLE_FAN, 0, 4);

                final ByteBuffer pixels = stack.malloc(WIDTH * 4);
                glReadPixels(0, 0, WIDTH, 1, GL_RGBA, GL_UNSIGNED_BYTE, pixels);
                // Light coordinates round to a sixteenth of a texel, up to 8 of 255 here. A per-vertex sample would
                // still be about 60 darker at pixel 10, where the per-pixel sample has reached full brightness.
                for (int x = 0; x < WIDTH; x++) {
                    final float level = 12 + (x + .5F) / WIDTH;
                    final float texel = level * 16 / 15 - .5F;
                    final float expected = Math.clamp(texel - 12, 0, 1) * 255;
                    assertEquals(expected, pixels.get(x * 4) & 0xFF, 8, "pixel " + x + " at block light " + level);
                }
            } finally {
                glUseProgram(0);
                glBindFramebuffer(GL_FRAMEBUFFER, 0);
                glBindVertexArray(0);
                glDeleteBuffers(blocks);
                glDeleteBuffers(vertices);
                glDeleteTextures(target);
                glDeleteTextures(atlas);
                glDeleteTextures(lightmap);
                glDeleteFramebuffers(framebuffer);
                glDeleteVertexArrays(vao);
                glDeleteProgram(program);
            }
        });
    }

    private static FloatBuffer identity(final FloatBuffer matrix) {
        return matrix.put(0, 1).put(5, 1).put(10, 1).put(15, 1);
    }

    private static void image(final int texture, final int width, final int height, final ByteBuffer pixels, final int filter) {
        glBindTexture(GL_TEXTURE_2D, texture);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, width, height, 0, GL_RGBA, GL_UNSIGNED_BYTE, pixels);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, filter);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, filter);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
    }

    private static void block(final int program, final String name, final int buffer, final int binding, final FloatBuffer data) {
        glBindBuffer(GL_UNIFORM_BUFFER, buffer);
        glBufferData(GL_UNIFORM_BUFFER, data, GL_STATIC_DRAW);
        bind(program, name, buffer, binding);
    }

    private static void bind(final int program, final String name, final int buffer, final int binding) {
        final int index = glGetUniformBlockIndex(program, name);
        assertNotEquals(GL_INVALID_INDEX, index, name);
        glBindBufferBase(GL_UNIFORM_BUFFER, binding, buffer);
        glUniformBlockBinding(program, index, binding);
    }

    private static int program() {
        final int vertex = shader(GL_VERTEX_SHADER, expand(resource("/assets/viafabricplus-bedrock/shaders/core/bedrock_terrain.vsh")));
        final int fragment = shader(GL_FRAGMENT_SHADER, expand(resource("/assets/viafabricplus-bedrock/shaders/core/bedrock_terrain.fsh")));
        final int program = glCreateProgram();
        try {
            glAttachShader(program, vertex);
            glAttachShader(program, fragment);
            glLinkProgram(program);
            assertEquals(GL_TRUE, glGetProgrami(program, GL_LINK_STATUS), glGetProgramInfoLog(program));
            return program;
        } finally {
            glDeleteShader(vertex);
            glDeleteShader(fragment);
        }
    }

    private static int shader(final int type, final String source) {
        final int shader = glCreateShader(type);
        glShaderSource(shader, source);
        glCompileShader(shader);
        assertEquals(GL_TRUE, glGetShaderi(shader, GL_COMPILE_STATUS), glGetShaderInfoLog(shader));
        return shader;
    }

    private static String expand(final String source) {
        return Pattern.compile("#include <([^:>]+):([^>]+)>").matcher(source).replaceAll(match ->
            Matcher.quoteReplacement(expand(resource("/assets/" + match.group(1) + "/shaders/include/" + match.group(2)))));
    }

    private static String resource(final String path) {
        try (final InputStream stream = BedrockTerrainPixelLightGpuTest.class.getResourceAsStream(path)) {
            assertNotNull(stream, path);
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (final IOException exception) {
            throw new AssertionError(exception);
        }
    }
}
