#version 330 core

in vec3 vPos;
in vec4 vCol;

out vec4 FragColor;

uniform float uTime;
uniform vec3 uC1;
uniform vec3 uC2;
uniform float uInt;
uniform float uFill;
uniform vec3 uMin;
uniform vec3 uMax;
uniform float uScale;

vec3 mod289(vec3 x){return x-floor(x*(1.0/289.0))*289.0;}
vec4 mod289(vec4 x){return x-floor(x*(1.0/289.0))*289.0;}
vec4 perm(vec4 x){return mod289(((x*34.0)+1.0)*x);}
vec4 tis(vec4 r){return 1.79284291400159-0.85373472095314*r;}
float snoise(vec3 v){
  const vec2 C=vec2(1.0/6.0,1.0/3.0);
  const vec4 D=vec4(0,0.5,1,2);
  vec3 i=floor(v+dot(v,C.yyy));
  vec3 x0=v-i+dot(i,C.xxx);
  vec3 g=step(x0.yzx,x0.xyz);
  vec3 l=1.0-g;
  vec3 i1=min(g,l.zxy);
  vec3 i2=max(g,l.zxy);
  vec3 x1=x0-i1+C.xxx;
  vec3 x2=x0-i2+C.yyy;
  vec3 x3=x0-D.yyy;
  i=mod289(i);
  vec4 p=perm(perm(perm(i.z+vec4(0,i1.z,i2.z,1))+i.y+vec4(0,i1.y,i2.y,1))+i.x+vec4(0,i1.x,i2.x,1));
  float n_=0.142857142857;
  vec3 ns=n_*D.wyz-D.xzx;
  vec4 j=p-49.0*floor(p*ns.z*ns.z);
  vec4 x_=floor(j*ns.z);
  vec4 y_=floor(j-7.0*x_);
  vec4 x=x_*ns.x+ns.yyyy;
  vec4 y=y_*ns.x+ns.yyyy;
  vec4 h=1.0-abs(x)-abs(y);
  vec4 b0=vec4(x.xy,y.xy);
  vec4 b1=vec4(x.zw,y.zw);
  vec4 s0=floor(b0)*2.0+1.0;
  vec4 s1=floor(b1)*2.0+1.0;
  vec4 sh=-step(h,vec4(0));
  vec4 a0=b0.xzyw+s0.xzyw*sh.xxyy;
  vec4 a1=b1.xzyw+s1.xzyw*sh.zzww;
  vec3 p0=vec3(a0.xy,h.x);
  vec3 p1=vec3(a0.zw,h.y);
  vec3 p2=vec3(a1.xy,h.z);
  vec3 p3=vec3(a1.zw,h.w);
  vec4 nm=tis(vec4(dot(p0,p0),dot(p1,p1),dot(p2,p2),dot(p3,p3)));
  p0*=nm.x;p1*=nm.y;p2*=nm.z;p3*=nm.w;
  vec4 m=max(0.6-vec4(dot(x0,x0),dot(x1,x1),dot(x2,x2),dot(x3,x3)),0.0);
  m=m*m;
  return 42.0*dot(m*m,vec4(dot(p0,x0),dot(p1,x1),dot(p2,x2),dot(p3,x3)));
}

void main(){
  vec3 c1 = max(uC1, vec3(0.004));
  vec3 c2 = max(uC2, vec3(0.004));
  vec3 sz=uMax-uMin;
  vec3 lp=(vPos-uMin)/sz;
  float t1=uTime*0.15;
  vec3 warp=vec3(snoise(lp*2.0*uScale+vec3(t1*0.6,0,0))*0.3,snoise(lp*2.0*uScale+vec3(0,t1*0.5,0))*0.3,snoise(lp*2.0*uScale+vec3(0,0,t1*0.4))*0.3);
  vec3 wp=lp+warp;
  float cell1=1.0-abs(snoise(wp*3.5*uScale+vec3(t1*0.3,-t1*0.2,t1*0.15)));
  float cell2=1.0-abs(snoise(wp*2.5*uScale+vec3(-t1*0.25,t1*0.35,-t1*0.1)));
  cell1=cell1*cell1; cell2=cell2*cell2;
  float cells=cell1*0.6+cell2*0.4;
  float t=cells*cells*(3.0-2.0*cells);
  float body=0.48+cells*0.34;
  vec3 col=mix(c1*0.52,c2,t)*(0.76+body*0.24);
  float edge=smoothstep(0.26,0.5,cells)*smoothstep(0.76,0.5,cells);
  col+=edge*0.52*mix(c1,c2,0.5);
  col+=smoothstep(0.76,1.0,cells)*0.24*mix(c2,vec3(1.0),0.55);
  float alpha=(0.24+body*0.26+cells*0.28)*uInt*uFill;
  FragColor=vec4(col,clamp(alpha,0.0,0.85))*vCol;
}