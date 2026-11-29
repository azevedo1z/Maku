// Pass 2: isolates the highlights and applies the first horizontal blur, writing into a small
// texture (1/4 resolution) so the glow costs little.
precision mediump float;

#include "common.glsl"

uniform sampler2D uTexture;
varying vec2 vTap0;
varying vec2 vTap1;
varying vec2 vTap2;
varying vec2 vTap3;
varying vec2 vTap4;

vec3 highlight(vec2 uv) {
    vec3 color = texture2D(uTexture, uv).rgb;
    return color * smoothstep(BLOOM_THRESHOLD, 1.0, dot(color, LUMA));
}

void main() {
    vec3 sum = binomial5(highlight(vTap0), highlight(vTap1), highlight(vTap2), highlight(vTap3), highlight(vTap4));
    gl_FragColor = vec4(sum, 1.0);
}
