#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D InSampler;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};

layout(location = 0) in vec2 texCoord;

layout(location = 0) out vec4 fragColor;

const int DIRECTIONS = 16;
const int RINGS = 4;
const float RADIUS = 8.0;
const float TURN = 6.28318530718;

void main() {
    vec4 sum = texture(InSampler, texCoord);
    for (int direction = 0; direction < DIRECTIONS; direction++) {
        float angle = TURN * float(direction) / float(DIRECTIONS);
        vec2 outwards = vec2(cos(angle), sin(angle)) * RADIUS / InSize;
        for (int ring = 1; ring <= RINGS; ring++) {
            sum += texture(InSampler, texCoord + outwards * float(ring) / float(RINGS));
        }
    }
    vec4 blurred = sum / float(DIRECTIONS * RINGS);
    vec4 sharp = texture(InSampler, texCoord);
    fragColor = vec4(mix(sharp.rgb, min(blurred.rgb, 1.0), min(blurred.a, 1.0)), 1.0);
}
