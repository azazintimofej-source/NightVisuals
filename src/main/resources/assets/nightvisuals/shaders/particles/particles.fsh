#version 330 core

uniform int   shapeType;
uniform float glowIntensity;
uniform float sphereLighting;

in  vec2 fragUV;
in  vec4 fragColor;

layout(location = 0) out vec4 outColor;

float sdSegment(vec2 p, vec2 a, vec2 b) {
    vec2 pa = p - a, ba = b - a;
    return length(pa - ba * clamp(dot(pa, ba) / max(dot(ba, ba), 1e-5), 0.0, 1.0));
}

float sdBox(vec2 p, vec2 b) {
    vec2 d = abs(p) - b;
    return length(max(d, 0.0)) + min(max(d.x, d.y), 0.0);
}

float sdCircle(vec2 p, float r) { return length(p) - r; }

float sdPolyline(vec2 p, vec2 pts[16], int count, float r) {
    float d = 1e9;
    for (int i = 0; i < count - 1; i++)
        d = min(d, sdSegment(p, pts[i], pts[i+1]) - r);
    return d;
}

float sdFilledCircle(vec2 p) { return sdCircle(p, 0.72); }

float sdFilledSquare(vec2 p) { return sdBox(p, vec2(0.66)) - 0.08; }

float sdHeart(vec2 p) {
    p.y = -p.y + 0.18;
    p.x = abs(p.x);
    if (p.y + p.x > 1.0)
        return sqrt(dot(p - vec2(0.25, 0.75), p - vec2(0.25, 0.75))) - sqrt(2.0) / 4.0;
    return sqrt(min(
        dot(p - vec2(0.0, 1.0), p - vec2(0.0, 1.0)),
        dot(p - 0.5 * max(p.x + p.y, 0.0), p - 0.5 * max(p.x + p.y, 0.0))
    )) * sign(p.x - p.y);
}

float sdStar5(vec2 p) {
    float d = 1e9;
    for (int i = 0; i < 5; i++) {
        float angle = float(i) * 6.2831853 / 5.0 - 1.5708;
        vec2 tip = vec2(cos(angle), sin(angle)) * 0.80;
        vec2 dir = normalize(tip);
        float proj = clamp(dot(p, dir), 0.0, 0.80);
        float t = proj / 0.80;
        float width = mix(0.30, 0.05, t);
        vec2 closest = dir * proj;
        d = min(d, length(p - closest) - width);
    }
    return d;
}

float sdDollar(vec2 p) {
    vec2 c[16];
    c[0]=vec2(-0.42, 0.92); c[1]=vec2(-0.12, 1.05);
    c[2]=vec2( 0.26, 0.88); c[3]=vec2( 0.44, 0.48);
    c[4]=vec2( 0.18, 0.12); c[5]=vec2(-0.22,-0.06);
    c[6]=vec2(-0.44,-0.36); c[7]=vec2(-0.20,-0.82);
    c[8]=vec2( 0.18,-1.02); c[9]=vec2( 0.48,-0.86);
    float d = sdPolyline(p, c, 10, 0.095);
    d = min(d, abs(sdBox(p - vec2(0.0,-0.50), vec2(0.04, 0.66))) - 0.04);
    d = min(d, abs(sdBox(p - vec2(0.0, 0.50), vec2(0.04, 0.66))) - 0.04);
    return d;
}

float sdLightning(vec2 p) {
    float d = sdSegment(p, vec2( 0.22, 1.10), vec2(-0.16, 0.28)) - 0.11;
    d = min(d, sdSegment(p, vec2(-0.16, 0.28), vec2( 0.12, 0.28)) - 0.11);
    d = min(d, sdSegment(p, vec2( 0.12, 0.28), vec2(-0.10,-0.22)) - 0.10);
    d = min(d, sdSegment(p, vec2(-0.10,-0.22), vec2( 0.30,-0.22)) - 0.10);
    d = min(d, sdSegment(p, vec2( 0.30,-0.22), vec2(-0.22,-1.10)) - 0.11);
    return d;
}

float sdCube(vec2 p) {
    const float w = 0.62;
    const float h = 0.32;
    const float s = 0.52;

    vec2 vT = vec2( 0.00,  h + 0.05);
    vec2 vL = vec2(-w,     0.05);
    vec2 vB = vec2( 0.00, -h + 0.05);
    vec2 vR = vec2( w,     0.05);

    vec2 vBL = vec2(-w,    -s + 0.05);
    vec2 vBR = vec2( w,    -s + 0.05);
    vec2 vBC = vec2( 0.00, -s - h + 0.05);

    float r = 0.07;

    float d = sdSegment(p, vT, vL) - r;
    d = min(d, sdSegment(p, vT, vR) - r);
    d = min(d, sdSegment(p, vL, vB) - r);
    d = min(d, sdSegment(p, vR, vB) - r);

    d = min(d, sdSegment(p, vL,  vBL) - r);
    d = min(d, sdSegment(p, vB,  vBC) - r);
    d = min(d, sdSegment(p, vBL, vBC) - r);

    d = min(d, sdSegment(p, vR,  vBR) - r);
    d = min(d, sdSegment(p, vBR, vBC) - r);

    return d;
}

float sdDiamond(vec2 p) {
    const float a = 0.46;
    const float b = 0.82;
    vec2 q = abs(p);
    float d = q.x / a + q.y / b - 1.0;
    return d / length(vec2(1.0 / a, 1.0 / b));
}

float sdSnowflake(vec2 p) {
    const float PI = 3.14159265;
    const float armLen   = 0.78;
    const float armR     = 0.022;
    const float branchLen= 0.24;
    const float branchR  = 0.016;
    const float branchT1 = 0.38;
    const float branchT2 = 0.68;
    const float branchAng= 0.5236;

    float d = 1e9;

    for (int i = 0; i < 6; i++) {
        float ang = float(i) * PI / 3.0;
        float ca = cos(ang), sa = sin(ang);

        vec2 tip = vec2(ca, sa) * armLen;
        d = min(d, sdSegment(p, vec2(0.0), tip) - armR);

        for (int j = 0; j < 2; j++) {
            float t = (j == 0) ? branchT1 : branchT2;
            vec2 base = vec2(ca, sa) * (armLen * t);

            for (int side = -1; side <= 1; side += 2) {
                float ba = ang + float(side) * branchAng;
                vec2 bEnd = base + vec2(cos(ba), sin(ba)) * branchLen;
                d = min(d, sdSegment(p, base, bEnd) - branchR);
            }
        }
    }
    return d;
}

float sdFlame(vec2 p) {
    vec2 q = p - vec2(0.0, -0.05);

    float base = length(vec2(q.x / 0.48, max(q.y + 0.55, 0.0) / 0.55)) - 1.0;
    float cone = length(q + vec2(0.0, 0.68)) * 0.7 - 0.18 - q.y * 0.25;
    float k0 = 0.35;
    float h0 = clamp(0.5 + 0.5 * (cone - base) / k0, 0.0, 1.0);
    base = mix(cone, base, h0) - k0 * h0 * (1.0 - h0);

    float tip = length(vec2(q.x * 2.1, q.y - 0.68)) - 0.32 + q.y * 0.60;

    float k = 0.50;
    float h = clamp(0.5 + 0.5 * (tip - base) / k, 0.0, 1.0);
    float d = mix(tip, base, h) - k * h * (1.0 - h);

    vec2 lick = q - vec2(-0.16, 0.46);
    float flicker = length(vec2(lick.x / 0.18, lick.y / 0.28)) - 1.0;
    float kf = 0.25;
    float hf = clamp(0.5 + 0.5 * (flicker - d) / kf, 0.0, 1.0);
    d = mix(flicker, d, hf) - kf * hf * (1.0 - hf);

    return d;
}

float sdSpiral(vec2 p) {
    const float PI2   = 6.28318530;
    const float turns = 1.5;
    const float rMin  = 0.12;
    const float rMax  = 0.80;
    const float thick = 0.075;

    float r   = length(p);
    float ang = atan(p.y, p.x);

    if (ang < 0.0) ang += PI2;

    float best = 1e9;

    for (int k = 0; k < 3; k++) {
        float theta = ang + float(k) * PI2;
        float t     = theta / (PI2 * turns);
        if (t < 0.0 || t > 1.0) continue;

        float rSpiral = mix(rMin, rMax, t);
        vec2 sp = vec2(cos(theta - float(k) * PI2), sin(theta - float(k) * PI2)) * rSpiral;
        best = min(best, abs(r - rSpiral));
    }

    best = min(best, sdCircle(p, rMin) - 0.0);

    return best - thick;
}

float sdCross(vec2 p) {
    const float arm = 0.72;
    const float w   = 0.08;
    float d = sdBox(p, vec2(arm, w));
    d = min(d, sdBox(p, vec2(w, arm)));
    return d - 0.02;
}

float shapeDistance(vec2 p) {
    if (shapeType == 0)  return sdFilledCircle(p);
    if (shapeType == 1)  return sdFilledSquare(p);
    if (shapeType == 2)  return sdHeart(p);
    if (shapeType == 3)  return sdStar5(p);
    if (shapeType == 4)  return sdDollar(p);
    if (shapeType == 5)  return sdLightning(p);
    if (shapeType == 6)  return sdCube(p);
    if (shapeType == 7)  return sdDiamond(p);
    if (shapeType == 8)  return sdSnowflake(p);
    if (shapeType == 9)  return sdFlame(p);
    if (shapeType == 10) return sdSpiral(p);
    if (shapeType == 11) return sdCross(p);
    return sdFilledCircle(p);
}

bool isOutlineShape(int t) {
    return (t == 4 || t == 5 || t == 6 || t == 8 || t == 10 || t == 11);
}

void main() {
    vec2 p = (fragUV * 2.0 - 1.0) * 1.55;

    float d  = shapeDistance(p);
    float aa = fwidth(d) * 1.5;
    float shape = 1.0 - smoothstep(-aa, aa, d);

    if (isOutlineShape(shapeType)) {
        if (d > 0.18) discard;
        float edgeGlow  = exp(-max(d, 0.0) * 12.0) * 0.65;
        float innerGlow = exp(-max(-d, 0.0) * 14.0) * 0.35;
        float alpha     = fragColor.a * clamp(shape + edgeGlow + innerGlow, 0.0, 1.0);
        if (alpha < 0.004) discard;
        outColor = vec4(fragColor.rgb, alpha);
        return;
    }

    float outerGlow = exp(-max(d, 0.0) * 6.5) * 0.75 * (1.0 - shape);
    float coverage  = shape + outerGlow;

    float alpha = fragColor.a * coverage;
    if (alpha < 0.004) discard;

    outColor = vec4(fragColor.rgb, alpha);
}