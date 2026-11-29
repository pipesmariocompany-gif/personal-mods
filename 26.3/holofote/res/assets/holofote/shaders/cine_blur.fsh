#version 150
// Um ciclo de suavizacao (metade: horizontal ou vertical) da luz do holofote shader.
// Gaussiana de 9 pontos que nao atravessa bordas: pesa menos os vizinhos com distancia de cena diferente (alfa).

uniform sampler2D uSrc;
uniform vec2 uLowSize;
uniform vec2 uDir;      // (1,0) ou (0,1)

out vec4 fragColor;

void main() {
    ivec2 p = ivec2(gl_FragCoord.xy);
    ivec2 mx = ivec2(uLowSize) - 1;
    vec4 c = texelFetch(uSrc, p, 0);
    float dc = c.a;
    float tol = 0.04 * dc + 0.2;
    vec3 sum = c.rgb;
    float wsum = 1.0;
    for (int o = 1; o <= 4; o++) {
        float gw = exp(-float(o * o) / 8.0); // sigma 2
        for (int s = -1; s <= 1; s += 2) {
            ivec2 q = clamp(p + ivec2(uDir * float(o * s)), ivec2(0), mx);
            vec4 v = texelFetch(uSrc, q, 0);
            float w = gw * exp(-abs(v.a - dc) / tol);
            sum += v.rgb * w;
            wsum += w;
        }
    }
    fragColor = vec4(sum / wsum, dc);
}
