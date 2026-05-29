#version 330 core

in vec2 texCoord;

uniform float time;

out vec4 fragColor;

void main() {
    float wave = sin(texCoord.y * 10.0 + time) * 0.05;
    fragColor = vec4(texCoord.x, texCoord.y + wave, 1.0, 1.0);
}