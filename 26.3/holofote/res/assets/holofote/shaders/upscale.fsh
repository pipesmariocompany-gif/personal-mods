#version 150
// Amplia a luz da textura pequena pra tela sem suavizar (pixel grande) e soma por cima da cena.
// Recorte: em resolucao cheia, onde o ponto da cena cai dentro da caixa de uma entidade ou livro, nao desenha
// (eles ficam limpos, sem o rabisco/PSX, na frente do feixe).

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
    ivec2 c = ivec2(floor(gl_FragCoord.xy / uFullSize * uLowSize));
    vec3 v = texelFetch(uLow, clamp(c, ivec2(0), ivec2(uLowSize) - 1), 0).rgb;
    if (v.r + v.g + v.b < 1e-5) {
        discard;
    }
    if (uBoxCount > 0) {
        float depth = texelFetch(uDepth, ivec2(gl_FragCoord.xy), 0).r;
        if (abs(depth - uSkyDepth) > 1e-7) {
            vec2 ndc = gl_FragCoord.xy / uFullSize * 2.0 - 1.0;
            vec4 sp = uInvViewProj * vec4(ndc, uZeroToOne == 1 ? depth : depth * 2.0 - 1.0, 1.0);
            if (abs(sp.w) > 1e-9) {
                vec3 p = sp.xyz / sp.w;
                for (int i = 0; i < 48; i++) {
                    if (i >= uBoxCount) break;
                    if (all(greaterThanEqual(p, uBoxMin[i])) && all(lessThanEqual(p, uBoxMax[i]))) {
                        discard;
                    }
                }
            }
        }
    }
    fragColor = vec4(v, 1.0);
}
