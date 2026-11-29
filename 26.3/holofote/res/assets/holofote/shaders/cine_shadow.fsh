#version 150
// Mapa de sombra do holofote shader: uma fatia uShadowRes x uShadowRes por holofote (atlas empilhado em y).
// Cada texel e uma direcao dentro do cone (projecao perspectiva em volta do eixo); anda de bloco em bloco (DDA)
// da lampada pra fora pela grade de blocos solidos e grava a distancia ate o primeiro bloco (ou alcance + 1).
// Depois o feixe so compara a distancia de cada amostra com este valor (uma leitura em vez de um DDA inteiro).

uniform int uK;             // holofote desta fatia
uniform float uShadowRes;
uniform vec4 uPosRange[8];
uniform vec4 uDirCos[8];
uniform sampler3D uOcc;
uniform int uSlot;
uniform vec4 uGridMin[8];
uniform vec4 uGridDim[8];
uniform int uShadowSteps;   // blocos maximos percorridos ("ciclos de sombra")

out vec4 fragColor;

void basis(vec3 D, out vec3 U, out vec3 V) {
    vec3 up = abs(D.y) < 0.99 ? vec3(0.0, 1.0, 0.0) : vec3(1.0, 0.0, 0.0);
    U = normalize(cross(up, D));
    V = cross(D, U);
}

void main() {
    int k = uK;
    vec3 A = uPosRange[k].xyz;
    float R = max(uPosRange[k].w, 1.0);
    vec3 D = uDirCos[k].xyz;
    float c = clamp(uDirCos[k].w, 0.05, 0.9995);
    float tanHalf = sqrt(1.0 - c * c) / c * 1.05;
    vec3 U, V;
    basis(D, U, V);
    vec2 local = vec2(gl_FragCoord.x, gl_FragCoord.y - float(k) * uShadowRes);
    vec2 s = (local / uShadowRes * 2.0 - 1.0) * tanHalf;
    vec3 dir = normalize(D + s.x * U + s.y * V);

    float result = R + 1.0;
    if (uGridMin[k].w > 0.5 && uShadowSteps > 0) {
        vec3 g0 = uGridMin[k].xyz;
        ivec3 dim = ivec3(uGridDim[k].xyz + 0.5);
        vec3 a = A - g0;
        ivec3 cell = ivec3(floor(a));
        ivec3 stp = ivec3(dir.x > 0.0 ? 1 : (dir.x < 0.0 ? -1 : 0),
                          dir.y > 0.0 ? 1 : (dir.y < 0.0 ? -1 : 0),
                          dir.z > 0.0 ? 1 : (dir.z < 0.0 ? -1 : 0));
        vec3 inv = 1.0 / max(abs(dir), vec3(1e-6));
        vec3 fr = a - floor(a);
        vec3 tMax = vec3(stp.x > 0 ? (1.0 - fr.x) * inv.x : (stp.x < 0 ? fr.x * inv.x : 1e9),
                         stp.y > 0 ? (1.0 - fr.y) * inv.y : (stp.y < 0 ? fr.y * inv.y : 1e9),
                         stp.z > 0 ? (1.0 - fr.z) * inv.z : (stp.z < 0 ? fr.z * inv.z : 1e9));
        int zoff = k * uSlot;
        float t = 0.0;
        // o bloco da propria lampada nao conta (ela pode estar encostada num bloco)
        for (int i = 0; i < 512; i++) {
            if (i >= uShadowSteps) break;
            if (tMax.x < tMax.y && tMax.x < tMax.z) {
                t = tMax.x;
                cell.x += stp.x;
                tMax.x += inv.x;
            } else if (tMax.y < tMax.z) {
                t = tMax.y;
                cell.y += stp.y;
                tMax.y += inv.y;
            } else {
                t = tMax.z;
                cell.z += stp.z;
                tMax.z += inv.z;
            }
            if (t > R) break;
            if (cell.x < 0 || cell.y < 0 || cell.z < 0 || cell.x >= dim.x || cell.y >= dim.y || cell.z >= dim.z) {
                // saiu da grade: fora dela nao sabemos, considera livre
                bool leaving = (cell.x < 0 && stp.x < 0) || (cell.y < 0 && stp.y < 0) || (cell.z < 0 && stp.z < 0)
                        || (cell.x >= dim.x && stp.x > 0) || (cell.y >= dim.y && stp.y > 0) || (cell.z >= dim.z && stp.z > 0);
                if (leaving) break;
                continue;
            }
            if (texelFetch(uOcc, ivec3(cell.x, cell.y, cell.z + zoff), 0).r > 0.5) {
                result = t;
                break;
            }
        }
    }
    fragColor = vec4(result, 0.0, 0.0, 1.0);
}
