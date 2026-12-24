#version 310 es
// What is far away sinks into fog, and there the style can give way to the plain photo.
precision highp float;
uniform highp sampler2D uStyled;
uniform highp sampler2D uPhoto;
uniform highp sampler2D uDepth;      // 0 nearest, 1 farthest
uniform vec2 uTargetSize;
uniform float uPhotoLod;
uniform float uFog;
uniform vec3 uFogColor;
uniform float uFade;
uniform vec2 uShift;                 // how far the nearest and the farthest move apart, in shares of the picture
uniform float uRoom;                 // cut off at each edge, in shares of the picture; 0 without parallax
out vec4 color;

void main() {
    vec2 at = gl_FragCoord.xy / uTargetSize;
    if (uRoom > 0.0) {
        // The middle distance stays in place; look for the place that has moved here.
        vec2 seen = 0.5 + (at - 0.5) * (1.0 - 2.0 * uRoom);
        at = seen;
        for (int i = 0; i < 8; i++) at = seen - uShift * (0.5 - textureLod(uDepth, at, 0.0).r);
    }
    float far = textureLod(uDepth, at, 0.0).r;
    vec4 c = mix(uRoom > 0.0 ? textureLod(uStyled, at, 0.0) : texelFetch(uStyled, ivec2(gl_FragCoord.xy), 0), vec4(textureLod(uPhoto, at, uPhotoLod).rgb, 1.0), uFade * far);
    // Fog thickens with distance: at full strength nothing is left of the farthest, and the nearest stays clear.
    float fog = uFog * smoothstep(1.0 - max(uFog, 0.01), 1.0, far + 0.15 * uFog);
    color = vec4(mix(c.rgb, uFogColor * c.a, fog), c.a);
}
