#version 330
uniform sampler2D InSampler;
in vec2 texCoord;
out vec4 fragColor;

// Размытие по 13 точкам. Альфа всегда 1, чтобы стекло не пропадало на небе.
void main() {
    vec2 px = 1.0 / vec2(textureSize(InSampler, 0));
    vec3 sum = texture(InSampler, texCoord).rgb;
    for (int i = 0; i < 12; i++) {
        float a = float(i) * 0.5235988;
        float r = mod(float(i), 2.0) < 0.5 ? 1.5 : 3.0;
        sum += texture(InSampler, texCoord + vec2(cos(a), sin(a)) * r * px).rgb;
    }
    fragColor = vec4(sum / 13.0, 1.0);
}
