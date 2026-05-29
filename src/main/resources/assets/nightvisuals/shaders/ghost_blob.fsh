#version 120

uniform float softness;
uniform float core;
uniform float phase;
uniform float stretch;

float hash(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453123);
}

void main() {
    vec2 uv = gl_TexCoord[0].st * 2.0 - 1.0;
    uv.y /= max(0.001, stretch);

    float radial = length(uv);
    float wobble = (hash(uv * 4.0 + phase) - 0.5) * 0.08;
    float shell = 1.0 - smoothstep(core + softness + wobble, core - softness + wobble, radial);
    float inner = 1.0 - smoothstep(core * 0.55, 0.0, radial);

    float alpha = shell * inner;
    if (alpha < 0.01) discard;

    vec4 color = gl_Color;
    gl_FragColor = vec4(color.rgb, color.a * alpha);
}
