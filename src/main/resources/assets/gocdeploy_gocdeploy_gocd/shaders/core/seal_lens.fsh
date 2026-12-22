#version 150
uniform sampler2D WorldColor;
uniform sampler2D WorldDepth;
noperspective in float band;
noperspective in vec2 normal;
noperspective in float extent;
in float power;
in float violet;
in float turn;
flat in float rim;
noperspective in vec2 sideBend;
noperspective in float grazing;
in float lockIn;
in float releaseWave;
out vec4 fragColor;

// Test all four depth texels contributing to a bilinear colour sample.
// The weak echo needs the same protection as the main displacement.
bool clearSample(vec2 pixel, ivec2 size) {
    ivec2 p = ivec2(floor(pixel-0.5));
    if(any(lessThan(p,ivec2(0))) || any(greaterThanEqual(p+ivec2(1),size))) return false;
    float closest = min(min(texelFetch(WorldDepth,p,0).r,texelFetch(WorldDepth,p+ivec2(1,0),0).r),
                        min(texelFetch(WorldDepth,p+ivec2(0,1),0).r,texelFetch(WorldDepth,p+ivec2(1),0).r));
    return closest>=gl_FragCoord.z;
}

void main() {
    if(power<0.002 || abs(band)>=1.0) discard;
    vec2 size = vec2(textureSize(WorldColor,0));
    vec2 uv = gl_FragCoord.xy/size;
    if(texelFetch(WorldDepth,ivec2(gl_FragCoord.xy),0).r < gl_FragCoord.z) discard;
    vec2 n = normal/max(length(normal),0.001);
    vec2 t = vec2(-n.y,n.x);
    float window = 1.0-smoothstep(0.16,1.0,abs(band));
    // Inverse mapping: squeeze the background toward the rim, then let it go once.
    float base = tanh(3.6*band);
    float compression = mix(0.54,0.75,rim) + lockIn*mix(0.36,0.64,rim);
    float rebound = releaseWave*mix(1.09,0.95,violet)*mix(0.48,1.0,rim);
    float pull = base*(compression-rebound);
    float sweep = mix(0.055,0.18,rim) + rim*(0.33*lockIn-0.27*releaseWave);
    sweep *= mix(1.0,-1.0,violet)*(0.76+0.24*cos(turn*18.849556));
    // At grazing angles the two halves sample above and below the rim.
    // Bound the throw in display pixels to keep the original line readable.
    float lift = (0.50+0.40*lockIn-0.66*releaseWave)*min(extent,0.057*size.y);
    vec2 shift = ((n*pull+t*sweep)*extent*(1.0-0.55*grazing)
                - sideBend*lift*(1.0-band*band))*window*power;
    // Fold the displacement back smoothly near the screen edge, before the
    // bilinear footprint could leave the snapshot and cut a dark notch.
    vec2 room = max(vec2(0.0),min(gl_FragCoord.xy,size-gl_FragCoord.xy)-1.0);
    vec2 reach = room/max(abs(shift),vec2(0.001));
    float edgeFade = smoothstep(0.0,1.2,min(reach.x,reach.y));
    vec2 hit = uv + edgeFade*shift/size;
    if(!clearSample(hit*size,ivec2(size))) discard;
    float travel2 = dot(shift,shift)*edgeFade*edgeFade;
    if(travel2>144.0 && texture(WorldDepth,mix(uv,hit,0.5)).r<gl_FragCoord.z) discard;
    if(travel2>1024.0 && min(texture(WorldDepth,mix(uv,hit,0.25)).r,
                             texture(WorldDepth,mix(uv,hit,0.75)).r)<gl_FragCoord.z) discard;
    vec4 bg = texture(WorldColor,hit);
    float energy = power*window*edgeFade;
    float focus = band + pull*energy;
    vec3 hue = mix(vec3(0.14,0.62,1.0),vec3(0.64,0.35,1.0),violet);
    float line = exp(-105.0*focus*focus);
    float ridge = (abs(band)-(0.45-0.21*lockIn+0.20*releaseWave));
    float caustic = exp(-145.0*ridge*ridge)*(0.65+0.35*cos(31.4159265*turn));
    float light = rim*caustic*(0.08+0.20*lockIn+0.12*releaseWave) + 0.035 + 0.19*line + 0.085*exp(-220.0*pow(abs(abs(focus)-0.54),2.0));
    vec3 glow = hue*light;
    if(rim>0.5) {
        // Unevenly spaced glints in ring coordinates. Refract the same point
        // continuously from a bead into a thin tangential arc and back.
        float stretch = power*(0.48+0.52*lockIn)*(1.0-0.82*releaseWave);
        float a = turn*36.0;
        float seed = fract(sin(floor(a)*73.217+4.0)*4375.13);
        float u = fract(a)-0.5 + (seed-0.5)*0.32 + sweep*energy*0.24;
        // Invert the radial pull for the glint centre only. Its thickness
        // stays in display pixels even when background gradients are steep.
        float track = 0.38+0.33*seed - 0.16*lockIn + 0.09*releaseWave;
        float v = band - (seed<0.72 ? -1.0 : 1.0)*track;
        float len = 0.034+0.275*stretch*stretch;
        float thickness = max(0.017,1.65/max(extent,1.0));
        vec2 d = vec2(u/len,v/thickness);
        float star = exp(-dot(d,d)*1.8);
        float tail = exp(-abs(d.x)*1.9-d.y*d.y*0.46)*stretch;
        float sky = 1.0-smoothstep(0.12,0.62,dot(bg.rgb,vec3(0.2126,0.7152,0.0722)));
        glow += mix(hue,vec3(1.0),0.70)*(0.37+0.77*sky)*(star+0.54*tail);
        // A restrained secondary image only for bright features at closure.
        float echoWeight = lockIn*(1.0-grazing);
        if(echoWeight>0.01 && travel2>1.0) {
            vec2 echoUV = mix(uv,hit,0.68);
            if(clearSample(echoUV*size,ivec2(size))) {
                vec3 echo = texture(WorldColor,echoUV).rgb;
                glow += max(echo-bg.rgb,vec3(0.0))*echoWeight*0.32;
            }
        }
    }
    fragColor = vec4(bg.rgb + energy*glow,bg.a);
}
