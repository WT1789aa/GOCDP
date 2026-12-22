#version 150
uniform sampler2D WorldColor;
uniform sampler2D WorldDepth;
in vec2 ring;
in float power;
out vec4 fragColor;
void main() {
    vec2 size = vec2(textureSize(WorldColor,0));
    vec2 uv = gl_FragCoord.xy / size;
    vec2 slope = vec2(dFdx(ring.x),dFdy(ring.x));
    float rate = max(length(slope), 0.00001);
    vec2 normal = slope / rate;
    float envelope = sin(3.14159265 * ring.x);
    float pulse = sin(ring.x * 11.0 + ring.y) + 0.38 * sin(ring.y * 2.0 - ring.x * 17.0);
    float pixels = min(8.0 * size.y / 1080.0, 0.35 / rate);
    vec2 hit = uv + normal * (pixels * power * envelope * envelope * pulse) / size;
    // Reject the full bilinear footprint at foreground silhouettes.
    ivec2 p = ivec2(floor(hit * size - 0.5));
    if (any(lessThan(p,ivec2(0))) || any(greaterThanEqual(p+ivec2(1),ivec2(size)))) discard;
    float closest = min(min(texelFetch(WorldDepth,p,0).r,texelFetch(WorldDepth,p+ivec2(1,0),0).r),
                        min(texelFetch(WorldDepth,p+ivec2(0,1),0).r,texelFetch(WorldDepth,p+ivec2(1),0).r));
    if (closest < gl_FragCoord.z || texture(WorldDepth,uv).r < gl_FragCoord.z) discard;
    fragColor = texture(WorldColor, hit);
}
