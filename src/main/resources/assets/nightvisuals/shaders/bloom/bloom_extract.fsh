#version 120

uniform sampler2D SceneTex;
uniform float Threshold;

varying vec2 texCoord;

void main() {
    vec4 color = texture2D(SceneTex, texCoord);
    float brightness = max(max(color.r, color.g), color.b);
    float mask = smoothstep(Threshold, Threshold + 0.3, brightness);
    gl_FragColor = vec4(color.rgb * mask, color.a * mask);
}