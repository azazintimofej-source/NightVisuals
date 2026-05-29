#version 330 core

layout(location = 0) in vec3 Position;
layout(location = 1) in vec2 UV;
layout(location = 2) in vec4 Color;

uniform mat4 ProjMat;
uniform mat4 ModelViewMat;

out vec2 fragUV;
out vec4 fragColor;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    fragUV = UV;
    fragColor = Color;
}