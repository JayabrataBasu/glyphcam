uniform float u_blur;
uniform float u_position;
uniform float u_width;
uniform float u_angle;
uniform float u_saturation;

vec4 style(vec2 p) {
    vec2 way = vec2(-sin(radians(u_angle)), cos(radians(u_angle)));
    float reach = 0.5 * (abs(way.x) * uSize.x + abs(way.y) * uSize.y);
    float away = abs(dot(p - 0.5 * uSize, way) / reach - (u_position / 50.0 - 1.0));
    float half_ = u_width / 100.0;
    vec3 c = soft(p, u_blur * 0.8 * smoothstep(half_, half_ + 0.6, away));
    return vec4(mix(vec3(luma(c)), c, u_saturation / 100.0), 1.0);
}
