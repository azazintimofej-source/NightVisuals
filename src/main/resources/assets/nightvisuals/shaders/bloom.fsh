#version 330 core

in vec2 TexCoords;

out vec4 FragColor;

uniform sampler2D scene;

uniform float bloomThreshold;
uniform float bloomIntensity;

void main() {
    vec4 color = texture(scene, TexCoords);

    if (color.r + color.g + color.b > bloomThreshold) {
        color *= bloomIntensity;
        FragColor = vec4(color.rgb, 1.0);
    } else {
        FragColor = vec4(color.rgb * 0.5, 1.0);
    }
}