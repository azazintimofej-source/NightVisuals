#version 330 core

in vec2 texCoord;
out vec4 FragColor;

uniform sampler2D tex;
uniform vec2 dir;
uniform vec2 res;

void main() {
    vec2 uv = texCoord;
    vec2 ts = dir / res;
    vec4 color = vec4(0.0);

    color += texture(tex, uv - 6.0 * ts) * 0.002216;
    color += texture(tex, uv - 5.0 * ts) * 0.008764;
    color += texture(tex, uv - 4.0 * ts) * 0.026995;
    color += texture(tex, uv - 3.0 * ts) * 0.064759;
    color += texture(tex, uv - 2.0 * ts) * 0.120985;
    color += texture(tex, uv - 1.0 * ts) * 0.176033;
    color += texture(tex, uv) * 0.199471;
    color += texture(tex, uv + 1.0 * ts) * 0.176033;
    color += texture(tex, uv + 2.0 * ts) * 0.120985;
    color += texture(tex, uv + 3.0 * ts) * 0.064759;
    color += texture(tex, uv + 4.0 * ts) * 0.026995;
    color += texture(tex, uv + 5.0 * ts) * 0.008764;
    color += texture(tex, uv + 6.0 * ts) * 0.002216;

    FragColor = color;
}