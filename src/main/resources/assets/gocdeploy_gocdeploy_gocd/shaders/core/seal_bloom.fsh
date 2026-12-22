#version 150
uniform sampler2D SealLight;
in float intensity;
out vec4 fragColor;

// Four bilinear taps on a lower mip level soften the square sampling footprint.
vec3 diffuseLight(vec2 uv, vec2 pixel, float lod) {
    vec2 d = pixel * (0.58 * exp2(lod));
    return 0.25*(textureLod(SealLight,uv+d,lod).rgb + textureLod(SealLight,uv-d,lod).rgb
               + textureLod(SealLight,uv+vec2(d.x,-d.y),lod).rgb
               + textureLod(SealLight,uv+vec2(-d.x,d.y),lod).rgb);
}

void main() {
    vec2 size = vec2(textureSize(SealLight,0));
    vec2 uv = gl_FragCoord.xy/size;
    vec3 core = texelFetch(SealLight,ivec2(gl_FragCoord.xy),0).rgb;
    float lod = clamp(2.0 + log2(size.y/900.0),1.0,3.0);
    vec3 nearLight = diffuseLight(uv,1.0/size,lod);
    vec3 farLight = diffuseLight(uv,1.0/size,lod+2.0);
    vec3 light = (nearLight*0.64 + farLight*0.82) * intensity;
    // Preserve saturated colored shoulders, keeping the cold-white core narrow.
    vec3 halo = vec3(0.59,0.64,1.0)*light/(vec3(1.0)+light*1.9);
    if(max(core.b,halo.b)<0.002) discard;
    fragColor = vec4(core+(1.0-core)*halo,1.0);
}
