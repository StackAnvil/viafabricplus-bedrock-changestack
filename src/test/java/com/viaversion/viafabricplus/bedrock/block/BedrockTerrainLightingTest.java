package com.viaversion.viafabricplus.bedrock.block;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.raphimc.viabedrock.api.model.CustomBlockLighting;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class BedrockTerrainLightingTest {

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void mapsPhysicalCornersIndependentlyOfVertexOrderAcrossEveryFace() {
        final BlockAndTintGetter level = level(false);
        final CustomBlockLighting material = new CustomBlockLighting(2F, true);
        for (final Direction face : Direction.values()) {
            final int axis = face.getAxis().ordinal();
            final int inner = axis == 0 ? 2 : 0, outer = axis == 1 ? 2 : 1;
            for (final float plane : new float[]{0F, 0.5F, 1F}) {
                final float[][] positions = new float[4][3];
                for (int vertex = 0; vertex < 4; vertex++) {
                    positions[vertex][axis] = plane;
                    positions[vertex][inner] = (vertex & 1) == 0 ? 0.15F : 0.85F;
                    positions[vertex][outer] = (vertex & 2) == 0 ? 0.2F : 0.8F;
                }
                final Samples baseline = sample(level, Blocks.STONE.defaultBlockState(), material, face, null, positions);
                for (final int[] permutation : permutations()) {
                    final float[][] reordered = new float[4][];
                    for (int vertex = 0; vertex < 4; vertex++) {
                        reordered[vertex] = positions[permutation[vertex]];
                    }
                    final Samples actual = sample(level, Blocks.STONE.defaultBlockState(), material, face, null, reordered);
                    for (int vertex = 0; vertex < 4; vertex++) {
                        assertEquals(baseline.light()[permutation[vertex]], actual.light()[vertex]);
                        assertEquals(baseline.shade()[permutation[vertex]], actual.shade()[vertex]);
                    }
                }
            }
        }
    }

    @Test
    void retainsInsetEmissionWithoutCreatingSkyLightAndUsesAuthoredShadeDirection() {
        final float[][] positions = {{0, 0.5F, 0}, {1, 0.5F, 0}, {0, 0.5F, 1}, {1, 0.5F, 1}};
        final Samples result = sample(level(true), Blocks.END_ROD.defaultBlockState(), new CustomBlockLighting(1F, true),
                Direction.UP, Direction.DOWN, positions);
        for (int vertex = 0; vertex < 4; vertex++) {
            assertEquals(LightCoordsUtil.pack(14, 3), result.light()[vertex]);
            assertEquals(CardinalLighting.DEFAULT.down(), result.shade()[vertex]);
        }
    }

    @Test
    void appliesEveryMaterialStrengthToHeterogeneousNativeCorners() {
        final BlockAndTintGetter level = (BlockAndTintGetter) Proxy.newProxyInstance(BlockAndTintGetter.class.getClassLoader(),
                new Class<?>[]{BlockAndTintGetter.class}, (_, method, arguments) -> switch (method.getName()) {
                    case "cardinalLighting" -> CardinalLighting.DEFAULT;
                    case "getBlockState" -> {
                        final BlockPos pos = (BlockPos) arguments[0];
                        yield (pos.getX() == 0 && pos.getZ() == -1) || (pos.getX() == 1 && pos.getZ() == 0)
                                ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState();
                    }
                    case "getBrightness" -> {
                        final BlockPos pos = (BlockPos) arguments[1];
                        yield arguments[0] == LightLayer.SKY ? pos.getZ() > 0 ? 12 : 2 : pos.getX() > 0 ? 9 : 1;
                    }
                    default -> throw new UnsupportedOperationException(method.getName());
                });
        final float[][] positions = {{0, 1, 0}, {1, 1, 0}, {0, 1, 1}, {1, 1, 1}};
        final float[] ambient = {0.8F, 0.4F, 1F, 0.8F};
        final int[] light = {LightCoordsUtil.pack(1, 2), LightCoordsUtil.pack(9, 2),
                LightCoordsUtil.pack(1, 12), LightCoordsUtil.pack(9, 12)};
        for (final float strength : new float[]{0F, 0.25F, 1F, 2F, 10F}) {
            for (final boolean dimming : new boolean[]{false, true}) {
                final Samples result = sample(level, Blocks.STONE.defaultBlockState(), new CustomBlockLighting(strength, dimming),
                        Direction.UP, Direction.DOWN, positions);
                for (int vertex = 0; vertex < 4; vertex++) {
                    assertEquals(light[vertex], result.light()[vertex]);
                    // Native emitter: dimming multiplies powf(AO, exponent).
                    assertEquals(Math.clamp((dimming ? CardinalLighting.DEFAULT.down() : 1F) * (float) Math.pow(ambient[vertex], strength), 0F, 1F),
                            result.shade()[vertex], 1E-7F);
                }
            }
        }
    }

    @Test
    void sampleCapturedNativeInsetVerticesThroughJavaBlockStates() {
        // Bedrock 1.26.60.5 live capture: stone at -X and -Y, glowstone at +X-Y, captured light around the inset block.
        final int[][][] block = {
            {{12, 11, 12}, {11, 0, 11}, {10, 11, 10}},
            {{13, 0, 13}, {12, 13, 12}, {11, 12, 11}},
            {{14, 15, 14}, {13, 14, 13}, {12, 13, 12}}
        };
        final BlockAndTintGetter level = (BlockAndTintGetter) Proxy.newProxyInstance(BlockAndTintGetter.class.getClassLoader(),
                new Class<?>[]{BlockAndTintGetter.class}, (_, method, arguments) -> switch (method.getName()) {
                    case "cardinalLighting" -> CardinalLighting.DEFAULT;
                    case "getBlockState" -> {
                        final BlockPos pos = (BlockPos) arguments[0];
                        yield pos.getX() == 1 && pos.getY() == -1 && pos.getZ() == 0 ? Blocks.GLOWSTONE.defaultBlockState()
                                : pos.getZ() == 0 && (pos.getX() == -1 && pos.getY() == 0 || pos.getX() == 0 && pos.getY() == -1)
                                ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState();
                    }
                    case "getBrightness" -> {
                        final BlockPos pos = (BlockPos) arguments[1];
                        if (Math.abs(pos.getX()) > 1 || Math.abs(pos.getY()) > 1 || Math.abs(pos.getZ()) > 1) yield 0;
                        yield arguments[0] == LightLayer.BLOCK ? block[pos.getX() + 1][pos.getY() + 1][pos.getZ() + 1]
                                : pos.getX() == -1 && pos.getY() == -1 && pos.getZ() == 0 ? 14 : 15;
                    }
                    default -> throw new UnsupportedOperationException(method.getName());
                });
        final float[][] positions = {{0.75F, 0.75F, 0.25F}, {0.75F, 0.25F, 0.25F}, {0.25F, 0.25F, 0.25F}, {0.25F, 0.75F, 0.25F}};
        final Samples result = sample(level, Blocks.AIR.defaultBlockState(), new CustomBlockLighting(1F, true), Direction.NORTH, null, positions);
        final float[] ambient = {0.8888822793960571F, 0.7967658638954163F, 0.7549734115600586F, 0.8560160994529724F};
        for (int vertex = 0; vertex < 4; vertex++) {
            assertEquals(LightCoordsUtil.pack(14, 15), result.light()[vertex]);
            assertEquals(CardinalLighting.DEFAULT.north() * ambient[vertex], result.shade()[vertex]);
        }
    }

    @Test
    void retainsOpaqueSourcePropertiesForInsetVertices() {
        final BlockAndTintGetter level = (BlockAndTintGetter) Proxy.newProxyInstance(BlockAndTintGetter.class.getClassLoader(),
                new Class<?>[]{BlockAndTintGetter.class}, (_, method, arguments) -> switch (method.getName()) {
                    case "cardinalLighting" -> CardinalLighting.DEFAULT;
                    case "getBlockState" -> BlockPos.ZERO.equals(arguments[0])
                            ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState();
                    case "getBrightness" -> 15;
                    default -> throw new UnsupportedOperationException(method.getName());
                });
        final float[][] positions = {{0.75F, 0.75F, 0.25F}, {0.75F, 0.25F, 0.25F}, {0.25F, 0.25F, 0.25F}, {0.25F, 0.75F, 0.25F}};
        final Samples result = sample(level, Blocks.STONE.defaultBlockState(), new CustomBlockLighting(1F, true), Direction.NORTH, null, positions);
        for (int vertex = 0; vertex < 4; vertex++) {
            assertEquals(0, result.light()[vertex]);
            assertEquals(0.2F * CardinalLighting.DEFAULT.north(), result.shade()[vertex], 1E-7F);
        }
    }

    @Test
    void shadesTiltedFacesFromTheirContinuousNormal() {
        // A north face tilted 30 degrees upward: native dimming factor 0.8544004 instead of the cardinal 0.8.
        final float sin = 0.5F;
        final float cos = 0.8660254F;
        final float[][] positions = {{0, 0, 0.5F}, {1, 0, 0.5F}, {1, cos, 0.5F + sin}, {0, cos, 0.5F + sin}};
        final Samples result = sample(level(true), Blocks.AIR.defaultBlockState(), new CustomBlockLighting(1F, true), Direction.NORTH, null, positions);
        for (int vertex = 0; vertex < 4; vertex++) {
            assertEquals(0.8544003963470459F, result.shade()[vertex], 1E-6F);
        }
        final Samples undimmed = sample(level(true), Blocks.AIR.defaultBlockState(), new CustomBlockLighting(1F, false), Direction.NORTH, null, positions);
        for (int vertex = 0; vertex < 4; vertex++) {
            assertEquals(1F, undimmed.shade()[vertex]);
        }
    }

    private static Samples sample(final BlockAndTintGetter level, final BlockState state, final CustomBlockLighting material,
                                  final Direction face, final Direction shadeDirection, final float[][] positions) {
        final int[] light = new int[4];
        final float[] shade = new float[4];
        BedrockTerrainLighting.prepare(level, state, BlockPos.ZERO, material, face, shadeDirection,
                (vertex, axis) -> positions[vertex][axis], (vertex, value, brightness) -> {
                    light[vertex] = value;
                    shade[vertex] = brightness;
                });
        return new Samples(light, shade);
    }

    private static BlockAndTintGetter level(final boolean constant) {
        return (BlockAndTintGetter) Proxy.newProxyInstance(BlockAndTintGetter.class.getClassLoader(), new Class<?>[]{BlockAndTintGetter.class},
                (_, method, arguments) -> switch (method.getName()) {
                    case "cardinalLighting" -> CardinalLighting.DEFAULT;
                    case "getBlockState" -> Blocks.AIR.defaultBlockState();
                    case "getBrightness" -> {
                        final BlockPos pos = (BlockPos) arguments[1];
                        yield constant ? arguments[0] == LightLayer.SKY ? 3 : 0
                                : Math.floorMod(pos.getX() * 7 + pos.getY() * 3 + pos.getZ() * 11 + (arguments[0] == LightLayer.SKY ? 5 : 1), 16);
                    }
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }

    private static List<int[]> permutations() {
        final List<int[]> result = new ArrayList<>();
        for (int first = 0; first < 4; first++) for (int second = 0; second < 4; second++)
            for (int third = 0; third < 4; third++) for (int fourth = 0; fourth < 4; fourth++)
                if (first != second && first != third && first != fourth && second != third && second != fourth && third != fourth)
                    result.add(new int[]{first, second, third, fourth});
        return result;
    }

    private record Samples(int[] light, float[] shade) {

    }

}
