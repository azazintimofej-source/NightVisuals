#version 330 core

uniform float glowIntensity;
uniform float time;

in vec2 vUV;
in vec4 vColor;
in float vLife;
in float vShape;

out vec4 fragColor;

float sdDiamond(vec2 p, float s) {
    p = abs(p);
    return (p.x + p.y - s) / 1.414;
}

float sdTriangle(vec2 p, float s) {
    float k = sqrt(3.0);
    p.x = abs(p.x) - s;
    p.y = p.y + s / k;
    if (p.x + k * p.y > 0.0) p = vec2(p.x - k * p.y, -k * p.x - p.y) / 2.0;
    p.x -= clamp(p.x, -2.0 * s, 0.0);
    return -length(p) * sign(p.y);
}

float sdCircle(vec2 p, float r) {
    return length(p) - r;
}

float hash(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float a = hash(i);
    float b = hash(i + vec2(1.0, 0.0));
    float c = hash(i + vec2(0.0, 1.0));
    float d = hash(i + vec2(1.0, 1.0));
    return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
}

void main() {
    vec2 uv = vUV * 2.0 - 1.0;
    int shape = int(vShape + 0.5);

    float dist;

    if (shape == 0) {
        // 3D Треугольники
        float angle = time * 2.0 + vLife * 3.14;
        float c = cos(angle * 0.3);
        float s = sin(angle * 0.3);
        vec2 rotUV = vec2(uv.x * c - uv.y * s, uv.x * s + uv.y * c);
        dist = sdTriangle(rotUV, 0.5);

    } else if (shape == 1) {
        // Неон Ромб
        dist = abs(sdDiamond(uv, 0.58)) - 0.06;

    } else if (shape == 2) {
        // Призраки
        float pulse = sin(time * 4.0 + vLife * 6.28) * 0.06;
        dist = sdCircle(uv, 0.4 + pulse);
        float n = sin(uv.x * 8.0 + time) * sin(uv.y * 8.0 + time * 1.3) * 0.08;
        dist += n;

    } else if (shape == 3) {
        // === RIPPLE (приземление) — одно расходящееся кольцо ===
        float radius = length(uv);

        float wavePos = vLife * 0.85;
        float thickness = 0.04 * (1.0 - vLife * 0.4);
        float ring = abs(radius - wavePos) - thickness;

        float n = noise(uv * 5.0 + time * 0.3) * 0.02;

        float waveAlpha = smoothstep(0.035, -0.015, ring + n);

        float edgeFade = 1.0 - smoothstep(0.6, 0.95, radius);
        waveAlpha *= edgeFade;

        float glow = exp(-max(ring, 0.0) * (3.0 + glowIntensity * 6.0)) * glowIntensity * 0.5;
        waveAlpha += glow;

        float fade = 1.0 - vLife;
        fade = fade * fade;
        waveAlpha *= fade;

        waveAlpha = clamp(waveAlpha, 0.0, 1.0);
        if (waveAlpha < 0.005) discard;

        fragColor = vec4(vColor.rgb, vColor.a * waveAlpha);
        return;

    } else if (shape == 4) {
        // === SLASH (ходьба) — одна направленная волна ===
        vec2 p = uv;
        p.y += 0.3;

        float radius = length(p);
        float angle = atan(p.x, p.y);

        float arcLimit = radians(70.0);
        float arcMask = smoothstep(arcLimit, arcLimit - 0.4, abs(angle));

        float wavePos = vLife * 0.8;
        float thickness = 0.045 * (1.0 - vLife * 0.5);
        float ring = abs(radius - wavePos) - thickness;

        float n = noise(p * 4.0 + time * 0.2) * 0.015;

        float waveAlpha = smoothstep(0.03, -0.015, ring + n) * arcMask;

        float edgeFade = 1.0 - smoothstep(0.55, 0.9, radius);
        waveAlpha *= edgeFade;

        float glow = exp(-max(ring, 0.0) * (3.0 + glowIntensity * 5.0)) * glowIntensity * 0.4 * arcMask;
        waveAlpha += glow;

        float fade = 1.0 - vLife;
        fade = fade * fade;
        waveAlpha *= fade;

        waveAlpha = clamp(waveAlpha, 0.0, 1.0);
        if (waveAlpha < 0.005) discard;

        fragColor = vec4(vColor.rgb, vColor.a * waveAlpha);
        return;

    } else {
        discard;
    }

    // Общая логика для shape 0, 1, 2
    float alpha = 1.0 - smoothstep(-0.03, 0.1, dist);

    float glow = exp(-max(dist, 0.0) * (2.5 + glowIntensity * 5.0)) * glowIntensity * 0.7;
    alpha += glow;

    float fade = 1.0 - vLife;
    fade = fade * fade;
    alpha *= fade;

    if (shape == 2) {
        alpha *= 0.6;
    }

    alpha = clamp(alpha, 0.0, 1.0);
    if (alpha < 0.005) discard;

    fragColor = vec4(vColor.rgb, vColor.a * alpha);
}