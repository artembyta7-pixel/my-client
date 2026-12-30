#version 330
uniform sampler2D DepthSampler;
uniform sampler2D DataSampler;
uniform sampler2D SceneSampler;
in vec2 texCoord;
out vec4 fragColor;

float data(int i) {
    uvec4 c = uvec4(texelFetch(DataSampler, ivec2(i, 0), 0) * 255.0 + 0.5);
    return uintBitsToFloat((c.a << 24) | (c.r << 16) | (c.g << 8) | c.b);
}

float hash(vec3 p) {
    p = fract(p * 0.3183099 + 0.1);
    p *= 17.0;
    return fract(p.x * p.y * p.z * (p.x + p.y + p.z));
}

float noise(vec3 p) {
    vec3 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(mix(hash(i), hash(i + vec3(1, 0, 0)), f.x), mix(hash(i + vec3(0, 1, 0)), hash(i + vec3(1, 1, 0)), f.x), f.y),
               mix(mix(hash(i + vec3(0, 0, 1)), hash(i + vec3(1, 0, 1)), f.x), mix(hash(i + vec3(0, 1, 1)), hash(i + vec3(1, 1, 1)), f.x), f.y), f.z);
}

float fbm(vec3 p) {
    float sum = 0.0, part = 0.5;
    for (int i = 0; i < 5; i++) {
        sum += part * noise(p);
        p *= 2.03;
        part *= 0.5;
    }
    return sum;
}

vec3 stars(vec3 d, float time, float density) {
    vec3 p = d * 190.0, cell = floor(p);
    float h = hash(cell);
    if (h < 1.0 - density) return vec3(0.0);
    float dist = length(fract(p) - 0.5);
    float twinkle = 0.65 + 0.35 * sin(time * 2.0 + h * 90.0);
    return vec3(smoothstep(0.45, 0.05, dist) * twinkle);
}

vec3 moon(vec3 d, vec3 at, float size) {
    at = normalize(at);
    float a = acos(clamp(dot(d, at), -1.0, 1.0));
    float disc = smoothstep(size, size * 0.96, a);
    float craters = 0.82 + 0.18 * smoothstep(0.3, 0.7, fbm(d * 60.0));
    return vec3(0.96, 0.97, 1.0) * disc * craters + vec3(0.55, 0.62, 0.85) * exp(-a / (size * 1.6)) * 0.45 * (1.0 - disc);
}

vec3 aurora(vec3 d, float t) {
    float h = max(d.y, 0.0);
    vec3 color = mix(vec3(0.043, 0.14, 0.19), vec3(0.008, 0.016, 0.05), smoothstep(0.0, 0.6, h));
    color += stars(d, t, 0.012) * smoothstep(0.02, 0.2, d.y);
    if (d.y > 0.02) {
        vec2 uv = d.xz / (d.y + 0.22);
        for (int i = 0; i < 3; i++) {
            float shift = float(i) * 2.1;
            float warp = fbm(vec3(uv * 0.7 + shift, t * 0.05));
            float band = pow(max(0.0, 1.0 - abs(sin(uv.x * 0.9 + uv.y * 0.35 + warp * 5.0 + t * 0.08 + shift))), 7.0);
            float rays = 0.55 + 0.45 * noise(vec3(uv.x * 14.0 + warp * 9.0, t * 0.6, shift));
            vec3 tint = i == 0 ? vec3(0.1, 1.0, 0.55) : i == 1 ? vec3(0.1, 0.75, 0.9) : vec3(0.55, 0.25, 0.95);
            color += tint * band * rays * smoothstep(0.02, 0.18, d.y) * (1.0 - smoothstep(0.75, 1.0, d.y)) * 0.75;
        }
    }
    return color;
}

vec3 sunset(vec3 d, float t) {
    float h = d.y;
    vec3 color = mix(vec3(0.91, 0.50, 0.35), vec3(0.80, 0.30, 0.45), smoothstep(0.0, 0.16, h));
    color = mix(color, vec3(0.36, 0.18, 0.50), smoothstep(0.14, 0.40, h));
    color = mix(color, vec3(0.08, 0.09, 0.27), smoothstep(0.36, 0.85, h));
    vec3 sun = normalize(vec3(-1.0, 0.09, 0.15));
    float a = acos(clamp(dot(d, sun), -1.0, 1.0));
    color += vec3(1.0, 0.55, 0.2) * exp(-a * 3.2) * 0.75;
    color = mix(color, vec3(1.0, 0.93, 0.70), smoothstep(0.066, 0.058, a));
    if (h > 0.0) {
        vec2 uv = d.xz / (h + 0.15);
        float cloud = smoothstep(0.52, 0.8, fbm(vec3(uv * vec2(0.7, 2.2) + vec2(t * 0.01, 0.0), 3.0)));
        vec3 lit = mix(vec3(1.0, 0.52, 0.40), vec3(0.45, 0.22, 0.48), smoothstep(0.05, 0.45, h));
        color = mix(color, lit, cloud * smoothstep(0.0, 0.08, h) * 0.85);
    }
    return color;
}

vec3 night(vec3 d, float t) {
    float h = max(d.y, 0.0);
    vec3 color = mix(vec3(0.067, 0.10, 0.20), vec3(0.004, 0.008, 0.028), smoothstep(0.0, 0.7, h));
    float way = exp(-abs(dot(d, normalize(vec3(0.5, 0.35, -0.8)))) * 5.0);
    float dust = fbm(d * 7.0);
    color += vec3(0.30, 0.33, 0.52) * way * smoothstep(0.3, 0.75, dust) * 0.75;
    color += stars(d, t, 0.035 + way * 0.07) * smoothstep(-0.02, 0.1, d.y);
    color += moon(d, vec3(0.45, 0.55, 0.7), 0.045);
    return color;
}

vec3 space(vec3 d, float t) {
    vec3 color = vec3(0.012, 0.006, 0.03);
    float a = fbm(d * 2.4 + vec3(t * 0.008, 0.0, 0.0));
    float b = fbm(d * 4.5 + a * 2.0);
    color += vec3(0.45, 0.12, 0.75) * smoothstep(0.42, 0.85, a) * 0.9;
    color += vec3(0.05, 0.35, 0.85) * smoothstep(0.45, 0.85, b) * 0.65;
    color += vec3(0.95, 0.35, 0.60) * smoothstep(0.62, 0.90, a * b * 2.0) * 0.45;
    color += stars(d, t, 0.045);
    return mix(vec3(0.10, 0.06, 0.20), color, smoothstep(-0.05, 0.25, d.y));
}

vec3 whiteMoon(vec3 d, float t) {
    float h = max(d.y, 0.0);
    vec3 color = mix(vec3(0.063, 0.075, 0.11), vec3(0.0), smoothstep(0.0, 0.55, h));
    color += stars(d, t, 0.01) * smoothstep(0.0, 0.2, d.y);
    color += moon(d, vec3(0.0, 0.42, 0.9), 0.16);
    return color;
}

void main() {
    if (texture(DepthSampler, texCoord).r < 0.999999) discard;
    mat4 inverseViewProjection;
    for (int i = 0; i < 16; i++) inverseViewProjection[i / 4][i % 4] = data(i);
    vec4 near = inverseViewProjection * vec4(texCoord * 2.0 - 1.0, -1.0, 1.0);
    vec4 far = inverseViewProjection * vec4(texCoord * 2.0 - 1.0, 1.0, 1.0);
    vec3 d = normalize(far.xyz / far.w - near.xyz / near.w);
    float t = data(16);
    int type = int(data(17) + 0.5);
    vec3 color = type == 0 ? aurora(d, t) : type == 1 ? sunset(d, t) : type == 2 ? night(d, t)
            : type == 3 ? space(d, t) : whiteMoon(d, t);
    if (data(18) > 0.5) {
        vec3 scene = texture(SceneSampler, texCoord).rgb;
        color = mix(color, scene, smoothstep(0.86, 0.97, min(scene.r, min(scene.g, scene.b))));
    }
    fragColor = vec4(color, 1.0);
}
