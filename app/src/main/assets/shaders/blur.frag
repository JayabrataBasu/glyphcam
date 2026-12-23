#version 310 es
// One direction of a Gaussian blur. Run twice: across, then down.
precision highp float;
precision highp int;
uniform highp sampler2D uImage;
uniform vec2 uTargetSize;
uniform vec2 uStep;      // one target pixel in the blur direction, in 0..1 image coordinates
uniform float uSigma;    // in target pixels
uniform float uLod;
out vec4 color;

void main() {
    vec2 at = gl_FragCoord.xy / uTargetSize;
    int reach = int(ceil(uSigma * 3.0));
    vec3 sum = vec3(0.0);
    float total = 0.0;
    for (int i = -reach; i <= reach; i++) {
        float w = exp(-0.5 * float(i * i) / (uSigma * uSigma));
        sum += w * textureLod(uImage, at + float(i) * uStep, uLod).rgb;
        total += w;
    }
    color = vec4(sum / total, 1.0);
}
