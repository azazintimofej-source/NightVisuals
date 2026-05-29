#version 120

varying vec2 fragUV;
varying vec4 fragColor;

void main() {
    gl_Position = gl_ModelViewProjectionMatrix * gl_Vertex;
    fragUV = gl_MultiTexCoord0.st;
    fragColor = gl_Color;
}