#version 330 core

layout(location = 0) in vec3 position;
layout(location = 1) in vec2 texCoord;

out vec2 TexCoord;

uniform float time;

void main() {
    float wave = sin(position.x * 10.0 + time) * 0.1;
    vec3 deformedPosition = position;
    deformedPosition.y += wave;

    gl_Position = vec4(deformedPosition, 1.0);
    TexCoord = texCoord;
}