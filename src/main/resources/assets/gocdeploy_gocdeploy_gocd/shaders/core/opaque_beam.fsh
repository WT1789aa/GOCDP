#version 150
in vec3 beamColor;
out vec4 fragColor;
in vec3 eyePos;
uniform vec4 BeamBase; // xyz view-space center, w radius
uniform vec4 BeamTip;  // xyz view-space center, w motion time
// Closest point of the finite cylinder axis to this pixel's eye ray.
vec2 profile(){
    vec3 dir=normalize(eyePos);
    vec3 axis=BeamTip.xyz-BeamBase.xyz;
    vec3 ortho=axis-dir*dot(axis,dir);
    float t=clamp(-dot(BeamBase.xyz,ortho)/max(dot(ortho,ortho),1e-7),0.,1.);
    vec3 p=BeamBase.xyz+t*axis;
    return vec2(length(p-dir*max(dot(p,dir),0.))/max(.001,BeamBase.w),t);
}
void main(){
    vec2 p=profile();
    float core=1.-smoothstep(.18,1.,p.x);
    float streak=exp(-32.*abs(p.x-.87));
    float flow=.5+.5*sin(19.*p.y-BeamTip.w*.13);
    vec3 light=mix(vec3(.64,.25,1.),vec3(1.,.97,1.),core)+
        vec3(.34,.49,.44)*streak+vec3(.065,.055,.12)*flow;
    fragColor=vec4(light*beamColor.b,1.);
}
