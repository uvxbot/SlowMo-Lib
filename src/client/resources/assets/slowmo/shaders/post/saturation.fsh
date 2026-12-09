#version 330

uniform sampler2D InSampler;

in vec2 texCoord;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};

layout(std140) uniform SaturationConfig {
    float Saturation;
};

out vec4 fragColor;

void main(){
    vec4 InTexel = texture(InSampler, texCoord);
    float Luma = dot(InTexel.rgb, vec3(0.3, 0.59, 0.11));
    vec3 OutColor = mix(vec3(Luma), InTexel.rgb, Saturation);
    fragColor = vec4(OutColor, 1.0);
}
