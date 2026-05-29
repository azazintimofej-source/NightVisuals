#version 330 core

layout(location = 0) in vec3 Position;
layout(location = 1) in vec3 RawPos;
layout(location = 2) in vec4 Color;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

out vec3 vPos;
out vec4 vCol;

void main() {
    vPos = RawPos;
    vCol = Color;
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
}