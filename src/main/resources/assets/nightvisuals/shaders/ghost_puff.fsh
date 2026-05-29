#version 330 core

uniform float glowIntensity;

in vec2 fragUV;
in vec4 fragColor;

layout(location = 0) out vec4 outColor;

void main() {
    vec2 uv = fragUV * 2.0 - 1.0;
    float distSq = dot(uv, uv);

    if (distSq > 1.0) discard;

    float z = sqrt(max(0.0, 1.0 - distSq));

    float coreFalloff = smoothstep(1.0, 0.0, distSq);

    vec3 normal = normalize(vec3(uv, z));
    vec3 lightDir = normalize(vec3(-0.3, 0.5, 1.0));
    float diffuse = max(dot(normal, lightDir), 0.0);
    float lighting = 0.45 + 0.55 * diffuse;

    float rim = 1.0 - z;
    float rimGlow = pow(rim, 3.0) * glowIntensity * 0.7;

    vec3 col = fragColor.rgb * lighting + fragColor.rgb * rimGlow;
    float alpha = fragColor.a * (coreFalloff * coreFalloff) * z;

    if (alpha < 0.003) discard;

    outColor = vec4(col, alpha);
}