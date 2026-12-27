import * as T from 'three'
import { mesh } from './Stage'

// Distant layer. Analytic intersections keep the ring occluded on the far side
// of the planet, with a matching shadow cast by the globe on the debris.
const vertexShader=`
varying vec2 screen;
void main(){
  screen=uv;
  gl_Position=vec4(position.xy, .99995, 1.);
}`
const noise=`
float hash(vec2 p){
  vec3 a=fract(vec3(p.xyx)*vec3(.1031,.1071,.0973));
  a+=dot(a,a.yzx+33.33);
  return fract((a.x+a.y)*a.z);
}
float cloud(vec2 p){
  vec2 i=floor(p),f=fract(p);
  f=f*f*(3.-2.*f);
  return mix(mix(hash(i),hash(i+vec2(1,0)),f.x),mix(hash(i+vec2(0,1)),hash(i+1.),f.x),f.y);
}
`
const gasGiant=`
varying vec2 screen;
uniform float aspect, clock, turn, jump;
${noise}
void main(){
  vec2 size=vec2(aspect,1.);
  float radius=min(.17,.118*aspect);
  vec2 p=(screen-vec2(.707+.014*sin(turn),.764)-vec2(.08,.055)*jump)*size/radius;
  p=mat2(.9759,-.2183,.2183,.9759)*p;
  if(abs(p.x)>2.3 || abs(p.y)>1.65) discard;
  float d=length(p);
  vec3 sun=normalize(vec3(.84,.53,.19));
  vec3 rgb=vec3(.31,.51,.85);
  float alpha=.26*exp(-9.*abs(d-1.));
  float depth=sqrt(max(0.,1.-d*d));
  if(d<1.){
    vec3 n=vec3(p,depth);
    float nd=dot(n,sun);
    vec2 uv=vec2(p.x+clock*.009,p.y*5.);
    float vortex=cloud(uv*3.)*.068+cloud(uv*10.)*.021+cloud(uv*29.)*.008;
    float lat=uv.y+vortex;
    float band=.58*cloud(vec2(lat*4.,0.))+.28*cloud(vec2(lat*17.,1.))+.14*cloud(vec2(lat*56.,2.));
    vec3 gas=mix(vec3(.45,.19,.115),vec3(1.18,.97,.71),band);
    rgb=gas*(.06+1.14*pow(max(nd+.095,0.),.98))+vec3(.005,.031,.069);
    rgb+=pow(1.-depth,3.)*vec3(.42,.55,.92)*(.45+max(nd,0.));
    rgb+=vec3(.99,.72,.42)*exp(-74.*abs(d-1.))*max(nd,0.);
    alpha=1.;
  }
  vec3 ring=vec3(p,p.y/-.183);
  float r=length(ring);
  if(r>1.18 && r<2.19 && (d>1. || ring.z>depth)){
    float lane=.41+.075*sin(69.*r)+.19*cloud(vec2(83.*r,0.));
    lane*=smoothstep(1.18,1.52,r)*(1.-smoothstep(1.96,2.14,r));
    lane*=1.-.97*smoothstep(.018,.023,.05-abs(r-1.87));
    float shadow=dot(ring,sun)<0.?smoothstep(.92,1.0,length(cross(ring,sun))):1.;
    vec3 dust=mix(vec3(.16,.23,.32),vec3(1.,.83,.65),shadow);
    rgb=mix(rgb*alpha,dust,lane);
    alpha+=lane*(1.-alpha);
    rgb/=max(alpha,.001);
  }
  gl_FragColor=vec4(rgb,alpha*(1.-jump));
}`

// Stars are segmented by polar angle so lines lengthen toward the outside of the field.
const tunnel=`
varying vec2 screen;
uniform float aspect, clock, jump, burst;
${noise}
void main(){
  vec2 p=(screen-vec2(.68,.625))*vec2(aspect,1.);
  float r=length(p);
  float a=atan(p.y,p.x);
  float angle=a/6.283185+.5;
  float rays=0.;
  for(int i=0;i<3;i++){
    float k=float(i);
    float index=angle*(240.+84.*k);
    float seed=hash(vec2(floor(index),k));
    float travel=fract(seed*29.+clock*(.63+seed*.76));
    float radius=travel*travel*1.5;
    float line=abs(fract(index)-.5);
    float intensity=exp(-18.*line)*smoothstep(.04,.35,r);
    rays+=intensity*exp(-abs(radius-r)*8.)*seed;
  }
  float turbulence=cloud(vec2(35.*angle,r*2.-clock*1.2));
  float veil=pow(max(0.,turbulence),3.)*.42;
  float arc=exp(-abs(r-.29-.04*turbulence)*23.);
  vec3 warp=vec3(.06,.33,.75)*(veil+arc*.39+exp(-4.*r));
  warp+=mix(vec3(.23,.75,1.),vec3(.65,.4,1.),.5+.5*sin(a*7.))*rays*2.25;
  warp+=vec3(.72,.91,1.)*burst*(.48+exp(-12.*abs(r-.78*(1.-burst))));
  gl_FragColor=vec4(warp,jump);
}`

export function orbitalSky(scene,camera){
  const uniforms={aspect:{value:1},clock:{value:0},turn:{value:0},jump:{value:0},burst:{value:0}}
  function layer(fragmentShader,order,blending){
    const mat=new T.ShaderMaterial({uniforms,vertexShader,fragmentShader,transparent:true,depthWrite:false,blending})
    const quad=mesh(scene,new T.PlaneGeometry(2,2),mat)
    quad.frustumCulled=false
    quad.renderOrder=order
    return quad
  }
  const planet=layer(gasGiant,-5,T.NormalBlending)
  const wake=layer(tunnel,-4,T.AdditiveBlending)
  return (t,yaw,jump,burst)=>{
    uniforms.clock.value=t
    uniforms.aspect.value=camera.aspect
    uniforms.turn.value=yaw
    uniforms.jump.value=jump
    uniforms.burst.value=burst
    planet.visible=jump<.999
    wake.visible=jump>.001
  }
}
