uniform float u_amount;
uniform float u_length;
uniform float u_angle;
uniform float u_seed;

// Pulled with a dry brush: every hair drags the colours a different way along.
vec4 style(vec2 p) {
    vec2 way = vec2(cos(radians(u_angle)), sin(radians(u_angle))), across = vec2(-way.y, way.x);
    float hair = dot(p, across), along = dot(p, way);
    int use = int(u_seed) * 5;
    float pull = 0.55 * hills(vec2(hair / 5.0, along / 420.0), use) + 0.45 * hills(vec2(hair / 26.0, along / 300.0), use + 1);
    float reach = u_length * 9.0 * pull * pull * 1.8;
    // Strongest in patches, so that parts of the photo stay readable.
    float patch_ = smoothstep(0.25, 0.7, hills(p / 330.0, use + 2)) * 0.75 + 0.25;
    vec3 sum = vec3(0.0);
    for (int i = 0; i < 24; i++) sum += pic(p + way * reach * ((float(i) + 0.5) / 24.0 - 0.5) * patch_, reach / 24.0);
    // The brush also shoves everything a little.
    vec3 shoved = pic(p + way * (pull - 0.5) * u_length * 5.0 * patch_, 0.0);
    return vec4(mix(pic(p, 0.0), mix(shoved, sum / 24.0, 0.65), 1.0 - pow(1.0 - u_amount / 100.0, 2.3)), 1.0);
}
