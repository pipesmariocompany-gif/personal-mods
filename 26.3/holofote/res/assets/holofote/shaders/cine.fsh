#version 150
// Holofote shader (cinematografico): luz volumetrica suave pra ir por cima da imagem final do shaderpack.
// Para cada pixel da textura de luz (Config.cineResolucao da tela): acha o trecho do raio da camera dentro de
// cada cone (conta exata), marcha uSteps amostras com ruido por pixel (some com os ciclos de suavizacao) e soma:
//   espalhamento (Henyey-Greenstein: brilha mais olhando contra a luz) * densidade * poeira 3D que anda devagar
//   * sombra dos blocos (mapa de sombra do cine_shadow.fsh) * queda com a distancia * perda no ar;
// mais a mancha onde o cone bate e o halo da lampada. Alfa = distancia da cena (pro desfoque/ampliacao
// respeitarem bordas). Tudo relativo a camera.

uniform sampler2D uDepth;
uniform vec2 uLowSize;
uniform mat4 uInvViewProj;
uniform int uZeroToOne;
uniform float uSkyDepth;
uniform float uRayZ;
uniform vec3 uCamFrac;      // posicao da camera no mundo, modulo 64 (ancora a poeira no mundo; o ruido repete a cada 64)
uniform float uTime;        // segundos de jogo (poeira andando)

uniform int uCount;
uniform vec4 uPosRange[8];  // xyz = ponta do cone, w = alcance
uniform vec4 uDirCos[8];    // xyz = direcao, w = cos(meia abertura)
uniform vec4 uColor[8];     // rgb = cor, a = intensidade
uniform vec4 uExtra[8];     // x = suavidade da borda, y = densidade do volume, z = dispersao (g), w = poeira
uniform vec4 uExtra2[8];    // x = halo da lampada
uniform vec4 uGridMin[8];   // w = 1 se o holofote tem grade de blocos (sombra)

uniform sampler2D uShadow;  // atlas do mapa de sombra (R32F), fatia k em y
uniform float uShadowRes;
uniform int uShadowOn;
uniform sampler3D uNoise;   // ruido 32^3 que repete (poeira)

uniform int uSteps;         // amostras por feixe
uniform float uSpot;        // forca da mancha na superficie

out vec4 fragColor;

vec2 cut(vec2 a, vec2 b) {
    return vec2(max(a.x, b.x), min(a.y, b.y));
}

// trecho t do raio (origem 0, direcao rd) dentro do cone (ponta A, eixo D, cos c) e da esfera de raio R
vec2 coneSegment(vec3 rd, vec3 A, vec3 D, float c, float R, float tMax) {
    const float BIG = 1e6;
    vec2 none = vec2(1.0, -1.0);
    vec3 co = -A;
    float dv = dot(rd, D);
    float cv = dot(co, D);
    float c2 = c * c;
    float qa = dv * dv - c2;
    float qb = 2.0 * (dv * cv - c2 * dot(rd, co));
    float qc = cv * cv - c2 * dot(co, co);
    vec2 i1 = none, i2 = none;
    if (abs(qa) < 1e-7) {
        if (abs(qb) > 1e-9) {
            float r = -qc / qb;
            i1 = qb > 0.0 ? vec2(r, BIG) : vec2(-BIG, r);
        } else if (qc >= 0.0) {
            i1 = vec2(-BIG, BIG);
        }
    } else {
        float disc = qb * qb - 4.0 * qa * qc;
        if (disc < 0.0) {
            if (qa > 0.0) i1 = vec2(-BIG, BIG);
        } else {
            float s = sqrt(disc);
            float r1 = (-qb - s) / (2.0 * qa);
            float r2 = (-qb + s) / (2.0 * qa);
            float lo = min(r1, r2), hi = max(r1, r2);
            if (qa < 0.0) {
                i1 = vec2(lo, hi);
            } else {
                i1 = vec2(-BIG, lo);
                i2 = vec2(hi, BIG);
            }
        }
    }
    vec2 hseg;
    if (abs(dv) < 1e-9) {
        hseg = cv >= 0.0 ? vec2(-BIG, BIG) : none;
    } else if (dv > 0.0) {
        hseg = vec2(-cv / dv, BIG);
    } else {
        hseg = vec2(-BIG, -cv / dv);
    }
    i1 = cut(i1, hseg);
    i2 = cut(i2, hseg);
    vec2 seg = (i1.y - i1.x) >= (i2.y - i2.x) ? i1 : i2;
    if (seg.y <= seg.x) return none;
    float sb = dot(rd, A);
    float sc = dot(A, A) - R * R;
    float sd = sb * sb - sc;
    if (sd < 0.0) return none;
    float ss = sqrt(sd);
    seg = cut(seg, vec2(sb - ss, sb + ss));
    return cut(seg, vec2(0.05, tMax));
}

// mesma base do cine_shadow.fsh (tem que bater)
void basis(vec3 D, out vec3 U, out vec3 V) {
    vec3 up = abs(D.y) < 0.99 ? vec3(0.0, 1.0, 0.0) : vec3(1.0, 0.0, 0.0);
    U = normalize(cross(up, D));
    V = cross(D, U);
}

// 1 = a lampada enxerga P; 0 = bloco no caminho. Le o mapa de sombra (4 vizinhos, borda macia).
float shadowVis(vec3 v, float d, vec3 D, vec3 U, vec3 V, float tanHalf, int k) {
    if (uShadowOn == 0 || uGridMin[k].w < 0.5 || d < 1e-3) return 1.0;
    vec3 L = v / d;
    float z = dot(L, D);
    if (z <= 0.01) return 1.0;
    vec2 s = vec2(dot(L, U), dot(L, V)) / (z * tanHalf);
    if (abs(s.x) > 1.0 || abs(s.y) > 1.0) return 1.0;
    vec2 tc = (s * 0.5 + 0.5) * uShadowRes - 0.5;
    ivec2 b = ivec2(floor(tc));
    vec2 f = tc - vec2(b);
    int res = int(uShadowRes);
    int y0 = k * res;
    float vis = 0.0;
    for (int j = 0; j < 2; j++) {
        for (int i = 0; i < 2; i++) {
            ivec2 q = clamp(b + ivec2(i, j), ivec2(0), ivec2(res - 1));
            float t = texelFetch(uShadow, ivec2(q.x, q.y + y0), 0).r;
            float w = (i == 0 ? 1.0 - f.x : f.x) * (j == 0 ? 1.0 - f.y : f.y);
            vis += (d < t ? 1.0 : 0.0) * w;
        }
    }
    return vis;
}

// ruido por pixel (interleaved gradient noise): espalha o erro das poucas amostras; a suavizacao tira o grao
float ign(vec2 p) {
    return fract(52.9829189 * fract(dot(p, vec2(0.06711056, 0.00583715))));
}

// poeira/fumaca fina no ar, presa no mundo e andando devagar com o "vento"; media ~1.
// q repete a cada 32 (textura 32^3) -> a cada 64 blocos; a 2a oitava (x3) tambem fecha nesse periodo.
float dust(vec3 wp) {
    vec3 q = wp * 0.5 + vec3(uTime * 0.18, uTime * 0.05, uTime * 0.12);
    float n = texture(uNoise, q / 32.0).r * 0.62 + texture(uNoise, (q * 3.0 + vec3(7.0, 3.0, 1.0)) / 32.0).r * 0.38;
    return n * 2.0;
}

// Henyey-Greenstein normalizada (media 1 na esfera; g = 0 -> 1 em todo angulo)
float phaseHG(float cosT, float g) {
    float g2 = g * g;
    return (1.0 - g2) / pow(max(1.0 + g2 - 2.0 * g * cosT, 1e-4), 1.5);
}

void main() {
    vec2 uv = gl_FragCoord.xy / uLowSize;
    vec2 ndc = uv * 2.0 - 1.0;
    float depth = texture(uDepth, uv).r;

    vec4 mid = uInvViewProj * vec4(ndc, uRayZ, 1.0);
    vec3 rd = normalize(mid.xyz / mid.w);

    float sceneDist = 1e4;
    bool surface = false;
    if (abs(depth - uSkyDepth) > 1e-7) {
        vec4 sp = uInvViewProj * vec4(ndc, uZeroToOne == 1 ? depth : depth * 2.0 - 1.0, 1.0);
        if (abs(sp.w) > 1e-9) {
            sceneDist = min(length(sp.xyz / sp.w), 1e4);
            surface = true;
        }
    }

    float jit = ign(gl_FragCoord.xy);
    vec3 light = vec3(0.0);
    for (int k = 0; k < 8; k++) {
        if (k >= uCount) break;
        float intensity = uColor[k].a;
        if (intensity <= 0.0) continue;
        vec3 A = uPosRange[k].xyz;
        float R = max(uPosRange[k].w, 1.0);
        vec3 D = uDirCos[k].xyz;
        float c = clamp(uDirCos[k].w, 0.05, 0.9995);
        float tanHalf = sqrt(1.0 - c * c) / c * 1.05;
        vec3 U, V;
        basis(D, U, V);
        vec3 col = uColor[k].rgb * intensity;
        float edgeIn = mix(c, 1.0, clamp(uExtra[k].x, 0.01, 1.0));
        float dens = max(uExtra[k].y, 0.0);
        float g = clamp(uExtra[k].z, -0.5, 0.95);
        float dustAmt = clamp(uExtra[k].w, 0.0, 1.0);

        // feixe no ar
        vec2 seg = coneSegment(rd, A, D, c, R, sceneDist);
        if (seg.y > seg.x && dens > 0.0) {
            int n = max(uSteps, 1);
            float ds = (seg.y - seg.x) / float(n);
            float acc = 0.0;
            for (int i = 0; i < 128; i++) {
                if (i >= n) break;
                float t = seg.x + (float(i) + jit) * ds;
                vec3 P = rd * t;
                vec3 v = P - A;
                float d = max(length(v), 1e-3);
                vec3 L = v / d;
                float edge = smoothstep(c, edgeIn, dot(L, D));
                float win = clamp(1.0 - (d * d) / (R * R), 0.0, 1.0);
                float w = edge * win * win / (1.0 + 0.005 * d * d);
                if (w < 1e-5) continue;
                float ph = phaseHG(dot(L, -rd), g);
                float dn = dustAmt > 0.0 ? mix(1.0, dust(P + uCamFrac), dustAmt) : 1.0;
                float trans = exp(-dens * 0.015 * t);
                acc += w * ph * dn * trans * shadowVis(v, d, D, U, V, tanHalf, k);
            }
            light += col * dens * 0.6 * acc * ds;
        }

        // mancha onde o cone bate na superficie
        if (surface && uSpot > 0.0) {
            vec3 sp = rd * sceneDist;
            vec3 v = sp - A;
            float d = length(v);
            if (d < R && d > 1e-3) {
                float edge = smoothstep(c, edgeIn, dot(v, D) / d);
                float win = clamp(1.0 - (d * d) / (R * R), 0.0, 1.0);
                float w = edge * win * win / (1.0 + 0.01 * d * d);
                if (w > 1e-4) {
                    // um pouco pra fora da superficie, na direcao da lampada (o proprio bloco nao faz sombra nele)
                    vec3 v2 = v - (v / d) * 0.25;
                    light += col * uSpot * w * shadowVis(v2, d - 0.25, D, U, V, tanHalf, k);
                }
            }
        }

        // halo da lampada: nucleo + brilho largo, mais forte quando ela aponta pra camera
        float halo = uExtra2[k].x;
        float ta = dot(A, rd);
        if (halo > 0.0 && ta > 0.05 && ta < sceneDist + 0.5) {
            float la = length(A);
            float ang = length(A - rd * ta) / max(ta, 0.05);
            float facing = clamp(dot(-A / max(la, 1e-3), D), 0.0, 1.0);
            float face = 0.25 + 0.75 * facing * facing;
            float glow = exp(-ang * ang / 0.0002) + 0.06 * exp(-ang * ang / 0.006);
            light += col * halo * face * glow * smoothstep(1.5, 4.0, la);
        }
    }
    fragColor = vec4(max(light, vec3(0.0)), sceneDist);
}
