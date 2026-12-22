#version 310 es
// The styled picture where the mask is painted, the photo elsewhere.
precision highp float;
uniform highp sampler2D uStyled;
uniform highp sampler2D uPhoto;
uniform highp sampler2D uMask;
uniform vec2 uTargetSize;
uniform float uPhotoLod;
uniform bool uInvert;
out vec4 color;

void main() {
    vec2 at = gl_FragCoord.xy / uTargetSize;
    float much = textureLod(uMask, at, 0.0).r;
    if (uInvert) much = 1.0 - much;
    color = mix(vec4(textureLod(uPhoto, at, uPhotoLod).rgb, 1.0), texelFetch(uStyled, ivec2(gl_FragCoord.xy), 0), much);
}
