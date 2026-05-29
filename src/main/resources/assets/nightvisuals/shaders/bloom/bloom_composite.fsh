#version 120

uniform sampler2D SceneTex;
uniform sampler2D BloomTex;
uniform float Intensity;
uniform float Saturation;

varying vec2 texCoord;

vec3 applySaturation(vec3 color, float saturation) {
    float gray = dot(color, vec3(0.299, 0.587, 0.114));
    return mix(vec3(gray), color, saturation);
}

void main() {
    vec4 scene = texture2D(SceneTex, texCoord);
    vec3 bloom = texture2D(BloomTex, texCoord).rgb * Intensity;
    bloom = applySaturation(bloom, Saturation);
    gl_FragColor = vec4(scene.rgb + bloom, scene.a);
}
