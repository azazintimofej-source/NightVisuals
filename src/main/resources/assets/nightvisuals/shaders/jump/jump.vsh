#version 330 core

in vec3 Position;
in vec2 UV;
in vec4 Color;
in float LifeProgress;
in float ShapeType;

uniform mat4 ProjMat;
uniform mat4 ModelViewMat;

out vec2 vUV;
out vec4 vColor;
out float vLife;
out float vShape;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    vUV = UV;
    vColor = Color;
    vLife = LifeProgress;
    vShape = ShapeType;
}