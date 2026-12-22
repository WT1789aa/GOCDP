#version 150
uniform sampler2D Sampler0,Sampler1,Sampler2,Sampler3,Sampler4;
uniform vec4 Exit; // farewell seconds, live frame valid
uniform vec4 Event; // type, progress, direction, captured frame available
uniform vec4 Lens;     // yaw, pitch, aspect, tan(vertical field/2)
uniform vec4 Motion;   // virtual camera position, speed
uniform vec4 Clock;    // seconds, pixel angle, detail, envelope
in vec2 screen;
out vec4 fragColor;
const float tau=6.283185307;
mat2 turn(float a){float s=sin(a),c=cos(a);return mat2(c,s,-s,c);}
float hash(vec2 p){
    vec3 a=fract(vec3(p.xyx)*vec3(.1031,.103,.0973));
    a+=dot(a,a.yzx+33.33);
    return fract((a.x+a.y)*a.z);
}
float noise(vec3 x){
    vec3 b=floor(x),f=fract(x);
    f=f*f*(3.-2.*f);
    vec2 p=b.xy+f.xy+vec2(37.,17.)*b.z;
    vec2 n=texture(Sampler0,(p+.5)/256.).rg;
    return mix(n.r,n.g,f.z);
}
float mist(vec3 p){
    float amp=.53, sum=0.;
    for(int i=0;i<6;i++){
        sum+=amp*noise(p);
        p=p.zxy*2.12+vec3(4.5,3.7,1.3);
        amp*=.485;
    }
    return sum;
}
// Starlight, cold gas and fine dust have different distributions in the atlas.
float pulse(int kind){
    return abs(Event.x-float(kind))<.1?smoothstep(0.,.36,Event.y)*(1.-smoothstep(.53,1.,Event.y)):0.;
}
vec2 galactic(vec3 ray){
    vec3 pole=normalize(vec3(.41,1.,-.40));
    vec3 right=normalize(cross(pole,vec3(0.,0.,1.)));
    vec3 front=cross(right,pole);
    return vec2(.5+atan(dot(ray,right),dot(ray,front)+.000001)/tau,
                .5+asin(clamp(dot(ray,pole),-1.,1.))*(3072./896.)/tau);
}
vec3 atlas(vec2 coord){
    return texture(Sampler1,vec2(coord.x,clamp(coord.y,.0007,.9993))).rgb;
}
vec3 galaxy(vec3 v,float t,out float opacity){
    vec2 uv=galactic(v);
    vec3 data=atlas(uv);
    vec3 p=v*4.+vec3(1.7,2.,.002*t);
    float wave=noise(p*2.+.65*noise(p*4.));
    float wisps=noise(p*13.+vec3(wave*2.,t*.009,0.));
    float gas=data.r*(.86+.22*wave+.22*wisps);
    float bloom=pulse(1)*smoothstep(.32,.95,dot(v.xz,vec2(cos(Event.z),sin(Event.z))));
    float core=data.g*(.88+.24*wisps+.32*bloom);
    opacity=gas*.63+core*.35;
    vec3 c=vec3(.017,.037,.090)+vec3(.036,.062,.142)*wave;
    c+=vec3(.105,.227,.46)*gas;
    c+=vec3(.57,.64,.78)*core;
    c+=vec3(.65,.78,.98)*data.b*(.54+.42*core);
    c+=vec3(.055,.09,.19)*smoothstep(.31,.89,wisps+.48*gas)*wave*(.14+gas);
    return c;
}
// Stereographic sky projection keeps stellar cores circular near the horizon.
vec3 cluster(vec3 v,float density,float power,float t){
    vec2 p=v.xz/(1.+v.y)*density;
    vec2 id=floor(p);
    float h=hash(id+3.15);
    if(h<.66)return vec3(0.);
    vec2 q=fract(p)-.5-(vec2(hash(id),hash(id-17.))-.5)*.72;
    float d=length(q)*(1.+v.y)/density;
    float magnitude=pow((h-.66)/.34,6.);
    float size=power*(.00057+.00092*magnitude);
    float aa=max(.00018,.52*Clock.y);
    float light=exp(-d*d/(aa*aa+size*size))*min(1.,size/aa);
    light+=.23*exp(-d/(size*3.))*magnitude;
    if(magnitude>.73 && power>1.){
        float arm=min(abs(q.x),abs(q.y))*(1.+v.y)/density;
        light+=.29*exp(-arm/(aa+.00046)-d/.005);
    }
    vec3 tint=mix(vec3(.43,.68,1.),vec3(.99,.95,.87),hash(id+37.));
    return tint*light*(.24+magnitude)*(.95+.05*sin(t*.75+h*1400.));
}
vec3 beacon(vec3 v,vec3 axis,float size){
    vec3 n=normalize(axis);
    vec3 tangent=normalize(cross(n,vec3(0.,1.,0.)));
    float d=length(v-n)/size;
    float arm=min(abs(dot(v,tangent)),abs(dot(v,cross(n,tangent))))/size;
    return vec3(.46,.68,.98)*(.39*exp(-d*12.)+.18*exp(-d*29.))+
           vec3(.76,.87,1.)*(.52*exp(-arm*530.-d*57.)+1.15*exp(-d*d*42000.));
}
vec3 meteor(vec3 ray){
    if(Event.x!=0.)return vec3(0.);
    vec3 v=ray;v.xz=turn(Event.z)*v.xz;
    if(v.z<.34)return vec3(0.);
    vec2 p=turn(.38)*(v.xy/v.z-vec2(0.,.7));
    float dx=1.7*(Event.y-.5)-p.x;
    float tail=exp(-abs(p.y)*780.-abs(dx)*8.)*smoothstep(-.004,.0,dx);
    return mix(vec3(1.,.78,.35),vec3(.72,.39,.94),Event.y)*pulse(0)*(tail+exp(-length(vec2(dx,p.y))*180.));
}

// Curved flows in the photosphere and lifted loops along the apparent limb.
float prominence(vec2 p,float base,float span,float rise,float drift,float t){
    vec2 up=vec2(cos(base),sin(base));
    float u=dot(p,vec2(-up.y,up.x));
    float v=dot(p,up)-.974;
    if(abs(u)>span*2.4||v<-.07||v>rise*1.6)return 0.;
    u+=drift*v+.009*sin(24.*v+2.*t);
    float strand=length(vec2(u/span,v/rise));
    float offset=abs(strand-1.);
    float pulse=.64+.36*sin(atan(v,u)*5.+t*1.7);
    return (.41*exp(-offset*5.)+.66*exp(-offset*22.)+.21*exp(-abs(strand-.77)*17.))*pulse;
}
vec3 redGiant(vec3 sky,vec3 ray,float t){
    const float radius=.2418;
    vec3 axis=normalize(vec3(-.424,.36,1.));
    float forward=dot(axis,ray);
    if(forward<.74)return sky;
    vec3 side=normalize(cross(axis,vec3(0.,1.,0.)));
    vec2 p=vec2(dot(ray,side),dot(ray,cross(side,axis)))/radius;
    float r=length(p);
    if(r>2.76)return sky;
    float aa=clamp(Clock.y/radius,.001,.025);
    vec2 dir=p/max(.001,r);
    float h=max(0.,r-1.);
    float time=t*.12;
    float wake=smoothstep(2.95,4.6,Clock.x);
    float death=smoothstep(1.45,3.48,Exit.x);
    float flare=pulse(3)*(1.-death);
    float painted=smoothstep(2.15,3.74,Clock.x+.32*p.x);
    vec3 disc=sky;
    if(painted>0.){
        // A slow displacement follows the convective cells; the corona can drift independently.
        vec2 drift=vec2(noise(vec3(p*3.1,time*.51)),noise(vec3(p*3.3+17.,time*.54)))-.5;
        float limb=smoothstep(.76,1.06,r);
        vec2 uv=p+drift*(.043-.034*limb);
        uv=turn(.017*sin(time*.59+p.y*3.)+.12*h*sin(time+dir.y*6.))*uv;
        float burst=flare*exp(-6.*length(dir-vec2(-.67,.74)));
        uv/=1.+.18*burst*smoothstep(1.,1.61,r);
        uv*=1.+death*.29*smoothstep(.93,1.24,r);
        vec2 tile=clamp(uv*vec2(.140625,-.28125),vec2(-.248,-.497),vec2(.248,.497));
        vec3 paint=texture(Sampler4,vec2(.25,.5)+tile).rgb;
        vec3 scatter=texture(Sampler4,vec2(.75,.5)+tile).rgb;
        float fade=1.-smoothstep(1.48,1.72,r);
        float ignition=smoothstep(2.72,4.55,Clock.x-.38*p.x+.31*p.y);
        float d=length(uv);
        float surface=1.-smoothstep(.989,1.016,d);
        float emission=paint.g*paint.g;
        float radiance=(.89+.21*drift.x+.06*sin(p.y*5.+time))*(1.+.83*burst);
        vec3 fire=paint*(.84+.32*emission);
        fire+=vec3(.86,.45,.19)*emission*1.48;
        // Backlit gas picks up warm light along bright strands. Preserve the deep lanes.
        float charcoal=smoothstep(.04,.97,death*1.55+.35*r-.55*paint.g-.32);
        fire=mix(fire,vec3(.47,.026,.007)*paint.r,charcoal);
        ignition*=1.-smoothstep(.28,1.,death);
        float strand=smoothstep(.035,.53,dot(sky,vec3(.32,.47,.21)));
        float ambient=exp(-h*2.37)*(1.-smoothstep(2.14,2.74,r))*ignition;
        vec3 litSky=sky*mix(vec3(1.),vec3(1.19,.52,.49),ambient*.87)
                   +vec3(1.,.185,.061)*ambient*(.157+.56*strand);
        vec3 outer=mix(litSky,fire*radiance,ignition*fade*smoothstep(.015,.79,paint.r));
        vec3 ball=mix(vec3(.018,.008,.017)+paint*.045,fire*radiance,ignition);
        disc=mix(outer,ball,surface);
        float rim=exp(-abs(d-1.)*67.)*(.14+scatter.r)*(.78+.43*sin(11.*dir.x+6.*dir.y));
        disc+=fade*ignition*radiance*(vec3(1.,.42,.105)*(.59*scatter.r+.48*rim)
              +vec3(1.,.145,.041)*scatter.g*(.28+1.12*limb));
        // Partially lit foreground dust breaks the silhouette without a continuous band.
        vec2 veilUV=vec2(.75,.5)+p*vec2(.140625,-.28125)
                    +vec2(.026*sin(t*.044)+.012*sin(Motion.x*.06),.017*sin(t*.052)+.009*sin(Motion.y*.054));
        float dust=texture(Sampler4,clamp(veilUV,vec2(.502,.002),vec2(.998,.998))).b*fade;
        vec3 veil=mix(vec3(.023,.026,.059),vec3(.32,.083,.052),ambient*.57);
        disc=mix(disc,veil,dust*.72*ignition);
    }
    disc+=vec3(.52,.014,.004)*exp(-abs(r-1.)*71.)*death*(1.-smoothstep(3.56,4.1,Exit.x));
    if(painted>=1.)return disc;
    vec3 col=sky;
    if(r<1.+aa){
        float mu=sqrt(max(0.,1.-r*r));
        vec3 sphere=vec3(p,mu);
        sphere.xz=turn(.019*t)*sphere.xz;
        vec3 q=sphere*4.4+vec3(0.,time*.27,0.);
        float flow=mist(q);
        q+=vec3(flow,-flow,.6*flow)*1.55;
        float cells=mist(q*2.3+vec3(time*.4,0.,-time*.31));
        float detail=mist(q*8.4+cells*2.8+vec3(0.,time,0.));
        float filaments=1.-smoothstep(.01,.095,abs(cells+.32*detail-.69));
        float heat=smoothstep(.23,.76,.45*flow+.33*cells+.22*detail);
        float spots=1.-smoothstep(.25,.43,flow+.32*(detail-.52));
        vec3 face=mix(vec3(.33,.018,.012),vec3(1.22,.396,.083),heat);
        face+=vec3(.45,.26,.082)*filaments*smoothstep(.33,.66,detail);
        face*=mix(.55,1.,mu)*(1.-.61*spots);
        face+=vec3(.16,.019,.006)*pow(detail,2.);
        face*=.85+.15*heat;
        face+=vec3(.76,.29,.048)*flare*exp(-length(p-vec2(-.59,.68))*7.)*(.3+filaments);
        col=mix(mix(vec3(.012,.013,.03),face,wake),col,smoothstep(1.-aa,1.+aa,r));
    }
    if(r<.89)return mix(col,disc,painted);
    vec3 tail=vec3(dir*5.,time*.34-h*.86);
    float plume=mist(tail);
    vec2 wind=turn(h*(plume-.5)*2.6+.15*h*sin(time*.53+dir.y*8.))*dir;
    float filament=noise(vec3(wind*47.,time*.69-h*3.)+plume*4.);
    float flame=mist(vec3(dir*21.,time*.54-h*7.)+filament*.65);
    float outside=smoothstep(.89,1.015,r);
    float halo=exp(-h*3.8)*(.105+.29*plume)*outside;
    float sheet=mist(vec3(wind*11.,time*.38-h*2.1)+plume*2.);
    float rays=exp(-h*(10.-8.*plume))*smoothstep(.32,.73,sheet)*(.47+.53*filament)*outside;
    float fringe=exp(-abs(r-1.)/(.008+.097*pow(flame,2.)));
    float lip=exp(-abs(r-.996)/(.005+aa*.42));
    vec2 turbulent=p+.027*vec2(filament-.5,flame-.5);
    float arc=prominence(turbulent,2.52,.146,.253+.031*sin(time),.58,time)
             +prominence(turbulent,.49,.122,.163+.017*cos(time),-.42,time+2.)
             +prominence(turbulent,-.92,.086,.116,.27,time+3.)
             +prominence(turbulent,-2.29,.122,.086,-.6,time)
             +flare*prominence(turbulent,2.25,.188,.18+.40*Event.y,.23,time*2.);
    col*=1.-outside*exp(-h*4.)*.74;
    float strength=(.08+.92*wake)*(1.-smoothstep(2.,2.74,r));
    col+=vec3(1.,.219,.036)*strength*(halo+rays*.59+fringe*(.35+flame)+arc*1.18);
    col+=vec3(1.,.58,.195)*strength*(.46*lip+.23*arc+.38*fringe*filament);
    return mix(col,disc,painted);
}
vec3 stars(vec2 dir,float density,float t,float flare){
    vec2 p=dir*vec2(2.,1.)*density;
    vec2 cell=floor(p),q=fract(p)-.5;
    float h=hash(cell);
    q-=vec2(hash(cell+3.),hash(cell+71.))*.72-.36;
    float dist=length(q);
    float rad=.031+flare*.021;
    float aa=max(rad,Clock.y*density*.38);
    float body=exp(-dot(q,q)/(aa*aa))*(rad/aa);
    float glow=.16*exp(-dist*14.);
    float streak=exp(-min(abs(q.x),abs(q.y))*86.-dist*9.);
    float bright=(body+glow+flare*streak)*smoothstep(.79,.99,h)*(.39+.61*hash(cell+16.));
    return mix(vec3(.51,.73,1.),vec3(.97,.98,1.),hash(cell+27.))*bright*(1.04+.12*sin(t*1.1+90.*h));
}
float line(vec2 p,vec2 a,vec2 b){
    vec2 d=b-a;
    return length(p-a-d*clamp(dot(p-a,d)/dot(d,d),0.,1.));
}
// Angular inscriptions with a common spine, broken crossbars and branching strokes.
float rune(vec2 q,float h){
    if(h<.5)q.x=-q.x;
    float d=line(q,vec2(0.,-.84),vec2(0.,.86));
    d=min(d,line(q,vec2(-.45,.26),vec2(.45,.72)));
    d=min(d,line(q,vec2(0.,-.63),vec2(.46,-.1)));
    if(fract(h*4.)>.5)d=min(d,line(q,vec2(.46,-.1),vec2(-.46,.78)));
    else d=min(d,line(q,vec2(-.44,-.36),vec2(.02,.06)));
    if(fract(h*11.)>.54)d=min(d,line(q,vec2(-.45,-.25),vec2(-.45,.94)));
    return d;
}
vec3 ring(vec3 v,vec3 axis,float size,float id,float t){
    vec3 dir=normalize(axis);
    float f=dot(dir,v);
    if(f<.48)return vec3(0.);
    vec3 right=normalize(cross(vec3(0.,1.,0.),dir));
    vec2 p=vec2(dot(v,right),dot(v,cross(dir,right)))/(size*f);
    float r=length(p);
    if(abs(r-1.)>.2)return vec3(0.);
    float a=atan(p.y,p.x+.00001)+t*(id-.6)*.018;
    float count=round(31.+size*35.);
    float u=(a/tau+.5)*count;
    float h=hash(vec2(mod(floor(u),count),id));
    float restore=pulse(2);
    float gap=smoothstep(.02,.4,sin(a*3.+id*6.)+.45*sin(a*7.)+.34*h+1.84*restore);
    float rail=min(abs(r-.918),abs(r-1.082));
    rail=min(rail,abs(r-1.108)+.008*(1.-step(.67,h)));
    float letters=rune(vec2((fract(u)-.5)*2.5,(r-1.)*18.),h)*.048;
    float d=min(rail,letters+.05*step(h,.26)*(1.-restore));
    float fine=1.13*exp(-d*229.)+.34*exp(-d*65.)+.13*exp(-d*26.);
    fine*=1.-smoothstep(.145,.199,abs(r-1.));
    return mix(vec3(.55,.21,.98),vec3(.80,.50,1.),h)*fine*gap*(.45+.19*sin(a*6.-t*.17)+.19*restore);
}
vec3 astrolabe(vec3 v,float t){
    return ring(v,vec3(.42,1.,.94),.72,0.,t)+ring(v,vec3(-1.,.29,-.27),.38,1.,t)
          +ring(v,vec3(.72,.42,-1.),.58,2.,t);
}
vec3 mirrorShard(vec3 v,vec3 col,vec2 q,float key,float alpha){
    q.y+=.24*(key-.8);
    float d=max(max(q.x+.34*q.y-.45,-q.x+.24*q.y-.52),max(q.y-.84,-q.y-.56*q.x-.59));
    d=max(d,max(.84*q.x+.94*q.y-.68,-q.x-.76*q.y-.66));
    if(d>.24)return col;
    vec3 r=v;
    r.xz=turn(1.7*key+.14*q.x)*r.xz;
    vec3 data=atlas(galactic(r)+q*.041);
    vec3 glass=vec3(.049,.106,.22)+vec3(.39,.59,.82)*dot(data,vec3(.48,.73,.6));
    if(Event.w>.5 && Clock.x<7.45){
        vec2 uv=vec2(.25+.5*key,.52)+vec2(-q.x,q.y)*.32;
        glass=mix(glass,texture(Sampler2,uv).rgb,.8*(1.-smoothstep(2.5,7.4,Clock.x)));
    }
    glass+=vec3(.13,.22,.36)*(.46*step(q.x+.28*q.y,.015)+exp(-abs(d+.056)*31.));
    col=mix(col,glass,alpha*.72*(1.-smoothstep(-.024,.005,d)));
    return col+vec3(.64,.64,.82)*exp(-abs(d)*39.)*alpha;
}
vec3 fragments(vec3 v,vec3 col,float t){
    // Project bounded layers on vertical planes, preserving true camera parallax.
    bool side=abs(v.x)>abs(v.z);
    vec3 ray=side?v.zyx:v,eye=side?Motion.zyx:Motion.xyz;
    if(abs(ray.z)<.001)return col;
    float edge=1.-smoothstep(.84,1.,abs(ray.x/ray.z));
    for(int j=0;j<2;j++){
        float plane=j==0?17.:8.;
        float h=sign(ray.z)*plane;
        float z=floor((eye.z+sign(h)*1.1)/plane);
        float dep=(z*plane+max(h,0.)-eye.z)/ray.z;
        vec2 p=(eye.xy+ray.xy*dep)/vec2(4.2,3.8);
        vec2 cell=floor(p);
        float key=hash(cell+z+float(j)*34.);
        vec2 q=fract(p)-.5+.4*vec2(key-.5,hash(cell+z+17.)-.5);
        q.y+=.06*sin(8.*key+t*.22);
        q=turn(key*12.+.16*t*(key-.5))*q;
        float alpha=edge*smoothstep(1.6,4.,dep)*(1.-smoothstep(plane*.8,plane*1.34,dep));
        if(ray.y<-.08){
            q*=mix(7.,29.,key);
            float d=rune(q,key);
            float light=exp(-d*10.)+.31*exp(-d*2.);
            col+=alpha*smoothstep(.08,.19,-ray.y)*vec3(.82,.025,.073)*light*(.47+.48*key);
        }else if(key>.66&&ray.y>0.){
            q*=mix(15.,5.,key);
            q.x*=1.45+.66*cos(.27*t+key*36.);
            col=mirrorShard(v,col,q,key,alpha*smoothstep(.0,.2,ray.y)*mix(.35,1.,smoothstep(.17,.32,length(v-normalize(vec3(-.424,.36,1.))))));
        }
    }
    if(Event.x==4. && v.y>0.){
        vec3 a=v;a.xz=turn(Event.z)*a.xz;
        if(a.z>.5){
            vec2 q=turn(.45+.42*Event.y)*(a.xy/a.z-vec2(1.6*Event.y-.8,.42))*3.3;
            col=mirrorShard(v,col,q,.72,pulse(4)*smoothstep(.5,.8,a.z));
        }
    }
    return col;
}
// Only the immutable pre-impact capture may appear through these facets.
vec3 peel(vec3 sky,float t){
    vec2 uv=.5+.5*screen;
    vec2 center=uv-.5;
    vec2 p=turn(.28)*(center*vec2(Lens.z,1.)*5.4);
    p.x+=.43*p.y;
    p*=vec2(1.2,.83);
    float radius=length(p);
    float ahead=t-.077*radius;
    float crack=smoothstep(.42,1.33,ahead);
    float lo=9.,hi=9.,seed=0.;
    vec2 local=vec2(0.);
    for(int x=-1;x<=1;x++)for(int y=-1;y<=1;y++){
        vec2 cell=floor(p)+vec2(x,y);
        vec2 q=p-cell-.1-.8*vec2(hash(cell+13.),hash(cell+39.));
        float d=dot(q,q);
        if(d<lo){
            hi=lo;lo=d;seed=hash(cell+59.);local=q;
        }else hi=min(hi,d);
    }
    float split=smoothstep(.74,2.06,ahead-seed*.29);
    float drift=smoothstep(1.05,2.61,ahead-seed*.39);
    float seam=hi-lo;
    float border=crack*.009+split*.086+drift*(1.32+.43*seed);
    vec2 moved=turn((seed-.5)*drift*2.1)*local-local;
    vec2 delta=(moved*.13+center*(.04*split+.48*drift)+vec2(seed-.5,.6-seed)*.13*drift)*mix(.33,1.,Clock.z);
    vec2 at=clamp(uv+delta,.002,.998);
    vec3 world=texture(Sampler2,at).rgb;
    float chill=smoothstep(0.,.9,t);
    vec3 echo=texture(Sampler2,clamp(at-center*(.02+.07*split),.002,.998)).rgb;
    world=mix(world,echo,vec3(.36,.18,.05)*chill);
    world=mix(world,dot(world,vec3(.23,.7,.07))*vec3(.52,.61,.86),chill*.92);
    float fade=1.-smoothstep(2.16,3.18,t);
    float rim=exp(-abs(seam-border)*92.)*crack*fade;
    float cover=mix(1.,smoothstep(border-.006,border+.006,seam),smoothstep(0.,.26,crack))*fade;
    return mix(sky,world,cover)+mix(vec3(.58,.34,.86),vec3(.98,.69,.29),split)*rim*.74;
}
// The old sky shows through thin pigment. Drift follows the canvas, never the camera.
vec3 dream(vec3 v,vec3 deep,float t,out float wet){
    float lon=atan(-v.x,v.z+.000001);
    float alt=asin(clamp(v.y,-1.,1.));
    vec2 p=vec2(lon,alt);
    float slow=t*.095;
    vec2 q=p-vec2(-.34,.435);
    float r=length(q);
    float twist=exp(-r*r*14.)*(.065*sin(slow)+.12*pulse(1));
    p+=(turn(twist)*q-q);
    p+=.006*vec2(sin(6.*lon+3.*alt+slow),cos(4.*lon-7.*alt-slow));
    // Bend the illuminated stream slightly around the limb without moving the stars.
    vec2 offset=p-vec2(.401,.32);
    float pull=1.-smoothstep(.18,.59,length(offset));
    p+=pull*pull*smoothstep(2.71,4.7,Clock.x)*(.225*vec2(-offset.y,offset.x)-.095*offset);
    vec2 uv=vec2(.5+p.x/tau,1.-(p.y+.15)*(4096./1152.)/tau);
    vec3 oil=texture(Sampler3,uv).rgb;
    oil=mix(oil,vec3(.042,.054,.109),smoothstep(1.27,1.565,alt));
    float lit=dot(oil,vec3(.32,.54,.14));
    if(Clock.z>.5&&alt<1.36){
        // Cool underpaint in the furrows and warm glints on raised edges.
        vec2 shift=vec2(.84/4096.,1.18/1152.);
        vec3 relief=texture(Sampler3,uv+shift).rgb-texture(Sampler3,uv-shift).rgb;
        float edge=dot(relief,vec3(.31,.51,.18));
        oil+=vec3(1.,.91,.72)*edge*.36;
        oil=max(vec3(.0),oil);
    }
    float turnOn=Clock.x-2.18-.88*sin(lon)-.47*alt-.33*noise(v*8.);
    wet=smoothstep(-.27,1.14,turnOn+.32*lit);
    float tide=.5+.5*sin(6.*lon-4.*alt+t*.136);
    float amber=smoothstep(.14,.48,oil.r-oil.b)*smoothstep(.24,.64,lit);
    oil+=vec3(.42,.34,.12)*amber;
    oil*=(.94+.14*tide+.21*pulse(1))*(.56+.62*smoothstep(.075,.58,lit));
    float reflected=exp(-2.9*length(v-normalize(vec3(-.424,.36,1.))));
    oil+=(1.-smoothstep(1.4,3.45,Exit.x))*vec3(.64,.24,.07)*reflected*smoothstep(.22,.64,lit)*smoothstep(2.8,4.42,Clock.x);
    vec3 under=deep*vec3(.435,.37,.29);
    vec3 color=mix(deep,oil+under*(1.-smoothstep(.055,.37,lit)),wet);
    // A loose stroke detaches, curls once round the main eddy and thins to gold.
    float a=atan(q.y,q.x+.000001);
    float u=clamp((Clock.x-1.1)/2.9,0.,1.);
    float pen=0.;
    // During the handover the loop echoes the broken ground seal, leaving a dark sector.
    float farewell=1.-Clock.w;
    float broken=smoothstep(.02,.31,abs(sin(a*3.+.25)))*smoothstep(-.62,-.34,cos(a+.7));
    color+=vec3(.82,.36,.68)*broken*exp(-abs(r-.386)*163.)*farewell*wet;
    for(int i=0;i<2;i++){
        float phase=(a+3.141593+tau*float(i))/(tau*2.);
        float radius=.024+.397*phase;
        float d=abs(r-radius+.003*sin(a*8.));
        pen+=exp(-d*119.)*smoothstep(.0,.045,u-phase)*(1.-smoothstep(.10,.49,u-phase));
    }
    color+=vec3(.93,.65,.24)*pen*(1.-smoothstep(.85,1.,u))*(.44+.54*lit);
    // Thin star haloes bleed into the ground beyond the edges of the paint.
    vec2 haloDelta=vec2(.758*(lon+.71),alt-.72);
    vec2 farDelta=vec2(.854*(lon-1.92),alt-.55);
    float starGlow=exp(-length(haloDelta)*19.)+.85*exp(-length(farDelta)*26.);
    color+=vec3(.56,.345,.108)*starGlow*wet;
    return color;
}
// Small, disconnected pigment flecks at two depths, carried by the virtual eye.
vec3 flecks(vec3 v,float t){
    if(v.y<.02||v.y>.85)return vec3(0.);
    vec3 c=vec3(0.);
    for(int i=0;i<2;i++){
        float layer=float(i);
        vec2 p=v.xz/(1.+v.y)*(16.+layer*12.);
        p+=vec2(.013*t,.06*sin(.29*t))+.38*sin(Motion.xz*.06+layer);
        vec2 id=floor(p);
        float seed=hash(id+19.);
        if(seed<.74)continue;
        vec2 q=turn(6.*hash(id+4.)+.15*sin(t*.2+seed*24.))*(fract(p)-.5);
        q.x*=.43;
        float d=length(q);
        c+=mix(vec3(.58,.36,.89),vec3(.98,.63,.29),hash(id))*
           (exp(-93.*d)+.14*exp(-21.*d))*(seed-.74)*3.;
    }
    return c*smoothstep(.02,.18,v.y)*(1.-smoothstep(.51,.85,v.y));
}
// Resolve contours before the live colour. Only sample a fresh world after the queue barrier.
vec4 reality(vec3 residue,float grain){
    float u=clamp((Exit.x-5.)*.5,0.,1.);
    float tail=1.-smoothstep(7.,9.5,Exit.x);
    float border=smoothstep(.4,1.22,length(screen));
    vec3 tint=vec3(.13,.025,.19)*grain+residue;
    float stain=tail*border*(.045+.19*grain);
    if(Exit.x>=7.)return vec4(tint,stain);
    float opacity=mix(1.,stain,smoothstep(.63,1.,u));
    vec3 ink=vec3(.006,.001,.009)+vec3(.27,.003,.009)*residue;
    if(Exit.y>.5){
        vec2 uv=screen*.5+.5;
        vec2 px=1./vec2(textureSize(Sampler2,0));
        vec3 c=texture(Sampler2,uv).rgb;
        vec3 x=texture(Sampler2,uv+vec2(px.x*2.,0.)).rgb;
        vec3 y=texture(Sampler2,uv+vec2(0.,px.y*2.)).rgb;
        float edge=min(1.,length(c-x)+length(c-y));
        float l=dot(c,vec3(.25,.65,.1));
        vec3 line=vec3(.67,.69,.88)*edge+c*smoothstep(.72,1.,l)*.3;
        float phase=u+.21*(grain-.5)-.065*screen.y;
        ink+=line*smoothstep(.0,.28,u)*(1.-smoothstep(.35,.77,u));
        ink=mix(ink,mix(vec3(l),c,smoothstep(.4,.87,phase)),smoothstep(.12,.83,phase));
        ink=mix(ink,tint,smoothstep(.76,1.,u));
    }else opacity=mix(1.,stain,smoothstep(.08,1.,u));
    return vec4(ink,opacity);
}
void main(){
    vec2 st=screen*vec2(Lens.z,1.)*Lens.w;
    vec3 ray=normalize(vec3(-st.x,st.y,1.));
    ray.yz=turn(Lens.y)*ray.yz;
    ray.xz=turn(Lens.x)*ray.xz;
    float t=Clock.x*mix(.42,1.,Clock.z);
    t-=max(0.,Exit.x-1.)*mix(.42,1.,Clock.z)*.86;
    float horizon=ray.y+.125;
    vec2 sky=vec2(.5,1.)+.35*ray.xz*vec2(.5,1.)*inversesqrt(1.+abs(ray.y));
    vec3 col=vec3(.0009,.0002,.002);
    if(horizon>0.){
        float opacity;
        col=galaxy(ray,t,opacity);
        float wet;
        col=dream(ray,col,t,wet);
        col+=cluster(ray,129.,.66,t)*(1.-.60*wet)+cluster(ray,33.,1.35,t)*mix(1.,.72,wet);
        if(Clock.z>.5)col+=cluster(ray,254.,.38,t)*(.63-.42*wet);
        col+=(beacon(ray,vec3(.24,.6,1.),1.25)+beacon(ray,vec3(.48,.47,1.),.71)+beacon(ray,vec3(.22,.53,-1.),1.05))*(1.-.85*wet);
        col+=meteor(ray);
        col+=astrolabe(ray,t)*(1.-.78*opacity)*(.81+.19*wet);
        if(Exit.x>0.){
            float dusk=smoothstep(.2,3.67,Exit.x);
            col=mix(col,vec3(dot(col,vec3(.28,.58,.14)))*vec3(.41,.34,.52),dusk);
            col*=1.-.76*dusk;
        }
        col=redGiant(col,ray,t);
        col+=wet*flecks(ray,t);
        col*=smoothstep(.0,.26,horizon);
    }
    col+=vec3(.21,.006,.046)*exp(-abs(horizon)*28.)*(.26+noise(ray*17.));
    if(horizon<.0){
        col+=vec3(1.,.015,.05)*stars(sky,86.,t,.3).r*smoothstep(.0,.3,-horizon)*.62;
    }
    col=fragments(ray,col,t);
    // Compress bright stars and reflections without clipping the blue channel to white.
    float peak=max(col.r,max(col.g,col.b));
    vec3 base=clamp(col*(.94/(1.+.89*max(0.,peak-.32))),0.,.82);
    // Roll each channel off separately so additive gold still reads as light on red.
    vec3 shoulder=max(col-.32,vec3(.0));
    vec3 film=.96*min(col,vec3(.32))+.63*(1.-exp(-1.49*shoulder));
    col=mix(base,film,smoothstep(.0,.18,horizon)*smoothstep(2.15,3.75,Clock.x));
    if(Event.w>.5&&Clock.x<3.2)col=peel(col,Clock.x);
    if(Exit.x>0.){
        float pigment=noise(ray*9.+noise(ray*23.)*.81);
        float tide=smoothstep(3.36,5.,Exit.x);
        float boundary=ray.y+1.36-2.72*tide+.43*(pigment-.5);
        vec3 ember=vec3(.15,.003,.012)*exp(-abs(boundary)*21.)*pigment;
        col=col*smoothstep(-.16,.15,boundary)+ember;
        if(Exit.x>3.38){
            vec3 rising=ray;
            rising.y-=(Exit.x-3.38)*.56;
            col+=vec3(.75,.008,.025)*stars(rising.xz+vec2(rising.y*.32,rising.y),32.,t,.1).r
                *smoothstep(3.38,4.1,Exit.x)*(1.-smoothstep(4.45,5.,Exit.x));
        }
        if(Exit.x>=5.){
            vec3 trace=fragments(ray,vec3(0.),t)+astrolabe(ray,t)*.62;
            fragColor=reality(trace,pigment);
            return;
        }
    }
    fragColor=vec4(col,1.);
}
