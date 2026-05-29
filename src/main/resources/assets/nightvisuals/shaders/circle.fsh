#version 330 core

in vec2 fragCoord;

out vec4 color;

uniform vec2 u_center;
uniform float u_radius;

void main() {
    float distance = length(fragCoord - u_center);

    if (distance < u_radius) {
        color = vec4(1.0, 1.0, 1.0, 1.0);
    } else {
        color = vec4(0.0, 0.0, 0.0, 1.0);
    }
}