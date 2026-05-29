#version 150 core

in vec3 Position;
in vec2 UV;
in vec4 Color;
in vec3 Normal;

uniform mat4 ProjMat;
uniform mat4 ModelViewMat;

out vec2 vUV;
out vec4 vColor;
out vec3 vNormal;
out vec3 vWorldPos;

void main() {
    vec4 viewPos = ModelViewMat * vec4(Position, 1.0);
    gl_Position = ProjMat * viewPos;

    vUV = UV;
    vColor = Color;
    vNormal = normalize(mat3(ModelViewMat) * Normal);
    vWorldPos = Position;
}