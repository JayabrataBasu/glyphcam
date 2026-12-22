uniform float u_inBlack;
uniform float u_gamma;
uniform float u_inWhite;
uniform float u_outBlack;
uniform float u_outWhite;
uniform float u_inBlackR;
uniform float u_gammaR;
uniform float u_inWhiteR;
uniform float u_outBlackR;
uniform float u_outWhiteR;
uniform float u_inBlackG;
uniform float u_gammaG;
uniform float u_inWhiteG;
uniform float u_outBlackG;
uniform float u_outWhiteG;
uniform float u_inBlackB;
uniform float u_gammaB;
uniform float u_inWhiteB;
uniform float u_outBlackB;
uniform float u_outWhiteB;

float level(float v, float inBlack, float gamma, float inWhite, float outBlack, float outWhite) {
    v = clamp((v * 255.0 - inBlack) / max(inWhite - inBlack, 1.0), 0.0, 1.0);
    return mix(outBlack, outWhite, pow(v, 100.0 / gamma)) / 255.0;
}

vec4 style(vec2 p) {
    vec3 c = pic(p, 0.0);
    c.r = level(c.r, u_inBlackR, u_gammaR, u_inWhiteR, u_outBlackR, u_outWhiteR);
    c.g = level(c.g, u_inBlackG, u_gammaG, u_inWhiteG, u_outBlackG, u_outWhiteG);
    c.b = level(c.b, u_inBlackB, u_gammaB, u_inWhiteB, u_outBlackB, u_outWhiteB);
    for (int i = 0; i < 3; i++) c[i] = level(c[i], u_inBlack, u_gamma, u_inWhite, u_outBlack, u_outWhite);
    return vec4(c, 1.0);
}
