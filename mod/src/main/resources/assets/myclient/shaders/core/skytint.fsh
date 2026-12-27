#version 330
uniform sampler2D DepthSampler;
uniform sampler2D TintSampler;
in vec2 texCoord;
out vec4 fragColor;

// Красит только то, за чем нет ни блоков, ни существ, — то есть небо.
void main() {
    if (texture(DepthSampler, texCoord).r < 0.999999) discard;
    fragColor = texelFetch(TintSampler, ivec2(0), 0);
}
