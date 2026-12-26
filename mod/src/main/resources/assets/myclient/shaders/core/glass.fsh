#version 330
uniform sampler2D Sampler0;
in vec2 texCoord0;
in vec4 vertexColor;
out vec4 fragColor;

// Жидкое стекло: размытый фон, преломление у краёв, светлая кромка.
// texCoord0 — пиксели от центра панели; цвет вершины несёт размеры, а не цвет.
void main() {
    vec2 halfSize = floor(vertexColor.rg * 255.0 + 0.5) * 4.0;
    float code = floor(vertexColor.b * 255.0 + 0.5);
    float bright = code >= 128.0 ? 1.0 : 0.0;
    float radius = min(code - bright * 128.0, min(halfSize.x, halfSize.y));
    vec2 p = texCoord0;
    vec2 q = abs(p) - halfSize + radius;
    float d = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - radius;
    float mask = clamp(0.5 - d, 0.0, 1.0);
    if (mask <= 0.0) discard;

    vec2 n = length(max(q, 0.0)) > 0.0 ? normalize(max(q, 0.0)) : (q.x > q.y ? vec2(1.0, 0.0) : vec2(0.0, 1.0));
    n *= vec2(p.x < 0.0 ? -1.0 : 1.0, p.y < 0.0 ? -1.0 : 1.0);
    float depth = clamp(-d / 16.0, 0.0, 1.0);
    float bend = (1.0 - depth) * (1.0 - depth);

    vec2 size = vec2(textureSize(Sampler0, 0)) * 4.0;
    // У gl_FragCoord ось Y смотрит вверх, у панели — вниз.
    vec2 shift = vec2(-n.x, n.y) * bend * 28.0;
    vec3 back;
    back.r = texture(Sampler0, (gl_FragCoord.xy + shift * 1.12) / size).r;
    back.g = texture(Sampler0, (gl_FragCoord.xy + shift) / size).g;
    back.b = texture(Sampler0, (gl_FragCoord.xy + shift * 0.88) / size).b;

    vec3 color = mix(back, vec3(0.030, 0.045, 0.10), 0.62);
    color = mix(color, vec3(0.20, 0.46, 1.0), bright * 0.55);
    float top = clamp(0.5 - p.y / (2.0 * halfSize.y), 0.0, 1.0);
    color += vec3(0.07) * top * top;
    float rim = 1.0 - clamp(abs(d + 1.2) / 1.4, 0.0, 1.0);
    float light = 0.20 + 0.55 * pow(abs(dot(n, normalize(vec2(-0.55, -0.83)))), 3.0);
    color += vec3(rim * light) + vec3(0.06) * bend;
    fragColor = vec4(color, mask * vertexColor.a);
}
