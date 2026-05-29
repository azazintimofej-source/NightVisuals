#version 330 core

in vec2 texCoord;
out vec4 FragColor;

uniform sampler2D tex;
uniform float str;

void main() {
    vec4 bloom = texture(tex, texCoord);
    float boost = 1.45 + str * 0.4;
    vec3 color = bloom.rgb * str * boost;
    float alpha = clamp(bloom.a * (0.78 + str * 0.42), 0.0, 1.0);
    FragColor = vec4(color, alpha);
}