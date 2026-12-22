#version 150
in vec4 vertexColor;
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
    float x=max(0.,p.x-1.);
    float rim=exp(-x*10.);
    float haze=exp(-x*1.95)*(1.-smoothstep(1.55,2.1,x));
    float endLight=pow(abs(2.*p.y-1.),7.);
    vec3 axis=normalize(BeamTip.xyz-BeamBase.xyz);
    float height=dot(eyePos-BeamBase.xyz,axis);
    float endFade=smoothstep(0.,max(.01,BeamBase.w),min(height,length(BeamTip.xyz-BeamBase.xyz)-height));
    float intensity=(.26*rim+.25*haze)*(1.+.67*endLight);
    intensity*=mix(.25,1.,endFade)*smoothstep(.35,1.05,p.x);
    vec3 tint=mix(vec3(.54,.13,1.),vertexColor.rgb,.72*rim);
    // Motion time omits the five ticks of the first hold.
    float front=(BeamTip.w-41.)/9.;
    float pulse=exp(-abs(front-p.y)*15.)*(1.-smoothstep(1.,1.25,front));
    float rupture=smoothstep(71.,73.,BeamTip.w)*(1.-smoothstep(74.,81.,BeamTip.w));
    tint=mix(tint,vec3(1.,.19,.48),min(1.,pulse*2.+rupture));
    intensity+=(pulse*1.35+rupture*.55)*haze*smoothstep(.6,1.,p.x);
    fragColor=vec4(tint,vertexColor.a*intensity);
}
