#version 120

uniform float time;
uniform float softness;

varying vec2 fragUV;
varying vec4 fragColor;

float hash(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453123);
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

float fbm(vec2 p) {
    float v = 0.0;
    v += noise(p * 1.0) * 0.50;
    v += noise(p * 2.0) * 0.25;
    v += noise(p * 4.0) * 0.15;
    v += noise(p * 8.0) * 0.10;
    return v;
}

void main() {
    float heightT = fragUV.y;
    float angleT = fragUV.x;

    vec2 noiseUV1 = vec2(angleT * 5.0, heightT * 4.0 - time * 0.5);
    vec2 noiseUV2 = vec2(angleT * 3.0 + 1.3, heightT * 2.5 - time * 0.3);
    vec2 noiseUV3 = vec2(angleT * 7.0 - 0.7, heightT * 6.0 - time * 0.7);

    float n1 = fbm(noiseUV1);
    float n2 = fbm(noiseUV2 + 5.1);
    float n3 = fbm(noiseUV3 + 2.3);
    float cloudDensity = n1 * 0.45 + n2 * 0.35 + n3 * 0.20;

    vec2 coreUV = vec2(angleT * 8.0 + time * 0.15, heightT * 6.0 - time * 0.2);
    float coreMask = fbm(coreUV + 7.7);
    float cores = smoothstep(0.3, 0.65, coreMask);

    float pulse = 0.9 + 0.1 * sin(time * 2.5 + heightT * 5.0 + angleT * 3.0);

    float baseFade = smoothstep(0.0, 0.2, heightT);
    float tipFade = smoothstep(1.0, 0.6, heightT);

    float cloudAlpha = smoothstep(0.15, 0.55, cloudDensity);

    float alpha = fragColor.a * 0.45 * baseFade * tipFade * pulse;
    alpha *= (0.3 + cloudAlpha * 0.7);
    alpha += cores * 0.12 * baseFade * tipFade;

    float glow = 0.8 + cloudDensity * 0.3 + cores * 0.5;
    float rim = pow(1.0 - heightT, 2.0) * 0.2;

    vec3 col = fragColor.rgb * glow * pulse;
    col += fragColor.rgb * cores * 0.4;
    col += fragColor.rgb * rim;
    col = mix(col, vec3(1.0), cores * 0.2);

    alpha = clamp(alpha, 0.0, 1.0);
    if (alpha < 0.005) discard;

    gl_FragColor = vec4(col, alpha);
}