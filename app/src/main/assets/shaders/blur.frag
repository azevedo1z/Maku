// Binomial 5-tap blur.
precision mediump float;

#include "common.glsl"

uniform sampler2D uTexture;
varying vec2 vTap0;
varying vec2 vTap1;
varying vec2 vTap2;
varying vec2 vTap3;
varying vec2 vTap4;

void main() {
    vec3 sum = binomial5(
        texture2D(uTexture, vTap0).rgb,
        texture2D(uTexture, vTap1).rgb,
        texture2D(uTexture, vTap2).rgb,
        texture2D(uTexture, vTap3).rgb,
        texture2D(uTexture, vTap4).rgb);
    gl_FragColor = vec4(sum, 1.0);
}
