uniform highp sampler2D uMade;       // worked out beforehand

vec4 style(vec2 p) { return vec4(toned(textureLod(uMade, p / uSize, 0.0).rgb), 1.0); }
