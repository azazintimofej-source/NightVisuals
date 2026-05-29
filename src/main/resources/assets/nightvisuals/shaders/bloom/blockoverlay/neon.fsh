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

float hash(float n){return fract(sin(n)*43758.5453123);}

void main(){
  vec3 c1 = max(uC1, vec3(0.004));
  vec3 c2 = max(uC2, vec3(0.004));
  vec3 sz=uMax-uMin;
  vec3 lp=(vPos-uMin)/sz;
  vec3 ed=min(lp,1.0-lp);
  float me=min(ed.x,min(ed.y,ed.z));
  float edgeGlow=smoothstep(0.25,0.0,me);
  float innerGlow=smoothstep(0.5,0.0,me)*0.3;
  float ep=lp.x+lp.y+lp.z;
  float w1=sin(ep*12.566-uTime*3.0)*0.5+0.5;
  float w2=sin(ep*18.85+uTime*2.0)*0.5+0.5;
  float flicker=0.92+0.08*sin(uTime*15.0+hash(floor(uTime*4.0))*6.28);
  float t=w1*0.7+w2*0.3;
  t=t*t*(3.0-2.0*t);
  float body=0.44+innerGlow*0.42;
  vec3 col=mix(c1,c2,t)*flicker*(0.74+body*0.26);
  float alpha=(0.22+body*0.24+edgeGlow*0.24)*uInt*uFill;
  col+=edgeGlow*edgeGlow*0.4;
  FragColor=vec4(col,clamp(alpha,0.0,0.85))*vCol;
}