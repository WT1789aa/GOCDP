#version 150
uniform sampler2D WorldColor;
uniform sampler2D WorldDepth;
uniform sampler2D Fractures;
uniform mat4 Unproject; // camera-relative world, not translated by absolute coordinates
uniform vec3 Grid;
uniform vec4 Tone;   // grey, outline, flash, restoration
uniform vec4 Action; // pull, fracture, fold, front
uniform vec4 Anchor; // landing position relative to camera, elapsed ticks
uniform vec4 Style;  // displacement scale, projected origin, valid projection
in vec2 uv;
in float strength;
out vec4 fragColor;
const vec3 ice=vec3(.85,.74,1.);
vec3 world(vec2 p,float z){
    vec4 h=Unproject*vec4(p*2.-1.,z*2.-1.,1.);
    return h.xyz/max(h.w,1e-6);
}
float depth(vec2 p){return texture(WorldDepth,p).r;}
bool inside(vec2 p){return all(greaterThan(p,vec2(0.)))&&all(lessThan(p,vec2(1.)));}
float hash(vec3 p);
float grain(float v){
    float i=floor(v), f=fract(v);
    return mix(hash(vec3(i,2.,6.)),hash(vec3(i+1.,2.,6.)),f);
}
// A small set of irregular radial fractures. The same angular paths feed Embers.
float seed(float n){return mod((n*37.+17.)*(n*13.+71.),257.)/257.;}
float jag(float x){
    float i=floor(x);
    return mix(seed(i),seed(i+1.),fract(x))-.5;
}
float fracture(float r,float id){
    float u=r+id*29.;
    return .32*(seed(id)-.5)*r+
        min(1.,r*.1)*(4.6*jag(.17*u)+1.35*jag(.61*u)+.47*jag(1.85*u)+.16*jag(u*4.6));
}
// Returns distance in core widths, local heat and the propagation delay.
// Neighbour sectors include branches that cross a sector boundary.
vec3 fault(vec2 p,float r){
    float pitch=6.28318530718/13.;
    float sector=atan(p.y,p.x+.00001)/pitch;
    float center=floor(sector+.5);
    vec3 hit=vec3(1e4,0.,0.);
    for(int i=-1;i<=1;i++){
        float index=center+float(i);
        float id=mod(index,13.);
        float extent=36.+32.*seed(id+46.);
        float remaining=clamp((extent-r)/extent,0.,1.);
        float width=.086+(.29+.31*seed(id+33.))*remaining;
        float dx=(sector-index)*pitch*r-fracture(r,id);
        float line=abs(dx)/width;
        float delay=seed(id+83.)*6.;
        if(line<hit.x && r<extent) hit=vec3(line,.71+.55*remaining,delay);
        for(int k=0;k<3;k++){
            float key=id*3.+float(k);
            float start=11.+float(k)*10.+6.*seed(key+93.);
            float u=r-start;
            float span=6.+15.*seed(key+61.);
            if(u<0. || u>=span || start>extent) continue;
            float side=mod(id+float(k),2.)<1.?1.:-1.;
            float offset=side*u*(.27+.36*seed(key+5.))+min(u,1.)*
                    (1.55*jag(u*.39+key)+.41*jag(u*2.3+key));
            float dist=abs(dx-offset)/max(.048,width*.56*(1.-u/span));
            if(dist<hit.x) hit=vec3(dist,.93-.54*u/span,delay+u*.29);
        }
    }
    return hit;
}
// Distances are expressed in local bright-core widths, independent of screen size.
vec3 plasma(float d,float heat,float sparks){
    vec3 white=vec3(1.)*(1.-smoothstep(.24,1.15,d));
    vec3 pink=vec3(1.,.105,.27)*exp(-.36*d);
    vec3 violet=vec3(.55,.047,.59)*exp(-.082*d);
    return min(1.,heat*2.3)*white+heat*(pink+violet)+sparks*vec3(1.,.72,.49);
}
vec3 rotateRay(vec3 v,vec3 axis,float a){
    return v*cos(a)+cross(axis,v)*sin(a)+axis*dot(axis,v)*(1.-cos(a));
}
float hash(vec3 p){
    p=fract(p*.1031);
    p+=dot(p,p.yzx+33.33);
    return fract((p.x+p.y)*p.z);
}
// Direction-locked star field continues beyond the camera frustum.
vec3 night(vec3 v){
    vec3 grid=v*87.;
    float h=hash(floor(grid));
    float star=smoothstep(.87,1.,h)*(1.-smoothstep(.04,.24,length(fract(grid)-.5)));
    float cloud=sin(12.*v.x+4.*sin(6.*v.z)+19.*v.y);
    return vec3(.026,.031,.065)+vec3(.07,.055,.096)*smoothstep(.3,1.,cloud)+ice*star;
}
float edge(vec2 p,float d){
    float a=1.-depth(p), b=1.-d;
    return smoothstep(.12,.5,abs(a-b)/max(max(a,b),.000001));
}
// Projected capsules with round caps. Coverage and glow use maxima so a
// junction has no hard edge or additive hotspot. Tile bounds include the falloff.
vec3 fractureLayer(vec2 px,float sceneW,out vec2 offset,inout vec4 glass) {
    vec2 pixel=uv/px;
    float unit=1./(720.*px.y);
    int row=12+int(uv.x*32.)+32*int(uv.y*18.);
    int count=int(texelFetch(Fractures,ivec2(0,row),0).x);
    float t=Anchor.w;
    float burst=smoothstep(79.,81.,t)*(1.-smoothstep(82.,89.,t));
    float open=smoothstep(79.,85.,t)*(1.-smoothstep(160.,194.,t));
    vec3 light=vec3(0.);
    vec2 shift=vec2(0.);
    float weight=0.;
    for(int i=1;i<=count;i++){
        int id=int(texelFetch(Fractures,ivec2(i/4,row),0)[i%4]);
        ivec2 slot=ivec2(4*(id%32),id/32);
        vec4 line=texelFetch(Fractures,slot,0);
        vec4 style=texelFetch(Fractures,slot+ivec2(1,0),0);
        vec4 meta=texelFetch(Fractures,slot+ivec2(2,0),0);
        vec2 p=pixel-line.xy;
        if(meta.w>3.5){
            if(sceneW*meta.x<1.) continue;
            vec2 local=vec2(dot(p,line.zw),dot(p,vec2(-line.w,line.z)))/style.x;
            local.y/=style.y;
            float sd=max(max(local.x*.68+local.y,-local.y+.28*local.x),
                         max(-local.x-.22*local.y,local.x-.31*local.y))-.78;
            float alpha=style.z*(1.-smoothstep(-.1,.12,sd));
            float rim=style.z*exp(-abs(sd)*8.);
            if(alpha>glass.z) glass.xyz=vec3(line.zw*(.018+.006*sign(local.x)),alpha);
            glass.w=max(glass.w,rim);
            continue;
        }
        vec2 dir=line.zw-line.xy;
        float f=clamp(dot(p,dir)/max(.0001,dot(dir,dir)),0.,1.);
        vec2 v=p-dir*f;
        float d=length(v);
        if(d>=meta.z) continue;
        float visible=smoothstep(.96,1.01,sceneW*mix(meta.x,meta.y,f));
        if(visible<=0.) continue;
        float rad=mix(style.x,style.y,f);
        float edge=1.-smoothstep(meta.z*.64,meta.z,d);
        float a=visible*style.z*edge;
        float tip=style.w*exp(-length(p-dir)/max(1.,rad*2.+unit*3.));
        // Local irregularity fades at the ends, preserving round junctions.
        float haloRadius=rad;
        float ridge=grain(4.*f+float(id)*9.)-.5;
        rad*=1.+(.44*ridge+.13*sin(31.*f))*sin(f*3.14159265)*open;
        float u=d/rad;
        float core=1.-smoothstep(max(0.,rad-.67),rad+.67,d);
        float rim=exp(-.92*max(0.,u-.8));
        float haze=exp(-d/(haloRadius*3.+unit*1.9));
        float scatter=smoothstep(.96,1.,hash(vec3(floor(pixel/max(1.,unit)),7.)))*haze;
        // Nested offset edges are brightest on the major faults.
        float bevel=abs(u-1.85-.32*sin(dot(pixel,vec2(.09,.14))/unit));
        float layer=open*(1.-smoothstep(.02,.21,bevel))*smoothstep(1.,3.,rad);
        vec3 emission=vec3(1.16*core)+vec3(1.,.028,.23)*rim
                     +vec3(.53,.031,.82)*haze+ice*(layer*.75+scatter*.87+tip*2.8);
        light=max(light,emission*a*(1.+.57*burst*Style.x));
        if(style.w>.999 && f>=.999 && dot(dir,dir)>.01){
            vec2 axis=normalize(dir);
            vec2 tipPos=vec2(dot(v,axis),dot(v,vec2(-axis.y,axis.x)))/unit;
            float lead=smoothstep(0.,3.,tipPos.x)*(1.-smoothstep(4.,16.,tipPos.x));
            float thin=abs(tipPos.y-2.6*(grain(.42*tipPos.x)-.5));
            float sparks=hash(vec3(floor(tipPos*.58),float(id)));
            light=max(light,ice*a*lead*(.53*exp(-thin)+1.5*smoothstep(.91,1.,sparks)*exp(-.17*thin)));
        }
        float power=a*haze*(.37+.63*open+tip+burst);
        shift+=v/(d+rad)*power*power;
        weight+=power;
    }
    offset=px*unit*shift/max(.18,weight)*14.;
    return light;
}
// Signed distance to the union of all open faults. Only the exterior of
// the union emits light, so branches never draw a bright bar across a gap.
vec3 rupture(vec2 px,float sceneW,vec3 ray,vec3 raw) {
    float t=Anchor.w;
    int row=12+int(uv.x*32.)+32*int(uv.y*18.);
    int count=int(texelFetch(Fractures,ivec2(0,row),0).x);
    if(count==0) return raw;
    float unit=1./(720.*px.y);
    vec2 pixel=uv/px;
    float opening=smoothstep(81.,88.,t)*(1.-smoothstep(181.,200.,t));
    float split=smoothstep(82.,88.,t);
    float flash=smoothstep(79.,81.,t)*(1.-smoothstep(81.,88.,t));
    float sd=1e6, opacity=0., phase=0., radius=1., gap=0.;
    vec2 normal=vec2(0.);
    float total=0.;
    float plate=0., rim=0., turn=0.;
    vec2 refractUV=uv;
    vec3 fine=vec3(0.);
    for(int i=1;i<=count;i++){
        int id=int(texelFetch(Fractures,ivec2(i/4,row),0)[i%4]);
        ivec2 slot=ivec2(4*(id%32),id/32);
        vec4 line=texelFetch(Fractures,slot,0);
        vec4 style=texelFetch(Fractures,slot+ivec2(1,0),0);
        vec4 meta=texelFetch(Fractures,slot+ivec2(2,0),0);
        vec2 p=pixel-line.xy;
        if(meta.w>3.5){
            if(sceneW*meta.x<1.) continue;
            vec2 q=vec2(dot(p,line.zw),dot(p,vec2(-line.w,line.z)))/style.x;
            q.y/=style.y;
            float shape=max(max(q.x*.76+q.y,-q.y+.36*q.x),
                            max(-q.x-.18*q.y,q.x-.49*q.y))-.76;
            shape=max(shape,-q.x*.72+q.y*.66-.68);
            float edge=shape*style.x*style.y;
            float alpha=style.z*(1.-smoothstep(-1.,1.,edge));
            if(alpha>plate){
                plate=alpha;
                turn=meta.y;
                refractUV=uv+Style.x*(line.zw*.043-q*.046);
            }
            float lip=abs(edge)-unit*(style.w>=15.?1.65:.62);
            rim=max(rim,style.z*exp(-max(0.,lip)/max(.7,unit)));
            continue;
        }
        vec2 dir=line.zw-line.xy;
        float f=clamp(dot(p,dir)/max(.0001,dot(dir,dir)),0.,1.);
        vec2 v=p-dir*f;
        float d=length(v);
        if(d>=meta.z) continue;
        float visible=smoothstep(.97,1.01,sceneW*mix(meta.x,meta.y,f));
        if(visible<=0.) continue;
        float rad=mix(style.x,style.y,f);
        float a=visible*style.z*(1.-smoothstep(meta.z*.78,meta.z,d));
        if(meta.w>2.5){
            fine=max(fine,a*plasma(d/rad,.86,0.));
            continue;
        }
        vec2 coord=texelFetch(Fractures,slot+ivec2(3,0),0).xy;
        float r=mix(coord.x,coord.y,f);
        float arm=meta.w==1.?1.:0.;
        float pulse=exp(-abs(r-(t-112.)/14.)*18.)*smoothstep(110.,113.,t);
        float side=dot(v,vec2(-dir.y,dir.x))/max(1.,d*length(dir));
        float peak=1.-smoothstep(.0,.11,min(abs(r-.224),abs(r-.566)));
        float motion=.22*sin(32.*r+side*2.+t*.055)+.12*sin(91.*r+t*.04);
        float irregular=.17*(grain(153.*r+4.*side)-.5)+.06*sin(243.*r+side*3.);
        float span=arm>.5 ? (3.65+peak*5.45)*(1.+motion+irregular) : (meta.w<.5?1.15:1.8+motion);
        if(arm>.5) span*=.16+.84*smoothstep(.0,.12,r);
        if(meta.w<.5) span=1.15+2.15*smoothstep(131.,160.,t);
        float width=rad*opening*min(12.,span+.96*pulse);
        float dist=d-width;
        float w=a*exp(-abs(dist)/max(6.*unit,rad*3.));
        normal+=w*v/max(d,unit);
        total+=w;
        if(dist<sd){
            sd=dist;
            gap=width;
            radius=rad;
            opacity=a;

            phase=pulse;
        }
    }
    vec3 result=raw+fine;
    if(opacity>0.){
        float dist=abs(sd);
        float core=max(.67,mix(radius,.52*unit+.25*radius,split));
        float halo=exp(-dist/(4.*unit+1.8*radius));
        float influence=exp(-dist/(11.*unit+3.*radius))*opacity;
        normal/=max(.12,total);
        vec2 tangent=vec2(-normal.y,normal.x);
        float shear=opening*Style.x*influence;
        float peel=smoothstep(87.,100.,t)*(1.-smoothstep(115.,146.,t));
        vec2 offset=unit*px*shear*(normal*(9.+phase*6.+peel*7.)+tangent*(6.+4.*sin(t*.045)));
        vec2 sampleUV=clamp(uv+offset,px,1.-px);
        vec3 displaced=texture(WorldColor,sampleUV).rgb;
        displaced.r=texture(WorldColor,clamp(sampleUV+offset*.08,px,1.-px)).r;
        displaced.b=texture(WorldColor,clamp(sampleUV-offset*.08,px,1.-px)).b;
        float ghost=flash*Style.x*.31;
        result=mix(result,displaced,opening*opacity*(1.-ghost));
        vec3 voidColor=vec3(.001,.0008,.004);
        float inward=max(0.,-sd)/max(1.,gap);
        float n=dot(ray,vec3(65.,97.,39.));
        // Receding facets, broken silver lattice and small inward falling remnants.
        float terraces=0.;
        for(int k=1;k<=3;k++){
            float h=float(k);
            float z=.105*h+.039*sin(n*h+ray.x*4.+.026*t*h)+.024*grain(n+h);
            terraces+=exp(-abs(inward-z)*58.)*(.85/h)*smoothstep(.18,.46,grain(n*.17+h));
        }
        vec3 lattice=ray*26.+vec3(.5,.34,.21)*(inward*2.+.012*t);
        vec3 grid=abs(fract(lattice)-.5);
        float edge=min(max(grid.x,grid.y),min(max(grid.x,grid.z),max(grid.z,grid.y)));
        float wire=smoothstep(.423,.49,edge)*smoothstep(.36,.79,grain(.41*n));
        voidColor+=vec3(.65,.37,1.)*terraces+ice*(.47+.63*phase)*wire;
        float mote=hash(floor(vec3(n*8.,inward*23.-t*.39,1.)));
        voidColor+=ice*smoothstep(.985,1.,mote)*.3*(1.-inward);
        float insideGap=(1.-smoothstep(-1.,1.,sd))*split*smoothstep(0.,3.*unit,gap);
        result=mix(result,voidColor,insideGap*opacity);
        float fire=1.-smoothstep(core*.55,core+.67,dist);
        float lip=exp(-dist/(core*1.68));
        vec3 glow=vec3(1.35*fire)+vec3(1.,.023,.23)*lip+
                  vec3(.57,.017,.76)*halo*(1.-.87*insideGap);
        // Broken sky highlights accelerate toward each rim and vanish inside.
        float fall=smoothstep(117.,132.,t)*(1.-smoothstep(154.,171.,t));
        float star=smoothstep(.83,.99,grain(n*3.+dot(ray,vec3(27.,-51.,18.))));
        float trail=fract(.017*max(0.,sd)/unit+t*.054+floor(n)*.73);
        glow+=ice*fall*star*pow(trail,4.)*(1.-insideGap)*influence*1.9;
        result+=glow*opacity*(1.+(flash*.88+phase*1.72)*Style.x);
    }
    if(plate>0.){
        vec3 reflected=texture(WorldColor,clamp(refractUV,px,1.-px)).rgb;
        vec3 face=reflected*.62+night(normalize(ray+vec3(refractUV-uv,0.)))*1.7+ice*.09;
        result=mix(result,mix(vec3(.002,.001,.009),face,smoothstep(-.16,.16,turn)),plate);
    }
    // Project the finite beam analytically. The cracked sky stays behind it
    // even on shader packs whose depth texture does not include late geometry.
    vec3 base=Anchor.xyz+vec3(0.,.08,0.);
    float along=clamp(dot(base.xz,ray.xz)/max(1e-7,dot(ray.xz,ray.xz)),0.,1e6);
    vec3 center=base+vec3(0.,clamp(ray.y*along-base.y,0.,Action.z),0.);
    float beamDist=length(center-ray*max(0.,dot(ray,center)));
    float beamRadius=10.*(1.-smoothstep(120.,160.,t))*(.76+.24*smoothstep(79.,82.,t));
    float mask=(1.-smoothstep(beamRadius*.93,beamRadius*1.35+.12,beamDist))*smoothstep(.05,.85,beamRadius);
    return mix(result+ice*rim*1.2,raw,mask);
}
// A finite two-sided cut. The aperture is shared with Scar.touches.
const vec3 tearRim[9]=vec3[9](
    vec3(-15.,-18.,-18.),
    vec3(-2.,-59.,49.),
    vec3(12.,-39.,32.),
    vec3(18.,-47.,26.),
    vec3(29.,-17.,33.),
    vec3(38.,-27.,19.),
    vec3(53.,-2.,30.),
    vec3(59.,-8.,14.),
    vec3(78.,23.,23.));
// Keep the lethal profile exact. Convert its height residual to distance in
// the tilted plane, so the rim stays thin even at twenty times horizontal scale.
vec2 edgeDistance2(vec2 dx,float dy,vec2 dz,float height){
    vec2 t=clamp((dx*dz+dy*height)/(dz*dz+height*height),0.,1.);
    vec2 x=dx-t*dz,y=dy-t*height;
    return x*x+y*y;
}
float rimDistance(vec2 zy,float size,float height,float lean){
    zy.y/=height;
    float tilt=height*sqrt(1.+lean*lean);
    vec2 nearest=vec2(1.e10);
    bool inside=false;
    for(int j=1;j<=8;j++){
        vec3 a=tearRim[j-1],b=tearRim[j];
        float f=(zy.y-a.x)/(b.x-a.x);
        vec2 bounds=mix(a.yz,b.yz,f);
        if(f>=0.&&f<=1.)inside=zy.x>=bounds.x&&zy.x<=bounds.y;
        nearest=min(nearest,edgeDistance2((zy.x-a.yz)*size,(zy.y-a.x)*tilt,
                                          (b.yz-a.yz)*size,(b.x-a.x)*tilt));
    }
    float bottom=length(vec2((zy.x-clamp(zy.x,tearRim[0].y,tearRim[0].z))*size,
                             (zy.y-tearRim[0].x)*tilt));
    float dist=min(bottom,sqrt(min(nearest.x,nearest.y)));
    return inside?dist:-dist;
}
float scarNoise(vec2 p){
    vec2 i=floor(p),f=fract(p);
    f=f*f*(3.-2.*f);
    return mix(mix(hash(vec3(i,3.)),hash(vec3(i+vec2(1,0),3.)),f.x),
               mix(hash(vec3(i+vec2(0,1),3.)),hash(vec3(i+1.,3.)),f.x),f.y);
}
vec3 eclipse(vec2 q,float clock,float phase){
    float r=length(q);

    vec2 n=q/max(.001,r);
    float d=max(0.,r-1.);
    float bend=.38*log(1.+d)+.016*sin(clock+phase);
    vec2 u=mat2(cos(bend),sin(bend),-sin(bend),cos(bend))*n;
    float plume=scarNoise(u*5.+phase+vec2(0.,d*2.));
    float fibre=scarNoise(u*42.+d*7.);
    float halo=exp(-d*(4.9-3.7*plume))*(.23+.77*fibre);
    float line=abs(r-1.+.012*(fibre-.5));
    vec3 deep=vec3(.006,.004,.015)+vec3(.024,.016,.042)*scarNoise(q*.9);
    float curl=1.1*log(1.+d);
    vec2 flow=mat2(cos(curl),sin(curl),-sin(curl),cos(curl))*q;
    float swath=scarNoise(flow*vec2(1.2,3.3)+phase);
    float brush=scarNoise(flow*vec2(4.,29.)+swath*2.);
    deep+=vec3(.112,.082,.174)*swath*swath*(.6+.85*brush);
    vec3 dust=vec3(q*19.,phase)+.25*swath;
    float star=step(.963,hash(floor(dust)))*exp(-54.*dot(fract(dust)-.5,fract(dust)-.5));
    vec3 gas=deep+vec3(.21,.15,.16)*star+vec3(.64,.068,.042)*halo;
    gas+=vec3(.18,.038,.046)*plume*exp(-abs(d-.6-.16*fibre)*9.);
    float flare=abs(d-.045-.27*plume*plume);
    gas+=vec3(.69,.103,.035)*exp(-flare*43.)*plume*fibre;
    vec3 col=mix(vec3(.009,.001,.006),gas,smoothstep(.986,1.009,r));
    col+=vec3(1.,.057,.018)*(.54+.7*plume)*exp(-line*66.)
        +vec3(.47,.009,.004)*exp(-line*12.);
    return col;
}
// Coordinates on the torn sheet. Both faces and the hinged glass use this
// single boundary, expressed in horizontal profile units, with Y scaled by 2.5.
const int edges=35;
const vec2 outline[edges]=vec2[edges](
    vec2(-171.,102.),
    vec2(-139.,119.),
    vec2(-157.,145.),
    vec2(-97.,137.),
    vec2(-83.,164.),
    vec2(-39.,163.),
    vec2(-23.,176.),
    vec2(0.,171.),
    vec2(23.,195.),
    vec2(56.,166.),
    vec2(106.,171.),
    vec2(98.,154.),
    vec2(153.,159.),
    vec2(149.,131.),
    vec2(183.,112.),
    vec2(139.,96.),
    vec2(142.,62.),
    vec2(120.,45.),
    vec2(163.,19.),
    vec2(124.,20.),
    vec2(113.,-6.),
    vec2(80.,6.),
    vec2(52.,-10.),
    vec2(40.,-8.),
    vec2(20.,-22.),
    vec2(-18.,-37.5),
    vec2(-59.,-14.),
    vec2(-105.,-19.),
    vec2(-116.,-2.),
    vec2(-163.,2.),
    vec2(-146.,33.),
    vec2(-184.,50.),
    vec2(-148.,71.),
    vec2(-144.,87.),
    vec2(-119.,97.));

float sheetDistance(vec2 p){
    bool interior=false;
    float best=1e7;
    vec2 a=outline[edges-1];
    for(int i=0;i<edges;i++){
        vec2 b=outline[i],v=b-a,r=p-a;
        if((a.y>p.y)!=(b.y>p.y) && r.x<v.x*r.y/v.y)interior=!interior;
        vec2 s=r-v*clamp(dot(r,v)/dot(v,v),0.,1.);
        best=min(best,dot(s,s));
        a=b;
    }
    return (interior?1.:-1.)*sqrt(best);
}

// Small fragments follow a jittered cell field. Distance to the bisector
// keeps glints narrow even where two fracture sites are close together.
float splinter(vec2 p,float lip,float aa,out float bevel){
    bevel=0.;
    if(abs(lip)>24.)return lip;
    vec2 lattice=mat2(.083,-.037,.027,.112)*p;
    vec2 tile=floor(lattice),f=fract(lattice);
    vec2 nearest=vec2(10.),second=vec2(20.);
    float firstD=100.,secondD=200.,pick=0.;
    for(int i=0;i<9;i++){
        vec2 g=vec2(i%3-1,i/3-1);
        vec2 c=tile+g;
        vec2 v=g+.13+.74*vec2(hash(vec3(c,8.)),hash(vec3(c,13.)))-f;
        float dd=dot(v,v);
        if(dd<firstD){
            second=nearest;secondD=firstD;
            nearest=v;firstD=dd;pick=hash(vec3(c,23.));
        }else if(dd<secondD){
            second=v;secondD=dd;
        }
    }
    float edge=4.6*(secondD-firstD)/max(.001,length(second-nearest));
    float band=1.-smoothstep(3.,23.,abs(lip));
    bevel=(1.-smoothstep(.04,.21+aa*.48,edge))*band*smoothstep(.34,.96,pick);
    // Keep even the loose pieces above the generated shelf.
    if(pick>.75 && lip<0. && p.y> -43.)
        return max(lip,min(min(edge-.59,lip+16.*pick),p.y+43.));
    if(pick<.19 && lip>0.)return min(lip,max(.5-edge,lip-8.));
    return lip;
}

// Irregular forks grow out of actual corners. A broad phase leaves the centre
// clear and rejects the opposite side of the opening.
const int roots[11]=int[11](0,2,4,8,12,14,18,21,24,29,31);
float branchLine(vec2 p,vec2 a,vec2 b,float aa){
    vec2 v=b-a;
    vec2 q=p-a-v*clamp(dot(p-a,v)/dot(v,v),0.,1.);
    return exp(-length(q)/aa);
}
float branches(vec2 p,float aa){
    float light=0.;
    for(int i=0;i<11;i++){
        vec2 a=outline[roots[i]];
        vec2 delta=p-a;
        if(dot(delta,delta)>11000.)continue;
        vec2 outward=normalize(a-vec2(0.,70.));
        vec2 tangent=vec2(-outward.y,outward.x);
        float id=float(i);
        vec2 v=outward*(.57+.45*seed(id+27.));
        v+=tangent*(seed(id+37.)-.5)*.95;
        if(a.y<30.)v.y*=.28;
        vec2 b=a+v*18.+tangent*(seed(id+7.)-.5)*10.;
        vec2 c=b+v*22.-tangent*8.;
        vec2 end=c+v*(16.+27.*seed(id+16.))+tangent*3.;
        float w=.32+aa*.62;
        float front=branchLine(p,a,b,w);
        front=max(front,.73*branchLine(p,b,c,w*.8));
        front=max(front,.5*branchLine(p,c,end,w*.73));
        front=max(front,.43*branchLine(p,b,b+v*21.+tangent*12.,w*.62));
        light=max(light,front*(1.-smoothstep(14.,78.,length(delta))));
    }
    return light;
}

// A virtual sun behind the opening with bounded parallax. Its apparent
// diameter contracts along with the opening. At grazing angles the sun fades.
vec3 beyond(vec2 p,vec3 view,float clock,float phase){
    vec2 drift=vec2(view.z,view.y-.39);
    vec2 sky=p-vec2(-7.,64.)+drift*40.;
    vec2 q=sky/38.;
    q.y*=.96;
    float reveal=smoothstep(-.07,.17,view.y)*smoothstep(.12,.54,abs(view.x));
    vec3 cloud=eclipse(q,clock,phase);
    vec2 star=mat2(.17,.24,-.24,.17)*sky;
    vec2 jitter=vec2(hash(vec3(floor(star),1.)),hash(vec3(floor(star),4.)))*.68+.16;
    float spark=step(.94,hash(vec3(floor(star),7.)))*exp(-62.*dot(fract(star)-jitter,fract(star)-jitter));
    float wind=scarNoise(q*.82+vec2(.02*clock,0.));
    float filament=scarNoise(vec2(.95*q.x,7.*q.y-2.8*wind+1.2*q.x));
    vec3 veil=vec3(.23,.023,.061)*wind*filament*filament+vec3(.43,.38,.64)*spark;
    cloud+=veil*smoothstep(1.,1.55,length(q));
    return mix(vec3(.004,.002,.012)+veil*.045,cloud,reveal);
}

vec3 reflectionSky(vec3 ref,float bevel){
    vec2 p=ref.xz*5.+ref.y*2.+bevel*.36;
    float vapour=scarNoise(p)+.33*scarNoise(p*3.5)+.17*scarNoise(p*10.);
    float sun=smoothstep(.52,1.12,vapour);
    return mix(vec3(.072,.214,.52),vec3(.77,.886,1.),sun);
}

// Pairs of corners act as hinges. The opposite tip folds out of the sheet,
// so these flaps foreshorten and occlude one another as the camera moves.
const int hinges[9]=int[9](1,3,6,10,13,16,19,27,32);
vec3 hingePoint(vec2 p,float k){
    return vec3(.23*p.x-k*p.y,p.y,p.x);
}
vec3 hingedGlass(vec3 base,vec3 eye,vec3 ray,inout float limit,float k,float pixel){
    for(int i=0;i<9;i++){
        int j=hinges[i];
        vec2 a=outline[j],b=outline[j+1];
        float id=float(i);
        vec2 mid=mix(a,b,.25+.55*seed(id+8.));
        vec2 v=b-a;
        vec2 tip=mid+vec2(v.y,-v.x)*(.61+.57*seed(id+24.));
        vec3 root=hingePoint(a,k);
        vec3 u=hingePoint(v,k);
        vec3 w=hingePoint(tip-a,k);
        w.x+=(mod(id,3.)==0.?1.:-1.)*(8.+19.*seed(id+5.));
        vec3 n=cross(u,w);
        float denom=dot(ray,n);
        if(abs(denom)<.0001)continue;
        vec3 origin=eye-root;
        float d=-dot(origin,n)/denom;
        if(d<=.1||d>=limit)continue;
        vec3 h=cross(origin,ray)/denom;
        float s=-dot(h,w),t=dot(h,u);
        float edge=min(s,min(t,1.-s-t));
        if(edge<0.)continue;
        n=normalize(n);
        float bevel=1.-smoothstep(.003,.027+d*pixel*.03,edge);
        vec3 reflected=reflectionSky(reflect(ray,n),bevel);
        float glint=pow(1.-abs(dot(n,ray)),2.);
        vec3 pane=reflected*(.44+.48*glint+.17*t);
        pane+=mix(vec3(.95,.09,.065),vec3(.5,.82,1.),smoothstep(0.,.38,t))*bevel;
        base=mix(base,pane,.75+.25*bevel);
        limit=d;
    }
    return base;
}

// One finite plane per fragment. A broad phase rejects the entire cluster
// before any per-piece work. Plane intersections are compared in world units.
vec3 glassBanks(vec3 base,vec3 eye,vec3 ray,float limit,float size,float time,float height,float lean){
    vec3 center=vec3(124.*size,29.*height,0.);
    vec3 offset=center-eye;
    float nearD=clamp(dot(offset,ray),0.,limit);
    if(length(offset-ray*nearD)>212.*size+79.*height)return base;
    float closest=limit;
    vec3 result=base;
    float unit=sqrt(size);
    int count=height>4.?28:18;
    for(int i=0;i<count;i++){
        float id=float(i);
        float k=hash(vec3(id,Action.x,5.));
        float b=hash(vec3(id,Action.x,7.));
        float wave=time*(1.+mod(id,3.))+id*17.;
        float y=(9.+k*47.)*height+sin(wave)*.76;
        float zc=(mod(id,2.)<1.?-1.:1.)*(12.+b*33.);
        if(i<10)zc=(mod(id,2.)<1.?-1.:1.)*(7.+mod(floor(id*.5),3.)*8.+5.*b)/unit;
        float gap=(mod(id,4.)<2.?-1.:1.)*(4.+12.*k)*unit;
        float span=(i<6?5.6:2.5)*(.64+.57*b)*unit;
        if(height>1.){
            // Keep the centre open. Detached triangles drift near their
            // parent corner, on both sides and at several physical depths.
            int j=(i*13+3)%edges;
            if(i>=18)j=(i%2==0?3:12);
            vec2 corner=outline[j];
            vec2 outward=normalize(corner-vec2(0.,72.));
            vec2 seat=corner+outward*(5.+27.*b)+vec2(4.*sin(wave),3.*cos(wave));
            if(i>=18)seat+=vec2((k-.5)*51.,b*28.);
            y=max(-17.,seat.y)*height/2.5;
            zc=seat.x;
            gap=(mod(id,3.)<1.?1.:-1.)*(12.+42.*k)*size;
            span=(i<6?27.:i<12?16.:8.)*(.72+.55*b)*size;
        }
        vec3 pos=vec3((124.+.23*zc)*size-lean*y+gap,y,zc*size+cos(wave)*1.2);
        vec3 v=pos-eye;

        float along=dot(v,ray);
        if(along< -span*2.||along>closest+span*2.||length(v-along*ray)>span*1.65)continue;
        vec3 normal=normalize(vec3(1.,1.36*(b-.5)+.37*sin(wave),1.75*(k-.5)+.42*cos(wave)));
        float denom=dot(ray,normal);
        if(abs(denom)<.003)continue;
        float dist=dot(v,normal)/denom;
        if(dist<.12||dist>=closest)continue;
        vec3 right=normalize(cross(normal,vec3(0,1,0)));
        vec3 p=(dist*ray-v)/span;
        vec2 q=vec2(dot(p,right),dot(p,cross(right,normal)));
        float a=id*1.56+.19*sin(wave);
        q=mat2(cos(a),sin(a),-sin(a),cos(a))*q;
        q.y*=1.06+.78*b;
        float edge=min(min(.86-q.x-.39*q.y,.48+q.y+.21*q.x),
                       min(.71+q.x-.56*q.y,.53-q.y-.45*q.x));
        if(edge<0.)continue;
        vec3 ref=reflect(ray,normal);
        float bevel=1.-smoothstep(.01,.09,edge);
        float sky=scarNoise(ref.xz*4.5+ref.y*2.+bevel*.4);
        vec3 reflection=reflectionSky(ref,bevel);
        float glint=pow(1.-abs(denom),3.);
        reflection+=vec3(.1,.13,.15)*scarNoise(ref.xz*vec2(7.,38.)+sky);
        float face=step(.03,q.y-.42*q.x);
        vec3 pane=reflection*(.56+.27*face+.44*glint);
        pane+=vec3(.41,.73,1.)*(bevel*.42+exp(-edge*73.));
        pane+=vec3(1.,.069,.043)*bevel*smoothstep(-.45,.43,q.x);
        float visibility=smoothstep(.2,2.,dist)*(1.-smoothstep(250.,730.,dist/unit));
        result=mix(base,pane,visibility*min(1.,.76+bevel+.26*glint));
        closest=dist;
    }
    return result;
}
// Fine, sealed stress fractures on the continuation of the inclined sheet.
// No fill, eclipse or depth cut. The playable rim remains the sole open breach.
float stress(vec2 st,float aa,float time){
    float side=sign(st.x);
    vec2 p=vec2(abs(st.x),st.y);
    if(p.x<192. || p.x>422. || p.y<12. || p.y>217.)return 0.;
    if(side<0.)p.y=222.-p.y;
    p.y+=8.*(scarNoise(p*.043+side)-.5)+1.9*(scarNoise(p*.24)-.5);
    float light=0.;
    vec2 a=vec2(207.,53.);
    for(int j=1;j<=9;j++){
        float i=float(j);
        vec2 b=vec2(207.+i*21.+13.*(seed(i+42.)-.5),53.+i*13.+43.*(seed(i+side*7.)-.5));
        float w=.6+.42*min(aa,2.);
        float pulse=.56+.44*pow(.5+.5*cos(.01309*time-i*.71+side),4.);
        float line=branchLine(p,a,b,w)+.22*branchLine(p,a,b,w*5.)+.053*branchLine(p,a,b,w*15.);
        if(j==2 || j==4 || j==7){
            vec2 tip=b+vec2(13.+19.*seed(i),j==4?25.:-24.);
            line+=.75*branchLine(p,b,tip,w*.8)+.42*branchLine(p,tip,tip+vec2(9.,-3.),w*.55);
        }
        light=max(light,line*pulse);
        a=b;
    }
    return light*smoothstep(207.,244.,p.x)*(1.-smoothstep(354.,404.,p.x));
}

vec3 breach(vec3 base,vec3 eye,vec3 ray,inout float limit,float scale,float clock,vec2 px){
    bool large=scale>1.;
    float height=!large?1.:(scale<15.?300.:480.)/93.;
    if(large)eye.y-=15.*height+(scale<15.?24.:32.);
    float lean=scale<15.?.18:.217;
    float size=!large?1.:(scale<15.?140.:230.)/108.;
    eye.x-=124.;
    eye.xz*=scale/size;
    ray.xz*=scale/size;
    float cycle=clock*.00026179939;
    vec3 view=normalize(ray*vec3(size,1.,size));
    vec3 normal=vec3(1.,lean/size,-.23);
    float denom=dot(ray,normal);
    if(abs(denom)>.000001){
        float d=-dot(eye,normal)/denom;
        vec3 p=eye+ray*d;
        vec2 st=p.zy*vec2(1.,2.5/height);
        if(scale>15. && d>0. && d<limit)
            base+=stress(st,d*px.y/size,clock)*vec3(.78,.068,.146);
        if(d>0.&&d<limit&&abs(st.x)<293.&&abs(st.y-80.)<225.){
            float aa=clamp(d*px.y/size,.045,2.4);
            float lip=large?sheetDistance(st):rimDistance(p.zy,size,height,lean);
            float hairline=0.;
            float original=lip;
            if(large){
                lip=splinter(st,lip,aa,hairline);
                // No decorative hole may expose an invisible lethal facet.
                if(abs(st.x)<63.&&lip<2.&&st.y> -39.&&st.y<196.)
                    lip=max(lip,rimDistance(p.zy,size,height,lean)/size);
            }
            if(large&&lip<4.&&lip> -106.){
                float fork=branches(st,aa);
                base+=vec3(1.,.22,.24)*fork/(1.+.3*aa);
            }
            if(lip> -8.){
                float chip=scarNoise(floor(st*.6)*.27)+.35*scarNoise(st*1.6);
                float heat=scarNoise(st*.037+Action.x);
                float cut=lip-.84*chip;
                float seam=abs(cut);
                float light=(.13+.87*smoothstep(.24,.85,heat))*(.58+.6*chip);
                light*=mix(1.,.33,smoothstep(2.,11.,abs(original)));
                vec3 inner;
                if(large){
                    inner=beyond(st,view,cycle*30.,Action.x);
                    // Preserve the old lethal plane. The red contact outline
                    // becomes visible at close range, including on the back.
                    if(d<125.*size){
                        float core=abs(rimDistance(p.zy,size,height,lean))/size;
                        float wake=1.-smoothstep(48.,125.,d/size);
                        inner+=vec3(1.,.12,.035)*wake*(exp(-core/(.22+aa))+.32*exp(-core*.4));
                    }
                }else{
                    vec3 axis=normalize(vec3(sign(view.x),.265,.047));
                    vec3 side=normalize(cross(axis,vec3(0,1,0)));
                    vec2 q=vec2(dot(view,side),dot(view,cross(side,axis)))/.154;
                    inner=mix(vec3(.003,.001,.007),eclipse(q,cycle*30.,Action.x),
                              smoothstep(-.08,.19,view.y)*smoothstep(.7,.91,dot(axis,view)));
                }
                vec3 wall=vec3(.067,.016,.062)+vec3(.34,.046,.049)*chip*light;
                vec3 opening=mix(wall,inner,smoothstep(.0,1.1+1.9*(1.-abs(view.x)),cut));
                base=mix(base,opening,smoothstep(-aa,aa,lip));
                base+=vec3(.61,.012,.033)*exp(-abs(lip)*.45)*light;
                base+=vec3(1.,.146,.095)*light*(.79*exp(-seam/(.21+aa))+.52*exp(-abs(lip)/(.11+aa)));
                base+=hairline*vec3(.38,.105,.12);
                if(lip>0.)limit=d;
            }
        }
    }
    if(large){
        vec3 toSheet=vec3(1.,2.5/height,1.);
        vec3 o=eye*toSheet;
        vec3 r=ray*toSheet;
        float h=clamp(dot(vec3(0.,70.,0.)-o,r)/dot(r,r),0.,limit);
        if(length(o+r*h-vec3(0.,70.,0.))<239.)
            base=hingedGlass(base,o,r,limit,lean*height/(2.5*size),px.y/size);
    }
    eye.x+=124.;
    return glassBanks(base,eye*vec3(size,1.,size),view,limit,size,cycle*26.,height,lean);
}

// XZ is in strike units, Y in blocks. Match Scar.distance including its event phase.
float scarRadius(vec2 p){
    float r=length(p);
    if(r<.00001)return 0.;
    float a=atan(p.y,p.x);
    return r*(1.+.032*sin(5.*a+Action.x)+.019*cos(9.*a));
}
float heightGap(float y){return max(0.,abs(y-24.)-72.);}

// Integrate only the segment in front of visible terrain or the tear.
// A soft penumbra continues past the damage slab. It never changes gameplay.
float extinction(vec3 eye,vec3 ray,float limit,float range){
    if(range>=78.)return 1.;
    vec3 o=(eye-vec3(0.,24.,0.))*vec3(1.,.49,1.);
    vec3 v=ray*vec3(1.,.49,1.);
    float speed=length(v);
    v/=speed;
    float k=-dot(o,v);
    vec3 nearPoint=o+k*v;
    float span=73.*73.-dot(nearPoint,nearPoint);
    if(span<=0.)return 1.;
    float halfChord=sqrt(span);
    float a=max(0.,k-halfChord), b=min(limit*speed,k+halfChord);
    if(b<=a)return 1.;
    float ds=(b-a)/10.;
    float sum=0.;
    // Vary the falloff with the world position of the closest point, not screen UVs.
    float wisp=scarNoise(nearPoint.xz*.092+nearPoint.y*.038+Action.x)-.5;
    for(int i=0;i<10;i++){
        vec3 p=o+v*(a+(float(i)+.5)*ds);
        float gap=abs(p.y);
        float edge=scarRadius(p.xz)-24.;
        float veil=1.-smoothstep(6.,35.28,gap);
        float ink=1.-smoothstep(-13.,11.,edge+.019*gap*gap+3.8*wisp);
        float haze=1.-smoothstep(-12.,34.,edge+.012*gap*gap+7.*wisp);
        sum+=veil*(.027*haze*haze+.145*ink*ink*veil);
    }
    // Beyond local terrain draw distance the sky would carry a floating black silhouette.
    float coverage=1.-smoothstep(26.,78.,range);
    return mix(1.,exp(-ds*sum),coverage);
}

// The glyph field lives on the sky dome. Integer longitude cells wrap at the seam.
float brokenSign(vec3 dir,float clock){
    if(dir.y<.065 || dir.y>.96)return 0.;
    vec2 tile=vec2((atan(dir.z,dir.x)/6.2831853+.5)*32.,asin(dir.y)*5.);
    vec2 cell=floor(tile);
    float k=hash(vec3(cell,8.+Action.x));
    if(k<.76)return 0.;
    vec2 q=fract(tile)-.5-.38*(vec2(hash(vec3(cell,1.)),hash(vec3(cell,2.)))-.5);
    q.x*=sqrt(max(.1,1.-dir.y*dir.y));
    q*=mix(4.6,9.,hash(vec3(cell,5.)));
    float a=k*43.4;
    q=mat2(cos(a),sin(a),-sin(a),cos(a))*q;
    if(max(abs(q.x),abs(q.y))>1.35)return 0.;
    float w=.037;
    float mark=branchLine(q,vec2(0,-.93),vec2(.04,.12),w)
              +branchLine(q,vec2(.05,.29),vec2(.07,.84),w);
    mark+=branchLine(q,vec2(.04,.64),vec2(.43,.32),w);
    if(k>.87)mark+=branchLine(q,vec2(.43,.32),vec2(.11,-.13),w);
    if(k<.94)mark+=branchLine(q,vec2(-.42,.04),vec2(.21,-.54),w);
    float arc=abs(length(q)-.68);
    if(k>.9)mark+=.44*exp(-arc*32.)*smoothstep(.21,.4,abs(q.x+.28*q.y));
    mark+=.105*exp(-dot(q,q)*2.6);
    float beat=.68+.32*cos(clock*.010472+k*76.);
    return min(1.,mark)*beat*smoothstep(.065,.21,dir.y)*(1.-smoothstep(.74,.96,dir.y));
}

vec3 mourningSky(vec3 raw,vec3 dir,float clock,bool ultra){
    float high=smoothstep(-.085,.58,dir.y);
    float grey=dot(raw,vec3(.24,.68,.08));
    vec3 air=mix(vec3(.047,.054,.082),vec3(.009,.015,.039),high);
    air+=raw*vec3(.145,.166,.231)/(1.+.77*grey);
    vec3 g=dir*94.;
    float h=hash(floor(g));
    vec3 d=fract(g)-.5;
    float square=dot(d,d);
    float stars=smoothstep(.89,.998,h)*(.84*exp(-square*60.)+.16*exp(-square*10.));
    air+=vec3(.45,.54,.71)*stars*smoothstep(.01,.38,dir.y);
    air+=vec3(.79,.067,.078)*brokenSign(dir,clock);
    if(ultra && dir.y>.0){
        float phase=clock*.001570796;
        vec2 uv=dir.xz*3.1+Action.x;
        float f=scarNoise(uv+vec2(cos(phase),sin(phase))*.24*Style.x);
        float fold=dir.y-.28-.49*f-.054*sin(dir.z*12.+phase*2.);
        float ripple=exp(-abs(fold)*13.)+.46*exp(-abs(fold+.09)*31.);
        air+=vec3(.072,.009,.038)*ripple*(.27+.73*scarNoise(uv*3.));
    }
    return air;
}

// During the aftermath pass Fractures carries two material/height pairs per column.
vec4 relicColumn(vec2 p){
    return floor(texelFetch(Fractures,ivec2(mod(floor(p),256.)),0)*255.+.5);
}
float atHeight(vec4 data,float y,float tolerance){
    if(data.z>0. && abs(data.w-y)<=tolerance)return data.z;
    if(data.x>0. && abs(data.y-y)<=tolerance)return data.x;
    return 0.;
}
// Heights are the TOP of each block relative to Grid. Keep the entire face at full
// strength and allow a sub-pixel falloff outside it, even at grazing angles.
vec3 relicPair(vec2 pair,float y,float margin){
    if(pair.x<.5 || pair.x>3.5)return vec3(0.);
    float gap=abs(y-(pair.y-.5))-.5;
    float mask=1.-smoothstep(margin*.35,margin,gap);
    return mask*vec3(pair.x==1.?1.:0.,pair.x==2.?1.:0.,pair.x==3.?1.:0.);
}
vec3 relicCell(vec2 cell,float y,float margin){
    vec4 data=relicColumn(cell);
    return max(relicPair(data.xy,y,margin),relicPair(data.zw,y,margin));
}
vec3 relicLight(vec3 col,vec3 raw,vec3 hit,vec2 rel,float dist,float clock,float footprint){
    // The shader pack jitters its depth samples independently from our camera.
    // Blend just the columns straddling a block boundary, never encoded IDs/heights.
    float margin=clamp(footprint,.012,.19);
    vec2 cell=floor(hit.xz);
    vec2 f=fract(hit.xz)-.5;
    vec2 side=sign(f);
    vec2 w=.5*smoothstep(vec2(.5-margin),vec2(.5),abs(f));
    vec3 mask=relicCell(cell,hit.y,margin);
    if(w.x>0.)mask=mix(mask,relicCell(cell+vec2(side.x,0.),hit.y,margin),w.x);
    if(w.y>0.){
        vec2 row=cell+vec2(0.,side.y);
        vec3 other=relicCell(row,hit.y,margin);
        if(w.x>0.)other=mix(other,relicCell(row+vec2(side.x,0.),hit.y,margin),w.x);
        mask=mix(mask,other,w.y);
    }
    float coverage=dot(mask,vec3(1.));
    if(coverage<.001)return col;
    mask/=max(1.,coverage);
    float violet=mask.g/max(.001,min(1.,coverage));
    vec3 tint=vec3(1.,.107,.068)*(mask.r+.76*mask.b)+vec3(.53,.238,.99)*mask.g;
    float signal=mix(raw.r-max(raw.g,raw.b*.72),min(raw.b-raw.g,raw.r-raw.g)*1.85,violet);
    vec2 texel=1./vec2(textureSize(WorldColor,0));
    vec2 dx=vec2(texel.x,0.),dy=vec2(0.,texel.y);
    vec3 soft=.25*(texture(WorldColor,uv+dx).rgb+texture(WorldColor,uv-dx).rgb
                  +texture(WorldColor,uv+dy).rgb+texture(WorldColor,uv-dy).rgb);
    float detail=mix(soft.r-max(soft.g,soft.b*.72),min(soft.b-soft.g,soft.r-soft.g)*1.85,violet);
    float vein=smoothstep(.005,.20,mix(signal,detail,.64));
    float a=atan(rel.y,rel.x);
    float wave=mix(cos(a*56.-clock*.05235988+Action.x),cos(a*128.-clock*.05235988+Action.x),violet);
    float front=smoothstep(.50,1.,wave);
    vec2 tangent=vec2(-rel.y,rel.x);
    vec2 forward=sign(tangent)*step(abs(tangent.yx),abs(tangent));
    float end=1.-step(.5,atHeight(relicColumn(cell+forward),round(hit.y),2.));
    float pulse=.5+.5*sin(clock*.020944+a*11.);
    // Integrate fine veins into the base glow as their screen footprint shrinks.
    float ink=mix(.27+.40*vein,.43,smoothstep(7.,40.,dist));
    float amp=(.48+.12*pulse+.22*front+.11*end*front*front)*(1.-.45*smoothstep(.43,.95,max(col.r,col.b)));
    return col+tint*ink*amp*(1.-smoothstep(76.,109.,dist));
}

vec3 aftermath(vec3 raw,vec3 ray,vec3 point,float z,vec2 px){
    float t=Anchor.w, clock=Action.w;
    vec3 eye=-Anchor.xyz;
    vec3 skyDir=ray;
    vec3 face=cross(dFdx(point),dFdy(point));
    float flatness=abs(face.y)*inversesqrt(max(dot(face,face),1e-20));
    float size=max(1.,Style.z);
    eye.xz/=size; ray.xz/=size; point.xz/=size;
    float farD=z>.999995?80000.:length(point)/max(.00001,length(ray));
    vec3 local=eye+point;
    float r=length(local.xz);
    float nearZone=1.-smoothstep(150.,size>1.?380.:280.,length(eye.xz));
    float grey=dot(raw,vec3(.24,.68,.08));
    float ash=max(nearZone*.72,(1.-smoothstep(168.,size>1.?320.:260.,r))*step(farD,600.));
    vec3 dusk=mix(raw,vec3(.86,.935,1.045)*grey,.56);
    vec3 col=mix(raw,dusk*(.74-.21*grey)+vec3(.012,.015,.022),ash);
    if(z>.999995){
        col=mix(raw,mourningSky(raw,skyDir,clock,size>15.),nearZone);
    }else if(Style.w>.5 && farD<109. && r>37. && r<212.){
        vec3 hit=Grid+vec3(point.x*size,point.y,point.z*size)+skyDir*(.007+.00024*farD);
        float footprint=farD*max(px.x,px.y)*2.4;
        // Re-intersect the unjittered viewing ray with the voxel plane. A depth
        // error of a few millimetres can otherwise jump a whole row on the horizon.
        float dy=round(hit.y)-hit.y;
        if(abs(skyDir.y)>.025 && abs(dy)<clamp(footprint*1.4,.024,.23)){
            hit+=skyDir*(dy/skyDir.y);
        }
        col=relicLight(col,raw,hit,local.xz*size,farD,clock,footprint);
    }
    float range=scarRadius(eye.xz);
    float elevation=1.-smoothstep(0.,7.,heightGap(eye.y));
    float loss=elevation*(1.-smoothstep(24.,80.,range));
    // Only a weak displacement remains where the beam crossed the air.
    float k=clamp(-dot(eye.xz,ray.xz)/max(1e-9,dot(ray.xz,ray.xz)),0.,farD);
    vec3 closest=eye+ray*k;
    if(k>0. && abs(closest.y-44.)<70. && dot(closest.xz,closest.xz)<16.){
        float lens=exp(-dot(closest.xz,closest.xz)*.4)*(1.-smoothstep(34.,70.,abs(closest.y-44.)));
        vec2 offset=px*vec2(2.4*sin(closest.y*.074+clock*.013),.7)*lens*Style.x;
        col+=.19*lens*(texture(WorldColor,clamp(uv+offset,.001,.999)).rgb-raw);
    }
    float cutLimit=farD;
    col=breach(col,eye,ray,cutLimit,size,clock,px);
    if(loss>0.){
        float distant=smoothstep(3.,min(117.,12.*size),cutLimit);
        float luminance=dot(col,vec3(.24,.68,.08));
        col=mix(col,luminance*vec3(.87,.95,1.),loss*.74);
        col*=1.-loss*(.51+.32*distant);
    }
    // A few embers cling to the last walkable blocks. No sky outline.
    if(z<.999995 && farD<=cutLimit && heightGap(local.y)<8. && r<33.){
        float edge=(scarRadius(local.xz)-24.)*size;
        float layer=1.-smoothstep(0.,8.,heightGap(local.y));
        // Distance fog handles long rays. Keep a legible rock face at the viewer's feet.
        col*=1.-layer*.56*(1.-smoothstep(-22.,2.,edge))*smoothstep(5.,48.,farD);
        if(Style.w>.5 && edge>0. && edge<6. && farD<92. && skyDir.y<-.025 && flatness>.84){
            vec3 hit=Grid+vec3(point.x*size,point.y,point.z*size)+skyDir*(.007+.00024*farD);
            hit.y-=.004+.00095*farD;
            if(atHeight(relicColumn(hit.xz),floor(hit.y)+1.,.1)==4.){
                float ember=scarNoise(local.xz*size*.59);
                float heat=smoothstep(.35,.75,ember)*exp(-abs(edge-1.2)*.92);
                col+=vec3(.31,.043,.022)*heat*layer*(1.-smoothstep(38.,92.,farD));
            }
        }
    }
    float transmission=extinction(eye,ray,cutLimit,range);
    // The separate core cover still owns complete blackout inside the lethal volume.
    float relief=(1.-smoothstep(8.,68.,farD))*step(farD,cutLimit);
    col=max(col,vec3(0.))*mix(transmission,1.,.62*relief);

    float age=t-Action.z;
    if(age>=60. || Style.y<=0. || (size>1. && age>=0.))return col;
    vec2 q=(uv-.5)*vec2(px.y/px.x,1.);
    float stripe=hash(vec3(floor(uv.y*68.),floor(t*.4),1.));
    float cut=step(.76,stripe)*(.18*stripe-.16)*Style.x;
    float flash=smoothstep(209.,217.,t)*(1.-smoothstep(225.,237.,t));
    vec3 stage=raw;
    if(t<217.){
        vec2 u=clamp(uv+vec2(cut,0.)*smoothstep(187.,207.,t),.001,.999);
        vec3 inv=1.-texture(WorldColor,u).rgb;
        float wire=max(edge(u+vec2(px.x*2.,0.),depth(u)),edge(u+vec2(0.,px.y*2.),depth(u)));
        stage=mix(stage,inv,smoothstep(180.,194.,t));
        stage=mix(stage,vec3(.021)+inv*.081+wire*vec3(.84,.92,1.),smoothstep(194.,207.,t));
    } else {
        float u=t-222.;
        float ring=length(q)-.364-.00029*u;
        float glyph=grain(floor(atan(q.y,q.x+.00001)*44.)+floor(length(q)*150.));
        float seal=exp(-abs(ring)*240.)+step(.63,glyph)*(1.-smoothstep(.007,.028,abs(ring)))*.52;
        float seam=abs(q.y+.0009*sin(22.*q.x+u*.16));
        float dust=hash(vec3(floor((q+vec2(.00055*u,0.))*vec2(61.,254.)),1.));
        stage=vec3(.006,.008,.012)+vec3(.81,.89,1.)*(seal*.22*exp(-.021*u)+
            exp(-seam*360.)*(.44+.41*cos(q.x*6.))+.34*step(.988,dust)*exp(-seam*6.));
        float front=age*.021-length(q)+cut;
        stage=mix(stage,col,smoothstep(-.055,.065,front));
        stage+=vec3(.44,.017,.006)*exp(-abs(front)*38.);
    }
    stage=mix(stage,vec3(1.),flash*Style.x);
    return mix(t<216.?raw:col,stage,Style.y*(.21+.79*Style.x));
}
void main(){
    vec2 px=1./vec2(textureSize(WorldDepth,0));
    float t=Anchor.w;
    vec3 axis=Anchor.xyz;
    vec2 origin=Style.zw;
    vec4 raw=texture(WorldColor,uv);
    float z=depth(uv);
    vec3 point=world(uv,z);
    vec3 ray=normalize(world(uv,.99)-world(uv,0.));
    if(Action.y>2.5){fragColor=vec4(mix(raw.rgb,aftermath(raw.rgb,ray,point,z,px),strength),raw.a);return;}
    float dist=length(point);
    vec2 flatAxis=axis.xz;
    if(length(flatAxis)<.1) flatAxis=vec2(0.,-1.);
    vec3 forward=normalize(vec3(flatAxis.x,0.,flatAxis.y));
    vec3 right=vec3(-forward.z,0.,forward.x);
    float face=dot(ray,forward);
    float x=dot(ray,right), y=ray.y;
    float spine=.32*smoothstep(-.05,.42,y)-.15*smoothstep(.44,.92,y);
    float rough=.054*(grain(18.*y)-.5)+.025*(grain(49.*y)-.5)+.009*(grain(160.*y)-.5);
    float cut=x-spine-rough-.027*sin(21.*y)-.008*sin(72.*y);
    vec2 shift=vec2(0.);
    vec4 glass=vec4(0.);
    vec3 fissure=vec3(0.);
    if(Action.y>.5){
        float sceneW=z>.99998 ? 1e7 : 1./max(1e-7,(Unproject*vec4(uv*2.-1.,z*2.-1.,1.)).w);
        if(Action.y>1.5){
            fragColor=vec4(mix(raw.rgb,rupture(px,sceneW,ray,raw.rgb),strength),raw.a);
            return;
        }
        fissure=fractureLayer(px,sceneW,shift,glass);
    }
    float farMask=smoothstep(14.,68.,dist);
    float split=smoothstep(79.,85.,t)*(1.-smoothstep(167.,195.,t))*smoothstep(.05,.45,face)*.42;
    vec2 off=uv-origin;
    vec2 delta=vec2(off.x*.104,-.077)*exp(-5.5*dot(off,off))*Action.x*Style.y;
    delta.y+=(2.*smoothstep(-.04,.04,cut)-1.)*.047*split*exp(-5.*x*x);
    float radial=length(point-axis);
    float wave=(z<.99998 && t>=46. && t<76.) ?
        (1.-smoothstep(0.,6.,abs(radial-Action.w*210.)))*smoothstep(0.,.04,Action.w):0.;
    delta+=off*wave*.024+shift;
    vec2 border=min(uv,1.-uv);
    vec2 q=uv+delta*farMask*Style.x*smoothstep(0.,.12,min(border.x,border.y));
    if(!inside(q)||length(world(q,depth(q)))<14.) q=uv;
    vec3 base=texture(WorldColor,q).rgb;
    float d=depth(q);
    float fold=Action.z;
    if(d>.99998 && z>.99998 && face>-.05 && fold>0.){
        // Directional layers have no screen-space texture boundary, even during camera turns.
        float wing=smoothstep(-.04,.04,cut);
        float spread=mix(.47,.62,wing)+.06*sin(8.*y+3.*x)+.45*rough;
        float veil=(1.-smoothstep(.12,spread,abs(cut)))*smoothstep(.0,.32,y+.035*sin(9.*x));
        float a=mix(.54*smoothstep(.25,1.,fold),fold,wing);
        vec3 v=rotateRay(ray,normalize(right+forward*((1.-wing)*.42)),a*Style.x*1.06);
        base=mix(base,night(v),.87*veil*smoothstep(.0,.25,fold)*smoothstep(-.05,.25,face));
    }
    float recovery=smoothstep(0.,.56,Tone.w-.44*(1.-smoothstep(12.,230.,dist)));
    base=mix(base,vec3(dot(base,vec3(.2126,.7152,.0722))),Tone.x*(1.-recovery));
    if(Tone.y>0.||wave>0.){
        vec2 dx=vec2(px.x,0.),dy=vec2(0.,px.y);
        float e=max(max(edge(q+dx,d),edge(q-dx,d)),max(edge(q+dy,d),edge(q-dy,d)));
        // Keep a negative image beneath the frozen outlines even on featureless skies.
        vec3 negative=vec3(.08,.105,.14)+.59*(1.-clamp(base,0.,1.));
        base=mix(base,mix(negative,ice,clamp(e,0.,1.)),Tone.y);
        if(wave>0. && d<.99998){
            vec3 cell=abs(fract(point-axis+Grid)-.5);
            float line=min(max(cell.x,cell.y),min(max(cell.y,cell.z),max(cell.z,cell.x)));
            base+=ice*wave*(.8*e+.58*smoothstep(.445,.49,line));
        }
    }
    // The light lives on the visible surface, including water and steps.
    // No block scans, intermediate render targets, or emission through walls.
    if(t>7. && t<76. && d<.99998){
        vec3 local=world(q,d)-axis;
        float r=length(local.xz);
        if(r<70. && abs(local.y)<11. && r<(t-7.)*5.3){
            vec3 crack=fault(local.xz,r);
            float tip=(t-7.)*5.3-r-crack.z;
            float reveal=smoothstep(0.,3.,tip);
            float fall=1.-smoothstep(23.,37.,t+4.*r/67.);
            float echo=smoothstep(42.,46.,t)*(1.-smoothstep(r,r+9.,Action.w*210.));
            float gate=(1.-smoothstep(56.,70.,r))*(1.-smoothstep(5.,11.,abs(local.y)))*reveal;
            float fleck=hash(floor(vec3(local.xz*4.2,6.)));
            float heat=crack.y*(.87+.27*fleck+.64*exp(-abs(tip)*.18));
            float spark=smoothstep(.93,1.,fleck)*exp(-crack.x*.24);
            vec3 glow=plasma(crack.x,heat,spark);
            base+=gate*(fall+.62*echo)*(1.-Tone.y)*glow;
            base+=gate*Tone.y*ice*.52*(1.-smoothstep(.2,1.35,crack.x));
        }
    }
    if(glass.z>0.){
        vec2 sampleUV=clamp(q+glass.xy*Style.x,px,1.-px);
        vec3 shard=texture(WorldColor,sampleUV).rgb*.66+night(normalize(ray+vec3(glass.xy,0.)))*1.6;
        base=mix(base,shard+ice*.18,glass.z);
    }
    base+=ice*glass.w*1.4+fissure;
    vec2 r=off*vec2(px.y/px.x,1.);
    base=mix(base,vec3(1.),Tone.z*(.46+.54*exp(-5.5*dot(r,r))));
    fragColor=vec4(mix(raw.rgb,base,strength),raw.a);
}
