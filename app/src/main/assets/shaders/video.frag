#version 310 es
#extension GL_OES_EGL_image_external_essl3 : require
// A picture of a video, brought to the target's size. The chip turns the video's own colours into ordinary ones.
precision highp float;
uniform samplerExternalOES uVideo;
uniform vec2 uTargetSize;
uniform mat4 uPlace;                 // which part of the stored picture is shown
out vec4 color;

void main() {
    vec2 at = gl_FragCoord.xy / uTargetSize;
    color = vec4(texture(uVideo, (uPlace * vec4(at.x, 1.0 - at.y, 0.0, 1.0)).xy).rgb, 1.0);
}
