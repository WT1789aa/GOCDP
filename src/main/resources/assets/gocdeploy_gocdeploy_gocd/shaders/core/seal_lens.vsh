#version 150
in vec3 Position;
in vec4 Color;
in vec2 UV0;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform sampler2D WorldColor;
noperspective out float band;
noperspective out vec2 normal;
noperspective out float extent;
out float power;
out float violet;
out float turn;
flat out float rim;
uniform float SealSeconds;
uniform vec3 SealUp;
noperspective out vec2 sideBend;
noperspective out float grazing;
out float lockIn;
out float releaseWave;

void main() {
    vec2 screen = vec2(textureSize(WorldColor,0));
    mat4 mvp = ProjMat * ModelViewMat;
    vec4 center = mvp * vec4(Position,1.0);
    // Project the tangent as a direction. Only the optical strip is extruded,
    // leaving the source stroke and its depth on the original circle.
    vec4 tangent = mvp * vec4(Color.rgb*2.0-1.0,0.0);
    vec2 v = (tangent.xy*center.w-center.xy*tangent.w)*screen;
    normal = vec2(-v.y,v.x)/max(length(v),0.0001);
    float unit = screen.y/1080.0;
    float radius = abs(UV0.y)*abs(ProjMat[1][1])*screen.y*0.5/max(center.w,0.01);
    rim = step(2.5, abs(UV0.x));
    turn = abs(UV0.x) - (1.0 + 2.0*rim);
    band = sign(UV0.x);
    violet = step(UV0.y,0.0);
    // One compression and one rebound. The violet hub follows its outer rim.
    float time = SealSeconds - violet*(1.0-rim)*0.32;
    float pace = mix(1.0,0.70,violet);
    float t = time*pace;
    lockIn = smoothstep(-0.56,0.0,t)*(1.0-smoothstep(0.09,0.42,t));
    releaseWave = smoothstep(0.13,0.43,t)*(1.0-smoothstep(0.43,1.05,t));
    float width = mix(0.32,0.44 - 0.07*lockIn + 0.09*releaseWave,rim);
    extent = clamp(width*radius,46.0*unit,mix(135.0,205.0, rim)*unit);
    extent = min(extent,0.53*radius);
    power = Color.a * smoothstep(4.0*unit,30.0*unit,radius);
    // Reconstruct the seal plane in view space, including camera roll.
    vec3 p = (ModelViewMat*vec4(Position,1.0)).xyz;
    vec3 up = normalize(mat3(ModelViewMat)*SealUp);
    vec3 radial = normalize(cross(up,mat3(ModelViewMat)*(Color.rgb*2.0-1.0)));
    float h = dot(up,p);
    vec3 toEye = h*up-p;
    float r = abs(UV0.y);
    float distanceXZ = length(toEye+r*radial);
    // No second visible rim looking out from inside the circle.
    grazing = (1.0-smoothstep(0.21,0.72,abs(h)/max(distanceXZ,0.001)))
             * smoothstep(1.02,1.27,distanceXZ/r);
    sideBend = vec2(0.0);
    if(grazing>0.0) {
        vec3 ray = toEye/max(length(toEye),0.001);
        float facing = dot(ray,radial);
        // Second intersection of this horizontal sightline with the circle.
        // Ray points towards the camera, so the chord goes backwards
        // from the near rim and forwards from the far rim.
        vec4 other = center - ProjMat*vec4(ray*(2.0*r*facing),0.0);
        vec2 delta = (other.xy/max(other.w,0.01)-center.xy/max(center.w,0.01))*screen*0.5;
        vec4 axis = ProjMat*vec4(up,0.0);
        vec2 projectedUp = (axis.xy*center.w-center.xy*axis.w)*screen;
        projectedUp /= max(length(projectedUp),0.001);
        // Near the silhouette the tangent's screen projection can vanish.
        // Extrude along the shared vertical, fading to zero at the two tips.
        float side = smoothstep(-0.10,0.10,facing)*2.0-1.0;
        normal = mix(normal,-projectedUp*side,grazing);
        float gap = abs(dot(projectedUp,delta));
        float nearArc = smoothstep(-0.14,0.14,facing);
        float separate = smoothstep(30.0*unit,62.0*unit,gap);
        float visibility = smoothstep(0.04,0.34,abs(facing))*mix(separate,1.0,nearArc);
        // A single narrow near arc survives even exactly edge-on.
        float cap = max(13.0*unit*nearArc,0.43*gap);
        float narrow = min(extent*mix(0.34,0.68,rim),cap)
                     * smoothstep(0.04,0.24,abs(facing));
        extent = mix(extent,narrow,grazing);
        power *= mix(1.0,visibility*mix(0.24,1.0,rim),grazing);
        sideBend = projectedUp * facing*grazing*rim;
    }
    gl_Position = center;
    gl_Position.xy += normal * band * 2.0 * extent * center.w/screen;
}
