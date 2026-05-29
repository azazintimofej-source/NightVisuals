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
float fbm(vec3 p){
  float v=0.0,a=0.5;
  for(int i=0;i<5;i++){v+=a*snoise(p);p*=2.03;a*=0.49;}
  return v;
}

float spiralArms(vec2 p, float time) {
  float angle = atan(p.y, p.x);
  float radius = length(p);
  if (radius < 0.01) return 0.0;

  float minDist = 1.0;
  for (int arm = 0; arm < 3; arm++) {
    float armOffset = float(arm) * 2.094395;
    float expectedAngle = radius * 10.0 - time * 0.6 + armOffset;
    float diff = angle - expectedAngle;
    diff = mod(diff + 3.14159, 6.28318) - 3.14159;
    float d = abs(diff) * radius;
    minDist = min(minDist, d);
  }
  return minDist;
}

void main(){
  vec3 c1 = max(uC1, vec3(0.004));
  vec3 c2 = max(uC2, vec3(0.004));
  vec3 sz = uMax - uMin;
  vec3 center = (uMin + uMax) * 0.5;
  vec3 lp = (vPos - center) / sz;

  float radius = length(lp.xz);

  float nebula = smoothstep(-0.2, 0.6, fbm((lp + vec3(0.5)) * 4.0 + vec3(uTime * 0.1, 0, uTime * 0.15)));
  float stars = smoothstep(0.75, 0.85, snoise((lp + vec3(0.5)) * 30.0 + uTime * 0.05)) * 0.8;
  float core = exp(-radius * radius * 8.0) * 0.6;

  float angle = atan(lp.z, lp.x);
  float sp1 = sin(angle * 3.0 - radius * 12.0 + uTime * 0.8) * 0.5 + 0.5;
  float sp2 = sin(angle * 3.0 - radius * 12.0 + uTime * 0.8 + 2.094) * 0.5 + 0.5;
  float sp3 = sin(angle * 3.0 - radius * 12.0 + uTime * 0.8 + 4.189) * 0.5 + 0.5;
  float fillSpirals = smoothstep(0.4, 0.9, max(sp1, max(sp2, sp3)));

  float t = fillSpirals * 0.4 + nebula * 0.4 + core * 0.2;
  t = t * t * (3.0 - 2.0 * t);

  float body = 0.40 + nebula * 0.22 + core * 0.20;

  vec3 col = mix(c1 * 0.3, c2, t) * (0.78 + body * 0.22);
  col += stars * mix(c1, c2, 0.5);
  col += core * mix(c1, vec3(1), 0.5);

  vec3 alp = abs(lp);
  bool isTop = (lp.y > 0.4 && alp.y >= alp.x - 0.01 && alp.y >= alp.z - 0.01);

  if (isTop) {
    float dist = spiralArms(lp.xz * 2.0, uTime);

    float lineWidth = 0.035;
    float glowWidth = 0.12;

    float line = smoothstep(lineWidth, 0.0, dist);
    float glow = smoothstep(glowWidth, lineWidth, dist);

    float edgeFade = 1.0 - smoothstep(0.3, 0.95, length(lp.xz) * 2.0);
    edgeFade *= edgeFade;

    vec3 armColor = mix(c1, c2, length(lp.xz) * 2.0);
    col += vec3(1.0) * line * edgeFade * 0.9;
    col += armColor * glow * edgeFade * 0.5;

    float coreGlow = exp(-dot(lp.xz, lp.xz) * 80.0);
    col += vec3(1.0) * coreGlow * 0.7;
    col += mix(c1, vec3(1.0), 0.5) * coreGlow * 0.4;
  }

  float alpha = (0.20 + body * 0.22 + t * 0.18 + stars * 0.12) * uInt * uFill;

  if (isTop) {
    float dist = spiralArms(lp.xz * 2.0, uTime);
    float armAlpha = smoothstep(0.12, 0.0, dist) * (1.0 - smoothstep(0.3, 0.95, length(lp.xz) * 2.0));
    alpha += armAlpha * 0.4 * uInt * uFill;
  }

  FragColor = vec4(col, clamp(alpha, 0.0, 0.9)) * vCol;
}