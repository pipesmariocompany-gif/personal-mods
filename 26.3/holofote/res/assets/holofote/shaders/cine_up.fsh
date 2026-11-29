#version 150
// Amplia a luz do holofote shader pra tela inteira sem borrar nas bordas (bilinear que respeita a distancia
// de cada pixel da cena) e soma por cima da imagem final do shaderpack com um "joelho" suave (nao estoura).
// Recorte: entidades e livros dentro/atras do feixe ficam limpos.

uniform sampler2D uLow;
uniform vec2 uLowSize;
uniform vec2 uFullSize;

uniform sampler2D uDepth;
uniform mat4 uInvViewProj;
uniform int uZeroToOne;
uniform float uSkyDepth;
uniform int uBoxCount;
uniform vec3 uBoxMin[48];
uniform vec3 uBoxMax[48];

out vec4 fragColor;

void main() {
    float depth = texelFetch(uDepth, ivec2(gl_FragCoord.xy), 0).r;
    float dist = 1e4;
    if (abs(depth - uSkyDepth) > 1e-7) {
        vec2 ndc = gl_FragCoord.xy / uFullSize * 2.0 - 1.0;
        vec4 sp = uInvViewProj * vec4(ndc, uZeroToOne == 1 ? depth : depth * 2.0 - 1.0, 1.0);
        if (abs(sp.w) > 1e-9) {
            vec3 p = sp.xyz / sp.w;
            dist = min(length(p), 1e4);
            for (int i = 0; i < 48; i++) {
                if (i >= uBoxCount) break;
                if (all(greaterThanEqual(p, uBoxMin[i])) && all(lessThanEqual(p, uBoxMax[i]))) {
                    discard;
                }
            }
        }
    }
    vec2 lc = gl_FragCoord.xy / uFullSize * uLowSize - 0.5;
    ivec2 b = ivec2(floor(lc));
    vec2 f = lc - vec2(b);
    ivec2 mx = ivec2(uLowSize) - 1;
    float tol = 0.05 * dist + 0.25;
    vec3 sum = vec3(0.0);
    float ws = 0.0;
    for (int j = 0; j < 2; j++) {
        for (int i = 0; i < 2; i++) {
            vec4 s = texelFetch(uLow, clamp(b + ivec2(i, j), ivec2(0), mx), 0);
            float bw = (i == 0 ? 1.0 - f.x : f.x) * (j == 0 ? 1.0 - f.y : f.y);
            float w = bw * (exp(-abs(s.a - dist) / tol) + 1e-4);
            sum += s.rgb * w;
            ws += w;
        }
    }
    vec3 v = sum / max(ws, 1e-6);
    if (v.r + v.g + v.b < 1e-5) {
        discard;
    }
    fragColor = vec4(vec3(1.0) - exp(-v), 1.0);
}
