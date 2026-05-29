#version 330 core

in vec2 texCoord;
out vec4 FragColor;

uniform vec2  rectSize;
uniform vec2  innerSize;
uniform float radius;
uniform float innerRadius;
uniform vec4  color;
uniform float intensity;

float roundedBoxSDF(vec2 p, vec2 b, float r) {
    vec2 q = abs(p) - b + r;
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

void main() {
    vec2 uv       = texCoord;
    vec2 p        = uv * rectSize;
    vec2 halfOuter = rectSize * 0.5;
    vec2 halfInner = innerSize * 0.5;

    float outerDist = roundedBoxSDF(p - halfOuter, halfOuter, radius);
    float innerDist = roundedBoxSDF(p - halfOuter, halfInner, innerRadius);

    float aa = 1.0;
    float innerCut = smoothstep(-1.0 - aa, aa, innerDist);
    if (innerCut < 0.001) discard;

    float glowDist   = max(innerDist, 0.0);
    float glowRadius = max(halfOuter.x - halfInner.x, 1.0);
    float t          = clamp(glowDist / glowRadius, 0.0, 1.0);
    float glowAlpha  = exp(-t * intensity) * (1.0 - t);

    float outerMask = 1.0 - smoothstep(-aa, aa, outerDist);

    float finalAlpha = color.a * glowAlpha * outerMask * innerCut;
    if (finalAlpha < 0.001) discard;

    FragColor = vec4(color.rgb, finalAlpha);
}