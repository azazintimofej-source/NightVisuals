#version 330 core

uniform float glowIntensity;
uniform float time;
uniform float thickness;    // толщина линий (нормализованная 0.01-0.05)
uniform float jagged;       // 0.0 = smooth, 1.0 = jagged
uniform float domeEffect;   // 0.0 = off, 1.0 = on (для орбиты)

in vec2 vUV;
in vec4 vColor;
in float vLife;
in float vShape;

out vec4 fragColor;

const float PI = 3.14159265;
const float TWO_PI = 6.28318530;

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

// Треугольник для глифов орбиты
float sdTriangle(vec2 p, float s) {
    float k = sqrt(3.0);
    p.x = abs(p.x) - s;
    p.y = p.y + s / k;
    if (p.x + k * p.y > 0.0) p = vec2(p.x - k * p.y, -k * p.x - p.y) / 2.0;
    p.x -= clamp(p.x, -2.0 * s, 0.0);
    return -length(p) * sign(p.y);
}

void main() {
    vec2 uv = vUV * 2.0 - 1.0;
    int shape = int(vShape + 0.5);

    float radius = length(uv);
    float angle = atan(uv.y, uv.x);

    if (shape == 0 || shape == 1) {
        // === ОБЫЧНЫЙ / ВОЛНА — кольцо ===
        // Радиус кольца зависит от progress
        float ringRadius;
        if (shape == 1) {
            // Волна: ease-out quartic
            ringRadius = 1.0 - pow(1.0 - vLife, 4.0);
        } else {
            // Обычный: линейное расширение
            ringRadius = vLife;
        }
        ringRadius *= 0.8; // масштаб в UV пространстве

        float ringDist = abs(radius - ringRadius);

        float alpha;

        if (jagged > 0.5) {
            // Зубастик — пилообразный край
            float segments = 90.0;
            float jaggedOffset = (mod(floor(angle / TWO_PI * segments), 2.0) == 0.0) ? 0.03 : -0.03;
            float outerDist = radius - (ringRadius + jaggedOffset);
            float innerDist = (ringRadius - 0.06) - radius;

            float outerAlpha = smoothstep(0.01, -0.01, outerDist);
            float innerFade = smoothstep(-0.01, 0.04, innerDist);

            alpha = outerAlpha * (1.0 - innerFade);
        } else {
            // Гладкое кольцо
            alpha = smoothstep(thickness + 0.01, thickness - 0.01, ringDist);
        }

        // Glow
        float glow = exp(-ringDist * (4.0 + glowIntensity * 8.0)) * glowIntensity * 0.4;
        alpha += glow;

        // Fade
        float fade;
        if (shape == 1) {
            fade = sin(vLife * PI) * 0.8;
        } else {
            fade = 1.0 - vLife;
        }
        alpha *= fade;

        alpha = clamp(alpha, 0.0, 1.0);
        if (alpha < 0.005) discard;

        fragColor = vec4(vColor.rgb, vColor.a * alpha);
        return;

    } else if (shape == 2) {
        // === СПИРАЛЬ ===
        // Спираль в полярных координатах
        float rotation = vLife * 720.0 * PI / 180.0; // вращение
        float adjustedAngle = angle - rotation;

        // Архимедова спираль: r = a * theta
        float spiralTurns = 5.0;
        float maxRadius = 0.8 * (1.0 - vLife * 0.3);

        // Находим ближайшую точку спирали
        float normalizedRadius = radius / maxRadius;
        float expectedAngle = normalizedRadius * spiralTurns * TWO_PI;
        float angleDiff = mod(adjustedAngle - expectedAngle + PI, TWO_PI) - PI;
        // Расстояние до спирали
        float spiralDist = abs(angleDiff) * radius / (spiralTurns * TWO_PI) * maxRadius;

        // Fade к центру (спираль начинается от центра)
        float radialFade = smoothstep(0.0, 0.15, radius) * smoothstep(maxRadius + 0.05, maxRadius - 0.1, radius);

        float alpha = smoothstep(thickness * 1.5, thickness * 0.3, spiralDist) * radialFade;

        // Градиент по радиусу (как в оригинале — цвет меняется по t)
        float gradientT = normalizedRadius;

        // Glow
        float glow = exp(-spiralDist * (5.0 + glowIntensity * 8.0)) * glowIntensity * 0.3 * radialFade;
        alpha += glow;

        // Подъём по Y визуализируем как fade к краям
        float heightFade = smoothstep(0.0, 0.3, normalizedRadius);
        alpha *= heightFade;

        // Fade по жизни
        float fade = 1.0 - vLife;
        alpha *= fade;

        alpha = clamp(alpha, 0.0, 1.0);
        if (alpha < 0.005) discard;

        fragColor = vec4(vColor.rgb, vColor.a * alpha);
        return;

    } else if (shape == 3) {
        // === ОРБИТА — кольцо + вращающиеся глифы (треугольники) ===
        float inv = 1.0 - vLife;
        float orbitRadius = 0.7 * (1.0 - inv * inv * inv);

        // Базовое кольцо (тонкое)
        float ringDist = abs(radius - orbitRadius);
        float ringAlpha = smoothstep(0.015, -0.005, ringDist);

        // Глифы — 12 треугольников по орбите
        float glyphCount = 12.0;
        float rotation = vLife * 400.0 * PI / 180.0;

        float glyphAlpha = 0.0;
        float glyphSize = 0.07 * (1.0 - vLife * 0.4);

        for (float i = 0.0; i < glyphCount; i += 1.0) {
            float glyphAngle = i / glyphCount * TWO_PI + rotation;
            vec2 glyphCenter = vec2(cos(glyphAngle), sin(glyphAngle)) * orbitRadius;
            vec2 toGlyph = uv - glyphCenter;

            // Вращаем глиф
            float gr = rotation + i * (360.0 / glyphCount) * PI / 180.0;
            float gc = cos(gr);
            float gs = sin(gr);
            vec2 rotated = vec2(toGlyph.x * gc - toGlyph.y * gs, toGlyph.x * gs + toGlyph.y * gc);

            float d = sdTriangle(rotated, glyphSize);
            float ga = smoothstep(0.01, -0.01, d);
            // Glow на глифе
            ga += exp(-max(d, 0.0) * (6.0 + glowIntensity * 8.0)) * glowIntensity * 0.3;
            glyphAlpha = max(glyphAlpha, ga);
        }

        // Купол — дополнительные кольца выше (имитация через меньшие радиусы)
        float domeAlpha = 0.0;
        if (domeEffect > 0.5) {
            // Среднее кольцо
            float midRadius = orbitRadius * 0.65;
            float midDist = abs(radius - midRadius);
            domeAlpha += smoothstep(0.012, -0.004, midDist) * 0.5;
            domeAlpha += exp(-midDist * 8.0) * glowIntensity * 0.2;

            // Верхнее кольцо
            float topRadius = orbitRadius * 0.35;
            float topDist = abs(radius - topRadius);
            domeAlpha += smoothstep(0.01, -0.004, topDist) * 0.3;
            domeAlpha += exp(-topDist * 8.0) * glowIntensity * 0.15;
        }

        // Glow на основном кольце
        float ringGlow = exp(-ringDist * (5.0 + glowIntensity * 6.0)) * glowIntensity * 0.3;

        float alpha = ringAlpha + ringGlow + glyphAlpha + domeAlpha;

        // Fade
        float fade = 1.0 - vLife;
        alpha *= fade;

        alpha = clamp(alpha, 0.0, 1.0);
        if (alpha < 0.005) discard;

        fragColor = vec4(vColor.rgb, vColor.a * alpha);
        return;

    } else {
        discard;
    }
}