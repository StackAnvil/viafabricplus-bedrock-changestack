package com.viaversion.viafabricplus.bedrock.render.compat.iris;

import com.viaversion.viafabricplus.bedrock.render.BedrockShaderAlpha;
import io.github.douira.glsl_transformer.ast.transform.JobParameters;
import io.github.douira.glsl_transformer.ast.transform.SingleASTTransformer;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import java.util.Set;
import net.irisshaders.iris.gl.blending.AlphaTest;
import net.irisshaders.iris.gl.blending.AlphaTestFunction;
import net.irisshaders.iris.gl.state.ShaderAttributeInputs;
import net.irisshaders.iris.pipeline.transform.Patch;
import net.irisshaders.iris.pipeline.transform.PatchShaderType;
import net.irisshaders.iris.pipeline.transform.parameter.VanillaParameters;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.lwjgl.egl.EGL;
import org.lwjgl.opengl.GL;
import org.lwjgl.system.MemoryStack;

import static org.junit.jupiter.api.Assertions.*;
import static org.lwjgl.egl.EGL10.*;
import static org.lwjgl.egl.EGL14.*;
import static org.lwjgl.egl.KHRCreateContext.*;
import static org.lwjgl.opengl.GL33C.*;

/** Real driver coverage checks. Enable with EGL_PLATFORM=surfaceless on Mesa machines. */
@EnabledIfEnvironmentVariable(named = "STACKANVIL_IRIS_ALPHA_GPU_TESTS", matches = "1")
final class BedrockIrisAlphaGpuTest {
    @Test
    void testsSourceCoverageAndRestoresEveryJavaComparisonInSharedPrograms() {
        final long display = eglGetDisplay(EGL_DEFAULT_DISPLAY);
        assertNotEquals(EGL_NO_DISPLAY, display);
        long surface = EGL_NO_SURFACE;
        long context = EGL_NO_CONTEXT;
        try (var stack = MemoryStack.stackPush()) {
            final var major = stack.mallocInt(1);
            final var minor = stack.mallocInt(1);
            assertTrue(eglInitialize(display, major, minor));
            EGL.createDisplayCapabilities(display, major.get(0), minor.get(0));
            assertTrue(eglBindAPI(EGL_OPENGL_API));
            final var configs = stack.mallocPointer(1);
            final var count = stack.mallocInt(1);
            assertTrue(eglChooseConfig(display, stack.ints(EGL_SURFACE_TYPE, EGL_PBUFFER_BIT,
                EGL_RENDERABLE_TYPE, EGL_OPENGL_BIT, EGL_RED_SIZE, 8, EGL_GREEN_SIZE, 8,
                EGL_BLUE_SIZE, 8, EGL_ALPHA_SIZE, 8, EGL_NONE), configs, count));
            assertTrue(count.get(0) > 0);
            surface = eglCreatePbufferSurface(display, configs.get(0), stack.ints(EGL_WIDTH, 1, EGL_HEIGHT, 1, EGL_NONE));
            assertNotEquals(EGL_NO_SURFACE, surface);
            context = eglCreateContext(display, configs.get(0), EGL_NO_CONTEXT,
                stack.ints(EGL_CONTEXT_MAJOR_VERSION_KHR, 3, EGL_CONTEXT_MINOR_VERSION_KHR, 3,
                    EGL_CONTEXT_OPENGL_PROFILE_MASK_KHR, EGL_CONTEXT_OPENGL_CORE_PROFILE_BIT_KHR, EGL_NONE));
            assertNotEquals(EGL_NO_CONTEXT, context);
            assertTrue(eglMakeCurrent(display, surface, surface, context));
            GL.createCapabilities();
            verifyPrograms();
            assertEquals(GL_NO_ERROR, glGetError());
        } finally {
            GL.setCapabilities(null);
            eglMakeCurrent(display, EGL_NO_SURFACE, EGL_NO_SURFACE, EGL_NO_CONTEXT);
            if (context != EGL_NO_CONTEXT) eglDestroyContext(display, context);
            if (surface != EGL_NO_SURFACE) eglDestroySurface(display, surface);
            eglTerminate(display);
        }
    }

    private static void verifyPrograms() {
        final int vao = glGenVertexArrays();
        final int source = glGenTextures();
        final int override = glGenTextures();
        try {
            glBindVertexArray(vao);
            glVertexAttrib2f(0, 0.25F, 0.5F);
            glViewport(0, 0, 1, 1);
            glDisable(GL_BLEND);
            glDisable(GL_DEPTH_TEST);
            for (boolean fallback : new boolean[] {false, true}) {
                for (var function : AlphaTestFunction.values()) {
                    final int program = program(function, fallback);
                    try {
                        glUseProgram(program);
                        glUniform1i(glGetUniformLocation(program, "gtexture"), 1);
                        glUniform1f(glGetUniformLocation(program, "iris_currentAlphaTest"), 0.5F);
                        final var uniforms = new BedrockIrisAlphaUniforms(program);
                        for (float alpha : new float[] {0F, 127F / 255F, 0.5F, 128F / 255F, 1F}) {
                            texture(0, source, alpha, 1F - alpha);
                            texture(1, override, 1F, 1F);
                            for (float outputAlpha : new float[] {0F, 0.25F, 0.5F, 0.75F, 1F}) {
                                glUniform1f(glGetUniformLocation(program, "outputAlpha"), outputAlpha);
                                // Reuse the same program in both directions, without recompilation.
                                for (float reference : new float[] {0.5F, Float.NaN, 0.5F, Float.NaN}) {
                                    BedrockShaderAlpha.bind(reference, uniforms::bind);
                                    glClearColor(1, 0, 0, 1);
                                    glClear(GL_COLOR_BUFFER_BIT);
                                    glDrawArrays(GL_TRIANGLES, 0, 3);
                                    final boolean kept = Float.isNaN(reference) ? compare(function, outputAlpha) : alpha > 0.5F;
                                    try (var stack = MemoryStack.stackPush()) {
                                        final var pixel = stack.malloc(4);
                                        glReadPixels(0, 0, 1, 1, GL_RGBA, GL_UNSIGNED_BYTE, pixel);
                                        assertEquals(kept ? 0 : 255, Byte.toUnsignedInt(pixel.get(0)),
                                            () -> function + " source=" + alpha + " output=" + outputAlpha + " native=" + !Float.isNaN(reference));
                                        assertEquals(kept ? 255 : 0, Byte.toUnsignedInt(pixel.get(1)));
                                        if (kept) assertEquals(Math.round(outputAlpha * 255), Byte.toUnsignedInt(pixel.get(3)), 1);
                                    }
                                }
                            }
                        }
                    } finally {
                        glUseProgram(0);
                        glDeleteProgram(program);
                    }
                }
            }
        } finally {
            glDeleteTextures(source);
            glDeleteTextures(override);
            glDeleteVertexArrays(vao);
        }
    }

    private static boolean compare(final AlphaTestFunction function, final float alpha) {
        return switch (function) {
            case NEVER -> false;
            case LESS -> alpha < 0.5F;
            case EQUAL -> alpha == 0.5F;
            case LEQUAL -> alpha <= 0.5F;
            case GREATER -> alpha > 0.5F;
            case NOTEQUAL -> alpha != 0.5F;
            case GEQUAL -> alpha >= 0.5F;
            case ALWAYS -> true;
        };
    }

    private static void texture(final int unit, final int texture, final float first, final float second) {
        glActiveTexture(GL_TEXTURE0 + unit);
        glBindTexture(GL_TEXTURE_2D, texture);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
        try (var stack = MemoryStack.stackPush()) {
            final var pixels = stack.floats(0F, 1F, 0F, first, 0F, 1F, 0F, second);
            glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA32F, 2, 1, 0, GL_RGBA, GL_FLOAT, pixels);
        }
    }

    private static int program(final AlphaTestFunction function, final boolean fallback) {
        final String attribute = fallback ? "UV0" : "iris_UV0";
        final String vertex = """
            #version 330 core
            layout(location=0) in vec2 %s;
            out vec2 packUv;
            void main() {
                packUv = vec2(0.75, 0.5);
                vec2 pos = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2);
                gl_Position = vec4(pos * 2.0 - 1.0, 0.0, 1.0);
            }
            """.formatted(attribute);
        final String fragment = """
            #version 330 core
            uniform sampler2D gtexture;
            uniform float outputAlpha;
            uniform float iris_currentAlphaTest;
            in vec2 packUv;
            out vec4 fragColor;
            void main() {
                fragColor = vec4(texture(gtexture, packUv).rgb, outputAlpha);
                %s
            }
            """.formatted(BedrockIrisAlpha.javaAlphaTest(
                new AlphaTest(function, 0.5F).toExpression("fragColor.a", "iris_currentAlphaTest", "")));
        final int vs = shader(GL_VERTEX_SHADER, transformed(vertex, PatchShaderType.VERTEX, fallback));
        final int fs = shader(GL_FRAGMENT_SHADER, transformed(fragment, PatchShaderType.FRAGMENT, fallback));
        final int program = glCreateProgram();
        try {
            glAttachShader(program, vs);
            glAttachShader(program, fs);
            glLinkProgram(program);
            assertEquals(GL_TRUE, glGetProgrami(program, GL_LINK_STATUS), glGetProgramInfoLog(program));
            return program;
        } finally {
            glDeleteShader(vs);
            glDeleteShader(fs);
        }
    }

    private static String transformed(final String source, final PatchShaderType type, final boolean fallback) {
        if (fallback) return BedrockIrisAlpha.fallback(source, type == PatchShaderType.VERTEX);
        final var parameters = new VanillaParameters(Patch.VANILLA, new Object2ObjectOpenHashMap<>(), Set.of(),
            AlphaTest.ALWAYS, false, false, false, new ShaderAttributeInputs(true, true, false, false, false), false, false);
        parameters.type = type;
        final var transformer = new SingleASTTransformer<JobParameters>();
        transformer.setTransformation(tree -> BedrockIrisAlpha.transform(transformer, tree, parameters));
        return transformer.transform(source);
    }

    private static int shader(final int type, final String source) {
        final int shader = glCreateShader(type);
        glShaderSource(shader, source);
        glCompileShader(shader);
        assertEquals(GL_TRUE, glGetShaderi(shader, GL_COMPILE_STATUS), glGetShaderInfoLog(shader));
        return shader;
    }
}
