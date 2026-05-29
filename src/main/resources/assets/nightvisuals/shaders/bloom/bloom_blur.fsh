#version 330 core

in vec2 texCoord;
out vec4 FragColor;

uniform sampler2D tex;
uniform vec2 dir;
uniform vec2 res;

void main() {
    vec2 uv = texCoord;
    vec2 texelSize = 1.0 / res;

    vec4 color = texture(tex, uv) * 0.2270270270;
    color += texture(tex, uv + texelSize * dir * 1.3846153846) * 0.3162162162;
    color += texture(tex, uv - texelSize * dir * 1.3846153846) * 0.3162162162;
    color += texture(tex, uv + texelSize * dir * 3.2307692308) * 0.0702702703;
    color += texture(tex, uv - texelSize * dir * 3.2307692308) * 0.0702702703;

    FragColor = color;
}