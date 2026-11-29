#version 150
// Luz volumetrica dos holofotes, em resolucao bem baixa (visual PSX / chapisco).
// Para cada pixel grosso: acha o trecho do raio da camera que passa dentro de cada cone (conta exata),
// amostra POUCAS vezes dentro dele com deslocamento Bayer fixo, soma a mancha de luz onde o cone bate
// na superficie e o brilho da lampada, e no fim posteriza com dither ordenado.
// Tudo em coordenadas relativas a camera (camera na origem).

uniform sampler2D uDepth;
uniform vec2 uLowSize;
uniform mat4 uInvViewProj;
uniform int uZeroToOne;
uniform float uSkyDepth;
uniform float uRayZ;        // z de NDC de um ponto a 1 bloco na frente da camera

uniform int uCount;
uniform vec4 uPosRange[8];  // xyz = ponta do cone (relativa a camera), w = alcance em blocos
uniform vec4 uDirCos[8];    // xyz = direcao (normalizada), w = cos(meia abertura)
uniform vec4 uColor[8];     // rgb = cor, a = intensidade (0 = apagado)
uniform vec4 uExtra[8];     // x = suavidade da borda (0 = seca, 1 = degrade ate o centro)

// sombra: grade de blocos solidos de cada holofote (fatia k do atlas 3D, 1 voxel = 1 bloco)
uniform sampler3D uOcc;
uniform int uSlot;          // tamanho de cada fatia no eixo z do atlas
uniform vec4 uGridMin[8];   // xyz = canto minimo da grade (relativo a camera), w = 1 se tem grade
uniform vec4 uGridDim[8];   // xyz = tamanho da grade em blocos

uniform int uSteps;         // amostras por feixe (poucas = degraus visiveis)
uniform float uLevels;      // niveis por canal na posterizacao (0 = sem)
uniform float uDither;      // forca do dither ordenado (0..1)
uniform float uFog;         // densidade do ar (brilho do feixe)
uniform float uSpot;        // forca da mancha de luz na superficie
uniform float uGlow;        // brilho da lampada
uniform vec3 uCamMod;       // camera no mundo modulo 64 (prende os blocos de poeira no mundo)
uniform float uTime;        // segundos de jogo
uniform vec4 uLampPx[8];    // xy = lampada na textura pequena, w = 1 se esta na frente da camera

out vec4 fragColor;

float bayer(ivec2 p) {
    int i = (p.y & 3) * 4 + (p.x & 3);
    float b;
    // tabela Bayer 4x4 (sem array constante, pra funcionar em qualquer driver GLSL 150)
    if (i < 8) {
        b = i == 0 ? 0.0 : i == 1 ? 8.0 : i == 2 ? 2.0 : i == 3 ? 10.0 : i == 4 ? 12.0 : i == 5 ? 4.0 : i == 6 ? 14.0 : 6.0;
    } else {
        b = i == 8 ? 3.0 : i == 9 ? 11.0 : i == 10 ? 1.0 : i == 11 ? 9.0 : i == 12 ? 15.0 : i == 13 ? 7.0 : i == 14 ? 13.0 : 5.0;
    }
    return (b + 0.5) / 16.0;
}

// intersecao de duas faixas [a.x,a.y] e [b.x,b.y]
vec2 cut(vec2 a, vec2 b) {
    return vec2(max(a.x, b.x), min(a.y, b.y));
}

// trecho t do raio (origem 0, direcao rd) dentro do cone (ponta A, eixo D, cos c) e da esfera de raio R
vec2 coneSegment(vec3 rd, vec3 A, vec3 D, float c, float R, float tMax) {
    const float BIG = 1e6;
    vec2 none = vec2(1.0, -1.0);
    vec3 co = -A;               // origem - ponta
    float dv = dot(rd, D);
    float cv = dot(co, D);
    float c2 = c * c;
    // f(t) = (dot(P-A,D))^2 - c^2 |P-A|^2 >= 0 (dentro do cone duplo)
    float qa = dv * dv - c2;
    float qb = 2.0 * (dv * cv - c2 * dot(rd, co));
    float qc = cv * cv - c2 * dot(co, co);
    vec2 i1 = none, i2 = none;
    if (abs(qa) < 1e-7) {
        // raio quase paralelo a geratriz: f linear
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
    // so a metade da frente do cone: h(t) = cv + t*dv >= 0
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
    // esfera do alcance: |t*rd - A|^2 <= R^2
    float sb = dot(rd, A);
    float sc = dot(A, A) - R * R;
    float sd = sb * sb - sc;
    if (sd < 0.0) return none;
    float ss = sqrt(sd);
    seg = cut(seg, vec2(sb - ss, sb + ss));
    // na frente da camera e antes da superficie
    return cut(seg, vec2(0.05, tMax));
}

// poeira em cubinhos de 1/3 de bloco que sobem devagar e trocam 8 vezes por segundo (animacao travada, de console)
float chunkyDust(vec3 p) {
    float frame = floor(uTime * 8.0);
    vec3 cell = floor((p + uCamMod) * 3.0 - vec3(0.0, frame * 0.125, 0.0));
    return fract(sin(dot(mod(cell, 192.0), vec3(12.9898, 78.233, 37.719))) * 43758.5453);
}

// 1 = a lampada enxerga o ponto p; 0 = tem bloco solido no caminho.
// Anda de bloco em bloco (DDA) do ponto ate a lampada, sem pular parede de 1 bloco.
float visible(vec3 p, vec3 A, int k) {
    if (uGridMin[k].w < 0.5) return 1.0;
    vec3 g0 = uGridMin[k].xyz;
    ivec3 dim = ivec3(uGridDim[k].xyz + 0.5);
    vec3 a = p - g0;
    vec3 b = A - g0;
    vec3 dv = b - a;
    float len = length(dv);
    if (len < 1e-3) return 1.0;
    vec3 dir = dv / len;
    ivec3 cell = ivec3(floor(a));
    ivec3 endc = ivec3(floor(b));
    ivec3 stp = ivec3(dir.x > 0.0 ? 1 : (dir.x < 0.0 ? -1 : 0),
                      dir.y > 0.0 ? 1 : (dir.y < 0.0 ? -1 : 0),
                      dir.z > 0.0 ? 1 : (dir.z < 0.0 ? -1 : 0));
    vec3 inv = 1.0 / max(abs(dir), vec3(1e-6));
    vec3 fr = a - floor(a);
    vec3 tMax = vec3(stp.x > 0 ? (1.0 - fr.x) * inv.x : (stp.x < 0 ? fr.x * inv.x : 1e9),
                     stp.y > 0 ? (1.0 - fr.y) * inv.y : (stp.y < 0 ? fr.y * inv.y : 1e9),
                     stp.z > 0 ? (1.0 - fr.z) * inv.z : (stp.z < 0 ? fr.z * inv.z : 1e9));
    int zoff = k * uSlot;
    for (int i = 0; i < 256; i++) {
        if (cell == endc) return 1.0;
        if (cell.x >= 0 && cell.y >= 0 && cell.z >= 0 && cell.x < dim.x && cell.y < dim.y && cell.z < dim.z) {
            if (texelFetch(uOcc, ivec3(cell.x, cell.y, cell.z + zoff), 0).r > 0.5) return 0.0;
        }
        if (tMax.x < tMax.y && tMax.x < tMax.z) {
            if (tMax.x > len) return 1.0;
            cell.x += stp.x;
            tMax.x += inv.x;
        } else if (tMax.y < tMax.z) {
            if (tMax.y > len) return 1.0;
            cell.y += stp.y;
            tMax.y += inv.y;
        } else {
            if (tMax.z > len) return 1.0;
            cell.z += stp.z;
            tMax.z += inv.z;
        }
    }
    return 1.0;
}

void main() {
    ivec2 pix = ivec2(gl_FragCoord.xy);
    vec2 uv = gl_FragCoord.xy / uLowSize;
    vec2 ndc = uv * 2.0 - 1.0;
    float depth = texture(uDepth, uv).r;

    // direcao do raio: ponto a 1 bloco da camera (finito em qualquer convencao de profundidade)
    vec4 mid = uInvViewProj * vec4(ndc, uRayZ, 1.0);
    vec3 rd = normalize(mid.xyz / mid.w);

    float sceneDist = 1e5;
    bool surface = false;
    if (abs(depth - uSkyDepth) > 1e-7) {
        vec4 sp = uInvViewProj * vec4(ndc, uZeroToOne == 1 ? depth : depth * 2.0 - 1.0, 1.0);
        if (abs(sp.w) > 1e-9) {
            sceneDist = length(sp.xyz / sp.w);
            surface = true;
        }
    }

    float jitter = bayer(pix);
    vec3 light = vec3(0.0);
    for (int k = 0; k < 8; k++) {
        if (k >= uCount) break;
        float intensity = uColor[k].a;
        if (intensity <= 0.0) continue;
        vec3 A = uPosRange[k].xyz;
        float R = max(uPosRange[k].w, 1.0);
        vec3 D = uDirCos[k].xyz;
        float c = clamp(uDirCos[k].w, 0.05, 0.9995);
        vec3 col = uColor[k].rgb * intensity;
        // borda do cone: quanto mais suave, mais pra dentro comeca o degrade (minimo pra nao dividir por zero)
        float edgeIn = mix(c, 1.0, clamp(uExtra[k].x, 0.01, 1.0));

        // feixe no ar
        vec2 seg = coneSegment(rd, A, D, c, R, sceneDist);
        if (seg.y > seg.x) {
            int n = max(uSteps, 1);
            float ds = (seg.y - seg.x) / float(n);
            float acc = 0.0;
            for (int i = 0; i < 64; i++) {
                if (i >= n) break;
                float t = seg.x + (float(i) + jitter) * ds;
                vec3 v = rd * t - A;
                float d = length(v);
                float ca = dot(v, D) / max(d, 1e-4);
                float edge = smoothstep(c, edgeIn, ca);
                // borda em 3 faixas: o cone fica com aneis marcados em vez de degrade liso
                edge = floor(edge * 3.0 + jitter) / 3.0;
                float fall = 1.0 - d / R;
                float w = edge * fall * fall / (1.0 + 0.08 * d);
                if (w > 1e-4) {
                    float grain = mix(1.0, 2.0 * chunkyDust(rd * t), clamp(uExtra[k].w, 0.0, 1.0));
                    acc += w * grain * visible(rd * t, A, k);
                }
            }
            light += col * uFog * max(uExtra[k].z, 0.0) * acc * ds;
        }

        // mancha onde o cone bate na superficie
        if (surface) {
            vec3 v = rd * sceneDist - A;
            float d = length(v);
            if (d < R) {
                float ca = dot(v, D) / max(d, 1e-4);
                float edge = smoothstep(c, edgeIn, ca);
                float fall = 1.0 - d / R;
                float w = edge * fall * fall;
                if (w > 1e-4) {
                    // sai um pouco da superficie na direcao da lampada (senao o proprio bloco faz sombra nele)
                    vec3 sp = rd * sceneDist;
                    vec3 toL = normalize(A - sp);
                    light += col * uSpot * w * visible(sp + toL * 0.15, A, k);
                }
            }
        }

        // brilho da lampada (so se ela estiver na frente da superficie)
        float ta = dot(A, rd);
        if (ta > 0.05 && ta < sceneDist + 0.5) {
            float perp = length(A - rd * ta);
            // some quando a lampada esta colada na camera (senao vira um borrao branco na tela)
            float near = smoothstep(1.5, 4.0, length(A));
            light += col * uExtra[k].y * uGlow * exp(-perp * perp / 0.08) * near;
        }

        // estrela de 4 pontas em pixels grossos na lente
        if (uLampPx[k].w > 0.5 && length(A) - 0.9 < sceneDist) {
            vec2 off = abs(vec2(pix) - floor(uLampPx[k].xy));
            float arm = max(3.0, floor(uLowSize.y / 18.0));
            float along = max(off.x, off.y);
            if (min(off.x, off.y) < 0.5 && along <= arm) {
                float fade = 1.0 - along / (arm + 1.0);
                light += col * uExtra[k].y * fade * fade * 0.9 * smoothstep(1.5, 4.0, length(A));
            }
        }
    }

    // posterizacao com dither ordenado (o "chapisco")
    // quantiza o canal mais forte e escala os outros junto: degraus de brilho sem pontinhos de outra cor
    if (uLevels > 0.5) {
        float m = max(light.r, max(light.g, light.b));
        if (m > 1e-5) {
            // os degraus sao contados na raiz do brilho: as partes fracas ganham faixas proprias
            // em vez de virar so um xadrez de aceso/apagado
            float q = floor(sqrt(m) * uLevels + mix(0.5, jitter, uDither)) / uLevels;
            light *= q * q / m;
        }
        // cor de 15 bits (32 tons por canal), tambem com o padrao de grade
        light = floor(light * 31.0 + jitter) / 31.0;
    }
    fragColor = vec4(max(light, vec3(0.0)), 0.0);
}
