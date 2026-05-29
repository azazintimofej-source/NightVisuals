#version 330 core

in vec2 texCoord;
out vec4 fragColor;

uniform vec2  rectSize;
uniform float radius;
uniform vec4  radius4;
uniform float useRadius4;
uniform vec4  color1;
uniform vec4  color2;
uniform float blur;
uniform float borderWidth;
uniform vec4  borderColor;
uniform float innerShadowSize;
uniform vec4  innerShadowColor;

uniform float gradientMode;
uniform vec4  colorTL;
uniform vec4  colorTR;
uniform vec4  colorBL;
uniform vec4  colorBR;

uniform sampler2D texSampler;
uniform float     useTexture;
uniform float     texAlpha;

uniform float invertMask;

float roundedBoxSDF(vec2 p, vec2 b, float r) {
    vec2 q = abs(p) - b + r;
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

float roundedBoxSDFCorners(vec2 p, vec2 b, vec4 r) {
    float rx = p.x > 0.0
        ? (p.y > 0.0 ? r.z : r.y)
        : (p.y > 0.0 ? r.w : r.x);
    vec2 q = abs(p) - b + rx;
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - rx;
}

void main() {
    vec2 uv       = texCoord;
    vec2 p        = uv * rectSize;
    vec2 halfSize = rectSize * 0.5;

    float dist;
    if (useRadius4 > 0.5) {
        vec4 r4 = clamp(radius4, 0.0, min(halfSize.x, halfSize.y));
        dist = roundedBoxSDFCorners(p - halfSize, halfSize, r4);
    } else {
        dist = roundedBoxSDF(p - halfSize, halfSize, radius);
    }

    float aa = clamp(min(rectSize.x, rectSize.y) * 0.25, 0.35, 1.0);
    float smoothRange = (blur > 0.0) ? max(blur, aa) : aa;
    float outerAlpha  = 1.0 - smoothstep(-smoothRange, smoothRange, dist);

    if (invertMask > 0.5) {
        float edgeAlpha = smoothstep(-aa, aa, dist);
        fragColor = vec4(color1.rgb * color1.a, edgeAlpha * color1.a);
        return;
    }

    vec4 fillColor;
    if (gradientMode > 0.5) {
        fillColor = mix(mix(colorTL, colorTR, uv.s), mix(colorBL, colorBR, uv.s), uv.t);
    } else {
        fillColor = mix(color1, color2, uv.t);
    }

    vec4 outColor = fillColor;
    if (borderWidth > 0.0 && borderColor.a > 0.0) {
        float innerDist  = roundedBoxSDF(p - halfSize, halfSize - borderWidth, max(radius - borderWidth, 0.0));
        float borderMask = 1.0 - smoothstep(-aa, aa, innerDist);
        outColor = mix(fillColor, borderColor, borderMask * borderColor.a);
    }

    if (innerShadowSize > 0.0 && innerShadowColor.a > 0.0) {
        float innerDist  = roundedBoxSDF(p - halfSize, halfSize - innerShadowSize, max(radius - innerShadowSize, 0.0));
        float shadowMask = 1.0 - smoothstep(-innerShadowSize - aa, aa, innerDist);
        outColor = mix(outColor, innerShadowColor, shadowMask * innerShadowColor.a);
    }

    if (invertMask > 0.5) {
        fragColor = vec4(outColor.rgb, (1.0 - outerAlpha) * outColor.a);
    } else {
        fragColor = vec4(outColor.rgb, outColor.a * outerAlpha);
    }
}