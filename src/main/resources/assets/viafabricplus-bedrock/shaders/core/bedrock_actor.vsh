#version 330
#extension GL_ARB_separate_shader_objects : require

#ifndef IGNORE_LIGHTING
#include <minecraft:light.glsl>
#include <minecraft:sample_lightmap.glsl>
uniform sampler2D Sampler2;
#endif
#include <minecraft:fog.glsl>
#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>

uniform sampler2D Sampler1;
layout(location = 0) in vec3 Position;
layout(location = 1) in vec4 Color;
layout(location = 2) in vec2 UV0;
layout(location = 3) in ivec2 UV1;
layout(location = 4) in ivec2 UV2;
layout(location = 5) in vec3 Normal;

layout(location = 0) out float sphericalVertexDistance;
layout(location = 1) out float cylindricalVertexDistance;
layout(location = 2) out vec4 vertexColor;
#ifndef IGNORE_LIGHTING
layout(location = 4) out vec4 lightMapColor;
#endif
layout(location = 5) out vec4 overlayColor;
layout(location = 6) out vec2 texCoord0;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    sphericalVertexDistance = fog_spherical_distance(Position);
    cylindricalVertexDistance = fog_cylindrical_distance(Position);
#ifdef IGNORE_LIGHTING
    // Native unlit ENTITY still shades world-space normals. The pose normal
    // reaches this shader before the camera transform in ModelViewMat.
    vec3 normal = normalize(Normal);
    float shade = 0.45 - 0.1 * normal.x * normal.x + 0.1 * normal.z * normal.z
        + 0.275 * (normal.y + 1.0);
    vertexColor = vec4(Color.rgb * shade, Color.a);
#else
    vertexColor = minecraft_mix_light(Light0_Direction, Light1_Direction, Normal, Color);
    lightMapColor = sample_lightmap(Sampler2, UV2);
#endif
    overlayColor = texelFetch(Sampler1, UV1, 0);
    texCoord0 = (TextureMat * vec4(UV0, 0.0, 1.0)).xy;
}
